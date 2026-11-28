import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.ZoneOffset;

/**
 * Sistema de exemplo que calcula a comissão do creator.
 *
 * ATENÇÃO: este código contém DOIS BUGS INTENCIONAIS, escritos de propósito
 * para a demonstração da Fronteira. Nenhum dos dois gera erro: o sistema
 * continua "funcionando", mas em alguns casos o resultado fica errado.
 */
public class SistemaComissao {

    private static final BigDecimal TAXA = new BigDecimal("0.10");

    public ResultadoComissao calcular(Venda venda) {
        // BUG INTENCIONAL 1: o mês é definido em UTC, e a regra manda usar o horário de Brasília.
        YearMonth mes = YearMonth.from(venda.instante().atZone(ZoneOffset.UTC));

        BigDecimal valorEmReais = venda.valor().multiply(venda.cotacaoParaReal());

        // BUG INTENCIONAL 2: o arredondamento corta os centavos (DOWN), e a regra manda arredondar de meio para cima.
        BigDecimal comissao = valorEmReais.multiply(TAXA).setScale(2, RoundingMode.DOWN);

        return new ResultadoComissao(venda.id(), mes.toString(), comissao);
    }
}