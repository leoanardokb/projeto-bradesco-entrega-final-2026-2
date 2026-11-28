# Artigos do projeto — Bradesco Financiamentos

## Identificação, objetivo e método

Este documento reúne a documentação técnica do MVP acadêmico de simulação e acompanhamento de financiamentos. O objetivo é permitir que uma pessoa compreenda o valor das prestações, os encargos de atraso e o efeito da antecipação, acompanhando somente seus próprios dados. A referência Bradesco orienta a identidade visual; o projeto não representa um canal oficial nem uma operação bancária real.

A evolução foi incremental: requisitos discutidos na conversa, alterações de interface e API, conferência dos resultados e testes. O escopo inclui contas, bens, propostas, contratos, parcelas, pagamentos simulados, amortização e documentos demonstrativos. A aplicação utiliza regras determinísticas; ChatGPT/Codex apoiaram o desenvolvimento, sem integração de modelo de IA durante o uso.

Integrantes e responsabilidades confirmados pela equipe:

| Integrante | Responsabilidade |
|---|---|
| Leonardo Bruno Silva Lima | Backend e design |
| Wlademir Rodrigues de Lima Filho | Backend |
| Breno Jose Alcantara de Santana | Documentação |
| Juan Lucas Cariolano Nascimento | Frontend |
| Valesca Ramos dos Santos | Documentação |

Squad/turma e prazo oficial não foram informados. As descrições seguintes distinguem funções implementadas, verificações executadas e pendências de publicação.

## 1. Arquitetura e fluxos

O sistema separa apresentação, regras de negócio e persistência. A interface utiliza Next.js 14.2.35, React 18, TypeScript e Tailwind. A API utiliza Java 17+, Spring Boot 4.1.1, validação de dados e Spring Data JPA/Hibernate. O PDFBox 3.0.6 gera documentos com a fonte DejaVu.

O fluxo principal é navegador → API REST → banco. A interface coleta dados e apresenta resultados; a API repete as validações, verifica o titular e calcula valores. A aprovação automática aplica regras explícitas, sem previsão estatística ou análise por IA. As chamadas de autenticação são públicas; as demais operações exigem sessão válida.

Após criar a conta e entrar, o usuário informa renda em Cliente, cadastra um bem, simula as condições e pode solicitar financiamento. Um pop-up explica multa e mora antes do envio. A análise gera contrato e parcelas quando aprovada; o detalhe permite consultar documentos, simular atraso, registrar pagamento ou antecipar valores.

O visual evoluiu do nome Razão para a referência Bradesco, usando o guia fornecido. O login foi centralizado, o tema escuro tornou-se padrão e foi acrescentada a opção clara persistida no navegador. A estrutura de navegação também foi adaptada ao celular. Essas mudanças preservam o fluxo financeiro, sem transformar a área Cliente em cadastro de terceiros.

Localmente, frontend e API podem rodar separados ou ser empacotados no mesmo JAR. A configuração Vercel usa dois serviços em containers: interface estática exportada pelo Next.js e servida por Nginx, e API Java. As rotas `/api/**` seguem para a API antes das páginas, mantendo ambos na mesma origem HTTPS [4].

## 2. Banco de dados e compatibilidade

O domínio contém contas de acesso, sessões, clientes financeiros, bens, financiamentos, contratos, parcelas e histórico de amortizações. Conta e cliente têm responsabilidades distintas: a conta autentica; o registro financeiro armazena renda e score interno. O vínculo pelo CPF mantém o cliente associado ao titular.

Cada financiamento referencia um cliente e um bem, possui contrato e parcelas. O contrato guarda as condições financeiras originais. A amortização acrescenta histórico e pode substituir parcelas futuras; os registros anteriores ficam inativos, mantendo os pagamentos já realizados. O cronograma vigente e a condição original continuam distinguíveis.

No desenvolvimento, o H2 persiste em arquivo, por padrão `jdbc:h2:file:./razao-db`. O caminho depende da pasta de execução da API. Reiniciar o processo não deve apagar contas ou pagamentos. A atualização exige preservar o banco e a configuração; iniciar em outra pasta pode criar um banco novo e dar a impressão de perda de dados.

