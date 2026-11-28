# Entrega Final — Residência em Software & IA

**Projeto:** Bradesco — Simulação e acompanhamento de financiamentos.  
**Natureza:** MVP acadêmico, sem vínculo com operação bancária real.  
**Equipe:** Leonardo Bruno Silva Lima; Wlademir Rodrigues de Lima Filho; Breno Jose Alcantara de Santana; Juan Lucas Cariolano Nascimento; Valesca Ramos dos Santos.  
**Squad/turma e prazo oficial:** não informados. O modelo fornecido não define uma data preenchida.  
**Versão de referência:** evolução de `Projeto_Bradesco_Demo_Sessao`, com 44 testes automatizados na última entrega validada.

Este relatório reúne a evolução registrada na conversa e o que está implementado no código. Não substitui dados ainda não fornecidos pela equipe. **ChatGPT/Codex apoiaram o desenvolvimento; a aplicação não chama um modelo de IA durante o uso.** Portanto, o requisito de MVP com IA integrada ao produto permanece parcialmente atendido. As regras financeiras, a aprovação e o controle de acesso são determinísticos.

## Matriz de atendimento aos requisitos

Autoavaliação documental, sem atribuição de nota. Links e implantação devem refletir o resultado efetivamente publicado.

| Item | Situação | Evidência ou lacuna |
|---|---|---|
| 1.1 Código-fonte e IA | Parcial | Código completo; endereço do repositório abaixo. Não há API de IA no produto. |
| 1.2 Integrações e prompts | Parcial | Apoio de IA ao desenvolvimento e prompts documentados; sem prompts de inferência em execução. |
| 1.3 Guia de implantação | Parcial | Execução local e configuração documentadas. Frontend publicado sozinho não hospeda a API Java nem o banco. |
| 1.4 Repositório de prompts | Atendido com limite histórico | Registro Markdown/CSV versionável, reconstruído nesta entrega; não representa commits antigos. |
| 1.5 Prompts que falharam | Atendido documentalmente | Dois casos no documento de até uma página, com correção e validação. |
| 2.1 Problema, solução e demonstração | Parcial | Fluxo financeiro demonstrável e apoio de IA explicados. Inovação por IA em execução ainda ausente. |
| 2.2 Custos e viabilidade | Parcial | Modelo de custos e trade-offs apresentados. Gastos reais e plano de hospedagem não informados. |
| 2.3 Qualidade e aprendizados | Atendido no escopo descrito | Testes, controles, limites e falhas de saída de IA documentados; sem avaliação de modelo em produção. |
| 2.4 Futuro e equipe | Parcial | Evoluções e integrantes com responsabilidades confirmadas nesta conversa; turma não informada. |

## 1.1 Código-Fonte e Integrações de IA

**Repositório GitHub:** https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2  
**Interface publicada:** Implantação ainda não concluída; projeto Vercel criado, aguardando conexão PostgreSQL.  
**API pública:** Ainda não publicada; será servida em /api na mesma origem da interface.

O repositório foi criado na conta da equipe; os demais endereços serão registrados após a conclusão e verificação da implantação. Uma publicação de frontend não será apresentada como implantação completa enquanto a autenticação e as operações de dados não funcionarem na API acessível por HTTPS.

### Código e arquitetura

| Camada | Tecnologia e responsabilidade |
|---|---|
| Interface | Next.js 14.2.35, React 18, TypeScript e Tailwind: telas, formulários, temas e chamadas REST. |
| API | Java 17+, Spring Boot 4.1.1, validação de dados e regras de negócio. JDK 21 é recomendado no guia local. |
| Persistência | Spring Data JPA/Hibernate; H2 em arquivo localmente e perfil PostgreSQL para implantação Vercel. |
| Documentos | Apache PDFBox 3.0.6 e fonte DejaVu para minuta e boleto demonstrativos. |
| Verificação | Testes Java/JUnit e integração HTTP; build de produção do frontend e verificações no navegador. |
| Apoio de engenharia | ChatGPT/Codex na interpretação de solicitações, geração/revisão de código, testes, documentação e diagnóstico de execução. |

