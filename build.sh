#!/usr/bin/env bash
# Builda o front-end (Next.js, export estatico) e o empacota DENTRO do
# back-end Spring Boot, gerando um unico .jar que serve tudo (API +
# interface) na porta 8081.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
FRONTEND_DIR="$ROOT_DIR/frontend"
BACKEND_DIR="$ROOT_DIR/backend"
STATIC_DIR="$BACKEND_DIR/src/main/resources/static"

echo "==> 1/3 Instalando dependencias do front-end"
cd "$FRONTEND_DIR"
npm install

echo "==> 2/3 Gerando export estatico do front-end"
NEXT_PUBLIC_API_URL= npm run build   # com output: 'export' no next.config.mjs, gera ./out

echo "==> Copiando front-end para dentro do back-end ($STATIC_DIR)"
rm -rf "$STATIC_DIR"
mkdir -p "$STATIC_DIR"
cp -r "$FRONTEND_DIR/out/." "$STATIC_DIR/"

echo "==> 3/3 Empacotando o back-end (Spring Boot) com o front-end embutido"
cd "$BACKEND_DIR"
bash mvnw -q clean package -DskipTests

JAR_FILE=$(find "$BACKEND_DIR/target" -maxdepth 1 -name "*.jar" ! -name "*.original" | head -n1)
echo ""
echo "Pronto! Um unico artefato: $JAR_FILE"
echo "Rode com: java -jar $JAR_FILE"
echo "Depois acesse http://localhost:8081"
