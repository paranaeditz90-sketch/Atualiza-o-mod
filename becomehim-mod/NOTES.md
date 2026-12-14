# Become HIM... — notas

Mod **público** do LM: o jogador vira o FroggyDude (com a própria skin). Minecraft 1.20.1, Forge 47.4.10,
precisa do **GeckoLib 4.4.9**. Nasceu da cópia do BecomeLM 0.3.9 (17/11/2026), com nome, pacote (`com.becomehim`),
ID (`becomehim`), canal de rede e chaves próprios: dá pra ter os dois mods instalados juntos.

Licença: todos os direitos reservados. Modificar ou republicar só com permissão do autor (pedir no TikTok @XLMzola).
Sem sons do FroggyDude: só sons do próprio Minecraft.

A diferença pro BecomeLM: no lugar da mordida que segura e sacode (o LM é um cachorro), a **língua do FroggyDude**.
O resto (galope, em pé, fase 2, pulo alto, pulo do céu, marreta, monte, finalização, nado, lava, parede, câmeras) é
o mesmo do BecomeLM 0.3.9 (ver `../becomelm-mod/NOTES.md`).

## v0.7.4 — marreta só em bicho, sem bote e 4x mais resistente (ainda não testada no jogo)

Rede a mesma da 0.7.0 ("7").
- **Marreta só com bicho na mira**: em qualquer jeito (em pé, de 4, fase 2), bater com um bicho/jogador no alcance
  (~3,2 blocos) começa a martelada (golpe HAMMER do servidor, máx 4 por segundo). Sem bicho na mira, bater é o soco
  normal do jogo, sem animação de marreta (a martelada no ar, `LmPunch` no `LmAnims`, saiu).
- **Deitado de barriga pra cima, pés pro jogador**: `LmKnock.knockBackFeet` (cabeça pro lado oposto). Bicho de 4 patas
  continua caindo de lado.
- **A mão no peito**: na marreta o corpo inteiro do jogador fica perto dos pés do bicho deitado (até um pouco antes),
  na distância em que o punho do sky_smash (~1,3 bloco na frente) cai no peito; antes ele sentava no quadril e o soco
  caía na cara. `LmActsClient.hammerSeat` = altura do bicho x 0,62 - 1,3 (zumbi: ~0,1 bloco antes dos pés). O
  esmagamento do pulo do céu (com a mordida no fim) continua no quadril.
- **Sem o bote**: o galope (e a fase 2) não se joga mais no bicho. Com a língua ligada na roda, bicho mais longe (até
  8 blocos) é pego pela língua em qualquer jeito, se não estiver no meio da marreta. O mergulho do teto (roda) continua.
- **4x mais resistente**: transformado, recebe só 1/4 do dano depois da armadura (`LmServerEvents.onDamage`,
  `LivingDamageEvent`), sem efeito de poção; os corações são os normais. O /kill e o vazio continuam matando.
  Zumbi no normal (3 de dano): de ~7 para ~27 golpes; espada de diamante (7): de 3 para 12 golpes, sem armadura.

## v0.7.3 — correções do teste da 0.7.2 (ainda não testada no jogo)

Rede a mesma da 0.7.0 ("7").
- **Pose travada depois de morrer**: ao renascer o jogador novo fica com o mesmo id (o mesmo controle de animação do
  GeckoLib), mas o relógio dele (`tickCount`) volta pro zero. Em `LmModel.handleAnimations` o tempo da animação ficava
  negativo e o corpo travava na pose crua até alcançar o tempo do corpo morto. Agora, se o tempo anda pra trás, o
  relógio continua de onde parou (vale também pra trocar de mundo). Renascer também zera a marreta, o pulo carregado
  e a passada (`LmClientEvents.onRespawn`).
- **Agachar correndo de 4**: não trava mais no "baixinho" (crouch_idle) enquanto segura; segue o galope, mais devagar
  (o agachar do jogo já freia o passo e a passada acompanha). Parado segurando agachar continua o baixinho.
