# Projeto Bradesco — Financiamentos

Projeto acadêmico GROWUP 2026.2 com API Spring Boot e interface Next.js/TypeScript.
Localmente, o banco é H2 em arquivo. A configuração Vercel usa dois serviços em containers (interface estática Next.js/Nginx e API Java) com PostgreSQL Neon externo. A aplicação local pode rodar em dois terminais ou como um único JAR.

**Site publicado:** https://projeto-bradesco-entrega-final.vercel.app

[Baixar o pacote completo da entrega](https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2/raw/refs/heads/main/entrega/Entrega_Final_Bradesco_2026_2.zip) · [Arquivos e documentos](docs/LEIA-ME_ENTREGA.md)

## Entrega final — Residência em Software & IA

- [Artigos técnicos do projeto: arquitetura, banco, privacidade, segurança e validação](docs/ARTIGOS_DO_PROJETO.md).
- [Matriz complementar dos requisitos do edital](docs/ENTREGA_FINAL.md).
- [Dois prompts que falharam](docs/PROMPTS_FALHOS.md) e [rastreabilidade](docs/prompts/REGISTRO_PROMPTS.md).
- Documentação em PDF/DOCX: `docs/arquivos/`. A apresentação está em um [PDF separado](docs/apresentacao/Pitch_Bradesco_10_minutos.pdf).
- [Publicação Vercel e configuração privada de PostgreSQL](README_DEPLOY_VERCEL.md).

**IA:** ChatGPT/Codex apoiaram o desenvolvimento. Não há API de IA integrada ao aplicativo; esse limite do requisito “AI-Powered” está explícito no relatório. Os gastos, a turma e o prazo não fornecidos permanecem identificados como pendentes.

### Equipe

| Integrante | Responsabilidade |
|---|---|
| Leonardo Bruno Silva Lima | Backend e design |
| Wlademir Rodrigues de Lima Filho | Backend |
| Breno Jose Alcantara de Santana | Documentação |
| Juan Lucas Cariolano Nascimento | Frontend |
| Valesca Ramos dos Santos | Documentação |

## Requisitos e execução

Instale Git para Windows (Git Bash), **JDK 17 ou superior** (recomendado JDK 21)
e **Node.js 18.17 ou superior** (recomendado Node.js 22 LTS, com npm).
Confira com `java -version`, `javac -version`, `node -v` e `npm -v`.
O Maven Wrapper incluído baixa o Maven automaticamente. É preciso internet no primeiro build.

Os comandos completos, inclusive o caminho direto de Downloads, estão em
[COMANDOS_GIT_BASH.md](COMANDOS_GIT_BASH.md).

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

## Conta de demonstração

Após iniciar o servidor, entre com `demonstracao@projeto.local` e a senha inicial
`DemoBradesco2026`. A conta é criada com um único Honda Fit e um financiamento aprovado que já
tem uma parcela em atraso. O botão na tela de login
preenche os dados, sem autenticar automaticamente.

A correção substitui os três exemplos automáticos anteriores por esse único bem.
Durante a sessão demonstrativa, pagamentos e antecipações permanecem visíveis.
No próximo login dessa conta, somente o exemplo automático é restaurado para atraso.
Atualizar a página mantém o estado; contas pessoais continuam com pagamentos permanentes.
Para impedir sua criação, defina `DEMO_ENABLED=false` no `backend/.env`.

## Funcionalidades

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

As premissas e referências oficiais do cálculo estão em [AMORTIZACAO.md](AMORTIZACAO.md).
O resumo das alterações está em [ALTERACOES.md](ALTERACOES.md).
O único exemplo salvo e o boleto fictício estão explicados em [DEMONSTRACAO.md](DEMONSTRACAO.md).

## Build integrado — um JAR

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

## Banco e atualização de uma cópia anterior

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

## Bens da versão anterior

A versão anterior não gravava quem criou cada bem. Na atualização, bens sem
proprietário são vinculados automaticamente somente quando o histórico de
financiamentos aponta um único CPF com conta correspondente. Essa operação é idempotente.

Bens sem histórico ou usados por vários titulares permanecem preservados no banco,
sem aparecer no catálogo de nenhuma conta. Não são atribuídos ao primeiro login.
Nesses casos, cadastre o bem novamente na conta correta. Os financiamentos e os
pagamentos antigos continuam disponíveis para seus titulares.

## Configuração e acesso

Copie `backend/.env.example` para `backend/.env` e `frontend/.env.local.example`
para `frontend/.env.local` no primeiro uso local. Os arquivos privados `.env`
não acompanham o repositório.
O back importa `.env` quando iniciado de `backend/`, e `backend/.env` quando
iniciado da raiz. `frontend/.env.local.example` serve de modelo para outra URL de API.
Campos `NEXT_PUBLIC_` são públicos no navegador.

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

## Validação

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

## Estrutura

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
