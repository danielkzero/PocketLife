# Exploração e investigação
## Regras propostas
A cada tentativa sortear distância inteira uniforme 500–5000 passos; persistir alvo e progresso cumulativo. Chance de sucesso 70% por tentativa. No primeiro cruzamento de 80% do alvo, se evento elegível, gerar pista uma única vez (vibração opcional e notificação se tela apagada; balão se overlay visível). Para evitar pista falsa frustrante, sortear sucesso antes de avisar e só avisar em tentativa bem-sucedida; resultado e loot persistidos. Ao atingir alvo, marcar investigação pronta, sem exigir mais caminhada. O jogador inicia uma busca virtual em cinco pontos nomeados de cenário fictício, sem mapa ou direção física. Cada escolha informa frio, morno ou quente conforme proximidade abstrata; encontrar o ponto exato resolve a investigação e libera o resgate. Escolhas e feedback ficam persistidos, sem limite de tentativas ou punição. Sem GPS no MVP. Se falhar, próxima tentativa silenciosa. Não mostrar distância exata do alvo ao jogador.

Estados da caminhada: WAITING → CLUE → READY; falha WAITING → nova tentativa. O encontro passa por READY → SEARCHING → SOLVED → CLAIMED. Eventos com UUID, transação atômica no resgate. Lote de passos pode cruzar múltiplos limiares: processar com limite por lote e persistir restante; agrupar alertas. Cooldown inicial 30 min entre alertas, configurável; pistas ficam no diário. Sem perda por ausência, sem prazo urgente.

## Sensor
TYPE_STEP_COUNTER quando disponível; ACTIVITY_RECOGNITION a partir API 29. Leituras cumulativas desde reboot enquanto sensor ativo; primeira leitura baseline, delta não negativo; tratar reset, reboot, permissão revogada e processos interrompidos. Não prometer contar quando serviço/sensor não ativo. Como alternativa, o jogador pode iniciar uma expedição manual pelo minijogo quente/frio, sem adicionar passos ao contador; no máximo um novo encontro é iniciado a cada 24 horas, e o progresso persiste para retomada. Não armazenar rota. Tela desligada: notificação sujeita a permissão e sistema; vibração respeita preferências e DND. Sem acordar tela automaticamente.

Alertas de exploração: a permissão de notificações é solicitada separadamente quando o jogador habilita os alertas. Com a tela apagada, pistas e descobertas prontas geram uma notificação local; com a tela ativa, a descoberta pode aparecer como reação no overlay ativo. Negar notificações não bloqueia sensor, cuidado ou exploração; os eventos continuam registrados no estado local.

## Loot (condicional ao sucesso)
Comum 55%, incomum 25%, raro 14%, épico 5%, lendário 0,9%, mítico 0,1%. No protótipo da F4, os 55% comuns são madeira 35%, pedra 12% e terra 8%; sementes ocupam os 25% incomuns. Minério 14%, cristal 5%, relíquia 0,9% e ovo mítico 0,1% completam a tabela. Itens futuros incluem alimentos, receitas e artefatos. Raridade não implica dinheiro. Talentos alteram categoria sem quebrar distribuição. Valores são balanceamento inicial.

## Segurança
Não indicar ruas, terrenos privados, direção real ou encontros com desconhecidos. A pista é ficcional e pode ser resolvida sentado. Sem interação ao dirigir; não alegar detecção infalível, usar pausa manual e não exigir resposta imediata. GPS futuro somente mediante avaliação de privacidade e pontos seguros; não usar em modo infantil.

## Aceite
Com RNG fixo, alvo 1000: uma pista em 800, READY em 1000, resgate único após reinício. Sem alerta duplicado; permissão negada mantém jogo; lote atravessando alvos não perde progresso; reset não cria passos fictícios.
