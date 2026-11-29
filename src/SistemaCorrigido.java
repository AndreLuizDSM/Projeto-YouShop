import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.ZoneId;

/**
 * Versão CORRIGIDA do sistema de comissão, depois que a Fronteira apontou os dois bugs
 * do SistemaLegado.
 */
public class SistemaCorrigido implements SistemaComissao {

    private static final BigDecimal TAXA = new BigDecimal("0.10");
    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

    @Override
    public ResultadoComissao calcular(Venda venda) {
        // CORREÇÃO 1: o mês de apuração é o do horário de Brasília (item 4 da regra)
        YearMonth mes = YearMonth.from(venda.instante().atZone(BRASILIA));

        BigDecimal valorEmReais = venda.valor().multiply(venda.cotacaoParaReal());

        // CORREÇÃO 2: arredonda de meio para cima (item 3 da regra)
        BigDecimal comissao = valorEmReais.multiply(TAXA).setScale(2, RoundingMode.HALF_UP);

        return new ResultadoComissao(venda.id(), mes.toString(), comissao);
    }
}