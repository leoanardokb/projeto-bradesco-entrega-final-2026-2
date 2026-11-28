# Método de amortização e antecipação

## Premissas

O sistema demonstra financiamentos de taxa mensal fixa informada pelo usuário,
com entrada e prestações mensais. Permite Price e SAC. A taxa permanece a mesma
na amortização extraordinária. Não representa uma cotação real do Bradesco.
Não calcula CET, IOF, seguro, tarifas, indexadores, correção monetária ou subsídios.

A data financeira usa `America/Sao_Paulo`. Os vencimentos são mensais a partir
da data de aprovação, preservando a referência de fim do mês.
As simulações aceitam de 1 a 420 meses e taxa de 0% a 20% a.m., mantendo os
limites anteriores do projeto. Isso é um limite técnico, não uma taxa recomendada.

## Price

Com principal `PV`, taxa mensal decimal `i` e número de parcelas `n`:

```text
PMT = PV × i / (1 − (1 + i)^(-n))
juros do mês = saldo inicial × i
amortização = prestação − juros
saldo final = saldo inicial − amortização
```

Com taxa zero, divide-se o principal pelo prazo.
Exemplo: R$ 100.000,00, 12 meses, 1% a.m. gera prestação base de R$ 8.884,88.
A última prestação é R$ 8.884,85; a soma é R$ 106.618,53.
O ajuste final evita deixar ou cobrar um resíduo por arredondamento.

## SAC

```text
amortização-base = PV / n
juros do mês = saldo inicial × i
prestação do mês = amortização + juros
```

A amortização é constante, com ajuste de centavos na última linha;
as prestações caem à medida que o saldo diminui.
A aprovação considera a maior prestação do cronograma para avaliar renda.

A taxa anual efetiva de ambos é `((1 + i)^12 − 1) × 100`, sem custos adicionais.
Valores monetários usam centavos e arredondamento HALF_UP; cálculos intermediários
usam BigDecimal DECIMAL128. A fração de período no desconto usa exponenciação fracionária.

## Saldo para quitação e pagamento de uma parcela antecipada

A soma nominal de prestações futuras inclui juros que ainda não venceram.
Por isso a tela distingue **soma das parcelas em aberto** de **quitação hoje**.
O saldo de quitação é o valor presente dos fluxos pendentes:

```text
valor presente = soma(prestação futura / (1 + i)^tempo_em_meses)
```

Meses completos usam capitalização mensal; a fração restante usa dias corridos
proporcionais ao período mensal de referência. É uma convenção explícita do simulador:
contratos bancários podem usar convenções de datas, custos e indexadores diferentes.
O pagamento isolado antecipado também usa esse desconto. O valor efetivamente
pago e o desconto são registrados; depois do pagamento não acumulam novos encargos.

Parcelas vencidas continuam sujeitas à regra existente: multa fixa de 2% e mora
simples de 0,033% por dia sobre o valor original. A amortização extraordinária exige
regularizar primeiro parcelas vencidas ou com vencimento no dia.

## Amortização extraordinária

1. A API calcula o saldo para a data e subtrai o valor antecipado.
2. **Reduzir parcela:** mantém a quantidade de vencimentos e calcula a nova prestação
   Price ou a nova amortização-base SAC.
3. **Reduzir prazo:** no Price mantém a prestação base; no SAC mantém a amortização-base.
   O último pagamento é ajustado para zerar o saldo.
4. **Quitação:** antecipar todo o saldo descontado encerra as parcelas pendentes
   e marca o financiamento como QUITADO.
5. A prévia mostra cronograma, juros futuros antes/depois e economia estimada.
   A confirmação exige a mesma versão do financiamento e a mesma data financeira.
   Um pagamento concorrente ou mudança de dia exige nova simulação.

O primeiro período do novo cronograma vai da data da amortização até o primeiro
vencimento remanescente. Se parcelas anteriores já foram pagas antecipadamente,
esse intervalo pode ultrapassar um mês. No Price, os juros acumulados podem
superar a primeira prestação e a primeira amortização aparecer negativa. A tela
exibe um aviso e a tabela mostra esse efeito; os pagamentos posteriores reduzem
o saldo até zero. O usuário também pode escolher reduzir a prestação para recalcular
as condições no prazo remanescente.

Prestações substituídas são mantidas inativas para auditoria; não podem ser pagas.
Pagamentos anteriores nunca são reescritos. A minuta mantém o número e as condições
financeiras originais, apresentando separadamente o cronograma vigente e as antecipações.
O contato pessoal e os dados do bem apresentados no PDF refletem o cadastro atual.

O saldo residual deve permitir amortização média de pelo menos R$ 0,01 por mês;
se o resto for menor, use quitação total ou um prazo menor.

## Compatibilidade e proteção

Contratos anteriores sem decomposição da parcela continuam com seus valores
originais. Não se inventam juros históricos; campos sem registro aparecem como “—”.
A partir de uma amortização confirmada, o novo plano passa a ter a decomposição completa.

As APIs de consulta, prévia, confirmação, histórico e PDF verificam o titular.
Pagamentos e amortizações usam transação e bloqueio do financiamento para impedir
confirmações concorrentes com o mesmo saldo e pagamentos duplicados.

```text
POST /api/financiamentos/{numero}/amortizacoes/simular
POST /api/financiamentos/{numero}/amortizacoes
GET  /api/financiamentos/{numero}/amortizacoes
GET  /api/financiamentos/{numero}/contrato/pdf
```

## Referências oficiais

- Banco Central — metodologia de financiamento com prestações fixas:
  https://www3.bcb.gov.br/CALCIDADAO/publico/exibirMetodologiaFinanciamentoPrestacoesFixas.do?method=exibirMetodologiaFinanciamentoPrestacoesFixas
- Banco Central — perguntas e respostas sobre liquidação antecipada:
  https://www.bcb.gov.br/meubc/faqs/s/liquidacao-antecipada
- Resolução CMN nº 5.004/2022, art. 7º — valor presente em liquidação antecipada
  de operações prefixadas, utilizando a taxa de juros pactuada.

As referências orientam o cálculo de juros e desconto; o projeto acadêmico não
substitui contrato bancário nem uma proposta de crédito com todos os seus custos.

## Consulta de pagamento em atraso

Na aba **Simular atraso**, escolha uma parcela ativa em aberto e informe quantos
**dias corridos após o vencimento** quer comparar (0 a 3650). É uma consulta
hipotética; inclusive quando a data calculada for anterior a hoje, ela não muda o
valor devido hoje, o vencimento, o status ou o histórico.

```text
0 dias: total = valor original
1 ou mais dias:
  multa = arredondar(valor original × 0,02, 2 casas)
  mora = arredondar(valor original × 0,00033 × dias, 2 casas)
  total = valor original + multa + mora
```

A multa é aplicada uma vez; a mora cresce linearmente com os dias. Ambas incidem
sobre o valor original da parcela, sem juros compostos de mora. Por exemplo,
R$ 1.000,00 com 10 dias de atraso: multa R$ 20,00, mora R$ 3,30, total R$ 1.023,30.
As regras são as mesmas do pagamento efetivo do projeto; não houve aumento das taxas.

A consulta é `POST /api/parcelas/{id}/simulacao-atraso`, corpo `{"diasAtraso":10}`,
e verifica que a parcela pertence ao titular e está ativa, em aberto, em um
financiamento aprovado. Parcelas pagas ou substituídas não são simuladas.
