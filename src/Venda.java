import java.math.BigDecimal;
import java.time.Instant;

/**
 * Uma venda registrada na plataforma.
 * O instante é guardado em UTC (Instant), como a maioria dos sistemas faz.
 * Para vendas em reais, a cotação é 1.
 */
public record Venda(
        String id,
        Instant instante,
        BigDecimal valor,
        String moeda,
        BigDecimal cotacaoParaReal) {
}