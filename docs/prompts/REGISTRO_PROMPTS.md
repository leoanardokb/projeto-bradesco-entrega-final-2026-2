# Registro de prompts e decisões

## Escopo e rastreabilidade

Este registro foi **reconstruído nesta entrega a partir da conversa**. Os IDs são
etapas editoriais; não atribuem datas, commits ou versões históricas de Git.
**v1/v2** distinguem revisões da mesma orientação, não versões do produto.
Trechos literais preservam a escrita do usuário; paráfrases estão identificadas.
Capturas e vídeos mencionados são evidências relatadas na conversa, não arquivos
anexados a este registro. O versionamento deste material começa com sua inclusão
no repositório; alterações posteriores devem preservar IDs e registrar revisões.

O detalhamento de problema, pedido, ajuste, validação, evidência e situação está
em [RASTREABILIDADE_PROMPTS.csv](RASTREABILIDADE_PROMPTS.csv), delimitado por ponto e vírgula,
em UTF-8. O CSV contém 17 registros para 14 etapas.

## Uso de IA

ChatGPT/Codex apoiaram análise, implementação, revisão, testes e documentação.
A aplicação atual **não chama APIs de IA**: aprovação e cálculos usam regras
programadas. Os registros abaixo são prompts de desenvolvimento, não templates
executados no produto. APIs, modelos, tokens e gastos de desenvolvimento não
foram informados pela equipe; não se atribuem esses dados retroativamente.

## Resumo das etapas

| ID / versão | Origem e decisão | Evidência principal |
|---|---|---|
| P01 / v1 | Literal: “nao altere nada alem disso”. Identidade Bradesco e área Cliente do titular. | `ClienteAtualIntegrationTest`; logos do guia. |
| P02 / v1 | Literal: “quero que deixe todo o site no tom escuro como padrao”. CPF oculto e login centralizado. | `ThemeToggle`, `CpfVisibility`, tela de login. |
| P03 / v1 | Literal: “ao executar o primeiro comando no bash deu isso ai”. Caminho presumido falhou. | Captura relatada: pasta inexistente. |
| P03 / v2 | Literal: “me fale os comandos que ja vai direto pro arquivo”. Localização e extração explícitas. | `COMANDOS_GIT_BASH.md`; conferir pasta e porta. |
| P04 / v1 | Literal: “listando apenas as mais importantes para apresentar ao monitores”. Comparação por tópicos. | `ALTERACOES.md`. |
| P05 / v1 | Literal: “meu colega de time fez algumas alteraçoes”. Comparar e incorporar mudanças explicadas em vídeo. | Perfil, bens e minuta PDF. |
| P06 / v1 | Literal: “aprimore a parte da armotizaçao baseado nos parametros reais”. Price/SAC, tabela e antecipação. | `CalculoFinanceiroTest`; `AMORTIZACAO.md`. |
| P07 / v1 | Literal: “os bens estao sendo passsados entre um e outro”. Propriedade por conta e troca de sessão. | `PrivacidadeEAtrasoIntegrationTest`; migração de proprietários. |
| P08 / v1 | Literal: “por um pop up na hora de finalizar a simulaçao”. Confirmar os encargos antes do envio. | `ConfirmacaoEncargos`. |
| P09 / v1 | Literal: “ver quanto pagara caso se atrase”. Simular dias, multa, mora e total. | `SimulacaoAtrasoPanel`; testes de não alteração. |
| P10 / v1 | Paráfrase: pedido de um bem gerou três exemplos. Falha de escopo. | Lista dos exemplos antigos na migração. |
| P10 / v2 | Paráfrase: corrigir para um Honda Fit com parcela atrasada. | `DadosDemonstracaoService` V2; testes de migração. |
| P11 / v1 | Paráfrase: boleto fictício antes do pagamento simulado. | `BoletoDemonstrativoIntegrationTest`. |
| P12 / v1 | Paráfrase: novo login válido restaura somente o exemplo automático. | `DemoSessaoIntegrationTest`; 44 testes na entrega-base. |
| P13 / v1 | Paráfrase: diagnosticar versão/porta incorreta sem apagar dados. | Tela de login entregue e guia de execução. |
| P14 / v1 | Paráfrase: consolidar a entrega com limites honestos da IA. | Documentação final e este registro reconstruído. |

## Critério de aceitação

Cada resultado proposto pela IA exige conferência com o pedido e evidência no
código, testes ou navegação. Os dois casos de falha estão resumidos em
[../PROMPTS_FALHOS.md](../PROMPTS_FALHOS.md). Boleto e contrato são demonstrativos;
a taxa financeira é informada no simulador. Nenhuma evidência aqui comprova
integração bancária, chamada de modelo em produção ou titularidade externa de CPF.


## P14 — v2: artigos técnicos e apresentação separados

**Pedido literal:** “a apresentaçao fica em um pdf a parte foque so nos artigos do projeto”.

**Ajuste:** o documento principal passou a reunir arquitetura, banco, privacidade, segurança, matemática financeira, demonstração, qualidade e uso de IA. A apresentação permaneceu em PDF separado. A publicação usa GitHub e Vercel com PostgreSQL Neon; as credenciais ficam no ambiente do servidor.

**Evidências:** `docs/ARTIGOS_DO_PROJETO.md`, arquivos PDF/DOCX em `docs/arquivos/`, `README_DEPLOY_VERCEL.md` e `docs/VALIDACAO_IMPLANTACAO.md`. O registro acrescenta uma versão atual; não cria commits antigos nem passa a afirmar que existe IA integrada ao produto.
