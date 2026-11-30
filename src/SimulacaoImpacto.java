import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Passo 4: quanto os dois bugs do SistemaLegado custariam num ano de vendas?
 *
 * Gera um ano de vendas SINTÉTICAS (nenhum dado real) e compara o SistemaLegado com o SistemaCorrigido.
 * Todas as premissas estão no topo do relatório e podem ser trocadas aqui. A semente é fixa,
 * então qualquer pessoa que rodar vê exatamente os mesmos números.
 *
 * Grava o resultado em relatorio-impacto.txt.
 */
public class SimulacaoImpacto {

    // ===== Premissas (todas inventadas, para a simulação) =====
    private static final int VENDAS = 100_000;
    private static final int CREATORS = 1_000;
    private static final int ANO = 2026;
    private static final double PARTE_EM_DOLAR = 0.10;
    private static final double PARTE_PRECO_DE_TABELA = 0.60;
    private static final long SEMENTE = 2027;

    /** Preços redondos, como os de produtos digitais e de lojas. O resto das vendas tem centavos quebrados (cupom, desconto). */
    private static final String[] PRECOS_DE_TABELA = {
            "47.00", "97.00", "197.00", "297.00", "497.00", "997.00", "59.90", "89.90", "129.90", "39.99", "59.99"};

    /** Peso de cada hora do dia em Brasília (0h a 23h). Pico à noite, como em lançamentos e redes sociais. */
    private static final int[] PESO_POR_HORA = {
            3, 2, 1, 1, 1, 1, 2, 3, 4, 5, 6, 6, 6, 6, 6, 6, 7, 8, 9, 11, 13, 13, 11, 7};

    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    public static void main(String[] args) throws IOException {
        Random aleatorio = new Random(SEMENTE);
        SistemaComissao legado = new SistemaLegado();
        SistemaComissao corrigido = new SistemaCorrigido();
        int somaPesos = 0;
        for (int peso : PESO_POR_HORA) {
            somaPesos += peso;
        }

        int vendasMesErrado = 0;
        int vendasViradaDeAno = 0;
        BigDecimal comissaoNoMesErrado = BigDecimal.ZERO;
        int vendasComCentavoCortado = 0;
        BigDecimal totalCortado = BigDecimal.ZERO;
        BigDecimal totalCorreto = BigDecimal.ZERO;
        BigDecimal[] cortadoPorCreator = new BigDecimal[CREATORS];
        Arrays.fill(cortadoPorCreator, BigDecimal.ZERO);
        Set<Integer> creatorsMesErrado = new HashSet<>();
        Set<Integer> creatorsAfetados = new HashSet<>();

        int diasNoAno = LocalDate.of(ANO, 12, 31).getDayOfYear();
        for (int i = 0; i < VENDAS; i++) {
            LocalDate dia = LocalDate.ofYearDay(ANO, 1 + aleatorio.nextInt(diasNoAno));
            int hora = sortearHora(aleatorio, somaPesos);
            LocalDateTime quandoEmBrasilia = dia.atTime(hora, aleatorio.nextInt(60), aleatorio.nextInt(60));

            boolean dolar = aleatorio.nextDouble() < PARTE_EM_DOLAR;
            BigDecimal valor;
            if (aleatorio.nextDouble() < PARTE_PRECO_DE_TABELA) {
                valor = new BigDecimal(PRECOS_DE_TABELA[aleatorio.nextInt(PRECOS_DE_TABELA.length)]);
            } else {
                valor = BigDecimal.valueOf(1_000 + aleatorio.nextInt(99_000), 2); // R$ 10,00 a R$ 999,99
            }
            if (dolar) {
                valor = valor.divide(new BigDecimal("5"), 2, RoundingMode.HALF_UP); // preço em dólar
            }
            BigDecimal cotacao = dolar ? BigDecimal.valueOf(50_000 + aleatorio.nextInt(7_000), 4) : BigDecimal.ONE; // 5,0000 a 5,6999
            int creator = aleatorio.nextInt(CREATORS);

            Venda venda = new Venda("S" + i, quandoEmBrasilia.atZone(BRASILIA).toInstant(), valor, dolar ? "USD" : "BRL", cotacao);
            ResultadoComissao errado = legado.calcular(venda);
            ResultadoComissao certo = corrigido.calcular(venda);
            totalCorreto = totalCorreto.add(certo.comissao());

            if (!errado.mesApuracao().equals(certo.mesApuracao())) {
                vendasMesErrado++;
                comissaoNoMesErrado = comissaoNoMesErrado.add(certo.comissao());
                creatorsMesErrado.add(creator);
                creatorsAfetados.add(creator);
                if (!errado.mesApuracao().startsWith(String.valueOf(ANO))) {
                    vendasViradaDeAno++;
                }
            }
            BigDecimal diferenca = certo.comissao().subtract(errado.comissao());
            if (diferenca.signum() != 0) {
                vendasComCentavoCortado++;
                totalCortado = totalCortado.add(diferenca);
                cortadoPorCreator[creator] = cortadoPorCreator[creator].add(diferenca);
                creatorsAfetados.add(creator);
            }
        }

        BigDecimal maiorPerdaCreator = BigDecimal.ZERO;
        int creatorsComCorte = 0;
        for (BigDecimal valor : cortadoPorCreator) {
            if (valor.signum() > 0) {
                creatorsComCorte++;
            }
            maiorPerdaCreator = maiorPerdaCreator.max(valor);
        }
        double porMilhao = 1_000_000.0 / VENDAS;

        StringBuilder r = new StringBuilder();
        r.append("=== FRONTEIRA | Simulação de impacto dos bugs do SistemaLegado ===\n\n");
        r.append("Premissas (dados sintéticos, nenhum dado real):\n");
        r.append("  ").append(fmt(VENDAS)).append(" vendas aprovadas em ").append(ANO).append(", espalhadas pelos dias do ano\n");
        r.append("  ").append(fmt(CREATORS)).append(" creators, cada venda de um creator sorteado\n");
        r.append("  horário com pico à noite (das 19h às 22h em Brasília)\n");
        r.append("  ").append(pct(PARTE_PRECO_DE_TABELA)).append(" com preço de tabela (R$ 47,00, R$ 97,00, R$ 89,90...), o resto com centavos quebrados\n");
        r.append("  ").append(pct(PARTE_EM_DOLAR)).append(" em dólar, com cotação de 5,0000 a 5,6999\n");
        r.append("  semente ").append(SEMENTE).append(": quem rodar de novo vê os mesmos números\n\n");

        r.append("Bug 1: mês de apuração em UTC\n");
        r.append("  Vendas no mês errado:          ").append(fmt(vendasMesErrado)).append(" (").append(pct(vendasMesErrado / (double) VENDAS)).append(" das vendas)\n");
        r.append("  Comissão paga no mês errado:   R$ ").append(dinheiro(comissaoNoMesErrado)).append("\n");
        r.append("  Delas, caíram no ano seguinte: ").append(fmt(vendasViradaDeAno)).append(" (noite de 31/12, entram no ano fiscal errado)\n");
        r.append("  Creators com algum mês errado: ").append(fmt(creatorsMesErrado.size())).append(" de ").append(fmt(CREATORS)).append("\n");
        r.append("  O dinheiro não some: é pago no mês errado. Isso quebra o fechamento mensal, metas e bônus por mês,\n");
        r.append("  e a conciliação entre o relatório do creator e o pagamento.\n\n");

        r.append("Bug 2: centavos cortados (DOWN em vez de HALF_UP)\n");
        r.append("  Vendas com comissão menor:     ").append(fmt(vendasComCentavoCortado)).append(" (").append(pct(vendasComCentavoCortado / (double) VENDAS)).append(" das vendas)\n");
        r.append("  Total pago a menos:            R$ ").append(dinheiro(totalCortado)).append(" de R$ ").append(dinheiro(totalCorreto)).append(" devidos\n");
        r.append("  Creators que receberam menos:  ").append(fmt(creatorsComCorte)).append(" de ").append(fmt(CREATORS)).append("\n");
        r.append("  Maior perda de um creator:     R$ ").append(dinheiro(maiorPerdaCreator)).append(" no ano\n");
        r.append("  O valor é pequeno, mas é sempre contra o creator, e qualquer um que confira a própria planilha encontra.\n\n");

        r.append("Os dois bugs juntos\n");
        r.append("  Creators afetados por algum dos dois: ").append(fmt(creatorsAfetados.size())).append(" de ").append(fmt(CREATORS))
                .append(" (").append(pct(creatorsAfetados.size() / (double) CREATORS)).append(")\n\n");

        r.append("Em escala (proporção simples, mesmas premissas), a cada 1 milhão de vendas:\n");
        r.append("  cerca de ").append(fmt(Math.round(vendasMesErrado * porMilhao))).append(" vendas no mês errado e R$ ")
                .append(dinheiro(totalCortado.multiply(BigDecimal.valueOf(porMilhao)))).append(" pagos a menos aos creators.\n");
        r.append("Nenhum dos dois bugs gera erro, alerta ou log. Sem a Fronteira, eles só aparecem quando alguém reclama.\n");

        System.out.print(r);
        Files.writeString(Path.of("relatorio-impacto.txt"), r.toString());
    }

    private static int sortearHora(Random aleatorio, int somaPesos) {
        int sorteio = aleatorio.nextInt(somaPesos);
        for (int hora = 0; hora < PESO_POR_HORA.length; hora++) {
            sorteio -= PESO_POR_HORA[hora];
            if (sorteio < 0) {
                return hora;
            }
        }
        return 23;
    }

    private static String fmt(long n) {
        return String.format(PT_BR, "%,d", n);
    }

    private static String pct(double fracao) {
        return String.format(PT_BR, "%.1f%%", fracao * 100);
    }

    private static String dinheiro(BigDecimal valor) {
        return String.format(PT_BR, "%,.2f", valor.setScale(2, RoundingMode.HALF_UP));
    }
}