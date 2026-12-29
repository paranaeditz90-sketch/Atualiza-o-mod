# Onde paramos (pra retomar numa conversa nova)

Atualizado em 16/12/2026. Se a conversa acabar ou ficar comprida demais, abre uma sessão nova
neste repositório, na branch `claude/froggydude-mod-research-pxrwch`, e escreve:
**"lê o PROGRESSO.md e continua de onde parou"**.

O que está no GitHub não se perde. O que fica só na sessão (vídeos, gravações, sons baixados)
some quando ela fecha. Por isso tudo que importa está anotado aqui ou nos `NOTES.md`.

---

## Agora (28/12, noite): 0.7.118 (Java) e a parte 1 do Bedrock

- **Corrida inteira provada:** do zero ao dragão morto, sozinho, com o sapo caçando (~57 min de jogo, 17 ondas; ele sacou a
  escopeta 4 vezes por conta própria).
- **0.7.118:** morto o dragão, ele ficava preso num buraco do lado do portal de saída (LeaveEnd ia reto sem olhar a altura).
  Consertado, provado no mesmo mundo e no ramo. Falta o LM postar no CurseForge.
- **Voz:** o pacote mais novo é o que está dentro do 0.7.101 do CurseForge (baixar o jar e tirar `resourcepacks/froggydude_voz`).
- **Bedrock:** `froggydude-bedrock/` (ver o LEIA.md de lá). O LM testou a 0.1.0: "ele anda duro, não tem cutscene". Uma animação
  vazia fazia o jogo jogar fora o arquivo inteiro. Na **0.1.1**: animações vivas, relógio igual ao do Java, tranco da câmera,
  boca fechada fora da língua, língua em fita vermelha. O LM olhou no celular (28/12): vivo, a marreta funciona.
  Achou 2 coisas: pulo do céu embaixo de árvore e a falta da decapitação. A **0.1.2** conserta o pulo (o jogo ignora folha), a parada
  em pé depois de cada golpe, o texto "action.hint.exit" e traz o **golpe final** inteiro, comparado quadro a quadro com o Java.
  **0.1.3 (caça de bugs):** 10 defeitos provados no servidor com antes e depois, mais 7 achados só na leitura do código (sem teste do antes), todos consertados (preso ao virar criativo, sapo velho apagando o novo, banquete no ar,
  preso no barco, preso no lago, congelado de longe, te caçando logo depois de te devorar...). O que falta está numa tabela no LEIA.md de lá.
  **0.1.4 (pedido do LM 29/12):** o renascer com a língua (a física dos pedaços do Java rodando no servidor, comparado em vídeo com o Java) e
  as configurações (`/froggydude:config`: IA do mundo, gore e idioma de cada um). De quebra, a corrida ficou igual à do Java (reta, pega
  velocidade em 5 ticks), e consertado o golpe final que começava cedo demais desde o 0.1.2 (com até 16 de vida em vez de 8). **0.1.5 = V5:** o número da versão no nome e na descrição do
  pacote (LM 29/12: na lista do jogo todas apareciam iguais). Toda versão nova sobe esse número.
  **0.1.6 = V6 (testes do LM no celular, 29/12):** a câmera da marreta treme como nas mordidas (3,9 → ~2 graus por quadro); as telas
  refeitas (o "Desligado" sumia: cinza no cinza), com a cara dele no ícone de cada nível; o corpo da vítima não levanta mais no meio da
  decapitação (acontecia com quem estava em 3ª pessoa) e não fica na frente da câmera de quem apanha. **Falta o LM conferir no celular.**
  **0.1.7 = V7 (LM 29/12: "Pode sim começa do bedrock"):** ele arranca o braço e come (língua que ergue e flexão), com tudo que o Java faz com
  quem fica sem o braço, e o golpe final de quem já não tem o esquerdo.
  **0.1.8 = V8 (LM 29/12: "continuar com os pendentes"):** a entrada dele (uma vez por mundo) e o sangue: na tela, nele (vai se sujando, a boca
  da cor do que comeu) e em todo bicho que apanha. Consertado de quebra: de noite e na chuva ele nunca dava o pulo do céu (desde o 0.1.2).
  **O sangue na tela é a única parte que só dá pra ver no celular** (`/froggydude tela`).
  **0.1.9 = V9 (LM 29/12: "Pode sim"):** a cutscene jogável da cabeça (no fim da raiva; dá pra se soltar), o corpo mole de quem leva a pior e a
  raiva de quem leva tiro caído. Consertado: no golpe final o corpo dele andava 3 ticks atrás do som. Commitado `96f7745`.
  **0.1.10 = V10 (LM 29/12: "Pode sim mano"):** a comparação arquivo por arquivo achou cinco coisas fora da lista. Entraram a armadura que não
  segura, o escudo que voa, o irritado do nada, a adrenalina e a isca de carne. Commitado `4243dea`.
  **0.1.11 = V11 (LM 29/12: "agora só caçar bugs e melhorar em alguns pontos"):** os corações amarelos contam antes do golpe final; a carne
  que não dá pra alcançar ele tenta uma vez só; irritado, não fica mais 5 s parado colado na pessoa; golpe de comando que não cabe é largado;
  o corpo mole some se outra cena entra no meio. Teste novo `bagunca`. **Em espera:** raiva do céu e raiva 2, o beco com o susto, manhunt.
- **Java 0.7.119:** os pedaços do renascer e os cacos não afundam mais no chão (`Piece.contact`; o defeito apareceu fazendo o Bedrock).

## Agora (28/12): dragão com o sapo atrapalhando e a escopeta (0.7.117); depois, a atualização de Natal e o Bedrock

O trabalho do crossover com o LookOut3D está no ramo **`claude/froggydude-vs-lookout3d`** (0.7.102 a 0.7.117; o que
cada versão faz está no `froggydude-mod/NOTES.md`). Os jars de terceiros (LookOut3D, PlayerEngine) nunca entram no repo
(ele é público): ficam só no scratchpad da sessão. O mod "borya" (mcfriend, Fabric) é All Rights Reserved: só como
referência de comportamento, nunca o código, modelo, som ou fala (o LM está tentando a autorização do autor).

**0.7.107** (prévia em vídeo aprovada pelo LM 16/12, "Pode commitar"):
- **IA do Lookout3D jogando** (só no nosso mod, sem mod extra; LM: "Só o que um jogador faz"), pacote
  `crossover/speedrun` (NÃO chamar de `run`: o `.gitignore` ignora qualquer pasta `run` e a IA sumia do commit calada):
  `LookoutRunner` (o cérebro: objetivos fase 1, andar, quebrar, pôr bloco, juntar, lutar), `RunSenses` (só o que ele
  vê: raios no campo de visão), `RunPath` (A* só com movimentos de jogador: andar, pular 1, descer cavando, cair até 3,
  subir pondo bloco, nadar), `RunCraft` (receitas do jogo, 2x2 e 3x3), `RunInventory` (36 espaços, salvo na criatura),
  `RunCombat`. Ele mexe o corpo pelos controles da criatura (MoveControl/LookControl/JumpControl), só quando o ato dele
  no mod dele é IDLE. Comando `/froggydude lookout zerar|parar|pensamento`.
- **Poses no modelo dele** (`client/cutscene/LookoutPoseFx`): o desenho do Lookout3D não usa o balanço de braço nem o
  agachar do Minecraft; durante o desenho das criaturas, o `Rig$Bone.rest` ganha o balanço/agachar/bloqueio e volta
  depois. Ferramenta (mão direita) e escudo (esquerda) desenhados presos no braço pelo `RigAnimator.worldPoint` (o
  desenho dele só mostra a espada do ato DISARM); o escudo levantado fica preso no corpo (o balanço da caminhada dele
  entortava). Conferido: o mod dele nunca chama swing nem agacha nele mesmo.
- Cena de teste (cinetest, fora do jar): `-PcineTest -PcineScene=lookoutRun -PlookoutJar=<jar do LookOut3D>`, e
  `-PrunTicks=` (duração), `-PrunMobs=<tick>` (solta creeper e zumbi), `-PrunShield=true`, `-PrunFar=16` (nasce longe da
  árvore: testa o correr pulando), `-PrunPose=true` (só as poses, câmera girando). Gravar com as folhas "fancy"
  (graphicsMode 1): a câmera de teste procura o ângulo livre e olha por entre as folhas quando tudo em volta é copa.
- Revisão: 9 achados do /code-review corrigidos (empurrar sem fim perto de bloco alto, ato por classe, mundo não
  carregado, mesa longe, lava, fila do A*, chance de drop, `parar` apagando o inventário, mesa sem lugar) + mesa em
  cima do toco (vai pra um chão livre).

