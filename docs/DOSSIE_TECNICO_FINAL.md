# Dossiê Técnico e Acadêmico Final — Projeto Bradesco

## 1. Identificação, equipe e materiais

**Programa:** GROWUP / Residência em Software & IA — 2026.2.  
**Data de referência:** 28/11/2026. **Base do aplicativo:** commit `b20e3cc`.  
**Natureza:** MVP acadêmico de simulação e acompanhamento de financiamentos.

Este dossiê consolida os artigos técnicos e o manual operacional do projeto. Reúne os conteúdos de execução, equipe, acesso, configuração e segurança do aplicativo, organizados por assunto. A apresentação permanece em PDF separado. As verificações e os limites descritos correspondem às evidências disponíveis; não representam operação bancária real ou certificação de produção.



### 1.1 Objetivo e contexto

Projeto acadêmico GROWUP 2026.2 com API Spring Boot e interface Next.js/TypeScript.
Localmente, o banco é H2 em arquivo. A configuração Vercel usa dois serviços em containers (interface estática Next.js/Nginx e API Java) com PostgreSQL Neon externo. A aplicação local pode rodar em dois terminais ou como um único JAR.

**Site publicado:** https://projeto-bradesco-entrega-final.vercel.app

[Baixar o pacote completo da entrega](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/raw/refs/heads/main/entrega/Entrega_Final_Bradesco_2026_2.zip) · [Arquivos e documentos](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/LEIA-ME_ENTREGA.md)

O objetivo é tornar compreensíveis as prestações, os juros, o saldo e os efeitos do atraso ou da antecipação. O usuário acompanha seus próprios dados e bens, compara condições e confirma operações simuladas. A identidade visual utiliza o guia Bradesco fornecido como referência acadêmica, sem vínculo operacional ou endosso do banco.

O método de desenvolvimento foi incremental: interpretar solicitações da equipe, implementar alterações delimitadas, comparar o resultado com os critérios de aceite e verificar regras, persistência e interface. O comportamento observado no sistema deve sustentar as afirmações da documentação.

### 1.2 Equipe e responsabilidades

| Integrante | Responsabilidade |
|---|---|
| Leonardo Bruno Silva Lima | Backend e design |
| Wlademir Rodrigues de Lima Filho | Backend |
| Breno Jose Alcantara de Santana | Documentação |
| Juan Lucas Cariolano Nascimento | Frontend |
| Valesca Ramos dos Santos | Documentação |

Squad/turma e prazo oficial não foram fornecidos. As responsabilidades acima foram informadas pela equipe.

### 1.3 Arquivos da entrega

- [Artigos técnicos do projeto: arquitetura, banco, privacidade, segurança e validação](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/ARTIGOS_DO_PROJETO.md).
- [Matriz complementar dos requisitos do edital](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/ENTREGA_FINAL.md).
- [Dois prompts que falharam](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/PROMPTS_FALHOS.md) e [rastreabilidade](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/prompts/REGISTRO_PROMPTS.md).
- Documentação em PDF/DOCX: `docs/arquivos/`. A apresentação está em um [PDF separado](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/apresentacao/Pitch_Bradesco_10_minutos.pdf).
- [Publicação Vercel e configuração privada de PostgreSQL](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/README_DEPLOY_VERCEL.md).

Documento principal: [Dossiê Técnico Final — PDF](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/arquivos/Dossie_Tecnico_Final_Bradesco_2026_2.pdf). Os documentos publicados ficam em `docs/arquivos/`; o código e os materiais complementares estão no repositório. Este dossiê concentra o conteúdo técnico e operacional, enquanto o arquivo de apresentação mantém sua função própria.

## 2. Arquitetura, estrutura e contrato da API

### 2.1 Organização das camadas

A interface utiliza Next.js 14.2.35, React 18, TypeScript e Tailwind. A API utiliza Java 17+, Spring Boot 4.1.1 e Bean Validation. Spring Data JPA/Hibernate controla a persistência; PDFBox 3.0.6 gera os documentos com a fonte DejaVu. O fluxo é navegador → API REST → banco, com respostas de dados ou PDFs sob demanda.

