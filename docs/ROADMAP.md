# Roadmap por gates
F0 concluída em 2026-12-07: build debug e teste unitário passaram; APK instalado via ADB no `2511FPC34G` e `MainActivity` confirmada em primeiro plano. Demais fases pendentes; não iniciar sem autorização.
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