Para hospedagem, foi acrescentado perfil `production` com PostgreSQL, driver JDBC, dialeto e pool configuráveis. O disco de um container não é o armazenamento permanente da aplicação. Contas, sessões e dados financeiros devem ficar no PostgreSQL externo. Os arquivos H2 locais não são importados automaticamente.

Os detalhes dos bens são representados em JSON numa coluna `text`, compatível com H2 e PostgreSQL. A validação documentou conversão do CLOB anterior, preservando caracteres acentuados, sem Large Objects/OID no PostgreSQL. Há ajustes específicos para categorias antigas e novos campos. O projeto usa `ddl-auto=update` e compatibilizações pontuais; ainda não possui um histórico completo de migrações com ferramenta dedicada.

A inicialização demonstrativa é idempotente após gravar sua versão. Em banco totalmente vazio, dois primeiros processos concorrentes podem disputar a criação inicial; o preparo do esquema e da carga deve anteceder a liberação de tráfego. O reset de login possui bloqueio próprio e não depende desse comportamento de bootstrap [5].

## 3. Privacidade e propriedade dos bens

O catálogo originalmente compartilhado contrariava a experiência individual solicitada. A correção passou a gravar o proprietário de cada bem a partir da conta autenticada, sem aceitar uma identificação arbitrária enviada pelo navegador. A propriedade é verificada ao listar, consultar, editar, simular e solicitar financiamento.

A proteção abrange também financiamentos, contratos, parcelas, PDFs e antecipações. Uma conta não ganha acesso ao informar o ID de outra. A interface limpa o estado na troca de usuário e descarta respostas de requisições antigas; uma resposta 401 de uma sessão encerrada não deve revogar uma sessão nova.

Os registros antigos não continham autoria confiável. A migração atribui proprietário somente quando o histórico aponta um único CPF com conta correspondente. Bens sem histórico identificável ou usados por mais de um titular permanecem preservados e ocultos. Eles não são entregues ao primeiro login; nesses casos, o cadastro deve ser refeito na conta correta.

CPF oculto é um controle de exibição. O titular ainda recebe seus próprios dados autenticados; a segurança não depende da máscara visual. E-mail, telefone e renda podem ser atualizados, enquanto nome, CPF e nascimento permanecem vinculados ao cadastro de acesso. A validação de formato não comprova externamente identidade ou titularidade de e-mail.

## 4. Segurança e consistência das operações

As senhas são armazenadas com PBKDF2-HMAC-SHA256, salt individual e 310 mil iterações. O login emite token aleatório de 256 bits; somente o hash SHA-256 do token fica no banco. A sessão dura 12 horas, e o logout a revoga. Cinco erros de senha provocam bloqueio temporário de 15 minutos.

No navegador, o token fica em `sessionStorage` e segue no cabeçalho `Authorization: Bearer`. Essa opção exige prevenção de XSS e uso de HTTPS na publicação. Os controles existentes não constituem auditoria formal, certificação de conformidade ou prontidão automática para produção.

Pagamentos e amortizações usam transações e bloqueio do financiamento. A API recusa pagamento duplicado e parcelas já pagas ou substituídas. O valor recebido precisa corresponder ao montante calculado para a data; uma quantia livre não substitui o cálculo do servidor.

A confirmação de antecipação exige a versão do financiamento e a data da prévia. Se houver pagamento concorrente, mudança de estado ou de dia, a cotação precisa ser refeita. O controle evita confirmar uma decisão sobre saldo antigo. Operações de consulta, prévia e PDF não registram pagamento.

Credenciais de infraestrutura ficam no ambiente privado do servidor. Variáveis com prefixo `NEXT_PUBLIC_` são públicas e não devem conter senhas. Arquivos reais `.env`, bancos locais e tokens não fazem parte da entrega versionada.

## 5. Financiamento, matemática, atraso e documentos

### Regras de aprovação

A aprovação exige idade mínima de 18 anos, score interno de pelo menos 600, renda superior a três vezes a maior prestação e valor financiado de até 90% do bem. O score é demonstrativo, sem consulta a bureau. O prazo aceito é de 1 a 420 meses e a taxa mensal informada vai de 0% a 20%; esses limites são técnicos, não uma oferta de crédito.

### Price e SAC

A prestação reúne juros e amortização do principal. Na Price, a prestação base é fixa; com a redução do saldo, os juros diminuem e a amortização aumenta. No SAC, a amortização-base é constante e a prestação diminui. Com principal `PV`, taxa mensal decimal `i` e prazo `n`:

