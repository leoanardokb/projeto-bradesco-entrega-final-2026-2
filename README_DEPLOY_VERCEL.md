# Publicação na Vercel

Esta configuração publica a interface Next.js estática e a API Java Spring Boot
no mesmo projeto Vercel, preservando as regras e as rotas atuais do sistema.
**Vercel Services está em Beta, disponível em todos os planos**, conforme a
documentação consultada. A disponibilidade efetiva precisa ser confirmada na
conta e no build de implantação.

## Estrutura da implantação

| Serviço | Origem | Build/execução | Rotas públicas |
| --- | --- | --- | --- |
| `frontend` | `frontend/` | `frontend/Dockerfile.vercel`: Node.js 22 gera `out/`; Nginx 1.28 Alpine serve HTTP na porta 80 | Interface, imagens e arquivos JS/CSS |
| `backend` | Raiz do projeto | `Dockerfile.vercel`: Maven/Java 17 e JRE 17 | `/api/**` |

O `vercel.json` encaminha `/api/**` ao backend antes da regra geral da interface.
O backend recebe o caminho original, incluindo `/api`. O navegador usa caminhos
relativos; `NEXT_PUBLIC_API_URL=` no comando de build impede chamadas para
`localhost:8081` e permite que cada preview utilize sua própria API.

Os dois serviços usam containers e recebem o caminho original da requisição.
Nenhuma regra financeira foi portada para Node.js: ele é usado somente no build
da interface. O runtime do frontend é Nginx; o backend permanece Java.

O `next.config.mjs` mantém `output: "export"` e `trailingSlash: true`, tanto
localmente quanto na imagem. Por exemplo, `/login/` corresponde ao arquivo
`out/login/index.html`. O Dockerfile copia a exportação para o diretório público
do Nginx, que resolve arquivos e diretórios com `try_files $uri $uri/ =404`.
Assim, a publicação das páginas depende dos arquivos estáticos gerados, sem
depender dos manifests do builder Next.js de Services. Essa configuração substitui
as tentativas anteriores que concluíam o build, mas retornavam 404 nas páginas.

O build copia explicitamente os arquivos de dependências, fontes, recursos públicos
e configurações da interface. Nenhum `.env` é copiado para a imagem, e a URL da API
é esvaziada no comando de compilação. O `.dockerignore` inclui o código do frontend,
mas exclui segredos, bancos locais, `node_modules`, `.next`, `out`, `target`,
documentação e ferramentas que não fazem parte das imagens.
O frontend possui seu próprio `frontend/.dockerignore` e seu arquivo
`frontend/nginx.vercel.conf`. Os serviços têm raízes de build distintas:
`frontend/` para Nginx e `.` para Java. Isso evita a colisão de saídas observada
quando os dois serviços compartilhavam a raiz `.`.

## Banco persistente obrigatório

Containers Vercel são stateless e podem ser interrompidos ou substituídos.
O H2 em arquivo usado localmente não serve como armazenamento desta implantação.
Use PostgreSQL persistente, por exemplo Neon conectado pelo Vercel Marketplace,
com o endpoint de conexão agrupada (*pooled*) recomendado pelo provedor.

O perfil `production` aceita as variáveis privadas da integração Neon e permite
sobrescrever manualmente os parâmetros de conexão:

| Variável | Conteúdo |
| --- | --- |
| `PGHOST` e `PGDATABASE` | Host e base injetados pela integração; usados para montar a URL JDBC com TLS |
| `PGUSER` e `PGPASSWORD` | Usuário e senha sensíveis da integração, usados somente no backend |
| `DB_URL` | Override opcional da URL JDBC, por exemplo `jdbc:postgresql://HOST/BASE?sslmode=require` |
| `DB_USERNAME` | Override opcional de usuário; padrão `PGUSER` |
| `DB_PASSWORD` | Override opcional de senha; padrão `PGPASSWORD` |
| `DEMO_ENABLED` | `true` para disponibilizar a conta de demonstração do projeto |
| `CORS_ALLOWED_ORIGINS` | Origens HTTPS exatas do frontend, separadas por vírgula, incluindo o domínio e o alias realmente utilizados |