Fluxo operacional: navegador → API Spring Boot → banco. A API também gera os PDFs. Não existe uma etapa de inferência de IA nesse caminho. Os arquivos principais ficam em `frontend/`, `backend/`, `AMORTIZACAO.md`, `DEMONSTRACAO.md` e `COMANDOS_GIT_BASH.md`.

### Funcionalidades implementadas

- Cadastro e login com dados validados; área Cliente restrita ao titular, sem cadastro de terceiros.
- CPF inicialmente oculto, edição de e-mail, telefone e renda; nome, CPF e nascimento permanecem vinculados à conta.
- Bens privados por usuário, com categorias Veículos, Imóveis e Outros, filtros e edição dos detalhes.
- Simulação Price e SAC; entrada, taxa mensal, cronograma, juros totais e taxa anual efetiva.
- Análise automática pelas regras do projeto: idade mínima de 18 anos, score interno de pelo menos 600, renda superior a três vezes a maior prestação e financiamento de até 90% do valor do bem.
- Acompanhamento de propostas, contratos, parcelas, atraso, pagamentos simulados, antecipações e quitação.
- Pop-up de encargos antes do envio da proposta e aba para simular pagamento em atraso.
- Minuta em PDF com condições financeiras originais, cronograma vigente e histórico de antecipações.
- Boleto demonstrativo com valor atualizado, multa, mora e desconto; abrir ou baixar não registra pagamento.
- Tema escuro inicial, opção clara salva e identidade visual baseada no guia fornecido.

O score é um dado interno demonstrativo; não vem de um bureau de crédito. A análise automática aplica condições explícitas do código, sem previsão estatística, IA ou integração bancária.

## 1.2 Documentação de Integrações de IA e Engenharia de Prompt

### Uso efetivo de IA

O histórico mostra uso de ChatGPT/Codex como ferramenta de desenvolvimento: decompor solicitações, propor alterações, revisar implementação, escrever testes e explicar erros. Não foi identificado SDK de modelo, chave de IA, chamada à OpenAI/Anthropic, LangChain, modelo local ou agente de IA operando no núcleo do aplicativo.

| Pergunta | Resposta verificável |
|---|---|
| Há API de IA chamada pelo usuário do site? | Não. Os endpoints financeiros executam regras e cálculos Java. |
| Há prompt de sistema do produto? | Não há prompt de inferência integrado ao aplicativo. |
| Há prompts registrados? | Sim, pedidos e reformulações de desenvolvimento, reconstruídos a partir da conversa. |
| Existe avaliação de qualidade de um modelo em produção? | Não, pois não há inferência em produção. |
| O uso de ChatGPT/Codex prova cumprimento integral de “AI-Powered”? | Não. É apoio ao processo de engenharia, distinto de IA no produto. |

### Prática de formulação e verificação

Os pedidos evoluíram de instruções amplas para critérios observáveis: preservar o restante do sistema; usar somente o titular autenticado; mostrar encargos antes da confirmação; permitir escolher o efeito da antecipação; manter apenas um exemplo de demonstração. Um ajuste passou a exigir também seu comportamento no banco e sua validação, além da aparência da tela.

As respostas da IA foram tratadas como propostas de implementação: confrontar o pedido com a saída, revisar o código, executar testes pertinentes e verificar o fluxo. Nenhum texto gerado autoriza por si só acesso a dados de outra conta ou altera as regras financeiras.

Evidências versionadas: `docs/prompts/REGISTRO_PROMPTS.md` e `docs/prompts/RASTREABILIDADE_PROMPTS.csv`. As citações literais são distinguidas de paráfrases. Não se atribuem datas ou commits históricos que não estejam comprovados.

## 1.3 Documentação e Guia de Implantação (Readme.md)

