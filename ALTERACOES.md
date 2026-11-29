# Patch — pagamentos temporários na demonstração

Comparação com Projeto_Bradesco_Demo_Unico.zip.

- O único Honda Fit de demonstração volta ao estado de atraso a cada novo login
  bem-sucedido da conta demonstrativa.
- Durante a sessão, pagamentos, amortizações e quitação podem ser testados normalmente.
- F5, navegação e consulta de perfil mantêm o que foi feito no acesso atual.
- Um novo acesso restaura somente o financiamento automático, usando as condições
  originais do contrato: 12 parcelas, primeira vencida há 10 dias, sem pagamentos.
- Identificadores do bem, financiamento e contrato são preservados. As parcelas e
  antecipações desse exemplo são reconstruídas para evitar estado inconsistente.
- Exemplos já pagos na versão anterior também são reconhecidos no primeiro login.
- Senha incorreta não desfaz o estado atual nem encerra a sessão válida.
- Um novo login demonstrativo revoga os acessos demonstrativos anteriores para
  evitar ações concorrentes entre estados distintos do mesmo exemplo.
- Pagamentos e sessões de contas pessoais, assim como financiamentos personalizados,
  permanecem inalterados e permanentes.
- Boleto fictício, exemplo único e demais funções mantidos.

Verificação: 44 testes automatizados aprovados. Incluem permanência na sessão,
restauração no novo login, senha incorreta, versão anterior sem marcador, quitação,
financiamentos personalizados preservados e pagamentos pessoais permanentes.


## Correção da busca de solicitações

- O campo Ir aceita o código de oito caracteres exibido na lista e o número completo.
- A consulta resolve o identificador somente entre os financiamentos da conta autenticada.
- Códigos inexistentes ou ambíguos recebem orientação; uma coincidência não escolhe um contrato arbitrariamente.
- Respostas antigas são descartadas após edição, navegação ou troca de sessão.
- A mensagem fica abaixo da busca, com rótulo acessível e layout conferido em 320 e 360 px.

Verificação deste ajuste: build de produção aprovado e 13 grupos de regressão
da interface com APIs interceptadas. Detalhes em docs/VERIFICACAO_BUSCA_SOLICITACAO.md.
