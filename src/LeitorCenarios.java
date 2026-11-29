import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Lê o arquivo cenarios.csv (separador ponto e vírgula) e devolve a lista de cenários. */
public class LeitorCenarios {

    public static List<Cenario> ler(Path arquivo) throws IOException {
        List<String> linhas = Files.readAllLines(arquivo);
        List<Cenario> cenarios = new ArrayList<>();

        // a primeira linha é o cabeçalho, por isso começamos da segunda
        for (String linha : linhas.subList(1, linhas.size())) {
            if (linha.isBlank()) {
                continue;
            }
            String[] c = linha.split(";", 7);
            Venda venda = new Venda(c[0], Instant.parse(c[1]), new BigDecimal(c[2]), c[3], new BigDecimal(c[4]));
            cenarios.add(new Cenario(c[0], c[5], c[6], venda));
        }
        return cenarios;
    }
}