O guia operacional completo é o `README.md`, complementado por `COMANDOS_GIT_BASH.md` e `README_DEPLOY_VERCEL.md`. Antes da primeira execução local, copiar `frontend/.env.local.example` para `frontend/.env.local`, conforme o README; essa configuração aponta a interface para a API local. Estes passos resumem a reprodução local, na raiz do projeto:

```bash
# Terminal da API
cd backend
bash mvnw spring-boot:run
```

```bash
# Outro terminal, partindo da raiz
cd frontend
npm install
npm run dev
```

No modo padrão, a interface abre em `http://localhost:3000` e a API usa `http://localhost:8081`. Para um único artefato, `bash build.sh` compila o frontend estático e o inclui no JAR; depois, `java -jar backend/target/demo-0.0.1-SNAPSHOT.jar` serve ambos na porta 8081.

### Variáveis e persistência

| Variável | Uso |
|---|---|
| `NEXT_PUBLIC_API_URL` | Endereço público da API usado pelo navegador; configurado antes do build do frontend. |
| `SERVER_PORT` | Porta do processo Spring Boot. |
| `CORS_ALLOWED_ORIGINS` | Origens autorizadas da interface, incluindo a URL HTTPS publicada. |
| `DB_URL` | Conexão do banco. O padrão local é `jdbc:h2:file:./razao-db`. |
| `DB_USERNAME` / `DB_PASSWORD` | Credenciais locais/servidor, quando aplicáveis; não incluir segredos reais no repositório. |
| `DEMO_ENABLED` | Controla a carga inicial da conta demonstrativa; padrão local habilitado. |
| `H2_CONSOLE_ENABLED` | Console H2; desabilitado por padrão. |

Não são necessárias chaves de IA na versão atual. Variáveis `NEXT_PUBLIC_` ficam públicas e não podem guardar segredos.

O caminho relativo do H2 depende da pasta em que a API é iniciada. Ao atualizar, preservar o banco e suas configurações, com o servidor encerrado. O arquivo do banco não acompanha a distribuição nem deve ser compartilhado com dados pessoais.

### Publicação na Vercel

A configuração `vercel.json` usa Vercel Services: frontend Next.js estático e API Java em container (`Dockerfile.vercel`), com `/api/**` encaminhado à API na mesma origem HTTPS. O perfil `production` usa driver PostgreSQL e exige `DB_URL` JDBC, `DB_USERNAME` e `DB_PASSWORD` privados. O H2 em arquivo permanece disponível localmente e não é usado como banco persistente da Vercel. A configuração e seus testes locais não comprovam uma publicação online; o estado final da implantação está nos links e registros desta entrega.

Critério de conclusão: abrir a URL pública, autenticar, consultar o bem privado, simular, abrir PDF e verificar persistência no serviço de dados. Se somente a interface tiver sido publicada, registrar esse limite explicitamente. A seção de implantação do README deve conter os endereços e o estado final verificado.

## 1.4 Versão Final do Repositório de Prompts com Rastreabilidade

O registro de prompts integra o mesmo repositório do código e contém identificador, versão, origem da formulação, problema, alteração e validação. O CSV permite filtrar por etapa; o Markdown explica o contexto e aponta os arquivos relacionados.

**Limite histórico:** esse registro foi reconstruído nesta entrega com base na conversa e nos arquivos disponíveis. A criação de um commit agora documenta esta consolidação. Não comprova que cada etapa passada já tinha um commit próprio ou permite recuperar mensagens não preservadas.

Para rastreabilidade posterior, novos ajustes devem acrescentar linhas/versões ao registro e entrar em commits com descrição do resultado. Os exemplos de falha remetem aos mesmos IDs, evitando um relato separado sem ligação com o código.

## 1.5 Exemplos de Prompts que Falharam

O documento de até uma página está em `docs/PROMPTS_FALHOS.md`. Contém dois casos:

