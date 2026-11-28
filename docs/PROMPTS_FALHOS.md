# Prompts que falharam — dois casos

Registro reconstruído da conversa para o item 1.5. Os ajustes abaixo são sínteses, não transcrições de mensagens ausentes. IDs remetem ao registro Markdown/CSV de prompts.

## 1. Um exemplo solicitado, três produzidos — P10 v1/v2

**Pedido (paráfrase):** deixar um único bem/financiamento de demonstração para testar atraso e pagamento.

**Falha observada:** a implementação inicial criou três exemplos automáticos: Corolla, Honda Fit e apartamento. A saída ultrapassou a quantidade solicitada, mesmo que facilitasse demonstrar estados diferentes.

**Ajuste do prompt/critério de aceite:** manter somente um Honda Fit com financiamento aprovado e primeira parcela atrasada; migrar apenas os exemplos automáticos anteriores; preservar contas e bens pessoais; impedir duplicação ao reiniciar.

**Validação do output:** revisão da rotina de carga e testes em `DemoFinanceiroIntegrationTest`, `DemoMigracaoIntegrationTest` e `DadosDemonstracaoColisaoTest`. Foram verificados exemplo único, migração dos três antigos, idempotência e proteção de dados pessoais. O código passou a registrar a versão da carga demonstrativa.

## 2. Comandos com caminho presumido — P03 v1/v2

**Pedido (trecho literal):** “me fale os comandos que ja vai direto pro arquivo, vou falar para extrairem direto nos downloads”.

**Falha observada:** orientações presumiam um nome de pasta ou posição de `backend/` que não correspondia à extração usada. Os prints mostraram `cd: No such file or directory` e `mvnw: No such file or directory`. Em outra etapa, a tela aberta pertencia a uma versão diferente da distribuída.

**Ajuste do prompt/critério de aceite:** conferir o nome e a raiz real do ZIP, explicitar extração e diretório por terminal, localizar o wrapper quando necessário e usar portas identificáveis ao testar outra cópia. A revisão também preservou o banco, sem instruir apagá-lo.

**Validação do output:** estrutura do ZIP e arquivos de login conferidos; revisão de quoting de Git Bash/PowerShell e das portas da API/interface. A caixa de demonstração e o endereço `Local` do terminal passaram a ser evidências para identificar a versão. Não se presume acesso à máquina do usuário nem execução remota dos comandos no Windows.

**Aprendizado comum:** uma resposta plausível da IA precisa de critérios observáveis e conferência do resultado; quantidade, caminho, versão e preservação dos dados fazem parte do pedido.