- O pulo alto só carrega **parado** (em pé ou de 4): andando agachado não toca mais o som/poeira de "pronto".

## v0.7.2 — língua liga/desliga e martelada correndo (ainda não testada no jogo)

Rede a mesma da 0.7.0 ("7").
- **Ataques de língua liga/desliga**: botão "Língua: ligada/desligada" no quadro da roda, embaixo da câmera; fica
  salvo em `config/becomehim-client.toml` (`attacks.tongue`, `LmClientConfig`). Desligada, bater não lança a língua
  sozinho: em pé, o bicho longe vira a martelada no ar; no galope, o bicho perto vira bote. Os golpes de língua da roda
  (chicote e puxão) continuam, porque são escolhidos na mão.
- **Correndo, o ataque é sempre a martelada** (qualquer jeito): sem língua nem bote. Em pé com um bicho no alcance,
  derruba e martela como antes; senão, a martelada no ar (`LmPunch`) com o soco do vanilla, no limite de 4 por segundo.
  "Correndo" = sprint agora ou até 10 ticks atrás (o soco do vanilla tira o sprint, então continua martelando).
  Os outros jogadores veem a martelada pelo sprint de quem bate. Prévia: previa-0.7.2-correndo.mp4.

## v0.7.1 — correções do 1º teste e a roda com a skin (ainda não testada no jogo)

Rede a mesma da 0.7.0 ("7").
- **Agachar** em pé **andando**: **igual jogador** (o tronco inclina ~29° no quadril, a cabeça olha reto, os joelhos
  dobram um pouco): `sneak_walk` = o `walk` com a mesma inclinação. Saiu o agachar "de jogador" por cima da animação,
  que estava com o sinal trocado (o tronco ia pra trás). A pose de flexão do FroggyDude não foi usada: o LM não quer.
- **Preparo do pulo alto** (Em pé, **parado** segurando o agachar): toca o começo do pulo (`sky_prep` = `sky_drop`
  de 0 a 0,7 s) e **trava** naquela pose até apertar pular; soltar o agachar cancela. 0,7 s = os 14 ticks da carga,
  então a poeirinha sai quando ele trava. Pulando, o `sky_air` continua dali (agora cortado no 0,7 s, não no 0,4 s),
  sem voltar a pose. Pose escolhida pelo LM no print da prévia. No galope o agachar continua o de carregar o pulo
  alto, com as mãos no chão.
- **Bater em pé** (Em pé e Fase 2, batendo no ar ou num bicho sem o golpe da marreta): sai a **martelada** do emote
  (`sky_smash`) e ela **continua direto** enquanto tu bate, sem travar entre um golpe e outro (`LmPunch`). Parou de
  bater, ainda martela 0,6 s e termina o golpe do meio antes de voltar. No máximo 4 golpes por segundo na tela, por
  mais que clique (o ritmo que o LM escolheu na prévia).
- **Limite contra auto click**: transformado, o soco normal bate no máximo 4 vezes por segundo (1 a cada 5 ticks, no
  servidor: `LmAttacks.meleeTooFast`); o clique a mais só anima. Assim o auto click não mata na hora nem sorteia a
  finalização a cada clique. A marreta de verdade já tinha o ritmo dela (do servidor), o clique não acelera. Saiu o soco "de jogador", que batia pra trás. A marreta de verdade (bicho perto, derruba e
  martela enquanto segura) continua como era, no tempo do servidor. No galope o ataque não mudou.
- **Roda com a skin de quem joga**: os ícones são montados no jogo a partir de um mapa pronto
  (`textures/gui/wheel_map/`, ver `tools/fotos_roda.py`) e da skin do jogador (`LmSkinAlpha.pixels`). Sem conseguir
  ler a skin (baixando, skin antiga 64x32), usa o ícone fixo e tenta de novo em 5 s.

## v0.7.0 — as animações do emote e a roda nova (ainda não testada no jogo)