**0.7.108** (LM 16/12: "Sistema para detectar mobs, sons, decisões autônomas e tarefas, planos"; "continue com o
progresso de IA. Desde ir até o nether até achar a fortaleza e por fim o the end matar o ender dragon"; "Pode revisar e
commitar"):
- Sentidos: `RunSenses.watch` (criaturas no campo de visão, alcance pela luz, linha de visão) e os ouvidos
  (`PlayLevelSoundEvent` AtPosition/AtEntity, explosão, quebra de bloco) -> `RunMemory` (criaturas 30 s, sons 10 s, com
  número de chegada). Briga só com o que viu (o ouvido só faz olhar; chiado perto = foge). Voz do mod dele mutada
  enquanto joga (`ownVoice`, namespace dele perto do corpo).
- `RunPlan`: árvore de requisitos (Thing -> do que precisa), metas da etapa 1 (ferro) e 2 (portal), junta em lote
  (LOG_BULK 8, COBBLE_BULK 14, IRON_TOTAL 13), conta o que está na fornalha. Vigia: 30 s sem andar/quebrar/mudar o
  inventário larga o objetivo.
- Etapa 2 (escolha do LM: jeito speedrunner, sem diamante): `RunPortal` (lugar 4x5 perto da lava, ordem, onde vai a
  água) + `FillBucket`/`BuildPortal`/`EnterPortal`/`travel` no `LookoutRunner`. A travessia é `changeDimension` com um
  ITeleporter que acha ou cria o portal do outro lado (o jogo só leva criatura se já existe portal lá); o corpo do outro
  lado é outra entidade com o mesmo UUID (`onJoin` troca o cérebro de corpo). O mod do Lookout3D marca pra sumir
  ("doomed") um Lookout3D carregado que a perseguição dele não espera: `undoom` por reflexão. Pra gravar: criativo ou
  espectador (a perseguição dele troca o Lookout3D se o jogador do sobrevivência fica a 80+ blocos).
- Teste: `-PrunKit=true` (o que ele tem no fim da etapa 1), `-PrunAt=x,z` ou `x,y,z` (a caverna do teste do portal é
  `-32,31,24`), `-PrunUntil=1|2` (para no fim da etapa), `-PrunHud=true`; a câmera segue o corpo entre dimensões.
- Revisão: /code-review (alto) com 6 achados corrigidos (volta pelo portal, ferro esquecido na fornalha, briga através
  da parede, som perdido no mesmo tick, cantos sem bloco, briga entre a lava e a água).
- "Preso nos blocos" (LM 16/12), primeira leva: o "travou no passo" do log do teste agora diz o que tinha em volta (no
  chão/no ar, batendo, na água, o bloco dos pés/cabeça/chão com * = tem colisão, bicho do lado). Causas achadas e
  corrigidas: boiar no lago com o caminho mandando descer (o A* não desce dentro d'água nem anda mergulhado), troca
  subir/andar na boca da caverna (começou a subir, sobe até o fim), cerca/muro como degrau (`standable` exige topo até
  1,0), escada alagando do lado do lago (`clear` +400 ticks pra bloco encostado em água; 2x `noProgress` no mesmo canto =
  `relocate` 24 blocos; o +400 do começo era demais: a busca desistia perto da água, ficou +60), buraco no caminho da
  exploração virando "subir" (explorando, termina o trecho), da superfície não voltava pra caverna (o A* ganhou "cavar
  embaixo dos pés" = DOWN no mesmo x/z e "cavar e cair" = DROP até 4; busca de 5000 nós; o portal chega primeiro a 3
  blocos com `nearGoal` e larga o lugar só na 3ª falha), ferramenta quebrada (o `RunPlan` guarda as metas de
  ferramenta conquistadas em "Done": só ter alguma picareta continua obrigatório). Travou 1,5 s = pula e mexe pro lado; 3,5 s = `avoidUntil` (o A* evita o lugar 30 s) e replaneja. O vigia chama
  `Objective.giveUp()` (o Gather larga o alvo). Procura andando com rumo fixo (`heading`), visão de 64 no aberto.
  Piglin zumbi/piglin neutros (não provoca nem bate).

**0.7.109** (etapa 3; escolha do LM: "Instinto de speedrunner"):
- `RunPlan`: metas FORTRESS e BLAZE_ROD (7 varas), STAGE3 = 12; no Nether só contam NETHER e as de depois; FORTRESS e
  BLAZE_ROD ficam conquistadas (KEEP). `stage()` vai até 4 (o teste `-PrunUntil=3` para no fim da etapa 3).
- Instinto: `nearestFortress` refaz o sorteio com peso do `ChunkGenerator.createStructures` (fortaleza x bastião,
  `WorldgenRandom.setLargeFeatureSeed`, bioma no começo de cada uma: fortaleza y 64, bastião y 33) nas células até 2
  anéis em volta, ordena por distância em blocos e confirma a mais perto do jeito do jogo (1 pedaço gerado até
  STRUCTURE_STARTS se não existe): 1 ms. O /locate do jogo pega a primeira da célula mais perto (480 blocos em vez de
  260 no teste) e gerava pedaços pra conferir (1,9 s parado). Só com estruturas ligadas (`generateStructures`; sem elas a
  busca do jogo varria 64 anéis e travava o servidor ~1 min). Gaiola: `throneFelt` lê as peças `MonsterThrone` do
  começo da fortaleza (o mais perto, erro de ±8) e o `fortressFloor` puxa pra lá (peso 1,5/bloco até 12 dela);
  `fortressFloor` também soma a distância (em pedaços 8x8) do visitado mais perto (cobre a fortaleza).
  `GoFortress`: rumo com erro (±15°, ±20% da distância), trechos de 32 com `xzGoal`, olha em volta a cada 2 trechos,
  vê o tijolo (`RunSenses.Kind.NETHER_BRICK`, até 64 blocos no Nether) e vai; junta netherrack (`stockBlocks`, parede e
  teto, nunca o chão) com menos de 16 blocos. Na viagem: A* guloso (peso 1,5, 8000 nós) e cavar +10 ticks
  (`travelling`): no túnel reto ele andava 1 bloco/s.
- `RunPath`: BRIDGE (põe bloco no buraco/lava/água da frente, do lado do bloco em que pisa; encadeia: o nó que chegou
  por ponte/torre tem chão), orçamento de blocos por caminho (`Costs.blocks()`, `Node.placed`), `lavaRisk` (lava do
  lado dos pés/cabeça +12, lava em cima = nunca, lado sem chão até 3 abaixo +6: a mureta de 1 bloco do cruzamento das
  pontes da fortaleza tem o vazio do lado e ele caía no mar de lava).
- `HuntBlazes`: blaze visto (vai), blaze ouvido (vai pro barulho, o mesmo até chegar), gaiola (`lookForSpawners`: a
  gaiola na vista até 40 blocos, com linha de visão, como criatura; fica a 2 blocos dela, espera 28 s, abaixo do vigia
  de 30 s, e a gaiola descansa 1 min; `restSpawner` fica no cérebro e o `giveUp` do vigia também descansa a gaiola),
  senão anda pela fortaleza (`fortressFloor`: tijolo com 2 livres em cima, sem beira, prefere ponte = sem teto e o
  rumo do meio da fortaleza com peso 1/bloco; nada novo = trecho pro meio; memória de tijolo 1600, esquece em lote).
- `fightBlaze`: escudo quando o blaze está carregado (`isOnFire` = vai atirar), bate no alcance (3 blocos até a caixa
  dele), pula pra bater no que está até 3,6 acima, vai pelo A* até o chão embaixo dele (`floorUnder`), pega a vara entre
  golpes. 200 ticks sem chegar mais perto = ignora 400 ticks (`ignoreFoe`, vale pra qualquer monstro). `chase`/`flee`/
  `stepBack`/`wiggle` não vão pra beira (`safeSpot`: chão até 3 abaixo, sem lava/fogo/magma); `brakeAtEdge` depois de
  cada tick zera o embalo que vai pra beira (o fim do corredor que dá no vazio); `escapeLava` (ele boia na lava: vai pra
  margem, anéis até 64 blocos). "Colado nele" na escolha do inimigo só conta o que ataca (o cubo de magma e o ghast
  não ligam pra ele).
- A vara: `onDrops` (LivingDropsEvent) rola a tabela do blaze de novo com LAST_DAMAGE_PLAYER = FakePlayer do Forge
  quando quem matou foi o corpo dele (sem matador jogador de verdade): sem crédito de morte, XP ou conquista.
- Fatos do Lookout3D achados: o tipo dele é `fireImmune` (lava e bola de fogo do blaze não machucam; ele boia em cima
  da lava) e ele não leva dano de queda (`causeFallDamage` sobrescrito).
- Teste: `-PrunNether=D` (começa no Nether a D blocos da fortaleza mais perto do 0,0, kit do fim da etapa 2, câmera de
  criativo invisível parada 5 blocos acima: a gaiola só funciona com jogador não-espectador a 16 blocos; liga os
  monstros), `-PrunNetherAt=x,y,z` (lugar exato: a gaiola do mundo de teste é `123,66,153`). O mundo do teste liga as
  estruturas só com `-PrunUntil>=3` (os testes antigos continuam no mesmo mundo). O log diz "caindo!" (de onde, ato,
  luta, passo, quem estava perto), "freei na beira", "matei um blaze: soltou N" e as peças da fortaleza.

**0.7.110** (LM 17/12: "Ele pensa demais parado pra começar a fazer algo"; "Come como jogador"; etapa 4 começando):
- Medidor de tempo parado no teste (`accountStill`/`stillSummary`: motivo por tick; "PARADO N ticks" com 1 s ou mais;
  "RETRATO" aos 5 e 15 s parado: passo, bloco quebrando, itens perto) e rastro dos 16 ticks antes de cada queda
  (`recordTrail`). Antes (etapa 1, 3673 ticks): pausa 179, inventário 151, mesa 93, olhar 125; depois: 11, 48, 50, 0.
- Pausa entre objetivos 1-3 ticks (0 com a tela de fabricar aberta: `guiUntil`/`keepGui`/`guiOpen`); `CraftInHands`
  abre em 8 ticks, a mesa em 10, cada receita 4 (antes 14/18/6); a mesa aberta vale pra receita 2x2. Tábuas do começo
  em lote (9: mesa, picareta, gravetos). `waitPending`: decide/PickUp/fetchDrop esperam o item do pé entrar (a mesa
  quebrada: o plano fazia outra).
- `glanceWhileWalking` (olhada andando, em `lookAhead`, com o olhar pra baixo nos lados) no lugar do `lookAround`
  parado em Gather/GoFortress/HuntBlazes; som sem perigo vira `soundLook` (vira a cabeça andando; só conta como olhado
  se virou mesmo); perigo (chiado, flecha, explosão) continua parando.
- `collecting`: item no pé não segura (o jogo pega); o resto do que caiu ele busca; `goGet` reto só com a linha livre
  (`lineFree`, joelho e peito).
- Fornalha: `RunPlan.sideJob` (o sílex, se o isqueiro ainda falta) enquanto o ferro funde, coleira de 18 blocos,
  volta na hora estimada (200 ticks/barra), até 3 tentativas; senão cava em volta (`sideBlock`, até 30 por fornada).
  `pickLeft`: não começa com menos de 40 usos, larga com menos de 12; sem picareta a fornalha fica (na mão não cai);
  sem picareta e com pedra, a meta WOOD_PICK faz a de pedra. Fornalha não é esquecida enquanto o trabalho do lado roda.
- `moveTo` em lava/água com o botão inteiro (0,98/atributo): a criatura nadava a 0,2 bloco/s na lava (o jogador, 0,8).
- `endStrafe`: o `xxa` do strafe (wiggle/stepBack) ficava e decaía 2%/tick (o `MoveControl` MOVE_TO só zera o zza):
  zerado a cada tick sem strafe pedido. Causa de quedas de ponte.
- `approach`: sem caminho = foeStall 160 (desiste em 2 s).
- `RunPlan.needTool`: a ferramenta que ele tem agora (não a conquistada: KEEP marcava a picareta de pedra quebrada e ele
  minerava ferro com a de madeira sem cair nada); STONE_PICK faz "outra picareta de pedra". `Gather` larga o alvo que a
  ferramenta dele não tira (`requiresCorrectToolForDrops`).
- `mineForOre`: `tunnelTo` a mais de 6 blocos de altura de onde ele está é largado (subia de torre pro túnel velho e
  descia de novo, em ciclo).
- `RunFood` (fome do jogador: exaustão 4 = 1 ponto, regen 80 ticks com barra >= 18, rápida com saturação; escala =
  vida máx/20; sem correr com <= 6; fome machuca até metade). `eating` (startUsingItem na mão, `LivingEntityUseItemEvent.
  Finish` conta), escudo baixa sem interromper o comer. `HuntFood` (vaca/porco/ovelha/coelho, um por vez, com estoque
  < 16 de nutrição, no mundo normal).
- Etapa 4: `RunPlan` PEARL/POWDER/EYE (EYES 12; `goalCount`: a meta pede a quantidade toda, senão com 2 pérolas ele
  fazia 1 olho por vez), `HuntEndermen` (`warpedForest` via `findClosestBiome3d` 768/32/64: 0,2-1 ms; `Trek` em trechos
  de 32; encarar = `setBeingStaredAt` + `setTarget` depois de 10 ticks mirando a cabeça; espera 50 ticks; o ouvido/visto
  lá embaixo com o caminho longo; `prey` vira briga no `pickFoe`; escudo entre golpes contra enderman; vida < 45% com
  comida: come antes, até 6 s). `RunSenses`: SEE_RANGE 48 (era 32), enderman >= 28, Nether >= 40.
- Teste: `-PrunWarped=D` (Nether a D blocos da floresta distorcida, kit da etapa 3 + comida, `testDoneUpTo(4)`),
  `-PrunSmelt=true` (13 ferro bruto pra fundir), tela com "CORPO: vida, fome". `rec_duel2.sh` (bruto por teste: o
  corte do vídeo anterior não é sobrescrito).
- Medido: etapa 1 em ~6 min numa rodada (picareta de madeira 32-35 s, ferro procurado 74-82 s); noutra, o túnel achou
  pouco ferro (5 de 13 em 10 min): achar ferro (e precisar de 13) é o próximo gargalo da etapa 1. Pérolas no mundo do
  teste: 1-2 em 7 min (floresta pequena, penhascos, colada na fortaleza): falta melhorar.

**0.7.111** (LM 17/12: "Um lookout3d fazendo Speedrun de verdade. Rápido"; "Pérolas mais rápidas"; "Nascer como no PC"):
- `RunPlan`: GOALS sem IRON_PICK/IRON_SWORD (STAGE2 5, STAGE3 10, STAGE4 12), `IRON_TOTAL` 8 (as Things ficam, pelas
  ordinais salvas).
- `bestWarpedForest`: bioma do jogo (`getNoiseBiome`) em grade de 24 blocos, raio 384 (no Nether o bioma não muda com a
  altura: uma amostra), manchas por vizinhança, nota tamanho/(1+dist/150), um quarto perto (<80) da fortaleza; volta o
  ponto da mancha mais perto do meio dela (2-15 ms). A viagem vai até 24 blocos desse ponto; não viaja se já está numa
  floresta boa (`goodForestHere`: 6 de 9 pontos de 16 em 16) ou se já chegou (`forestReached`, no cérebro, com o `swept`).
- `topUpEndermen` (a cada 100 ticks, caçando na floresta): até 8 enderman em 64 blocos, 1 por vez, 24-48 blocos dele,
  `SpawnPlacements.checkSpawnRules` NATURAL, `noCollision`, chão firme, bioma da floresta, sem jogador a 24, fora da
  vista dele; `finalizeSpawn` NATURAL. Medido: a distância de simulação 4 deixava 1-5 enderman (limite de monstros
  ~19); com isso, 7-13.
- `RunSenses.visible`: além da cabeça e do meio, o alto, a perna e os dois lados (o enderman entre os fungos).
- Ronda varrendo (`swept`, casas 16x16; 12 rumos de 28 blocos, sem voltar, dentro da floresta).
- `pickFoe`: blaze a mais de 3,5 fora do `HuntBlazes` não é briga (nem o que acabou de acertar ele); o que mira nele e
  "acende" (`threateningBlaze`) faz ele levantar o escudo virado pra ele andando (`threatLook` no `lookAhead`).
- `topUpEndermen` só em pedaço que roda entidade (`isPositionEntityTicking`: no celular, o pedaço carregado e parado
  deixaria enderman congelado ocupando a vaga).
- Log de teste: "matei um enderman: soltou N pérola(s)", último bloco quebrado no "caindo!".
- Medido: um enderman a cada ~27 s (8 mortos, 2 pérolas: azar; a chance é 1/2). Achado: o enderman pega o nylium
  debaixo dele (queda pro mar de lava; ele nada até a margem).

**0.7.112** (LM 17/12: "Etapa 2 rápida"; "faz o que acha bom, o que quero é: Um lookout3d fazendo Speedrun de verdade"):
- Instintos (`LookoutRunner`): `waterInstinct` (bioma rio/mar/praia/pântano, `findClosestBiome3d` raio 512 passo 48,
  sente de novo a 300 blocos), `gravelInstinct` e `lavaInstinct` pela conta comum `instinctScan` (pedaços carregados
  até 8 de distância em anel, pula seção sem o bloco por `maybeHas` e a que não ganha do melhor; custo = de lado +
  altura x 4,4 na superfície ou x 1,1 embaixo; lava: 10 fontes na seção, aberta em cima, +96 sem céu). Viagem com
  `Trek`; perto (8, sai só a 24: o vai e vem da descida) vai com `nearGoal`.
- `hearLava` (16 blocos, fonte com ar em cima, a cada 20 ticks) no `Gather` de lava e de passagem (etapa ≤ 2, fora do
  `BuildPortal`). Sem instinto: desce direto pro -48 (antes -25 e 2,5 min às cegas).
- Sílex: `dryGravel` (sem água em cima e com face no ar), `tableSpot` sem água, `shoreAhead` (anda pela beira que
  lembra), plano: sem cascalho conhecido a água vem antes do isqueiro; `gravelHopeless` (40 s procurando na superfície)
  adia o isqueiro até a moldura (`portalFramed`).
- Portal: `FillBucket` de lava olha a lagoa em volta (8 blocos) quando a memória acabou; obsidiana no vão larga o lugar;
  fonte de água no vão (passo 3) sai com o balde vazio (ou tampa com bloco); "sem lugar" larga a lagoa inteira
  (`giveUpPool`: a lava ligada, até 4000 blocos); 4 lugares largados na mesma lagoa (`poolAt`/`poolDrops`) largam a lagoa inteira;
  `portalBans` no cérebro (lugar ruim: pra sempre se nunca serve, obsidiana no vão, bloco que não cava, não acende; 2
  min no resto: largando e recomeçando o portal ele testava os mesmos lugares em volta, sem fim). Na água, passo de
  subir segura o pulo (nada pra cima).
- Revisão: 7 achados do /code-review corrigidos (olhar cascalho em pedaço descarregado carregava o pedaço; o contador
  dos 40 s não zerava; o cascalho do instinto embaixo do pé; largar só um bloco da lagoa inalcançável; cascalho no teto
  da caverna; lugar de portal proibido pra sempre por motivo passageiro (virou 2 min); moldura longe contando como pronta).
  2ª revisão: 5 corrigidos ("não dá pra cavar" pra sempre só se inquebrável; a desistência do cascalho é bandeira
  `gravelGaveUp` que só a água nova desfaz; a viagem pro rio conta nos 40 s e não acontece se ele já sabe de água; alga
  no vão quebra na hora; o instinto roda em pedaços de até 3 ms por tick, `Scan`/`stepScan`, continuando de onde parou).
  Rodada 16: vai e vem na frente do portal (perto/na frente com um limite só): folga 3/5 (`nearStand`).
  Rodada 17 (chegou, 7 min 39 s, largando 3 lagoinhas): a moldura largada com 8/10 era o lugar da água do topo dentro
  do teto da caverna; agora ele cava esse lugar antes de derramar a lava (`cast`, fase 0).
  Rodada 18 (código final): 4 min 26 s, na caverna que na rodada 11 dava loop (largou a lagoa, achou outra do lado).
  Chegaram no Nether: rodadas 10, 15, 17 e 18. Visto também: no caminho pro rio ele entra numa caverna e "sobe pra
  superfície" várias vezes (água em 66 s nessa rodada).
- Medido (kit da etapa 1 na superfície; 15 rodadas, cada uma achando o próximo problema): a 10ª fez a
  etapa 2 em 4 min 7 s (água 31 s, isqueiro 77 s, lava 2 min 25 s, portal 96 s). Só essa chegou ao fim. Depois dela (rodadas 11-15, a mesma caverna
  de lava apertada quase sempre): os lugares em loop (resolvido: proibição de 2 min), a água no vão (resolvido), a
  lagoa inteira largada (resolvido). Falta: andar no morro (~2 blocos/s); o portal na caverna apertada (cai na lava,
  "não dá pra cavar" com lava do lado; numa rodada ficou subindo e descendo de torre do lado da moldura em 7/10); sair
  da água às vezes; testar a etapa 1+2 juntas (depois da fornalha ele está embaixo da terra).

**0.7.113** (LM 21/12: "Pode commitar, e arruma esses pontos a melhorar"):
- Andar: `moveTo` no ar usa o botão inteiro (0,98/atributo, como na água e na lava: o jogo empurra a criatura no ar
  com 0,02 x zza e o jogador com 0,02 x 1); corre também nos passos de subir/descer sem nada pra cavar (`runAhead`,
  `flowStep`); pula o degrau mais cedo correndo (2,6) e só se ainda está embaixo; chega no degrau a 0,55 no meio de
  degraus seguidos, e de pé no bloco certo conta. Medido (teste A/B, a andada até o rio): de 600-800 ticks pra
  520-540, uns 4 blocos/s (correndo 90-100%); sem os pulinhos dá o mesmo (ficaram: "corre pulando"). Medidor de
  teste `ANDAR:` a cada 5 s (blocos/s, % correndo, % no chão).
- `follow`: caminho pensado 5 vezes do mesmo bloco em 10 s (fora da briga) = FALSE ("andando em círculo").
- Viagem pro rio: sem o "subir pra superfície" enquanto `waterTrek` (debaixo do barranco ele subia de torre e voltava).
- Portal: canto que não cabe é pulado (`skipCorners`; era "largar o lugar"); a água vai no primeiro lugar livre
  (`Site.waterSpots`: em cima e dos lados, fora da moldura; `castWater` fixo até pegar de volta); cavando na água
  na água rasa afunda (empurra pra baixo e agacha: o FloatGoal do mod dele faz ele boiar, e boiando ele cava /5), na
  funda nada pra cima; sem lugar livre pra água, cava o primeiro sem lava do lado.
- `Costs.maxDrop` 20 pro Lookout3D (sem dano de queda): ele ouvia a lava de um barranco 20 blocos acima numa caverna
  enorme e não tinha como descer (cair, só 3); o jogador fica com 3.
- `RunPortal.score`: a distância do lugar onde ele fica até a lava pesa 2,5 por bloco (eram 1 por bloco, medida da
  moldura) contra 3 por bloco cavado: são 10 idas e voltas. Na m8 (lagoa ao céu aberto) o lugar ficou a 11 blocos e
  cada obsidiana levava ~200 ticks (etapa 2 em 5 min 5 s); na m9 as 10 obsidianas saíram em 16 s (etapa 2 em 2 min 13 s).
- Medido: etapa 2 em 2 min 3 s (m6), 2 min 13 s (m9), 2 min 35 s (m1, sem nenhuma trava), 3 min 8 s (m3); 4 min 51 s
  antes da água rasa (m5). Etapa 1+2 do zero: 7 min 0 s (m7; sílex no "enquanto funde", lava ouvida de passagem cavando o ferro).
- Revisão (/code-review, 7 corrigidos): `castWater` guardado com o bloco (`castFor`); a viagem pro rio segue embaixo
  da terra (senão ficava parada sem subir); o círculo conta por objetivo+bloco e só no 6º; degrau no estreito/beira sem
  correr (`tight` e `runAhead` param na beira); água rasa = sem água embaixo dos pés; caindo não conta travar; o
  empurrão no ar só correndo. Conferido no jar do LookOut3D: `causeFallDamage` devolve false (sem dano de queda).

**0.7.114** (LM 21/12: "Pode sim mano" pra etapa 4: pérolas mais rápidas, olhos, volta e camas; "Dar o dobro de sorte para
ele (ex: Matar uma ovelha ganha 2 Lãs)", escolheu "ovelha e pérola" e "5 camas"):
- Pérolas: `topUpEndermen` a cada 60 ticks, em bando de até 4 (`enderSpot`/`spawnEnderman`), no andar dele (até 6 acima
  ou abaixo), a 24-40 blocos; 16 tentativas onde ele veria virando pra trás (linha livre, fora da vista) e 8 em qualquer
  lugar do andar; para com 8 em 40x8 blocos ou 24 em 64x32. Antes contava 64x32 blocos: 13 enderman em outros andares e
  ele não via nenhum por 90 s.
- O enderman bravo com ele vem primeiro (`angryEnderman`) e, a mais de 16 blocos, se teleporta pra perto a cada 30 ticks
  (`enderTowardMe`, a conta do jogo, que só faz isso com jogador); espera até 120 ticks antes de ir atrás.
- Sorte em dobro: `onLooting` (Pilhagem 1 no enderman que ele mata) e `onDrops` (cópia da lã da ovelha). Só o Lookout3D.
- Volta: chegando por um portal ele guarda qual (`portalAround`); meta `OVERWORLD` depois dos olhos; `EnterPortal` serve
  pros dois lados e vai em trechos (`Trek`) se está a mais de 40 blocos. Com `EYE` conquistado, `needed` só olha da etapa
  4 pra frente (o portal aceso no mundo normal não chama ele de volta pro Nether).
- Camas: `WOOL`/`BED` no fim do enum (as metas salvas são por ordinal), `BEDS` 5, `woolSets` (3 da mesma cor), `HuntWool`
  (`sheepInstinct` 128 blocos, 1 vez por segundo; sem nenhuma carregada, `grassInstinct`: o bioma mais perto onde o jogo
  faz nascer ovelha, `sheepLand`, e dali anda reto; decide entre um trecho e outro, senão ficava trocando de ideia na
  divisa do bioma; larga a ovelha depois de 20 s sem chegar mais perto), `wantsWool` no `decide` (ovelha a 16 blocos, desde a etapa 1). Tronco: depois da etapa 1
  só o que precisa e só árvore a menos de 64 blocos. A ovelha de dia ele vê até 48.
- Água: `floating`/`pathStart` (boiando, o caminho sai da água, não do ar em cima dela); no `mine` afunda na água de 1
  bloco **antes** de mirar; cavar boiando na funda custa 5x no `RunPath` (nada até uma saída sem cavar).
- `aimed`: quase reto pra baixo ou pra cima vale o ângulo de verdade (o giro de lado é indefinido: balde travado 600 ticks).
- `fetchDrop`: lã e carne que caíram mais de 4 blocos abaixo ficam lá.
- Revisão (/code-review, 6 corrigidos): o enderman bravo que ele não alcança sai da fila (`ignoreFoe`); o portal de volta
  perdido ou apagado (`recover`: acende de novo com o isqueiro, ou procura outro pelo POI do jogo, 128 e 384 blocos);
  a ovelha largada não volta pelo instinto; chegando na do instinto ele olha em volta antes de largar; boiando no destino
  conta como chegou; `HuntFood` larga o bicho depois de 8 s sem chegar mais perto (era 25 s fixos).
- Teste: `-PrunWarped` começa num portal aceso e com espada de pedra (a de ferro não é mais feita); `-PrunBeds` (de volta
  com os 12 olhos); `-PrunLostPortal=1|2` (não sabe do portal; o portal apagou); `NOENC=1` no script de gravação pula a compressão.
- Medido: base (b0, espada de pedra) 3 enderman e 1 pérola em 3 min; sem a sorte em dobro (b2) 12 pérolas em 5 min (30
  enderman); com ela (b3) 2 min 29 s (9 enderman) e de volta ao mundo normal em 3 min 9 s. Camas: 7 min 18 s (c1, às
  cegas) e nenhuma em 7 min 30 s (c2); com o instinto 2 min 7 s (c6), 2 min 41 s (c5) e 3 min 57 s do ponto de volta, no
  gelo (c7b). Balde em cima da água: 12 ticks (era 600+). Etapa 2 conferida: 1 min 54 s (m10), sem nenhuma trava.
- Falta medir: do zero até as camas, tudo seguido (a lã de passagem na etapa 1 só foi conferida por partes).

**Vídeo novo do FroggyDude (27/12, canal FroggyDude Gaming): "Battle of the FREAKS", FroggyDude vs LookOut3D** (youtu.be/sNctvZcdOic,
23 min 50 s, ~980 mil visualizações no 1º dia; o LM mandou em 28/12). É o nosso crossover, com os dois donos. Daqui só deu pra ler a
fala e ver as miniaturas (o YouTube recusa o vídeo): o Lookout3D com uma **shotgun** (LM: 15:28; ~17:20 ele recarrega e o sapo toma
dela), os aliados dele (o cachorro Jerry, o cavalo de pescoço comprido, o Warden), a família de sapos, os dois engolidos pelo cachorro
gigante, a luta no cacto e o sapo ganhando no fim.
- **Escopeta do Lookout3D: no mod (0.7.117), aprovada em 28/12** ("Sim, pode colocar a escopeta no mod"), depois de 4 prévias. Pedidos dele: o 3D
  igual ao do vídeo, guardada nas costas, "jogando sapo longe (ragdoll) [...] mas não consegue matar", "a língua é imune a balas (só faz
  partículas)", a língua viva "assim como no vídeo", mais fina, e o som "no exato momento onde a arma atira".
  - `LookoutHeld.SHOTGUN` (o roteiro no servidor, 128 ticks; `gunSpot` acha pra onde ele pula com caminho livre pro voo; `Ragdoll.blast`),
    `GunTongue` (a língua: tabela de tempos medida no vídeo; a mesma conta no servidor e no desenho), `LookoutGun` (a arma, os braços com
    cotovelo, o clarão e os sons), `HeldPose.tongueBody`, `CaptureRender.drawLive`, planos `GUN` e `GUN_BACK` na `HuntCamera`.
  - O modelo é `assets/froggydude/gun/shotgun.json`, gerado por `tools/shotgun/modelo.py` (cor por vértice, sem textura nova: Zalith).
  - "Ele está com a arma" vai pro cliente como modificador de atributo de valor 0 (`LookoutHeld.arm`), sem pacote novo.
  - Som com `"preload": true` no `sounds.json`: sem isso o primeiro tiro esperava o arquivo abrir.
  - Regra na caçada (`wantsGun`): 40% das ondas, uma vez, com menos de 40% de vida ou no golpe que ia decidir pro sapo; nunca no End.
  - Ideia que ficou de fora (está no vídeo dele): o sapo arrancar a arma com a língua.
- Medido: som e clarão no mesmo quadro (7, 5 e 32 ms nos tiros 1, 2 e 4). Gravar som na nuvem com dois jogos ao mesmo tempo dá até 1 s de
  atraso: gravar sozinho e com `-copyts`.

**0.7.117** (LM 28/12: "Acelera a viagem primeiro, depois o dragão"; "tá ótimo. Mas e o froggydude atrapalhando? no manhunt não
tem pausa para ficar parado olhando"): o dragão, a luta a três e a lista do caçador de bugs.
- Etapa 6 (`STAGE6`, metas `DRAGON` e `FINISH`): `SlayDragon`/`LeaveEnd` no `LookoutRunner`, `RunDragon` (só contas e o dragão
  enxergando ele). O dragão só aceita dano de jogador ou de explosão: a espada entra como `damageSources().explosion(body, body)`.
  Espada (crítico pulando) até ~42 de dano no pouso, aí uma cama (o jogo manda o dragão embora com 50). Sem lugar pra cama de 40
  de dano, aceita 26, e senão espada; com menos de 12% de vida, corre em volta. O corpo do dragão quebra a cama em que encosta
  (`flesh`, `touchesHim`), as asas jogam longe (`underWings`), o sopro ele contorna (`inBreath`).
- Ajudas (contadas pro LM): o dragão pousa 25 s depois que ele está pronto (`CIRCLE`), 6 s depois de levar cama (`ANGRY`), e logo
  que o sapo larga ele (`frogGone`); durante a briga com o sapo o dragão fica no ar e não se cura (`dragonTick`).
- Caçada no End (`LookoutHunt.dragon`): uma onda curta (`quick`, 2-3 golpes, só os de 4 a 5 s) a cada voo do dragão (`dragonGap`:
  precisa ter pousado desde a última onda); preso num golpe em cima do sopro, não toma dano (`onAttack`).
- Câmera do dragão (`HuntCamera.withDragon`); o corpo de quem filma não é desenhado.
- Medido (luta a três, só o End): 2 vitórias em 2 com o sapo a 80% do dano (2 min 13 s e 2 min 5 s); com o dano inteiro, 1 em 2 (a
  outra: ele não explodia a última cama com pouca vida e ia e voltava na beira do sopro; os dois consertados).
- Bugs do caçador (relatório no scratchpad da sessão): tela preta quando o sapo some no golpe final (`FroggyFinisherGoal.vanish`
  no `remove()`, e o cliente larga a cena 3 s depois do fim; **estava na 0.7.101 pública**); Pacífico (`FroggyCommand.peaceful`);
  tutorial só pra quem pode (`FroggyCommand.canUse`); direção nos pacotes 0, 1, 2, 8, 9, 10; manhunt no golpe final; preto do
  "sem saída" como overlay; `mobGriefing` no diretor; som da morte e alcance da contorção (`createFixedRangeEvent`: a distância
  do sounds.json não vale, quem decide é o servidor); `LookoutFilm.carry`; `gradle.properties` é lido em latin-1 (acento com \u).
- Lookout3D congelado (achado na corrida completa): `LookoutHunt.free` solta ele em todo fim de briga e antes de salvar o mundo. Corpo ~50° torto nos
  golpes: o Minecraft perde o giro quando o pacote de posição chega logo depois; no golpe, o corpo segue a cabeça (`HeldBlood`).
- Sair do jogo no meio do golpe final (LM 28/12: "Qual sua recomendação?"): morre 4 s depois de voltar (`FinisherEvents.FLED`); internet que
  caiu e servidor que fechou não contam.
- Teste: `-PrunDragon=true` (começa na plataforma do End com 5 camas), `-PrunDragonBeds=N`, `-PrunDragonLife=N`, com
  `-PrunFroggy=N` a luta a três; `-PrunUntil=6`.

**0.7.116** (LM 28/12: "Pode sim" pro commit e pro passo largo): os pedidos dele sobre a prévia 4 e os dois comandos.
- `/froggydude lookout cacada` (`LookoutHunt.start/stop`, guardada no próprio Lookout3D: `FroggyHunted`) e `lookout filmar`
  (`LookoutFilm` no servidor: criativo, voando 6 acima, o estado de antes em `FroggyFilmBack` no jogador; `FilmPacket` 12,
  protocolo 20; `HuntCamera.film` no cliente). Espectador não serve: monstro e gaiola só nascem perto de quem não é espectador.
- Onda de 8 a 11 golpes; `stand`: em 80% das vezes ele encara em vez de fugir; `nextBlow` sorteia uma vez por golpe (a marreta no
  meio em 30%); os 6 golpes dele entram, sem repetir o último; `DOWN` no lugar do uivo.
- Câmera: `calmly` (sem caçada, atrás dele), `crowded`/`hugged` (nenhum corpo na lente), folga de 0,2 bloco em `clear`.
- Viagem por cima da terra (LM 22/12: "Acelera a viagem primeiro, depois o dragão"), medida em 1.340 blocos no mesmo lugar:
  9:31 antes; **7:05** com passo na diagonal (`RunPath.diagonal`), relevo de longe (`scout`, quadradinhos de 4 blocos até 96),
  embalo nos degraus (`skipFlowing`, `flowReach`) e nado correndo; **5:40** também com o passo largo do corpo dele
  (`longStride`: sobe 1 bloco andando, como no mod dele; ligado de fábrica com o OK do LM, só na viagem por cima da terra).
  Os dois chegaram no End.
  `python3 -I compara_viagem.py` (scratchpad) compara as corridas; `RELOGIO` no log mede cada tipo de passo.
- Volta do Nether: a corrida inteira do zero (tudo-t5) travou a 6 blocos do portal, sem bloco e com 40 tijolos do Nether que
  não contavam. `isThrowaway` ganhou tijolo, nílio e fungo; `restocking()`/`gatherFirst()` saíram do `GoFortress` e valem pra
  qualquer viagem no Nether (`Trek`, `EnterPortal`); sem parede encostada, pega o netherrack do chão (`rackFromFloor`).
- Teste: `-PrunFilm=true` grava pelo comando de verdade e confere a volta do jogador (`[FILM]`); `-PrunWorn=true`;
  `-PrunBack=x,y,z,tijolos` (com `-PrunLostPortal=3`): a volta pro portal; `-PrunNoStride=true` desliga o passo largo.

**0.7.115** (LM 21/12: "Pode rodar sim + mod froggydude perseguindo ele (pra testar se fica legal de assistir ou se fica bem
ruim)"; "Eles brigam de verdade?"; 22/12, sobre a prévia: "O vídeo em si ficou aceitável, e acho que uns 3 minutos e 50
segundos fica bom"):
- Etapa 5 (`STAGE5`, metas `STRONGHOLD` e `END` no fim do enum): `FindStronghold` (uma instância só, `stronghold`: refazer a
  picareta no meio não joga os olhos de novo; fases 0-6: olho, de lado, olho, viagem com `Trek`, olho, em cima da sala,
  cavar com `roomGoal`), `EnterEnd` (`endFrames`, `putEye` com o padrão do próprio jogo, `enter` sobe na moldura),
  `travelToEnd` (o `EndPortalBlock` não leva o corpo dele; TicketType.PORTAL na chegada, senão congela na plataforma).
  `EYES` 14. Ele chega no End e para: o dragão é a próxima etapa.
- `freshPick` (RunPlan) e `pickBroke`: outra picareta de pedra com o que tem no bolso; antes do portal do Nether se a vida
  das picaretas soma menos de 140 blocos. No Nether 3 pedras ficam guardadas (`throwawayCount`), e o netherrack sai antes.
- Fortaleza do Nether: `fortressDeck` (chão em cima do tijolo, até 3 acima), `atFortress` só a 6 blocos e na mesma altura,
  `fortressBrick`, `blocksToGather` (caminho com bloco de sobra, `plenty`), `MOST_BLOCKS` 72, `restock` (só netherrack
  encostado e sem gastar bloco: `blocks()` no máximo 3), `myBridge` (não come a própria escada), gaiola do instinto por
  caminho de verdade, `strays` (não larga a gaiola atrás de blaze que voou), espera de 45 s sem golpe.
- `onLeave` com motivo null (pisou num pedaço não carregado): o jogo avisa que saiu e não avisa que voltou; o runner fica.
  `onJoin` troca o corpo se o velho foi guardado; `onServerStopped` limpa.
- `hop` no Gather (só cava com o pé no chão), `lineFree` com a largura do corpo, `blockUnder` na lava, `stopMining` só no
  começo da briga (a cerca recomeçava do zero).
- Sorte em dobro na vara de blaze (LM 22/12: "Sim"): `onLooting` vale pro `Blaze` também (a tabela que `onDrops` sorteia
  passa pelo mesmo evento).
- Mesa num poço 1x1: `wallToOpen` abre um nicho; "outra picareta" que falhou não tenta de novo por 30 s.
- `freshPick` com a meta `STRONGHOLD` (antes de sair: `onTheWay`) busca o que faltar até as picaretas somarem 140 blocos;
  a madeira dos gravetos sai junto com a das camas.
- `Trek(to, onTop)`: na viagem por cima da terra o passo dentro de caverna custa 14 a mais (`RunPath.Costs.extra`, `inCave`:
  luz do céu até 2 e terra em cima) e, caindo numa, `climbing` sobe com `outGoal` (desiste depois de 2 falhas).
- **Medido (22/12):** corrida do zero (tudo-t3): Nether 8:12, 7 varas 5:55 depois, 14 pérolas em 2:14, volta e 5 camas; travou
  no buraco. **Corrida inteira, do zero ao End, sem travar (tudo-t4, já com tudo): 40 min 44 s.** Nether com 7:05; as 7 varas
  5:14 depois; as 14 pérolas em 2:01; a volta pro portal 3:53; as camas 4:13; a viagem de 1.960 blocos **15:47** (2,1 blocos/s: é
  o que mais pesa, o próximo a melhorar); cavar, achar a sala e entrar, 2:07.
- **Caçada (protótipo, `LookoutHunt`; só o teste liga, falta o OK do LM e o comando):** aparição a cada 230 s (±10), 5 a 7
  trocas de golpe com os golpes já aprovados (`LookoutHeld`), quem dá o último vence; perdeu de vista, surge por outro
  lado (até 3 vezes); só onde o caminho chega nele, senão pelo rastro dele (`TRAIL`, o túnel que ele cavou). A 1ª onda tira
  uns 45% da vida, a 5ª uns 75% (`hard`), e ele recupera 0,5% por segundo na calmaria; o sapo nunca mata (`onDamage`),
  outro monstro pode (LM 22/12). `strike(..., answer)`: o troco na hora, colado, em 70% das mordidas.
- **Câmera de vídeo da caçada (protótipo, `HuntCamera`, só o teste liga):** a prévia 3 cortava pelo relógio (51 cortes por
  minuto) e o LM achou demais: "Passou do ponto o ritmo, ele corta para momentos sem briga ou tensão ou preparo". Agora o
  corte tem motivo (`Beat`: SIGHT o sapo surgiu, CLOSE chegando nele, HIT o golpe, HOWL o uivo); em QUIET devolve false e a
  câmera de sempre segue sem corte. Na prévia 4 a câmera de sempre perdia ele na corrida (filmava grama): entrou `CHASE`,
  uma tomada só presa nele (`follow`); os rostos ficam presos no corpo (`front`), e `noCulling` pro sapo jogado longe.
  A aproximação tem no máximo 2 planos sem golpe (`closeShots`). Na perseguição o sapo acelera depois de 5 s, até 80% a mais
  aos 13 s (`speed`, modificador temporário): levava até 45 s pra chegar, agora uns 5 a 10. Prévia 4 mandada em 22/12
  (25 e 37 cortes por minuto): **o LM aprovou o ritmo** ("Ficou (só falta mais ação mesmo, tipo mais luta entre eles), e o
  froggydude depois que usa o martelo nem deveria ficar uivando"). Isso e os dois comandos vão na 0.7.116.
- Teste: `-PrunFull=true` (do zero, câmera de criativo sem colisão, com visão noturna e sem pegar item), `-PrunEnd=D` (a D
  blocos da fortaleza do End; com `-PrunAt=x,y,z` começa ali), `-PrunFroggy=N` (primeira onda em N ticks).

**Próximo (LM 17/12: "começa a desenvolver a reta final (the end até a derrota do dragon). E em seguida um manhunt"):**
- Uma etapa por vez, com vídeo de cada (escolha do LM). Etapa 4: pérolas caçando enderman (floresta warped do Nether se
  tiver perto; senão à noite no mundo normal), camas (lã de ovelha: "Cama é prioridade"), olhos do Ender, jogar os
  olhos e seguir, cavar até a fortaleza do End, a sala do portal, encaixar os olhos, entrar. Etapa 5: o End e o dragão
  (cama explodindo no dragão pousado; arco e flecha só se achar em baú, pros cristais).
- Depois o manhunt: o FroggyDude caça o Lookout3D enquanto ele zera. Decisões do LM: se o sapo vence a briga, o
  Lookout3D **cai e levanta** (o sapo ganha a rodada, com o golpe final pro vídeo; o Lookout3D foge com pouca vida e o
  manhunt só acaba no dragão); os encontros vêm **em ondas** (o `TensionDirector`: calmaria, perseguição, ataque). O
  sapo que fica longe reaparece escondido perto (o `FroggyKeeper.spawnNear` do manhunt de hoje, que já atravessa
  dimensão); dano do sapo menor contra o Lookout3D nesse modo; o Lookout3D reage pelo que vê/ouve (foge correndo,
  torre, se fecha com bloco, lava, escudo, bate e recua, portal). A luta deve ser "mais para vídeo" (LM 16/12).
- LM 17/12: "Tu vai precisar pegar as cutscenes que o lookout3d causa no jogador e implementar com o FroggyDude e
  você versa (se eles lutarem, vai acontecer concerteza. Correr apenas não dá, precisa de luta também)". Base que já
  existe (0.7.106, `LookoutDuel`/`LookoutHeld`): os 6 golpes do Lookout3D no sapo, marreta/língua/mordida do sapo no
  Lookout3D, o braço arrancado. Falta: levantar os atos do mod do Lookout3D no jogador (javap do jar, sem copiar código)
  e fazer cada um no sapo; e as cenas do sapo no jogador (golpe final etc.) no Lookout3D. Animação nova: vídeo pro LM
  antes de entrar no mod.
- "Voltinhas" (LM 17/12: "ele pula, olha em volta daí começa de novo"): o olhar em volta virou uma olhada pros lados
  (não gira 360 a cada parada) e só a cada dois trechos na fortaleza.
- "Preso nos blocos" continua: olhar os "travou"/"caindo" de cada teste.

## Antes (30/11): fila grande do LM (25-30/11)

**0.7.101** a raiva 2 com a corrida de raiva, de quatro atrás de comida e o mortal depois de comer (vídeo e prévia
aprovados pelo LM 01/12). Raiva 2: DATA_RAGE2_RUSH (sincronizado) liga a `run_frenzy` e a cadência/poeira da fase 2 no
cliente; a disparada (+70%) vai até pegar (PIN_HOLD, SMASH, TACKLE, ARM_RIP, HEAD_GRAB, FINISHER), perder (60 ticks sem
ela de alvo, criativo, mais de 64 blocos), ela morrer ou sair, ou 60 s (RAGE2_RUSH 240 -> 1200); sem o po-po-po
(runFoursChant pula rage2Rushing). A 0.7.97 dizia que a raiva 2 já usava a run_frenzy: não usava, era a "run" de quatro.
Comida: updateLocomotion conta o alvo da FroggyFeedGoal e a ida até o banquete como caça (de quatro); FeedGoal e
FeastGoal andam a FroggyCombatGoal.huntSpeed() (antes 1,3 e 1,0). Mortal depois de comer: FroggyState.FLIP_UP (no fim da
lista), o endFeast terminado sorteia 25% (bicho) ou 50% (jogador; -PflipAlways nos testes), beginFlipUp no tick (1,6
bloco livre em cima), 37 ticks parado, animação `feast_flip` = a flexão -> o agachado do emote em 0,25 s -> o mortal.
Renascer: o `revive_flip` passou pelo `_sem_volta` (sumia ~0,15 s no chão na troca pra contorção, visto quadro a
quadro). Testado no jogo: raiva 2 (pegou em 7 s, corrida de raiva o tempo todo), vaca (de quatro, come, mortal).
Próximo: #84 Mente etapa 2, #92 comandos, #85 descrição.

**0.7.100** o giro da raiva do céu e o levantar com mortal (#80, 5º emote; prévias aprovadas pelo LM 01/12). Giro:
SkyRage.SPIN_RATE = 3,5 voltas na voz (~94°/s, o ritmo do emote, 90°/s; LM: "usa para caber certinho com o áudio
original"); meia volta a mais, como antes, ele termina virado pro mesmo lado. Mortal: `ragdoll_flip` = de bruços
(revive_lie) -> o agachado do emote em 0,25 s -> o emote do 0,1 s em diante (1,82 s); Ragdoll.GETUP 31 -> 37; o cliente
escolhe o mortal só com espaço em cima (FroggydudeEntity.ragdollFlipRoom: a caixa dele + 1,6 bloco livre, decidido uma
vez por levantar), senão o ragdoll_getup antigo. `build_anims._sem_volta`: quadro de duração zero no instante em que a
volta fecha (-360 -> 0), pro GeckoLib não desgirar a volta na troca de animação (ele pula quadro de duração zero e lê
os quadros na ordem do arquivo; conferido no bytecode do 4.4.9). Falta: o mortal depois de comer (LM 01/12: "Vai ser
aleatório (chance 2x maior para jogadores)") e conferir o fim do revive_flip (termina a -360: deve ter o giro
relâmpago).

**0.7.99** a raiva do céu com o tombo do emote (#80, 4º emote; prévia aprovada pelo LM 01/12: "Ficou incrível!"):
`sky_tip` = o começo do emote inteiro (4 s: curva pra frente, arqueia pra trás subindo 1 bloco e deita no ar;
SKY_TIP_TICKS 81 -> 80) e `sky_rise` = o loop dele (4 s, deitado respirando). O giro do loop (root_angle
"30+query.anim_time*90", MoLang) ficou de fora: quem gira é o servidor (SkyRage, ~5,5 voltas na voz; o LM aprovou assim
no vídeo). SkyRage.STILL continua 74: ele deita no mesmo ponto da voz (~3,5 s, bate com o vídeo de referência de 24/11).
Conversor `emote_conv3.py` (scratchpad): o esqueleto completo do emote (root_orbit, root_angle, leg_*_ext) e `--set
osso.canal=x,y,z` pra canal em fórmula; dá o mesmo resultado do v2 nos emotes antigos (conferido byte a byte). O arquivo
do emote foi confirmado pelo ícone da roda de emotes no vídeo do LM de 29/11. Próximo: o mortal pra levantar
do ragdoll e depois de comer (o último emote), com prévia antes.

**0.7.98** a marreta do emote (#80, 3º emote; prévia 2 aprovada pelo LM): `smash` = o loop do emote girado meio ciclo (a pancada no meio, onde o servidor e o "tai" esperam) e comprimido 2 s -> 0,5 s (mainAnimSpeed toca em dobro: um soco a cada 5 ticks); o punho desce a ~1,2 bloco (antes 0,8), no meio de quem está a 1,5. O tranco na câmera da vítima a cada pancada (LM 01/12): `ClientForgeEvents.smashKick`, no relógio do cliente (getClientStateAge, SMASH_FIRST + k * SMASH_EVERY, até SMASH_HITS, que virou public): abaixa 5°, torce 2,5° alternando o lado, vira 1°, volta em 3,5 ticks. Próximo: a raiva do céu (cai pra trás flutuando) e o levantar do ragdoll (mortal), cada um com prévia antes.

**0.7.97** a fase 2 com a contorção e a corrida do emote (#80, 2º emote; prévia aprovada pelo LM): `contort` = começo do emote 0-2,25 s (até a pose mais torta, as costas pra trás; o CONTORTING segue com 59 ticks e o último quadro segura), `contort_hold` = essa pose congelada, `run_frenzy` = o loop do emote comprimido 2,667 -> 1,2 s (0,3 s por ciclo; a raiva 2 não usava, apesar do que dizia aqui: corrigido na 0.7.101). Conversor novo `emote_conv2.py` (scratchpad): resolve cada parte do corpo pela transformação de mundo (aceita os ossos extras do emote: pescoço, ombros, tronco separado). `build_anims._adapt_keys` põe o root zerado quando a adaptada não tem. Próximo: a marreta, a raiva do céu e o levantar do ragdoll (mortal), cada um com prévia antes.

**0.7.96** a decolagem do pulo do céu (#80, 2ª parte do 1º emote; prévia aprovada pelo LM): o começo do emote (0-1,17 s) comprimido pro ritmo do vídeo (braços lá atrás aos 0,4 s), `tools/anim/adaptadas/sky_decola.json`; `build_anims` emenda: decolagem adaptada + segura a pose até SKY_LAPIS + a nossa queda desde SKY_ABRE_V. O servidor solta o pulo no tick 11 (FroggyCombatGoal.SKY_LAUNCH = 8 + MAIN_BLEND): a animação no cliente conta depois da mistura de 3 ticks. Próximo emote: Horror Chase, prévia primeiro.

**0.7.95** a corrida de quatro original (#80, 1º emote). O loop do emote foi convertido pro nosso esqueleto quadro a
quadro: o giro do corpo, que no esqueleto do emote tem outro pivô, vai pro root com a posição compensada
(o = desloc + P - R·P). Comprimido de 0,75 s pra 0,25 s (o nosso ritmo; mainAnimSpeed não mudou) e gravado em
`tools/anim/adaptadas/run.json`; `build_anims.adaptada()` carrega e passa pela rede do chão (lift). O conversor
(`emote_conv.py`) e os arquivos crus ficam SÓ no scratchpad: se a sessão cair, pedir o zip de novo ao LM. Crédito no
COPYRIGHT ("adaptadas por Claude", sem o nome da origem). Regra nova do LM (30/11, depois da 0.7.95): animação nova
só entra no mod depois que ele aprovar a prévia em vídeo; a corrida da 0.7.95 entrou antes do aviso e espera o OK dele
(se ele não gostar, voltar o `ANIMS["run"] = gallop(GALLOP, 0.25)`). Próximo: o começo do mesmo emote no `sky_drop` (braços sobem
e vão pra trás; o pulo quando os braços já estão bem pra trás; depois a nossa queda). Depois: Horror Chase (congela na
pose contorcida e corre), Worshipping (marreta, centralizada e mais rápida), Possessed (raiva do céu), Backflip
(levantar do ragdoll / depois de comer).
Respostas do LM pra Mente etapa 2 (#84, 30/11): mapa do caminho SIM; conquistas: muda o plano CALADO; perfis: o
essencial (o jeito de jogar) vale em todos os mundos, o que é do mundo (base, caminhos) começa novo em cada um;
PlayerEngine: SIM, opcional e como teste (medir o custo por tick e a RAM aqui, o LM mede o FPS). Voz no jar do GitHub:
o LM vai pôr o segredo FROGGY_VOZ_URL (link do Dropbox com dl=1); daqui o GitHub recusa (proxy).

**0.7.94** o mergulho de frente (SkyRage: setFaceYawSynced a cada tick do SKY_DIVE; na gravação da 0.7.93 o cliente
ficou a -142°, giro perdido no pacote de movimento) e com borrão leve (client/cutscene/SkyDiveBlur: carrega no pacote
RUN, força 0,25 só com ele em SKY_DIVE). Pente fino (#74) feito: NoAI salvo só o de verdade em qualquer cena (antes só no
renascer), VoiceDirector.fleeing pela velocidade do alvo do combate (FroggyCombatGoal.targetVelocity), knockback não
corta o ragdoll, canto "ABC" sem a voz não segura o canal, manhunt re-segura ele na contagem depois de um save
(Manhunt.tick) e zera WARNED_UNTIL, emboscada some só sem ninguém vendo (seenByAnyone), invasão sem esconderijo espera,
procura respeita trégua/esconderijo/comido (FroggySearchGoal.offLimits) e parte de quem viu (Mind.seenWho; lastClue
null), plano do manhunt passa pela IA Real, stop() cala o grito do pulo do céu, meltAway 1 caminho/s, cutHidden teto de
400 raios, breakBody só com dead=true (LivingDeathEvent cancelado). Testado no jogo: giro 0° no mergulho, ragdoll 11,8
blocos, NoAI=0 no meio do renascer, "can't run" fugindo e calado parado, morte de verdade em 57 cacos.
Emotes (#80): o ticket do Essential fechou pedindo SEM o nome Essential e com a assinatura do Claude; o LM mandou
cosmetic-cache.zip (só no scratchpad, nunca no repo). Achados os arquivos de Worshipping, Horror Chase, Backflip e
Knuckle Running; o do Possessed é provável (conferir com os vídeos do LM). Se a sessão cair, pedir o zip de novo. Crédito: "adaptadas por Claude" (a conversão), sem dizer que criou; nomes das animações de antes. Borya (#84): mod
"mcfriend" de Fabric 1.21.1, All Rights Reserved: só referência de comportamento, nada de código/modelo/som/fala dele.

**0.7.93** mergulho da raiva do céu (LM 30/11): chega em ~1 s (SkyRage.DIVE_TICKS 20, velocidade 1,2-5 blocos/tick); a
onda é de través na linha do mergulho, seno de ±2,2 blocos a cada 5 ticks (WAVE_A/WAVE_T); a mira trava a
max(5, velocidade x 6) blocos (LOCK_TICKS), pra o desvio continuar com ~4 ticks. Emotes do Essential (#80): autorizado
por escrito por um gerente do Discord oficial do Essential ("I authorize you to use it only for the mod"); sem o
patcher. Pedi ao LM a pasta essential/cosmetic-cache do celular (os emotes chegam do servidor deles e ficam ali,
AssetLoader: cosmetic-cache/<c0>/<c1>/<resto do checksum>), sem o resto da pasta essential (conta Microsoft). Crédito ao
Essential no COPYRIGHT; por dentro, os nomes das animações de antes. Pente fino (#74): os 2 revisores pararam no limite
de 5 h da conta (voltou 18:10 UTC); retomar com SendMessage. Mente etapa 2 (#84): 4 perguntas mandadas ao LM.

**0.7.92** raiva do céu: a subida (SKY_RISE, durante a profecia) ficou lisa, sem a onda (SkyRage: ny = b.y); a onda só
no mergulho, como antes (LM 26/11). Falta do #85: só a descrição da página do mod (no fim de tudo, depois do resto).

**0.7.91** morte lego (Revive.tryStart: a 1ª morte de cada vida sempre renasce, FroggydudeEntity.revivedOnce salvo no
NBT "RevivedOnce"; as seguintes 35%/75% como antes) e a morte de verdade em cacos (die() manda BloodFx.breakBody dele;
ModelCapture aceita o GeckoLib só do FroggyDude: 16 cubos -> 63 cacos). Falta do #85: raiva do céu sem ondas na subida,
descrição da página (no fim de tudo).

**0.7.90** o som novo do LM (28/11, vídeo b5a2260d do TikTok: "AAAAAH!" + "Give me your body!"; Demucs, -15,5 LUFS):
o grito virou VoiceLine.POUNCE_SCREAM (VoiceSituation.POUNCE, FroggydudeEntity.onPounceLaunch: no ar, no bote em cima
de jogador; emboscada sempre, bote comum 2 em 5; o PIN/marreta que vem depois corta) e a fala o GIVE_ME_YOUR_BODY_4
(4ª do PIN). Só com a voz no jar; zip novo FroggyDude-Voz-0.7.90.zip pro segredo FROGGY_VOZ_URL. Falta do #85: morte
lego 100% na 1ª, raiva do céu sem ondas na subida, descrição da página (no fim de tudo).

**0.7.89** teleporte nunca visto (FroggyKeeper: Sight.HIDDEN sem cair pro ANY e fora da vista de todos,
visibleToAnyone; bringNear escondido só com ninguém vendo, seenByAnyone; o ir embora e a emboscada também). Cenas em
que aparecer é o susto ficam (beco, cama, vislumbre, "I see you").

**0.7.88** autocorreção (FroggyCombatGoal.lateWatch/lateAct: 25 s sem chegar mais perto, caçando de verdade = muda o
caminho; +20 s = sai escondido pra trás dela, FroggyKeeper.findHiddenFromAll, só sem ninguém vendo, 1 por minuto;
FroggydudeEntity.watchdog: travou de novo até 45 s depois do destravar = reloadAi, salva e põe de volta o mesmo
FroggyDude do zero; `/froggydude travar` pra testar). Falta da etapa 2: mapa de "como ela chegou ali", perfis,
teleporte sempre escondido e com motivo (as cenas antigas), reagir às conquistas, o plano de zerar antes dela.

**0.7.87** tutorial no chat (world/Tutorial: 3 s depois de entrar, sem manhunt e sem ele no mundo; comando clicável
SUGGEST_COMMAND; "mundo" com dica conforme a invasão; froggydude.tutorial.*); invasão sorteia 5 a 10 (era 4 a 10).
Começo da Mente etapa 2 (#84, LM 25/11). Falta dela: autocorreção ("demorando demais" → muda o caminho → sai
escondido; parado 1 min → recarrega), mapa de "como ela chegou ali", perfis, teleporte sempre escondido e com motivo,
reagir às conquistas, o plano de zerar antes dela (comer o dragão).

**0.7.86** a tela anti-trapaça no idioma do jogo (froggydude.trapaca.linha1/linha2 em pt_br, pt_pt e en_us; LM 30/11:
Invincible continua travando, mensagem "pelo idioma do jogo"). Animações (#80): os emotes do Essential NÃO são
extraídos (são da Essential, vários pagos, o patcher destrava o pago, o repo é público); refazemos pelo vídeo, como
sempre. Pedi pro LM gravar os 5 emotes de lado (e de frente), boneco grande, do começo ao fim; ordem proposta: Knuckle
Running, Horror Chase, Worshipping, Possessed (junto da raiva do céu sem ondas na subida, #85), Backflip.

**0.7.85** tela anti-trapaça (integrity/ModsDeTrapaca + client/trapaca: mod de trapaça instalado = toda tela vira a
TrapacaScreen, preta, "Odeio trapaças, que tal jogar limpo? / Humano." em vermelho 2x, sem botão, sem Esc, sem música;
o anti-porte vem antes). Ids lidos nos jars de verdade: adaptationwheel, mahoragawheel, mahoraga_mod, mahoraga,
mahoragarebuild, viltrumitecore, viltrumiteflight, turtles_viltrumites, invincible_craft, invincible_inc; variante nova
por "mahoraga", "viltrum", "adaptationwheel", "wheelofadaptation" no id ou no nome. Teste: jar falso lowcodefml com o id
viltrumitecore em run/mods (scratchpad/viltrumite-falso-teste.jar; tirar depois) ou -PtrapacaTeste. LM 30/11: depois
disso, **as animações** (#80, os emotes originais do Essential), antes do resto da fila.

**0.7.84** o "corta caminho e espera" do manhunt (FroggyCombatGoal.tickCut/startCut/cutHide: ela fugindo, ele de 8 a 40
blocos atrás; esconderijo marcado de 24 a 56 blocos na frente dela a até 6 do rumo; só vai se chegar e se acomodar
antes de ela estar a 14 blocos (cutRunBpt = caca_blocos x 0,9, caminho x 1,1); canto tapado pela conta do ClientSight de
18/12/7 blocos antes, com folga 0,4; vai por fora (12 de lado), por trás do canto e encosta com o MoveControl; esperando,
bote a 7 blocos; desiste se ela muda de rumo, vê ele de verdade, não dá tempo, passa longe ou 12 s; 2-2,5 min entre um e
outro). HuntPlan.trail lê o terreno 36 blocos na frente dela depois de solto (4 pontos/tick; lista cheia troca o mais
longe). Enquanto corta caminho: holdsTarget (não larga o alvo), sem susto e sem emboscada por trás, diretor de voz cala
as falas soltas. `/froggydude cortacaminho` (admin) arma na hora. Teste: corta_dp (scratchpad; a mata é plantada no
#t 100, depois que o mundo carrega, com renderDistance 9), minimapa visto de cima no vídeo. Fila: tela anti-trapaça
(#83), Mente etapa 2 (#84), #85, emotes (#80), pente fino (#74), comandos /manhunt /survive /summon FroggydudeMC (#92).

**0.7.83** diretor de voz (entity/voice/VoiceDirector: veta fala fora de contexto pelo que a frase diz; o "I see you /
can't hide" só com ela escondida: agachada, escuro, lugar fechado, mata ou sumida; RealTactics e JumpScare só escolhem
a cena quando a frase cabe; vetos no /froggydude pensamento e no `/froggydude diretorvoz`). O grito do pulo do céu é
cortado no pouso (onSkyLand). Fila: o "corta caminho e espera" (LM 30/11) e o resto.

**0.7.82** o "tai tai tai" em 2 variantes (LM: "os sons novos são variantes"): smash_chant_1 = só o vídeo 1
(17 sílabas + 7 de novo), smash_chant_2 = só o vídeo 2 (12 x 2); zip da voz atual: **FroggyDude-Voz-0.7.82.zip**.
A câmera "virando pro lado errado" nos clipes era do teste (tp com rotação a cada tick); nos testes, só a posição.

**0.7.81** nos 45 s ele volta a só encarar (LM: o agachar farejando parecia bug); o mapa e o plano seguem por baixo.
Próximo (LM escolheu 30/11): **"corta caminho e espera"**: quando ela foge na frente dele, ele adivinha o rumo, corre
fora da vista até um esconderijo marcado na frente dela e espera; passou perto sem ver = bote (uns 2 min entre um e
outro); mudou de rumo ou viu ele = caça normal. Precisa o HuntPlan seguir mapeando em volta dela depois de solto.

**0.7.80** manhunt: nos 45 s ele mapeia e planeja (world/HuntPlan: lê o terreno em volta de cada jogador um pouco
por tick; à vista ele olha os lugares, agacha farejando e encara cada um; na soltura escolhe quem caçar primeiro e o 1º
ataque pelo terreno: mata = some da vista e emboscada; céu aberto = pulo do céu; embaixo da terra = some no escuro e o
susto; segredo, só no /froggydude pensamento). Decisões do LM (30/11): perto/olhando/farejando; planejar quem caçar,
esconderijos/atalhos e o 1º ataque; plano secreto. **Falta: usar os esconderijos/atalhos marcados durante a
caçada inteira (ver o "próximo" acima).** Marreta emenda no comer vivo (SMASH_PIN_SPARE). FroggyKeeper.groundAt: com o jogador embaixo da
terra, procura o chão perto da altura dele primeiro. Teste: `CLEAN_DATA=1` no run_trace.sh (scratchpad) limpa o
froggydude.dat do mundo de teste (patch_data.py: sem diretor de tensão, entrada já vista).

**0.7.79** o "tai tai tai" da marreta com o áudio original (2 vídeos do LM 29/11, só a parte da marreta): 2 emendas de
6 s com 24 sílabas a 4/s (o ritmo dos socos, SMASH_EVERY 5), um som só (froggydude.smash_chant, pré-carregado) que
entra no 1º soco e para no fim da marreta (FroggydudeEntity.onSmashHit/endSmashChant e uma rede de segurança no
tickVoiceClock); sem o "give me your body" nem as falas de "em cima" na marreta; sem a voz no jar, o jeito antigo
(ModSounds.voicePack()). Zip da voz da época: FroggyDude-Voz-0.7.79.zip (substituído pelo 0.7.82).
(O achado da marreta que não passava pro comer vivo foi consertado na 0.7.80, com o OK do LM.) **0.7.78** manhunt: imune nos 45 s, aviso amarelo, -5 s da contagem por golpe.
Fila nova (30/11, por ordem de pedido, depois do resto): comandos `/manhunt` (caçada até o dragão), `/survive` (5 dias)
e `/summon FroggydudeMC`.

**0.7.77** raiva 2 com 13 s parado (as 2 gravações de referência são do mesmo vídeo do YouTube, 3:26 e 3:41; comparado
lado a lado). **0.7.76** pulo do céu com o áudio original inteiro (um clipe de 4,6 s com o vento, começando no agachar
como aviso, sem cortar no pouso, "na cabeça" do alvo); um agente comparou o original com o nosso (LM pediu um só, pra
economizar). **0.7.75** anti-porte: lista SHA-256 de cada classe/arquivo dentro do jar (tarefa gradle `integridade`,
finalizer do reobfJar), conferida no jogo (integrity/Integridade); alterado = tela preta com o texto do LM e campo de
código (client/porte); o código só existe como PBKDF2 com sal; libera só aquela instalação (marca em config/); jar
ilegível não trava; fechar o jogo funciona. Testar com `-PintegridadeJar=arquivo.jar`. COPYRIGHT.md (raiz e mod) e
cabeçalho de direitos autorais em todos os .java. Zip da voz atual: FroggyDude-Voz-0.7.76.zip (o LM precisa trocar no
link do FROGGY_VOZ_URL).

**0.7.74** sons novos (vídeos do LM 29/11; os .ogg no pacote de voz, fora do Git): pulo do céu com "raratatato!" ao
pular e grito da queda a partir do topo, preso nele e cortado no pouso; "po-po-po" galopando rápido na fase 1. Lição: o
servidor só manda som pra quem está a 16 x volume blocos na hora; som que começa longe (lá no alto) precisa de volume
alto e a queda de volume fica no sounds.json. Zip novo da voz (FroggyDude-Voz-0.7.74.zip) mandado pro LM trocar no
link do segredo FROGGY_VOZ_URL. **0.7.73** o "A, B, C..." só quando ela está há 15 s sem ver ele, ele não corre, fora
do manhunt e em lugar que dá medo (escuro, mata fechada, corredor); `-PabcTest` pra testar sem esperar.

**0.7.72** resistência (FroggydudeEntity.resist): vida 500; golpe que mataria de vida cheia anulado + ragdoll +
adaptação salva no mundo (aquele golpe passa a tirar no máximo 30); golpe acima de 60 vira 60 (1,1% passa, a sorte do
"98,9%"); transformado ignora 30%; machado = 5; bala na fase 2 lasca a vida sem gemido nem empurrão; escudo arrancado e
jogado de lado (FroggyHits.onShield; ele não contorna mais o escudo do jogador); fôlego infinito; bicho do mar não é
comida. Fila (29/11): manhunt 45 s mapeando (golpe tira 5 s, sem imunidade, aviso do dragão), tela anti-trapaça (Wheel of
Adaptation e variantes), Mente etapa 2, lego na 1ª morte, raiva do céu sem ondas na subida, som novo b5a2260d,
descrição da página, emotes do Essential, pente fino.

**0.7.70** vozes (canal único de verdade: fala de morte x profecia, grito inteiro, cenas caladas, alfabeto, fala
atrasada). **0.7.71** caminho (segue o rastro dela ao empacar: Scent.route + FroggyCombatGoal.followRoute; subir; porta
antes da parede; faro não trava atrás de muro), armadura (FroggyHits), sapos, teia, gelo, estalactite. Dúvida aberta com
o LM: a raiva 2 "sincronizada com o áudio original" (os vídeos de referência só têm o pessoal falando; propus ~13 s).

**0.7.69** consertou as regressões da Mente (LM 25/11: "parado do nada", "no manhunt anda como mob normal"): o combate
volta a cuidar da caçada (a 0.7.68 travava ele quando não via o alvo), perdeu de vista 8 s = faro pelo caminho dela,
manhunt sabe o lugar exato (bússola do Dream, decisão nova do LM), sem espreita nem susto de longe no manhunt, espreita
curta fora dele. Ferramenta: `[FROGGYTRACE]` (uma linha por segundo com `-Dfroggydude.debug`). Pendentes do LM (25-29/11),
na conversa: os 45 s do manhunt (mapear/planejar; golpe tira 5 s), ~~vida 500 e resistências~~ (feito na 0.7.72),
ferramentas de agente (mapa de por onde o
jogador entrou + outras), autocorreção, perfis por jogador, plano de speedrun dele com o toast, tutorial no chat, tela
anti-trapaça, desmontar tipo lego na 1ª morte, raiva do céu sem ondas na subida, som novo (vídeo b5a2260d), as
animações ORIGINAIS dos emotes do Essential (Worshipping = marreta, Horror Chase = contorção, Knuckle Running = pulo +
corrida de quatro, Possessed = raiva do céu, Backflip = levantar) e a descrição nova da página do mod.

## Antes (24/11): a Mente do FroggyDude (IA "consciente")

Plano, pesquisa e decisões do LM em `PLANO.md`, seção 13. **Etapa 1 feita na 0.7.68** (pacote `mind/`: Senses, Belief,
Hearing, Mind; `entity/ai/FroggySearchGoal`; faro honesto; manhunt com bússola; `/froggydude pensamento`). Falta testar a
audição isolada no jogo. Próximo: etapa 2 (um pensamento por vez com motivo, sorteios viram consequência, falas com contexto).
Depois: pente fino (revisores só leitura; o LM pediu para usar poucos agentes por causa da cota).

## Fila do LM (23/11), na ordem sugerida; os vídeos de referência ficam só no scratchpad

1. ~~Grito novo de correr da fase 2~~ (feito na 0.7.46).
2. ~~Sons "A, B, C..."~~ (feito na 0.7.46: canta escondido, fora da vista).
3. ~~Bote com ragdoll~~ (feito na 0.7.48): câmera fixa no chão, ele pula em ti, tu voa mole ~1,5-2 s visto de fora e
   corta pra marreta (1 em cada 3 botes; sem "Hey, monkey man").
4. ~~Ele se esconder do jogador em floresta fechada~~ (feito na 0.7.54: a emboscada, graveto/fala atrás, olhou = pulo).
5. ~~Jumpscare sem saída~~ (feito na 0.7.58) (LM 23/11): beco (corredor 1x2 do Nether, buraco) onde nada que ele carrega cava a
   tempo; ele espera atrás da curva, sai gritando na cara e corta pra tela de morte preta (só "Você morreu!" e os botões).
6. ~~Raiva/depois de morrer~~ (feito na 0.7.62: SkyRage, `/froggydude ceu`) (2º vídeo, MediaFire 13:44, 33-45 s): sobe flutuando alto no céu (um pontinho), mergulha
   reto e muito rápido em cima de quem caçava (a tela enche), levanta na pose "()" da raiva e já parte pro próximo
   ("Who's next?"; a fala não entra); ~10 s; aviso tipo conquista "RUN FOR YOUR LIFE!!!! NOW!!"
   vermelho com sangue escorrendo; fôlego infinito pro jogador até acabar.
   Decidido (LM 24/11): acontece **quando ele morre**. Na 0.7.63 (LM 24/11, 2º vídeo de referência com a voz de
   "profecia" dele): fica reto, tomba de costas, deitado de barriga pra cima (tronco e cabeça retos, membros pendurados),
   sobe um pouco e gira ~5,5 voltas durante a voz (~17 s); aí dispara pro céu e vem o aviso. O mergulho virou
   **desviável** (LM: "não matar logo de cara, ficaria injogável"; escolheu sombra + desvio): sombra no chão 1,5 s antes,
   quem sai dela (3 blocos) escapa e ele bate no chão (cratera) e fica tonto ~4 s; quem fica, morre. Na 0.7.64 (LM 24/11, vídeo do deserto) a sombra
   saiu: sobe e mergulha EM ONDA (3-4 blocos subindo e voltando), lá em cima fica na frente dela, a 5 blocos trava a
   mira; pegou = cara + câmera tremendo + vermelho subindo + morte; errou = cratera + tonto. Na 0.7.65: sobe DURANTE a voz,
   1,2 s parado, grito novo (o "UHHH" do vídeo do LM, esticado) no mergulho; até 5 blocos ele mira onde a pessoa vai
   estar, a 5 blocos trava (só mudar de rumo ali salva).
8. ~~"Rage 2"~~ (feito na 0.7.47; na 0.7.48 trocas de 1,7 s e trava na pose da bancada) (vídeos 23/11 14:33): extremamente louco, se contorcendo em várias POSES diferentes trocadas de repente (sem
   animação entre elas, bem rápido) e termina na pose final da raiva. Medir pose por pose, quadro a quadro.
7. ~~Sistema de fuga~~ (feito na 0.7.67): adrenalina (3 corações ou menos + ele a 10 blocos: 4 s rápido, depois cansa;
   90 s), empurrão (bater no bote no ar, perto: jogado pra trás, tonto 2 s), isca (carne jogada: 3-5 s comendo; 30 s).
- ~~#35 física dos pedaços desligável~~ (feito na 0.7.61): `pedacos.fisica = false`, caem retos e param.
9. ~~Pilar de blocos~~ (feito na 0.7.52) (LM 23/11): o jogador sobe num pilar e quebra os de baixo, e ele não alcança. Decidido pelo LM: ele
   faz uma varredura pra achar onde o jogador está, recua, dá um pulão e derruba (sempre com o bote com ragdoll).
10. ~~Raiva 2 v3~~ (feito na 0.7.49) (LM 23/11): poses quadro a quadro bem detalhadas, borrão durante as trocas, som original só do
    FroggyDude (vídeo 9ed81736, 5,78-7,40 s), animação com a duração do áudio.
11. ~~Bote com ragdoll v2~~ (feito na 0.7.51) (LM 23/11): o boneco ficou duro; câmera fixa atrás antes do pulo, ragdoll mole de verdade
    junto com o FroggyDude, caindo do lado da vítima.
12. ~~Fim da raiva 2~~ (feito na 0.7.57) (LM 23/11): "se o jogador continuar perto, ele pula direto no jogador em velocidade
    absurda e já arranca o braço"; longe: o grito de correr e a disparada a toda velocidade, sem parar no meio.
13. ~~Contagem do manhunt~~ (feito na 0.7.66) (LM 24/11): de 30 pra **45 s** antes de começar; nos últimos 5 s a cor do número muda: 5 amarelo,
    4 um tom levemente mais vermelho, 3 vermelho claro, 2 e 1 vermelho escuro.
- Feito na 0.7.44 (não commitado): TLM, portas, barco, destravador, nome FroggyDudeMC, entrada, easter egg.

## Os dois mods

| mod | pasta | versão | estado |
|---|---|---|---|
| Froggydude (a IA) | `froggydude-mod/` | 0.7.47 | 23/11: raiva 2 (poses trocadas, 25 s parado no "()", "FUJA! AGORA!"); grito novo correndo na fase 2; canta o alfabeto escondido; entrada com a pose e o uivo do vídeo. 22/11: as maids do Touhou Little Maid protegidas (pedido do time do TLM): opção "Touhou Little Maid: gore", desligada por padrão = ele não ataca/come e sem sangue/pedaços nelas; ligada = normal. Jogador com YSM igual. A armadilha de portas soltas: preso meio segundo numa porta (aberta ou fechada), ele arromba (sem mobGriefing, pula pra fora). Cutscene de entrada (1 vez por mundo: surge parado na pose olhando, "entrou no jogo", corta pra câmera baixa e uiva pro céu). Preso no barco/carrinho: arrebenta e segue. Nome "FroggyDudeMC" (entidade e chat). Destravador do "fica quieto e nem teleporta" (30 s parado sem motivo com gente perto: larga tudo e volta a caçar; escreve "[FROGGYDEBUG] destravei: ..." no log com o que prendia). Easter egg: o FroggyDudeMC de verdade recebe uma vez na vida "Vamos ver quem de nós dois sai vivo dessa... Impostor.". Bedrock abandonado (LM: "muitos bugs") e apagado. 17/11: a morte do anti-trapaça com tela própria, por cima de mod de tela de morte (o "Death screen FNAF" do LM fazia o chiado ficar em loop sem a mensagem). Antes, 0.7.42: o anti-trapaça ("Trapaças?" na tela de criar mundo, Não por padrão: quem entra no criativo/espectador vê o vídeo do FroggyDude em 60 qps com som e morre com "Eu odeio TRAPAÇAS", sem renascer nunca mais; o vídeo vai no jar pelo pacote da voz) e a IA dinâmica, etapa 1 (só na IA Real: as vontades fome, raiva e tédio e o decisor que escolhe a cada 0,5 s entre caçar, tocaia, comer, a vila, fugir pra curar e explorar; comando `/froggydude vontades`). Antes, 0.7.41: a cutscene jogável da cabeça (no fim da raiva ele monta em ti e puxa a cabeça com o rugido; o alerta vermelho em cima da hotbar pede 1 tiro, 2 golpes de espada ou 3 socos; se soltou, ele voa no ragdoll; não deu, ele arranca a cabeça com a cena da zebra só da cabeça). A 0.7.40 (o ragdoll do tiro, a raiva "()" e as falas novas) e as anteriores estão no `NOTES.md` |
| BecomeLM (tu vira o Froggy, só pra gravar) | `becomelm-mod/` | 0.8.0 (rede "13") | 18/11: 0.8.0 voar longe na explosão. 0.7.2 correções da 2ª revisão (cabeça). 0.7.1 toco no ombro, aviso da cabeça traduzido. 0.7.0 cansado e arrancar a cabeça (cutscene jogável). 0.6.1 correções do pente fino (lava só transformado, mergulho do teto, braço, comer vivo, sair no meio, raiva, arma). 0.6.0 roubar e comer a arma (mordendo a mão). 0.5.0 arrancar o braço (jogador) / comer vivo na flexão (bicho) e o teto (pendurar e mergulhar). 17/11 0.4.0: a roda de ações (estalar o pescoço, raiva "()"), igual ao Become HIM.... 03/11: pulo super alto novo + tremida da marreta (0.3.6); parado no galope com as pernas retas "||" (0.3.7); câmera "Da vítima" na marreta igual ao vídeo do LM (0.3.8); nado do vídeo, galope por cima da lava sem fogo e a tremida de quem bate em 1ª pessoa (0.3.9) |
| Become HIM... (público: tu vira o Froggy, com a língua) | `becomehim-mod/` | 0.6.1 (rede "6") | 18/11: 0.6.1 o ícone (e a licença sem acento quebrado). 0.6.0 voar longe na explosão. 0.5.2 correções da 2ª revisão (cabeça: item deitado, pontos, espera, cancelar; chicote). 0.5.1 toco no ombro, aviso da cabeça traduzido, README (EN/PT) e descrição pra lançar. 0.5.0 cansado, arrancar a cabeça (cutscene jogável), chicote e puxão da língua. 0.4.1 correções do pente fino (lava só transformado, mergulho do teto, braço, comer vivo, sair no meio, raiva, arma). 0.4.0 roubar e comer a arma (língua). 0.3.0 arrancar o braço (jogador) / comer vivo na flexão (bicho) e o teto (pendurar e mergulhar). 0.2.0 a roda de ações (estalar o pescoço, raiva "()"). 0.1.0: nasceu da cópia do BecomeLM 0.3.9 com ID/pacote/canal próprios (instala junto com o BecomeLM); no lugar da mordida que segura, a língua do FroggyDude: pega e ergue, puxa e morde, arremesso de 40 blocos (testado no jogo). Sem sons do FroggyDude. Próximo: gomos de ação na roda e as animações que faltam (nos dois mods) |

Detalhes de cada versão: `froggydude-mod/NOTES.md` e `becomelm-mod/NOTES.md`.
O plano grande da IA: `PLANO.md`.

## Regras do LM (valem sempre)

- Perguntar antes de aplicar mudança no mod. Uma coisa por vez.
- Perguntar sempre que tiver a menor dúvida. Pode decidir sozinho, mas avisando e dando atualização constante.
- Push só na branch `claude/froggydude-mod-research-pxrwch`. PR só se o LM pedir.
- **O repositório é público.** A voz e os sons originais do FroggyDude e os sons do LM (Voicemod, o do vídeo que ele editou no CapCut) **nunca** entram aqui. Vão só no pacote de sons pessoal dele. Som livre (CC0) pode ir dentro do mod.

---

## Pedido grande do LM (29/10): animações bem mais próximas da original

O LM quer que o FroggyDude do mod tenha animações **bem mais próximas das do FroggyDude original**.
Exemplo dele: **ele comendo os restos de um player** (o monte de pedaços).

- É complexo, então **o LM vai ajudar** (vídeos, tempos, tela do celular) e quer que eu **pergunte, peça e
  tire todas as dúvidas** antes de mexer. Uma coisa por vez, com OK dele.
- **02/11: a 1ª ficou pronta, o comer em "flexão"** (0.7.17 e BecomeLM 0.3.4). O jeito que funcionou:
  1. medir o vídeo quadro a quadro (cabeça, costas, braços e pés separados, com grade);
  2. ajustar o esqueleto até a réplica bater com o vídeo sobreposto;
  3. o LM aprova a réplica em vídeo **antes** de ir pro jogo;
  4. testar no jogo e comparar de novo.
  Os números ficam em `FLEX` no `froggydude-mod/tools/anim/build_anims.py`. Pra medir vídeo: skill `process-video`.
- **Próximas (pedido do LM, 02/11):** ~~corrigir a animação de **pulo**~~ (feito 03/11, abaixo) e a de **uso da língua** com o mesmo jeito.
  Também: **nadar** na água, **correr de 4 por cima da lava** e a **marreta com os dois braços** (VS Grox 2:27-2:33).
  Uma de cada vez, na ordem que o LM escolher. (03/11: pulo, parado de 4, martelo visto pela vítima, NADAR e LAVA
  feitos; falta a língua.)
- **Nadar + lava: FEITO 03/11** (IA 0.7.22 + BecomeLM 0.3.9). Nado medido a 60 qps com grade no How many days
  1:52,95-1:53,57 (só o FroggyDude): o "dardo" do LM, pernas juntas batendo pra cima e pra baixo, o corpo gangorrando
  no quadril, braços retos à frente na altura da cabeça, 0,62 s; o outro jogador nada no ritmo do jogo (1,2 s), então o
  vídeo não é acelerado. IA: nada em 3D atrás da vítima (~12% mais rápido, acelera com a distância e com o tempo),
  barco (língua / quebra / pula em cima e afunda). Lava: a IA já ia pela lava (IA Real); agora ~15% mais lenta. No
  BecomeLM: deita nadando; pisa e galopa por cima da lava, imune a fogo só ali (o pé do "em pé na lava" fica dentro
  dela e o jogo põe fogo no servidor e no cliente), ~15% mais lento.
- **Tremida de quem bate no BecomeLM em 1ª pessoa: FEITO 03/11** (0.3.9, o LM escolheu "1ª treme, F5 igual"): o
  mesmo chacoalhão da 3ª pessoa; medido no jogo (parado ~0 px/quadro, martelando 10,6, some depois).
- **Marreta: FEITA 02/11** (BecomeLM 0.3.5 + IA 0.7.18). Medida no VS Grox MANHUNT 2:27-2:33, réplica aprovada pelo LM,
  pose nova no `sky_smash` (`becomelm-mod/tools/make_anims.py`). No BecomeLM: som de crítico em cada pancada (em pé e
  montado; o empurrão que derruba não), 1 em 5 pancadas 1,5x, tremidinha em 1ª pessoa em quem bate e em quem apanha.
  Na IA: o "tai" de cada soco no mesmo tick do punho (24 de 24 no teste). Testado no jogo: crítico no mesmo quadro do
  punho ou até 1 tick depois; a tremidinha de quem apanha precisa de 2 jogadores (o LM confere).
  ~~Em aberto: a pose em "V invertido"~~: resolvido em 03/11, era o pulo do céu (o "/\\" do LM era o "\\ /" do braço
  de zumbi; o app dele esconde a barra invertida).
- **Pulo do céu: FEITO 03/11** (IA 0.7.19 + BecomeLM 0.3.6, aprovado pelo LM: "tá ótimo já"). Réplica do VS AJTHEBOLD
  (Every Opponent 29:48 de frente e 29:51 de baixo) medida por **sobreposição**: o boneco do `preview.py` desenhado por
  cima do quadro do original e os ângulos ajustados até a silhueta cobrir a dele (queda 77-89%). Ameaça (braços pelos
  lados até um V, grito), agachada com as pernas retas e em pé "||" (andam pra frente com `leg_pos`; o `rig.py` agora
  lê a posição da perna), um braço antes do outro, decola de braço de zumbi "\\ /", cai com a perna direita pra frente
  e a cabeça balançando de leve. Testado no jogo no mod da IA (ele parado, `DebugAnim` + `-PanimSlow=0.1 -Pcapture=1`,
  de frente e de baixo). Lições: com o braço pra frente o giro Z só torce o braço, quem abre pro lado é o Y (`arm_ry`);
  numa vista só, braço de zumbi e braço meio levantado (e perna pra frente ou pra trás) dão o mesmo contorno, então
  perguntar ao LM. **Falta testar no jogo:** o pulo no BecomeLM, o dano de cada soco do esmagamento da IA e a tremida
  da marreta (quem bate, em 3ª pessoa).
- **Martelo visto pela vítima: FEITO 03/11** (IA 0.7.21 + BecomeLM 0.3.8; o LM viu a gravação no jogo: "Perfeito!").
  Vídeo do LM (Screenrecorder de 03/11, 7,9-10,6 s): ele de joelhos na frente, a câmera parada olhando pra cima.
  - IA: preso, a câmera fica parada 31° pra cima (o horizonte do vídeo) e ele a 1,5 bloco. O martelo foi encaixado pelos
    PONTOS e TAMANHOS medidos na grade (mãos, punhos, cabeça, ombros) + silhueta, câmera única pros 2 quadros: em cima,
    braços pra cima um de cada lado da cabeça; na pancada, tronco ~50°, a cabeça dobrada e os braços FECHADOS, o punho
    no canto da tela só pela perspectiva. Lição: só a silhueta dava pose sem sentido (cobre a mancha com as partes erradas).
  - BecomeLM: a câmera "Da vítima" martelando fica parada no chão a 1,7 bloco, olhando 33° pra cima. O martelo é o de sempre.
  - Teste: `DebugAttack:"SMASH"`, `doMobSpawning false`, `irritado_chance = 0` só no `run/config` durante o teste e o
    jogador a 5 blocos na frente dele (`/execute at @e[...] rotated ~ 0 run tp @s ^ ^ ^5`). Começar com o jogador EM
    CIMA do chão: 0,1 bloco dentro dele, preso, ele afunda pela terra e a tela vira a textura da terra por dentro.
- 02/11: o LM liberou o commit "na próxima atualização" - a 0.7.18 e a 0.3.5 (parede + marreta) foram juntas pro GitHub.
- **Subir parede de 4 no BecomeLM (02/11, pedido do LM):** galopando reto pra parede ele sobe a 10 b/s (Grox 3:29) e
  passa por cima da beirada (`LmWallClimb` + o mixin do `onClimbable`/`travel`). Testado no jogo: pousa no meio de um
  pilar 1x1 e fica; soltou no meio, para e escorrega; agachado, segura; as câmeras de cinema não entram mais na parede.
  Lição: o `zza` lido no evento do tick do jogador é o do tick anterior (o jogo lê os botões depois, no `aiStep`);
  pra reagir ao botão no mesmo tick, entrar no começo do `travel`.
- Lição do 02/11 (vale pra qualquer animação em loop com som/dano marcado): o GeckoLib perde um pedacinho a cada
  volta do loop e começa a contar depois da mistura (3 ticks). Pra som e animação andarem juntos, o servidor e o
  cliente contam o MESMO relógio pela idade do estado e o cliente prende a animação nele (relógio de fora do
  controlador: `FroggydudeEntity.pushupAnimTicks`, `LmPileRhythm` no BecomeLM). Goal sem `requiresUpdateEveryTick`
  só roda de 2 em 2 ticks.

## Próximo passo (27/10): "in your world" - tudo decidido em `TAREFA.md`

O LM respondeu as caixinhas em 27/10 e o plano está em **`TAREFA.md`** (chegada entre o dia 4 e o 10,
sinais 1-2 dias antes fora da vista, LAN falsa, caça direto, some e volta quando mata, o "EU QUERO SEU
CORPO! Sniff sniff sniff..." no chat quando o jogador se esconde, e o "NAO! MERDA! Ah... Vá se ferrar"
quando o dragão morre). Junto: transformação do nada rara e na hora certa, menos língua e mais bote.
Depois: BecomeLM. Pra continuar: `/implementar continua`.
**27/10 (noite), v0.7.16:** a chegada já está feita e testada no jogo (opção, dia sorteado, LAN falsa, "entrou
no jogo", caça, some 4 min, fim no dragão). Faltam os sinais antes da chegada e as falas no chat pelo lugar
onde o jogador está (o cheiro) - ver "Registro da implementação" no `TAREFA.md`.

A 0.7.15 (no GitHub, commit b9f47b5) foi medida no jogo antes x depois - números no `froggydude-mod/NOTES.md`.

## Som dos ossos (#160): o LM escolheu o 5

Em 26/10 o LM ouviu os 6 candidatos e escolheu o **5**: o meu misto (CC0) + os ossos do
"MINECRAFT BUT I'M THE HORROR MOD" no pente fino, meio estourado.
- Dentro do mod vai só a parte livre (o misto CC0, meio estourado).
- A versão completa (com o horror mod, que é do FroggyDude) vai no pacote pessoal BecomeLM-Sons.
- Usar na transformação (`crack_seq`/`crack`) e nas costelas da finalização (o estalo 6 é o modelo).
- **No pacote pessoal desde 26/10** (`BecomeLM-Sons.zip`, mandado pro LM):
  - `contort` = o 5 inteiro com 0,1 s de silêncio na frente. O mod toca no tick 8 e o 5 foi montado pra começar no tick 10.
  - `crack_seq` vazio.
  - `crack` = 6 estalos de 0,28 s no estilo do 5. Compridos (0,9 s) viravam um crec-crec sem parar no "torto", porque tocam a cada 0,4 a 1 s.
  - Testado no jogo: o som gravado bate com o 5 (correlação 0,85).
- Dentro do mod (a versão CC0) ainda não: entra junto com a parte 2 da finalização.

Descobertas:
- O crec-crec do horror mod é a voz dele (gemido de dor rangido). O removedor de voz (Demucs) jogou tudo pra "voz", então o pente fino separa tom (gemido) de batida (estalo). O gemido cai 66 dB.

Pra refazer os 6 sons e o pacote `BecomeLM-Sons.zip` do zero: `becomelm-mod/tools/som/refazer_ossos.sh pasta_entrada pasta_saida`.
A pasta de entrada precisa de 3 arquivos que o LM tem (estão no zip LM_SALVAR_26-10, pasta 3):
`horror.mp4` (Screenrecorder-2026-09-30-16-01-56, 5,6 s), `voicemod.mp3`, `video.mp4` (lv_0_20261025230010).
Os sons CC0 o script baixa sozinho:
- "Deep bone crack/break SFX", Zane Little Music, https://opengameart.org/content/deep-bone-crackbreak-sfx
- "Bones cracking" #0596, Joseph Sardin, https://bigsoundbank.com/bones-cracking-s0596.html

O que cada script faz está no começo de cada `.py` em `becomelm-mod/tools/som/`.

---

## Golpe de finalização com cutscene (#162)

**Parte 1 feita (26/10), esperando o LM aprovar o vídeo** (`BecomeLM_finalizacao_parte1.mp4`):
- `LmFinish` (linha do tempo), `LmAttack.FINISH`, `LmAttacks.tryFinish/tickFinish` (servidor),
  `LmConfig` (`becomelm-common.toml`, chance 0,01), `/becomelm finisher [jogadores]`, rede "5".
- Gatilho: soco normal (AttackEntityEvent), bote, agarrar e queda do céu.
- Cliente: senta nas coxas (0,45), escorrega montando; animações `fin_mount/dig/open/feed/stare`
  (make_anims.py); `LmFinishClient` = câmera em 8 planos + plano do fim (1,5 s) + sem HUD + sem nome;
  vítima jogador vê dos próprios olhos (LmKnockClient.onCamera), FOV maior, sem HUD.
- Testado: aldeão (sozinho) e amigo (2 clientes + servidor dedicado).

**Parte 2 (próxima):** o gore — ferida crescendo, sangue espirrando, costelas (som 5), órgãos,
a tripa até a boca, a cara suja, a vítima se debatendo; sons da cena.
**Parte 3:** bicho de quatro patas (ovelha, vaca...).

Respostas do LM:
- **Gatilho:** é um evento raríssimo, pode acontecer até com o bicho de vida cheia ("ovelha com vida cheia, ataco e começa uma cutscene").
- **Câmera:** automática, com planos.
- **Amigo que é a vítima:** vê pelos próprios olhos, deitado, sem se mexer, e morre no fim.

Decisões minhas (avisar o LM, ele pode mudar):
- Chance de ~1% por ataque, ajustável num config novo `becomelm-common.toml`.
- Comando `/becomelm finisher` (op) faz o próximo ataque virar cutscene, pra testar e gravar.
- Bebês não. Chefes (dragão, wither, warden) não. Só bicho que sangra (`LmBloodType`) e que pode ser derrubado; PvP respeitado.
- Primeiro os que ficam em pé (jogador, aldeão, zumbi...). Os de quatro patas (ovelha, vaca...) vêm logo depois, porque a barriga fica embaixo e precisa de outra pose.
- ~11,5 s. No fim o corpo quebra em pedaços (com pouca força, ~0,15).

Como montar (em cima do que já existe):
- Novo ato `LmAttack.FINISH` (no fim do enum). Começa no servidor: `AttackEntityEvent`, ou o acerto do bote, ou o comando.
- Vítima de costas e presa (`LmKnock.knockBack` + `steer`), mob ancorado no lugar. LM travado, sentado no quadril da vítima (~0,35 ao longo de `headDir`), olhando pra cabeça.
- Sem dano até o fim. No fim: dano gigante com a fonte do ataque do jogador, depois `BreakBody`.
- Linha do tempo (~230 ticks):
  1. 0-8: monta.
  2. 8-68: cava. Patas alternadas feito cachorro, sangue espirrando, ferida crescendo.
  3. 68-86: abre. Puxa pros lados, costelas estalam (o som escolhido), órgãos aparecem.
  4. 86-196: come. 3 ciclos: enfia a cara, puxa a tripa até a boca, sacode, mastiga. A cara suja, os órgãos somem um por um.
  5. 196-230: encara a câmera com a cara ensanguentada e rosna.
- Cliente (`LmFinishClient`): sons e sangue no tempo certo. A vítima se debate com o truque da `WalkAnimationState` do mod da IA (`f_267358_`, `f_267371_`, `f_267406_` + cabeça tremendo, `jitter(t,s) = sin(t*s)*0.7 + sin(t*s*2.27+1.3)*0.3`).
- Tripas desenhadas no ponto da barriga: `P + d*0.9 + up*(lift + bbWidth*0.21)` (0,35 pra corpo de aldeão). Ferida, caixas de órgão (tripa, estômago, fígado, coração pulsando, costelas quebradas) e a corda da tripa até a boca (pega a cabeça do osso salvo no `LmRenderer`).
- Câmera do LM: planos automáticos, HUD escondido (o `LmCamera` já faz isso). Câmera da vítima: olhando pros pés/barriga, pitch ~ −35°.
- Animações novas no `make_anims.py`: `fin_mount`, `fin_dig`, `fin_open`, `fin_feed`, `fin_stare`.
- Fazer de um jeito que o editor de keyframes (#157) depois consiga criar estilos novos de finalização.

Referência no mod da IA: `FroggyFinisherGoal`, `CinematicCamera`, `VictimRender`.

---

## Feito na 0.3.1 (26/10, pedido do LM)

- **Mortal**: deitado no monte comendo, pular = mortal pra trás e pousa de braços abertos ("tcharam").
  O LM escolheu: só deitado no monte comendo, só com o pular.
- Código:
  - `LmMove.FLIP`, `LmMoves` (`FLIPS`/`LANDED`, `flipTurn`, `flipAir`, `tada`).
  - `LmActsClient.flip`: pulo 0,5 pra cima e 0,12 pra trás.
  - `LmClientEvents.flip`: o corpo gira em volta da cintura, 0,95.
  - Animações `flip`/`tada` no `make_anims.py`.
  - Câmera em primeira pessoa dando a volta.
- Bug achado no teste com amigo: o "levantar" (RISE) que o cliente cria quando o servidor acaba o
  monte tapava o mortal pra quem vê. Agora não cria se o jogador está num mortal.
- Testado com 2 clientes + servidor dedicado.

## Feito na 0.3.0 (26/10, pedidos do LM)

- Comer os bichos enche a fome e a saturação (o LM escolheu o "médio"): mordida que tira sangue
  = 1 ponto; afundar a cara no monte = 1 ponto, até 8 por monte; finalização = 3 x 4 pontos;
  arroto quando enche. Só bicho que sangra. Código: `LmAttacks` (bite, pileEat, eat).
- O galope (e a fase 2) gasta fome igual um jogador correndo normal: mixin
  `PlayerGallopHungerMixin` limita a cobrança de correr no chão a 0,028 por tick.
- Bug: correndo e pausando, o corpo continuava correndo atrás do menu. Causa: o relógio da
  animação usava `mc.getFrameTime()`, que gira de 0 a 1 com o jogo pausado. Agora usa o pedaço
  de tick do desenho (congela na pausa).

## Fila (pedidos do LM em 26/10, à tarde), nessa ordem

1. **Pancadas com os dois braços: FEITO na 0.3.2** (testado com 2 clientes + servidor: toque rápido, segurar 3 s, segurar até matar e deitar no monte). Respostas do LM:
   - Segurar o atacar = martela sem parar, 4 por segundo (soltou, para).
   - A 1ª pancada derruba o bicho de costas, olhando pra cima pro jogador, e ele fica em cima martelando.
   - Só em pé (de 4 continua o bote e o agarrar). Dano: 1 coração por pancada (igual a queda do céu).
   - Código: `LmAttack.HAMMER`/`HAMMER_STOP`, `LmAttacks.startHammer/tickHammer`, `LmAttackClient.hammerTarget/hammerTick`;
     montado igual o esmagamento (`riding`), animação `sky_smash`, escorrega 0,2 s até em cima; rede "7".
2. **Comer no monte em flexão: FEITO na 0.3.3** (o LM mandou o vídeo: 10v1 "Manhunt but I have RABIES" ~1:50-1:56 + print circulado):
   - Medido a 60 qps: How many days 0:44 (de frente), 10v1 0:22 (deserto) e 1:55 (de pertinho). Uma mergulhada a cada
     0,25-0,4 s (usei 0,3 s); o topo da cabeça desce ~5-6 px (de olhar pra frente a olhar pra baixo); os ombros quase
     não mexem e ficam na altura do meio da cabeça (de frente); a cabeça tomba ~25 graus pros lados, devagar.
   - 1ª tentativa (braços abertos em "A", fincados do lado) o LM barrou: "ele não abre os braços". Mandei 3 jeitos de
     braço pra frente (esfinge, abraçando a comida, V aberto) e o LM escolheu a **esfinge**.
   - `pile_lie` novo (`make_anims.py`, `_push`): quadril e pernas deitados, peito empinado 24 graus que desce pra 12 a
     cada mergulho, braços retos pra frente por cima do monte (ângulos tirados do esqueleto: a mão fica nos cacos, ~2
     blocos na frente dos pés, escorrega ~0,1 bloco no mergulho), ombros encolhidos 2 px, 8 mergulhos em 2,4 s com o
     tombo da cabeça variando. `PILE_CENTER` 1,4 (era o `PILE_CHEST` 1,0): o meio do monte fica embaixo dos ombros.
   - `pile_drop` sem a pose em pé no começo (de 4 ele ficava em pé um instante antes de cair).
   - Servidor: `PILE_DIPS` = os 8 mergulhos, `PILE_BITES` = 3 deles (come no mesmo ritmo de antes), contando do
     `PILE_LIE_START` (deitar + 3 ticks de mistura do controlador). Cliente: os cacos mexem em todo mergulho, o
     barulho só nas mordidas; o olho em primeira pessoa fica em cima do peito e desce um pouco junto.
   - Testado com 2 clientes + servidor (de frente, de lado, na diagonal, deitar de 4 e o mortal saindo).
3. **Finalização parte 2** (o gore): o LM aprovou seguir.

## Outras pendências

- **/watch instalado (26/10, pedido do LM)**: o plugin `watch@claude-video` (github.com/bradautomates/claude-video)
  tira quadros e legenda de um vídeo (link ou arquivo) pra eu estudar. Fica gravado em `.claude/settings.json`,
  então carrega sozinho em toda sessão nova. Escolhas do LM: motor local (sem chave, nada sai daqui), detalhe
  balanced; vídeo sem legenda: **transcrição local com WhisperX** (o LM trocou em 26/10; instalar com
  `bash .claude/scripts/install-whisperx.sh`, ~3 min, nunca com o setup.py do plugin, que quebra no Linux).
  YouTube: metadados e legenda sim, o vídeo em si o YouTube recusa (403); TikTok funciona.
- **Configuração do Claude Code na nuvem (26/10, pedido do LM; sem commit até o OK dele)**: `CLAUDE.md` com as
  regras; 5 skills novas (`forge-expert`, `zalith-compat`, `video-motion-analysis`, `frontend-design`,
  `quality-review`) + 3 do Superpowers (MIT); gancho de início de sessão; `.mcp.json` com Context7, Playwright e
  Serena (aprovar na sessão; Context7 precisa de `CONTEXT7_API_KEY`); testes em `.claude/tests` (27, verdes).
- **Halo na cabeça: CONSERTADO e entregue (26/10, BecomeLM 0.3.2 + Froggydude 0.7.13)**:
  - Causa: o sangue ia na camada de fora da skin (meio pixel pra fora do corpo), e onde a skin não tem nada ali ele ficava boiando.
  - Agora o sangue fica na camada de fora só onde a skin tem pixel. No resto vai colado na pele.
  - A skin é lida do PNG (`SkinAlpha` no mod da IA, `LmSkinAlpha` no BecomeLM), nunca da placa de vídeo, porque no celular é arriscado.
  - A cara suja do BecomeLM (`LmBloodFace`) virou pingos colados, igual o sangue do mod da IA.
  - Testado com antes e depois (2 clientes + servidor, a câmera do amigo do lado da cabeça).
- #154 pacote de sons pessoal do BecomeLM: falta a patada do galope e o impacto do bote.
- #155 teste completo, notas e versão.
- #156 câmera ajustável (ângulo livre) + como gravar a tela no celular.
- #157 editor de keyframes (o LM fazer as próprias animações).
- Do mod da IA: #92 ritmo de dias do "Froggy's in your world", #133 fome igual aos vídeos (creeper voando com a língua), #134 skin some no celular, #144 baixar os vídeos que faltam (o YouTube bloqueia download daqui; os TikToks funcionam).

## Como testar aqui (pra quem retomar)

- Tela virtual: `Xvfb :99 -screen 0 1280x720x24 -nolisten tcp`.
- Os dois mods juntos: rodar o BecomeLM com `-PwithFroggy=<jar do froggydude>` e copiar o `froggydude-client.toml` pro `run/config` dele.
- Mirar com pitch 35 acerta um porco a 2 blocos (com pitch 15 erra).
- Câmera de cinema: tecla `v` (OFF → atrás baixa → lado → cara → vítima).
