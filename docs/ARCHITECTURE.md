# Arquitetura
Android/app (Compose, ViewModel, navegação, adaptadores); Android/engine (Kotlin puro: entidades, casos de uso, relógio, RNG); dados via interfaces, Room no app inicialmente. Evoluir para core/database, platform/overlay, sensors, BLE e features quando necessário. Dependência aponta para domínio; engine não importa android.*. StateFlow para estado observável; coroutines estruturadas, cancelamento e dispatcher IO para DB.

Fluxo: entrada sensor/UI → comando → regra de domínio → transação repository → evento persistido → UI/overlay. Uma fonte de verdade local; sem lógica duplicada em Service. WorkManager para tarefas adiáveis, não loop contínuo nem temporizador exato. Estado calculado por tempo decorrido com limites; process death não perde inventário. Não confiar em relógio de parede para duração dentro de sessão; usar monotônico e tratar reboot/ajustes.

Overlay: WindowManager TYPE_APPLICATION_OVERLAY, janela compacta transparente, FLAG_NOT_FOCUSABLE, fora da janela toques seguem para apps abaixo; dentro há área interativa. Não use janela transparente fullscreen nem tente burlar proteção de toques. Reposicionar em limites/insets, rotação e teclado; ocultar sob restrições do sistema. Service explicitamente iniciado pelo usuário, notificação com parar, lifecycle idempotente. Avaliar tipo FGS specialUse somente se aplicável e justificável; não assumir aprovação. Alternativa: pet dentro do app e notificações opcionais.

Renderização Canvas e sprites, 15–30 FPS como hipótese em animação, parar frames quando oculto/tela apagada. Cache limitado de bitmaps, sem wake lock contínuo. Sem auto-start agressivo após reboot/force stop.

Backend posterior: Laravel API versionada, MariaDB, Redis filas/presença, Reverb WebSocket autenticado. Servidor autoridade para trocas e inventário compartilhado; offline outbox com UUID e dedupe. TLS; reconexão e backoff. Nenhuma dependência de rede no cuidado básico.