Rede "7".
- **Animações atualizadas** com as do FroggyDude 0.7.101 (as do emote do Essential): o galope de 4 (`run`), a fase 2
  (`contort`, `contort_hold`, `run_frenzy`), a **marreta** (`sky_smash` = o `smash` do emote remontado no tempo daqui:
  2 golpes em 0,5 s, impacto aos 0,10 e 0,35 s; o relógio do golpe não mudou) e o **pulo do céu** (`sky_air` = o
  `sky_drop` novo cortado no 0,4 s em que ele sai do chão; na 0.7.1 passou pro 0,7 s, depois do preparo). O `sky_air`/`sky_drop` congelados (tools/frozen) não são
  mais usados. Refazer: `python3 tools/make_anims.py`.
- **Gestos novos na roda**: uivar (`intro`, 4,2 s), glitch (`rage2`, 1,6 s), raiva do céu (`sky_tip` e o loop
  `sky_rise`; liga/desliga, para ao atacar; quem sobe é o desenho) e mortal (`backflip`: o mortal do emote começando em
  pé). Sem som (os sons do FroggyDude não vão no Git); o estalo continua só no pescoço e na raiva.
- **A roda**: os gomos agora são "prints" do movimento (ícones 96x96 tirados das próprias animações, com a skin do
  FroggyDude: `python3 tools/fotos_roda.py`). O anel de fora tem duas abas (Golpes, que ficam armados, e Gestos, que
  saem na hora). O nome e o que cada um faz aparecem num quadro do lado (mouse em cima ou dedo segurando); escolhe ao
  soltar (arrastar pra fora desiste). As 5 câmeras viraram um botão só, que troca a cada toque.

## v0.6.1 — o ícone

Rede a mesma da 0.6.0 ("6").
- **Ícone novo** na lista de mods (e o `icon.png` pra página do mod), da ideia do LM (a versão do ChatGPT: o jogador
  virando o FroggyDude): uma cabeça só, rachada no meio, metade Herobrine (olho branco) e metade FroggyDude (a cara de
  verdade dele: coroa, bochecha, olho, lágrima, boca), a rachadura verde brilhando e a pele do Herobrine já esverdeando
  perto do corte; "BECOME HIM..." em letra de pixel. Pixel art de grade única, 512x512; lê até em 64 px. Refazer:
  `python3 tools/icone.py`.
- A licença na lista de mods saía com os acentos quebrados ("sÃ³", "permissÃ£o": o Gradle lê o gradle.properties sem
  UTF-8): agora em inglês, sem acento, igual à descrição.

## v0.6.0 — voar longe na explosão

Rede "6".
- Transformado, levou uma **explosão** (creeper, TNT, cama no Nether, cristal...) ou o **grito do warden**: voa pra
  longe dela dando **cambalhota pra trás**, cai de costas e levanta (o "flung" do mod da IA, o boom do warden do Grox).
  Enquanto voa e levanta não dá pra andar; sem dano de queda. Se estava no meio de um golpe, larga (quem estava preso
  levanta). Testado: TNT a 2 blocos jogou uns 5 blocos pra trás e 2,5 pra cima.

## v0.5.2 — correções da 2ª revisão

Rede a mesma ("5"). A 2ª revisão do código (no que entrou depois do 1º pente fino) achou, eu conferi e corrigi:
- **Cabeça, o mais sério**: deitada, a vítima conseguia USAR ITEM (levantar escudo e sobreviver ao arranque, comer maçã
  dourada, beber poção). Agora, presa, só o golpe/tiro em quem está em cima conta; o resto não faz nada.
- **Cabeça**: "atire nele" saía com 1 soco pra quem segurava arco/tridente; e um "tiro" valia até com arco sem flecha ou
  besta descarregada. Agora é por pontos (precisa de 6): tiro de verdade 6 (arco com flecha, besta carregada, arma de
  fogo), golpe de arma 3, soco 2 = 1 tiro / 2 golpes / 3 socos, e o aviso mostra o que falta pelo que ela tem na mão
  AGORA. Testado: mão vazia pede "3x", depois de 1 soco "2x"; espada solta com 2 golpes; sem se soltar, morre.
