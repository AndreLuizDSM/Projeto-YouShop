# Perguntas que a regra não responde

> Gerado por IA (Claude) a partir de `REGRA.md`, em 28/11/2026.
> A regra é um exemplo fictício. As perguntas mostram o que uma pessoa precisaria decidir
> **antes** de escrever código ou testes. Muitos bugs silenciosos nascem de uma decisão que ninguém tomou.
> 
> **As respostas estão em [`REGRA.md`](../REGRA.md), na seção Decisões:** as perguntas 1, 2, 3 e 7 foram decididas (D1 a D3). As perguntas 4, 5, 6 e 8 continuam em aberto, porque dependem da empresa.

1. **Qual data conta como "data da venda"?** O momento em que o cliente clicou em comprar, o momento em que o pagamento foi aprovado ou o momento em que a venda foi registrada? Em vendas por Pix, boleto ou cartão, esses horários podem cair em dias diferentes.
2. **E se o pagamento for aprovado em outro mês?** Um boleto pago dias depois da compra pertence ao mês do pedido ou ao mês do pagamento?
3. **Qual cotação vale?** A regra diz "a cotação informada na venda", mas não diz de quando ela é: do momento da compra, do pagamento ou do dia anterior.
4. **Como fica um reembolso depois do fechamento do mês?** A comissão já paga é descontada no mês do reembolso, ou o mês original é reaberto? E o arredondamento do estorno usa a mesma regra?
5. **Comissão sobre qual valor?** Sobre o valor bruto, ou depois de descontar frete, taxas ou cupons? A regra só fala em "valor da venda".
6. **O arredondamento é por venda ou no total do período?** A regra diz "venda a venda", mas dois creators com o mesmo total de vendas podem receber valores diferentes. Isso foi uma decisão consciente?
7. **O mês de apuração muda quando o fuso de referência mudar?** Hoje o Brasil não tem horário de verão, mas o que acontece com a data de corte quando a empresa operar em outros países?
8. **Quem recebe a diferença de centavos?** Se a soma das comissões arredondadas não bate com o total pago ao creator, qual valor prevalece?