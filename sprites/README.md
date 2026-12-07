# Sprites do PocketLife

Esta pasta é a fonte dos sprites usados pelo aplicativo Android. O Gradle a inclui como `assets` sem duplicar as imagens.

- `nascimento/birth_00.png` é o ovo parado, aparece antes de iniciar a eclosão e também é a arte do ícone do aplicativo.
- `nascimento/birth_01.png` a `birth_09.png` compõem a animação de nascimento, em ordem numérica.
- `ocioso/pet_00.png` a `pet_09.png` formam o ciclo contínuo do filhote ocioso.
- `caminhando/walk_00.png` a `walk_03.png` formam o ciclo de caminhada, mostrado enquanto o sensor registra novos passos.
- `piscando/blink_00.png` a `blink_09.png` formam a sequência periódica de piscada enquanto o filhote está ocioso, tanto na tela quanto no overlay.
- `arrastar/pickup_00.png` a `pickup_04.png`, `drag_00.png` a `drag_03.png` e `release_00.png` a `release_02.png` formam a interação de pegar, arrastar e soltar no overlay. Os quadros de arraste são espelhados quando o gesto segue para a esquerda.
- `onomatopeias/` contém adesivos transparentes para expressões e reações. O app usa surpresa e brilho no nascimento, corações ao alimentar e movimento ao brincar.

Os PNGs atuais têm 100×100 px em RGBA. Mantenha a numeração com dois dígitos e a transparência ao adicionar ou substituir quadros.