1. **Quantidade de exemplos — P10 v1/v2:** o pedido de um único bem demonstrativo recebeu três exemplos. O ajuste restringiu a carga a um Honda Fit e criou migração limitada aos exemplos automáticos antigos.
2. **Execução no diretório errado — P03 v1/v2:** comandos presumiam nomes de pasta ou estrutura de extração incompatíveis com o ambiente do usuário. A revisão passou a conferir a raiz do ZIP, explicitar o diretório e orientar execução e portas identificáveis.

Cada caso distingue pedido, saída incorreta, reformulação e verificação. Os ajustes são descritos como sínteses quando não há transcrição literal disponível.

## 2.1 Problemática, Solução Proposta e Demonstração

### Problema e proposta

Quem compara financiamentos precisa compreender prestação, juros, saldo e efeitos de atraso ou antecipação. A primeira interface também permitia operar como um cadastro de várias pessoas e compartilhava o catálogo de bens. Isso não correspondia à experiência de um cliente acompanhando seus próprios dados.

A proposta é um portal de simulação e acompanhamento individual, com transparência dos valores e confirmação antes das operações. A identidade Bradesco é uma referência visual acadêmica, sem representar um canal oficial da instituição.

O apoio de IA ajudou a produzir e revisar incrementos. O histórico documenta retrabalho e correções, mas não oferece horas medidas, produtividade comparativa ou métricas para afirmar um ganho percentual. A oportunidade futura de IA é explicar resultados em linguagem simples, sem assumir o cálculo ou a decisão de crédito.

### Matemática financeira implementada

A prestação é composta por juros e amortização do principal. Na **Price**, a prestação base é fixa; a parte de amortização cresce com a redução dos juros. No **SAC**, a amortização-base é constante e as prestações diminuem. A última linha ajusta os centavos para encerrar o saldo.

```text
PV = valor do bem - entrada
Price: PMT = PV × i / (1 - (1 + i)^(-n))
SAC: amortização-base = PV / n
Juros do período = saldo inicial × i
Taxa anual efetiva = ((1 + i)^12 - 1) × 100
```

`i` é a taxa mensal decimal e `n` o prazo. Com taxa zero, o principal é dividido pelo prazo. O código usa BigDecimal DECIMAL128 e valores monetários arredondados em centavos por HALF_UP; períodos fracionários de desconto usam exponenciação fracionária.

A antecipação utiliza o valor presente das parcelas futuras, descontado à taxa contratada. A soma nominal das parcelas futuras é diferente do saldo para quitação hoje. O usuário pode reduzir prazo, reduzir prestação ou quitar; deve regularizar antes as parcelas vencidas ou com vencimento no dia. Os pagamentos pessoais anteriores e as condições financeiras originais do contrato são preservados.

A convenção de datas usa meses de calendário e fração proporcional ao período mensal; a data financeira usa America/Sao_Paulo. Não são incluídos IOF, seguros, tarifas ou indexadores, e o resultado não é CET nem uma oferta bancária real. As referências do Banco Central e demais premissas estão em `AMORTIZACAO.md`.

### Clareza do atraso e exemplo verificável

Depois do vencimento: multa única de 2% e mora simples de 0,033% por dia, ambas sobre o valor original. Para R$ 1.000,00 e dez dias, multa de R$ 20,00, mora de R$ 3,30 e total de R$ 1.023,30. No vencimento, zero dias, não há esses encargos. A aba de consulta de atraso não altera pagamentos nem status.

### Privacidade e diferenças do MVP

Cada bem novo recebe o proprietário a partir da sessão autenticada. A API verifica essa relação ao listar, buscar, editar, simular e solicitar; esconder cards não seria suficiente. Dados financeiros, parcelas e PDFs também verificam o titular. Na troca de conta, a interface limpa o estado e ignora respostas antigas.

Na migração do catálogo antigo, somente o histórico com um único CPF identificável permite atribuição automática. Bens sem autoria identificável ou com vários titulares são preservados, mas ficam ocultos. Não se entrega o catálogo ao primeiro usuário que entrar.

