# FroggyDude pro Minecraft Bedrock (port do nosso mod)

Mesma fonte do Java: o corpo, as 53 animações, as 32 skins e a voz saem de `../froggydude-mod` pelo `tools/build.py`. O
cérebro (`src/bp/scripts`) é escrito pro Bedrock com os mesmos tempos, alcances e danos do Java. Nada do JavaBE nem do port
dos outros.

```bash
python3 tools/build.py                      # build/FroggyDude-Bedrock-<versão>.mcaddon (a voz vem de voz-privada, fora do Git)
BDS=<servidor oficial> bash tools/teste/roda.sh golpes 60   # sem tela, com um jogador falso (cenas: golpes, fase2, parede, camera, final,
                                                            # arvore, pausa, raio,
                                                            # bugs1-3, salva1 e 2, salva3 e 4, velho, longe, portas, agua, barco, regras, limite, adapta,
                                                            # renasce, renasce2, ia, ia2, ia3, real, real2, veloc, config,
                                                            # braco, braco2, entrada, sangue, luz, cabeca, mole, fimraiva, custo, golpes10,
                                                            # fuga, fuga2, fuga3, amarelos, bagunca,
                                                            # raivaceu, raivaceu2, raivaceu3, raiva2, raiva2b, raiva2c, acertos, salva5 e 6,
                                                            # faro, olhos, visao, ouvido, palpite, reflexo, longe2; VIRGEM=1 = mundo que nunca teve ele;
                                                            # TROCA=<sed> = muda uma conta nos scripts da rodada: a própria cena diz qual, na 2ª linha)
python3 tools/teste/renasce.py              # depois da cena renasce: a física dos pedaços, tick a tick
node tools/teste/telas.mjs                  # clica nas telas de configuração com um jogo de mentira
node tools/teste/tela.mjs                   # o sangue na tela: todo código mandado existe no ui/hud_screen.json? some sozinho?
node tools/teste/mole.mjs                   # o corpo mole: 260 tombos, nada afunda nem estica, e ele sossega
node tools/teste/tremida.mjs                # quanto a câmera de quem apanha mexe: a marreta não pode passar das mordidas
python3 tools/icones.py                     # só quando mudar um desenho das telas (precisa do Pillow)
BDS=<servidor oficial> bash tools/teste/leitor.sh           # o jogo lê as animações? as 48 poses trocam? a conta da fita bate?
python3 tools/teste/relogio.py                              # compara cada pose com a do Java, tick a tick
python3 tools/teste/nomes.py                                # todo som, fala, pose e texto pedido existe? e o que nunca toca?
python3 tools/teste/boca.py                                 # golpe final: o pedaço arrancado está mesmo na boca dele?
THREE=<pasta do three> node tools/ver/ver.js <roteiro> <saida>   # desenha o pacote fora do jogo (prévia, não é o jogo)
```

**Toda versão nova:** subir o último número em `src/versao.json` (0.1.5 = V5). O V sai sozinho no nome e na descrição do pacote (pedido do
LM: o jogo guarda todas as versões instaladas e elas apareciam iguais na lista).

Precisa do Minecraft Bedrock **1.26.10** ou mais novo (API `@minecraft/server` 2.6.0). Não precisa de experimento ligado.

## Medido no servidor oficial
- A velocidade no chão é a mesma conta do Java: `2,15 x atributo²` blocos por tick.
- Um dano a cada 10 ticks, no máximo: os 24 socos de 0,2 da marreta viram 12 de 0,4.
- Sem a navegação na cena (`froggydude:cena`), senão ele termina o caminho antigo deslizando no meio do golpe.
- Trocar a velocidade no ar apaga a gravidade: no pulo do céu quem conta a queda é o cérebro.

- **Uma animação inválida derruba o arquivo inteiro** (0.1.0: `"bones": {}` numa só, e ele andava duro, sem cena nenhuma). O
  validador da Microsoft não pega isso; o `leitor.sh` pega. Rodar antes de mandar qualquer versão.
- A câmera da cena não tem a sacudida de dano do Java (até 14 graus pra baixo a cada pancada de frente): o `presa.js` faz a
  conta. Medido na gravação do Java: descansa em 31, cai pra ~15 no soco e volta em 5 ticks.