Os controllers recebem os pedidos; os serviços aplicam regras financeiras e de autorização; os repositórios consultam e persistem os registros. A interface valida os campos para orientar o usuário, e a API repete as validações. Valores calculados no navegador não substituem o valor exigido pelo servidor no pagamento.

A conta de acesso autentica a pessoa. O cliente financeiro vinculado à conta representa renda e score interno. Bens, propostas, contratos e parcelas compõem o domínio de financiamento. A separação permite proteger identidade, persistir o histórico e distinguir uma condição financeira original de um recálculo posterior.

### 2.2 Estrutura do repositório

```text
projeto_bradesco/
  backend/                 Spring Boot, JPA/H2/PostgreSQL, PDFBox e testes
  frontend/                Next.js, React, TypeScript e Tailwind
  build.sh                 Compila interface + API no mesmo JAR
  vercel.json              Serviços Vercel e roteamento
  Dockerfile.vercel        API Java em container
  frontend/Dockerfile.vercel Interface Next.js exportada e Nginx
  frontend/nginx.vercel.conf Rotas e ativos estáticos da interface
  docs/                    Relatório, prompts e apresentação final
  COMANDOS_GIT_BASH.md      Instalação, execução e reinício
  AMORTIZACAO.md            Método financeiro e referências
  ALTERACOES.md             Resumo das mudanças
  DEMONSTRACAO.md           Acesso ao exemplo e roteiro do boleto
```

### 2.3 Rotas principais

| Operação | Endpoint | Efeito |
|---|---|---|
| Cadastro e login | `POST /api/auth/register`, `POST /api/auth/login` | Criar conta e emitir sessão |
| Perfil do titular | `GET /api/clientes/me`, `PUT /api/clientes/me/perfil` | Consultar e atualizar os campos permitidos |
| Bens privados | `GET/POST /api/bens`, `GET/PUT /api/bens/{id}` | Operar somente no catálogo do titular |
| Simulação e proposta | `POST /api/simulacoes`, `POST /api/financiamentos` | Calcular condições e solicitar análise |
| Parcelas e pagamento | `GET /api/financiamentos/{numero}/parcelas`, `POST /api/parcelas/{id}/pagamentos` | Consultar plano e confirmar pagamento simulado |
| Consulta de atraso | `POST /api/parcelas/{id}/simulacao-atraso` | Estimar encargos sem alterar o financiamento |
| Antecipação | `POST /api/financiamentos/{numero}/amortizacoes/simular`, `POST /api/financiamentos/{numero}/amortizacoes` | Separar prévia e confirmação |
| Documentos | `GET /api/financiamentos/{numero}/contrato/pdf`, `GET /api/parcelas/{id}/boleto/pdf` | Gerar PDFs demonstrativos |

As operações financeiras verificam o titular autenticado. Abrir uma consulta ou documento não representa confirmação de pagamento.

## 3. Funcionalidades, matemática financeira e demonstração

### 3.1 Funcionalidades implementadas

- **Conta e privacidade:** cadastro com CPF válido, maioridade, e-mail único,
  senha e telefone opcional. CPF começa oculto. Cliente mostra somente o titular;
  permite editar e-mail, telefone e renda. Nome, CPF e nascimento permanecem os do cadastro.
- **Bens:** catálogo privado por conta autenticada, com categorias Veículos, Imóveis e Outros,
  filtros e edição. Veículos têm tipo, marca, modelo, ano, cor, identificação e condição;
  imóveis têm tipo, condição e endereço. Os campos adicionais são opcionais para
  preservar os cadastros anteriores.
- **Simulação:** Price e SAC, entrada, taxa mensal informada, taxa anual efetiva,
  juros totais e cronograma com prestação, juros, amortização e saldo. A última parcela
  absorve o ajuste de centavos. As regras de idade, score, renda e limite de 90%
  do valor do bem continuam aplicadas na aprovação; no SAC, a renda considera a maior parcela.
