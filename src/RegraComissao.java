import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.ZoneId;

/**
 * A regra de REGRA.md escrita como código, linha a linha.
 * É ela que diz qual resultado é o CORRETO. Quem decide se o sistema acertou
 * é este código determinístico, nunca a IA.
 * Foi escrita uma única vez e precisa ser revisada por uma pessoa.
 */
public class RegraComissao {

    // item 1 da regra: 10% do valor da venda
    private static final BigDecimal TAXA = new BigDecimal("0.10");

    // item 4 da regra: o mês é o do horário de Brasília
    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

    public ResultadoComissao esperado(Venda venda) {
        YearMonth mes = YearMonth.from(venda.instante().atZone(BRASILIA));

        // item 2: converte pela cotação da venda, sem arredondar
        BigDecimal valorEmReais = venda.valor().multiply(venda.cotacaoParaReal());

        // item 3: arredonda a comissão para centavos, de meio para cima, venda a venda
        BigDecimal comissao = valorEmReais.multiply(TAXA).setScale(2, RoundingMode.HALF_UP);

        return new ResultadoComissao(venda.id(), mes.toString(), comissao);
    }
}