- **Cabeça**: a espera de 30 s começava mesmo quando o servidor recusava (PvP desligado, alguém já pegou), e tu
  escorregava 1 s pra cima da pessoa à toa. Agora só conta se começou de verdade.
- **Cabeça**: virar Humano/transformar/ser derrubado no meio não parava a cena (ela morria do mesmo jeito). Agora para.
- **Cabeça**: sair do jogo no meio deixava a câmera da vítima presa em 3ª pessoa. Agora volta.
- **Chicote/puxão**: dava pra puxar alguém que outro FroggyDude estava segurando/arrancando a cabeça (quebrava a cena
  dele). Agora não.
- Limpeza: código morto tirado, um comentário fora do lugar (o "Cansado" estava em cima da cabeça), uma soltura dobrada.

## v0.5.1 — o toco no ombro e o acabamento pra lançar

Rede a mesma da 0.5.0 ("5").
- **Toco no ombro**: quem perdeu o braço agora mostra o toco vermelho com a ponta do osso no ombro, no corpo de jogador
  e no boneco do FroggyDude (antes o braço só sumia). Testado com 2 jogadores.
- O aviso da cabeça ("SE SOLTA!") agora sai no idioma do jogo (em inglês pra quem joga em inglês).
- **README.md** novo (inglês e português): controles, avisos e a licença (modificar/republicar só com permissão, TikTok
  @XLMzola). A descrição do mod agora é em inglês e português.

## v0.5.0 — cansado, arrancar a cabeça, chicote e puxão da língua

Rede "5". Quatro gomos novos (a roda agora tem 9 ações):
- **Cansado**: curvado, ofegando (o "tired" do mod da IA). Andando, anda normal e volta a ofegar quando para. Acaba
  quando tu ataca, escolhe de novo, ou em 1 min.
- **Arrancar a cabeça** (gomo armado; sai no próximo ataque em alguém a até 3,2 blocos; 30 s de espera entre um uso e
  outro, tu escolheu): derruba de costas, monta, olha, crava a boca na cabeça e chacoalha durante o rugido (4,2 s, a
  cutscene do mod da IA 0.7.41).
  - **Jogador** se defende: aparece em cima da barra, em vermelho, "SE SOLTA! atire nele / bata nele 2x com a arma /
    soque ele 3x" e o tempo que falta, e a câmera dele vai pra 3ª pessoa durante a cena (volta sozinha). Deitado, cada
    clique de atacar conta como golpe em ti (de dentro do teu corpo o golpe do jogo não acertava); usar arco/besta/arma
    de fogo conta como tiro. Conseguiu: tu voa pra trás (com tiro voa mais) e ele levanta. Não conseguiu: tu arranca a
    cabeça e ele morre (e vira o monte).
  - **Bicho** não se defende: arranca e morre.
  - Testado: zumbi morre em 4,2 s; jogador com espada que acertou 2x (por comando) te jogou pra trás e ficou vivo. O
    clique da vítima não deu pra testar aqui (o 2º jogador do teste não recebe teclado/mouse): confere com um amigo.
- **Chicote da língua** (armado, até 8 blocos): estala no bicho, tira 2 corações e joga ele pra longe. Testado: zumbi
  foi de 6,5 pra 12,5 blocos.
- **Puxar com a língua** (armado, até 8 blocos): gruda e puxa ele pra perto. Testado: zumbi veio de 6,5 pra 3 blocos.

## v0.4.1 — correções do pente fino (revisão do código)

