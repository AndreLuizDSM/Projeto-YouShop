# Como a IA foi usada

## O fluxo

1. `GeradorCenarios` monta os prompts de `prompts/` com o texto de `REGRA.md` e chama a IA (Claude, da Anthropic).
2. A resposta vai para `cenarios/gerado/`, que fica fora do Git. Nada do que a IA gera entra direto no projeto.
3. Uma pessoa lê os cenários e as perguntas, descarta o que não faz sentido e testa os novos cenários com a Fronteira.
4. Só o que foi aprovado é copiado para `cenarios/` e registrado aqui, no histórico de revisões.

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