- **Encargos e simulação de atraso:** aviso antes do envio da proposta e aba no
  financiamento aprovado para estimar o valor de uma parcela em 0 a 3650 dias após
  o vencimento. Mostra data simulada, multa única, mora diária e total, sem registrar pagamento.
- **Boleto demonstrativo:** PDF com valores atualizados ao abrir Pagar; prévia,
  abertura e download. Abrir o documento não registra pagamento.
- **Pagamentos:** validação do valor devido na data, desconto por antecipação,
  multa de 2% e mora simples de 0,033% ao dia por atraso. Pagamentos duplicados
  ou em parcelas substituídas são recusados, inclusive em chamadas simultâneas.
- **Amortização extraordinária:** prévia e confirmação para reduzir prazo ou prestação,
  quitação total, desconto de juros futuros pela taxa contratada, novo cronograma e
  histórico. Pagamentos anteriores e condições financeiras originais do contrato são preservados.
- **Minuta em PDF:** número do contrato persistido, identificação, contato, bem,
  condições originais, cronograma vigente e histórico de amortizações. Documento
  demonstrativo, sem validade jurídica ou executiva.
- **Visual:** tema escuro inicial, opção clara persistida no navegador,
  logo extraída do guia fornecido, fundo com grafismo da marca, login centralizado
  e navegação adaptada a celular.

As premissas e referências oficiais do cálculo estão em [AMORTIZACAO.md](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/AMORTIZACAO.md).
O resumo das alterações está em [ALTERACOES.md](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/ALTERACOES.md).
O único exemplo salvo e o boleto fictício estão explicados em [DEMONSTRACAO.md](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/DEMONSTRACAO.md).

### 3.2 Regras de aprovação e cálculo

A análise automática é determinística. Exige idade mínima de 18 anos, score interno de pelo menos 600, renda superior a três vezes a maior prestação e principal de até 90% do valor do bem. O score não provém de consulta externa; os novos registros financeiros usam o padrão demonstrativo do projeto. A entrada precisa ser não negativa e inferior ao valor do bem.

Na Price, a prestação base é fixa: com o saldo diminuindo, os juros cedem espaço à amortização. No SAC, a amortização-base é constante e as prestações diminuem. Com principal `PV`, taxa mensal decimal `i` e prazo `n`, a Price utiliza `PMT = PV × i / (1 − (1 + i)^(-n))`; o SAC parte de `PV / n`. Em ambos, os juros do período incidem sobre o saldo remanescente. Com taxa zero, divide-se o principal pelo prazo.

Os cálculos intermediários usam BigDecimal DECIMAL128; a moeda é arredondada em centavos por HALF_UP. A última parcela ajusta o resíduo para zerar o saldo. O caso validado de R$ 100.000,00, 12 meses e 1% a.m. tem prestação base Price de R$ 8.884,88 e última de R$ 8.884,85. A taxa anual efetiva é `((1 + i)^12 − 1) × 100`.

O prazo técnico aceito é de 1 a 420 meses e a taxa de 0% a 20% a.m. Esses limites não são uma oferta. O simulador não inclui IOF, seguros, tarifas, indexadores ou CET completo. As convenções e referências do Banco Central constam da documentação financeira.

### 3.3 Antecipação, atraso e documentos

O saldo de quitação hoje corresponde ao valor presente dos fluxos futuros, descontado à taxa contratada. Ele é diferente da soma nominal das prestações, que contém juros ainda não vencidos. A pessoa pode reduzir prazo, reduzir prestação ou quitar. Na Price, reduzir prazo mantém a prestação base; no SAC, mantém a amortização-base. O cálculo do primeiro período considera o intervalo até o próximo vencimento.

