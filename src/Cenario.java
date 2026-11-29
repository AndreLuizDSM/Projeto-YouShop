/** Um cenário lido do arquivo cenarios.csv: a venda de entrada e a explicação do que ele testa. */
public record Cenario(String id, String categoria, String descricao, Venda venda) {
}