```text
PV = valor do bem - entrada
Price: PMT = PV × i / (1 - (1 + i)^(-n))
SAC: amortização-base = PV / n
Juros do período = saldo inicial × i
Taxa anual efetiva = ((1 + i)^12 - 1) × 100
```

Com taxa zero, divide-se o principal pelo prazo. Os cálculos usam BigDecimal DECIMAL128 e valores monetários com HALF_UP em centavos. A última prestação absorve o ajuste necessário para zerar o saldo. Exemplo validado: R$ 100.000,00 em 12 meses a 1% a.m. gera base Price de R$ 8.884,88 e última parcela de R$ 8.884,85 [1].

A taxa é informada pelo usuário; o sistema não calcula IOF, seguros, tarifas, indexadores ou CET completo. As fórmulas seguem as premissas documentadas do simulador, apoiadas em referências do Banco Central [2][3].

### Antecipação e quitação

A soma das parcelas futuras contém juros ainda não vencidos. O saldo para quitação hoje é calculado pelo valor presente desses fluxos, descontado à taxa contratada. Por isso, o valor de hoje pode diferir da prestação no vencimento e da soma nominal restante.

O pagamento extra pode reduzir o prazo, reduzir as prestações ou quitar todo o saldo. Na Price, reduzir prazo mantém a prestação base; no SAC, mantém a amortização-base. Reduzir parcela recalcula as condições no prazo restante. Parcelas vencidas ou com vencimento no dia precisam ser regularizadas antes da amortização extraordinária.

“Usar valor de quitação” apenas preenche o montante total. A prévia e a confirmação são etapas distintas. A conta pessoal mantém histórico e pagamentos anteriores. Datas usam America/Sao_Paulo, meses de calendário e fração proporcional ao período; as convenções e situações de primeiro período ampliado estão detalhadas em `AMORTIZACAO.md`.

### Encargos e consulta de atraso

Após o vencimento aplica-se multa única de 2%, mais mora simples de 0,033% por dia, ambas sobre o valor original. Para R$ 1.000,00 e dez dias: multa de R$ 20,00, mora de R$ 3,30 e total de R$ 1.023,30. No vencimento, zero dias, não há esses encargos.

A aba Simular atraso permite escolher parcela ativa em aberto e informar de 0 a 3650 dias após o vencimento. A API apresenta data simulada, multa, mora e total separadamente. É uma consulta hipotética: não altera vencimento, saldo, histórico ou status. O pagamento efetivo usa a data em que for registrado.

### Contrato e boleto em PDF

A minuta usa o número persistido do contrato e mostra condições originais, cronograma vigente e antecipações. O boleto demonstrativo informa titular, parcela, vencimento, emissão, original, multa, mora, desconto e valor atualizado. O botão Pagar abre a prévia antes da confirmação simulada.

Abrir ou baixar o PDF não paga a parcela. O boleto destaca **SEM VALIDADE PARA PAGAMENTO** e não contém linha digitável, código de barras ou Pix válidos. Ambos são documentos acadêmicos, sem homologação jurídica ou integração bancária.

## 6. Demonstração e estados

A conta fictícia `demonstracao@projeto.local`, com senha inicial `DemoBradesco2026`, contém um único Honda Fit: bem de R$ 35.000,00, entrada de R$ 10.000,00 e principal de R$ 25.000,00, Price em 12 meses a 1,50% a.m. A primeira parcela é restaurada para dez dias de atraso; as demais ficam a vencer.

O contrato continua Aprovado enquanto houver parcelas abertas; atraso é uma condição das parcelas/pagamentos. Confirmar pagamento marca a parcela como Paga. Encerrar todo o saldo muda o financiamento para Quitado. Não são necessários outros bens para ilustrar esses estados.

F5 e navegação preservam as ações do acesso atual. Um novo login válido restaura somente o financiamento automático, limpa seus testes de antecipação e revoga sessões demonstrativas anteriores. O bem, o financiamento e o contrato são preservados; as parcelas são reconstruídas com novos IDs. Senha errada não desfaz a sessão existente.

