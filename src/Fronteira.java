import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Passo 2: executor da Fronteira.
 * Para cada cenário gerado pela IA, calcula o resultado CORRETO (RegraComissao)
 * e o resultado do SISTEMA escolhido, compara os dois e imprime o relatório.
 *
 * Uso: Fronteira [legado|corrigido] [arquivo de cenários] [arquivo do relatório]
 *   legado     testa o SistemaLegado (com bugs) e grava relatorio-antes.txt
 *   corrigido  testa o SistemaCorrigido e grava relatorio.txt (padrão)
 *
 * Antes de rodar, cada linha do arquivo é validada pelo LeitorCenarios. Linhas inválidas
 * não rodam e aparecem no relatório como [REJEITADO].
 *
 * Código de saída: 0 sem divergências, 1 com divergências, 2 arquivo inválido ou sem nenhum cenário válido.


 * Uso: Fronteira [legado|corrigido|exemplo] [arquivo de cenários] [arquivo do relatório]
 *   legado     testa o SistemaLegado (com bugs) e grava relatorio-antes.txt
 *   corrigido  testa o SistemaCorrigido e grava relatorio.txt (padrão)
 *   exemplo    roda o arquivo com erros típicos de IA, para mostrar a validação
 */
public class Fronteira {

    public static void main(String[] args) throws IOException {
        String qual = args.length > 0 ? args[0].toLowerCase() : "corrigido";
        SistemaComissao sistema;
        String saidaPadrao;
        String csvPadrao = "cenarios/cenarios.csv";
        switch (qual) {
            case "legado" -> {
                sistema = new SistemaLegado();
                saidaPadrao = "relatorio-antes.txt";
            }
            case "corrigido" -> {
                sistema = new SistemaCorrigido();
                saidaPadrao = "relatorio.txt";
            }
            case "exemplo" -> {
                sistema = new SistemaLegado();
                csvPadrao = "cenarios/exemplos/cenarios-com-erros.csv";
                saidaPadrao = "cenarios/exemplos/relatorio-com-erros.txt";
            }
            default -> {
                System.err.println("Opção desconhecida: " + args[0] + ". Use legado, corrigido ou exemplo.");
                System.exit(2);
                return;
            }
        }
        Path csv = Path.of(args.length > 1 ? args[1] : csvPadrao);
        Path saida = Path.of(args.length > 2 ? args[2] : saidaPadrao);

        RegraComissao regra = new RegraComissao();
        LeitorCenarios.Leitura leitura;
        try {
            leitura = LeitorCenarios.ler(csv);
        } catch (IllegalArgumentException e) {
            System.err.println("Arquivo de cenários inválido (" + csv + "): " + e.getMessage());
            System.exit(2);
            return;
        }
        List<Cenario> cenarios = leitura.validos();
        List<LeitorCenarios.Rejeicao> rejeitados = leitura.rejeitados();

        StringBuilder detalhes = new StringBuilder();
        List<String> corretos = new ArrayList<>();
        Map<String, int[]> porCategoria = new LinkedHashMap<>(); // categoria -> {total, divergentes}
        int divergentes = 0;

        for (Cenario c : cenarios) {
            ResultadoComissao esperado = regra.esperado(c.venda());
            ResultadoComissao obtido = sistema.calcular(c.venda());

            boolean mesDiferente = !esperado.mesApuracao().equals(obtido.mesApuracao());
            boolean valorDiferente = esperado.comissao().compareTo(obtido.comissao()) != 0;

            int[] contagem = porCategoria.computeIfAbsent(c.categoria(), k -> new int[2]);
            contagem[0]++;

            if (mesDiferente || valorDiferente) {
                divergentes++;
                contagem[1]++;
                detalhes.append(descrever(c, esperado, obtido, mesDiferente, valorDiferente));
            } else {
                corretos.add(c.id());
            }
        }

        StringBuilder relatorio = new StringBuilder();
        relatorio.append("=== FRONTEIRA | Relatório de divergências ===\n");
        relatorio.append("Sistema testado: ").append(sistema.getClass().getSimpleName()).append("\n");
        relatorio.append("Cenários lidos: ").append(cenarios.size() + rejeitados.size())
                .append(" | rejeitados na leitura: ").append(rejeitados.size()).append("\n");
        relatorio.append("Cenários executados: ").append(cenarios.size())
                .append(" | corretos: ").append(corretos.size())
                .append(" | divergentes: ").append(divergentes).append("\n\n");
        for (LeitorCenarios.Rejeicao r : rejeitados) {
            relatorio.append("[REJEITADO] linha ").append(r.linha()).append(" (não foi executado)\n");
            relatorio.append("  Conteúdo:    ").append(r.conteudo()).append("\n");
            for (String motivo : r.motivos()) {
                relatorio.append("  Motivo:      ").append(motivo).append("\n");
            }
            relatorio.append("\n");
        }
        relatorio.append(detalhes);
        relatorio.append("Corretos: ").append(corretos.isEmpty() ? "nenhum" : String.join(", ", corretos)).append("\n\n");
        relatorio.append("Divergências por categoria:\n");
        porCategoria.forEach((categoria, n) ->
                relatorio.append("  ").append(categoria).append(": ").append(n[1]).append(" de ").append(n[0]).append("\n"));
        String resultado;
        if (cenarios.isEmpty()) {
            resultado = "SEM CENÁRIOS VÁLIDOS (nada foi testado)";
        } else if (divergentes > 0) {
            resultado = "REPROVADO (há divergências)";
        } else if (!rejeitados.isEmpty()) {
            resultado = "APROVADO, mas " + rejeitados.size() + " cenário(s) foram rejeitados e não rodaram";
        } else {
            resultado = "APROVADO";
        }
        relatorio.append("\nResultado: ").append(resultado).append("\n");

        System.out.print(relatorio);
        Files.writeString(saida, relatorio.toString());

        // saída diferente de zero avisa uma esteira de publicação de que há problema
        if (cenarios.isEmpty()) {
            System.exit(2);
        }
        if (divergentes > 0) {
            System.exit(1);
        }
    }

    private static String descrever(Cenario c, ResultadoComissao esperado, ResultadoComissao obtido,
                                    boolean mesDiferente, boolean valorDiferente) {
        Venda v = c.venda();
        StringBuilder s = new StringBuilder();
        s.append("[DIVERGE] ").append(c.id()).append(" (").append(c.categoria()).append(")\n");
        s.append("  O que testa: ").append(c.descricao()).append("\n");
        s.append("  Entrada:     ").append(v.instante()).append(" | ").append(v.valor()).append(" ")
                .append(v.moeda()).append(" | cotação ").append(v.cotacaoParaReal()).append("\n");
        s.append("  Esperado:    mês ").append(esperado.mesApuracao()).append(" | comissão R$ ").append(esperado.comissao()).append("\n");
        s.append("  Obtido:      mês ").append(obtido.mesApuracao()).append(" | comissão R$ ").append(obtido.comissao()).append("\n");
        if (mesDiferente) {
            s.append("  Diferença:   mês de apuração diferente (provável problema de fuso horário)\n");
        }
        if (valorDiferente) {
            s.append("  Diferença:   comissão diferente em R$ ")
                    .append(esperado.comissao().subtract(obtido.comissao()))
                    .append(" (provável problema de arredondamento ou conversão)\n");
        }
        s.append("\n");
        return s.toString();
    }
}