Senhas usam PBKDF2-HMAC-SHA256, salt individual e 310 mil iterações. Sessões usam token aleatório, com somente seu hash no banco; expiram em 12 horas. Cinco erros de senha bloqueiam o login por 15 minutos. A ocultação visual do CPF é uma proteção de exibição; o controle real de acesso fica na API. O cadastro valida formato e consistência, sem comprovar externamente titularidade de CPF ou e-mail.

### Demonstração em até dez minutos

O roteiro cronometrado está em `docs/ROTEIRO_PITCH.md`. O acesso fictício é `demonstracao@projeto.local`, senha `DemoBradesco2026`.

O único exemplo automático é um Honda Fit de R$ 35.000,00, entrada de R$ 10.000,00, principal de R$ 25.000,00, Price em 12 meses a 1,50% a.m. No login demonstrativo válido, a primeira parcela fica vencida há dez dias e as demais a vencer. O contrato permanece aprovado enquanto houver saldo; o status de atraso é apresentado nas parcelas/pagamentos.

O botão Pagar apresenta o boleto fictício antes da confirmação. A minuta e o boleto são documentos demonstrativos; o boleto destaca **SEM VALIDADE PARA PAGAMENTO** e não gera linha digitável, código de barras ou Pix válidos.

F5 e navegação preservam os testes da sessão atual. Novo login restaura somente o financiamento automático, revoga as sessões demonstrativas anteriores e invalida prévias antigas. Senha errada não reinicia o exemplo. Contas comuns e financiamentos personalizados mantêm seus registros permanentes.

## 2.2 Análise de Custo e Viabilidade Econômica

| Categoria | Situação nesta entrega |
|---|---|
| Chamadas a modelos pelo aplicativo | Zero chamadas; custo incremental de API de IA por operação do produto: R$ 0. |
| Assinatura/créditos usados no desenvolvimento | Não informado pela equipe. Não é possível deduzir o gasto a partir da conversa. |
| Hospedagem do frontend | Plano, consumo e preço efetivo ainda não informados; não se presume gratuidade permanente. |
| API, banco e armazenamento | Exigem orçamento e infraestrutura compatível com persistência; custo real não informado. |
| Operação e manutenção | Monitoramento, backup, suporte e correções precisam ser considerados; esforço não medido. |

Custo de modelo igual a zero não significa custo total igual a zero. O cenário atual é `custo total = frontend + API + banco + operação + desenvolvimento`. Em uma integração futura, acrescentar `chamadas × (tokens de entrada × preço de entrada + tokens de saída × preço de saída)`, respeitando a unidade de cobrança do fornecedor. Sem modelo, volume e preços escolhidos, não há estimativa monetária confiável.

Regras financeiras determinísticas favorecem reprodução e verificação, com a contrapartida de não oferecer diálogo generativo personalizado. O H2 simplifica o ambiente de apresentação, mas exige cuidado com arquivo, concorrência, persistência e cópias de segurança. Uma interface estática é simples de distribuir; a API e o banco continuam tendo requisitos próprios.

Para escala de produção, medir latência, usuários simultâneos e volume de dados; escolher banco e hospedagem persistentes; dimensionar observabilidade e backup; e validar o custo por usuário. Não foram realizados benchmark de carga, análise financeira de operação bancária nem comprovação de economia em escala.

## 2.3 Limites, Qualidade e Aprendizados

### Garantia de qualidade e falha da IA

A versão de referência registra **44 testes automatizados aprovados**. Eles cobrem validações de conta, autenticação, isolamento, cálculo, centavos, pagamentos e concorrência, antecipação, quitação, PDFs, carga/migração demonstrativa e restauração por sessão. O código dos testes fica em `backend/src/test/java`; o comando é `bash backend/mvnw -f backend/pom.xml test` na raiz.

