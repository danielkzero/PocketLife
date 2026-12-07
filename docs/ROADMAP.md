# Roadmap por gates
Sprites de ação integrados: `pulando/jump_00..09`, `sentando/sit_00..05`, `deitando/lie_00..01` e `deitando/sleep_00..07`, além da sequência `acordando/wake_00..07`. Tela e overlay exibem pulo ao brincar, sentar em repouso e animações de deitar/dormir/acordar com base na energia. `testDebugUnitTest` e `assembleDebug` passaram; falta validar visualmente no aparelho.

F0 e F1 concluídas em 2026-12-07. F1: 11 testes unitários e teste instrumentado Room (1 teste) passaram no `2511FPC34G`. F2 implementada em código: animação do ovo, overlay opt-in via Settings, janela não modal arrastável, início via FGS `specialUse` declarado com subtipo específico, notificação com ação parar e fallback no app. Build, testes unitários e instalação passaram. O usuário concedeu permissão e o arraste foi verificado no dispositivo; toque fora e fallback ao parar continuam sem validação manual.

F3 parcialmente implementada em 2026-12-07: engine de tentativas/pistas/resgate e loot; Room v3 com migração 2→3; interface de progresso/inventário; permissão de atividade solicitada no contexto da exploração. `testDebugUnitTest` (15 testes), `assembleDebug` e `connectedDebugAndroidTest` (2 testes) passaram numa versão anterior; app foi instalado e aberto em `2511FPC34G`. Ainda faltavam investigação virtual quente/frio, alternativa sem sensor, alertas em tela apagada e validar esses fluxos.

Overlay atualizado para usar o atlas do ovo na janela flutuante: ao iniciar a eclosão no app, o overlay ativo toca a sequência uma vez e volta ao quadro inicial; arraste é tratado no próprio ícone, limitado à tela, e sua posição é salva. Build e testes unitários passaram. Embora o passo `installDebug` do fluxo combinado tenha reportado instalação, a tentativa instrumentada e a reinstalação final receberam `INSTALL_FAILED_USER_RESTRICTED`; a consulta ADB final não encontrou o pacote instalado. Validação visual do overlay ainda aguarda a permissão opt-in de sobreposição.

Assets atualizados com os 10 quadros PNG transparentes individuais recebidos (`egg_00`–`egg_09`); atlas 1000×100 RGBA verificado com alpha preservado. Tela e overlay usam agora todos os quadros na sequência fornecida. `testDebugUnitTest` (15 testes) e `assembleDebug` passaram; instalação/validação em dispositivo segue pendente pela restrição reportada acima.

Correção subsequente do overlay: a `ClassCastException` vinha de passar a `ImageView` filha a `WindowManager.updateViewLayout`; a chamada agora recebe a janela `FrameLayout` raiz. A imagem foi marcada como clicável para o listener de toque/arraste. Após concedida a permissão de overlay, `installDebug` passou; overlay iniciou e arraste foi verificado no aparelho, sem novos crashes. O APK está instalado no `2511FPC34G`; ainda não foram verificados toque fora da janela nem fallback ao parar.

Investigação virtual implementada: encontro pronto desbloqueia uma busca em cinco locais fictícios com feedback frio/morno/quente; alvo, tentativas e feedback persistem em Room, e o resgate só aceita encontro resolvido. Banco atualizado para v4 com migração 3→4. `testDebugUnitTest` (17 testes) e `assembleDebug` passaram. `connectedDebugAndroidTest` e a reinstalação do APK principal foram bloqueados em `2511FPC34G` com `INSTALL_FAILED_USER_RESTRICTED`; testes instrumentados atuais não executaram e a migração no aparelho não foi validada. F3 segue aberta: validação manual dos alertas com tela apagada, migração Room 4→5 e fluxos do sensor no aparelho.

