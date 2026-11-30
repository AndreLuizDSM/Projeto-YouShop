import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Um mutante é uma cópia do SistemaCorrigido com UM bug plantado de propósito.
 *
 * Serve para medir os cenários, e não o sistema: se um conjunto de cenários não percebe
 * que o sistema foi trocado por uma versão com bug, esse conjunto não protege ninguém.
 * Os bugs abaixo não são aleatórios: são erros que acontecem de verdade em código de dinheiro.
 */
public record Mutante(String id, String descricao, SistemaComissao sistema) {

    private static final BigDecimal TAXA = new BigDecimal("0.10");
    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

    public static List<Mutante> todos() {
        return List.of(
                new Mutante("M01", "mês de apuração calculado em UTC",
                        v -> resultado(v, mesEm(v, ZoneOffset.UTC), comissao(emReais(v), RoundingMode.HALF_UP))),

                new Mutante("M02", "fuso fixo UTC-3 no lugar de America/Sao_Paulo (o \"conserto\" rápido do M01)",
                        v -> resultado(v, mesEm(v, ZoneOffset.ofHours(-3)), comissao(emReais(v), RoundingMode.HALF_UP))),

                new Mutante("M03", "corta os centavos (DOWN) em vez de arredondar de meio para cima",
                        v -> resultado(v, mesEm(v, BRASILIA), comissao(emReais(v), RoundingMode.DOWN))),

                new Mutante("M04", "arredondamento bancário (HALF_EVEN), padrão em várias linguagens",
                        v -> resultado(v, mesEm(v, BRASILIA), comissao(emReais(v), RoundingMode.HALF_EVEN))),

                new Mutante("M05", "meio centavo arredondado para baixo (HALF_DOWN)",
                        v -> resultado(v, mesEm(v, BRASILIA), comissao(emReais(v), RoundingMode.HALF_DOWN))),

                new Mutante("M06", "arredonda a conversão para centavos antes de calcular a comissão",
                        v -> resultado(v, mesEm(v, BRASILIA),
                                comissao(emReais(v).setScale(2, RoundingMode.HALF_UP), RoundingMode.HALF_UP))),

                new Mutante("M07", "guarda a cotação com 2 casas (como uma coluna DECIMAL(10,2))",
                        v -> resultado(v, mesEm(v, BRASILIA),
                                comissao(v.valor().multiply(v.cotacaoParaReal().setScale(2, RoundingMode.HALF_UP)), RoundingMode.HALF_UP))),

                new Mutante("M08", "ignora a cotação e trata dólar como real",
                        v -> resultado(v, mesEm(v, BRASILIA), comissao(v.valor(), RoundingMode.HALF_UP))),

                new Mutante("M09", "faz a conta em double (ponto flutuante de 64 bits)",
                        v -> {
                            double conta = v.valor().doubleValue() * v.cotacaoParaReal().doubleValue() * 0.10;
                            return resultado(v, mesEm(v, BRASILIA), BigDecimal.valueOf(conta).setScale(2, RoundingMode.HALF_UP));
                        }),

                new Mutante("M10", "faz a conta em float (32 bits), como uma coluna FLOAT no banco",
                        v -> {
                            float conta = v.valor().floatValue() * v.cotacaoParaReal().floatValue() * 0.10f;
                            return resultado(v, mesEm(v, BRASILIA), new BigDecimal(Float.toString(conta)).setScale(2, RoundingMode.HALF_UP));
                        }),

                new Mutante("M11", "taxa de 1% em vez de 10% (bug óbvio, para comparação)",
                        v -> resultado(v, mesEm(v, BRASILIA),
                                emReais(v).multiply(new BigDecimal("0.01")).setScale(2, RoundingMode.HALF_UP))));
    }

    private static String mesEm(Venda v, ZoneId fuso) {
        return YearMonth.from(v.instante().atZone(fuso)).toString();
    }

    private static BigDecimal emReais(Venda v) {
        return v.valor().multiply(v.cotacaoParaReal());
    }

    private static BigDecimal comissao(BigDecimal valorEmReais, RoundingMode arredondamento) {
        return valorEmReais.multiply(TAXA).setScale(2, arredondamento);
    }

    private static ResultadoComissao resultado(Venda v, String mes, BigDecimal comissao) {
        return new ResultadoComissao(v.id(), mes, comissao);
    }
}