“Usar valor de quitação” apenas preenche o campo com o total calculado. O usuário ainda precisa simular e confirmar. A prévia é vinculada à data financeira e à versão do financiamento; mudanças exigem nova simulação. Antes de amortizar o saldo futuro, é necessário regularizar parcelas vencidas ou com vencimento no dia.

A multa de atraso é única, de 2%; a mora simples é de 0,033% ao dia, ambas sobre o valor original. Uma parcela de R$ 1.000,00 com dez dias tem multa de R$ 20,00, mora de R$ 3,30 e total de R$ 1.023,30. No vencimento, zero dias, não há esses encargos. A aba Simular atraso trabalha com dias corridos após o vencimento e não altera os registros.

A minuta preserva as condições financeiras originais e apresenta o cronograma vigente. O boleto destaca **SEM VALIDADE PARA PAGAMENTO**, sem linha digitável, código de barras ou Pix válidos. A prévia não paga a parcela; a confirmação é uma operação simulada do sistema.

### 3.4 Conta de demonstração

Após iniciar o servidor, entre com `demonstracao@projeto.local` e a senha inicial
`DemoBradesco2026`. A conta é criada com um único Honda Fit e um financiamento aprovado que já
tem uma parcela em atraso. O botão na tela de login
preenche os dados, sem autenticar automaticamente.

A correção substitui os três exemplos automáticos anteriores por esse único bem.
Durante a sessão demonstrativa, pagamentos e antecipações permanecem visíveis.
No próximo login dessa conta, somente o exemplo automático é restaurado para atraso.
Atualizar a página mantém o estado; contas pessoais continuam com pagamentos permanentes.
Para impedir sua criação, defina `DEMO_ENABLED=false` no `backend/.env`.

O exemplo utiliza bem de R$ 35.000,00, entrada de R$ 10.000,00 e principal de R$ 25.000,00; Price em 12 meses a 1,50% a.m. O novo login válido restaura a primeira parcela para dez dias de atraso. O contrato permanece Aprovado com parcelas abertas; a parcela passa a Paga após confirmação e o financiamento a Quitado quando todo o saldo é encerrado.

O reset revoga as sessões demonstrativas anteriores, invalida prévias antigas e reconstrói as parcelas de teste. Mantém os identificadores do bem, financiamento e contrato. Senha incorreta não apaga o teste atual. Reiniciar a API não equivale a novo login; contas pessoais e financiamentos personalizados permanecem salvos. `DEMO_ENABLED` controla a carga na inicialização; uma conta demo já existente conserva sua regra de reset no login.

## 4. Banco de dados, atualização e migrações

### 4.1 Banco local e atualização de uma cópia anterior

Por padrão, `jdbc:h2:file:./razao-db` cria `razao-db.mv.db` **na pasta de execução
do back-end**. Os arquivos não são incluídos neste ZIP. Cada colega começa com
seu próprio banco e suas próprias contas.

Para continuar com seus dados, pare a versão anterior, faça uma cópia do banco
e preserve seus arquivos `.env`. Inicie a nova versão da mesma pasta usada
anteriormente, ou ajuste `DB_URL` para o caminho do banco existente.
Não abra o mesmo banco em duas instâncias ao mesmo tempo.

A atualização acrescenta campos opcionais e a tabela de amortizações via
`spring.jpa.hibernate.ddl-auto=update`, com ajuste automático do ENUM de categorias no H2.
Registros anteriores continuam utilizáveis;
parcelas antigas sem decomposição de juros/amortização exibem “—” nesses campos.
Os valores antigos não são recalculados silenciosamente. O recálculo passa a existir
quando o usuário confirma uma amortização do saldo pendente.

O nome interno `razao-db`, as chaves de sessão e as rotas antigas foram mantidos
para compatibilidade. A interface identifica o projeto como Bradesco.

### 4.2 Bens da versão anterior

A versão anterior não gravava quem criou cada bem. Na atualização, bens sem
proprietário são vinculados automaticamente somente quando o histórico de
financiamentos aponta um único CPF com conta correspondente. Essa operação é idempotente.

