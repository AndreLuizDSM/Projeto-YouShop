# Fronteira

**A IA propõe os casos de fronteira. O código executa e julga.**

Protótipo criado para o Desafio de Inovação do Programa de Estágio YouShop 2027.
Autor: André Luiz da Silva Miranda.

> **Aviso:** a regra de comissão deste repositório é um **exemplo fictício**, criado só para a demonstração.
> Não é a regra real da YouShop, e eu não conheço os sistemas internos da empresa.

## O problema

Quando uma plataforma passa a operar em mais de uma moeda e mais de um fuso horário, aparece uma família de bugs que **não gera erro nenhum**: a data de corte no fuso errado, o arredondamento de centavos, o formato de data diferente entre serviços. O sistema continua "saudável", mas a comissão sai errada, e alguém só descobre quando o creator reclama ou quando a conciliação manual encontra a diferença.

### Como cheguei nesse problema

Vivi esse tipo de bug num projeto meu, o agendador-de-tarefas. Uma rotina agendada (CRON) disparava as tarefas no horário errado: o código tinha sido escrito pensando no horário de Brasília (UTC-3), mas o servidor de produção rodava em UTC. Nada aparecia nos logs: para o sistema, estava tudo certo. Levei 5 horas para perceber, e só descobri porque a notificação chegou no meu e-mail fora do horário. Para corrigir, coloquei logs mostrando o horário em UTC e em Brasília, criei testes com horários perto da virada do dia e padronizei o código: tudo é guardado em UTC e só é convertido para o horário de Brasília na hora de agendar ou mostrar.

O que ficou dessa experiência: os bugs mais caros não são os que quebram, são os que continuam funcionando com o resultado errado. Quando li no desafio que a YouShop paga comissões, vende em mais de uma moeda e ainda concilia números à mão, reconheci o mesmo terreno.

## Por que isso importa para a YouShop

