import java.math.BigDecimal;

/** O que o sistema calculou para uma venda: em qual mês ela entrou e quanto o creator recebe. */
public record ResultadoComissao(String vendaId, String mesApuracao, BigDecimal comissao) {
}