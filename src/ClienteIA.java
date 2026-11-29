import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cliente mínimo da API de mensagens da Anthropic (Claude), feito só com a biblioteca padrão do Java.
 *
 * Manda um prompt e devolve o texto da resposta. Não usa biblioteca de JSON para o projeto
 * continuar sem dependências: o corpo é montado à mão e a resposta é lida pelo campo "text".
 * Num projeto de produção, isso seria trocado pelo SDK oficial ou por uma biblioteca como Jackson.
 */
public class ClienteIA {

    private static final URI URL = URI.create("https://api.anthropic.com/v1/messages");
    private static final Pattern CAMPO_TEXTO = Pattern.compile("\"text\"\\s*:\\s*\"");

    private final String chave;
    private final String modelo;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    public ClienteIA(String chave, String modelo) {
        this.chave = chave;
        this.modelo = modelo;
    }

    public String modelo() {
        return modelo;
    }

    public String perguntar(String prompt) throws IOException, InterruptedException {
        String corpo = "{"
                + "\"model\":" + paraJson(modelo) + ","
                + "\"max_tokens\":4096,"
                + "\"messages\":[{\"role\":\"user\",\"content\":" + paraJson(prompt) + "}]"
                + "}";

        HttpRequest requisicao = HttpRequest.newBuilder(URL)
                .timeout(Duration.ofSeconds(120))
                .header("content-type", "application/json")
                .header("x-api-key", chave)
                .header("anthropic-version", "2023-06-01")
                .POST(HttpRequest.BodyPublishers.ofString(corpo))
                .build();

        HttpResponse<String> resposta = http.send(requisicao, HttpResponse.BodyHandlers.ofString());
        if (resposta.statusCode() != 200) {
            throw new IOException("A API respondeu " + resposta.statusCode() + ": " + resposta.body());
        }
        if (resposta.body().contains("\"stop_reason\":\"max_tokens\"")) {
            System.err.println("Aviso: a resposta da IA foi cortada pelo limite de tokens. Confira o fim do arquivo.");
        }
        return extrairTexto(resposta.body());
    }

    /** Transforma um texto Java em uma string JSON, com aspas e caracteres especiais escapados. */
    static String paraJson(String texto) {
        StringBuilder s = new StringBuilder("\"");
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> s.append("\\\"");
                case '\\' -> s.append("\\\\");
                case '\n' -> s.append("\\n");
                case '\r' -> s.append("\\r");
                case '\t' -> s.append("\\t");
                default -> {
                    if (c < 0x20) {
                        s.append(String.format("\\u%04x", (int) c));
                    } else {
                        s.append(c);
                    }
                }
            }
        }
        return s.append('"').toString();
    }

    /** Lê o primeiro campo "text" dentro de "content" na resposta da API e desfaz os escapes do JSON. */
    static String extrairTexto(String json) throws IOException {
        int inicioConteudo = json.indexOf("\"content\"");
        Matcher m = CAMPO_TEXTO.matcher(json);
        if (inicioConteudo < 0 || !m.find(inicioConteudo)) {
            throw new IOException("Não encontrei texto na resposta da API: " + json);
        }
        StringBuilder s = new StringBuilder();
        int i = m.end();
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '"') {
                return s.toString();
            }
            if (c == '\\') {
                char proximo = json.charAt(i + 1);
                switch (proximo) {
                    case 'n' -> s.append('\n');
                    case 'r' -> s.append('\r');
                    case 't' -> s.append('\t');
                    case 'b' -> s.append('\b');
                    case 'f' -> s.append('\f');
                    case 'u' -> {
                        s.append((char) Integer.parseInt(json.substring(i + 2, i + 6), 16));
                        i += 4;
                    }
                    default -> s.append(proximo); // \" \\ \/
                }
                i += 2;
            } else {
                s.append(c);
                i++;
            }
        }
        throw new IOException("Resposta da API terminou no meio do texto.");
    }
}