Bens sem histórico ou usados por vários titulares permanecem preservados no banco,
sem aparecer no catálogo de nenhuma conta. Não são atribuídos ao primeiro login.
Nesses casos, cadastre o bem novamente na conta correta. Os financiamentos e os
pagamentos antigos continuam disponíveis para seus titulares.

### 4.3 Modelo persistente e PostgreSQL

Contas e sessões são separadas do cliente financeiro. Cada financiamento relaciona cliente e bem, com contrato e coleção de parcelas. A antecipação acrescenta seu próprio histórico. Parcelas substituídas ficam inativas; pagamentos pessoais anteriores permanecem preservados. Isso permite diferenciar cronograma atual, condições de emissão e valores efetivamente pagos.

Na publicação, PostgreSQL Neon é o armazenamento persistente. Containers podem ser substituídos ou escalar até zero; o estado não deve depender de arquivos locais da instância. O perfil `production` seleciona driver e dialeto PostgreSQL. O H2 continua no fluxo local; seus arquivos não são enviados ou importados automaticamente para o banco remoto.

Os detalhes dos bens usam JSON em coluna `text`. A conversão do CLOB anterior foi verificada com preservação de acentos e titular; no PostgreSQL, essa coluna não utiliza Large Objects/OID. As compatibilizações são pontuais: o projeto ainda não possui histórico formal completo de migrações versionadas com ferramenta dedicada.

## 5. Privacidade, autenticação e segurança

### 5.1 Regras de acesso

- Público: `POST /api/auth/register` e `POST /api/auth/login`.
- As demais rotas `/api/**` exigem token. Sessões duram 12 horas;
  logout revoga o token. Cinco erros de senha bloqueiam o login por 15 minutos.
- Senhas usam PBKDF2-HMAC-SHA256, salt individual e 310 mil iterações.
  O token aleatório de 256 bits vai em `Authorization: Bearer`; somente seu hash
  SHA-256 fica no banco. No front, o token fica em `sessionStorage`.
- Cliente, financiamentos, contratos, parcelas, amortizações e PDFs são restritos
  ao titular autenticado. Cada conta acessa somente seus próprios bens, inclusive na simulação e na solicitação.
  O endpoint de cadastrar terceiros não está disponível.
- O cadastro valida os dados, mas não faz verificação externa de titularidade de
  CPF ou e-mail. Não há integração com banco, score externo ou pagamento real.

### 5.2 Propriedade e troca de sessão

Cada bem recebe proprietário a partir da sessão, sem confiar em um ID enviado livremente pelo navegador. A API confere essa relação em consulta, edição, simulação e proposta. Remover um card da tela não bastaria para impedir acesso por chamada direta; os testes incluem duas contas e tentativas com IDs alheios.

A interface limpa o estado ao trocar de usuário e ignora respostas de requisições antigas. Um erro 401 de uma sessão encerrada não deve invalidar outra sessão recém-iniciada. A ocultação do CPF protege sua exibição, mas não é criptografia nem substitui autorização na API.

### 5.3 Consistência e segredos

Transações, bloqueio do financiamento e controle de versão protegem pagamentos e antecipações. A parcela já paga ou substituída é recusada, inclusive em chamadas concorrentes. O servidor recalcula o valor para a data; divergência de quantia exige atualização. A data financeira usa America/Sao_Paulo e as convenções mensais documentadas.

A opção por sessionStorage exige prevenção de XSS; a publicação usa HTTPS. Credenciais reais de banco ficam no ambiente privado da infraestrutura e não entram no repositório, no navegador ou em argumentos de build. Os controles implementados não equivalem a auditoria formal ou certificação de conformidade.

## 6. Instalação, utilização e publicação

### 6.1 Requisitos e execução em dois terminais

Instale Git para Windows (Git Bash), **JDK 17 ou superior** (recomendado JDK 21)
e **Node.js 18.17 ou superior** (recomendado Node.js 22 LTS, com npm).
Confira com `java -version`, `javac -version`, `node -v` e `npm -v`.
O Maven Wrapper incluído baixa o Maven automaticamente. É preciso internet no primeiro build.

