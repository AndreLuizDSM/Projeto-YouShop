import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Passo 3: mede a qualidade dos cenários com teste de mutantes.
 *
 * Para cada conjunto de cenários e cada mutante (uma cópia do sistema com um bug plantado),
 * roda todos os cenários. O conjunto "mata" o mutante quando pelo menos um cenário diverge
 * da RegraComissao. Quanto mais mutantes um conjunto mata, mais bugs reais ele pegaria.
 *
 * Conjuntos comparados:
 *   vendas comuns   3 vendas do tipo que costuma estar nos testes (cenarios/vendas-comuns.csv)
 *   rodada 1        os 15 cenários da primeira geração pela IA (cenarios/historico/cenarios-rodada-1.csv)
 *   atual           os cenários aprovados hoje (cenarios/cenarios.csv)
 *
 * Grava o resultado em relatorio-mutantes.txt.
 */
public class TesteMutantes {

    private record Conjunto(String nome, List<Cenario> cenarios) {
    }

    public static void main(String[] args) throws IOException {
        List<Conjunto> conjuntos = List.of(
                carregar("vendas comuns", "cenarios/vendas-comuns.csv"),
                carregar("rodada 1", "cenarios/historico/cenarios-rodada-1.csv"),
                carregar("atual", "cenarios/cenarios.csv"));
        List<Mutante> mutantes = Mutante.todos();
        RegraComissao regra = new RegraComissao();

        // Controle: o sistema correto tem que passar em tudo. Se não passar, o placar não vale nada,
        // porque um cenário que diverge sempre "mataria" qualquer mutante.
        SistemaComissao corrigido = new SistemaCorrigido();
        for (Conjunto conjunto : conjuntos) {
            String falha = primeiroQueDiverge(conjunto.cenarios(), corrigido, regra);
            if (falha != null) {
                System.err.println("O SistemaCorrigido diverge no cenário " + falha + " do conjunto "
                        + conjunto.nome() + ". Corrija isso antes de medir os mutantes.");
                System.exit(2);
            }
        }

        int larguraMutante = mutantes.stream().mapToInt(m -> m.id().length() + 1 + m.descricao().length()).max().orElse(10);
        int larguraColuna = 16;

        StringBuilder r = new StringBuilder();
        r.append("=== FRONTEIRA | Teste de mutantes ===\n");
        r.append("Cada mutante é uma cópia do SistemaCorrigido com UM bug plantado de propósito.\n");
        r.append("Um conjunto de cenários mata o mutante quando pelo menos um cenário diverge da RegraComissao.\n");
        r.append("Entre parênteses: o primeiro cenário que pegou o bug.\n");
        r.append("Controle: o SistemaCorrigido passa em todos os conjuntos.\n\n");

        r.append(ajustar("Mutante", larguraMutante));
        for (Conjunto conjunto : conjuntos) {
            r.append(" | ").append(ajustar(conjunto.nome() + " (" + conjunto.cenarios().size() + ")", larguraColuna));
        }
        r.append("\n").append("-".repeat(larguraMutante + conjuntos.size() * (larguraColuna + 3))).append("\n");

        int[] mortos = new int[conjuntos.size()];
        List<Mutante> sobreviventesNoAtual = new ArrayList<>();
        for (Mutante m : mutantes) {
            r.append(ajustar(m.id() + " " + m.descricao(), larguraMutante));
            for (int i = 0; i < conjuntos.size(); i++) {
                String assassino = primeiroQueDiverge(conjuntos.get(i).cenarios(), m.sistema(), regra);
                if (assassino != null) {
                    mortos[i]++;
                }
                r.append(" | ").append(ajustar(assassino != null ? "morto (" + assassino + ")" : "SOBREVIVE", larguraColuna));
                if (assassino == null && i == conjuntos.size() - 1) {
                    sobreviventesNoAtual.add(m);
                }
            }
            r.append("\n");
        }

        r.append("\nPlacar (mutantes mortos):\n");
        for (int i = 0; i < conjuntos.size(); i++) {
            Conjunto c = conjuntos.get(i);
            r.append("  ").append(ajustar(c.nome() + " (" + c.cenarios().size() + " cenários)", 28)).append(mortos[i])
                    .append(" de ").append(mutantes.size())
                    .append(" (").append(Math.round(100.0 * mortos[i] / mutantes.size())).append("%)\n");
        }

        r.append("\nSobreviventes no conjunto atual: ");
        if (sobreviventesNoAtual.isEmpty()) {
            r.append("nenhum.\n");
            r.append("Isso não prova que não existe bug que escape: prova que estes ").append(mutantes.size())
                    .append(" erros conhecidos são pegos. Um bug novo pede um mutante novo.\n");
        } else {
            r.append(sobreviventesNoAtual.size()).append("\n");
            for (Mutante m : sobreviventesNoAtual) {
                r.append("  ").append(m.id()).append(" ").append(m.descricao())
                        .append(": nenhum cenário pega esse bug. É o próximo caso que a IA (ou uma pessoa) precisa imaginar.\n");
            }
        }

        System.out.print(r);
        Files.writeString(Path.of("relatorio-mutantes.txt"), r.toString());
    }

    private static Conjunto carregar(String nome, String arquivo) throws IOException {
        LeitorCenarios.Leitura leitura;
        try {
            leitura = LeitorCenarios.ler(Path.of(arquivo));
        } catch (IllegalArgumentException e) {
            System.err.println("Problema no arquivo " + arquivo + ": " + e.getMessage());
            System.exit(2);
            return null;
        }
        if (!leitura.rejeitados().isEmpty()) {
            System.err.println("Aviso: " + leitura.rejeitados().size() + " linha(s) rejeitada(s) em " + arquivo + " não entram na medição.");
        }
        return new Conjunto(nome, leitura.validos());
    }

    /** Devolve o id do primeiro cenário em que o sistema diverge da regra, ou null se todos baterem. */
    private static String primeiroQueDiverge(List<Cenario> cenarios, SistemaComissao sistema, RegraComissao regra) {
        for (Cenario c : cenarios) {
            ResultadoComissao esperado = regra.esperado(c.venda());
            ResultadoComissao obtido = sistema.calcular(c.venda());
            if (!esperado.mesApuracao().equals(obtido.mesApuracao())
                    || esperado.comissao().compareTo(obtido.comissao()) != 0) {
                return c.id();
            }
        }
        return null;
    }

    private static String ajustar(String texto, int largura) {
        return texto.length() >= largura ? texto : texto + " ".repeat(largura - texto.length());
    }
}