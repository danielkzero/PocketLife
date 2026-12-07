# Changelog
## Novas animações do bichinho — 2026-12-07
Integrados os sprites enviados em `acordando/`, `deitando/`, `pulando/` e `sentando/` na tela principal e no overlay: o pet senta durante o repouso, pula ao brincar, deita e dorme quando a energia chega a zero, e reproduz a sequência de acordar ao recuperar energia. `testDebugUnitTest` e `assembleDebug` passaram. Instalação e validação visual no aparelho ainda pendentes.

## Minijogo de exploração sem sensor — 2026-12-07
Adicionada a expedição alternativa quente/frio para jogar sem contador de passos. Cada início cria um encontro persistente sem modificar o progresso físico; permite no máximo um novo encontro a cada 24 horas. A busca pode ser retomada, e o resgate do loot segue transacional/idempotente. Incluído migration Room 4→5 e teste instrumentado de limite/resgate. `testDebugUnitTest` e `assembleDebug` passaram; o teste instrumentado compilou, mas não iniciou: instalação no dispositivo bloqueada com `INSTALL_FAILED_USER_RESTRICTED` (0 testes executados).

## Alertas de exploração em segundo plano — 2026-12-07
Pistas e descobertas agora geram notificações locais quando a tela está apagada, desde que a permissão opcional tenha sido concedida. A permissão é pedida separadamente ao habilitar os alertas; recusá-la não afeta a exploração nem os eventos persistidos. Com a tela ativa, o overlay opt-in recebe reação visual. `testDebugUnitTest`, `assembleDebug` e `connectedDebugAndroidTest` (2 testes no 2511FPC34G) passaram. Os alertas ainda precisam de validação manual com a tela apagada.

## Movimento suave do overlay — 2026-12-07
O ícone flutuante agora interpola sua posição em direção ao alvo a cada 16 ms com `Lerp(current, target, deltaTime × speed)`, em vez de saltar diretamente para cada evento de toque. A posição final pretendida continua persistida ao soltar. `testDebugUnitTest` e `assembleDebug` passaram; a sensação do movimento ainda precisa de validação visual no aparelho.

## Interação de pegar, arrastar e soltar — 2026-12-07
O overlay usa `arrastar/pickup`, `drag` e `release` durante o gesto do usuário. O arraste do ícone continua movendo e salvando a posição; a animação `drag` é espelhada horizontalmente conforme a direção do gesto. Toque curto também toca a sequência antes de abrir o app. `testDebugUnitTest` e `assembleDebug` passaram. A validação tátil/visual no dispositivo ainda não foi feita.

## Animação de piscada — 2026-12-07
Integrados os dez quadros `piscando/blink_00..09` como uma piscada periódica do filhote em repouso na tela e no overlay. A caminhada suspende a piscada; ao parar, o ciclo ocioso volta e as piscadas recomeçam. Build e testes unitários passaram; validação visual no dispositivo pendente.

## Animação de caminhada — 2026-12-07
Integrados os quatro quadros de `sprites/caminhando/walk_00..03.png`. A cada aumento observado no contador real `TYPE_STEP_COUNTER`, o filhote anima a caminhada na tela e no overlay ativo; após 2,5 segundos sem novo passo, volta ao ciclo ocioso. Ovo não usa a animação. `testDebugUnitTest` e `assembleDebug` passaram. A validação da resposta a passos reais no dispositivo ainda está pendente.

## Animações e emoções dos sprites — 2026-12-07
Pasta `sprites/` configurada como fonte única dos assets Android. O ovo usa `birth_00` como estado parado e como ícone do app; a eclosão percorre `birth_00..09` uma vez. O filhote anima `pet_00..09` em loop na tela e no overlay, com pausa quando a tela apaga. Reações `05_surprise`, `19_sparkles`, `20_hearts` e `21_motion` surgem no nascimento, ao alimentar e ao brincar. O Gradle sincroniza o ícone diretamente de `birth_00`; o atlas antigo foi removido dos recursos ativos. `testDebugUnitTest` (17 testes) e `assembleDebug` passaram. Não reinstalei esta versão no aparelho; a última tentativa anterior foi bloqueada com `INSTALL_FAILED_USER_RESTRICTED`.

## F3 — investigação virtual — 2026-12-07 (parcial)
Encontro pronto agora abre busca ficcional em cinco locais com feedback frio/morno/quente. O alvo, tentativas e feedback sobrevivem ao fechamento do app; resgate e loot só são liberados após encontrar o local correto e continuam transacionais/idempotentes. Room atualizado para v4 com migração 3→4. `testDebugUnitTest` (17 testes) e `assembleDebug` passaram. O teste instrumentado atualizado e a instalação principal foram bloqueados pelo dispositivo com `INSTALL_FAILED_USER_RESTRICTED`, então a migração não foi validada em aparelho. Alternativa sem sensor e alertas com tela apagada seguem pendentes.

