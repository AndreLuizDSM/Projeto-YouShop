# Fronteira

**A IA propõe os casos de fronteira. O código executa e julga.**

Protótipo criado para o Desafio de Inovação do Programa de Estágio YouShop 2027.
Autor: André Luiz da Silva Miranda.

> **Aviso:** a regra de comissão deste repositório é um **exemplo fictício**, criado só para a demonstração.
> Não é a regra real da YouShop, e eu não conheço os sistemas internos da empresa.

## O problema

Quando uma plataforma passa a operar em mais de uma moeda e mais de um fuso horário, aparece uma família de bugs que **não gera erro nenhum**: a data de corte no fuso errado, o arredondamento de centavos, o formato de data diferente entre serviços. O sistema continua "saudável", mas a comissão sai errada, e alguém só descobre quando o creator reclama ou quando a conciliação manual encontra a diferença.

Vivi isso em um projeto meu: uma rotina CRON deixava de disparar tarefas por causa da divergência entre UTC e horário de Brasília, sem nenhum erro nos logs.

## A ideia

Ferramentas de IA costumam **opinar sobre o código**. A Fronteira usa a IA para **gerar prova executável**:

1. O `GeradorCenarios` manda a regra de negócio em linguagem natural (`REGRA.md`) para a IA, com os prompts versionados em `prompts/`. A IA **gera cenários de fronteira** e **perguntas que a regra deixa sem resposta**.
2. Uma **pessoa revisa** o que a IA gerou. Só o que for aprovado entra em `cenarios/cenarios.csv` e `cenarios/perguntas-sobre-a-regra.md`.
3. Antes de rodar, a Fronteira **valida cada linha** que a IA escreveu: número de colunas, data em UTC, moeda, cotação, ids repetidos, id que não combina com a categoria. Uma linha com erro vira `[REJEITADO]` no relatório, com o motivo, e não é executada. Um erro da IA nunca vira um falso "aprovado".
4. Um **executor determinístico** (`Fronteira.java`) roda cada cenário válido no sistema, recalcula o resultado correto por uma regra executável (`RegraComissao.java`) e compara.
5. O relatório mostra cada divergência com o cenário exato para reproduzir.

A IA imagina os casos. Quem confere é o código, e quem decide é uma pessoa. A IA **nunca calcula dinheiro**.

## Resultado

| | Cenários | Corretos | Divergentes |
|---|---|---|---|
| Antes da correção ([`relatorio-antes.txt`](relatorio-antes.txt)) | 15 | 5 | **10** |
| Depois da correção ([`relatorio.txt`](relatorio.txt))  | 15 | 15 | **0** |

O repositório guarda as duas versões do sistema lado a lado: o `SistemaLegado`, com dois bugs intencionais que não geram erro, e o `SistemaCorrigido`. Assim dá para ver o problema e a correção em dois comandos, sem voltar no histórico do Git.

Os dois bugs do `SistemaLegado`:

- **Fuso horário:** o mês de apuração era calculado em UTC, e a regra manda usar o horário de Brasília. Uma venda às 23h30 do dia 31/10 em Brasília entrava em novembro.
- **Arredondamento:** a comissão era cortada (`DOWN`) em vez de arredondada de meio para cima (`HALF_UP`). Uma venda de R$ 0,05 gerava comissão zero.

A demonstração (`DemoSistema`) roda vendas comuns nas duas versões, e os resultados são idênticos. Olhando só para isso, ninguém desconfia do legado. Só a Fronteira encontra o problema.

## Como rodar

Requisito: Java 21.

```
javac -d out src/*.java

java -cp out DemoSistema            # 1. vendas comuns: legado e corrigido dão o mesmo resultado
java -cp out Fronteira legado       # 2. cenários de fronteira no legado: 10 divergências
java -cp out Fronteira corrigido    # 3. os mesmos cenários no corrigido: 15 de 15 corretos
```

O relatório aparece no console e é gravado em `relatorio-antes.txt` (legado) ou `relatorio.txt` (corrigido). Sem argumento, a `Fronteira` testa o corrigido. Como uma esteira de publicação esperaria, o código de saída diz o que aconteceu: `0` sem divergências, `1` com divergências, `2` arquivo de cenários inválido ou sem nenhum cenário válido.

No IntelliJ IDEA: execute a classe `DemoSistema` e depois a `Fronteira`, passando `legado` ou `corrigido` em *Run > Edit Configurations > Program arguments*.

### Ver a validação em ação

O arquivo [`cenarios/exemplos/cenarios-com-erros.csv`](cenarios/exemplos/cenarios-com-erros.csv) junta erros típicos de uma IA (ponto e vírgula no texto, data sem fuso, vírgula decimal, moeda inventada, id repetido) com duas linhas válidas:

