# Executar no Windows com Git Bash

## 1. O que instalar

- Git para Windows, incluindo Git Bash.
- JDK 17 ou superior; recomendado JDK 21. Precisa ter `java` e `javac` no PATH.
- Node.js 18.17 ou superior; recomendado Node.js 22 LTS, com npm.

Feche e reabra o VS Code depois de instalar. Confira:

```bash
java -version
javac -version
node -v
npm -v
```

O Maven vem pelo wrapper; não precisa instalar separadamente.

## 2. Extrair em Downloads e abrir o terminal certo

Extraia **Entrega_Final_Bradesco_2026_2.zip** em Downloads. No extrator padrão do
Windows, a estrutura será `Downloads/Entrega_Final_Bradesco_2026_2/projeto_bradesco/`.
Se usar “Extrair aqui”, poderá ficar `Downloads/projeto_bradesco/`.
Os blocos abaixo aceitam esses dois caminhos e podem começar de qualquer pasta.
Se o caminho não existir, confira o nome da pasta extraída antes de executar.
Se aparecer `[200~` antes do comando, cancele com Ctrl+C e digite manualmente:

```bash
bind 'set enable-bracketed-paste off'
```

Depois cole somente o conteúdo do bloco, sem o símbolo `$` do terminal.

**Terminal 1 — back-end:**

```bash
PASTA_BRADESCO="$HOME/Downloads/Entrega_Final_Bradesco_2026_2"
if [ ! -d "$PASTA_BRADESCO" ]; then
  PASTA_BRADESCO="$HOME/Downloads/projeto_bradesco"
fi
ARQUIVO_MVNW="$(find "$PASTA_BRADESCO" -maxdepth 4 -type f -name mvnw -print -quit)"
cd "$(dirname "$ARQUIVO_MVNW")" && bash mvnw spring-boot:run
```

Deixe aberto. Espere aparecer `Tomcat started on port 8081`.

**Terminal 2 — front-end:**

```bash
PASTA_BRADESCO="$HOME/Downloads/Entrega_Final_Bradesco_2026_2"
if [ ! -d "$PASTA_BRADESCO" ]; then
  PASTA_BRADESCO="$HOME/Downloads/projeto_bradesco"
fi
ARQUIVO_FRONT="$(find "$PASTA_BRADESCO" -maxdepth 4 -type f -path '*/frontend/package.json' -print -quit)"
cd "$(dirname "$ARQUIVO_FRONT")" && { [ -f .env.local ] || cp .env.local.example .env.local; } && npm ci && npm run dev
```

Abra **http://localhost:3000**. Crie sua conta, entre e informe sua renda em **Cliente**.
O banco local é criado automaticamente; seus colegas não precisam instalar um servidor de banco.

Se renomear a pasta extraída, ajuste somente o caminho da variável `PASTA_BRADESCO`.
Não digite `bash mvnw` na pasta externa do ZIP: esse arquivo fica dentro de `backend/`.

## 3. Fechou e abriu o VS Code novamente

Em cada terminal que ainda estiver executando um servidor, use **Ctrl+C**.
Abra dois terminais **Git Bash** e repita os blocos acima. Após a primeira instalação,
o segundo terminal pode usar `npm run dev` sem repetir `npm install`.
O comando `clear` só limpa a tela; ele não encerra os servidores.

Se uma porta já estiver ocupada, encerre o terminal que está executando aquela
instância antes de iniciar outra. O back usa 8081 e o front usa 3000.

## 4. Rodar tudo em um único processo

Com os servidores anteriores encerrados:

```bash
PASTA_BRADESCO="$HOME/Downloads/Entrega_Final_Bradesco_2026_2"
if [ ! -d "$PASTA_BRADESCO" ]; then
  PASTA_BRADESCO="$HOME/Downloads/projeto_bradesco"
fi
ARQUIVO_BUILD="$(find "$PASTA_BRADESCO" -maxdepth 3 -type f -name build.sh -print -quit)"
cd "$(dirname "$ARQUIVO_BUILD")" && bash build.sh
java -jar backend/target/demo-0.0.1-SNAPSHOT.jar
```

Abra **http://localhost:8081**. Nesse modo não precisa iniciar o front separadamente.

## 5. Verificar o projeto

Na pasta `projeto_bradesco`:

```bash
bash backend/mvnw -f backend/pom.xml test
cd frontend
npm install
npm run build
```

## 6. Continuar com o banco anterior

Pare o back antes de copiar o banco. Preserve os arquivos `razao-db.mv.db` e
seus `.env`. O caminho padrão do banco depende de onde o back foi iniciado.
Se antes executava de `backend/`, mantenha o banco em `backend/` e execute
dessa mesma pasta. Se usava outro caminho, mantenha-o em `DB_URL`.
A atualização não requer apagar as contas ou cadastrar os clientes novamente.

## 7. Atualizar mantendo os dados

Com o back encerrado, faça uma cópia de segurança do banco e coloque o arquivo
`razao-db.mv.db` no `backend/` da nova versão se esse era o diretório de execução.
Preserve a configuração `DB_URL` se usava outro caminho.
Bens antigos sem proprietário identificável continuam no banco, mas ficam ocultos;
cadastre esses bens na conta correta. Financiamentos e pagamentos não são apagados.

## 8. Abrir os exemplos

Depois que os dois servidores estiverem rodando, abra http://localhost:3000/login/.
Use `demonstracao@projeto.local` e `DemoBradesco2026` para o único exemplo salvo.
Acesse Financiamentos e abra o Honda Fit para ver a parcela em atraso e o boleto.
As contas pessoais continuam separadas do dado demonstrativo.
Se já usou a versão com três exemplos, mantenha o banco: esta versão substitui
somente os exemplos automáticos antigos pelo único Honda Fit em atraso.

## 9. Repetir a demonstração do pagamento

Entre em `demonstracao@projeto.local` com `DemoBradesco2026`, abra o Honda Fit e
pague a parcela atrasada para testar. F5 e navegação mantêm o pagamento.
Clique em **Sair** e entre novamente para começar com a parcela em atraso outra vez.
Isso se aplica somente ao exemplo automático dessa conta; contas pessoais continuam salvas.