- `getTopmostBlock` **pula as folhas**: debaixo de uma árvore ele responde "o mais alto é o chão" (o bug do pulo do céu embaixo
  da árvore, achado pelo LM). "Tem céu" é a luz do céu na máxima, a conta do Java (`ceu()`). **Mas aqui a luz do céu muda com a hora e a
  chuva** (15 de dia, 4 de noite, 12 chovendo; no Java não): do 0.1.2 ao 0.1.7 ele nunca dava o pulo do céu de noite nem na chuva. A máxima
  é a que está lá no alto naquela hora (cena `luz`).
- `faceLocation` do raio volta só a fração: no topo de um bloco cheio vem 0, não 1. Usar `bateu()` (a vítima ia pra dentro do chão).
- O andar do jogo leva uns 12 ticks pra pegar velocidade depois de cada golpe; o Java leva 4. Com o caminho limpo quem leva ele é o
  cérebro, em linha reta (`correReto`). Do empurrão no chão só rende 69% (pedindo 0,435 saía 0,30), e o andar do jogo soma por cima: um
  ganho acerta o passo pelo que ele andou de verdade. Alcançar quem foge de lado: 83 ticks no 0.1.3, 55 agora.
- Nenhuma entidade pode usar a skin de um jogador. No golpe final o braço e a cabeça na boca dele são os **ossos do próprio
  jogador**, levados até lá pela conta do `tools/golpe_final.py` (erro médio de 3 milésimos de bloco contra a conta do Java).
- O corpo do jogador atrasa até 50 graus atrás da cabeça: as poses da vítima somam `q.target_y_rotation` (`vira_junto`).
- Longe dos jogadores o Bedrock congela os mobs: com o jogador a 400 blocos ele andava 0. `main.js` mantém 3x3 chunks em volta dele
  rodando (`tickingAreaManager`), como o FroggyKeeper do Java.
- Um por mundo: o id do sapo de agora fica guardado no mundo; um velho que carrega com o mapa some (antes ele apagava o novo).
- **No `beforeEvents.entityHurt` a vida já vem com o dano descontado** (500 de vida e golpe de 900: lê -400). A vida de antes é ela + `ev.damage`.
  Descontar de novo fez o golpe final começar com o dobro da vida no 0.1.2 e no 0.1.3 (mordida de 8 em quem tinha 16). Cena `limite`.
- Dentro de um `beforeEvents` o jogo não deixa tocar som nem guardar nada: usar `system.run` (o escudo da fase 2 era mudo por isso).
- Nome de som errado não dá erro, some calado: conferir na lista da Mojang (bedrock-samples, `sound_definitions.json`).
- **Os pedaços do renascer** são entidades paradas no lugar da cabeça: o lugar e o giro (quatérnio) vão em propriedades a cada tick, e o
  molang do cliente anda de um valor pro outro em 1/20 s (`tools/pecas.py`). Assim não depende de como o jogo alisa entidade teleportada.
  O `leitor.sh` faz o motor do jogo rodar essas contas e compara com uma versão à parte.
- **Defeito do Java achado aqui** (consertado lá também, na 0.7.119, em `Piece.contact`): a quina de um pedaço perto da emenda de dois blocos é empurrada pra
  dentro do vizinho, e 1 em cada 5 pedaços afunda uns 0,2 bloco no chão. Aqui só vale face que dá pro vazio: 0 em 6000.
- **Pose no jogador não para por tempo:** na `stopExpression` do `playAnimation`, o `q.anim_time` é o relógio de outra animação dele, e conta
  desde que a pessoa entrou em 3ª pessoa (vídeo do LM de 29/12: trocou a visão aos 6,6 s, o corpo levantou aos 22,6 s, a condição era
  "> 16"). Usar `posa()` (presa.js), que só acaba com outra pose ou com o `desfaz()`. O `nomes.py` reprova a volta disso.
- **`q.is_local_player` responde 0 em 3ª pessoa** com a câmera livre: pra esconder algo só de uma pessoa, usar o `players` do `playAnimation`.
- **`is_summonable: false` proíbe o script também** (`spawnEntity`), não só o `/summon`: gancho, pedaço e corda têm que ficar liberados.
- **O braço na boca dele** é o osso da própria vítima (com a skin dela) só enquanto ela está presa. Quando ele larga, quem aparece é um braço
  genérico encharcado de sangue: nenhum bicho do Bedrock usa a skin de um jogador. A troca cai no mesmo tick em que a câmera volta pra pessoa.
- **O toco no ombro** é um item trancado na mão esquerda (`froggydude:toco`), com um modelo cujo osso se chama `body`: o jogo gruda ele no
  tronco do jogador, como faz com o élitro. De quebra ocupa a mão, como no Java (sem escudo e sem totem). Na morte ele tem que ter
  `keepOnDeath`, senão cai no chão; sai no renascimento.