Sprites integrados a partir da pasta raiz `sprites/`: `birth_00` aparece no ovo parado e gera o ícone do aplicativo; `birth_00..09` animam a eclosão; `pet_00..09` formam ciclo ocioso na tela e no overlay, pausado enquanto a tela está apagada. Os stickers de emoção aparecem no nascimento, ao alimentar e ao brincar. O Gradle empacota a pasta original sem duplicar os PNGs. `testDebugUnitTest` (17 testes) e `assembleDebug` passaram; validação visual desta versão aguarda desbloqueio da instalação no aparelho.

Animação de caminhada integrada: quando `TYPE_STEP_COUNTER` reporta aumento de passos, `walk_00..03` substitui o ciclo ocioso na tela e no overlay ativo; após 2,5 s sem novo passo, volta ao repouso. Requer sensor disponível e permissão de atividade física já usada pela exploração. `testDebugUnitTest` e `assembleDebug` passaram. Falta confirmar a troca de animação durante caminhada real no aparelho.

Piscada periódica integrada com `piscando/blink_00..09` na tela e no overlay; pausa durante caminhada e retorno ao repouso. `testDebugUnitTest` e `assembleDebug` passaram; validação visual no dispositivo segue pendente.

Interação tátil do overlay integrada com os quadros `arrastar/pickup`, `drag` e `release`: pressionar pega, mover anima em loop e reposiciona o ícone, inverter a direção espelha o sprite, soltar reproduz a animação final. Toque curto mantém a ação de abrir o app. `testDebugUnitTest` e `assembleDebug` passaram; validação manual de toque/arraste após esta alteração ainda pendente.

O reposicionamento do overlay agora suaviza a posição atual até o alvo usando interpolação Lerp por quadro de 16 ms e delta de tempo; a posição alvo continua persistida ao soltar. Build e testes unitários passaram. A sensação do movimento e o gesto completo precisam ser verificados no aparelho.

Alertas de exploração implementados: quando a tela está apagada, pistas e descobertas prontas geram notificação local após permissão opcional. Com tela ativa, o overlay opt-in mostra uma reação. Negar notificações não altera o progresso. `testDebugUnitTest`, `assembleDebug` e `connectedDebugAndroidTest` (2 testes no `2511FPC34G`) passaram; falta validar visualmente a notificação com a tela apagada.

Expedição alternativa sem contador de passos implementada usando o minijogo quente/frio. Ela cria um encontro persistente sem alterar o progresso de passos e limita um novo início a cada 24 horas; encontros ativos podem ser retomados e o resgate usa a transação/idempotência existente. Room atualizado para v5 com migration 4→5. `testDebugUnitTest` e `assembleDebug` passaram. O teste instrumentado para limite e resgate compilou, mas `connectedDebugAndroidTest` foi bloqueado pelo dispositivo (`INSTALL_FAILED_USER_RESTRICTED`; 0 testes executados). Migração e fluxo manual ainda precisam de validação em aparelho.
| Fase | Entrega | Critério de aceite |
|---|---|---|
| F0 | Projeto Gradle/Compose e engine mínimo | build, teste e instalação debug reais |
| F1 | Ovo, pet, necessidades, ações, Room | estado permanece após matar processo; ações e tempo testados |
| F2 | Overlay e animação | opt-in, arraste, toque externo normal, parar e fallback; validação FGS |
| F3 | Passos, pistas, investigação, inventário | testes determinísticos, resgate único, tela apagada e negação de permissão |
| F4 | Habitat, craft, talentos | recursos úteis, transações, persistência |
| F5 | BLE e amizade local | dois aparelhos, privacidade, dedupe e consumo |
| F6 | Laravel, sync, visitas e troca | auth, autorização, idempotência, bloqueio, offline preservado |
| F7 | Release | políticas, testes fechados aplicáveis, assinatura, revisão Play |

MVP 0.1 = F0–F3; primeiro release comercial pode incluir F4 conforme testes. Social online, genética e monetização não são necessários para validar a essência. Gate antecipado F2: se overlay inviável, decidir fallback antes de investir em arte avançada. Sem estimativas de prazo sem dados. Decisões em docs/DECISIONS.md; atualizar após evidência.