Um teste aprovado não comprova ausência de todas as falhas nem substitui verificação do ambiente publicado. O frontend também exige build e validação do fluxo navegador → API → persistência. O pitch deve mostrar a instância efetivamente em uso, com o backend configurado e seu estado identificado.

Se ChatGPT/Codex gerar uma alteração incorreta, a saída deve ser corrigida antes de incorporação: comparar com o pedido, revisar regras e permissões, reproduzir com cenários conhecidos, executar os testes e conferir o resultado. Se a ferramenta estiver indisponível, a aplicação continua operando, porque não depende de inferência; perde-se o apoio de desenvolvimento.

A autorização e a matemática não são delegadas a texto gerado. A entrega não contém aprovação de crédito por LLM, assistente financeiro generativo, recomendação personalizada ou geração de cobrança real. O histórico disponível não comprova uma decisão formal de abandonar essas integrações por falta de confiabilidade; elas são limitações do escopo implementado.

### Aprendizados registrados

- Uma aparência de privacidade não garante isolamento: a propriedade do bem precisava existir e ser conferida em todas as operações da API.
- Quantidade e critérios de aceite precisam ser explícitos: o pedido de um exemplo não autorizava três cadastros.
- Prompts para execução precisam considerar pasta extraída, versão e porta. Um servidor antigo aberto pode apresentar outra tela mesmo com o código correto disponível.
- Soma futura e valor presente respondem a perguntas diferentes; explicar essa diferença é parte da qualidade do produto.
- A demonstração deve permitir repetição sem apagar os dados pessoais; reset restrito, transação e controle de versão são necessários.
- Alterar o banco por conveniência pode destruir a evidência do problema. As correções preservaram registros pessoais e trataram migrações especificamente.

### Limites materiais

Não há integração bancária, pagamento real, análise de score externa, verificação de identidade/e-mail, cálculo completo de CET, homologação jurídica dos documentos ou certificação de conformidade. O token fica em sessionStorage, exigindo prevenção de XSS; o H2 e a carga demo são adequados à apresentação controlada, não uma garantia de prontidão para produção.

A marca e as referências visuais não constituem endosso do banco. O arquivo é um MVP acadêmico de financiamento, não um serviço de crédito nem aconselhamento financeiro individual.

## 2.4 Evoluções Futuras e Equipe

### Evoluções ainda não implementadas

1. Integrar IA para explicar, em linguagem simples, dados já calculados, com resposta estruturada, limites de uso, rastreio de modelo/prompt e fallback determinístico. Manter valores e autorização decididos pela API.
2. Criar avaliações para respostas da IA: fidelidade aos números, recusa de inventar taxas, proteção de dados pessoais e clareza para leigos; avaliar custo e latência antes de publicar.
3. Concluir e operar a conexão PostgreSQL online, acrescentar migrações versionadas, backup restaurável, monitoramento e testes de carga.
4. Implementar verificação de e-mail/identidade, revisão da autenticação para produção e política de dados pessoais.
5. Ampliar a comparação financeira com custos e regras contratadas de fato, se houver uma integração autorizada; obter suporte jurídico e financeiro adequado.
6. Melhorar os rótulos da simulação e acrescentar ajuda contextual. A sugestão “Parcelas fixas/Parcelas que diminuem” não deve ser anunciada como já aplicada sem conferir a interface final.

### Equipe e responsabilidades

Integrantes e responsabilidades informados pelo usuário nesta conversa para a consolidação da entrega:

| Integrante | Responsabilidade informada |
|---|---|
| Leonardo Bruno Silva Lima | Backend e design |
| Wlademir Rodrigues de Lima Filho | Backend |
| Breno Jose Alcantara de Santana | Documentação |
| Juan Lucas Cariolano Nascimento | Frontend |
| Valesca Ramos dos Santos | Documentação |

Antes da apresentação, confirmar squad/turma e prazo, substituir os links ainda pendentes e conferir o estado de implantação. O material já explicita as lacunas para que elas não sejam apresentadas como entregas concluídas.