- **A vida máxima do jogador não muda por script:** a vida é segurada em 14 a cada tick e no `beforeEvents.entityHeal` (lá dentro ela já vem
  com a cura somada). O jogo cobra a fome da cura cancelada, então a comida é devolvida.
- **Tremida soma com tremida** (`camerashake add`): o pouso + o bote + o soco davam 1,4 de força. O `derruba` para a anterior antes.
- **Desenhar na tela do jogo:** script não consegue. Quem desenha é o `ui/hud_screen.json` (feito pelo `tools/tela.py`), que acende cada figura
  se o título na tela tiver o código dela. O título é só código de cor ("§a§3"): se o desenho falhar, ninguém vê nada. Só dá pra ver de
  verdade no celular: `/froggydude tela` mostra na hora.
- **A câmera de fora não atrapalha bater:** com as teclas presas e a câmera livre, o jogo ainda avisa o balanço do braço (`playerSwingStart`) e
  o acerto (`entityHitEntity`). Clicando rápido só o acerto vem: contar os dois. A flecha sabe quem atirou assim que nasce.
- **O golpe final andava 3 ticks atrás do som** até o 0.1.8: no Java essas poses seguem o relógio da cena (`externalClock`), sem esperar a
  mistura. As que são assim estão em `NA_HORA` (build.py).
- **Conta pesada custa caro no motor do jogo:** o corpo mole com os números do Java dava 8 ms por tick no servidor daqui (no celular, umas 3
  vezes isso). Com 2 passos de 3 voltas e sem criar lista à toa, 1,7 ms e o mesmo tombo (cena `custo`).
- **Dano com armadura:** no `beforeEvents.entityHurt` o `damage` já vem descontado da armadura e da poção, e pôr outro número no lugar vale como
  dano final (a absorção vem depois). Até 10 ticks depois de um golpe ele mostra só a diferença pro anterior: pôr o cheio conta em dobro.
- **Corações amarelos:** o jogo não diz quanta absorção sobrou; a conta é do `golpe.js` (senão o golpe final vinha antes da hora).
- **Cena `bagunca`:** cenas e interrupções sorteadas, em lugares sorteados, até o tempo acabar; acusa "RUIM" se sobra alguém preso, entidade no
  mundo ou ele parado colado na pessoa. Vários ao mesmo tempo: `NOME=x` dá um log pra cada. Ler com `grep -a`.
- **Escudo:** segurou = `applyDamage` devolve `false`, não tem evento nenhum e o escudo gasta. Golpe sem `damagingEntity` ele segura até pelas
  costas. Item criado com `spawnItem` em cima de alguém é pego na hora: segurar no `beforeEvents.entityItemPickup`.
- **`entityItemDrop.items` não aceita `for...of`** ("value is not iterable"); `forEach` e `map` sim. Não dispara com o que cai de quem morreu.
- **Mandar ele andar até um lugar:** o andar do jogo só vai atrás de bicho. Uma entidade invisível nossa (`froggydude:isca`) com a marca de alvo
  serve de guia, e ele dá a volta nos buracos sozinho.
