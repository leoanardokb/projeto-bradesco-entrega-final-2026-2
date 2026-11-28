# Validação da configuração de implantação

Esta validação cobre a adaptação do projeto Java/Next.js para Vercel Services
e PostgreSQL. Os dados utilizados são fictícios e isolados de qualquer banco remoto.

## Resultados locais

| Verificação | Resultado | Evidência |
| --- | --- | --- |
| Backend: build limpo e suíte completa | PASSOU | `clean package`: 44 testes, zero falhas e zero erros; JAR gerado |
| Configuração Vercel | PASSOU | `vercel.json` validado contra o JSON Schema oficial atual de `openapi.vercel.sh` |
| PostgreSQL com perfil `production` | PASSOU | PostgreSQL 17 local, driver JDBC PostgreSQL, pool e dialeto do perfil de produção |
| Detalhes dos bens em PostgreSQL | PASSOU | Coluna `detalhes_json` do tipo `text`; zero Large Objects/OID; cadastro, leitura e edição com acentos |
| Compatibilidade do H2 anterior | PASSOU | Banco criado pelo JAR anterior, com CLOB, aberto pela versão nova; JSON, titular e acentos preservados e editáveis |
| Persistência após reiniciar o backend | PASSOU | Conta pessoal, sessão, bem, pagamento e histórico de amortização mantidos no mesmo PostgreSQL |
| Conta de demonstração após reinício | PASSOU | Reiniciar o processo preservou o teste corrente; novo login reiniciou o Honda Fit e invalidou o token demo anterior |
| Runtime Java 17 | PASSOU | JRE Eclipse Temurin 17.0.21.1, perfil `production` e esquema `validate`: sessão, JDBC PostgreSQL e PDFs de contrato/boleto com acentos |
| Build da imagem Docker completa | BLOQUEADO NO AMBIENTE LOCAL | O daemon rootless, com driver VFS, falhou na extração da imagem base por falta de espaço, antes de executar o Maven |
| Build remoto do backend na Vercel | PASSOU | O primeiro deploy concluiu a construção Docker do backend, com `BUILD SUCCESS` no Maven |
| Primeiro build remoto do frontend | CORREÇÃO PREPARADA PARA REVALIDAÇÃO | Falhou com `NEXT_NO_ROUTES_MANIFEST` por procurar o manifest em `out/`; removido somente o override `outputDirectory` do serviço Next.js |

O erro observado no build Docker foi `failed to register layer: no space left on
device`. O sistema de arquivos do computador de execução tinha aproximadamente
1,3 GB livres em 7,9 GB. O build não chegou à resolução de dependências Maven;
esse resultado não demonstra falha do Dockerfile no ambiente de build Vercel.
O build remoto posterior do backend passou na Vercel, confirmando a construção
da imagem em uma rede de build normal, sem os settings de proxy do computador Cloud.
A verificação Java 17 foi executada com a JRE oficial diretamente no computador
Cloud, sem usar uma imagem alternativa ou mudar a base do Dockerfile. Portanto,
ela confirma o runtime Java, o driver e a geração dos PDFs; não equivale a um
build local bem-sucedido da imagem Docker completa; o resultado remoto está
registrado separadamente na tabela acima.

## Correção do diretório de saída do frontend

O primeiro deploy remoto utilizava `framework: "nextjs"` junto com
`outputDirectory: "out"`. O builder passou a procurar `routes-manifest.json`
no diretório da exportação, embora esse manifest pertença ao build `.next/`.
A correção remove somente `outputDirectory` e preserva o preset Next.js, o comando
`NEXT_PUBLIC_API_URL= npm run build` e `output: "export"` em `next.config.mjs`.
O builder volta a utilizar seus diretórios padrão e a detectar a exportação estática.
O JSON corrigido foi validado contra o schema oficial. Não houve mudança de UI,
regra financeira ou novo build Maven nesta correção. O próximo deploy deve
confirmar o resultado final do frontend e do roteamento público.

## Fluxos HTTP testados em PostgreSQL

- Criação e login de uma conta pessoal, edição de contato e renda.
- Cadastro, consulta e edição de bens com JSON e caracteres acentuados.
- Simulações Price e SAC, com saldo final zerado no cronograma.
- Solicitação aprovada, contrato PDF e boleto PDF gerados sob demanda.
- Abrir o boleto não registrou pagamento.
- Cálculo discriminado de multa e mora para dez dias de atraso.
- Pagamento de uma parcela e amortização parcial com redução da prestação.
- Segunda conta sem acesso aos bens, às simulações ou aos PDFs de outro titular.
- Reinício real do processo Java, seguido de leitura dos dados e uso da sessão
  já gravada, demonstrando que o estado não depende de memória da instância.
- Conta demo com um único Honda Fit; primeiro vencimento dez dias antes da
  data financeira; pagamento preservado no reinício do processo e restaurado
  somente no novo login demo.

O banco de teste foi executado em um container local PostgreSQL, com senha aleatória
de teste mantida em arquivo privado. Nenhuma credencial de serviço remoto ou
arquivo `.env` real foi adicionado ao repositório.

## Configuração e limites operacionais

- Services está documentado em Beta em todos os planos. O aceite efetivo pela
  conta Vercel e o build remoto devem ser verificados no deploy.
- O frontend usa exportação estática com API relativa à mesma origem.
  O comando de build força `NEXT_PUBLIC_API_URL=` para evitar `localhost`.
- O backend permanece Java 17/Spring Boot; a imagem serve HTTP em `PORT`,
  ou 80 por padrão. Não foi feita reescrita das regras para Node.js.
- O container de produção requer PostgreSQL persistente. H2 em arquivo continua
  apenas no fluxo local; os dados H2 não são importados automaticamente.
- `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` são privados do servidor e precisam
  estar configurados no ambiente da Vercel. Não são argumentos de build.
- Não há repositórios Maven privados no `pom.xml`. O arquivo de proxy usado
  somente no computador Cloud não é necessário em uma rede de build normal
  e não foi copiado para o Dockerfile ou para o repositório.
- A inicialização do esquema com `ddl-auto=update` e a primeira criação da conta
  demo devem ser conduzidas antes de liberar tráfego. O seed usa verificação de
  existência e unicidade, sem bloqueio distribuído de bootstrap; dois primeiros
  cold starts concorrentes em banco vazio podem competir. O reset de login demo
  usa bloqueio no banco e foi preservado.
- Agendamentos internos do Spring não têm execução diária garantida quando
  a plataforma escala até zero. As consultas calculam os encargos pela data atual.
- O desligamento gracioso do Spring está configurado em vinte segundos,
  dentro da janela de trinta segundos documentada para containers Vercel.

## Ainda depende da implantação remota

A validação local e o build remoto aprovado do backend não substituem o sucesso
do próximo build do frontend, a conexão com PostgreSQL remoto, o roteamento público
de ambos os serviços, TLS e navegação ponta a ponta no domínio final.

As permissões, o banco e o endereço de publicação devem ser confirmados no fluxo
de implantação. Este documento não afirma que um deploy remoto foi publicado.
