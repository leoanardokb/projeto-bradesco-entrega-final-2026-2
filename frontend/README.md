# Bradesco — interface de financiamentos

Next.js (App Router), React, TypeScript e Tailwind. As regras financeiras e a
validação final ficam na API Spring Boot.

## Executar

Primeiro, inicie a API em `backend/` com `bash mvnw spring-boot:run`.
Nesta pasta `frontend/`, rode:

```bash
npm install
npm run dev
```

Acesse http://localhost:3000. O arquivo `.env` aponta para a API na porta 8081.
Uma URL alternativa pode ser definida em `.env.local` usando o modelo incluído.

## Telas

- Cadastro e login, CPF oculto e telefone opcional.
- Cliente: dados do titular e edição de contato/renda.
- Bens privados por conta: veículos, imóveis e outros, com detalhes, filtros e edição.
- Simulação Price/SAC e tabela de juros, amortização e saldo; aviso de encargos antes do envio.
- Financiamentos do titular, contrato em PDF, pagamentos e antecipação com
  redução de prazo ou prestação e aba para consultar valores em atraso.
- Tema escuro padrão e opção clara salva no navegador.
- Conta demonstrativa com um único Honda Fit em atraso; situação do contrato separada dos pagamentos.
- Boleto fictício em PDF na área Pagar, com confirmação simulada separada.

## Build

```bash
npm run build
```

Para a distribuição integrada, execute `bash build.sh` na raiz. O script gera
arquivos estáticos e inclui a interface no JAR, usando a API na mesma origem.
Os comandos completos estão em `../COMANDOS_GIT_BASH.md` e as premissas do cálculo
em `../AMORTIZACAO.md`.