Contas pessoais e financiamentos personalizados mantêm dados permanentes. Reiniciar o processo não equivale a iniciar outro login: a persistência conserva o estado até a restauração específica. Na migração anterior, três exemplos automáticos foram substituídos por esse único bem, sem apagar dados pessoais. Os detalhes estão em `DEMONSTRACAO.md`.

## 7. Qualidade, validação e limites

A validação registrada reúne 44 testes automatizados aprovados, com zero falhas e erros, e verificações HTTP/navegador. A cobertura inclui autenticação, validações, isolamento, Price/SAC, centavos, atraso, concorrência de pagamentos, antecipação, quitação, PDFs, migrações e comportamento da demonstração.

Para a adaptação de hospedagem, foram verificados PostgreSQL 17 local, perfil de produção, JSON com acentos, preservação do H2 anterior e persistência após reiniciar a API. Conta, sessão, bem, pagamento e amortização permaneceram no PostgreSQL. A JRE Java 17 também foi exercitada com o esquema em `validate` e geração dos PDFs [5].

O build Docker local encontrou falta de espaço no ambiente de execução. A construção remota na Vercel gerou as imagens finais da API Java e da interface Nginx. A verificação publicada confirmou autenticação, acesso aos dados e documentos, além de pagamento e restauração da demonstração. A navegação foi exercitada no Chromium; detalhes e limites do teste estão em `docs/VALIDACAO_IMPLANTACAO.md`.

Os testes não equivalem a certificação bancária, avaliação de carga ou auditoria de segurança. Não há pagamento real, verificação externa de identidade, score externo ou cálculo completo de CET. A aplicação também não possui monitoramento e recuperação de backup comprovados em produção.

## 8. Uso de IA, prompts e evolução do projeto

ChatGPT/Codex apoiaram análise, implementação, revisão, explicação de erros e documentação. Não há API de IA, prompt de sistema ou agente generativo em execução no produto. Aprovação, cálculo e autorização são programados. O requisito acadêmico de IA integrada ao núcleo permanece uma lacuna; apoio de IA ao desenvolvimento não o comprova integralmente.

O registro em `docs/prompts/REGISTRO_PROMPTS.md` e `RASTREABILIDADE_PROMPTS.csv` reúne 17 registros para 14 etapas. Foi reconstruído nesta entrega a partir da conversa. IDs e versões organizam os ajustes; não são datas nem commits históricos fabricados. Citações literais e paráfrases são identificadas.

Dois casos orientaram os critérios de aceite. Em P10, o pedido de um exemplo recebeu três; a correção fixou um Honda Fit e limitou a migração aos exemplos automáticos. Em P03, comandos presumiam pastas incompatíveis com a extração; a revisão explicitou raiz do ZIP, diretório e portas, preservando o banco. Os casos completos estão em `docs/PROMPTS_FALHOS.md`, de até uma página.

Outras etapas trataram identidade visual, CPF oculto, perfil do titular, privacidade de bens, amortização, encargos, boleto e reset da demo. A lição técnica foi associar cada pedido a um comportamento verificável no código, nos dados e na interface. Uma saída plausível da IA não substitui a validação.

A execução atual não tem custo por chamada de modelo. Assinaturas ou créditos usados no desenvolvimento não foram informados. A publicação utiliza Vercel Hobby e Neon Free; consumo e custo operacional não foram estimados. Hospedagem, banco, manutenção e observabilidade exigem acompanhamento de seus limites e custos. Uma futura integração para explicar resultados precisaria medir tokens, qualidade, latência e custo, mantendo números e permissões sob controle da API.

## 9. Instalação e estado da publicação

Na raiz do projeto, preparar as configurações locais a partir dos exemplos:

```bash
[ -f backend/.env ] || cp backend/.env.example backend/.env
[ -f frontend/.env.local ] || cp frontend/.env.local.example frontend/.env.local
```

Em um terminal, executar `cd backend` e `bash mvnw spring-boot:run`. Em outro, partindo da raiz, executar `cd frontend`, `npm install` e `npm run dev`. O fluxo padrão usa localhost:8081 para a API e localhost:3000 para a interface. Requer JDK 17+ e Node.js 18.17+; o guia recomenda JDK 21 e Node.js 22 LTS. A distribuição local integrada usa `bash build.sh` e o JAR gerado.

