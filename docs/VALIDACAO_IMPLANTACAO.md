# Validação da entrega e da publicação

**Data:** 28/11/2026.  
**Site:** https://projeto-bradesco-entrega-final.vercel.app  
**Implantação final:** dpl_DZpcdP9HuqZXu1uUHDjB2XXvicZM, Production, READY.  
**Banco remoto:** PostgreSQL Neon, plano Free conectado pela equipe.

## Resultados verificados

| Verificação | Resultado | Evidência |
|---|---|---|
| Backend e suíte automatizada | Passou | Build limpo e 44 testes, zero falhas/erros, na preparação da entrega |
| Frontend | Passou | Build de produção/exportação estática e construção remota da imagem Node/Nginx |
| PostgreSQL local | Passou | Perfil production, dados, JSON text com acentos, pagamentos, antecipação e persistência após reinício |
| H2 anterior | Passou | Conversão CLOB para text preservou conteúdo, acentos e titular |
| Java 17 | Passou | Temurin 17.0.21.1, JDBC PostgreSQL, esquema validate e PDFs |
| Construção remota Vercel | Passou | Imagens do frontend Nginx e da API Java publicadas; implantação READY |
| Rotas públicas | Passou | /, /login/ e /cadastro/ responderam 200 |
| Login no navegador | Passou | Conta demo, sessão, visão geral, Cliente, Bens e Financiamentos |
| Gerenciamento de parcelas | Passou | Listagem carregada, detalhe com id, tabela e abertura de Pagar |
| Boleto na interface | Passou | Prévia PDF e link Baixar PDF disponíveis |
| API publicada | Passou | Login, perfil, um bem, um financiamento, doze parcelas e PDFs |
| Pagamento e reset demo | Passou | Pagamento persistiu na sessão; novo login restaurou primeira parcela em atraso |
| Erros no fluxo do navegador | Nenhum observado | Zero pageerrors e zero respostas HTTP de erro nos dois percursos |
| Requisição sem sessão | Passou | /api/auth/me respondeu 401 |

## Conferência financeira online

A demonstração retornou parcela original de R$ 2.292,00 e dez dias de atraso:
multa única de R$ 45,84, mora de R$ 7,56 e total de R$ 2.345,40.
O boleto PDF continha SEM VALIDADE PARA PAGAMENTO. Abrir o PDF preservou
a parcela em atraso; apenas a confirmação simulada registrou o pagamento.
Após logout e novo login, a parcela voltou ao atraso previsto. A sessão
de verificação foi encerrada e a demonstração ficou disponível no estado inicial.
Nenhuma conta pessoal foi criada ou alterada nesse teste.

## Configuração efetivamente publicada

- Frontend: contexto frontend/, Dockerfile.vercel, exportação Next.js e Nginx 1.28 Alpine.
- Backend: contexto raiz, Dockerfile.vercel, Maven/Java 17 e Spring Boot.
- Rewrites oficiais: /api/(.*) seleciona backend antes de /(.*) selecionar frontend.
- O navegador usa /api na mesma origem HTTPS.
- PGHOST, PGDATABASE, PGUSER e PGPASSWORD são injetados pelo Neon como variáveis
  sensíveis; o perfil monta JDBC no servidor. A senha não precisou ser lida ou copiada.
- CORS_ALLOWED_ORIGINS contém os dois domínios HTTPS de produção da interface.
  O login real do navegador validou a requisição com Origin.
- H2 continua sendo o modo local. Os arquivos H2 pessoais não foram importados.

## Escopo e limites da verificação

Os testes HTTP publicados e os testes de navegador usaram exclusivamente a
conta fictícia. A suíte e os testes PostgreSQL locais também verificaram
isolamento entre titulares e operações financeiras. Não foi realizado teste de
carga, auditoria de segurança, validação jurídica ou ensaio de recuperação de backup.

O build Docker local inicial foi bloqueado por falta de espaço do daemon VFS;
os builds remotos finais passaram. No Chromium do ambiente Cloud houve
ERR_CERT_AUTHORITY_INVALID; os percursos automatizados usaram
ignore_https_errors=True no contexto de teste. As URLs HTTPS também foram
consultadas por cliente HTTP com validação padrão. Esse ajuste de automação
não representa uma auditoria da cadeia TLS.

Services está em Beta. Os containers podem escalar até zero; o primeiro
acesso pode demorar mais. Agendamentos internos não têm execução contínua
garantida. A primeira carga em banco vazio deve ser inicializada de forma
controlada: o seed usa verificação de existência/unicidade e pode disputar
a criação se houver dois primeiros cold starts simultâneos. O banco desta
publicação foi inicializado e a demonstração foi conferida.
