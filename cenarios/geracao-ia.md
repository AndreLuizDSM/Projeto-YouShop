# Como a IA foi usada

## O fluxo

1. `GeradorCenarios` monta os prompts de `prompts/` com o texto de `REGRA.md` e chama a IA (Claude, da Anthropic).
2. A resposta vai para `cenarios/gerado/`, que fica fora do Git. Nada do que a IA gera entra direto no projeto.
3. A validação automática do `LeitorCenarios` confere o formato de cada linha (colunas, data em UTC, moeda, cotação, ids). O que estiver errado é rejeitado com o motivo e não roda.
4. Uma pessoa lê os cenários e as perguntas, descarta o que não faz sentido e testa os novos cenários com a Fronteira. A validação confere o formato. O sentido, só a pessoa confere.
5. Só o que foi aprovado é copiado para `cenarios/` e registrado aqui, no histórico de revisões.

## O que a IA faz e o que ela não faz

- **Faz:** propõe entradas de venda (`cenarios.csv`) e perguntas que a regra deixa sem resposta (`perguntas-sobre-a-regra.md`).
- **Não faz:** calcular dinheiro ou decidir se o sistema acertou. O CSV traz **apenas as entradas**, nunca o valor esperado. O resultado correto vem da `RegraComissao`, código determinístico revisado por uma pessoa.
- **Não recebe:** dados reais de vendas, de pagamentos ou de creators. Só o texto da regra.

## Histórico de revisões

### 28/11/2026: primeira versão

- **Ferramenta:** Claude (Anthropic), usado como assistente em uma conversa.
- **Entrada:** o texto de `REGRA.md` e a descrição de um incidente real do autor (um erro de fuso horário, UTC contra horário de Brasília, em uma rotina agendada de um projeto próprio).
- **Saída aprovada:** os 15 cenários de `cenarios.csv` e as 8 perguntas de `perguntas-sobre-a-regra.md`.
- **Revisão humana:** lidos e conferidos pelo autor, André Luiz, antes de entrarem no projeto.
- **Observação:** os arquivos de `prompts/` formalizam as instruções usadas nessa conversa, para que a geração possa ser repetida por qualquer pessoa.

### 29/11/2026: teste dos prompts de `prompts/`

- **Ferramenta:** Claude, em uma conversa, com os prompts exatos de `prompts/` (saída de `GeradorCenarios --mostrar-prompt`), sem chave de API.
- **Formato:** 25 cenários, cabeçalho correto, 7 colunas em todas as linhas, nenhum valor esperado. Formato aprovado.
- **Resultado:** `SistemaLegado` com 15 divergências em 25 cenários. `SistemaCorrigido` com 25 de 25 corretos.
- **Destaque:** T08 e X03 usam o horário de verão de 2018 (Brasília em UTC-2). O T08 não diverge no legado, mas pega outro erro: quem "corrige" o fuso com offset fixo de -3 em vez de `America/Sao_Paulo`. Nenhum dos 15 cenários originais pega esse erro.
- **Descartados:** T09 (o horário ambíguo no fim do horário de verão não muda o mês, então não testa nada nesta regra), V02 (valor alto sem nenhum caso de arredondamento), R02 (igual ao R02 já aprovado) e R07 (mesmo efeito do R03).
- **Pendente:** R04 e R05 afirmam pegar cálculo com `float`. Num teste rápido, uma versão ingênua com `double` não errou nesses casos. A afirmação fica em aberto até o teste de mutantes.