- **Procurar pedaço de nome em `typeId` é armadilha:** "raft" está dentro de "minec*raft*:player". Usar `_raft`.
- **Telas:** o botão é cinza-claro (#c6c6c6) e fica verde no toque, então texto de botão vai sem código de cor (o §7 sumia). Cabem 2 linhas de
  uns 27 caracteres com ícone, e 172 pontos de altura sem rolar (cada botão tem 32). `label` só depois do último botão.
- Cada jogador pode ver uma coisa diferente da mesma entidade: `setPropertyOverrideForEntity`, `spawnParticle` do jogador e
  `playAnimation` com `players`. É assim que o nível de gore é de cada um.
- O jogador falso não abre tela, e `runCommand` de script passa por cima de permissão e trapaça: testar isso de verdade só no celular.
- Propriedade guardada (`setDynamicProperty`) é por pacote: o pacote de teste não enxerga a do nosso. E a IA fica salva no mundo de teste:
  toda cena começa pondo no Alto.
- `tenta()` engole erro: chamada nova de câmera, HUD ou trava entra também na cena `camera`, que chama sem ele.

- **Tirar o peso e a batida nos blocos de um mob:** grupo de componentes com `minecraft:physics` `has_gravity` e `has_collision` falsos
  (`froggydude:voa`); pra voltar, outro grupo com os dois verdadeiros (só tirar o primeiro não garante). Subindo ele vai por velocidade, o que
  falta até o lugar certo a cada tick; no mergulho, por teleporte (no Java também: `setSnap`).
- **No Java a disparada da raiva 2 e o cansaço não mudam a velocidade da caçada:** eles mexem no atributo, e o `chaseSpeed` divide por ele. Aqui
  também não (até o 0.1.11 o cansaço durava 10 s, deixava ele 40% mais lento e sem bater; lá são 3 s, na mesma velocidade e batendo).

- **Visão:** `getBlockFromRay` com `excludeTypes` deixa ver por vidro e grade (cena `visao`). Em chunk não carregado ele não acusa nada: conta como "vê".
- **Trocar de dimensão por script** (`teleport` com `dimension`) mantém a mesma entidade e o mesmo cérebro (cena `longe2`).
- **O jogador falso mexe em porta e baú sem disparar o `playerInteractWithBlock`**: esses dois barulhos só dá pra ver no celular.

## Partes
1. **O sapo (feita; o LM viu no celular: vivo, a marreta funciona).** Anda, vê, caça de quatro, escala, nada, abre e arromba porta,
   tira ela do barco, 7 golpes, marreta e comer vivo, fase 2, banquete e mortal, a resistência dele, falas na ordem, sangue, skins.
2. **O horror (começou):** o golpe final com a decapitação (`/froggydude golpefinal` testa na hora) e o **renascer com a língua**
   (`/froggydude renascer`, ou `explodir`): a 1ª morte nunca é a morte, depois 35% (75% explodido).
   **Arrancar o braço (0.1.7, `/froggydude braco` testa na hora):** 50% na língua que ergue e 35% na flexão. Ele crava no ombro, arranca,
   larga a pessoa e come parado por 4,5 s. Quem perdeu fica com 7 corações, sem a mão esquerda e sangrando (até 3 corações) até morrer;
   se ele for matar essa pessoa depois, a cena final começa direto no braço direito (`scripts/braco.js`).
   **A entrada (0.1.8, `/froggydude entrada` repete):** a primeira vez dele no mundo. Surge a 3,5-5 blocos na frente de quem joga, parado e
   olhando; aos 2,5 s a câmera corta pra trás dele e ele uiva pro céu (`scripts/entrada.js`). Mundo que já tinha ele antes da V8 não faz.
   **O sangue (0.1.8):** todo golpe que corta tira sangue de quem tem, cada bicho da sua cor; respinga e escorre na tela, que avermelha com
   1 coração ou menos (Médio pra cima); ele vai se sujando a cada soco e a boca fica da cor do que comeu; seca em minutos, a água e a chuva
   lavam (`scripts/sangue.js`, `scripts/tela.js`). `/froggydude tela` mostra o da tela na hora.
   **A cabeça (0.1.9, `/froggydude cabeca`):** no fim da raiva ele pula em cima de quem persegue, crava a boca na cabeça e chacoalha por 4,2 s,
   com a câmera de fora. Solta com 2 golpes de espada ou machado, 3 socos ou 1 tiro de arco ou besta (no toque, agachar também vale); senão,
   a cabeça sai (`scripts/cabeca.js`). Quem se solta joga ele longe **mole** (`scripts/mole.js`, a física do Java): caído, com o arco na mão perto
   dele, ele pede tiro; atirou, ele levanta com raiva e vem pra cabeça de novo. `/froggydude mole` derruba ele na hora.
   **Diferença do Java:** lá o corpo mole e a raiva começam com arma de fogo de outro mod. Aqui não tem: o papel dela é do arco, da besta e do
   tridente (só com ele caído), e o bote na cabeça vem também no fim da fase 2. Flecha nele em pé não derruba (LM 29/12: "deixo como está").
   **O perigo e a fuga (0.1.10):** com armadura ele tira o mesmo que sem (`scripts/golpe.js`, `FroggyHits`; poção de Resistência vale); o escudo
   segura um golpe, perde metade e voa uns 20 blocos (gasto, arrebenta); ele se irrita do nada (25% ao partir pra cima, no máximo a cada 30 s:
   ribbits subindo e a fase 2 com a vida cheia, `/froggydude irritar`). Contra isso (`scripts/fuga.js`): com 3 corações e ele a 10 blocos, 4 s de
   velocidade com as bordas da tela pulsando (`/froggydude adrenalina`), e carne largada no chão, que ele para pra comer (3 a 5 s, de novo só em
   30 s). Diferença do Java: lá a armadura também gasta mais; aqui gasta o normal.
   **A raiva do céu e a raiva 2 (0.1.12):** morreu de verdade (sem renascer), 30% das vezes ele sobe girando 32 blocos enquanto profetiza, avisa,
   e mergulha em quem matou. Parado, a pessoa morre; desviando quando ele trava a mira (uns 30 blocos antes), ele abre uma cratera e fica 4 s
   tonto, a única hora em que apanha (`scripts/raiva_ceu.js`, `/froggydude ceu`). Com a raiva em 95% (`scripts/vontades.js`: sobe apanhando e
   quando a presa escapa) ele trava 14,6 s, a tela diz "FUJA! AGORA!", e no fim pula reto em quem ficou a até 12 blocos ou dispara atrás de
   quem fugiu (`scripts/raiva2.js`, `/froggydude raiva2`; `/froggydude vontades` e `/froggydude:vontade raiva 100` mostram e mudam).
   **Diferença do Java:** o aviso do canto da tela sai em cima da barra de itens, e não tem borrão.
   **Os sentidos e a caçada que não acaba (0.1.13):** ele só sabe o que viu, ouviu ou farejou (`scripts/mente.js`, `ouvido.js`, `faro.js`). Vê num cone
   de 65 graus, até 96 blocos de dia, bem menos no escuro e com a pessoa agachada. Ouve passo (9 blocos; agachada, nada), porta, baú, bloco quebrado (18),
   flecha. Sumiu da vista por 3 s, ele segue o rastro de até 1 minuto (agachada ou na chuva, metade; na água não fica), varre em volta onde acabou, e
   sem cheiro vai pelo palpite de onde a pessoa pode estar, até desistir em 45 s (`rastro.js`). Longe demais (72 blocos, ou outra dimensão) por 1 a 3
   minutos, reaparece escondido a 28 a 44 blocos; empacado 45 s, sai e volta pelas costas a 10 a 18 (`cacada.js`), nunca com alguém olhando. Quem vem pra
   cima leva o bote antes, e quem ele cola atrás leva o bote em 8 ticks. `/froggydude pensamento` diz o que ele está pensando.
3. **Configurações (0.1.4):** `/froggydude:config` (sem trapaças) abre as abas IA, Gore e Idioma. Gore e idioma são de cada jogador, a IA é
   do mundo e só o dono muda. Atalhos: `/froggydude:ia extra`, `/froggydude:gore leve`, `/froggydude:idioma pt`. O aviso de violência
   aparece na primeira vez de cada um em cada mundo.

| IA | O que muda no Bedrock (números do `AiLevel.java`) |
|---|---|
| Mín a Máx | alcance (0,55 a 1,5), tempo entre golpes (1,7 a 0,62), quanto prevê, velocidade, dano (0,75 a 1,2); arrombar e cortar caminho do Médio pra cima; ziguezague contra arco e cortar caminho de quem pula do Extra pra cima |
| Real | Máx + fala quando acha um rastro, "I see you" chegando por trás, sem pulo do céu, transformado só corre e morde. Faltam: fugir pra se curar, tocaia no teto, massacre da vila, atravessar lava |

## O que falta (caça de 28/12, refeita em 02/01 arquivo por arquivo contra o Java)
No Java estes aparecem pra quem joga no **padrão** (IA no Alto), do que mais se nota pro que menos se nota:

| Falta | O que é | Já pronto no pacote |
|---|---|---|
| Beco sem saída | a cena de quem se enfiou num lugar sem saída (`NoEscape`) | nada |
| Mancha de sangue na skin | onde o golpe pegou, em quem apanha e nele | nada (o jogo não deixa pintar a skin de um jogador; dá pra tentar com um item no corpo) |
| Susto e emboscada | aparece do nada (40%), espera na floresta | sons ambush_* |
| Pôr e comer bloco | torre, ponte, come a parede de quem se trancou | pose feed |
| Corpo em pedaços | quem morre se desmonta | nada |
| Cercar e cortar caminho, arremesso com a língua, vitória-régia, bote com ragdoll, aldeão com medo e golpe final em aldeão | | poses tongue_throw, pad_hop, flung |

Só com comando ou opção: manhunt, invasão, o resto da IA Real (tocaia no teto, massacre da vila, se curar escondido), roubar arma de mod.
O cérebro que aprende também falta.

Não dá igual no Bedrock: o borrão da câmera, a câmera torta do close (o jogo não deixa inclinar), a tela anti-port do jar e o
Lookout3D (o mod dele é só do Java). As faixas pretas da cena precisam mexer na tela do jogo: só com teste no celular.
