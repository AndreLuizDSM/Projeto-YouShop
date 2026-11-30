# Regra de comissão (EXEMPLO FICTÍCIO)

> Esta regra foi criada apenas para a demonstração da Fronteira.
> **Não é a regra real da YouShop.**

1. O creator recebe **10%** do valor da venda.
2. Vendas em dólar (USD) são convertidas para reais (BRL) pela **cotação informada na própria venda**, sem arredondar na conversão.
3. A comissão é calculada sobre o valor em reais e **arredondada para centavos, de meio para cima** (`HALF_UP`), **venda a venda**.
4. A venda pertence ao **mês de apuração** da sua data e hora no **horário de Brasília** (`America/Sao_Paulo`).

## Decisões

A IA leu a regra acima e listou o que ela deixa sem resposta ([`cenarios/perguntas-sobre-a-regra.md`](cenarios/perguntas-sobre-a-regra.md)). Uma pessoa respondeu as perguntas que podia decidir. Cada decisão tem um id e os cenários que garantem que o sistema a respeita.

| Pergunta | Decisão | Cenários que garantem |
|---|---|---|
| 1 e 2. Qual data conta como "data da venda"? E um boleto pago em outro mês? | **D1.** Conta o instante em que o **pagamento foi aprovado**, que é o `instante_utc` de cada cenário. Um boleto gerado em outubro e pago em novembro pertence a novembro. | todos os de `tempo` e `combinado` |
| 3. Qual cotação vale? | **D2.** A cotação registrada **na própria venda**, no momento da aprovação, com até 4 casas e sem arredondar. Nunca a cotação do dia do fechamento. | R03, R10, R11, X02, X03, X04 |
| 7. O mês de apuração muda quando o fuso de referência mudar? | **D3.** Não. O mês é **sempre o de `America/Sao_Paulo`**, mesmo para vendas feitas de outros países, usando as regras de fuso da época da venda. Em dezembro de 2018, com horário de verão, Brasília estava em UTC-2. Trocar o fuso por um `-3` fixo é um erro. | T13, X05 |
| Da revisão humana: uma comissão que arredonda para zero é aceitável? | **D4.** Sim. **Não existe comissão mínima.** Uma venda de R$ 0,04 gera comissão de R$ 0,00, e uma de R$ 0,05 gera R$ 0,01 (meio centavo sobe). | R07, R02 |

### Em aberto

Estas perguntas dependem de uma decisão de negócio da empresa e não podem ser respondidas por quem escreve o código:

- **4. Reembolso depois do fechamento do mês:** desconta no mês do reembolso ou reabre o mês original?
- **5. Base de cálculo:** a comissão incide sobre o valor bruto ou depois de frete, taxas e cupons?
- **6. Arredondamento por venda:** a regra diz "venda a venda", mas dois creators com o mesmo total podem receber valores diferentes. A empresa aceita esse efeito?
- **8. Diferença de centavos:** se a soma das comissões arredondadas não bate com o total pago, qual valor prevalece?

Uma pergunta em aberto é um teste que ainda não pode existir: enquanto ninguém decide, qualquer resultado do sistema estaria "certo".