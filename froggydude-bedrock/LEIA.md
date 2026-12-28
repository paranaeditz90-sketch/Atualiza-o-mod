# FroggyDude pro Minecraft Bedrock (port do nosso mod)

Mesma fonte do Java: o corpo, as 53 animações, as 32 skins e a voz saem de `../froggydude-mod` pelo `tools/build.py`. O
cérebro (`src/bp/scripts`) é escrito pro Bedrock com os mesmos tempos, alcances e danos do Java. Nada do JavaBE nem do port
dos outros.

```bash
python3 tools/build.py                      # build/FroggyDude-Bedrock-<versão>.mcaddon (a voz vem de voz-privada, fora do Git)
BDS=<servidor oficial> bash tools/teste/roda.sh golpes 44   # testa sem tela, com um jogador falso (cenas: golpes, fase2, parede)
```

Precisa do Minecraft Bedrock **1.26.10** ou mais novo (API `@minecraft/server` 2.6.0). Não precisa de experimento ligado.

## Medido no servidor oficial
- A velocidade no chão é a mesma conta do Java: `2,15 x atributo²` blocos por tick.
- Um dano a cada 10 ticks, no máximo: os 24 socos de 0,2 da marreta viram 12 de 0,4.
- Sem a navegação na cena (`froggydude:cena`), senão ele termina o caminho antigo deslizando no meio do golpe.
- Trocar a velocidade no ar apaga a gravidade: no pulo do céu quem conta a queda é o cérebro.

## Partes
1. **O sapo (0.1.0, feita, falta o LM olhar no celular):** anda, vê, caça de quatro, escala, 7 golpes (mordida, chicote, puxão,
   a língua que ergue, bote baixo, bote alto, pulo do céu), marreta e comer vivo com o jogador deitado e a câmera no chão,
   fase 2 (contorção, grito, 30 s de raiva, cansaço), banquete e mortal, bichos quando tem fome, falas na ordem, sangue, skins.
2. **O horror:** arrancar o braço, golpe final, cabeça, ragdoll, renascer com a língua, raiva 2, raiva do céu.
3. **O jogo:** entrada com o uivo, manhunt (speedrun e sobrevivência), emboscada, sustos, tocaia, faro, pôr e quebrar bloco,
   portas, invasão, opções (gore, IA) num menu.
4. **O resto:** o cérebro que aprende, armas de outros mods, anti-trapaça.

Não dá igual no Bedrock: o borrão da câmera, a tela anti-port do jar e o Lookout3D (o mod dele é só do Java).