Na Vercel, `vercel.json` define dois containers: `frontend/Dockerfile.vercel` compila a exportação Next.js e a serve com Nginx; `Dockerfile.vercel` compila e executa a API Java. `/api/**` é encaminhado antes da rota geral. O build força `NEXT_PUBLIC_API_URL=` para evitar uma API em localhost. O perfil de produção utiliza PostgreSQL e aceita as variáveis sensíveis `PGHOST`, `PGDATABASE`, `PGUSER` e `PGPASSWORD` injetadas pelo Neon. Também permite configuração manual com `DB_URL` JDBC, `DB_USERNAME` e `DB_PASSWORD`; uma URI PostgreSQL comum não substitui diretamente a URL JDBC. A configuração completa está em `README_DEPLOY_VERCEL.md` [4]. `CORS_ALLOWED_ORIGINS` contém as origens HTTPS exatas da interface, permitindo as operações do navegador através do proxy dos serviços.

Containers podem escalar até zero; o primeiro acesso pode demorar mais. Agendamentos internos não têm execução diária garantida sem instância ativa, embora os encargos consultados sejam calculados pela data atual. O pool, com padrão de três conexões por instância, e a proximidade do banco exigem planejamento. Credenciais e bancos de Preview/Production devem permanecer separados.

**Repositório de código e documentação:** https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2 — fontes e artigos enviados ao ramo main após a renovação da autorização do GitHub.

**Publicação verificada:** https://projeto-bradesco-entrega-final.vercel.app — interface, API Java e PostgreSQL Neon conectados. O fluxo online foi verificado por HTTP e no navegador, incluindo login, perfil Cliente, bem da demonstração e navegação dos financiamentos. A API também confirmou contrato/boleto PDF, pagamento e restauração do atraso no novo login demonstrativo.

A implantação final usa raízes de construção próprias para cada serviço e o padrão de roteamento dos exemplos oficiais de Services: `/api/(.*)` para a API, antes de `/(.*)` para a interface. Os registros de verificação estão em `docs/VALIDACAO_IMPLANTACAO.md`. A disponibilidade e os limites dos planos devem continuar sendo acompanhados pela equipe.

## Fontes, referências e evidências

[1] `AMORTIZACAO.md`: premissas, Price/SAC, desconto, convenções de datas e atraso; `DEMONSTRACAO.md`: carga e estados da demo.

[2] Banco Central, metodologia de financiamento com prestações fixas: https://www3.bcb.gov.br/CALCIDADAO/publico/exibirMetodologiaFinanciamentoPrestacoesFixas.do?method=exibirMetodologiaFinanciamentoPrestacoesFixas

[3] Banco Central, liquidação antecipada: https://www.bcb.gov.br/meubc/faqs/s/liquidacao-antecipada ; Resolução CMN nº 5.004/2022, art. 7º, citada na documentação financeira.

[4] `README.md` e `README_DEPLOY_VERCEL.md`; documentação Vercel utilizada: https://vercel.com/docs/services , https://vercel.com/docs/services/routing e https://vercel.com/docs/functions/runtimes/container . A disponibilidade Beta e o aceite pela conta devem ser conferidos na implantação.

[5] `docs/VALIDACAO_IMPLANTACAO.md`, código de `backend/src/main/java` e testes em `backend/src/test/java`. O resultado remoto de construção da imagem foi confirmado posteriormente pelos logs da Vercel; não substitui validação de runtime.

### Matriz dos artigos técnicos — itens 1.1 a 1.5

| Item solicitado | Material entregue | Situação e limite |
|---|---|---|
| 1.1 Código-fonte e integrações de IA | Pacote do código, arquitetura e referência do repositório | Fontes e documentação publicados no ramo main. Não há IA integrada à execução. |
| 1.2 IA e engenharia de prompt | Seção 8 e registro Markdown/CSV | Uso de IA no desenvolvimento documentado; sem APIs ou prompts operacionais de modelo. |
| 1.3 Documentação e implantação | Seções 1–9, README e guia Vercel | Execução local, PostgreSQL e fluxo publicado verificados; credenciais privadas mantidas na Vercel. |
| 1.4 Rastreabilidade dos prompts | 17 registros, 14 etapas e versões identificadas | Reconstrução documental atual; não simula histórico de commits antigos. |
| 1.5 Prompts que falharam | Documento separado com os casos P03 e P10 | Pedido, erro, ajuste e verificação explicitados, com limite de uma página. |