Os comandos completos, inclusive o caminho direto de Downloads, estão em
[COMANDOS_GIT_BASH.md](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/COMANDOS_GIT_BASH.md).

Dentro da pasta `projeto_bradesco`, prepare os exemplos locais uma única vez (sem substituir seus arquivos existentes):

```bash
[ -f backend/.env ] || cp backend/.env.example backend/.env
[ -f frontend/.env.local ] || cp frontend/.env.local.example frontend/.env.local
```

Depois, abra dois terminais:

```bash
# Terminal 1
cd backend
bash mvnw spring-boot:run
```

```bash
# Terminal 2
cd frontend
npm install
npm run dev
```

Abra **http://localhost:3000**. A API usa **http://localhost:8081**.
Crie sua conta, faça login e informe sua renda em **Cliente** antes de solicitar um financiamento.

### 6.2 Build integrado — um JAR

Execute na raiz do projeto:

```bash
bash build.sh
java -jar backend/target/demo-0.0.1-SNAPSHOT.jar
```

Abra **http://localhost:8081**. O script compila o front estático, copia para o back
e gera o JAR. A interface usa `/api` na mesma origem, mesmo que haja uma URL de
API local nos arquivos `.env`. Não rode o servidor da porta 8081 duas vezes.

A exportação estática usa `/financiamentos/detalhe?id=...`. O Spring também
encaminha as rotas de interface para permitir atualização da página com F5.

### 6.3 Configuração local

Copie `backend/.env.example` para `backend/.env` e `frontend/.env.local.example`
para `frontend/.env.local` no primeiro uso local. Os arquivos privados `.env`
não acompanham o repositório.
O back importa `.env` quando iniciado de `backend/`, e `backend/.env` quando
iniciado da raiz. `frontend/.env.local.example` serve de modelo para outra URL de API.
Campos `NEXT_PUBLIC_` são públicos no navegador.

### 6.4 Publicação Vercel e PostgreSQL

A publicação está em https://projeto-bradesco-entrega-final.vercel.app, com fontes em https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2. Frontend e API possuem contextos de construção próprios. O container da interface exporta Next.js e serve os arquivos com Nginx; o da API compila e executa Java 17/Spring Boot.

A regra `/api/(.*)` seleciona o backend antes de `/(.*)` selecionar o frontend. Esse padrão foi importante para corrigir páginas de diretório que retornavam 404 embora seus arquivos index.html fossem acessíveis. O navegador usa `/api` na mesma origem; o build força `NEXT_PUBLIC_API_URL=` para evitar localhost na publicação.

O perfil de produção aceita `PGHOST`, `PGDATABASE`, `PGUSER` e `PGPASSWORD` sensíveis, injetados pela integração Neon; também permite `DB_URL` JDBC, `DB_USERNAME` e `DB_PASSWORD`. Uma URI PostgreSQL comum não substitui diretamente a URL JDBC. `CORS_ALLOWED_ORIGINS` precisa conter as origens HTTPS exatas da interface: uma chamada sem Origin não substitui o teste real no navegador.

O projeto utiliza Vercel Hobby e Neon Free; os planos e seus limites devem ser acompanhados. O pool tem padrão de três conexões por instância. O primeiro acesso após inatividade pode demorar pelo cold start. Agendamentos internos do Spring não têm execução diária garantida com escala até zero, embora os encargos consultados sejam calculados pela data atual.

O primeiro preparo de esquema e seed deve ser controlado: duas inicializações simultâneas em banco vazio podem disputar a criação inicial. O carregamento subsequente é idempotente. O reset de login demo usa bloqueio no banco. O guia de implantação documenta essas condições e a separação entre ambientes locais, Preview e Production.

## 7. Qualidade, testes e evidências

### 7.1 Executar a validação

Na raiz:

