# Como estes arquivos foram gerados

- **Ferramenta:** Claude (Anthropic), usado como assistente.
- **Data:** 28/11/2026.
- **Entrada dada à IA:** o texto de `REGRA.md` e a descrição de um incidente real do autor (um erro de fuso horário, UTC contra horário de Brasília, em uma rotina agendada de um projeto próprio).
- **O que a IA produziu:**
    - `cenarios.csv`: cenários de fronteira (tempo, moeda e arredondamento). O arquivo traz **apenas as entradas**, nunca o valor esperado.
    - `perguntas-sobre-a-regra.md`: perguntas que a regra deixa sem resposta.
- **O que a IA não faz:** calcular dinheiro ou decidir se o sistema acertou. O valor esperado de cada cenário vem de código determinístico que implementa `REGRA.md` (passo seguinte do projeto).
- **Revisão humana:** os cenários foram lidos e conferidos pelo autor, André Luiz, antes de entrarem no projeto.