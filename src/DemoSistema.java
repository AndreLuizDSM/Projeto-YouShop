import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Passo 1: roda as duas versões do sistema com vendas comuns, do tipo que costuma estar nos testes.
 * As duas dão exatamente o mesmo resultado. Olhando só para isso, ninguém desconfia do SistemaLegado.
 */
public class DemoSistema {

    public static void main(String[] args) {
        SistemaComissao legado = new SistemaLegado();
        SistemaComissao corrigido = new SistemaCorrigido();

        List<Venda> vendas = List.of(
                new Venda("V001", Instant.parse("2026-11-10T17:00:00Z"), new BigDecimal("100.00"), "BRL", BigDecimal.ONE),
                new Venda("V002", Instant.parse("2026-11-15T13:00:00Z"), new BigDecimal("50.00"), "USD", new BigDecimal("5.40")),
                new Venda("V003", Instant.parse("2026-11-20T18:30:00Z"), new BigDecimal("89.90"), "BRL", BigDecimal.ONE));

        System.out.println("Vendas comuns: SistemaLegado x SistemaCorrigido");
        for (Venda venda : vendas) {
            ResultadoComissao a = legado.calcular(venda);
            ResultadoComissao b = corrigido.calcular(venda);
            boolean iguais = a.mesApuracao().equals(b.mesApuracao()) && a.comissao().compareTo(b.comissao()) == 0;
            System.out.println(venda.id()
                    + " | legado: mês " + a.mesApuracao() + ", R$ " + a.comissao()
                    + " | corrigido: mês " + b.mesApuracao() + ", R$ " + b.comissao()
                    + (iguais ? " | iguais" : " | DIFERENTES"));
        }
        System.out.println();
        System.out.println("Tudo igual. Agora rode a Fronteira contra o legado: java -cp out Fronteira legado");
    }
}