O Dockerfile ativa `SPRING_PROFILES_ACTIVE=production`. O perfil seleciona o driver
e o dialeto PostgreSQL, sem alterar a configuração H2 de desenvolvimento.
As variáveis de banco não usam `NEXT_PUBLIC_` e não devem entrar em arquivos
versionados, argumentos de build Docker ou no código da interface.

Quando os parâmetros `PG*` estão disponíveis, o perfil monta em runtime a URL
`jdbc:postgresql://PGHOST/PGDATABASE?sslmode=require`, sem copiar ou descriptografar
os segredos para o código. Uma integração pode criar também `POSTGRES_URL`,
`DATABASE_URL` ou nomes semelhantes. Uma URI `postgresql://usuario:senha@host/base`
não é uma URL JDBC e não deve ser colada diretamente em `DB_URL`. Preserve os
parâmetros TLS recomendados pelo provedor ao configurar um override manual.

No roteamento por proxy dos serviços, o backend pode classificar uma requisição
com `Origin` do navegador como acesso entre origens. Por isso, configure
`CORS_ALLOWED_ORIGINS` com as origens públicas exatas, sem caminho de página.
Para esta publicação foram configuradas:

```text
https://projeto-bradesco-entrega-final.vercel.app,https://projeto-bradesco-entrega-final-leoanardokbs-projects.vercel.app
```

Um preview usado para testes precisa ter sua própria origem autorizada no ambiente
correspondente. Não substitua essa lista por um wildcard para corrigir uma falha.

Configure Production e Preview com bancos/branches próprios quando ambos forem
usados. Um preview apontado para o mesmo banco da produção compartilha seus dados.
Contas e arquivos H2 existentes no computador não são enviados nem importados
automaticamente por esta configuração.

Parâmetros opcionais do backend:

- `PORT`: porta HTTP do container; padrão `80`, conforme a Vercel.
- `DB_POOL_MAX_SIZE`: conexões por instância; padrão `3`.
- `DB_SCHEMA_ACTION`: padrão `update`, mantendo a atualização de esquema usada
  pelo projeto. Depois de preparar o esquema de um ambiente estável, pode usar
  `validate`; mudanças futuras exigirão aplicar a migração antes do deploy.

Prepare e valide o banco antes de liberar tráfego. A criação inicial da conta
demo usa a proteção de unicidade existente, mas não um bloqueio distribuído de
bootstrap. Inicializações concorrentes contra um banco totalmente vazio podem
competir e fazer uma das instâncias falhar na criação do exemplo. Depois de a
versão do exemplo estar gravada, o carregamento de inicialização é idempotente.
O login demo já bloqueia o usuário no banco para serializar o reset entre acessos.

## Configuração do projeto Vercel

1. Importe o repositório com a raiz em **`projeto_bradesco/`**, onde está
   `vercel.json`. Se o próprio repositório já contém `backend/` e `frontend/`
   na raiz, mantenha a raiz do projeto em `.`.
2. Mantenha os comandos de build nos serviços definidos pelo arquivo.
   Não substitua o build por `bash build.sh`: esse script é a distribuição
   local integrada em JAR, enquanto esta implantação usa dois serviços.
   Ambos os serviços são containers; não configure Framework Preset ou Output
   Directory do Next.js no lugar dos Dockerfiles declarados.
3. Conecte o banco persistente e configure as variáveis privadas antes de iniciar
   o backend de produção. A imagem não embute senhas.
4. Implante normalmente pelo Git ou pelo Vercel CLI. Frontend e backend são
   construídos independentemente e publicados juntos na mesma implantação.
5. Escolha uma região compatível e próxima ao banco nas configurações da Vercel.
   Não exponha nem reutilize endereços temporários de um preview dentro do frontend.

## Verificação da publicação

