import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.ZoneId;

/**
 * Sistema de exemplo que calcula a comissão do creator.
 *
 * Esta é a versão CORRIGIDA. A versão anterior, que está no histórico do Git,
 * tinha dois bugs intencionais, escritos de propósito para a demonstração da Fronteira:
 *   1. o mês de apuração era calculado em UTC, e não no horário de Brasília;
 *   2. a comissão era arredondada com DOWN (cortava os centavos), e não com HALF_UP.
 */
public class SistemaComissao {

    private static final BigDecimal TAXA = new BigDecimal("0.10");
    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

    public ResultadoComissao calcular(Venda venda) {
        // CORREÇÃO 1: o mês de apuração é o do horário de Brasília (item 4 da regra)
        YearMonth mes = YearMonth.from(venda.instante().atZone(BRASILIA));

        BigDecimal valorEmReais = venda.valor().multiply(venda.cotacaoParaReal());

        // CORREÇÃO 2: arredonda de meio para cima (item 3 da regra)
        BigDecimal comissao = valorEmReais.multiply(TAXA).setScale(2, RoundingMode.HALF_UP);

        return new ResultadoComissao(venda.id(), mes.toString(), comissao);
    }
}