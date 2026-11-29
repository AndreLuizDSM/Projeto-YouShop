/**
 * Qualquer sistema que calcula a comissão de um creator.
 *
 * A Fronteira não sabe qual implementação está testando: ela só chama calcular()
 * e compara com a RegraComissao. Por isso o mesmo executor serve para a versão
 * com bugs (SistemaLegado) e para a versão corrigida (SistemaCorrigido).
 */
public interface SistemaComissao {

    ResultadoComissao calcular(Venda venda);
}