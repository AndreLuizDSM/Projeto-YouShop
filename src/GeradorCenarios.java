import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Passo 0: a IA lê a REGRA.md e propõe cenários de fronteira e perguntas sobre a regra.
 *
 * O resultado vai para cenarios/gerado/ e NÃO substitui os cenários oficiais. Uma pessoa
 * lê o que a IA gerou, descarta o que não faz sentido e só então copia para cenarios/.
 * A IA nunca escreve o resultado esperado: isso é papel da RegraComissao.
 *
 * Uso:
 *   GeradorCenarios                   chama a IA e grava em cenarios/gerado/
 *   GeradorCenarios --mostrar-prompt  só mostra os prompts montados, sem chamar a IA
 *
 * Variáveis de ambiente:
 *   ANTHROPIC_API_KEY  chave da API (obrigatória para chamar a IA, nunca vai para o Git)
 *   MODELO_IA          modelo usado (opcional, padrão claude-sonnet-5-5)
 */
public class GeradorCenarios {

    private static final String MODELO_PADRAO = "claude-sonnet-5-5";
    private static final Path PROMPT_CENARIOS = Path.of("prompts/gerar-cenarios.md");
    private static final Path PROMPT_PERGUNTAS = Path.of("prompts/gerar-perguntas.md");
    private static final Path PASTA_SAIDA = Path.of("cenarios/gerado");

    public static void main(String[] args) throws IOException, InterruptedException {
        String regra = Files.readString(Path.of("REGRA.md"));
        String promptCenarios = montar(PROMPT_CENARIOS, regra);
        String promptPerguntas = montar(PROMPT_PERGUNTAS, regra);

        if (args.length > 0 && args[0].equals("--mostrar-prompt")) {
            System.out.println("===== " + PROMPT_CENARIOS + " =====\n" + promptCenarios);
            System.out.println("===== " + PROMPT_PERGUNTAS + " =====\n" + promptPerguntas);
            return;
        }

        String chave = System.getenv("ANTHROPIC_API_KEY");
        if (chave == null || chave.isBlank()) {
            System.err.println("Defina a variável de ambiente ANTHROPIC_API_KEY para chamar a IA.");
            System.err.println("Para ver os prompts sem chamar a IA: GeradorCenarios --mostrar-prompt");
            System.exit(2);
        }
        String modelo = System.getenv().getOrDefault("MODELO_IA", MODELO_PADRAO);
        ClienteIA ia = new ClienteIA(chave, modelo);

        String csv;
        String perguntas;
        try {
            System.out.println("Pedindo cenários de fronteira para " + modelo + "...");
            csv = tirarBlocoDeCodigo(ia.perguntar(promptCenarios));
            System.out.println("Pedindo perguntas sobre a regra...");
            perguntas = tirarBlocoDeCodigo(ia.perguntar(promptPerguntas));
        } catch (IOException e) {
            System.err.println("Falha ao chamar a IA. Nada foi gravado.");
            System.err.println(e.getMessage());
            System.exit(1);
            return;
        }
        Files.createDirectories(PASTA_SAIDA);
        Files.writeString(PASTA_SAIDA.resolve("cenarios.csv"), csv + "\n");
        Files.writeString(PASTA_SAIDA.resolve("perguntas-sobre-a-regra.md"), perguntas + "\n");

        String agora = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"))
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        Files.writeString(PASTA_SAIDA.resolve("geracao.txt"),
                "Gerado por IA em " + agora + " (horário de Brasília)\n"
                        + "Modelo: " + modelo + "\n"
                        + "Prompts: " + PROMPT_CENARIOS + " e " + PROMPT_PERGUNTAS + "\n"
                        + "Entrada: REGRA.md\n"
                        + "Status: NÃO REVISADO. Leia antes de copiar para cenarios/.\n");

        System.out.println();
        System.out.println("Pronto: os cenários e as perguntas estão em " + PASTA_SAIDA + "/");
        // a mesma validação que a Fronteira faz antes de rodar, para a pessoa já saber o que a IA errou
        try {
            LeitorCenarios.Leitura leitura = LeitorCenarios.ler(csv.lines().toList());
            System.out.println("Validação automática: " + leitura.validos().size() + " cenários válidos, "
                    + leitura.rejeitados().size() + " rejeitados.");
            for (LeitorCenarios.Rejeicao r : leitura.rejeitados()) {
                System.out.println("  linha " + r.linha() + ": " + String.join("; ", r.motivos()));
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Atenção: a IA errou o formato do arquivo inteiro: " + e.getMessage());
        }
        System.out.println("Próximos passos:");
        System.out.println("  1. Leia os cenários e as perguntas. A validação confere o formato, não o sentido: descarte o que não fizer sentido.");
        System.out.println("  2. Teste os cenários novos sem mexer nos oficiais:");
        System.out.println("     java -cp out Fronteira legado " + PASTA_SAIDA + "/cenarios.csv " + PASTA_SAIDA + "/relatorio.txt");
        System.out.println("  3. Se aprovar, copie para cenarios/ e registre a revisão em cenarios/geracao-ia.md.");
    }

    /** Lê o arquivo de prompt e coloca o texto da regra no lugar de {{REGRA}}. */
    private static String montar(Path arquivo, String regra) throws IOException {
        return Files.readString(arquivo).replace("{{REGRA}}", regra.strip());
    }

    /** Às vezes a IA embrulha a resposta em ``` mesmo quando pedimos que não. Aqui tiramos isso. */
    static String tirarBlocoDeCodigo(String texto) {
        String t = texto.strip();
        if (t.startsWith("```")) {
            int fimDaPrimeiraLinha = t.indexOf('\n');
            t = fimDaPrimeiraLinha < 0 ? "" : t.substring(fimDaPrimeiraLinha + 1);
        }
        if (t.endsWith("```")) {
            t = t.substring(0, t.length() - 3);
        }
        return t.strip();
    }
}