**O que a YouShop diz publicamente.** No [próprio site](https://youshop.co/), a YouShop se apresenta como plataforma de vendas e de pagamentos, com recebimento em dólar, referências a euro e libra, compradores nos Estados Unidos, Europa, Japão, Austrália e Canadá, e mais de 1 milhão de vendas aprovadas. Mais moedas e mais fusos são exatamente o terreno onde esses bugs aparecem.

**O que o próprio desafio descreve.** Entre os atritos das áreas, o material do Desafio de Inovação cita:

- **Financeiro:** paga as comissões de creators e lida com um volume alto de transações que "precisam ser conferidas e conciliadas".
- **Controladoria:** "ainda depende de trabalho manual para fechar números e relatórios".
- **Atendimento ao creator:** esclarece dúvidas sobre comissões, rastreamento e pagamentos.
- **QA:** precisa manter os testes no ritmo das mudanças e reproduzir falhas relatadas de forma vaga.
- **Desenvolvimento:** investiga incidentes em produção sob pressão de tempo.

Um bug silencioso de comissão atravessa todas essas áreas: o creator estranha o valor, o atendimento recebe a dúvida, o financeiro procura a diferença na conciliação e o desenvolvimento investiga um "valor errado" sem nenhum erro no log. A Fronteira tenta cortar essa corrente no começo, antes do deploy.

**O que a simulação mostra.** Com premissas sintéticas, os dois bugs do legado afetam 1.000 de 1.000 creators em um ano (veja a seção de impacto abaixo).

## A ideia

Ferramentas de IA costumam **opinar sobre o código**. A Fronteira usa a IA para **gerar prova executável**:

1. O `GeradorCenarios` manda a regra de negócio em linguagem natural (`REGRA.md`) para a IA, com os prompts versionados em `prompts/`. A IA **gera cenários de fronteira** e **perguntas que a regra deixa sem resposta**.
2. Uma **pessoa revisa** o que a IA gerou. Só o que for aprovado entra em `cenarios/cenarios.csv` e `cenarios/perguntas-sobre-a-regra.md`. As perguntas que a pessoa consegue responder viram **decisões** registradas em `REGRA.md`.
3. Antes de rodar, a Fronteira **valida cada linha** que a IA escreveu: número de colunas, data em UTC, moeda, cotação, ids repetidos, id que não combina com a categoria. Uma linha com erro vira `[REJEITADO]` no relatório, com o motivo, e não é executada. Um erro da IA nunca vira um falso "aprovado".
4. Um **executor determinístico** (`Fronteira.java`) roda cada cenário válido no sistema, recalcula o resultado correto por uma regra executável (`RegraComissao.java`) e compara.
5. O relatório mostra cada divergência com o cenário exato para reproduzir.

A IA imagina os casos. Quem confere é o código, e quem decide é uma pessoa. A IA **nunca calcula dinheiro**.

## Resultado

| | Cenários | Corretos | Divergentes |
|---|---|---|---|
| Antes da correção ([`relatorio-antes.txt`](relatorio-antes.txt)) | 36 | 12 | **24** |
| Depois da correção ([`relatorio.txt`](relatorio.txt))  | 36 | 36 | **0** |

Os 36 cenários vêm de duas rodadas de geração pela IA, ambas revisadas: 15 na primeira e 21 na segunda (o histórico está em [`cenarios/geracao-ia.md`](cenarios/geracao-ia.md)).

O repositório guarda as duas versões do sistema lado a lado: o `SistemaLegado`, com dois bugs intencionais que não geram erro, e o `SistemaCorrigido`. Assim dá para ver o problema e a correção em dois comandos, sem voltar no histórico do Git.

Os dois bugs do `SistemaLegado`:

- **Fuso horário:** o mês de apuração era calculado em UTC, e a regra manda usar o horário de Brasília. Uma venda às 23h30 do dia 31/10 em Brasília entrava em novembro.
- **Arredondamento:** a comissão era cortada (`DOWN`) em vez de arredondada de meio para cima (`HALF_UP`). Uma venda de R$ 0,05 gerava comissão zero.

A demonstração (`DemoSistema`) roda vendas comuns nas duas versões, e os resultados são idênticos. Olhando só para isso, ninguém desconfia do legado. Só a Fronteira encontra o problema.

## Quanto esses bugs custariam? Simulação de impacto

Um bug de centavo parece pequeno. Para saber se é, o `SimulacaoImpacto` gera um ano de vendas **sintéticas** (nenhum dado real) e passa todas pelo `SistemaLegado` e pelo `SistemaCorrigido`. As premissas estão no código e no topo do relatório: 100 mil vendas em 2026, mil creators, pico de vendas à noite, 60% com preço de tabela e 10% em dólar.

| | Resultado em 100 mil vendas |
|---|---|
| Vendas no mês errado (bug do fuso) | **715** (0,7%), com R$ 24.356,01 de comissão pagos no mês errado |
| Vendas da noite de 31/12 que caíram no ano seguinte | **53**, no ano fiscal errado |
| Vendas com centavo cortado (bug do arredondamento) | **32.733** (32,7%), somando R$ 327,33 a menos |
| Creators afetados por pelo menos um dos dois bugs | **1.000 de 1.000** |

O dinheiro perdido é pequeno, e o README não finge o contrário. O custo real é outro: **todos os creators** recebem um valor que não bate com a conta que eles mesmos fariam, e uma parte das comissões cai no mês errado, o que quebra o fechamento mensal, metas e bônus por mês. Nenhum dos dois bugs gera erro ou log, então quem descobre é o creator, pelo atendimento, ou o financeiro, na conciliação manual.

Para ter uma ideia de escala: a YouShop informa no [próprio site](https://youshop.co/) mais de 1 milhão de vendas aprovadas. Com as mesmas premissas, cada milhão de vendas teria cerca de 7.150 vendas no mês errado. O relatório completo está em [`relatorio-impacto.txt`](relatorio-impacto.txt).

## Os cenários são bons? Teste de mutantes

Achar os dois bugs que eu mesmo plantei não prova muita coisa. Para medir os cenários de verdade, o `TesteMutantes` cria 11 cópias do `SistemaCorrigido`, cada uma com **um** bug comum em código de dinheiro (fuso UTC, fuso fixo -3, `DOWN`, `HALF_EVEN`, conta em `double`, cotação com 2 casas...), e conta quantas cada conjunto de cenários consegue pegar:

| Conjunto | Cenários | Mutantes mortos |
|---|---|---|
| Vendas comuns, do tipo que costuma estar nos testes | 3 | **2 de 11** (18%) |
| Primeira rodada da IA | 15 | **8 de 11** (73%) |
| Atual (primeira + segunda rodada, revisadas) | 36 | **11 de 11** (100%) |

As vendas comuns só pegam os bugs óbvios (taxa errada, cotação ignorada). Três bugs passaram pela primeira rodada e só foram pegos pela segunda:

- **Fuso fixo -3** (M02), o "conserto" rápido de quem troca UTC por `-3` em vez de `America/Sao_Paulo`. Só um cenário pega: o T13, uma venda durante o horário de verão de 2018, quando Brasília estava em UTC-2. Foi ideia da IA, não minha.
- **Conversão arredondada antes da comissão** (M06), pego pelo R11.
- **Conta em `double`** (M09), pego pelo R09.

A tabela completa, com o cenário que pegou cada bug, está em [`relatorio-mutantes.txt`](relatorio-mutantes.txt). Os mutantes estão em [`src/Mutante.java`](src/Mutante.java).

## Antes do código: as perguntas que a regra não responde

A IA não só gera cenários. Ela também lê a regra e lista o que ficou sem resposta ([`cenarios/perguntas-sobre-a-regra.md`](cenarios/perguntas-sobre-a-regra.md)): qual data conta como data da venda, qual cotação vale, o que acontece com um reembolso depois do fechamento. É o jeito mais barato de evitar um bug: antes de existir código, porque muitos bugs silenciosos nascem de uma decisão que ninguém tomou.

O ciclo é este:

1. **A IA pergunta.** Foram 8 perguntas sobre uma regra de só 4 linhas.
2. **Uma pessoa decide.** As decisões ficam em [`REGRA.md`](REGRA.md), na seção Decisões, cada uma com um id (D1 a D4).
3. **Cada decisão aponta os cenários que a garantem.** A partir daí, ela é conferida a cada execução da Fronteira.
4. **O que não dá para decidir fica registrado como em aberto.** 4 das 8 perguntas dependem de uma decisão de negócio da empresa (reembolso, base de cálculo, arredondamento no total, diferença de centavos), e não de quem escreve o código.

Um exemplo do ciclo completo: a pergunta 7 (o mês muda quando o fuso de referência mudar?) levou à decisão **D3**: o mês é sempre o de `America/Sao_Paulo`, com as regras de fuso da época da venda. Quem garante a D3 é o cenário T13, uma venda no horário de verão de 2018. Ele é o único que pega o mutante M02, que troca o fuso por um `-3` fixo.

Como o `REGRA.md` é a entrada dos prompts, as decisões também vão para a IA na próxima rodada de geração: ela passa a perguntar só o que ainda está em aberto.

## Como saberíamos que funcionou

O desafio pergunta qual número muda. Separei o que dá para medir no protótipo do que só dá para medir dentro da empresa:

| Métrica | Quem sente | No protótipo | O que deveria acontecer na YouShop |
|---|---|---|---|
| Bugs de comissão pegos antes do deploy | Desenvolvimento, QA | 24 divergências no legado, 0 no corrigido | Toda mudança no cálculo de comissão passa pela Fronteira na esteira, e bug de comissão em produção vira exceção |
| Bugs conhecidos que os cenários pegam | QA | 11 de 11 mutantes | Cada incidente real vira um mutante e um cenário novos, e o placar continua em 100% |
| Perguntas da regra sem decisão | Produto, Financeiro | 4 de 8 em aberto | Chegar a zero antes de a regra virar código |
| Dúvidas de creators sobre comissão que "não bate" | Atendimento ao creator | não dá para medir aqui | Cair mês a mês |
| Ajustes manuais e horas de conciliação no fechamento | Financeiro, Controladoria | não dá para medir aqui | Cair, porque a diferença deixa de existir em vez de ser procurada |

O número que eu acompanharia primeiro é o de **dúvidas de creators sobre comissão por mês**. É o ponto em que o bug silencioso fica visível para quem está de fora, e é o que mais custa em confiança.

## Como rodar

Requisito: Java 21.

```
javac -d out src/*.java

java -cp out DemoSistema            # 1. vendas comuns: legado e corrigido dão o mesmo resultado
java -cp out Fronteira legado       # 2. cenários de fronteira no legado: 24 divergências
java -cp out Fronteira corrigido    # 3. os mesmos cenários no corrigido: 36 de 36 corretos
java -cp out TesteMutantes          # 4. mede os cenários: quantos bugs plantados eles pegam
java -cp out SimulacaoImpacto       # 5. quanto os bugs do legado custariam em um ano de vendas sintéticas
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
REGRA.md                          regra de comissão fictícia, em linguagem natural, com as decisões tomadas
prompts/
  gerar-cenarios.md               prompt que pede os cenários de fronteira
  gerar-perguntas.md              prompt que pede as perguntas sobre a regra
cenarios/
  cenarios.csv                    cenários gerados pela IA e revisados (só as entradas)
  vendas-comuns.csv               3 vendas comuns, a base de comparação do teste de mutantes
  historico/
    cenarios-rodada-1.csv         os 15 cenários da primeira rodada, congelados para comparação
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
  Mutante                         os 11 bugs plantados, um por mutante
  TesteMutantes                   mede quantos mutantes cada conjunto de cenários pega
  SimulacaoImpacto                simula um ano de vendas sintéticas no legado e no corrigido
relatorio-antes.txt               resultado da Fronteira no SistemaLegado
relatorio.txt                     resultado da Fronteira no SistemaCorrigido
relatorio-mutantes.txt            placar do teste de mutantes
relatorio-impacto.txt             resultado da simulação de impacto
```

O histórico do Git também conta a história: regra e sistema com bugs, cenários, executor, relatório antes, correção.

## Limites

- **A IA pode deixar de imaginar um caso.** A Fronteira complementa os testes e não os substitui.
- **A `RegraComissao` precisa ser revisada por uma pessoa.** Se ela traduzir mal a regra, o teste mente.
- **Depois da correção, o sistema e a regra implementam a mesma lógica.** O ganho real aparece quando o sistema é grande e antigo e a regra é escrita à parte.
- **Os textos de explicação do relatório são frases fixas no código**, não saem da IA. Na versão completa, a IA os redigiria.
- **São 36 cenários**, uma amostra para demonstrar a ideia, não uma cobertura completa.
- **A simulação de impacto usa premissas inventadas**, não dados da YouShop. Ela mostra a ordem de grandeza e quem é afetado, não o valor real. Com dados reais mascarados, o mesmo código daria o número de verdade.
- **Os mutantes foram escritos por mim, depois de ver os cenários.** Os 100% não provam que nenhum bug escapa: provam que estes 11 erros conhecidos são pegos. Num projeto real, uma ferramenta como o [PIT](https://pitest.org/) gera os mutantes automaticamente, sem esse viés.
- **A validação confere o formato, não o sentido.** Um cenário bem formatado pode ser inútil: no teste dos prompts, a IA propôs um horário ambíguo do fim do horário de verão que não muda o mês e, portanto, não testa nada nesta regra. Esse tipo de erro só uma pessoa pega.
- **A IA não é determinística.** Rodar o `GeradorCenarios` duas vezes dá cenários diferentes. Por isso os cenários aprovados ficam versionados no Git, e a Fronteira sempre roda sobre eles.
- **O `ClienteIA` lê o JSON da resposta à mão** para o projeto não ter dependências. Em produção, ele seria trocado pelo SDK oficial.
- **Dados reais de pagamento ou de creators não devem ir para a IA**: usar dados sintéticos ou mascarados, conforme a LGPD. A ferramenta só lê e simula, nunca altera transações.

## Próximos passos (não implementados)

- Transformar incidentes reais em variantes de teste permanentes (uma "vacina" contra a repetição do bug).
- Rodar a regra executável sobre uma amostra mascarada de transações reais, em modo somente leitura, para encontrar desvios que passaram.
- Expor as regras da empresa por um servidor MCP, para que agentes de IA as consultem.