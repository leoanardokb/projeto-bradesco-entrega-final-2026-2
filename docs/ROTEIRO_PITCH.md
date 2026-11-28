# Roteiro do pitch — 10 minutos

**Objetivo:** apresentar o que funciona, o apoio real de IA ao desenvolvimento e as lacunas frente ao requisito de MVP “AI-Powered”. Não apresentar cálculo determinístico como modelo de IA.

**Apresentadores e divisão nominal:** Não informado pela equipe. Distribuir as frentes abaixo entre os integrantes confirmados.

| Tempo | Duração | Conteúdo e ação |
|---|---:|---|
| 00:00–00:50 | 50 s | Problema: dificuldade para compreender financiamento, atraso e antecipação; objetivo de acompanhar somente os próprios dados. Dizer: “ChatGPT/Codex apoiaram nossa engenharia; o produto atual não chama IA em execução.” |
| 00:50–01:30 | 40 s | Ferramentas: Next.js/React/TypeScript na interface; Spring Boot/Java na API; JPA/H2 e PDFBox. Mostrar os links reais do repositório e implantação, distinguindo frontend e API. |
| 01:30–02:15 | 45 s | Entrar pela conta demo. Mostrar somente o Honda Fit, financiamento aprovado e uma parcela em atraso. Explicar que a demo é privada e usa dados fictícios. |
| 02:15–03:20 | 65 s | Abrir Pagar e o boleto. Apontar vencimento, original, multa única, mora e total. Mostrar SEM VALIDADE PARA PAGAMENTO; fechar a prévia sem confirmar para provar que abrir PDF não paga a parcela. |
| 03:20–04:20 | 60 s | Abrir Simular atraso. Comparar 0 e 10 dias na mesma parcela. Distinguir consulta hipotética de registro de pagamento; voltar e mostrar que o estado permanece. |
| 04:20–05:20 | 60 s | Confirmar o pagamento simulado da vencida. Depois simular uma antecipação: mostrar reduzir prazo versus reduzir prestação, desconto dos juros futuros e cronograma. Confirmar somente se houver tempo. |
| 05:20–06:00 | 40 s | Sair e entrar novamente na demo. A primeira parcela volta ao atraso; explicar que F5 mantém a sessão e que contas pessoais/financiamentos personalizados não sofrem esse reset. |
| 06:00–07:00 | 60 s | Explicar Price/SAC e privacidade: prestação base fixa versus parcelas decrescentes; a API confere o dono do bem. Mostrar teste de duas contas ou evidência do teste, sem divulgar dados pessoais. |
| 07:00–08:00 | 60 s | Engenharia de prompt: mostrar registro versionado e os dois erros — três exemplos em vez de um, caminho de terminal incompatível. Explicar ajuste, verificação e limite do histórico reconstruído. |
| 08:00–08:45 | 45 s | Custos: nenhuma chamada de modelo pelo produto; isso não zera hospedagem, banco, manutenção ou assinatura de desenvolvimento. Expor custos reais ainda não informados, sem inventar preços. |
| 08:45–09:30 | 45 s | Qualidade e limites: última versão com 44 testes; sem banco real, CET completo ou verificação de identidade. Se a IA gerar erro, revisar e testar; o aplicativo não depende da ferramenta para funcionar. |
| 09:30–10:00 | 30 s | Evoluções e equipe: explicador por IA com números fornecidos pela API, banco persistente de produção e avaliações do modelo. Apresentar nomes e responsabilidades confirmados. |

Total: **600 segundos**. Preparar as abas antes da fala; não gastar esse tempo instalando dependências ou aguardando o primeiro build.

## Preparação da demonstração

1. Conferir se a URL pública usa a API correta e se o serviço de dados está acessível. Uma página de login publicada não comprova o restante do fluxo.
2. Se a API pública não estiver disponível, demonstrar o backend local preparado e declarar o limite da publicação. Não simular sucesso com dados inventados na interface.
3. Entrar em `demonstracao@projeto.local` com `DemoBradesco2026`. Novo login válido restaura o exemplo e revoga sessões demo anteriores; evitar dois apresentadores usando essa conta ao mesmo tempo.
4. Deixar abertos Financiamentos, a tela de simulação e o registro de prompts. Usar apenas dados fictícios. Ter o PDF demonstrativo disponível como apoio visual, sem o apresentar como cobrança real.
5. Confirmar nomes, turma, responsabilidades, links e a execução dos testes da versão apresentada.

## Falas de apoio para perguntas

**“Onde está a IA?”** No apoio à implementação, revisão, testes e documentação. Ainda falta integração de IA ao produto; essa é uma lacuna explícita do MVP frente ao enunciado.

**“A aprovação automática usa IA?”** Não. Usa as regras de renda, idade, score informado e percentual financiado. Não consulta score externo.

**“O boleto pode ser pago?”** Não. É um demonstrativo sem código bancário válido. O pagamento no sistema é uma confirmação simulada.

**“Por que o valor de hoje difere da prestação?”** Antes do vencimento há desconto de juros futuros; após o vencimento há encargos. Os cálculos usam a data e as regras declaradas do simulador.

**“O histórico de prompts existia desde o início no Git?”** O registro foi reconstruído com a conversa nesta entrega e será versionado a partir dela. Não foram fabricados commits antigos.

**“Quanto custou?”** A equipe ainda não informou valores pagos ou tempo gasto. O produto não consome API de modelo; os demais custos precisam ser medidos/orçados.