```bash
bash backend/mvnw -f backend/pom.xml test
cd frontend
npm install
npm run build
```

A suíte tem **44 testes**: autenticação, validações, isolamento por titular,
Price/SAC, centavos, pagamento antecipado e em atraso, amortização parcial,
quitação, cotação expirada, preservação do contrato, PDF, boleto demonstrativo, exemplo temporário por sessão, proteção de contas pessoais e concorrência de pagamentos.
A entrega também é verificada no navegador e com um banco criado na versão anterior.

### 7.2 Resultados observados

A preparação registrou build limpo com 44 testes, zero falhas e erros. Foram validados PostgreSQL 17 local, perfil de produção, JSON text com acentos, compatibilidade do H2 anterior e persistência após reiniciar a API. Conta, sessão, bem, pagamento e amortização permaneceram no banco. O runtime Java 17 e os PDFs também foram exercitados.

Os builds remotos da Vercel geraram as imagens finais da API e do Nginx; a implantação ficou READY. As rotas `/`, `/login/` e `/cadastro/` responderam 200. Os percursos no Chromium incluíram login demo, Cliente, Bens, Financiamentos, detalhe, Pagar e prévia/download de boleto, sem erros de página ou respostas HTTP de erro observados nesses percursos.

A verificação online confirmou parcela original de R$ 2.292,00, dez dias de atraso, multa de R$ 45,84, mora de R$ 7,56 e total de R$ 2.345,40. Abrir o PDF não pagou a parcela. A confirmação persistiu na sessão; o novo login restaurou o atraso. Os testes publicados usaram apenas a conta fictícia.

### 7.3 Alcance da evidência

O build Docker local inicial encontrou falta de espaço, mas os builds remotos passaram. No Chromium Cloud houve erro de autoridade de certificado; os percursos automatizados utilizaram `ignore_https_errors=True`. Clientes HTTP também consultaram as URLs com validação padrão. Essa adaptação não constitui auditoria da cadeia TLS. Não foram realizados teste de carga, auditoria de segurança, validação jurídica ou ensaio de restauração de backup.

## 8. Uso de IA, engenharia de prompts e custos

**IA:** ChatGPT/Codex apoiaram o desenvolvimento. Não há API de IA integrada ao aplicativo; esse limite do requisito “AI-Powered” está explícito no relatório. Os gastos, a turma e o prazo não fornecidos permanecem identificados como pendentes.

O uso real de IA foi de apoio à engenharia: interpretação de pedidos, implementação, revisão, testes, documentação e diagnóstico. Aprovação, cálculo e autorização são determinísticos. Não há SDK de modelo, prompt de sistema do produto ou agente generativo inferindo decisões durante a operação. O critério acadêmico de IA no produto mantém essa ressalva.

O registro atual contém 17 registros para 14 etapas. Foi reconstruído a partir da conversa, distinguindo trechos literais de paráfrases. IDs e versões organizam revisões documentais; não representam datas ou commits históricos fabricados. A publicação versiona a consolidação disponível, não recria conversas ausentes.

Dois casos documentam falhas e ajustes. Em P10, o pedido de um exemplo resultou em três cadastros automáticos. A correção fixou um Honda Fit, migração limitada aos exemplos e testes de idempotência/proteção de contas pessoais. Em P03, comandos presumiam uma pasta diferente da extração; a revisão explicitou raiz do ZIP, diretório e portas, sem recomendar apagar o banco. O documento de até uma página registra pedido, falha, ajuste e validação.

O desenvolvimento também refinou propriedade dos bens, cálculo de valor presente, confirmação de encargos, boleto fictício e reset temporário da demo. A saída da IA foi tratada como implementação a verificar, confrontando o pedido com o código e o resultado. A indisponibilidade da ferramenta de desenvolvimento não interrompe a aplicação já implementada.

