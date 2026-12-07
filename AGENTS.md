# Instruções permanentes ao agente
- Leia README, GDD e ROADMAP; consulte apenas documentos relevantes à tarefa. Não implemente fases futuras sem solicitação.
- Preserve regras e decisões; em conflito, registre ADR e peça decisão quando bloquear. Não invente APIs, builds ou resultados de testes.
- Kotlin nativo, Compose, engine Kotlin puro, coroutines/Flow, Room, injeção por interfaces. Min 29, compile/target 36 inicialmente; revisar política antes do release. JDK 21 do usuário; selecione AGP/Gradle/Kotlin comprovadamente compatíveis e fixe versões. Nunca use versões dinâmicas.
- Comece com app e engine; extraia módulos só quando houver benefício. UI não contém regras de jogo. Relógio e RNG injetáveis. Transações e eventos idempotentes; nunca duplicar recompensas.
- Não introduza backend, GPS, BLE ou SDK de anúncios no MVP sem fase autorizada. Não use AccessibilityService para overlay. Não leia conteúdo de outras aplicações, contatos ou mensagens.
- Permissões incrementais, negação não impede jogo básico. Overlay opt-in, botão parar e alternativa dentro do app. Não contorne restrições Android/OEM. Não declare tipo de FGS fictício.
- Não exponha segredos, assinar releases com chave fora do Git. Sem dados pessoais nos logs. Strings em resources, acessibilidade e PT-BR.
- Antes de alterar: identifique arquivos e critérios. Após alterar: execute testes disponíveis, informe comandos, resultados reais, limitações e próximo passo. Atualize CHANGELOG e roadmap apenas com estado confirmado.
- Não sobrescreva arquivos do usuário nem faça commits/push sem autorização. Nunca publique automaticamente.
