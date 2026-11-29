# Verificação da busca de solicitações

A lista mostrava os primeiros oito caracteres do identificador, mas o campo
Ir aceitava somente o número completo de 36 caracteres. A correção aceita
os dois formatos e consulta a listagem autenticada para abrir o número completo.

## Verificação local

- Build de produção Next.js: aprovado, incluindo TypeScript e exportação estática.
- Treze grupos de testes de interface: aprovados.
- Viewports 320 e 360 px: feedback acessível e sem transbordamento na barra.
- Nenhum erro JavaScript observado no roteiro.

Os cenários cobrem código curto, número completo, espaços, caixa, Enter,
formato inválido sem chamada à API, ausência, número de outra conta, ambiguidade,
carregamento, duplo envio, erro de rede e respostas antigas após edição,
navegação ou troca de sessão, inclusive 401 antigo sem encerrar a sessão nova.

O roteiro usa respostas sintéticas e intercepta todas as APIs; não cria ou
altera dados de produção. Essa verificação não substitui a autorização da API.
O backend permanece com a consulta filtrada pelo titular autenticado.

## Reproduzir

Com Python/Playwright e Chromium instalados, compile o frontend com API relativa
e sirva frontend/out em um servidor local. Execute:

```bash
python tools/testar_busca_solicitacao.py --base-url http://127.0.0.1:3090
```

O README continua somente com identificação, descrição e endereço do site.