Não há custo de chamada de modelo no fluxo atual. Assinaturas, créditos e horas de desenvolvimento não foram informados. Hospedagem, banco, tráfego, suporte e manutenção continuam componentes de custo; a existência de planos gratuitos não garante operação ilimitada. Uma futura função de explicação por IA precisaria medir consumo, latência e fidelidade aos números, mantendo a autoridade da API.

Casos completos: [Prompts que falharam — uma página](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/arquivos/Prompts_que_Falharam_1_pagina.pdf). Rastreabilidade: [registro Markdown](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/prompts/REGISTRO_PROMPTS.md) e [CSV](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/prompts/RASTREABILIDADE_PROMPTS.csv).

## 9. Limites, aprendizados e evoluções

O sistema é um MVP acadêmico. Não movimenta dinheiro nem emite cobrança bancária válida. Também não comprova identidade nem consulta score externo. Os documentos não foram homologados juridicamente. O cálculo não oferece CET completo nem taxas reais do Bradesco. A implantação funcional não equivale a uma plataforma de crédito pronta para produção.

Os aprendizados principais foram conferir propriedade na API, separar prévia de confirmação, distinguir saldo nominal de valor presente e projetar demonstração repetível sem apagar contas pessoais. Na operação, o diretório, a versão e a porta precisam ser identificados: uma instância antiga pode apresentar outra interface mesmo quando o pacote correto está disponível.

Evoluções propostas incluem migrações versionadas, monitoramento, backup restaurável, testes de carga, verificação de e-mail/identidade e revisão de autenticação para produção. Uma integração de IA poderia explicar resultados calculados, com respostas estruturadas, avaliação de fidelidade e fallback; ela não deve inventar taxas ou controlar acesso. Essas propostas ainda não são funcionalidades entregues.

## 10. Referências, materiais e matriz de atendimento

### 10.1 Referências e evidências

- [Método financeiro e referências oficiais](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/AMORTIZACAO.md): Price/SAC, desconto, convenções e atraso.
- [Banco Central — metodologia de financiamento com prestações fixas](https://www3.bcb.gov.br/CALCIDADAO/publico/exibirMetodologiaFinanciamentoPrestacoesFixas.do?method=exibirMetodologiaFinanciamentoPrestacoesFixas).
- [Banco Central — liquidação antecipada](https://www.bcb.gov.br/meubc/faqs/s/liquidacao-antecipada); Resolução CMN nº 5.004/2022, art. 7º, citada na documentação financeira.
- [Guia de implantação](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/README_DEPLOY_VERCEL.md) e [validação publicada](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/VALIDACAO_IMPLANTACAO.md).
- Vercel: [Services](https://vercel.com/docs/services), [roteamento](https://vercel.com/docs/services/routing) e [Container Runtime](https://vercel.com/docs/functions/runtimes/container). São recursos Beta; limites e disponibilidade devem continuar sendo conferidos.
- [Código do backend](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/backend/src/main/java/com/example/demo) e [testes](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/backend/src/test/java/com/example/demo); são as evidências de implementação das regras.

### 10.2 Matriz dos itens técnicos da entrega

| Item | Conteúdo e evidência | Situação |
|---|---|---|
| 1.1 Código-fonte e integrações de IA | Repositório, capítulos 2–7 e código entregue | Código publicado; ausência de IA em execução declarada |
| 1.2 IA e engenharia de prompt | Capítulo 8 e registro de prompts | Apoio ao desenvolvimento documentado; sem API de modelo no aplicativo |
| 1.3 Documentação e implantação | Capítulo 6, comandos de instalação e guia Vercel | Ambiente local e publicação verificados, com limites registrados |
| 1.4 Rastreabilidade | Markdown/CSV com 17 registros e 14 etapas | Registro reconstruído e versionado; não fabrica histórico anterior |
| 1.5 Prompts que falharam | Casos P03/P10 e PDF de uma página | Falha, reformulação e validação documentadas |

O [documento complementar do edital](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/blob/main/docs/ENTREGA_FINAL.md) organiza os demais critérios acadêmicos. A apresentação continua em PDF separado, conforme a organização dos materiais da entrega.
