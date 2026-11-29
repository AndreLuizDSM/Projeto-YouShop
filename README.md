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

1. A IA lê a regra de negócio em linguagem natural (`REGRA.md`) e **gera cenários de fronteira** (`cenarios/cenarios.csv`) e **perguntas que a regra deixa sem resposta** (`cenarios/perguntas-sobre-a-regra.md`).
2. Um **executor determinístico** (`Fronteira.java`) roda cada cenário no sistema, recalcula o resultado correto por uma regra executável (`RegraComissao.java`) e compara.
3. O relatório mostra cada divergência com o cenário exato para reproduzir.

A IA imagina os casos. Quem confere é o código, e quem decide é uma pessoa. A IA **nunca calcula dinheiro**.

## Resultado

| | Cenários | Corretos | Divergentes |
|---|---|---|---|
| Antes da correção ([`relatorio-antes.txt`](relatorio-antes.txt)) | 15 | 5 | **10** |
| Depois da correção ([`relatorio-depois.txt`](relatorio-depois.txt)) | 15 | 15 | **0** |

O sistema de exemplo tinha dois bugs intencionais, que não geram erro:

- **Fuso horário:** o mês de apuração era calculado em UTC, e a regra manda usar o horário de Brasília. Uma venda às 23h30 do dia 31/10 em Brasília entrava em novembro.
- **Arredondamento:** a comissão era cortada (`DOWN`) em vez de arredondada de meio para cima (`HALF_UP`). Uma venda de R$ 0,05 gerava comissão zero.

A demonstração (`DemoSistema`) mostra vendas comuns, e tudo parece correto. Só a Fronteira encontra o problema.

## Como rodar

Requisito: Java 21.

```
javac -d out src/*.java
java -cp out DemoSistema
java -cp out Fronteira
```

Ou, no IntelliJ IDEA, execute a classe `DemoSistema` primeiro (tudo parece certo) e depois a `Fronteira` (o relatório aparece no console e em `relatorio.txt`). A `Fronteira` termina com saída diferente de zero quando há divergências, como uma esteira de publicação esperaria.

## Estrutura

```
REGRA.md                          regra de comissão fictícia, em linguagem natural
cenarios/
  cenarios.csv                    cenários gerados pela IA (só as entradas)
  perguntas-sobre-a-regra.md      perguntas que a regra não responde (geradas pela IA)
  geracao-ia.md                   como a IA foi usada
src/
  Venda, ResultadoComissao        dados
  SistemaComissao                 o sistema de exemplo (versão corrigida)
  RegraComissao                   a regra escrita como código: define o resultado correto
  Cenario, LeitorCenarios         leitura dos cenários
  Fronteira                       executor e relatório
  DemoSistema                     demonstração com vendas comuns
relatorio-antes.txt               resultado com os bugs
relatorio.txt                     resultado depois da correção
```

O histórico do Git conta a história: regra e sistema com bugs, cenários, executor, relatório antes, correção.

## Limites

- **A IA pode deixar de imaginar um caso.** A Fronteira complementa os testes e não os substitui.
- **A `RegraComissao` precisa ser revisada por uma pessoa.** Se ela traduzir mal a regra, o teste mente.
- **Depois da correção, o sistema e a regra implementam a mesma lógica.** O ganho real aparece quando o sistema é grande e antigo e a regra é escrita à parte.
- **Os textos de explicação do relatório são frases fixas no código**, não saem da IA. Na versão completa, a IA os redigiria.
- **São 15 cenários**, uma amostra para demonstrar a ideia, não uma cobertura completa.
- **Dados reais de pagamento ou de creators não devem ir para a IA**: usar dados sintéticos ou mascarados, conforme a LGPD. A ferramenta só lê e simula, nunca altera transações.

## Próximos passos (não implementados)

- Transformar incidentes reais em variantes de teste permanentes (uma "vacina" contra a repetição do bug).
- Rodar a regra executável sobre uma amostra mascarada de transações reais, em modo somente leitura, para encontrar desvios que passaram.
- Expor as regras da empresa por um servidor MCP, para que agentes de IA as consultem.