```
java -cp out Fronteira exemplo
```

As 10 linhas com erro são rejeitadas com o motivo, e as 2 válidas rodam normalmente. O resultado está em [`cenarios/exemplos/relatorio-com-erros.txt`](cenarios/exemplos/relatorio-com-erros.txt).

### Gerar novos cenários com a IA (opcional)

Os cenários revisados já estão no repositório, então nada acima precisa de chave de API. Para repetir a geração:

```
java -cp out GeradorCenarios --mostrar-prompt    # mostra os prompts montados, sem chamar a IA

export ANTHROPIC_API_KEY=sua-chave               # nunca coloque a chave no código ou no Git
java -cp out GeradorCenarios                     # grava em cenarios/gerado/ (fora do Git)
java -cp out Fronteira legado cenarios/gerado/cenarios.csv cenarios/gerado/relatorio.txt
```

O modelo padrão é `claude-sonnet-5-5` e pode ser trocado pela variável `MODELO_IA`. A saída da IA não substitui os cenários oficiais: ela fica em `cenarios/gerado/` até alguém revisar. O passo a passo da revisão está em [`cenarios/geracao-ia.md`](cenarios/geracao-ia.md).

## Estrutura

```
REGRA.md                          regra de comissão fictícia, em linguagem natural
prompts/
  gerar-cenarios.md               prompt que pede os cenários de fronteira
  gerar-perguntas.md              prompt que pede as perguntas sobre a regra
cenarios/
  cenarios.csv                    cenários gerados pela IA e revisados (só as entradas)
  perguntas-sobre-a-regra.md      perguntas que a regra não responde (geradas pela IA e revisadas)
  geracao-ia.md                   como a IA foi usada e histórico de revisões
  gerado/                         saída nova da IA, ainda não revisada (fora do Git)
  exemplos/
    cenarios-com-erros.csv        erros típicos de IA, para demonstrar a validação
    relatorio-com-erros.txt       o que a Fronteira faz com esse arquivo
src/
  GeradorCenarios                 monta os prompts, chama a IA e grava em cenarios/gerado/
  ClienteIA                       cliente HTTP mínimo da API da Anthropic, sem dependências
  Venda, ResultadoComissao        dados
  SistemaComissao                 interface: qualquer sistema que calcula comissão
  SistemaLegado                   versão antiga, com os dois bugs intencionais
  SistemaCorrigido                versão depois da correção
  RegraComissao                   a regra escrita como código: define o resultado correto
  Cenario, LeitorCenarios         leitura e validação dos cenários
  Fronteira                       executor e relatório (recebe legado ou corrigido)
  DemoSistema                     vendas comuns nas duas versões
relatorio-antes.txt               resultado da Fronteira no SistemaLegado
relatorio.txt                     resultado da Fronteira no SistemaCorrigido
```

O histórico do Git também conta a história: regra e sistema com bugs, cenários, executor, relatório antes, correção.

## Limites

- **A IA pode deixar de imaginar um caso.** A Fronteira complementa os testes e não os substitui.
- **A `RegraComissao` precisa ser revisada por uma pessoa.** Se ela traduzir mal a regra, o teste mente.
- **Depois da correção, o sistema e a regra implementam a mesma lógica.** O ganho real aparece quando o sistema é grande e antigo e a regra é escrita à parte.
- **Os textos de explicação do relatório são frases fixas no código**, não saem da IA. Na versão completa, a IA os redigiria.
- **São 15 cenários**, uma amostra para demonstrar a ideia, não uma cobertura completa.
- **A validação confere o formato, não o sentido.** Um cenário bem formatado pode ser inútil: no teste dos prompts, a IA propôs um horário ambíguo do fim do horário de verão que não muda o mês e, portanto, não testa nada nesta regra. Esse tipo de erro só uma pessoa pega.
- **A IA não é determinística.** Rodar o `GeradorCenarios` duas vezes dá cenários diferentes. Por isso os cenários aprovados ficam versionados no Git, e a Fronteira sempre roda sobre eles.
- **O `ClienteIA` lê o JSON da resposta à mão** para o projeto não ter dependências. Em produção, ele seria trocado pelo SDK oficial.
- **Dados reais de pagamento ou de creators não devem ir para a IA**: usar dados sintéticos ou mascarados, conforme a LGPD. A ferramenta só lê e simula, nunca altera transações.

## Próximos passos (não implementados)

- Transformar incidentes reais em variantes de teste permanentes (uma "vacina" contra a repetição do bug).
- Rodar a regra executável sobre uma amostra mascarada de transações reais, em modo somente leitura, para encontrar desvios que passaram.
- Expor as regras da empresa por um servidor MCP, para que agentes de IA as consultem.