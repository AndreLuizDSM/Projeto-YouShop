import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Lê o arquivo de cenários (separador ponto e vírgula) e VALIDA cada linha antes de usar.
 *
 * Os cenários são escritos por uma IA, e a IA erra: esquece coluna, inventa moeda, repete id,
 * usa vírgula como separador decimal, coloca ponto e vírgula no texto. Uma linha com problema
 * não é executada: ela vai para a lista de rejeitados, com todos os motivos, e aparece no relatório.
 * Assim um erro da IA nunca vira um falso "APROVADO" ou um falso "DIVERGE".
 */
public class LeitorCenarios {

    /** Uma linha que não passou na validação: em que linha do arquivo estava, o conteúdo e os motivos. */
    public record Rejeicao(int linha, String conteudo, List<String> motivos) {
    }

    /** O resultado da leitura: os cenários que podem rodar e os que foram rejeitados. */
    public record Leitura(List<Cenario> validos, List<Rejeicao> rejeitados) {
    }

    public static final String CABECALHO = "id;instante_utc;valor;moeda;cotacao;categoria;o_que_testa";

    private static final Pattern FORMATO_ID = Pattern.compile("[CTRXV]\\d{2}");
    private static final Map<String, Character> PREFIXO_DA_CATEGORIA = Map.of(
            "controle", 'C',
            "tempo", 'T',
            "arredondamento", 'R',
            "combinado", 'X',
            "valor_alto", 'V');
    private static final Set<String> MOEDAS = Set.of("BRL", "USD");

    public static Leitura ler(Path arquivo) throws IOException {
        return ler(Files.readAllLines(arquivo));
    }

    /**
     * Valida as linhas de um CSV de cenários. Se o cabeçalho estiver errado, nenhuma linha é
     * confiável (as colunas podem estar trocadas), então a leitura inteira é recusada.
     */
    public static Leitura ler(List<String> linhas) {
        if (linhas.isEmpty()) {
            throw new IllegalArgumentException("o arquivo está vazio. A primeira linha deve ser: " + CABECALHO);
        }
        String cabecalho = linhas.get(0).replace("\uFEFF", "").strip();
        if (!cabecalho.equals(CABECALHO)) {
            throw new IllegalArgumentException("cabeçalho inválido. Esperado: " + CABECALHO + " | Encontrado: "
                    + (cabecalho.isEmpty() ? "(primeira linha em branco: apague a linha vazia antes do cabeçalho)" : cabecalho));
        }

        List<Cenario> validos = new ArrayList<>();
        List<Rejeicao> rejeitados = new ArrayList<>();
        Set<String> idsVistos = new HashSet<>();

        for (int i = 1; i < linhas.size(); i++) {
            String linha = linhas.get(i);
            if (linha.isBlank()) {
                continue;
            }
            List<String> motivos = new ArrayList<>();
            Cenario cenario = validar(linha, idsVistos, motivos);
            if (motivos.isEmpty()) {
                validos.add(cenario);
            } else {
                rejeitados.add(new Rejeicao(i + 1, linha, List.copyOf(motivos)));
            }
        }
        return new Leitura(List.copyOf(validos), List.copyOf(rejeitados));
    }

    /** Confere todas as colunas de uma linha. Junta TODOS os problemas, não só o primeiro. */
    private static Cenario validar(String linha, Set<String> idsVistos, List<String> motivos) {
        String[] c = linha.split(";", -1);
        if (c.length != 7) {
            motivos.add("tem " + c.length + " colunas, eram esperadas 7"
                    + (c.length > 7 ? " (ponto e vírgula dentro do texto?)" : ""));
            return null;
        }
        String id = c[0].strip();
        String instanteTexto = c[1].strip();
        String valorTexto = c[2].strip();
        String moeda = c[3].strip();
        String cotacaoTexto = c[4].strip();
        String categoria = c[5].strip();
        String descricao = c[6].strip();

        // id e categoria
        boolean idNoFormato = FORMATO_ID.matcher(id).matches();
        if (!idNoFormato) {
            motivos.add("id \"" + id + "\" fora do formato: letra da categoria + 2 dígitos, como T03");
        } else if (!idsVistos.add(id)) {
            motivos.add("id " + id + " repetido");
        }
        Character prefixo = PREFIXO_DA_CATEGORIA.get(categoria);
        if (prefixo == null) {
            motivos.add("categoria \"" + categoria + "\" desconhecida");
        } else if (idNoFormato && id.charAt(0) != prefixo) {
            motivos.add("id " + id + " não combina com a categoria " + categoria + " (deveria começar com " + prefixo + ")");
        }

        // instante: precisa estar em UTC, porque é a conversão para Brasília que está sendo testada
        Instant instante = null;
        if (!instanteTexto.endsWith("Z")) {
            motivos.add("instante_utc \"" + instanteTexto + "\" não está em UTC (deve terminar em Z)");
        } else {
            try {
                instante = Instant.parse(instanteTexto);
            } catch (DateTimeParseException e) {
                motivos.add("instante_utc \"" + instanteTexto + "\" não é uma data ISO-8601 válida");
            }
        }

        // valor
        BigDecimal valor = numero(valorTexto, "valor", motivos);
        if (valor != null) {
            if (valor.signum() <= 0) {
                motivos.add("valor " + valorTexto + " precisa ser maior que zero");
            } else if (valor.scale() > 2) {
                motivos.add("valor " + valorTexto + " tem mais de 2 casas decimais");
            }
        }

        // moeda e cotação
        if (!MOEDAS.contains(moeda)) {
            motivos.add("moeda \"" + moeda + "\" não está na regra (use BRL ou USD)");
        }
        BigDecimal cotacao = numero(cotacaoTexto, "cotacao", motivos);
        if (cotacao != null) {
            if (cotacao.signum() <= 0) {
                motivos.add("cotacao " + cotacaoTexto + " precisa ser maior que zero");
            } else if (cotacao.scale() > 4) {
                motivos.add("cotacao " + cotacaoTexto + " tem mais de 4 casas decimais");
            } else if (moeda.equals("BRL") && cotacao.compareTo(BigDecimal.ONE) != 0) {
                motivos.add("venda em BRL precisa de cotacao 1, veio " + cotacaoTexto);
            }
        }

        // descrição
        if (descricao.isEmpty()) {
            motivos.add("o_que_testa está vazio: todo cenário precisa dizer o que testa");
        }

        if (!motivos.isEmpty()) {
            return null;
        }
        return new Cenario(id, categoria, descricao, new Venda(id, instante, valor, moeda, cotacao));
    }

    private static BigDecimal numero(String texto, String coluna, List<String> motivos) {
        try {
            return new BigDecimal(texto);
        } catch (NumberFormatException e) {
            motivos.add(coluna + " \"" + texto + "\" não é um número (use ponto como separador decimal)");
            return null;
        }
    }
}