Rede a mesma da 0.4.0 ("4"). O que mudou (a revisão achou, eu conferi no código e corrigi):
- **Lava**: andar em cima da lava sem queimar valia pra QUALQUER jogador com o mod, até no modo Humano (bug desde o
  BecomeLM 0.3.9). Agora só transformado. Testado: Humano afunda e pega fogo; no galope anda em cima sem fogo.
- **Teto**: o mergulho não achava o bicho se o teto fosse alto ou se tu olhasse reto pra baixo (só caía). Agora procura
  em 3D pra onde tu olha. Testado: teto a 3,2 blocos, olhando reto pra baixo, derrubou o zumbi.
- **Braço**: quem viu alguém sem braço e não estava perto quando ele renasceu continuava vendo ele sem braço. E sair do
  End pelo portal devolvia o braço sem morrer. Os dois corrigidos (não deu pra testar sozinho: precisa de 2 jogadores).
- **Comer vivo**: o bicho do golpe armado podia "sobrar" e ser comido num monte depois, sem nada a ver; outro jogador
  podia pegar o mesmo bicho; e ele seguia mordendo o bicho mesmo longe. Corrigidos.
- **Sair do jogo no meio de um golpe** (arrancando o braço, martelando, comendo vivo, montado): quem estava preso ficava
  até 1 min caído. Agora solta na hora.
- **Raiva**: clicar 2 vezes rápido pra sair dela às vezes começava outra raiva. Corrigido.
- **Roubar arma**: picareta/pá de mod que bate forte contava como arma, e "gunpowder" (pólvora) também (tinha "gun" no
  nome). Agora só nome de arma inteiro e ferramenta não conta.

## v0.4.0 — roubar e comer a arma

Rede "4".

O que testar (gomo novo na roda, "Roubar a arma", embaixo à direita):
- Tocar no gomo **arma** o golpe; o próximo ataque em quem estiver com uma **arma na mão** (espada, machado, arco,
  besta, tridente ou arma de mod: TaCZ, Avaritia...; tu escolheu "só armas") puxa ela com a **língua** (até 8 blocos). A arma **some** da mão da pessoa (ou
  do bicho) e ele **come**: sacode a cabeça com ela atravessada na boca, ela vai entrando aos poucos, com farelo cinza
  e barulho de mastigar, e engole olhando pra cima (o "glup", o arroto). Igual ao mod da IA (Grox 1:24).
- Sem arma na mão: aparece "Ele não tem arma na mão" e o golpe continua armado.
- Testado no jogo: zumbi com espada de ferro ficou de mão vazia.
- A roda agora tem 5 ações: estalar o pescoço (em cima), arrancar o braço, roubar a arma, teto e raiva.

## v0.3.0 — arrancar o braço (e comer vivo na flexão) e o teto

Rede "3".

O que testar (gomo novo na roda, "Arrancar o braço", à direita embaixo):
- Tocar no gomo **arma** o golpe (aparece o aviso em cima da barra; tocar de novo desarma). Ele sai no **próximo
  ataque** em alguém a até 3,2 blocos. Ninguém perto: continua armado.
- **Em jogador** (que não esteja no criativo e ainda tenha o braço): derruba de costas, crava os dentes no ombro (0,4 s),
  ARRANCA o braço esquerdo (1,1 s, jato de sangue) e come ele (4,5 s, o braço atravessado na boca, com a skin e a manga
  de quem perdeu, encurtando a cada mordida). Comer enche a fome (3 mordidas de 1 coxinha). Igual ao mod da IA (tu
  escolheu): quem perde o braço fica com 3 corações a menos, sem a mão secundária e sangrando pelo ombro (para em 3
  corações); o braço só volta quando ele morre. O braço some do corpo de jogador, da 1ª pessoa e do boneco do FroggyDude.
- **Em bicho** (tu: "mobs come normal, deitado, com a flexão"): derruba e deita em cima dele na flexão do monte, comendo
  ele VIVO (cada mordida de verdade tira 1 coração e enche a fome). Morreu: vira o monte de pedaços embaixo de ti e tu
  segue comendo. Andar levanta, pular sai no mortal, igual ao monte.
