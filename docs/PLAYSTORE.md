# Checklist de publicação
Planejamento consultado em 07/12/2026; confirmar requisitos na data de envio. API 36 é baseline proposta, não garantia de requisito futuro. AAB release, versionCode crescente, applicationId definitivo, Play App Signing, chave upload fora do repositório. Revisar SDKs, licenças de assets, política de privacidade pública, Data safety coerente, classificação etária, público-alvo, declarações de permissões, screenshots reais, descrição sem alegações enganosas. Se criar conta online, implementar exclusão dentro e fora do app conforme política aplicável.

Overlay é risco principal: opt-in, controles de desativação, não interferir com terceiros. Android 14+ exige tipo FGS apropriado e permissão correspondente; specialUse é candidato apenas se justificável, com subtipo explicado no manifest e revisão Play. Serviço iniciado pelo usuário, perceptível, parar via notificação; documentar impacto e fornecer vídeo demonstrativo quando exigido. Não contornar restrições de background. Plano B: pet dentro do app e notificações, sem serviço persistente, se a revisão impedir overlay contínuo.

Crianças: antes de escolher público, revisar Families e requisitos legais. Sem chat livre ou contato com desconhecidos no modo infantil; não habilitar BLE/social infantil até avaliação. Não enviar identificadores ou localização indevidos. Sem anúncios MVP. Compras futuras via Play Billing quando exigido. Não declarar público adulto apenas para contornar regras se design atrai crianças.

Teste interno → fechado → produção. Para contas pessoais novas criadas após 13/11/2023, regra consultada: mínimo 12 testadores inscritos continuamente por 14 dias antes de solicitar produção. Verificar Play Console. Nenhuma garantia de aprovação.

## Referências oficiais
- https://support.google.com/googleplay/android-developer/answer/11926878 (target API)
- https://support.google.com/googleplay/android-developer/answer/14151465 (testes)
- https://support.google.com/googleplay/android-developer/answer/16559646 (FGS e abuso)
- https://developer.android.com/develop/background-work/services/fgs/service-types (tipos FGS)
- https://developer.android.com/develop/connectivity/bluetooth/bt-permissions (BLE)
- https://developer.android.com/reference/android/hardware/Sensor#TYPE_STEP_COUNTER (passos)
- https://support.google.com/googleplay/android-developer/answer/9893335 (Families; revisar antes do release)
