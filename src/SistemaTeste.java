import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Passo 1: roda o sistema com vendas comuns. Tudo parece funcionar. */
public class SistemaTeste {

    public static void main(String[] args) {
        SistemaComissao sistema = new SistemaComissao();

        List<Venda> vendas = List.of(
                new Venda("V001", Instant.parse("2026-11-10T17:00:00Z"), new BigDecimal("100.00"), "BRL", BigDecimal.ONE),
                new Venda("V002", Instant.parse("2026-11-15T13:00:00Z"), new BigDecimal("50.00"), "USD", new BigDecimal("5.40")),
                new Venda("V003", Instant.parse("2026-11-20T18:30:00Z"), new BigDecimal("89.90"), "BRL", BigDecimal.ONE));

        System.out.println("Comissões calculadas pelo sistema:");
        for (Venda venda : vendas) {
            ResultadoComissao r = sistema.calcular(venda);
            System.out.println(r.vendaId() + " | mês " + r.mesApuracao() + " | comissão R$ " + r.comissao());
        }
    }
}