- Testado no jogo com 2 jogadores (vida máxima da vítima 20 -> 14) e num zumbi (20 -> 7 em ~5 s).
- **Teto** (gomo novo, embaixo na roda): sobe e gruda de cabeça pra baixo no teto que estiver em cima da cabeça (até 4
  blocos; sem teto aparece o aviso). Fica parado lá (a tocaia do canto do teto do mod da IA). **Atacar** = se joga em
  cima do bicho da mira (até 9 blocos), derruba e dá o dano do bote. **Pular ou agachar** = solta. Sozinho, solta em
  1 min. Testado: 8 s pendurado sem o servidor chutar por "voar", mergulho num zumbi (20 -> 13).
- A roda agora tem 4 gomos de ação: estalar o pescoço (em cima), arrancar o braço (direita), teto (embaixo) e raiva
  (esquerda).
- Ainda sem o toco vermelho no ombro de quem perdeu o braço (no mod da IA tem): fica pra depois se tu quiser.

## v0.2.0 — a roda de ações (estalar o pescoço e a raiva "()")

Rede "2". O mesmo da roda do BecomeLM 0.4.0: a roda ganhou o anel de fora com as ações; **estalar o pescoço** (gomo
de cima) e a **raiva "()"** (gomo de baixo: agachado fundo, braços abertos, boca aberta; andando avança curvado;
atacar, escolher de novo ou 30 s acaba). Testado no jogo.

## v0.1.0 — a língua do FroggyDude

O que testar:
- **Lançar a língua**: galopando, atacar um bicho bem perto (onde o BecomeLM mordia; mais longe continua o bote); em
  pé, atacar um bicho de 3,2 a 8 blocos (mais perto continua a marreta). A língua sai (0,3 s), enrola no peito dele
  (a volta em pentágono da réplica v8 que o LM aprovou pro mod da IA) e **ergue até 4 blocos** na tua frente, a 2,4
  blocos (até 1,0 s). Ele fica pendurado balançando de leve e vai junto pra onde tu anda e olha (andando devagar).
- **Atacar de novo**: puxa pra boca (0,4 s) e **morde** (4 corações, a mordida do mod da IA; come se sangrar) e solta
  na tua frente. Testado: zumbi de 40 de vida foi pra 30 (língua 1 + mordida 4 corações, menos a armadura).
- **Pular**: o **arremesso** (réplica v3): pega impulso pro outro lado, chicoteia girando o tronco e solta; ele voa
  rodando uns 40 blocos pro lado sem parede, árvore nem teto (sem lado livre, só larga). Testado: 39 blocos, pico 8.
- Sem fazer nada, solta sozinho em 10 s. Shift não solta quem está preso.
- A cabeça olha pra quem está pendurado (até 50° pra cima). Na 1ª gravação ela olhava pra baixo (sinal trocado):
  consertado e conferido no jogo.
- **1ª pessoa**: a língua sai de baixo da tela (fina, pra não tampar a vista).
- Quem é pego (jogador) fica preso no gancho, em pé, sem andar; no voo a câmera tomba de um lado pro outro.

Falta testar (precisa de 2 jogadores): ser pego sendo jogador, ver a língua de outro jogador.
Ainda não tem: os gomos de ação na roda (próximo passo, pedido do LM) nem o resto das animações do mod da IA.

Animações: `tools/make_anims.py` corta da `tongue_capture`/`tongue_throw` do mod da IA as `tongue_cap_start`,
`tongue_cap_hold` (loop do balanço), `tongue_cap_walk`, `tongue_cap_pull` e `tongue_throw_end`. O `sky_air`,
`sky_drop`, `finisher` e `finisher_r` ficam congelados em `tools/frozen/` (os do BecomeLM 0.3.9 testados): o
`sky_drop` do mod da IA ganhou a ameaça no começo e o corte de 0,38 s do `sky_air` passou a pegar a ameaça.
