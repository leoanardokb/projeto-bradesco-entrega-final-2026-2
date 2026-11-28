# Um único exemplo de financiamento em atraso

## Acesso

Ao iniciar o servidor, a conta demonstrativa recebe somente **um bem**:
**Honda Fit**, com **um financiamento aprovado** e **uma parcela já em atraso**.

- E-mail: `demonstracao@projeto.local`
- Senha: `DemoBradesco2026`

O botão **Preencher acesso de demonstração** na tela de login preenche essas
credenciais. Clique em **Entrar** para acessar o exemplo. Os dados dessa conta
são separados dos bens e financiamentos das contas pessoais.

## Exemplo salvo

- Bem: Honda Fit, valor de R$ 35.000,00.
- Entrada: R$ 10.000,00; principal financiado de R$ 25.000,00.
- Sistema Price, 12 parcelas, taxa de 1,50% a.m. informada para a demonstração.
- Primeira parcela vencida há 10 dias na criação do exemplo.
- Demais 11 parcelas com vencimentos futuros na criação.

O contrato aparece como **Aprovado** e os pagamentos como **Em atraso**.
Ao abrir o financiamento, a primeira parcela aparece como **Atrasada**, com
multa e mora adicionadas ao valor original. As datas e os valores continuam
acompanhando o calendário após a criação.

A parcela fica **Paga** quando você confirma seu pagamento simulado e continua assim
durante a sessão atual. No próximo login demonstrativo, o exemplo é restaurado
para uma parcela em atraso. O contrato
permanece aprovado enquanto houver parcelas em aberto; passa a **Quitado** ao
encerrar todo o saldo. Não são criados outros bens para mostrar esses estados.

## Boleto fictício

1. Abra **Financiamentos → Honda Fit**.
2. Em **Parcelas e pagamentos**, clique em **Pagar** na parcela atrasada.
3. Confira a prévia do boleto de demonstração. Você pode abrir ou baixar o PDF.
4. Compare o valor original com multa única de 2%, mora simples de 0,033% ao dia
   e total atualizado.
5. Use **Confirmar pagamento (simulação)** somente se quiser marcar a parcela como paga.

Abrir ou baixar o boleto não registra pagamento. O PDF destaca
**SEM VALIDADE PARA PAGAMENTO**, sem códigos bancários para cobrança real.

## Atualização do arquivo anterior

A primeira execução desta correção substitui os três exemplos automáticos antigos
(Corolla, Fit e apartamento) por esse único Honda Fit já em atraso. Essa substituição
se limita aos exemplos identificados da conta marcada como demonstrativa.
Contas pessoais, bens pessoais e cadastros adicionais não são apagados.

A carga inicial não duplica o bem nem cria outros financiamentos. O banco guarda
uma versão para distinguir a correção dos antigos exemplos das inicializações seguintes.

## Pagamentos temporários somente na conta demonstrativa

- Durante o acesso, você pode pagar, antecipar ou quitar o exemplo para apresentar
  as mudanças de status. As ações permanecem visíveis enquanto usa a mesma sessão.
- Atualizar a página (F5), navegar por outras telas e consultar o perfil mantêm o estado atual.
- Ao sair e fazer um novo login, o único financiamento automático volta a **Aprovado**,
  com 12 parcelas: a primeira vencida há 10 dias e as demais a vencer.
- O bem, o financiamento e o número do contrato são mantidos. As parcelas de teste
  e o histórico de antecipações desse exemplo são reconstruídos para o novo acesso.
- Se a versão anterior já tinha o exemplo pago ou quitado, o primeiro login nesta
  atualização também o restaura. Não é necessário apagar o banco.
- Somente o exemplo automático da conta marcada como demonstrativa é restaurado.
  Bens pessoais, financiamentos personalizados e pagamentos de contas comuns permanecem salvos.
- Um novo login da conta demonstrativa encerra os acessos anteriores dessa mesma
  conta, para que duas sessões não misturem estados diferentes de apresentação.
  As contas comuns continuam permitindo suas sessões habituais.

O restaurador é acionado somente depois de autenticar corretamente a senha.
Uma tentativa de login inválida não desfaz o pagamento nem encerra o acesso existente.
O botão **Pagar** continua mostrando o boleto fictício antes da confirmação simulada.

Preserve seu `razao-db.mv.db` e sua configuração `DB_URL` ao atualizar os arquivos.
Não é necessário apagar o banco para remover os exemplos excedentes.

`DEMO_ENABLED=false` impede a carga demonstrativa automática, inclusive essa
correção dos exemplos antigos. A conta existente e seus dados não são removidos
quando a opção está desabilitada.

A opção DEMO_ENABLED controla a carga automática na inicialização. Se a conta
demonstrativa já existir, seus novos logins continuam usando o exemplo temporário.
