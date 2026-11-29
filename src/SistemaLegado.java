import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.ZoneOffset;

/**
 * Versão ANTIGA do sistema de comissão, mantida de propósito para a demonstração.
 *
 * Contém DOIS BUGS INTENCIONAIS. Nenhum dos dois gera erro: o sistema continua
 * "funcionando" e acerta as vendas comuns, mas erra nos casos de fronteira.
 *   1. o mês de apuração é calculado em UTC, e a regra manda usar o horário de Brasília;
 *   2. a comissão é cortada (DOWN), e a regra manda arredondar de meio para cima (HALF_UP).
 */
public class SistemaLegado implements SistemaComissao {

    private static final BigDecimal TAXA = new BigDecimal("0.10");

    @Override
    public ResultadoComissao calcular(Venda venda) {
        // BUG INTENCIONAL 1: o mês é definido em UTC, e não no horário de Brasília (item 4 da regra)
        YearMonth mes = YearMonth.from(venda.instante().atZone(ZoneOffset.UTC));

        BigDecimal valorEmReais = venda.valor().multiply(venda.cotacaoParaReal());

        // BUG INTENCIONAL 2: corta os centavos (DOWN) em vez de arredondar de meio para cima (item 3 da regra)
        BigDecimal comissao = valorEmReais.multiply(TAXA).setScale(2, RoundingMode.DOWN);

        return new ResultadoComissao(venda.id(), mes.toString(), comissao);
    }
}