- Abra `/login/` e atualize uma rota interna para conferir as páginas estáticas.
- Faça login, consulte Cliente/Bens e crie uma simulação. As chamadas de rede
  devem ir para `/api/...` no domínio publicado, sem `localhost`.
- Confirme o login pelo navegador e a resposta do POST com o cabeçalho `Origin`
  do domínio publicado. Uma chamada de ferramenta sem `Origin` pode passar
  enquanto o navegador recebe 403, portanto ela não substitui essa verificação.
- Verifique isolamento entre duas contas e que abrir o boleto PDF não registra pagamento.
- Confira contrato PDF, simulação de atraso, pagamento e antecipação.
- Faça o login de demonstração e confira o único Honda Fit, com a primeira parcela
  vencida. Um novo login reinicia somente os testes dessa conta; F5 mantém a sessão.
- Reinicie uma instância ou faça novo deploy e confira a persistência de uma conta pessoal.
- Verifique logs de build e runtime dos dois serviços e erros de conexão PostgreSQL.

## Execução local preservada

Os comandos de `COMANDOS_GIT_BASH.md` continuam usando H2 e as portas locais
3000/8081. O perfil de produção só é ativado explicitamente ou pela imagem Vercel.
O novo driver PostgreSQL acompanha o JAR, mas não substitui o driver H2 no perfil local.
O campo JSON de detalhes dos bens usa coluna `text`, compatível com H2 e PostgreSQL,
sem Large Objects/OID. A conversão do CLOB usado na versão H2 anterior foi verificada
com preservação dos dados e dos caracteres acentuados.

Para testar a imagem localmente com um PostgreSQL de teste já configurado,
forneça as variáveis em um arquivo privado fora do repositório:

```bash
docker build -f Dockerfile.vercel -t bradesco-api:teste .
docker run --rm -p 8090:80 --env-file /caminho/privado/backend-production.env bradesco-api:teste
```

O arquivo privado deve conter os parâmetros `PG*` ou os overrides `DB_URL`,
`DB_USERNAME`, `DB_PASSWORD` e, se desejado, `DEMO_ENABLED`.
Esse teste serve a API em `http://localhost:8090/api/...`;
a interface é outro serviço. Não conecte um teste destrutivo ao banco de produção.

Para testar somente a interface estática:

```bash
docker build -f frontend/Dockerfile.vercel -t bradesco-frontend:teste frontend
docker run --rm -p 8091:80 bradesco-frontend:teste
```

Abra `http://localhost:8091/login/`. A página estática funciona sem conexão ao
banco. As ações que consultam `/api/**` exigem também o backend e o roteamento
de mesma origem configurado na implantação.

## Comportamento do container

O frontend Nginx escuta HTTP na porta 80. O backend Java escuta em
`0.0.0.0:80`, ou em `PORT` quando configurada.
O Java é o processo principal e recebe `SIGTERM`; o Spring dispõe de até 20 segundos
para concluir requisições, dentro da janela de 30 segundos documentada para containers.
O disco da instância é temporário, e contas, sessões e financiamentos ficam no PostgreSQL.
PDFs são gerados sob demanda; não dependem de salvar arquivos no disco da instância.

O backend pode escalar até zero. O primeiro acesso após um período inativo pode
demorar mais para iniciar o Java e estabelecer a conexão com o banco.
Agendamentos internos do Spring só executam enquanto uma instância está ativa;
o cálculo de atraso consultado nas rotas permanece calculado pela data do sistema.
Não use a disponibilidade contínua do processo como garantia de execução diária.

## Referências oficiais

- Services e disponibilidade Beta: https://vercel.com/docs/services
- Roteamento entre serviços: https://vercel.com/docs/services/routing
- Containers e porta HTTP: https://vercel.com/docs/functions/runtimes/container
- Limites das Functions: https://vercel.com/docs/functions/limitations
- Esquema atual de configuração: https://openapi.vercel.sh/vercel.json
- Persistência pelo Marketplace: https://vercel.com/marketplace
