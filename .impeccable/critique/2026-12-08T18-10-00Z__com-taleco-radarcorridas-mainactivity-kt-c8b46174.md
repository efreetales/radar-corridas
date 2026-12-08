---
target: telas do app Radar Corridas
total_score: 28
max_score: 40
na_heuristics: 
p0_count: 0
p1_count: 0
target_identity: "file:/home/user/radar-corridas/app/src/main/java/com/taleco/radarcorridas/MainActivity.kt"
target_path: /home/user/radar-corridas/app/src/main/java/com/taleco/radarcorridas/MainActivity.kt
timestamp: 2026-12-08T18-10-00Z
slug: com-taleco-radarcorridas-mainactivity-kt-c8b46174
previous_score: 21
---
# Crítica de UX/UI, segunda rodada (prints gerados pelos testes, depois dos itens 1 a 4)
Método: só revisão de design sobre os prints (o detector não se aplica a plataforma nativa).

Nota: 28/40 (antes 21). 1 Status 3 (+1) · 2 Mundo real 3 · 3 Controle 3 · 4 Consistência 3 (+2) · 5 Prevenção de erros 2 · 6 Reconhecer 3 (+1) · 7 Flexibilidade 3 · 8 Minimalismo 3 (+2) · 9 Recuperar de erros 2 · 10 Ajuda 3 (+1)

Resolvido:
- [P1] Primeiro uso guiado e status "Faltam N passos" no Início.
- [P1] Telas-manual: Voz, Radares, Valetas, Pontos bons, Eventos e Dados com uma linha + "Saiba mais" e "Avançado" recolhido.
- [P1] Botões: 3 papéis (principal, contorno, texto), sem letras espaçadas, opção escolhida sempre preenchida, lista de permissões com círculos no lugar do X.
- [P2] Início: cartão "Hoje" (ofertas, corridas, recebido); só "Seu trabalho" em grade, o resto em lista.
- [P2] Um cartão por assunto, com título de seção, em todas as páginas revisadas.

Falta:
- [P2] Ainda não testado no celular de verdade (só nos prints dos testes).
- [P3] Navegação inferior: avaliar depois de uso real; a lista do Início já reduziu o peso.
- [P3] Desfazer ações destrutivas ("Apagar a última valeta", "Limpar diagnóstico") ainda sem confirmação.

Loja: Acessibilidade (maior risco), atualização pelo próprio app, localização em segundo plano, nomes Uber/99/Waze.