## Correção do overlay — 2026-12-07
Corrigida a `ClassCastException`: o arraste atualizava a janela passando a `ImageView` filha ao `WindowManager`; agora atualiza o `FrameLayout` raiz. A imagem também é clicável, permitindo que o `OnTouchListener` receba movimentos; toque curto segue abrindo o app. `testDebugUnitTest` (15 testes) e `assembleDebug` passaram; `installDebug` instalou no `2511FPC34G`. No dispositivo, iniciei o overlay e arrastei a janela de `(887,1774)` para `(528,1226)` e de volta, sem novo crash no logcat. Os crashes listados no histórico do Android são anteriores à reinstalação/correção.

## Sprites de eclosão — 2026-12-07
Substituído o atlas anterior pelos dez PNGs RGBA individuais enviados (`egg_00`–`egg_09`) e montado atlas horizontal de 1000×100 px, mantendo alpha 0–255. Tela e overlay agora usam dez quadros na mesma ordem; a pausa duplicada do início e o quadro final repetido são preservados. `testDebugUnitTest` (15 testes) e `assembleDebug` passaram. A instalação no dispositivo continua bloqueada por `INSTALL_FAILED_USER_RESTRICTED`.

## Overlay do companheiro — 2026-12-07
O ícone flutuante agora recebe a sequência de eclosão sincronizada com o início da eclosão no app, toca a animação uma vez e retorna ao quadro parado. O gesto de arrastar foi ligado à imagem para que o toque não o bloqueie; a posição é limitada à tela e salva entre reinícios do overlay. O app não inicia o overlay automaticamente: a animação externa só é enviada quando o serviço opt-in já está ativo. `testDebugUnitTest` e `assembleDebug` passaram. A instalação do app principal chegou a passar no fluxo combinado, mas a instrumentação e a reinstalação final foram bloqueadas pelo dispositivo com `INSTALL_FAILED_USER_RESTRICTED`; o pacote não aparece instalado no estado final. Não foi possível validar visualmente arraste/eclosão no overlay sem habilitar a permissão de sobreposição.

## F3 — 2026-12-07 (parcial)
Engine determinística para tentativas de exploração, pista aos 80% apenas em sucesso, encontro pronto e distribuição de loot. Room versão 3 armazena progresso, baseline do sensor e marcador de boot; resgate e crédito do item ocorrem em transação e o encontro só pode ser reclamado uma vez. A tela mostra progresso e inventário e pede reconhecimento de atividade apenas ao habilitar passos. Verificado: `testDebugUnitTest` (15 testes), `assembleDebug`, `connectedDebugAndroidTest` (2 testes), instalação e abertura no `2511FPC34G`. F3 continua parcial: falta minijogo/fallback virtual sem sensor, alertas em tela apagada e validar sensor/permissão nesses cenários.

## F2 — 2026-12-07
Overlay opt-in implementado com `SYSTEM_ALERT_WINDOW`, serviço `specialUse` explicitamente iniciado, janela compacta não modal/arrastável, notificação com ação de parar e fallback dentro do app. Sprite original transparente e animação do ovo integrados. `assembleDebug` e `testDebugUnitTest` passaram; instalado no `2511FPC34G`. A validação manual de desenho/arraste/toque externo aguarda o usuário habilitar o acesso nas configurações do Android.

## F2 — 2026-12-07
Parcial: sprite RGBA do ovo copiado para assets e drawable mantendo transparência; animação percorre os quadros de eclosão ao iniciar nascimento. Build debug passou, instalado no `2511FPC34G` e Activity abriu. Overlay ainda não implementado.

## 0.1.0-F1 — 2026-12-07
Concluída: domínio de ovo/pet/necessidades e ações de alimentar/brincar/renomear, tela interativa, persistência Room transacional e sugestões aleatórias de nome com quatro padrões. `assembleDebug`, 11 testes unitários e teste instrumentado Room (1 teste no dispositivo) passaram.

## 0.1.0-F0 — 2026-12-07
Estrutura Android inicial com módulos app/engine, tela Compose, teste unitário e instruções locais. `assembleDebug` e `testDebugUnitTest` passaram. APK instalado via ADB no `2511FPC34G`; `MainActivity` confirmada em primeiro plano.

## 0.1.0-planning — 2026-12-07
Documentação inicial, escopo, critérios de aceite e regras para agentes. Nenhuma funcionalidade implementada ou compilada.
