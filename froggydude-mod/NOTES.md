# Froggydude - v0.7.119: os pedaços não afundam mais no chão (sobre a v0.7.118)

Mod para Minecraft 1.20.1 / Forge + GeckoLib. O plano completo, por partes,
está em `../PLANO.md`.

- Parte 1 ✅ combate básico.
- Parte 2 ✅ corrida, bote que derruba, câmera, língua, sons.
- Parte 3 ✅ combate completo (esmagamento, pulo do céu, braço, fase 2...).
- Parte 4 ✅ (esta) config, mundo `-dev`, comando `/froggydude`, um FroggyDude
  por mundo, manhunt (speedrun ou sobrevivência), falas na ordem dos vídeos,
  e já um pedaço da Parte 8: o cérebro que aprende.
- v0.4.0: o vídeo do LM (0.1x, analisado em 60 fps): gore em 5 níveis, sangue
  em todos os mobs, o golpe final da zebra, a língua chata, o pulo foguete, e
  o anti-trapaça (com a invasão do 911) foi REMOVIDO inteiro.

O que testar agora (v0.7.119):
- **Os pedaços não afundam mais no chão** (achado fazendo a versão Bedrock; LM 29/12: "conserta no Java também"). Vale pro renascer com
  a língua e pros cacos de quem ele mata. A quina de um pedaço perto da emenda de dois blocos era empurrada pra dentro do bloco vizinho
  em vez de pra cima, perdia o apoio e ia afundando devagar.
  - Medido no `Piece.java` de verdade, com 30 mil pedaços em chão plano, degrau, laje, caminho de terra, escada e parede: antes 4.509
    afundavam (até meio bloco), agora 2 (menos de 10 cm). O peso é o mesmo.
  - Pra ver: `/froggydude renascer` num gramado e olha os pedaços de perto antes de a língua puxar.
- Protocolo de rede igual ao da 0.7.118.

O que tinha pra testar na v0.7.118:
- **O Lookout3D saía preso do End:** com o dragão morto, ele ficava pulando pra sempre num buraco do lado do portal de saída.
  As camas dele cavam o chão em volta, a borda do portal fica 2 blocos acima e o pulo sobe 1. Agora, se está mais baixo que o
  portal, ele põe um bloco embaixo dos pés e entra. Provado no mesmo mundo em que travou: saiu em 2 segundos.
- Achado na corrida inteira, do zero ao dragão, com o sapo caçando o tempo todo: ele matou o dragão sozinho (~57 min de jogo) e
  sacou a escopeta 4 vezes por conta própria em 17 ondas.
- Só muda pra quem tem o mod LookOut3D. Protocolo de rede igual ao da 0.7.117.

O que tinha pra testar na v0.7.117 (LM 28/12: "Acelera a viagem primeiro, depois o dragão"; "tá ótimo. Mas e o froggydude
atrapalhando? no manhunt não tem pausa para ficar parado olhando"). A luta precisa do mod LookOut3D; os consertos, não:
- **O Lookout3D mata o dragão e zera o jogo (etapa 6):** `/froggydude lookout zerar` agora vai até o fim. No End ele corre
  pro meio da ilha, espera o dragão pousar, bate na cabeça dele com a espada (pulando, golpe crítico) e, quando falta pouco
  pro dragão fugir, explode uma cama na cara dele. Morto o dragão, entra no portal e volta pro mundo normal.
  - Desvia do sopro roxo, da bola de fogo e do vento das asas. Os cristais ele deixa.
  - Ajudas nossas: o dragão enxerga ele (o do jogo só enxerga jogador) e pousa mais cedo, em vez de voar minutos à toa.
- **Com a caçada ligada (`lookout cacada`), o sapo cai em cima dele toda vez que o dragão levanta voo:** 2 ou 3 golpes de
  cada vez. Quando o sapo larga, o dragão já desce. Enquanto os dois brigam, o dragão fica no ar e não se cura (senão a
  luta não acabava nunca). Dragão morto, acaba a caçada.
  - Ninguém fica parado olhando: esperando, ele corre em volta do pilar.
- **`/froggydude lookout filmar`:** na luta do dragão a câmera fica baixa, atrás dele, com o dragão por cima. Teu personagem
  não aparece mais voando no quadro.
- **A escopeta do Lookout3D** (do vídeo "Battle of the FREAKS"; LM 28/12): na caçada ele anda com ela nas costas. Quando está
  perdendo a briga, no máximo uma vez por onda e nem em toda onda, ele saca. Pra ver sem esperar: **`/froggydude lookout escopeta`**
  com a caçada ligada (ele saca no próximo golpe em que tiver espaço).
  - Três tiros seguidos na língua do sapo. Ela é imune: a ponta estoura, encolhe e cresce de novo, sem parar de se mexer.
  - Ele gira a arma na mão, o sapo dá o bote e leva o último tiro no corpo: voa longe (uns 10 a 20 blocos), mole, e fica caído.
  - Tira quase metade da vida do sapo, mas nunca mata. Na luta do dragão ele não usa (o sapo ia parar no vazio).
  - O som do tiro sai junto com o clarão. Com `lookout filmar`, a câmera fica atrás do ombro dele, como no vídeo.
  - No celular: conferir se a arma e a língua aparecem com a cor certa e se o som não atrasa.
- **`/froggydude manhunt survival [dias]`**: o mesmo que `sobrevivencia`, pra quem joga em inglês.

Consertos (uma caça aos bugs de ponta a ponta no mod inteiro):
- **Tela preta presa (grave, já estava na versão do CurseForge):** se o FroggyDude sumia no meio do golpe final (mundo no
  Pacífico, `/froggydude invocar`, outro mod limpando), a tela ficava preta com o jogador vivo. Agora a cena acaba, a tela
  volta e o jogador escapa vivo.
- **Pacífico:** `invocar` e `manhunt` avisam que ele não existe no Pacífico, em vez de dizer que ele chegou.
- **Servidor dedicado:** o aviso "digite /froggydude manhunt..." só vai pra quem pode usar o comando.
- **LAN:** um visitante com o jogo mexido conseguia prender no chão quem abriu o mundo. Agora o jogo recusa.
- Manhunt no meio do golpe final: recusa com aviso (antes começava já perdido).
- O corte preto do "sem saída" agora aparece (só o silêncio funcionava).
- Modo invasão: com `mobGriefing` desligado, ele não apaga tocha, não abre porta nem põe placa.
- A fala de quando ele morre toca no volume das outras e com o tom certo (saía mais baixa e com o tom sorteado); a
  contorção se ouve a 48 blocos.
- Filmando e morreu (vazio, `/kill`): ao renascer volta ao modo de antes, não fica no criativo.
- `/froggydude estudo` em inglês e português; a descrição do mod nos dois idiomas, sem letra trocada.
- **Caçada: o Lookout3D congelava pra sempre** se o sapo desistisse da briga por falta de espaço com os dois colados (e a caçada
  parava junto). Agora ele sai correndo. Fechar o mundo no meio de um golpe também não salva mais ele parado.
- Nos golpes do Lookout3D, o corpo dele às vezes ficava uns 50 graus torto, virado pro lado errado. Agora segue a cabeça.
- Sair do jogo no meio do golpe final não salva mais: ao voltar, ele termina o que começou. Se foi a internet que caiu ou o servidor
  que fechou, não conta.

O que tinha pra testar na v0.7.116 (LM 22/12: "só falta mais ação mesmo, tipo mais luta entre eles", "depois que usa o martelo nem
deveria ficar uivando"; aprovou os dois comandos). Precisa do mod LookOut3D e de um Lookout3D jogando
(`/froggydude lookout zerar`):
- **`/froggydude lookout cacada`** (de novo, desliga): o FroggyDude caça o Lookout3D em ondas. A primeira vem 1 minuto depois;
  daí, uma a cada 3 min e 50 s (uns 10 s a mais ou a menos).
  - Cada onda tem de 8 a 11 golpes, dos dois lados. Na maioria das vezes ele não foge depois de apanhar: encara e a briga
    emenda. O sapo às vezes usa a marreta no meio; depois da última ele vai embora, sem uivar.
  - O sapo nunca mata ele, mas deixa fraco, e os outros monstros podem. Cada onda bate mais forte, até a quinta.
  - É um FroggyDude por mundo: o que já existir some quando a onda começa. Com o manhunt ligado o comando não deixa.
  - Fechou o mundo e abriu: a caçada continua.
- **`/froggydude lookout filmar`** (de novo, desliga): a câmera segue o Lookout3D sozinha, numa tomada só, e na briga ela
  corta como vídeo editado (o rosto, a vista de cada um, a pancada). Sem barra, mão nem nome na tela.
  - Teu personagem vai junto, voando no criativo, uns blocos acima dele: sem jogador perto não nasce monstro nem blaze. Ao
    parar, volta pro lugar, a dimensão e o modo de antes (também se o jogo fechar no meio).
  - Num mundo com trapaças proibidas ele não filma (o criativo ali é castigo).
  - **Vale olhar no celular:** o FPS filmando, e se a tela volta ao normal quando desliga.
  - Enfiado num poço de 1 bloco não cabe briga: o sapo espera ele sair pro aberto e continua de onde parou.
- **Viagem até a fortaleza do End mais rápida (LM: "Acelera a viagem primeiro, depois o dragão"):** ele anda na diagonal,
  olha o relevo de longe e contorna montanha e lago, não freia em cada degrau e nada correndo, como o jogador. Nessa viagem
  (e atrás de ovelha) ele também sobe 1 bloco andando, sem pular, como no mod dele (LM 28/12: "Pode sim"). No mesmo trecho
  de uns 1.340 blocos: de 9 min 31 s pra 5 min 40 s.
- **Volta do Nether:** numa corrida inteira ele ficou parado pra sempre a 6 blocos do portal, sem bloco pra ponte e com 40
  tijolos do Nether no bolso. Agora tijolo do Nether, nílio e bloco de fungo valem como bloco, e se faltar no meio da volta
  ele busca netherrack e continua.
- `parar` e `pensamento` agora acham o Lookout3D em qualquer lugar, não só a 64 blocos.

O que tinha pra testar na v0.7.115 (LM 21/12: a corrida inteira até o End, e "mod froggydude perseguindo ele"):
- **Fortaleza do End (etapa 5):** com os olhos e as camas, ele joga um olho do Ender, vê o rumo, anda uns 40 blocos de lado
  e joga outro (os dois rumos se cruzam no lugar), vai até lá, joga mais um pra acertar e cava até a sala do portal. Põe
  os olhos na moldura, sobe nela e pula pro End. O olho que cai inteiro ele pega de volta.
- **Do zero ao End numa corrida só:** no teste, 40 min 44 s, sem travar. Ele chega no End e para ali: o dragão é a próxima
  etapa. O que mais demora é a viagem até a fortaleza do End (quase 16 min pra 1.960 blocos).
- **14 olhos em vez de 12:** 1 em cada 5 olhos jogados quebra; 2 são de reserva.
- **Fortaleza do Nether:**
  - "Cheguei" só vale na altura do chão dela. Antes bastava ver um tijolo do pilar, lá embaixo do mar de lava, e ele
    ficava cavando túnel achando que estava dentro.
  - Conta quantos blocos o caminho (a ponte, a torre) gasta **antes** de sair e enche o bolso de uma vez (até 72); não
    quebra mais a própria escada pra pegar bloco.
  - Vai direto pro lado da gaiola do blaze; blaze solto, só o que está perto e na mesma altura. Na gaiola ele espera a
    próxima leva (demora de 10 a 40 s) em vez de ir embora.
- **Picareta que quebra:** ele faz outra na hora com o que tem no bolso (3 pedras, 2 gravetos, a mesa), e também antes do
  portal do Nether, se a dele está no fim. Antes seguia cavando no soco, 4 s por bloco.
  Num poço apertado, sem lugar pra mesa, ele abre um nicho na parede primeiro (ficava tentando pra sempre).
  E antes de sair pra fortaleza do End ele se prepara: até 2 picaretas novas, buscando a madeira e a pedra que faltarem.
- **Viagem longa por cima da terra (fortaleza do End, ovelhas):** ele contorna buraco e caverna; se cair numa, sobe antes
  de seguir. Na corrida inteira ele pulou num buraco (queda não machuca ele) e ficou cavando por baixo até acabar o tempo.
  No teste, do mesmo lugar: 1.330 blocos por cima e a entrada no End, 12 min 30 s depois.
- **Sorte em dobro na vara de blaze também (LM 22/12: "Sim"):** 0 a 2 varas por blaze que ele mata, em média 1 (o jogo dá 0
  ou 1, em média meia). Só pro Lookout3D, como a lã e a pérola.
- **Ficava parado pra sempre** (bug antigo): pisando num pedaço do mundo que ainda não tinha carregado, ele perdia o plano
  e não fazia mais nada. No celular a chance é maior. **Vale testar:** deixa ele correr na frente e vai atrás.
- **Lava:** ao pé de um paredão ele põe um bloco embaixo de si e sobe (ficava boiando).
- **Pegar o que caiu:** raspava o ombro na quina e empurrava a parede por 7 s.

O que tinha pra testar na v0.7.114 (LM 21/12, etapa 4: pérolas mais rápidas, olhos, volta pro mundo normal e camas):
- **Pérolas mais rápidas:** no teste havia 13 enderman a até 64 blocos e ele passou 90 s sem ver nenhum (estavam em outro
  andar do Nether, ou atrás de morro e fungo). Agora, caçando na floresta azul:
  - os enderman que faltam por causa da distância de simulação baixa nascem **no andar dele**, em bando de até 4 (como o
    jogo faz nessa floresta), de preferência onde ele veria virando pra trás; no máximo 8 perto e 24 no total;
  - o enderman que ele encara **se teleporta até ele** se está a mais de 16 blocos (o jogo faz isso com o jogador).
- **Sorte em dobro (LM):** a ovelha que ele mata dá 2 lãs; o enderman solta pérola como se a espada tivesse Pilhagem I
  (0 a 2). Só pro Lookout3D e só nesses dois.
- **Volta pro mundo normal:** ele lembra do portal por onde chegou no Nether e, com os 12 olhos feitos, volta até ele e
  atravessa. Se o portal apagou (um ghast), ele acende de novo com o isqueiro; se não sabe qual é, procura um aceso.
- **Camas (5):** de volta com os olhos, ele junta lã de ovelha (3 da mesma cor por cama), corta 4 troncos e faz as 5 camas
  na mesa. Tem o **instinto da ovelha** (como o da água e o da lava: sabe o rumo da mais perto no mundo carregado;
  sem nenhuma, vai pro bioma mais perto onde nasce ovelha e segue reto).
  Desde o começo do jogo, a ovelha que passa a menos de 16 blocos ele já mata e guarda a lã.
- **Sair da água pra margem** (o ponto da v0.7.113 que não tinha aparecido no teste): apareceu e foi arrumado. Boiando na
  beira ele achava que estava de pé no ar e tentava pular pra margem sem chão; cavando a margem, a quebra recomeçava do
  zero a cada sobe e desce.
- **Encher o balde parado em cima da água:** ele ficava 30 s olhando pra baixo sem encher. Agora enche na hora.
- **Coisa barata que caiu fundo** (lã, carne num buraco) ele deixa: cavou 12 blocos atrás de 2 lãs num teste.
- **Medido (no PC de teste):**
  - 12 pérolas: **2 min 29 s** (9 enderman). Antes, 3 enderman e 1 pérola em 3 min.
  - Começando no Nether com as varas de blaze, até pisar de volta no mundo normal com os 12 olhos: **3 min 9 s**.
  - 5 camas: **2 min 7 s** e 2 min 41 s perto de ovelha; 3 min 57 s saindo num campo de gelo sem ovelha nenhuma.
  - Etapa 2 (o portal) de novo, pra conferir que nada estragou: **1 min 54 s**, o melhor até agora.

O que tinha pra testar na v0.7.113 (LM 21/12: "arruma esses pontos a melhorar"):
- **Correr no morro:** ele andava a uns 2 blocos/s no morro; agora uns 4 (medido no teste, a mesma andada até o rio:
  de 600-800 ticks pra 520-540). Três coisas:
  - **No ar, o empurrão do jogador:** o jogo empurra a criatura no ar com só um terço do que empurra o jogador; no
    pulo da corrida e no degrau ele perdia o embalo. Agora no ar é igual ao jogador (como já era na água e na lava).
  - **Corre também nos degraus** (subir ou descer 1 bloco sem nada pra cavar) e pula o degrau mais cedo correndo, sem
    frear na quina.
  - **Não freia em cada degrau:** no meio de uma subida, chegar perto do meio do bloco já vale.
- **Andando em círculo:** se ele pensa o caminho de novo do mesmo bloco 5 vezes em 10 s (sobe de torre e o caminho
  seguinte desce, e assim sem fim), desiste daquele caminho e tenta outra coisa (fora da briga). No teste ele ficou 2
  min subindo e descendo do lado da moldura do portal.
- **Viagem pro rio:** debaixo de um barranco alto ele achava que estava embaixo da terra e subia de torre até o topo do
  morro, descia de novo e repetia; agora, viajando pro rio do instinto, ele segue a viagem.
- **Pular o degrau uma vez só:** já em cima do degrau, ele pulava de novo cada vez que tocava o chão e "travava".
- **Portal na caverna mais firme:**
  - O canto que não cabe (lava escorrendo, um item) ele pula: o canto é opcional (antes largava o lugar).
  - A água pra virar obsidiana vai no primeiro lugar livre em volta (em cima ou do lado); se nenhum está livre, ele cava
    o primeiro que dá (sem lava do lado). Antes largava a moldura com 8 ou 9 de 10 por causa do teto da caverna.
  - Cavando em água rasa ele agacha e afunda pra ficar de pé no fundo (o mod do Lookout3D faz ele boiar, e boiando ele
    cavava 25 vezes mais devagar: 85 s numa pedra).
- **Pular do barranco:** o corpo do Lookout3D não toma dano de queda (do mod dele, como não queimar na lava): ele pula
  de até 20 blocos (o jogador, 3). Ele ouvia a lava de um barranco 20 blocos acima numa caverna enorme e não tinha
  como descer.
- **Portal colado na lava:** ele escolhia um lugar a uns 11 blocos da lagoa e andava isso a cada obsidiana (10 s cada,
  quase 2 min só de vai e volta). Agora a distância até a lava pesa mais que cavar um bloco a mais: no teste seguinte
  as 10 obsidianas saíram em 16 s.
- **Medido:**
  - Etapa 2 (começando com o que a etapa 1 dá): **2 min 3 s**, 2 min 13 s, 2 min 35 s e 3 min 8 s (antes 4 a 4,5
    min). Uma rodada antes do "portal colado na lava" deu 5 min 5 s (a lagoa ao céu aberto, portal longe dela).
  - **Do zero até o Nether (etapa 1 + 2 juntas): 7 min 0 s.** Picareta de pedra em 78 s, fornalha em 3 min 26 s, o
    sílex enquanto o ferro fundia (o isqueiro saiu junto com os baldes), água em 6 min, e a lava ele já tinha ouvido
    cavando o ferro: foi direto fazer o portal.

O que tinha pra testar na v0.7.112 (LM 17/12: "Etapa 2 rápida"; "o que quero é: Um lookout3d fazendo Speedrun de verdade.
Rápido"):
- **A etapa 2 (água, sílex, lava, portal) em uns 4 min e meio**, medido no teste (o mesmo mundo, começando na
  superfície com o que a etapa 1 dá): as 4 últimas rodadas chegaram no Nether em 4 min 7 s, 4 min 26 s, 4 min 35 s e
  7 min 39 s (essa largou 3 lagoinhas numa caverna apertada). Na melhor: balde de água em 31 s, isqueiro em 77 s, lava
  em 2 min 25 s. Antes: 3 a 4 min só pro sílex (túnel às cegas, ou cavando cascalho debaixo d'água) e mais de 7 min sem
  achar lava (nem chegava no portal).
- **Instintos de speedrunner** (como o da fortaleza: ele "sabe" pra onde ir, o resto ele faz andando, olhando e cavando):
  - Água: o rio, o lago, o mar ou o pântano mais perto (até 512 blocos).
  - Cascalho: o seco mais perto (na margem, no barranco, na parede da caverna), até 128 blocos, contando o caminho.
  - Lava: a lagoa mais perto que dá um portal (10 fontes ou mais), até 128 blocos; a ao céu aberto vale mais (dentro de
    caverna o portal é mais difícil). Na superfície ele prefere a lava rasa: andar é rápido e cavar pra baixo é lento.
- **Ouvido da lava:** o "blop" da lava ele ouve uns 16 blocos através da pedra (o jogador também ouve). Chegando perto ele
  ouve e vai; cavando de passagem, ele lembra da lava que ouviu pro portal depois.
- **Sílex como speedrunner:** sem cascalho à vista, pega a água primeiro (a margem costuma ter cascalho); só cascalho
  seco (debaixo d'água ele boia e cava 25 vezes mais devagar, e o sílex sai boiando); o cascalho que cai ele põe em chão
  seco pra quebrar de novo. Se a margem daqui não tem, depois de 40 s ele vai pra lava e pega o sílex no caminho.
- **Portal mais firme:** depois de 3 ou 4 baldes ele "esquecia" a lagoa (só lembrava das fontes que tinha visto),
  largava o portal pela metade e recomeçava. Agora ele olha a lagoa onde está. Se o lugar novo tem obsidiana no meio
  (só sai com picareta de diamante), ele larga esse lugar na hora (antes batia 30 s e empacava).
  Uma fonte de água que sobra no meio da moldura ele tira com o balde vazio (antes esperava ela "escorrer", o que
  fonte não faz, e largava a moldura PRONTA). Lugar que não deu fica proibido por 2 min (e pra sempre se nunca serve).
  Se a lagoa não deixa (4 lugares largados nela: a caverna apertada, lava do lado de tudo), ele larga a lagoa e vai pra
  outra.
  Na caverna, o lugar onde ele derrama a água pro topo da moldura ficava dentro do teto: ele largava o portal com 8 de
  10. Agora ele cava esse lugar antes.
- **Saindo da água:** na margem ele segura o espaço (nada pra cima) até subir; antes ficava batendo na beira.
- **No celular:** os instintos olham o mundo carregado aos pedaços, no máximo 3 ms por tick (a busca inteira levava de
  2 a 30 ms no PC de uma vez). Ver se dá engasgo quando ele "sente" a lava ou o cascalho.
- Ainda ruim (medido nos testes, fica pro "preso nos blocos"):
  - Andar no morro: cada degrau quebra a corrida (uns 2 blocos/s).
  - O portal dentro de caverna apertada: ele larga lugares, às vezes a lagoa toda, e vai pra outra. Numa rodada ficou
    subindo e descendo de "torre" do lado da moldura (7 de 10) sem terminar.
  - Sair da água pra margem ainda trava às vezes.

O que tinha pra testar na v0.7.111 (LM 17/12: "o que quero é: Um lookout3d fazendo Speedrun de verdade. Rápido. Porque o
FroggyDude mod não espera"):
- **Menos ferro:** ele não faz mais a picareta nem a espada de ferro (o speedrunner não faz: a de pedra dá conta, e
  quando quebra ele faz outra). São 8 barras no lugar de 13 (os dois baldes, o escudo e o isqueiro): menos túnel e
  50 s a menos de fornalha.
- **Pérolas mais rápidas** (escolha do LM: "Pérolas mais rápidas" e "Nascer como no PC"):
  - Ele escolhe a floresta azul: não a mais perto, mas a maior pela distância e longe da fortaleza. Se ele já está numa
    floresta azul boa, fica nela; se a caça recomeça, continua de onde estava (não volta pro meio).
  - Varre a floresta pro lado que ainda não viu, em trechos de 28 blocos (antes sorteava e voltava pelo mesmo lugar).
  - Os olhos dele veem um pedaço do bicho (a perna, o ombro, o alto da cabeça) entre os fungos, não só a cabeça e o
    meio do corpo.
  - **Enderman como no PC:** com a distância de simulação baixa (o celular), o jogo faz nascer bem menos bicho. Com ele
    caçando na floresta azul, o mod completa até 8 enderman em volta dele (como um PC padrão teria): um a cada 5 s no
    máximo, longe dele (24 a 48 blocos), fora da vista dele, longe de jogador e só onde o jogo deixaria nascer. Achar,
    encarar e matar continua com ele.
  - Fora da caça de vara, blaze voando longe não é briga: ele segue andando, de escudo levantado virado pro blaze quando
    ele vai atirar (no teste ficava 1 min e meio brigando com blaze, já com as varas).
  - No teste: um enderman a cada ~27 s; com a pérola caindo metade das vezes, as 12 levam uns 12 min (antes, 1 pérola a
    cada 4-6 min).
- **No celular:** a escolha da floresta roda uma vez (2 a 15 ms no PC; ver se engasga).
- Uma coisa do jogo que pode aparecer: o enderman pega o bloco do chão da floresta (o nylium) e, se for o bloco embaixo
  do Lookout3D, ele cai (no teste caiu no mar de lava e nadou até a margem).

O que tinha pra testar na v0.7.110:
- **Menos tempo parado** (LM 17/12: "Ele pensa demais parado pra começar a fazer algo, em Speedrun, isso vai ser uma
  desvantagem"). Medido no teste (o mesmo mundo, antes e depois):
  - A pausa de "pensar" entre uma coisa e outra era de 0,3 a 0,8 s; agora é de 0,05 a 0,15 s, e zero quando ele vai
    fabricar outra coisa em seguida.
  - Fabricando várias coisas seguidas, ele não "abre o inventário" de novo a cada uma, e as tábuas do começo saem todas
    de uma vez (mesa, picareta e gravetos). Da última madeira até começar a cavar: **20 s antes, 8 s agora**.
  - Olhar em volta: andando (a cabeça vai pros lados e, nos lados, olha pra baixo), não parado. Pra achar pedra ele nem
    olha: cava direto (pedra é embaixo).
  - Barulho: ele vira a cabeça pro som andando, sem parar. Só para pra olhar o chiado do creeper, a flecha e a explosão.
    No Nether, que é barulhento, parar 1 s a cada som era metade do tempo parado.
  - O que cai no pé dele, o jogo pega sozinho: ele segue pro próximo bloco em vez de esperar.
  - **Fornalha:** enquanto o ferro funde (13 barras = 2 min 10 s), ele vai atrás do sílex por perto (o do isqueiro da
    etapa 2) e volta quando o ferro deve estar pronto; ou cava a pedra em volta da fornalha. Com a picareta acabando, ele
    para e guarda ela pra depois. Sem picareta nenhuma e com pedra no bolso, faz logo a de pedra (não a de madeira).
  - Monstro que não dá pra alcançar (do outro lado do buraco): ele deixa de lado em 2 s, não em 10.
  - Item que caiu do outro lado da árvore: ele vai pelo caminho, contornando (reto ele empurrava a árvore 15 s parado).
  - **A picareta que quebrou** (bug antigo, achado no teste): de tanto cavar, a de pedra quebrava e ele minerava ferro com
    a de madeira (que não tira nada) pra sempre. Agora, pra minerar, conta a picareta que ele tem na mão de verdade; sem
    a certa, faz outra de pedra (pedra no bolso ele tem de sobra).
  - **O túnel que subia e descia** (bug antigo, achado no teste): o rumo do túnel escolhido 10 blocos acima continuava
    valendo lá embaixo; ele descia até a altura do ferro, subia de torre pro túnel velho, achava que estava alto e
    descia de novo (4 min nisso). Agora o rumo velho é largado quando ele muda de altura.
  - No teste: picareta de madeira aos 32 s de jogo (antes 55 s); começa a procurar ferro aos 74 s (antes 121 s).
- **Nadar como jogador:** na lava e na água ele ia 4 vezes mais devagar que o jogador (o jogo usa a velocidade da
  criatura como a "força do botão"; o jogador aperta inteiro). Agora ele nada como o jogador.
- **Quedas: o passinho de lado que sobrava.** Quando travava, ele dava um passinho de lado, e esse "lado" ficava
  apertado por segundos (o jogo só zera o "pra frente"): ele escorregava de lado mesmo freado na beira, até pra fora da
  ponte. Achado no rastro de uma queda (o teste agora grava os últimos 16 ticks antes de cada queda). Agora o lado só
  vale no tick em que ele pede.
- **Come como jogador** (escolha do LM: "Come como jogador"):
  - A barra de fome é igual à do jogador, com os 250 de vida dele no lugar dos 20. Correr, pular, bater e apanhar dão
    fome. De barriga cheia a vida volta devagar (12,5 a cada 4 s, como 1 coração do jogador; mais rápido com saturação).
    Com a fome em 6 ou menos ele não corre. Com a barra vazia, a fome machuca até a metade da vida.
  - Ele come com fome, ou machucado e sem a barra cheia, sem briga perto: a comida na mão, o braço, as migalhas e o som
    do jogo (1,6 s). No teste: "comendo Apple (fome 16/20)" e a barra voltou pra 20.
  - No mundo normal, com pouca comida no inventário, ele mata a vaca, o porco, a ovelha ou o coelho que passa perto
    (um por vez) e pega a carne. Galinha não: a carne crua dela dá fome.
- **Etapa 4, começo: as pérolas e os olhos do Ender** (em andamento):
  - Com as varas de blaze, ele "sente" pra que lado fica a floresta azul (a distorcida, onde os enderman nascem) e vai.
  - Lá: vê um enderman e **encara** meio segundo (o truque do jogador: o enderman fica bravo e vem até ele); luta de
    escudo levantado entre um golpe e outro; pega a pérola. Ouviu um enderman lá embaixo: desce atrás.
  - Com 12 pérolas, ele faz o pó de blaze e os 12 olhos de uma vez.
  - **Ainda lento no mundo do teste:** a floresta azul mais perto é pequena, cheia de penhasco e grudada na fortaleza
    (ele vive brigando com blaze e esqueleto wither); foram 1 ou 2 pérolas em 7 min. É o próximo a melhorar, antes de
    voltar pelo portal, das camas e da fortaleza do End.
- **No celular:** ver se o jogo engasga no Nether: ele agora vê criaturas até 48 blocos (antes 32), e no Nether até
  40 blocos mesmo no escuro (antes só 20).

O que tinha pra testar na v0.7.109:
- **Etapa 3: a fortaleza do Nether e as varas de blaze** (LM 16/12: "Desde ir até o nether até achar a fortaleza...";
  escolha do LM: "Instinto de speedrunner"):
  - Chegando no Nether, ele olha em volta e "sente" pra que lado fica a fortaleza mais perto. O pensamento diz, por
    exemplo: "instinto: a fortaleza fica pro sul, uns 240 blocos". O instinto erra um pouco (uns 15 graus e um quarto da
    distância): ele vai em trechos de 32 blocos, olha em volta a cada dois trechos e só "vê" a fortaleza quando os
    tijolos dela entram na vista. Se chega onde achava e não vê nada, procura em volta. No teste, começando a 260 blocos,
    chegou em uns 2 min de jogo.
  - No caminho ele junta netherrack (quebra a parede do lado, nunca o chão) pra ter bloco pra ponte e pra torre. A
    **ponte**: sem chão na frente (buraco, lava, água), ele agacha na beira e põe um bloco do lado do bloco em que está
    pisando, como o jogador, e anda pra cima dele. Na viagem longa ele prefere contornar pelo aberto a cavar túnel.
  - Na fortaleza o instinto também diz mais ou menos pra que lado fica a gaiola do blaze (o speedrunner conhece o jeito
    da fortaleza: "instinto: a gaiola do blaze deve ficar pro sudeste"). Ele vai pelas pontes pra lá, preferindo as
    partes que ainda não viu. Vai atrás do blaze que vê e do blaze que ouve (a respiração do blaze se ouve atrás da
    parede). A gaiola do blaze chama atenção quando entra na vista (até 40
    blocos), e ele fica colado nela esperando os blazes nascerem, a espada na mão. Se em 28 s ela não soltar nenhum
    (ninguém perto pra ela funcionar), ele procura blaze solto pela fortaleza e volta pra ela 1 min depois.
  - A luta com o blaze: vai pra cima dele; quando o blaze "acende" (vai atirar), levanta o escudo de frente pra ele;
    bate quando o blaze está no alcance da espada; pula pra bater no blaze que está um pouco acima; vai pelo caminho
    até embaixo dele (sobe a escada da gaiola). O blaze lá no alto, em cima do vazio, ele espera; 10 s sem conseguir
    chegar, deixa esse de lado por 20 s.
  - Ele pega a vara do chão entre um golpe e outro, até ter **7 varas** (dão 14 pós pros olhos do Ender). No teste
    começando perto da gaiola: 7 varas em uns 4 min de jogo. No teste completo (começando a 260 blocos da fortaleza):
    as 7 varas em uns 11 min.
  - A vara do blaze, no jogo, só cai quando quem mata é jogador. O Lookout3D aqui joga como jogador, então o blaze que
    ele mata solta vara pela mesma conta do jogo (metade das vezes, 1 vara). Ninguém ganha experiência nem conquista
    com isso.
  - **Cair da ponte** (achado nos testes: ele caía 30 blocos no mar de lava): agora o caminho evita andar na beira (a
    mureta de 1 bloco das pontes, com o vazio do lado), ele não corre pulando quando a reta termina numa beira, freia na
    beira (como quem agacha) e o passinho pro lado (quando trava) só vai onde tem chão. Se mesmo assim cair na lava (o
    Lookout3D não queima: o mod dele é imune a fogo), ele vai pra margem mais perto e volta.
  - Com as 7 varas ele para por enquanto ("fiz o que sei até aqui"): as pérolas do Ender e o End são as etapas 4 e 5.
  - **Pra gravar:** a gaiola do blaze só solta blaze com um jogador a até 16 blocos, e o espectador não conta: fique no
    criativo perto dele. Com os monstros ligados, os blazes também nascem soltos pela fortaleza.
  - **No celular:** ver se o jogo engasga quando ele chega no Nether (a busca da fortaleza roda uma vez: no PC levou
    1 ms; a primeira versão, do jeito do comando /locate, levava 1,9 s) e andando pela fortaleza.

O que tinha pra testar na v0.7.108:
- **Os sentidos e a memória do Lookout3D jogando** (LM 16/12: "Sistema para detectar mobs, sons, decisões autônomas e
  tarefas, planos"):
  - Ele vê as criaturas só dentro do campo de visão (no claro vê longe; no escuro, só perto), entende o que cada uma está
    fazendo (vindo nele, mirando o arco, inflando) e lembra delas por uns 30 s.
  - Ele ouve os sons do jogo (passos, gemido, chiado do creeper, flecha, explosão): o que ouviu e não está vendo faz ele
    virar a cabeça pra olhar. O creeper que chega quieto por trás ele só nota pelo chiado.
  - Ele só briga com o que vê. O que ouviu atrás da parede ele olha, mas não sai batendo na pedra; do chiado bem perto
    ele foge mesmo sem ver.
  - `/froggydude lookout pensamento` agora também diz o que ele vê, ouve e lembra.
- **A voz dele só na luta com o FroggyDude** (LM 16/12: "Ele solta sons do nada, seria o certo usar esses sons só quando
  ele quisesse lutar contra o froggydude do mod"): enquanto ele joga (zerar), as falas e os sons do mod do Lookout3D
  ficam mudos.
- **O plano (decisões e tarefas)**: ele sabe do que cada coisa precisa (a picareta de ferro precisa de 3 barras, a barra
  precisa de ferro fundido, o ferro precisa de picareta de pedra...) e faz o primeiro passo que dá pra fazer agora. Junta
  tudo de uma vez, como o speedrunner: 8 troncos, 14 pedras e 13 ferros fundidos juntos. A linha "PLANO" do teste mostra
  esse caminho.
  - **Etapa 1, o ferro**: picareta, balde, espada e escudo de ferro (no teste, 7 a 8 min do zero). Corrigido: o tronco
    que caía no buraco do lado dele ficava pra trás e ele passava 1 min procurando madeira. Agora ele espera o tronco
    cair no chão, busca o que ficou no chão e não corta o galho da copa (que cai em cima das folhas).
  - **Etapa 2, o portal do Nether do jeito do speedrunner** (LM 16/12: "Desde ir até o nether..."). Ele faz o segundo
    balde e tira sílex do cascalho (põe o cascalho no chão e quebra de novo até cair). Faz o isqueiro e enche o balde de
    água: procura água na superfície e, passando perto de água com o balde vazio, enche na hora. Depois faz o portal de
    balde, perto de uma lagoa de lava:
    - limpa o espaço e põe pedra nos cantos;
    - em cada um dos 10 lugares da moldura, derrama lava e logo depois água do lado, e a lava vira obsidiana na hora;
    - pega a água de volta;
    - acende com o isqueiro, entra, espera 4 s dentro (como o jogador) e vai pro Nether.
    Do outro lado o portal é feito como o do jogador. No teste com o kit da etapa 1 levou uns 6 min, e o portal em si uns
    20 s. No Nether ele para por enquanto: a fortaleza é a etapa 3.
  - **Menos preso nos blocos** (LM 16/12: "percebi que ele fica preso fácil em alguns blocos. Tu precisa deixar o
    lookout tão inteligente quanto o froggydude"). O teste agora anota em volta de cada trava, e foi assim que achei as
    causas:
    - na água ele boia, e o caminho mandava ele descer até o fundo do lago: agora ele nada na superfície e sai da água
      pra cavar;
    - na boca da caverna ele ficava trocando entre "subir pra superfície" e "andar procurando" a cada 6 ticks, parado:
      agora, quando começa a subir, sobe até o fim;
    - cavando a escada pra baixo do lado de um lago, a água entrava e alagava a escada: agora ele evita quebrar bloco
      encostado na água e, se empacar duas vezes no mesmo canto, vai cavar em outro lugar;
    - andando pra explorar, o caminho passava por um buraco e lá embaixo ele "achava" que estava debaixo da terra e
      subia de novo, sem fim: agora ele termina o trecho antes de decidir subir;
    - voltando da superfície pra caverna (depois de buscar água), ele não sabia cavar o chão embaixo dos pés e cair na
      caverna: o caminho não existia e ele largava um lugar de portal atrás do outro. Agora ele cava pra baixo e cai
      (até 3 blocos), chega perto do lugar do portal antes de ir pro lugar exato, e só larga o lugar depois de 3
      tentativas;
    - cerca e muro (1,5 de altura) não contam mais como degrau (o pulo do jogador não sobe isso);
    - quando não avança 1,5 s, ele pula e mexe pro lado, como o jogador. Com 3,5 s, marca o lugar e acha outro caminho
      (antes esperava 7 s e tentava o mesmo caminho de novo, até 7 vezes);
    - o vigia de 30 s também deixa de lado o alvo que travou (a árvore, o minério).
  - Procurando água ou madeira ele mantém um rumo (antes virava à toa e andava em círculo) e, no aberto, enxerga mais
    longe (64 blocos). Lava: se não viu nenhuma no caminho, desce em escada até a altura -25 e procura por ali (as
    cavernas cheias ali podem ser de lava): anda pelas cavernas abertas que achar (vê muito mais que no túnel) e, sem
    caverna, cava túnel. Antes de fazer o portal ele conta a lava da lagoa (precisa de 10 baldes); se a poça é pequena,
    procura outra, e se a lava acaba no meio, recomeça o portal perto da lagoa nova. Pode demorar alguns minutos.
  - Ferramenta que quebra de tanto usar (a picareta de ferro, cavando túnel) não faz ele voltar pra etapa do ferro: segue
    com a que tem (ter alguma picareta continua obrigatório).
  - Piglin zumbi e piglin são neutros pra ele, como pro jogador: ele não bate neles nem provoca o bando.
  - A vida (250) e o dano continuam os do Lookout3D (LM 16/12: "Deixa como o Lookout3D").
  - **Pra gravar:** o mod do Lookout3D caça quem está no sobrevivência e, se o jogador ficar a mais de 80 blocos, chama
    outro Lookout3D no lugar. Pra filmar ele zerando, fique no criativo ou no espectador.
  - **No celular:** ver se o jogo engasga quando ele escolhe o lugar do portal (no PC a busca roda uma vez e leva
    poucos milissegundos).

O que tinha pra testar na v0.7.107:
- **O Lookout3D jogando como jogador, pra zerar o jogo** (LM 14-16/12: "Fica somente no nosso mod"; "Parecendo jogador
  real"; "Correr enquanto pula, quebrar na mesma velocidade e jeito de olhar para um bloco que um jogador comum, se
  agachar para colocar bloco, entender bem como funciona o jogo (ex: viu creeper=Correr ou atacar enquanto vai para trás
  ou usar escudo se disponível)"). Precisa do mod LookOut3D; sem o FroggyDude instalado ele continua igual. A prévia em
  vídeo foi aprovada pelo LM (16/12).
  - Comandos (só admin): `/froggydude lookout zerar` (o Lookout3D mais perto, até 64 blocos, começa a jogar; sem nenhum
    perto, chama um), `/froggydude lookout pensamento` (o que ele está pensando e o que tem no inventário),
    `/froggydude lookout parar` (para; o que ele juntou cai no chão). Ele continua jogando depois de sair e voltar ao
    mundo; se morrer, deixa cair tudo, como o jogador.
  - Por enquanto é a **fase 1**: madeira -> tábuas -> gravetos -> mesa (põe no chão agachado) -> picareta de madeira ->
    cava em escada até a pedra -> picareta de pedra, e leva a mesa de volta. No teste levou de 1 a 2 minutos.
  - O que olhar: ele só sabe o que viu (não quebra nada fora da vista) e termina o que começou (só um perigo
    interrompe, depois ele volta); anda reto olhando pra onde vai e corre pulando nas retas; olha pro bloco antes de
    quebrar e quebra no tempo do jogador (ferramenta certa, mão, no ar e na água mais devagar), com a rachadura, o som e
    o braço batendo; a ferramenta aparece na mão direita e o escudo na esquerda; agacha pra pôr bloco; pega o que caiu
    (até no buraco); não abre lava.
  - Perigo: zumbi e esqueleto vêm nele como vêm no jogador; ele bate esperando a arma recarregar. Creeper: bate e recua;
    se o creeper infla perto, corre pulando pra longe, ou levanta o escudo se tiver (de pé na frente do peito).
  - Ele ainda tem a vida (250) e o dano do Lookout3D, bem mais que um jogador.
  - **No celular:** ver se a ferramenta e o escudo na mão dele aparecem certos (são desenhados pelo nosso mod, com o
    desenho normal do jogo) e se o jogo engasga com ele jogando (no PC: 4-10 ms por tick).
- **Sangue no lugar do golpe** (LM 13/12: "precisam ficar com sangue na área atingida (dependendo do dano, o gore
  aumenta)"): soco na cara suja a cara, pisão e marreta sujam o peito, a batida no chão suja as costas, o ombro do
  braço arrancado fica encharcado e escorre. Golpe mais forte = mancha maior. Pelo nível de gore: Desligado e Leve não
  sujam o corpo, Médio suja, Pesado suja mais, Extremo suja quase o dobro e só sai na água ou na chuva (nos outros
  some sozinho 1 min depois do último golpe, e na água/chuva sai em uns 3 s). O sangue dos socos da marreta também
  respinga nos punhos do sapo. É o mesmo jeito do sangue na skin do jogador (quadradinhos colados, sem textura gerada
  na hora), que já funciona no celular. **No celular:** ver se o corpo de algum dos dois some ou fica preto com
  sangue em cima (foi o bug da v0.6.0 no jogador).

O que tinha pra testar na v0.7.106:
- **O teste de animação antes da caçada** (LM 13/12: "Froggydude acertando o lookout e você versa. Pra ver se fica igual
  do jogador"). Ainda NÃO aparece no jogo sozinho: é a base da caçada (os vídeos de prévia foram aprovados pelo LM).
  - **Os golpes do Lookout3D no sapo**, com o sapo igual ao jogador no mod dele (a posição do corpo foi medida no jogo,
    golpe por golpe): pisão, salto com socos na cara, abraço, socos com o soco final, erguer e esmagar, girar e
    esmagar. O sapo reage: a cabeça vira a cada soco na cara e dá um tranco a cada pisão.
  - **Os golpes do sapo no Lookout3D**, com o Lookout3D igual ao jogador no nosso mod:
    - a marreta: o bote derruba de barriga pra cima e o sapo, nos pés dele, soca o peito em 3 fases (lenta, média e
      rápida; a extremamente rápida saiu, "ficou demais");
    - a língua: laça o peito, ergue, puxa pra boca, derruba, morde o ombro, arranca o braço esquerdo e come (o braço some
      do corpo dele e vai pra boca do sapo, o ombro jorra sangue);
    - a mordida: ele joga a cabeça pra trás e é empurrado a cada dentada.
  - Na luta da v0.7.105 a língua da chicotada agora aparece (antes ficava escondida).
- Protocolo de rede 19 (o sapo sincroniza quem segura ele e o golpe).

O que tinha pra testar na v0.7.105:
- **A luta nova, com base na do Ajthebold** (LM 13/12: "Refaz como base, não como cópia"; "Pense como uma
  cinegrafista de filme de ação"). Antes era uma troca de golpes sorteada; agora é um roteiro, sempre na mesma ordem:
  - **O voo:** quem leva o primeiro golpe voa longe, num arco alto, e fica caído (close torto, rente ao chão). O outro
    reage em close: o Lookout3D ri, o sapo ruge. Quem caiu levanta.
  - **A língua:** de longe, o sapo lança a língua (ela vem na câmera, por cima do ombro do Lookout3D), puxa ele pro alto
    e arremessa longe. Close do sapo encarando enquanto ele levanta.
  - **A investida e o choque no ar:** o sapo dispara de quatro passando rente à câmera; os dois saltam e se chocam no
    ar (visto de baixo). Quem vence agarra o outro lá em cima e esmaga no chão.
  - **O final:** se o sapo vence, salta pro céu e cai esmagando o Lookout3D (a câmera no chão olhando pra cima), marreta
    5 vezes e uiva. Se o Lookout3D vence, monta no sapo, soca (os golpes do mod dele), dá o golpe final e ri.
  - O Lookout3D cai de costas toda vez que voa (e levanta), não só no fim.
- **Sem "espada"** (LM: "O froggydude não possui espada"): o golpe que erra soltava o corte de espada do Minecraft;
  agora é um deslocamento de ar. E o sapo entra na luta sem nada na mão (uma arma roubada fica guardada e volta no fim).
- **Sons na hora certa** (LM: "os sons tão saindo fora de hora"): a câmera agora segue o relógio do servidor. No celular
  o servidor fica mais lento que o normal; antes a câmera cortava antes da hora e os sons chegavam atrasados.
- Testado com o LookOut3D 2.0 de verdade, os dois finais (pra teste: `-PduelWinner=froggy|lookout`).
- Protocolo de rede 18.

O que tinha pra testar na v0.7.104:
- **FroggyDude vs Lookout3D, a luta inteira** (LM 12/12; a câmera pelo vídeo de referência da luta do Ajthebold que o
  LM mandou em 13/12). Sem a voz se o jar vier do GitHub sem o segredo FROGGY_VOZ_URL.
  - Depois do primeiro golpe a luta continua até ter vencedor: troca de golpes (do sapo: mordida, pulo em cima e
    chicote da língua; do Lookout3D: soco, pancada no chão, pulo e agarrão), com acerto e erro (quem erra dá um mortal
    pra trás ou um passo atrás).
  - Golpe final: se o sapo vence, pula nele, o Lookout3D cai de costas, o sapo soca 5 vezes e uiva. Se o Lookout3D
    vence, agarra o sapo, esmaga no chão e ri.
  - Quem vence é o mesmo de `/froggydude vs lookout3d chances` (mesmo mundo, mesmo vencedor). Quanto maior a folga,
    menos golpes o perdedor aguenta (de 2 a 5).
  - **A câmera**, como na referência: um corte a cada ~2 s. De lado com os dois no quadro, por cima do ombro de quem
    ataca, rente ao chão quando alguém cai, de baixo pra cima com o vencedor em cima do perdedor e, no fim, o vencedor
    sozinho, de baixo, girando devagar. O sapo fica sempre na esquerda da tela e o Lookout3D na direita. Cada pancada
    treme a câmera e dá um soco de zoom.
  - O Lookout3D cai de costas no golpe final (o mod dele não tem animação de cair: a gente gira o desenho dele).
  - No fim: o preto, a pancada e o título com quem venceu, no lugar do "continua...". O chat diz quem venceu e
    quantos golpes acertaram.
  - **Testado com o LookOut3D 2.0 de verdade** (o jar que o LM mandou; só no Minecraft de teste, fora do repo): o mod
    acha a criatura dele sozinho (`lookout3d:lookout3d`). O `/lookout3d attack` não serve pra cena (só bate em jogador
    e só na caçada do mod dele), então a cena toca a animação do golpe direto (o agarrão, a pancada, o pulo, o braço e
    a risada dele); o dano e os efeitos são da cena. Se uma versão nova do mod dele mudar isso, a cena segue sem a
    animação do golpe.
  - O tombo no golpe final funciona com o desenho próprio dele (ele não usa o do Minecraft nem o do GeckoLib): o jogo
    desenha ele de novo, deitado de costas, só naquele momento.
- Protocolo de rede 17 (o pacote do duelo leva a luta inteira).

O que tinha pra testar na v0.7.103:
- **FroggyDude vs Lookout3D, o começo novo** (LM 12/12, depois de testar a 0.7.102). Sem a voz se o jar vier do
  GitHub sem o segredo FROGGY_VOZ_URL (o uivo vira o do lobo).
  - Os dois nascem JÁ de frente um pro outro e não giram mais (antes nasciam virados pro lado errado e viravam):
    corpo, cabeça e os valores de antes travados no servidor e no cliente durante a cena toda.
  - Roteiro (~10 s): o Lookout3D vem andando da beira; o FroggyDude surge na fumaça (sobe do chão; "FroggyDude entrou
    no jogo" no chat, como na entrada dele), fica na pose da entrada, uiva pro céu (a animação e o som da entrada) e
    dispara de quatro. O Lookout3D começa a correr um pouco antes dele.
  - O primeiro golpe varia a cada vez: o pulo em cima ou a mordida do sapo; o soco, a pancada no chão ou o pulo do
    Lookout3D. Pende pro mais forte deste mundo (60% a 75%, por DuelOdds). Logo depois do golpe, corte pro preto. No fim
    da cena o chat diz o mod achado e qual foi o golpe.
  - Os golpes do Lookout3D chamam `/lookout3d attack punch|slam|jump` rodado como a própria criatura da cena (não
    testado: o jar dele não baixa daqui). O latest.log mostra `[FroggyDude] duelo: /lookout3d attack ... -> ...`. Se
    ele não fizer o golpe, a cena faz o braço, o som e o sapo voando do mesmo jeito.

O que testar agora (v0.7.102):
- **FroggyDude vs Lookout3D** (LM 12/12), só com o mod LookOut3D 2.0 (PKFL, CurseForge) instalado junto. Sem ele o
  comando avisa e nada muda no mod. Por enquanto é a cena de TESTE: só o encontro, uns 15 s.
  - `/froggydude vs lookout3d`, olhando pra um lugar aberto: a arena fica uns 12 blocos na tua frente. O sapo do
    mundo vai pra lá (ou nasce um, se não tiver), agachado de costas. O Lookout3D chega andando da beira, com passos
    pesados. O sapo fareja e vira, o coração bate no close do Lookout3D, o sapo se contorce (os mesmos estalos e
    gemidos da raiva), grita, dispara no galope e pula. No meio do pulo, corte pro preto, uma pancada e o título.
  - 5 planos de câmera com faixas pretas, sem HUD, sem mão e sem andar. Tu não leva dano durante a cena.
  - Os dois ficam sem IA e sem dano durante a cena. O Lookout3D da cena some no preto; o sapo volta ao normal onde caiu.
  - O id do mod e da criatura do Lookout3D são achados com o jogo rodando (o jar dele não deu pra baixar daqui) e
    aparecem no chat quando a cena começa. Se vier errado, me manda o que apareceu.
  - Só animações que já estavam no mod (agachado, contorção, grito, corrida de raiva, pulo). O Lookout3D anda com a
    animação dele; os golpes dele (soco, agarrão, pancada, pulo, decapitar) ainda não entram, porque não dá pra mandar
    nele sem as classes do mod dele.
- **Quem vence** (base pronta, a cena ainda não chega lá): `/froggydude vs lookout3d chances`. Resistência = vida máxima
  x (1 + 4% por armadura + 2% por dureza); força = dano de ataque (5 sem esse atributo); sorte de 0,75 a 1,25 sorteada
  pela semente do mundo pra cada um. Quem precisa de menos golpes pra derrubar o outro vence. Mesmo mundo, mesmo
  vencedor; outro mundo pode virar. Se um for muito mais forte, a sorte não vira.
- Protocolo de rede 16 (pacote novo do duelo, estado novo DUEL).

O que testar agora (v0.7.101):
- **A disparada da raiva 2 com a corrida de raiva** (LM 01/12: "ele corre só durante um tempo e começa a galopar
  normalmente. Consegue deixar ele com a raiva?"). Vídeo aprovado em 01/12.
  - Depois do "FUJA! AGORA!", se tu fugiu pra longe, ele sai na corrida de raiva (a mesma da fase 2: em pé, braços
    jogados pra trás) e não volta mais pro galope.
  - A disparada (+70% de velocidade) agora dura até ele te pegar ou te perder (3 s sem ser tu o alvo, tu no criativo ou
    a mais de 64 blocos; se tu morrer ou sair, acaba na hora), no máximo 60 s. Antes eram 12 s fixos.
  - Nessa corrida não toca mais o "po-po-po" de quatro (ele está em pé). A poeira e a pancada dos passos seguem o ritmo
    dela, como na fase 2. Se ele para um instante no meio (parede, porta), fica em pé curvado, ofegando, como na fase
    2, em vez de agachar de quatro.
  - Enquanto a disparada dura, ele continua "transformado" (ignora 30% do dano), como já era nos 12 s antigos. Agora
    isso vale até a disparada acabar (no máximo 60 s).
  - **Correção:** nas notas da v0.7.97 eu escrevi que a raiva 2 já usava essa corrida. Não usava: lá ele ia de quatro.
    Agora usa.
- **De quatro atrás de comida** (LM 01/12: "ele anda até os mobs pra comer ao invés de poder também fazer o mesmo").
  Vídeo aprovado em 01/12.
  - Com fome, indo atrás do bicho, ele corre de quatro na velocidade de caça, como atrás de gente (antes ia andando em
    pé, mais devagar). Também quando vai até os pedaços de quem matou, pra comer.
  - Galopando rápido, o "po-po-po" pode tocar aí também, como em qualquer galope.
- **O mortal depois de comer** (LM 01/12: "Vai ser aleatório (chance 2x maior para jogadores)"). Prévia aprovada em
  01/12.
  - Quando termina de comer os pedaços (o banquete), às vezes ele levanta dando o mortal do emote, parado no lugar: sai
    da flexão pro agachado, dá a volta inteira pra trás e cai em pé. Leva 1,85 s.
  - Chance: 1 em 4 depois de comer bicho, 1 em 2 depois de comer jogador. Sem espaço em cima (teto baixo), ele levanta
    normal.
  - Crédito no COPYRIGHT, como as outras.
- **Conserto: o fim do mortal do renascer.** Na troca pra contorção, ele girava pelos pés e sumia dentro do chão por
  ~0,15 s. Agora termina a volta e segue, sem sumir (o mesmo conserto do mortal do ragdoll da v0.7.100).
- Pra testar:
  - raiva 2: `/froggydude raiva2` e corre pra mais de 12 blocos antes de acabar a parada;
  - comida: `/froggydude vontade fome 100` com uma vaca ou um porco por perto;
  - mortal depois de comer: deixa ele matar e comer um bicho (1 em 4) ou um jogador (1 em 2);
  - renascer: `/froggydude renascer` (o mortal é uma das duas versões; se ele sacudir a cabeça, repete).
- Próximo: a Mente etapa 2 (com as tuas respostas), depois os comandos novos.

O que tinha pra testar na v0.7.100:
- **O giro da raiva do céu no ritmo do emote** (LM 01/12: "usa para caber certinho com o áudio original"). Prévia
  aprovada em 01/12.
  - Deitado no ar, subindo durante a voz da profecia, ele gira 3,5 voltas (~94°/s; o emote faz 90°/s). Antes eram 5,5.
  - A última volta termina junto com a voz, e ele para virado pro mesmo lado de antes: a pausa lá em cima, o grito e o
    mergulho não mudaram.
- **O levantar do ragdoll com o mortal do emote** (LM 29/11: "ele não se levanta normalmente. Mas sim dando um
  mortal"). Prévia aprovada em 01/12.
  - Deitado de bruços, ele salta pro agachado e dá o mortal pra trás: sobe ~3 blocos, faz a volta inteira, cai em pé e
    mexe os braços. Leva 1,85 s (o levantar antigo levava 1,55 s).
  - Sem espaço em cima (teto a menos de ~3,5 blocos do chão), ele levanta do jeito antigo, pra não atravessar o teto.
  - O fim do mortal não dá o "giro relâmpago" na troca de animação: ele termina a volta e já sai correndo, sem desgirar.
  - Crédito no COPYRIGHT, como as outras.
- Pra testar: `/froggydude ceu` (o giro) e `/froggydude ragdoll` perto dele (ele voa; levanta sozinho em ~8 s, ou na
  hora se tu bater nele deitado).
- Próximo: o mortal depois de comer (LM 01/12: "Vai ser aleatório (chance 2x maior para jogadores)"), primeiro em
  prévia.

O que tinha pra testar na v0.7.99:
- **A raiva do céu com o tombo do emote** (LM 29/11: "É a outra raiva, quando ele sobe no ar (...) só precisa arrumar
  quando o froggydude cai para trás flutuando, aí sim ele começa a subir e descer em 'ondas'"). Prévia aprovada em 01/12
  ("Ficou incrível!").
  - **O tombo é o do emote:** quando a raiva começa, ele curva pra frente (~1 s, a cabeça cai), arqueia pra trás
    subindo 1 bloco e fica deitado no ar de barriga pra cima, as pernas penduradas e a cabeça jogada pra trás. Antes
    ficava reto ~2,8 s e caía duro, feito tábua.
  - **Deitado no ar**, subindo durante a voz: a pose do emote, respirando devagar. O giro deitado continua o do mod
    (~5,5 voltas durante a voz). O emote tem um giro próprio mais lento (uma volta a cada 4 s), que ficou de fora pra
    ele não girar dobrado.
  - **No mesmo ponto da voz:** ele termina de deitar aos ~3,5 s da profecia, como antes, e começa a subir. A subida
    lisa, a pausa lá em cima, o grito e o mergulho em ondas não mudaram.
  - Crédito no COPYRIGHT, como as outras.
- Pra testar: `/froggydude ceu` olhando pra ele (a cena começa na hora, contra quem mandou).
- Próximo: o mortal pra levantar (depois do ragdoll e depois de comer), primeiro em prévia.

O que tinha pra testar na v0.7.98:
- **A marreta do emote** (LM 29/11: "É o 'martelar' os players (...) só precisa centralizar melhor e aumentar a
  velocidade para ficar igual a dos vídeos"; LM 01/12: "na câmera, tu faz ela tremer como se ele tivesse acertando a
  câmera sabe? O tremor corresponde com os 'tai tai' e batidas da marreta"). Prévia aprovada em 01/12 ("MDS, CINEMA!").
  - **O movimento é o do emote:** sentado em cima da vítima, ele arqueia pra trás com os braços lá em cima e desce de
    uma vez, curvando até o chão (antes ficava ajoelhado e só descia os punhos).
  - **Mais rápida:** um golpe a cada 0,25 s, como nos vídeos (o emote parado faz um a cada 2 s). Cada pancada cai junto
    com o dano, o sangue e o "tai".
  - **Centralizada:** o punho desce a ~1,2 bloco dele (antes 0,8). Com a vítima a 1,5 bloco, cai no meio dela.
  - **O tranco na câmera:** a cada pancada a tela de quem apanha abaixa ~5°, torce um tiquinho (um lado de cada vez)
    e volta em ~0,17 s, por cima do tremor de sempre. No mesmo relógio da animação e dos socos do servidor: bate junto
    com o punho e com cada "tai".
  - Crédito no COPYRIGHT, como as outras.
- Pra testar: deixa ele te derrubar (ou `/summon froggydude:froggydude ~ ~ ~5 {DebugAttack:"SMASH"}`).
- Próximo: a raiva do céu com o emote (ele cai pra trás flutuando antes de subir), primeiro em prévia.

O que tinha pra testar na v0.7.97:
- **A fase 2 com a contorção e a corrida do emote** (LM 29/11: "É a famosa fase 2 que ele se contorce... Só precisa congelar
  a animação no timing (...) ele congela essa parte, daí sim toca a animação de correr da animação"). Prévia aprovada
  pelo LM em 01/12 ("MDS! INCRÍVEL TAMBEM!").
  - **A contorção** é a do emote: dobra pra frente, chicoteia pra trás e fica torto, as costas pra trás, a cabeça
    tombada e os braços jogados (a pose do print do LM). Leva 2,25 s.
  - **Congela nessa pose** até o grito (antes ele ficava curvado com a cabeça girando). O grito sai com ele congelado,
    como antes.
  - **A disparada** é a corrida do emote: braços jogados pra trás, cabeça torta. No nosso ritmo (0,3 s por ciclo,
    acompanhando a velocidade dele).
  - A **raiva 2** ("FUJA! AGORA!") dispara com a mesma corrida nova (as duas usam a mesma animação). Se quiser a antiga
    lá, é só falar. (Errado: não usava, lá ele ia de quatro. Corrigido na v0.7.101.)
  - O som não mudou: com o pacote de voz, a contorção toca o áudio original inteiro, com os estalos.
  - Crédito no COPYRIGHT, como as outras.
- Pra testar: `/froggydude fase2` perto dele.
- Próximo: a marreta do emote (centralizada e mais rápida), primeiro em prévia.

O que tinha pra testar na v0.7.96:
- **A decolagem do pulo do céu** (LM 29/11: "ele pula quando já tá bem para trás os braços, ele fica até a uma altura
  bem alta e aí toca a nossa animação de cair"). Prévia aprovada pelo LM em 30/11 ("MDS, CINEMA!").
  - A preparação agora é o começo do mesmo emote da corrida: os braços sobem pelos lados em V, são jogados pra trás com
    ele agachando, e aí ele sai do chão.
  - Ele sobe segurando essa pose (braços pra trás, corpo dobrado) até lá em cima. Aí vem a nossa queda, igual a antes: o
    braço de zumbi, o pisão e a cabeça balançando.
  - O ritmo é o do vídeo original do FroggyDude: os braços chegam lá atrás aos 0,4 s. O emote tocado parado é quase 2x
    mais lento.
  - Por dentro: o servidor solta o pulo 3 ticks depois (tick 11 em vez de 8). A animação no teu jogo começa a contar só
    depois da mistura entre animações (3 ticks); sem isso, ele saía do chão ainda de braços pra cima. O "raratatato"
    continua começando junto com o movimento.
  - Crédito no COPYRIGHT, como a corrida.
- Pra testar: deixa ele te caçar até ele dar o pulo do céu, ou `/summon froggydude:froggydude ~ ~ ~10
  {DebugAttack:"SKY_DROP"}` (ele só usa esse ataque).
- Próximo: o Horror Chase (a fase 2 congelando na pose contorcida e depois correndo), primeiro em prévia.

O que tinha pra testar na v0.7.95:
- **A corrida de quatro original** (LM 29/11: "a mesma dele correr de 4 (tá até com a poeira mano)"). É o 1º dos emotes
  (#80).
  - A "run" (ele caçando de quatro) agora é a animação do emote, adaptada pro corpo do FroggyDude:
    - o corpo bem dobrado pra frente;
    - o voo esticado, com as pernas pra trás;
    - as patas da frente batendo e as de trás juntando;
    - a cabeça olhando pra frente.
  - O ritmo continua o nosso, medido nos vídeos: 4 passadas por segundo na velocidade normal, mais rápido ou mais
    devagar conforme ele corre. No emote parado são ~1,3 por segundo; se tu achar que tem que ser mais lento, é um
    número.
  - A poeira das patadas continua, no mesmo ritmo.
  - Mão e pé não afundam no chão (a regra das nossas animações). Onde o emote enterrava a mão ~2 px, ele sobe ~1 px.
  - A escalada (de quatro na parede) continua com o galope antigo.
  - Crédito no COPYRIGHT: "adaptadas por Claude", sem o nome da origem, como eles pediram. O arquivo original não
    entra no repositório.
- Pra testar: deixa ele te caçar em campo aberto e olha ele de lado.
- Próximo: o começo do mesmo emote (os braços subindo e jogados pra trás) no pulo do céu.

O que tinha pra testar na v0.7.94:
- **O mergulho da raiva do céu de frente** (LM 30/11: "achei um bug na sua gravação: ele desce de costas por algum
  motivo").
  - A causa: o giro dele chega no teu jogo pelo pacote de movimento, e no mergulho rápido às vezes não pegava. Na
    gravação da 0.7.93 o teu lado ficou com ele virado a -142° (o resto do giro deitado da subida).
  - Agora o rosto dele vai sincronizado a cada tick do mergulho (o mesmo jeito dos ataques) e o corpo obedece ele.
  - Medido no jogo: nos 19 ticks do mergulho o corpo ficou a 0° da direção de ti (vem de frente, de boca aberta).
- **Borrão leve no mergulho** (LM 30/11: "adicione um leve blur enquanto ele faz o movimento de ondas até chegar no
  player").
  - É o mesmo borrão da cena de morte e da raiva 2: só borra o que se mexe (ele) e o cenário fica nítido. A força é
    0,25 (a raiva 2 usa 0,2; a cena de morte, 0,35).
  - Ligar o efeito trava a tela um instante. Por isso ele carrega no aviso "RUN FOR YOUR LIFE" (1,2 s antes, com ele
    parado lá no alto) e só borra durante o mergulho; desliga quando ele chega.
  - Só pra quem recebeu o aviso (quem matou e quem está perto).
  - No celular: é o mesmo tipo de efeito da raiva 2. Se lá funciona, aqui também; se engasgar, me fala.
- **O pente fino** (#74): 4 revisores leram o mod inteiro, e eu conferi cada achado no código antes de mexer. O que muda
  pra ti:
  - **Ele voltava do save congelado.** Salvar o mundo no meio da emboscada, da raiva 2, da entrada ou da raiva do céu
    gravava "sem IA" nele (o Minecraft grava isso pelo estado da cena), e ele voltava parado pra sempre. Só o renascer
    estava protegido. Testado: no meio do renascer, o save grava NoAI=0.
  - **As falas da perseguição nunca saíam a céu aberto** ("can't run, can't hide", "get back here"...). O diretor de
    voz achava que ninguém fugia nunca: no servidor o jogador não tem velocidade própria. Agora ele usa a velocidade que
    o combate mede. Testado: tu parado = calado; tu fugindo = "can't run, can't hide".
  - **O golpe gigante fazia ele voar só a metade.** O empurrão normal do golpe vinha depois do ragdoll e cortava o voo.
    Testado: voou 11,8 blocos (o normal, ~11).
  - **Sem a voz no jar**, o canto do "A, B, C..." de quatro segurava o canal da voz com som vazio e calava as outras
    falas. Agora, sem a voz, ele nem tenta.
  - **Manhunt.** Voltar de um save no meio da contagem soltava ele antes da hora, caçando imune. Agora ele fica segurado
    até a contagem acabar, olhando pra quem está mais perto. Os avisos de "não bate nele" também zeram quando a caçada
    acaba ou o mundo fecha.
  - **Emboscada.** Ele só some pra reaparecer atrás de ti quando ninguém está vendo. Antes só conferia a vítima, e o
    amigo dela via ele sumir.
  - **Invasão.** Sem lugar escondido perto, ele espera e tenta de novo. Antes aparecia mesmo assim.
  - **Procura (a Mente).**
    - Ele não procura mais quem está de trégua com ele, quem ele está evitando pra se curar ou quem ele acabou de comer.
    - A busca parte de onde ele viu ESSA pessoa (não outro jogador).
    - Um relance também conta como pista.
    - Sem pista nenhuma, ele procura em volta dele. Antes ia pro 0 0 do mundo.
  - **O 1º ataque do plano do manhunt** (o pulo do céu) às vezes era barrado pela IA Real. Agora passa.
  - **O grito do pulo do céu** para se o pulo é cancelado no meio (o alvo morreu, saiu...). Antes ficava gritando.
  - **Desempenho.**
    - Sem caminho pra sumir da vista, ele recalculava até 6 caminhos todo tick. Agora tenta 1 vez por segundo.
    - A busca de esconderijo tem teto de 400 raios de visão por vez. O pior caso eram ~2160 num tick só, e o celular
      sente.
  - **Outro mod que cancela a morte dele** (um totem de mod, por exemplo): antes ele se desmontava em cacos mesmo sem
    morrer. Agora só desmonta se morreu de verdade. Testado: a morte de verdade continua em cacos (57).
- Pra testar:
  - `/froggydude ceu` e olha pra cima quando acabar a voz: ele vem de frente, com um rastro borrado.
  - Foge dele em campo aberto, de dia: de vez em quando sai "can't run, can't hide".
  - Bate muito forte nele parado (ou `/damage`): ele voa longe.

O que tinha pra testar na v0.7.93:
- **O mergulho da raiva do céu** (LM 30/11: "sobre ele descendo com ódio no 'ritual': ele desce bem mais rápido em
  direção ao player + subindo e descendo (como onda) de forma muito rápida").
  - Lá de cima até a tua cara em **~1 s** (era ~2,2 s). O grito começa lá em cima, como antes; agora ele chega no meio
    do grito, e o resto do grito cobre a cara colada e o vermelho.
  - **A onda**: sobe e desce ~2 blocos pra cada lado, uma volta a cada 0,25 s (antes era um sobe-e-volta a cada 0,6 s).
    Agora ela é de través na linha do mergulho: de baixo, tu vê ele subir e descer na tela. Na vertical, com a descida
    rápida, ela só freava a queda (virava degrau, não onda).
  - **Ainda dá pra desviar**, com o mesmo tempo de antes: como ele vem mais rápido, a mira trava mais longe (~10 blocos
    em vez de 5). Entre travar e chegar continuam ~4 ticks (0,2 s), igual à 0.7.92.
  - Medido no jogo: chegou em 19 ticks; a onda foi de +2,1 a -2,1 blocos a cada 5 ticks e sumiu perto da trava (ele
    chega reto na cara). O gráfico antes × agora está no começo do vídeo.
  - Pra testar: `/froggydude ceu` e olha pra cima quando acabar a voz.

O que tinha pra testar na v0.7.92:
- **A raiva do céu sem onda na subida** (LM 26/11: "Quando ele cai e começa a subir, ele não fica em movimento de ondas,
  ele fica normal. Só quando ele desce do céu que fica em movimento de ondas sabe? Ex: Ele 'cai' para trás, enquanto
  começa a levitar, e aí sim ele desce do céu em movimento de ondas").
  - Agora: ele fica reto, cai de costas e sobe **liso** durante a voz de profecia (girando deitado, como antes), até
    virar um pontinho no céu. Nada de sobe-e-volta na subida.
  - A **onda ficou só no mergulho** (a descida até a tua cara), igual antes.
  - Medido no jogo: a altura dele na subida só aumenta (de -60 a -28, sem nenhuma volta pra baixo); no mergulho os
    passos variam (a onda). O gráfico antes × agora está no começo do vídeo.
  - Pra testar: `/froggydude ceu` (ele faz a raiva do céu em ti na hora).
  - A animação do emote "Possessed" (o corpo dele nessa cena) é outra coisa: continua esperando a autorização da
    Essential ou as tuas gravações de lado (#80).

O que tinha pra testar na v0.7.91:
- **A morte "lego"** (LM 26/11: "aquela animação que quando ele morre, ele desmonta? Igual lego? Só que hoje, ele tem
  uma chance de acontecer isso. Bora deixar como 100% (Pelo menos 1 morte precisa acontecer isso, sempre de primeira).
  E quando ele morre mesmo, basicamente ele desmonta em pedacinhos igual qualquer outro mob").
  - **A 1ª morte é sempre o renascer** (ele se desmonta, a língua junta os pedaços e ele levanta com metade da vida).
    Vale pra cada vez que ele aparece: morreu de verdade e voltou (manhunt, invasão), a 1ª morte desse de novo é o lego.
    Fica salvo no mundo: sair e voltar não conta como "outra vez".
  - **As mortes seguintes** ficam como antes: 35% de renascer (75% se foi explosão), e a raiva do céu na sorte dela.
  - **A morte de verdade**: o corpo dele se desmonta em cacos com física e sangue, igual aos mobs que ele mata (antes
    ele só tombava e sumia, como mob comum do Minecraft). Gore desligado: a morte normal.
  - Só não renasce com /kill, caindo no fundo do mundo ou na borda (como antes), e se não tiver chão embaixo.
  - Testado no jogo: 1ª morte (com 1 de vida e um golpe) = lego na hora; 2ª morte = na sorte (num teste morreu de vez,
    no outro renasceu de novo); morte de verdade = 63 cacos (os 16 cubos do modelo dele).

O que tinha pra testar na v0.7.90:
- **O som novo** (LM 28/11, "Novo som", o vídeo b5a2260d do TikTok: ele vem voando e berrando "AAAAAH!" e cai em cima
  com o "Give me your body!"). O áudio tem as duas partes; cada uma foi pro lugar dela no mod:
  - **O grito "AAAAAH!"** toca no ar, no bote em cima de alguém (o pulo que derruba). Na emboscada da mata, sempre
    (quando tu vira pro barulho e ele pula); no bote comum da luta, 2 em cada 5 (pra não cansar). Quando ele cai em cima,
    o que vem depois (a marreta ou o "give me your body") corta o grito, como no vídeo.
  - **O "Give me your body!"** virou a 4ª versão da fala de quando ele te derruba (vem na vez dela, depois das 3 que já
    tinham).
  - Separado da música do vídeo (Demucs) e no mesmo volume das outras falas. A batida ("BAM!") do meio do vídeo ficou de
    fora: não é a voz dele.
  - Só com a voz no jar. Sem ela, o bote continua calado como antes.
  - Pra testar: `/froggydude emboscada` e vira pra ele quando ouvir o barulho atrás.
  - **Atenção**: o jar do GitHub só tem o som novo depois que o segredo `FROGGY_VOZ_URL` apontar pro
    `FroggyDude-Voz-0.7.90.zip` (mandei junto).

O que tinha pra testar na v0.7.89:
- **Ninguém vê ele surgir nem sumir** (LM 25/11: "o teletransporte deveria ser dinâmico, nenhum jogador pode ver ele
  surgindo do nada/teleportando e o teletransporte deve ter sempre um porquê"; "fica estranho olhar para trás e ver o
  Froggydude sumir e aparecer do teu lado").
  - Quando ele reaparece escondido (voltando de longe ou de outra dimensão no manhunt, chegando na invasão, voltando
    depois de morrer ou da trégua, o diretor trazendo ele de volta, a emboscada na mata, o ir embora e sumir), o lugar
    tem que estar fora da vista de TODOS os jogadores, não só de quem ele caça.
  - Se não tiver lugar escondido agora, ele não aparece: tenta de novo no segundo seguinte. Antes, sem lugar escondido,
    ele aceitava qualquer lugar e podia aparecer na tua cara.
  - E ele só some se ninguém estiver vendo ele naquela hora.
  - Ficam como eram as cenas em que aparecer é o susto: o beco sem saída (cara a cara), a volta pela cama (tu dormindo),
    o vislumbre no canto do olho e o "I see you" nas costas.
  - Testado: preso numa caixa a 85 blocos, o manhunt trouxe ele pra perto em 10 s, nas costas e de lado do jogador
    (fora da vista), e ele caiu com o pulo do céu.

O que tinha pra testar na v0.7.88:
- **Autocorreção** (LM 25/11: "o froggydude vê que tá demorando demais para pegar o player, sendo que já era para ele
  ter chegado. Aí ele vê o local onde tá e planeja para sair dali/teleporta, e se o mod perceber que o froggydude parou
  de agir/pensar durante 1 minuto, ele recarrega automaticamente (reload) para continuar a caçada (o jogador não
  percebe)").
  - **Demorando demais pra chegar**: caçando alguém, 25 s sem conseguir chegar mais perto, ele muda o caminho. Mais
    20 s e ainda nada: sai de onde empacou e volta escondido nas costas da pessoa, a 10-18 blocos.
    - Só se ninguém estiver vendo ele, e num lugar que nenhum jogador enxerga. Se alguém está olhando, ele espera.
    - Não conta quando ele está devagar de propósito: atacando, comendo parede, encarando de longe, chegando de mansinho,
      cortando caminho, no susto, na espreita, colado em ti.
    - Uma saída dessas por minuto, no máximo.
  - **Parado 1 minuto, recarrega**: o destravador de antes continua (30 s parado sem motivo: larga tudo e volta a
    caçar). Se ele travar de novo logo depois (1 minuto sem agir), ele se recarrega: o mesmo FroggyDude (a mesma vida,
    o que roubou na barriga, o que aprendeu), com a cabeça zerada, no mesmo lugar. Só com ninguém olhando.
  - Comando de teste (admin): `/froggydude travar` trava a cabeça dele de propósito, pra ver o recarregar.
  - Testado:
    - preso numa caixa de bedrock fechada a 30 blocos: aos 25 s mudou o caminho; aos 45 s saiu escondido e voltou nas
      costas do jogador (12 blocos), e abriu com o pulo do céu;
    - travado de propósito: aos 30 s o destravador tentou; com 1 min recarregou e voltou a caçar na hora.

O que tinha pra testar na v0.7.87:
- **O tutorial no chat** (LM 25/11: "tem muita gente que nem entende como funciona e fica esperando o froggydude
  aparecer"). Entrou num mundo onde ainda não aconteceu nada (sem manhunt e sem ele no mundo), 3 s depois aparece no
  chat: "Para começar, digite: "/froggydude manhunt speedrun" para começar. Ou, espere entre 5 a 10 dias para ele surgir
  automaticamente no mundo".
  - O comando é clicável: clicou, ele vai pro chat e falta só dar Enter.
  - O "mundo" tem dica com o mouse em cima: com a invasão desligada, "Ative a configuração no mod para ele surgir";
    ligada, "Esta opção está ativada nas configurações, ele surgirá entre 5 a 10 dias (aleatório)".
  - Aparece toda vez que alguém entra e ainda não aconteceu nada; começou a caçada ou ele já chegou, não aparece mais.
    Em inglês pra quem joga em inglês.
  - A invasão agora sorteia o dia entre 5 e 10 (era 4 a 10), pra bater com o que o tutorial fala.
  - Testado no jogo em português e em inglês: o aviso, a dica no "mundo" e o clique no comando.

O que tinha pra testar na v0.7.86:
- **A tela anti-trapaça no idioma do jogo** (LM 30/11: os dois do Invincible continuam travando; a mensagem "pelo idioma
  do jogo"): quem joga em português (do Brasil ou de Portugal) vê a tua frase, "Odeio trapaças, que tal jogar limpo?" e
  "Humano." embaixo; em qualquer outro idioma, em inglês: "I hate cheating, how about playing fair?" e "Human.". Testado
  com o Minecraft em inglês e em português (o jar falso com o id do Viltrumite na pasta mods). O resto da tela não mudou.

O que tinha pra testar na v0.7.85:
- **Tela anti-trapaça** (LM 26/11: "se o jogador usar mods como 'viltrumite' e semelhantes (como aquele mod de adaptação
  da âncora), antes de iniciar o Minecraft aparece uma tela em preto escrito em vermelho: 'Odeio trapaças, que tal jogar
  limpo? Humano.'"; 29/11: "Wheel of Adaptation e algumas variantes. E sim, bloqueia qualquer botão do jogo do menu,
  apenas aquela mensagem que falei").
  - Com um desses mods na pasta, o jogo abre direto numa tela preta com o texto em vermelho, grande ("Humano." na linha
    de baixo). Não tem botão, o Esc não sai, nenhuma outra tela passa na frente (nem a inicial, nem o menu de pausa,
    nem a de outro mod) e a música do menu não toca. Abrindo direto num mundo, o mundo carrega por trás e só aparece
    a tela. Fechar o jogo funciona normal. Tirou o mod da pasta, o jogo volta ao normal.
  - **Quais mods** (os ids eu li dentro dos jars de verdade, baixados do CurseForge e do Modrinth):
    - a roda de adaptação (o Mahoraga) e as variantes: Adaptation Wheel, Mahoraga Wheel, Wheel of Mahoraga,
      Mahoraga's Wheel of Adaptation, Mahoraga Mod, Mahoraga / Mahoraga Adaptation, Mahoraga: Rebuild;
    - o Viltrumite e o voo dele (Viltrumite Flight), e os "semelhantes" com os poderes de viltrumita: Turtles:
      Viltrumites, Invincible Craft e o Official Invincible Mod;
    - variante nova de outro autor: pega pelo nome ou pelo id com "mahoraga", "viltrum", "adaptation wheel" ou "wheel
      of adaptation". Só "adaptation" não pega (tem mod honesto com essa palavra, tipo o Mystical Adaptations).
  - O que foi detectado fica escrito no `latest.log` ("mods de trapaça instalados..."); a tela mostra só a mensagem.
  - Mod alterado (o anti-porte da 0.7.75) continua vindo primeiro: a tela do código aparece antes desta.
  - Testado: com um jar falso (só a ficha do mod, com o id do Viltrumite, sem código nenhum), a tela inicial virou a
    tela preta; Esc, clique onde ficam os botões e a tecla do chat não abriram nada; direto num mundo, também. Sem o
    jar, o jogo abre normal. A regra dos nomes acertou 19 de 19 casos (10 de trapaça, 9 honestos parecidos).
  - Pra testar sem baixar mod de trapaça: `./gradlew runClient -PtrapacaTeste` (finge um).

O que tinha pra testar na v0.7.84:
- **Manhunt: o "corta caminho e espera"** (LM 30/11 escolheu: "de vez em quando (~a cada 2 min), quando tu foge na
  frente dele, ele adivinha teu rumo, corre fora da tua vista até um esconderijo marcado na tua frente e te espera;
  passou perto sem ver = bote. Mudou de rumo ou viu ele: volta a caçar normal").
  - **Quando**: só no manhunt, depois de solto. A 1ª vez pode vir 30 s depois de solto; depois, uns 2 a 2,5 min entre
    uma e outra (tentou e desistiu também conta).
  - **O que precisa**: tu correndo pra longe dele (parado não), ele de 8 a 40 blocos atrás, e um esconderijo que ele
    marcou (mata, breu ou passagem estreita) de 24 a 56 blocos na tua frente, a até 6 blocos do teu rumo.
  - **A conta**: ele só vai se der pra chegar lá, parado e escondido, antes de tu chegar a 14 blocos do lugar. Ele
    galopa a ~0,7 bloco por tick (os 15 b/s da config `caca_blocos_por_segundo`), tu correndo faz ~0,27.
  - **O canto**: perto do teu caminho (1,5 a 5,5 blocos de lado), tapado de onde tu vem (moita, tronco, morro). A
    conta de "tapado" é a mesma que o jogo usa pra saber se tu tá vendo ele, feita de 18, 12 e 7 blocos antes, com folga.
    Sem canto tapado, ele não tenta: em aberto tu veria.
  - **O caminho**: sai pelo lado, 12 blocos longe do teu rumo (fora da tua vista), dá a volta por trás do que tapa e
    encosta no ponto exato.
  - **Esperando**: agachado de quatro e calado (o diretor de voz cala as falas soltas; o susto "I see you" e a emboscada
    por trás esperam). Tu chegou a 7 blocos sem ter visto ele = bote (o pulo que derruba).
  - **Desiste e volta a caçar normal** se tu mudou de rumo (o esconderijo saiu da tua frente), se tu viu ele de verdade
    (um relance entre as árvores não conta: ~1 s vendo ele correr ou ~0,3 s vendo ele esperar), se não deu tempo, se tu
    passou longe ou se esperou 12 s à toa.
  - Na caçada ele segue lendo o terreno uns 36 blocos na tua frente (4 pontos por tick, leve), pra ter esconderijo
    novo onde tu vai passar. Carregou o mundo no meio do manhunt: ele recomeça a ler e a contar os 30 s.
  - Comando de teste (admin): `/froggydude cortacaminho` arma na hora (no manhunt, depois de solto).
  - **Testado** num mundo de teste (mata com troncos e moitas; o jogador correndo reto a 0,27 b/t; ele 20 blocos atrás):
    ele adivinhou o rumo, correu por fora a 0,5-0,75 b/t, encostou no canto com o jogador a 20 blocos, ficou tapado
    (conferido de onde o jogador estava) e deu o bote quando o jogador passou a 7 blocos. Na gravação, o jogador não vê
    ele em nenhum momento antes do bote.
  - Consertado no caminho (achei testando): ele chegava junto com o jogador e era visto (agora tem que estar escondido
    antes); parava a 1,5 bloco do canto, do lado da moita e à vista (agora encosta no ponto); o susto "I see you"
    roubava a cena (ele fora da vista); escondido ele também não via o jogador e largava o alvo depois de 3 s, bem na
    hora do bote (agora ele sabe pra onde o jogador vem).
  - O que eu não consigo saber daqui: como fica nas tuas florestas. Floresta de bétula ou carvalho tem pouca coisa
    tapando na altura dos olhos (só tronco fino), então ele vai tentar pouco. Floresta escura, selva, taiga com arbusto
    e morro tapam mais, então vai tentar mais.

O que tinha pra testar na v0.7.83:
- **Diretor de voz** (LM 30/11: "ele fala 'I see you hihihi, you can't hide from me' simplesmente de dia e do nada";
  "acho que seria bom um diretor de voz: ele aponta se tal situação exige essa voz em específico ou não (ele não manda
  nada principal, e não pode sobrepor)"). Toda fala passa por ele antes de tocar: ele olha o que a frase **diz** e o
  que está acontecendo, e só **deixa ou cala**. Não escolhe fala, não dispara cena e não mexe no resto da IA; e
  continua uma fala por vez (o canal único de voz segue valendo, nada sobrepõe).
  - **"I see you... you can't hide from me"**: só com o jogador se escondendo de verdade: agachado, no escuro (noite
    ou caverna), num lugar fechado (casa, caverna, até casa de vidro) ou no meio da mata, ou depois de sumir da vista
    dele. De dia, a céu aberto, andando normal: calado.
    - O teu caso: era a "chegada anunciada" da IA Real (ele atrás de ti sem ser visto, solta a frase e dá o bote). Ela
      só conferia "ela não me vê". Agora ele só escolhe essa chegada quando a frase cabe; senão chega calado.
    - O jumpscare raro (some, "I see you" nas costas, a câmera vira) também só começa quando a frase cabe.
  - **"you can't run, you can't hide", "get back here", "you think you can escape", "never lose prey", "become
    food"**: só com o jogador fugindo dele, escondido ou sumido da vista.
  - **"I'm hungry", "hey humans"** e as outras falas soltas: caladas enquanto ele está escondido de propósito
    (emboscada, espreita, invisível no susto, sumindo da vista pro plano do manhunt), porque falar entregaria ele.
  - O que ele calou aparece no `/froggydude pensamento` ("diretor de voz calou: ..."). E tem um comando novo de
    diagnóstico, `/froggydude diretorvoz`, que diz agora, pro jogador mais perto, se cada uma dessas falas "pode" ou fica
    "calada" e por quê.
  - Testado: de dia a céu aberto = calada; à noite = pode; dentro de uma casinha de vidro de dia = pode (lugar fechado).
- **O grito do pulo do céu acaba no impacto** (LM: "ele continua gritando mesmo depois de ter caído em cima do jogador
  por uns milésimos de segundos"): agora o grito é cortado no tick em que ele cai (na 0.7.76 seguia ~1 s, como no
  original) e a marreta entra no soco seguinte (testado: grito cortado no pouso, o canto da marreta 5 ticks depois).
  O pulão do pilar (quando ele encosta em ti no ar) também corta.

O que tinha pra testar na v0.7.82:
- **O "tai tai tai" da marreta em 2 variantes** (LM 30/11: "esqueci de avisar: os sons novos são variantes"): na 0.7.79
  eu tinha emendado os teus 2 vídeos um no outro. Agora cada marreta sorteia **um** dos dois e toca só o áudio dele:
  - variante 1 = só o vídeo 1 (as 17 sílabas da marreta e, pra chegar nos 24 socos, as 7 primeiras de novo);
  - variante 2 = só o vídeo 2 (as 12 sílabas, duas vezes).
  - A emenda de cada uma é no vão entre duas sílabas, no ritmo dos socos (desvio máximo de 0,045 s). Testado no jogo:
    numa marreta tocou a variante 1, noutra a 2 (conferi pela forma de onda da gravação: 91-93% com a certa, 38% com
    a outra).
- **A câmera virando pro lado errado na marreta** (LM: "isso é do seu teste ou é bug?"): era do meu teste. Na gravação
  da 0.7.80/0.7.81 o teste teleportava o jogador a cada tick com a rotação travada, e isso brigava com a câmera de
  quem está preso (que vira pelo lado mais curto até ele). Com a câmera livre (as marretas deste vídeo e a da 0.7.79)
  ela olha certo, pra cima, pra ele. Nada mudou no mod.
- O som mudou no pacote de voz: troca o zip do link do segredo FROGGY_VOZ_URL pelo **FroggyDude-Voz-0.7.82.zip**.

O que tinha pra testar na v0.7.81:
- **Nos 45 s do manhunt ele só encara** (LM 30/11, com print dele agachado de quatro: "acho que é o certo ele ficar
  encarando os jogadores, fica parecendo bug ele assim"): saiu o agachar farejando e o olhar em volta. Ele fica em pé
  te encarando a contagem inteira; com mais de um jogador, encara um de cada vez (uns 3 s cada), e nos últimos 3 s
  quem está mais perto. De vez em quando só o som de farejar. O mapa e o plano continuam rodando por baixo, em
  segredo, igual na 0.7.80 (quem caçar primeiro e o 1º ataque pelo terreno).
  - Testado: 45 s em pé, virado pro jogador o tempo todo (a mira da cabeça ficou em 0° em todas as amostras); o plano
    saiu e o 1º ataque foi o pulo do céu, como antes.

O que tinha pra testar na v0.7.80:
- **Manhunt: nos 45 s ele mapeia a área e planeja** (LM 29/11: "durante os 45 segundos, o froggydude fica mapeando a área
  e planejando o melhor jeito possível para assustar/matar os jogadores"; 30/11 tu escolheu: perto, olhando e
  farejando; planejar quem caçar primeiro, esconderijos e atalhos e o 1º ataque pelo terreno; o plano é segredo):
  - **o que tu vê**: ele fica onde apareceu, mas não fica só te encarando: vira devagar pros lugares que está marcando
    (a mata, o breu, a água, um morro), agacha de quatro e fareja (com o som), e de tempos em tempos encara cada
    jogador uns segundos, medindo. Nos últimos 3 s encara quem está mais perto;
  - **o que ele faz por baixo**: lê o terreno em volta de cada jogador (40 blocos, um pouco por tick pra não pesar no
    celular, e de novo quando o jogador anda): mata fechada, breu, passagem estreita, água, mirante; embaixo da terra,
    as galerias escuras e os corredores. Também conta quem bateu nele na contagem;
  - **o plano, na hora de soltar** (segredo: só aparece no `/froggydude pensamento`):
    - **quem caçar primeiro**: quem está sozinho longe dos outros, o mais fraco (sem armadura, machucado), quem bateu
      nele na contagem e quem está mais perto (com um jogador só, é ele);
    - **o 1º ataque pelo terreno de quem ele escolheu**: na mata fechada, ele **some entre as árvores** (sai da tua vista
      pelo lado dele, sem passar por ti) e vem a **emboscada** (escondido atrás de ti, o graveto/"I can see you", olhou =
      bote); no céu aberto, o **pulo do céu**; **embaixo da terra**, ele some no escuro e vem o **susto** ("I see you"
      nas costas, a câmera vira, a marreta). Nada disso por sorteio: é consequência do plano. Se tu chegar colado nele
      (3 blocos) ou passarem 8 s sem dar, ele caça normal;
    - os lugares marcados ficam guardados pro resto da caçada (o uso deles durante a caçada inteira vem na próxima
      versão, como tu pediu: "esconderijos e atalhos").
  - Testado nos 3 terrenos (mundo de teste): campo aberto = "abre com pulo do céu (100% de céu aberto)" e o 1º ataque
    foi o pulo do céu; mata = sumiu entre as árvores e a emboscada saiu; caverna = apareceu dentro dela (antes
    aparecia em cima do teto), sumiu no escuro e o susto saiu.
  - Consertos que o teste achou: o "parado" dele acabava uns ticks antes da soltura e ele atacava sem plano; numa
    caverna, ele aparecia na superfície (o lugar "à vista" era procurado de cima pra baixo).
- **Marreta → comer vivo** (tu aprovou o conserto: "conserta: marreta e come vivo"): com jogador, depois dos 24 socos ele
  passa direto pro comer vivo, sem soltar (o "preso" acabava no mesmo tick do fim da marreta e ela era solta). Testado:
  "esmagou: agora come vivo" e o "give me your body" logo depois.

O que tinha pra testar na v0.7.79:
- **O "tai tai tai" da marreta igual ao original** (LM 29/11: "o 'tai tai tai' dele tá errado, aqui o original"; "só
  pega a parte da marreta", 2 vídeos):
  - antes, cada soco sorteava um "tai" solto (de 4) com o tom mudando um pouco: soava picado. Agora é **o áudio original
    de uma vez**, a voz e as pancadas juntas, como tu pediu no pulo do céu ("é junto com o áudio original");
  - os teus 2 vídeos têm o canto no mesmo ritmo: **4 "tai" por segundo**, o mesmo dos socos do mod (1 a cada 0,25 s). Cortei
    só a marreta de cada um (sem o fim do 1º e o começo do 2º, que tu disse que gravou errado) e emendei os dois no vão
    entre duas sílabas: **2 versões de 6 s com 24 "tai"**, uma pra cada um dos 24 socos (sorteia uma por marreta);
  - o canto entra **no 1º soco** e para quando a marreta acaba (soltou, comer vivo, ragdoll, alvo morreu). Enquanto ele
    toca, o soco não tem som próprio (o original já tem a pancada). Medi na gravação: cada sílaba cai a até 0,05 s da
    pancada (no original também começa um tico antes da pancada);
  - na marreta ele não fala mais o "give me your body" no começo nem as falas de "em cima" no meio: é só o canto, como
    nos vídeos. O "give me your body" segue no bote normal e no comer vivo;
  - caiu do pulo do céu direto na marreta: o grito do pulo termina primeiro (~1 s) e o canto entra no soco seguinte;
  - o som fica pré-carregado: sem isso, na 1ª marreta da partida o canto entrava ~0,14 s atrasado (o jogo carregando o
    arquivo na hora).
  - Sem a voz no jar (o jar do GitHub sem o segredo), fica como antes: pancada + "tai" do Minecraft por soco.
- O som novo está no pacote de voz: troca o zip do link do segredo FROGGY_VOZ_URL pelo **FroggyDude-Voz-0.7.79.zip**
  (mandei na conversa). Os 4 "tai" soltos continuam no pacote (são o jeito antigo, sem uso com a voz).

O que tinha pra testar na v0.7.78:
- **Manhunt, os 45 s antes de ele ser solto** (LM: "durante os 45 s ele fica imune a qualquer dano, e se o jogador
  tentar bater, aparece em baixo na hotbar 'Se preocupe com o ender dragon, não com ele.' em amarelo"; "cada golpe tira
  5 segundos do contador"):
  - nada machuca ele na contagem (só o /kill e o fundo do mundo);
  - quem bate nele vê o aviso amarelo em cima da hotbar por 2 s (no modo sobrevivência: "Se preocupe em sobreviver,
    não com ele.", já que lá o objetivo não é o dragão);
  - **cada golpe tira 5 s da contagem** pra todo mundo (bater sem parar solta ele na hora).
  - Testado: 3 golpes (um de 5000) e a vida ficou em 500; a contagem caiu 15 s; o aviso apareceu em amarelo.
  - Ainda falta (próxima versão): ele **mapear a área e planejar** nesses 45 s.

O que tinha pra testar na v0.7.77:
- **Raiva 2 no tempo do original** (LM 29/11: "sincronizado com o áudio original", "comparar lado a lado"): as tuas duas
  gravações (23/11) são do mesmo vídeo do YouTube ("WHAT HAPPENED TO ME???", 3:26 e 3:41). As trocas de pose começam
  em ~3:31,5 e ele sai da pose e se lança em ~3:46: tirando as trocas (1,6 s), **~13 s parado**. Era 25 s; agora 13 s.
  - Mandei o vídeo lado a lado (original em cima, nosso embaixo): as trocas de pose alinhadas pelo som da contorção
    (primeiro com o áudio do original, depois com o nosso), os ~7 s que o vídeo de referência pula, e o fim alinhado
    na saída da pose. O fim bate: nos dois ele sai da pose de repente, fica em pé 1-2 quadros e se lança de braços
    abertos (o vídeo de referência acaba logo depois do começo do bote; o resto, a gente não tem como comparar).
  - Não achei uma "descida" nas tuas gravações: se for outra coisa (ele descendo de algum lugar), me diz o segundo do
    vídeo.

O que tinha pra testar na v0.7.76:
- **Pulo do céu igual ao original** (LM 29/11: "é junto com o áudio original, não só voz"; "ele faz o 'raratatato' para
  avisar que vai pular"; um agente comparou o original com o nosso lado a lado e listou as diferenças):
  - agora é **um áudio só, o original inteiro** (4,6 s): o "raratatato!", o vento crescendo e o grito da queda, sem
    cortar os graves (antes eram dois pedaços só com a voz, sem o vento);
  - o "raratatato" é o **aviso**: começa no agachar, **antes de sair do chão** (antes começava no pulo);
  - o grito **não para no pouso**: segue ~1 s depois do impacto, como no vídeo (antes era cortado no chão). Sem o baque
    do pouso e sem o "give me your body" por cima enquanto o grito acaba (no original não tem pancada);
  - pra quem é o alvo, o som toca **"na cabeça"**, no volume cheio, como no vídeo (antes, de longe, chegava 10 a 24 dB
    mais baixo). Quem está em volta ouve saindo dele. O "baixo lá em cima, alto caindo" agora vem do próprio áudio
    original, que cresce uns 11 dB do começo do grito até o fim;
  - se o pulo não sair (sem céu, sem chão), o aviso para na hora.
  - Testado: um som só, do agachar até ~1 s depois do pouso, sem buraco no meio e sem fala por cima. Mandei o vídeo
    lado a lado (original em cima, nosso embaixo, alinhados), primeiro com o áudio do original, depois com o nosso.
  - Não dá pra copiar (é edição do vídeo do TikTok): os cortes de câmera (rosto, vista de cima, a criatura, tela preta).
- O som novo está no pacote de voz: troca o zip do link do segredo FROGGY_VOZ_URL pelo FroggyDude-Voz-0.7.76.zip
  (mandei na conversa); os dois sons da 0.7.74 do pulo saíram.

O que tinha pra testar na v0.7.75:
- **Tela anti-porte** (LM 29/11: "qualquer mínima mudança no código do mod, ele simplesmente trava"; "apenas naquela
  instalação"). O jar agora leva dentro uma lista com a impressão digital (SHA-256) de cada classe e arquivo do mod. Ao
  abrir o jogo, o mod relê o próprio jar e confere:
  - mexeram em qualquer classe ou arquivo do mod (ou puseram/tiraram um): tela preta com o texto bem apagado "Se eu
    fosse você, eu pedia permissão para o criador do mod para continuar o porte..." e um campo de código. Esc não
    fecha, nenhuma outra tela do jogo passa na frente. Código errado: aparece um "não" apagado;
  - o código certo (o que tu me passou; no repo só fica uma "impressão" lenta dele, nunca o código em texto) libera
    **só aquela instalação** (uma marca em config/ que não vale se copiada pra outra pasta do jogo);
  - **outros mods não contam** (só o arquivo deste mod é lido); a pasta da voz também fica fora (não é código);
  - se o jar não puder ser lido (lançador diferente), não trava ninguém, só avisa no log: melhor deixar passar uma
    cópia mexida do que trancar quem joga a cópia certa;
  - **fechar o jogo sempre funciona**; nada além da marca em config/ é escrito.
  - Testado: o jar oficial passa ("ok, 342 arquivos conferidos"); uma cópia com 1 letra trocada numa classe travou na
    tela; Esc não fecha; código errado = "não"; código certo = o jogo segue; abrindo de novo, não pede mais; apagando a
    marca, pede de novo.
  - Limite honesto: o código-fonte é público. Quem copiar o código daqui e apagar a conferência passa. A tela pega quem
    pega o jar e mexe sem ler, e o aviso de direitos autorais deixa claro que é proibido.
- **Aviso de direitos autorais** (LM: "se qualquer outra IA ler, vai ter o aviso dentro do código"): `COPYRIGHT.md` (na
  raiz e na pasta do mod) e um cabeçalho curto no topo de **todos os arquivos .java** do mod: todos os direitos
  reservados, proibido portar, redistribuir ou publicar versões modificadas sem permissão por escrito; o personagem e a
  voz são do FroggyDude, usados com autorização.

O que tinha pra testar na v0.7.74:
- **Pulo do céu (o ataque), sons novos** (vídeo do LM 29/11): na hora de pular, o **"raratatato!"**; lá no alto, quando
  ele começa a cair, o **grito da queda ("Ooaaarhh!!")**, que sai **baixo lá em cima e cresce** enquanto ele desce em
  cima de ti (o som anda junto com ele); **pousou, o grito acaba** (só na queda). O "ya" de antes ficou só pros pulos
  comuns.
  - Testado: o "raratatato" sai junto com o pulo, o grito começa no ponto mais alto (~35 blocos acima) e para no pouso.
  - Achei e consertei um detalhe: lá em cima ele fica longe demais e, com o volume normal, o jogo nem mandava o som pra
    ti (o servidor só manda pra quem está a 16 blocos x volume). Agora o grito alcança 64 blocos e no teu fone vai de
    ~25% lá em cima até 100% no pouso.
- **Galopando de quatro rápido** (vídeo do LM 29/11): o **"po-po-po-po!"** (3,2 s). Só na fase 1 (a fase 2 tem o grito
  de correr dela), quando ele está há meio segundo galopando rápido atrás de alguém e sem falar outra coisa; no máximo a
  cada 12-24 s, pra não virar barulho de fundo. Uma fala importante (tipo o "I see you") ainda corta ele.
  - Testado: tocou galopando atrás de mim, inteiro, ouvindo de longe.
- Os três sons estão no pacote de voz (dentro do jar). O jar do GitHub Actions só leva eles se o zip da voz do segredo
  FROGGY_VOZ_URL for trocado pelo novo (FroggyDude-Voz-0.7.74.zip, mandei na conversa).

O que tinha pra testar na v0.7.73:
- **"A, B, C, D, E, F, G..." fora de hora** (LM 29/11: "toca quando o jogador já está sendo perseguido / num local nada
  a ver pra ter tensão"). A causa: bastava ele estar caçando alguém a 8-40 blocos e a pessoa não estar olhando pra ele
  **naquele segundo**. Quem foge olha pra frente, então ele cantava correndo atrás de ti, até de dia no campo aberto.
  Agora ele só canta quando:
  - tu está há **15 s sem ver ele** (não sabe onde ele está);
  - ele **não está correndo** atrás de ti (está andando escondido, espreitando ou esperando);
  - **não é manhunt** (lá tu sempre está sendo caçado);
  - o lugar **dá medo**: escuro (noite, caverna), mata fechada, ou corredor/labirinto/caverna/casa (6 das 8 direções
    tapadas a menos de 8 blocos);
  - e continua raro (no máximo a cada 1-2 min, e não toda vez que dá).
  - Testado: a perseguição de dia no campo aberto que fazia ele cantar (reproduzi antes de consertar) agora fica
    calada; num corredor de pedra de dia e no campo à noite ele canta. No teste os 15 s viraram 3 s (senão ele me
    alcançava antes).
  - Consequência: o alfabeto vai tocar bem menos. Se achar que sumiu demais, me fala.

O que tinha pra testar na v0.7.72:
- **Vida 500** (LM 29/11: "os jogadores falaram que ele tem pouca vida"; antes 250). O FroggyDude que já está no mundo
  sobe na mesma proporção (com metade da vida, continua com metade).
- **Golpe que mataria ele de vida cheia** (arma de mod que "mata de uma"; LM: "vai anular 100% o dano e vai se adaptar"):
  **anulado**, toca um baque de bigorna, ele cai no ragdoll (se estiver de pé) e **se adapta**: dali em diante aquele
  golpe (aquela arma, ou aquele tipo de dano) tira **no máximo 30** (6% da vida). O golpe normal da arma continua igual.
  A adaptação fica salva no mundo. Conta a vida máxima, não a que sobrou: o golpe final de quem baixou a vida dele aos
  poucos continua matando.
  - Testado: espada de netherite com 5000 de dano: anulado e ragdoll; de novo com 5000: 30; golpe normal dela (8): 8;
    com 1 bilhão: 30. Espada de ferro com 900 (outra arma): anulado de novo; o golpe normal dela (6): 6.
- **Golpe gigante** (mais de 60 de uma vez, 12% da vida): 98,9% das vezes vira 60 (a vida baixa aos poucos, nada de
  "metade da metade" de explosão); se foi bem grande (200 ou mais), ele cai no ragdoll. Em 1,1% das vezes passa inteiro
  (a sorte do "98,9%"; se preferir que nunca passe, me fala). TNT normal (até ~57) não muda nada.
  - Testado: explosão de 200: 60.
- **Transformado** (fase 2, raiva, disparada da raiva 2): ignora 30% de todo dano.
- **Machado**: bate nele como espada de pedra (5). Testado: machado de diamante (9): 5.
- **Bala de arma de mod (TaCZ)**: fora da fase 2 continua 10% (caído no ragdoll, 50%). Na fase 2 ele **não é mais
  imune**: a bala faz ~2% (3%, menos os 30% de transformado), com som de escudo. Flecha na fase 2 continua sem fazer
  nada.
- **Escudo** (LM: "arrancar o escudo do jogador e jogar longe, tirando metade do HP do escudo"): o golpe dele no escudo
  levantado arranca o escudo da mão e **joga de lado** (cai a uns 8-10 blocos; dá pra pegar de volta depois de 2 s),
  com **metade da durabilidade gasta**. Escudo já gasto arrebenta na mão. Ele **não dá mais a volta** no escudo do
  jogador (vai de frente e arranca).
  - Testado: no bote dele o escudo sai voando (a câmera do bote esconde o voo; no vídeo tem também um golpe dele de
    perto, em terceira pessoa, pra ver o escudo indo embora).
- **Fôlego infinito**: não se afoga. Testado: 28 s embaixo d'água com o ar em 0, vida parada em 500 (antes perdia 2 por
  segundo).
- **Bicho do mar** (peixe, lula, golfinho, axolote, tartaruga): não é comida. Se bater nele, ele revida como com
  qualquer um.
  - Testado: com fome no máximo, ficou 12 s no meio de 2 bacalhaus, 2 peixes tropicais, salmão, lula e axolote sem
    tocar em nenhum; apareceu um porco, foi direto nele.

O que tinha pra testar na v0.7.71:
- **Ele segue o caminho que tu fez** (LM 28/11: "ele se perde pra chegar no jogador e quebra os blocos errados, em vez
  de seguir o caminho que ele fez"). Quando ele empaca (o caminho do jogo desiste em rota longa ou torta), a ordem agora
  é: **o teu caminho** (o teu rastro, ponto a ponto, de ~20 em ~20 blocos), **subir** (tu lá em cima, com parede até
  ti), **a porta da tua toca** (antes da parede do lado) e só então a parede em linha reta ou a torre de blocos.
  - Testado: um muro de 120 blocos com uma passagem só, lá no fim; tu dá a volta e para do outro lado. Ele foi pelo teu
    caminho até a passagem, te viu pelo vão e caiu em ti, **sem quebrar nada** (antes: língua no muro em linha reta).
  - **Sem vai e volta**: ele insiste no caminho enquanto está avançando e, se travar, replaneja dali (no 1º teste ele
    voltava pro ponto mais perto em linha reta e ia de novo).
  - **O faro não trava mais** quando o cheiro fica do outro lado de um muro: antes ficava parado ali pra sempre; agora
    passa pro "caminho dela".
  - Tu numa torre: ele sobe; se a subida trava, a língua no bloco embaixo de ti continua sendo o plano B.
- **Armadura** (LM: "com armadura ele tira o mesmo que sem"): o golpe dele sobe o bastante pra que, depois da armadura
  e da Proteção, sobre o dano de quem está sem armadura (a Resistência de poção ainda vale). Testado com diamante
  completo e Proteção IV: golpe de 5 chegou 5, de 8 chegou 8. A armadura gasta mais.
- **Estalactite/estalagmite**: as pontas que encostam nele ele arrebenta (testado: túnel de caverna de teto baixo com
  4 fileiras de pontas, passou direto).
- **Sapos**: nunca ataca nem come sapo ou girino (testado: com fome, passou do lado de 3 sapos e comeu o porco).
- **Teia**: só 15% mais devagar (antes 75%, e perdia o embalo a cada passo).
- **Gelo**: corre como no chão normal (testado: mesma velocidade da grama; antes escorregava e passava dos pontos).

O que tinha pra testar na v0.7.70:
- **Vozes** (LM 29/11: "fala por cima ou fora de hora"; comparei com a 0.7.43 e medi cada som do pacote de voz). As falas
  da fila são chamadas nos mesmos lugares da 0.7.43; o que mudou depois foi o monte de som novo da voz dele (grito,
  profecia, alfabeto, grito do beco...) e nem todos respeitavam o "canal único" (uma voz por vez):
  - **morte com a raiva do céu**: o "no, no, noooo" e a voz de profecia começavam juntos (testado: os dois no mesmo
    tick). Agora a fala de morte entra no canal e a profecia corta ela; no renascer ela toca inteira, sem nada por cima;
  - **o grito da transformação (13,6 s)** segurava o canal só 2,5-3 s em dois casos (a raiva depois do ragdoll e o grito
    de reserva da fase 2): a fala seguinte entrava por cima do grito. Agora segura o grito inteiro (o que corta, tipo
    "give me your body", ainda corta depois da janela quieta);
  - **cenas com a voz dele** (profecia do céu, raiva 2, ribbits subindo do irritado, entrada): apanhando ali ele fica
    calado (antes o gemido/grunhido entrava por cima);
  - **gemido do tiro** e **ribbit do diretor** agora passam pelo canal; o **grito do beco sem saída** saía em 3 cópias
    e a do lugar dele sorteava outra variação (às vezes dois gritos diferentes juntos): agora é o mesmo clipe;
  - **o alfabeto escondido** para quando a briga começa ou quando tu vê ele (antes ele cantava mordendo);
  - **fala atrasada** ("want more" depois de comer, "hiding") espera no máximo 3 s (antes 6 s: saía quando ele já
    estava em outra);
  - a duração de cada som da voz foi medida no pacote (os que faltavam ficavam com 1,5 s e o canal soltava antes do
    som acabar).
  - Testado no jogo com um registro de todo som dele: transformação (ribbits, contorção, grito inteiro, gritos
    correndo) e morte com raiva do céu: nenhuma voz por cima (só os ribbits do irritado encostam um no outro, de
    propósito: é o crescendo). Se ainda ouvir fala FORA DE HORA, me diz a situação (o que ele estava fazendo e o que
    falou) que eu acho.

O que tinha pra testar na v0.7.69:
- **Conserto urgente da 0.7.68** (LM 25/11: "piora geral em bugs e inteligência, ele fica parado do nada; no manhunt anda
  como um mob normal e não procura de verdade; ele precisa saber a localização exata, como a bússola do manhunt do Dream").
  A causa (achada com um registro por segundo do que ele faz, nos testes no jogo):
  - na 0.7.68, quando ele **não te via**, o combate (que escala, come bloco, arromba, sai de buraco, pula) ficava
    **travado**, e quem agia era a procura nova, que **só sabia andar**. Caminho que falhava (cratera da raiva do céu,
    parede, casa fechada) = ninguém agia = **parado**. E o alvo nunca era largado, então o **faro** (que segue o teu
    rastro) também não ligava;
  - no manhunt, a "bússola" dava só a direção a cada 10 s e ele procurava andando devagar.
- **Manhunt = bússola do Dream**: ele **sempre sabe onde tu está** (qualquer modo), te põe na mira de novo sempre que fica
  sem alvo (como antes da 0.7.68) e vem **direto**: **sem a espreita** (seguir devagar e encarar) e **sem o susto de longe**
  (barulho escondido, sumir e ficar ~12 s longe) no manhunt. Testado: solto, te pegou em 3 s no campo aberto; tu atrás de
  um muro a 60 blocos, ele contornou o muro e caiu do céu em ti em ~10 s, sem parar.
- **Fora do manhunt**: o combate volta a cuidar da caçada (como na 0.7.67); a Mente continua nos olhos: ele só **começa** a
  caçar quem viu (cone, luz, agachado), ouve barulho e vai ver. Te perdeu de vista por **8 s** (olhos da Mente): larga a
  mira e vai no **faro, pelo caminho que tu fez**; cheiro bem perto ou atrás da parede = te põe na mira e **arromba** de
  novo (a 0.7.68 tinha trocado isso por "procurar em volta"). Os alcances do faro voltaram (24 / 40 blocos).
- **Procura** (barulho, pista de longe): só sem alvo; com rastro fresco de quem sumiu, o faro segue ele. Lugar que ele
  não alcança (sem caminho, 2 s sem avançar) **sai da lista** e ele vai pro próximo (antes ficava parado ali). Anda
  firme (não mais no passo de mob à toa) e olha em volta mais rápido.
- **A espreita** ("apavorar": seguir de longe e ficar encarando) fora do manhunt: **3 a 6 s** (era 8 a 15 s parado te
  encarando; no teste de noite, a 12 blocos, ficou 8 s parado na 0.7.68 e 4 s agora).
- Caçando alguém que ele está vendo, **barulho ou vista de outra pessoa não tira ele da caçada** (antes trocava o foco e
  ele "esquecia" o alvo).
- A procura não carrega mais pedaço do mapa à toa (ler bloco em chunk descarregado carregava ele na hora: pesado no
  celular).
- **Teu vídeo 4** (vila de noite, "FUJA! AGORA!" na tela, ele parado na pose de braços "()"): é a **raiva 2**, os 25 s
  parado que tu pediu (v0.7.47), não bug. Se quiser mais curto, é só falar.
- Mundo -dev / `-Dfroggydude.debug`: uma linha `[FROGGYTRACE]` por segundo (estado, alvo, o que a Mente acha, metas, se
  anda), pra achar o próximo "parado".

O que tinha pra testar na v0.7.68:
- **A Mente do FroggyDude, etapa 1** (LM 24/11: "uma IA que realmente pensa e não faz nada sem sentido"; plano em
  `PLANO.md` seção 13). Ele não sabe mais onde tu está sem perceber:
  - **olhos de verdade**: só vê o que está na frente dele (~130°), de longe menos, **no escuro e agachado bem menos**,
    vidro deixa ver, folha e parede não. Antes de ter certeza, **vira a cabeça pro que viu de relance**. Encostado, sente
    mesmo de costas. Parou de encarar quem estava atrás dele (olha em volta à toa, e é assim que te acha);
  - **ouvidos**: passos (agachado quase nada, correndo mais), porta, baú, bloco quebrando/posto, comendo, flecha, água,
    queda, alguém se machucando, explosão: vira a cabeça e vai ver (ainda sem teste isolado no jogo);
  - **perdeu de vista = não sabe**: corre uns 2 s pra onde tu foi, e depois **procura** onde tu provavelmente está (onde
    te viu por último e pra onde tu corria); chegou, **para e olha em volta**; não achou, a procura vai abrindo (até onde
    tu poderia ter corrido); depois de ~45 s (só barulho: ~20 s) **desiste** com raiva. Antes ele ia direto pra tua
    posição real por 8 s e no manhunt nunca perdia;
  - **faro honesto**: cruza o teu rastro onde passa perto (10 blocos) e segue marca a marca; antes pegava a marca mais
    nova num raio de 24 (a tua posição de meio segundo atrás). De perto, atrás da parede, o cheiro diz "está por aqui"
    (ele procura em volta), não "está ali" (antes punha tu na mira como se visse);
  - **manhunt com bússola** (LM: "só direção"): de 10 em 10 s ele sabe a direção geral, não o lugar; acha vendo, ouvindo
    ou farejando. Quem sangra (sem braço) deixa cheiro que chega de longe, mas só a região;
  - quem põe o alvo nele sem ele ter visto (diretor, manhunt, faro) agora só dá a região (erro de 1/4 da distância);
  - **`/froggydude pensamento`**: mostra o que ele está pensando e por quê (ex.: "perdi Dev de vista: ela foi pra ...",
    "procurando há 12 s, 30 lugares possíveis", "desisti de procurar: perdi"). No mundo -dev sai tudo no log.
  - Testado no jogo: de costas não te nota; te vê de relance, confirma e vem; tu some, ele procura onde te viu, abre a
    procura, desiste, pega teu rastro, o rastro acaba (teleporte), varre a área e te acha pela janela da caixa.
  - Ainda não mudou (próximas etapas): os sorteios (irritado do nada, jumpscare 40%...), as falas fora de contexto, o
    combate ainda vê 360° enquanto está lutando colado, e o decisor ainda não manda no combate.

O que tinha pra testar na v0.7.67:
- **O sistema de fuga** (item 7 da fila; LM 24/11 escolheu os 3):
  - **Adrenalina**: com **3 corações ou menos** e ele **te caçando a até 10 blocos**, tu ganha **4 s de velocidade
    forte** (Velocidade III), a **borda da tela pulsa vermelha** e o **coração bate** alto; depois **cansa** (3 s lento).
    Uma vez a cada **90 s**.
  - **Empurrão na hora certa**: quando ele dá o **bote** (o pulo baixo em ti), **bate nele quando ele já está no ar e
    perto** (~4 blocos, ~0,3 s antes de chegar): o bote acaba ali, ele é **jogado pra trás** (faísca, barulho de escudo)
    e fica **tonto ~2 s** (a pose cansada), depois volta. Bateu cedo/longe, ou não bateu: o bote derruba como sempre.
  - **Isca**: **joga carne no chão (Q)**, crua ou assada: caçando, ele vê a carne (até 14 blocos), larga a caça,
    corre até ela e come (pega com a boca, sacode a cabeça e engole, e fica mordendo): **3 s com 1 pedaço, 4 s com 2,
    5 s com 3 ou mais**. Depois volta a caçar, e por **30 s** não cai em outra isca. Só vale carne que um **jogador**
    jogou (a que cai dos bichos que ele mata não conta).
  - Testado no jogo: os três (adrenalina com a vida em 4, empurrão a 3,5 blocos no ar, isca com 2 bifes = 4 s).

O que tinha pra testar na v0.7.66:
- **A contagem do manhunt** (item 13 da fila, LM 24/11): a vantagem agora é de **45 s** (era 30); nos últimos 5 s a
  mensagem muda de cor: **5 amarelo, 4 um tom levemente mais vermelho, 3 vermelho claro, 2 e 1 vermelho escuro** (em
  negrito). Testado no jogo (`/froggydude manhunt iniciar`).
  - **Atenção**: se o teu jogo já tem o arquivo `config/froggydude-common.toml`, ele guarda o 30 antigo (o Forge não
    troca o que já está salvo). Muda lá `vantagem_segundos = 45` (ou na tela de config do mod, aba manhunt). Mundo/jogo
    novo já vem com 45.

O que tinha pra testar na v0.7.65:
- **A raiva do céu na ordem certa** (LM 24/11, com o vídeo do grito):
  - ele **sobe durante a voz de profecia** (girando deitado e ondulando) e chega lá em cima, na tua frente, quando a voz
    acaba; fica **~1,2 s parado** lá; aí vem o **grito novo** (o "UHHH!!!" do teu vídeo, esticado pra ~2,4 s, só a parte
    rouca do meio, sem o ronco grave) com ele **descendo em onda**, chegando em ti quando o grito acaba. O grito rouco
    antigo do mergulho saiu. O "RUN FOR YOUR LIFE" aparece quando a voz acaba (com a corrida sem cansar até o fim);
  - **o desvio** (LM: "só conta a partir de quando ele tá uns 5 blocos"): até 5 blocos ele vem **direto em ti**, mirando
    onde tu VAI estar (correr reto não salva); **a 5 blocos ele trava a mira**: só quem muda de rumo ou para ali escapa
    (ele passa reto e bate no chão: cratera + tonto);
  - pegou: como na 0.7.64 (cara, câmera tremendo, vermelho subindo, tela de morte no vermelho forte).
  - **Pacote de voz novo** (`FroggyDude-Voz-0.7.65.zip`, com o grito): o jar que eu te mando já vai com ele; pro jar do
    GitHub, troca o zip do segredo `FROGGY_VOZ_URL`.

O que tinha pra testar na v0.7.64:
- **O mergulho em onda, no lugar da sombra** (LM 24/11, o vídeo do deserto: "ao invés de ele cair direto no chão com
  uma demarcação, ele deveria fazer que nem movimento de onda"):
  - acabou a voz: ele dispara pro céu **em onda** (sobe, volta um pouco, sobe, como no deserto) e fica lá em cima
    ~32 blocos acima e ~24 **na tua frente** (pra onde tu olhava quando apareceu o aviso), não mais bem em cima de ti,
    pra dar pra ver ele vindo; lá em cima continua subindo e descendo;
  - aos 10 s ele vem **em linha reta em ti, subindo e voltando uns 3,5 blocos** sem parar de vir (~2 s até chegar);
  - **a 5 blocos ele trava a mira** (LM: "precisa desviar antes de 5 blocos"): se tu já estiver correndo pra fora do
    caminho, ele passa reto e bate no chão atrás (cratera pequena e tonto ~4 s, apanhando, como na 0.7.63); parado ou
    andando devagar, ele pega;
  - pegou: **a cara dele enche a tela, a câmera treme cada vez mais e a tela vai ficando vermelha aos poucos** (~1,3 s);
    quando fecha o vermelho, entra a **tela de morte do jogo, normal ("Você morreu!", botões, pontuação), só que com o
    fundo vermelho forte** no lugar do vermelhinho transparente com o mundo atrás (LM 24/11), até renascer;
  - sem a sombra no chão (saiu).
  - O que eu decidi (fala se quiser diferente): errou = cratera + tonto (tu não disse o que acontece se ele errar);
    altura e distância lá em cima; ~2 s de mergulho.

O que tinha pra testar na v0.7.63:
- **A raiva do céu, do jeito do teu 2º vídeo de referência** (LM 24/11):
  - **a voz de "profecia" dele** (o áudio do teu vídeo, ~17 s, no pacote de voz do jar) começa na hora que ele "morre"
    e segue presa em ti (não some se tu correr);
  - fica reto ~2,8 s e tomba de costas (no tempo do vídeo); deitado, **tronco e cabeça retos** (a cara pro céu) e só
    **braços e pernas pendurados pra baixo**, balançando um tico (LM: "o tronco e a cabeça ficam retos deitados");
  - sobe ~3 blocos e **gira deitado em volta do próprio eixo, ~5,5 voltas**, até a voz acabar (LM: "umas 5-6 voltas,
    depende do áudio");
  - a voz acabou: dispara pro céu (o pontinho) e aí vem o "RUN FOR YOUR LIFE!!!! NOW!!" e os ~10 s de corrida sem cansar;
  - **o mergulho dá pra desviar** (LM: "não matar o jogador logo de cara, ficaria injogável"; tu escolheu "sombra +
    desvio"): 1,5 s antes aparece uma **sombra no chão onde tu está** (círculo escuro de borda vermelha, que fecha) com
    um aviso no ouvido; ela fica parada e ele mergulha NELA. **Sai de 3 blocos e escapa**: ele bate no chão, abre uma
    cratera pequena (só terra/pedra/areia, sem drop; com `mobGriefing` desligado, nada quebra), joga longe quem estiver
    perto e fica **tonto ~4 s** (aqui ele apanha); depois volta a caçar em fúria. **Ficou na sombra**: a cara enche a
    tela, vermelho e morte, como antes.
  - Morreu tonto: morre (ou renasce com a língua) normal, sem outra raiva do céu em seguida.
  - **Pro jar do GitHub sair com a voz nova**: o zip do segredo `FROGGY_VOZ_URL` precisa ser trocado pelo
    `FroggyDude-Voz-0.7.63.zip` que eu te mando (o jar que eu te mando direto já vai com ela).

O que tinha pra testar na v0.7.62:
- **A raiva do céu** (item 6 da fila; vídeo do LM "MediaFire 13:44", 25-45 s; LM 24/11: "quando ele morre", "o mergulho
  mata na hora"). Quando tu mata ele (e o renascer com a língua não veio), às vezes (30%, config
  `froggydude.raiva_ceu_chance`) ele não morre:
  1. fica RETO, parado, ~2 s, e o corpo cai de costas feito tábua (~0,9 s, acelerando; LM 24/11, com dois vídeos
     do original: "a animação dele reto, e depois deixando o corpo 'cair' pra trás"); deitado, de BARRIGA PRA CIMA, com
     os braços e as pernas pendurados pra baixo e a cabeça olhando pro céu (a pose que tu escolheu na prévia, "rx-90 l90
     h-60"), SOBE flutuando, mole, balançando e meio girando (devagar no começo, ~3 blocos em 3 s, como no vídeo), até
     virar um pontinho no céu, ~50 blocos acima de ti, sempre por cima de onde tu está;
  2. aparece pra ti o aviso tipo conquista, vermelho, com sangue escorrendo: "O FroggyDude voltou... / RUN FOR YOUR
     LIFE!!!! NOW!!", e tu corre sem cansar (a fome não gasta e não deixa cair abaixo do que precisa pra correr);
  3. aos 10 s ele MERGULHA reto e muito rápido, de braços abertos, gritando (o grito rouco da fase 2); no fim a tua câmera
     vem pra frente e a cara dele enche a tela;
  4. a tela fica vermelha com sangue escorrendo (~1,5 s) e tu morre (a tela de morte normal vem depois do vermelho);
  5. ele fica na pose "()" da raiva uns 2 s e volta a caçar (em fúria), com metade da vida.
  - Só com céu aberto em cima dele e num mundo com céu (no Nether não). Se quem matou ele sumir (morrer de outro jeito,
    sair, ir longe) ele desce e volta a caçar normal. Ninguém machuca ele durante a cena.
  - **Testado no jogo**: matando ele com dano de jogador de verdade (a cena toda até ele voltar a caçar), com o comando,
    e com quem matou morrendo no meio (ele desce e volta).
  - Comando de teste: `/froggydude ceu` (a cena agora, contra quem mandou).

O que tinha pra testar na v0.7.61:
- **O susto do beco comparado lado a lado com o vídeo do Grox** (LM 24/11: "um agente para comparar lado a lado,
  extremamente exigente"). Um agente mediu as duas gravações quadro a quadro, e o que era do mod foi consertado:
  - **a cara agora enche a tela** (antes ele parava a ~1,3 bloco, ~8% da tela): o cliente mostrava ele ~3 ticks atrás
    (ele manda a posição todo tick agora, e no susto o cliente não desliza a posição) e os dois corpos se empurravam
    (no instante da cara ele não empurra);
  - ele aparece e chega na tua cara em ~0,4 s (referência: 0,41 s);
  - **sem o "pisca"**: a boca escancarada (a pele de grito) entrava só no fim; agora ele sai da curva já de boca aberta
    gritando, e já em fúria (liga escondido, na espera);
  - o grito rouco começa quando ele sai da curva e vai até o corte, mais alto (estourado como na referência);
  - ~0,25 s de preto puro antes do "Você morreu!" (referência: ~0,21 s);
  - o jumpscare raro do "I see you" não começa mais enquanto tu está num corredor sem saída (antes ele podia vir no
    lugar do susto do beco).
  - a fúria liga escondido pro susto; se o diretor cancelar (câmera calma), ela desliga e ele caça normal, não em fase 2
    (testado).
  - O que ficou diferente da referência de propósito: a pele e o grito da fase 2 (pedido teu), o corredor 1x2, e o
    diretor (câmera nervosa). A luz do corredor e o HUD eram do meu teste.
- **Física dos pedaços desligável** (fila #35, pra celular/PC fraco): `config/froggydude-client.toml`, `[pedacos]`,
  `fisica = false`: os pedaços caem retos e param no chão (sem quicar, rolar, bater um no outro ou ser chutados).
  Medido com 3 corpos (181 pedaços): 3,3 ms por tick com física, 0,3 ms sem (10 vezes mais leve).

O que tinha pra testar na v0.7.60:
- **No preto, só o som dos botões** (LM 24/11: "deve cortar qualquer som, apenas o som dos botões do Minecraft"): já era
  assim, agora testado clicando: depois do corte só tocam os cliques do Menu e do Renascer, nada mais, até renascer.
  E achei e consertei 2 furos: o "Tem certeza que quer sair?" do Menu abria com o mundo escurecido atrás (agora preto);
  e o Renascer dessa confirmação reabria por um instante a tela de morte vermelha do jogo, com a pontuação (agora
  continua preta). Testado: nenhum quadro vermelho, som só dos dois cliques.
- **Pular no beco não cancela mais o susto**: o teste com a câmera tremendo e pulos achou que, no meio do caminho, ele
  desistia ("jogador no ar") ou só fazia o susto já colado, sem esperar na curva. Agora o beco é medido pelo chão
  embaixo de ti, pulando ou não. Testado com pulos e câmera nervosa: esperou atrás da curva e fez a cena inteira.

O que tinha pra testar na v0.7.59:
- **O beco agora passa pelo diretor** (LM 24/11: "o modo diretor decide se vira tensão ou não, avalia no comportamento
  da câmera, se treme demais"): no beco, o jogo mede a tua câmera nos últimos 3 s (o quanto ela gira e quantas vezes vai
  e volta). **Câmera nervosa** (olhando pra todo lado, tremendo) = ele faz o susto. **Câmera calma** (parado olhando o
  corredor) = ele desiste do susto e caça normal; pode tentar de novo depois de 1 min. Depois de um susto, 10 min.
  - Testado: com a câmera tremendo, nervosismo 20,9 (o limite é 4) e o susto; com a câmera parada, 0,0 e ele esperou
    atrás da curva, desistiu e veio caçar normal. **No celular o jeito de mexer a câmera é outro (dedo)**: se ele der
    susto demais ou de menos, me diz que eu ajusto o limite.
- **Sempre no modo fúria** (LM): sai da curva já na fase 2, sem a contorção da transformação, só correndo com o grito
  rouco (o grito de correr da fase 2). A cara continua uns 0,2 s na tela antes do preto.
- **Sala fechada até 5x5 conta como beco** (LM); 6x6 já não. Cavar o chão continua contando como saída (LM).
- **Pente fino: 32 lugares testados**, todos com a resposta certa. Os 11 de antes e mais 21 feitos pra enganar a IA:
  porta de madeira e de ferro na parede, alçapão no teto = tem saída (abre e foge); escada de mão que sobe por um buraco =
  tem saída, mas escada de mão na parede do fundo de um corredor fechado = sem saída (subir não leva a nada); cipó do
  Nether pendurado no corredor = sem saída; chão de meia-laje = sem saída (antes ele achava que tu estava "sem chão" e
  nunca dava o susto); chão de areia das almas = tem saída (cava o chão); vidro com tijolo atrás = sem saída (quebrar o
  vidro não leva a lugar nenhum), vidro que dá pra fora = tem saída; netherrack fino dando pra fora com picareta de
  madeira = tem saída; janela de cerca do Nether = sem saída; picareta de pedra = tem saída; picareta de madeira com
  Eficiência V = tem saída; picareta de diamante com cansaço de mineração = sem saída; picareta de madeira com pressa II
  = sem saída (1,1 s por bloco); água do lado = tem saída; ele preso numa caixa de vidro = não conta; sala 5x5 = sem
  saída; sala 6x6 = aberto.

O que tinha pra testar na v0.7.58:
- **O jumpscare sem saída** (item 5 da fila; LM 23/11: o Grox no beco da fortaleza do Nether, "Meu Deus, um beco sem
  saída, tô ferrado"). Quando o jogo tem **certeza** de que tu está num beco:
  1. ele vem calado e para logo depois da curva, fora da tua vista. Tu só pode olhar pra curva e esperar;
  2. depois de uns 4-6 s olhando pra ela (ou se tu chegar perto da curva, ou em no máximo 13 s), ele sai da curva
     gritando, numa velocidade absurda (~10 blocos em 0,4 s, igual ao teu vídeo), até a tua cara, de boca aberta;
  3. corte seco: tela preta, silêncio, e a tela de morte **preta, só com "Você morreu!", Renascer e Menu** (sem o
     vermelho, sem a causa e sem a pontuação).
  - **"Certeza"** (pente fino, na dúvida não acontece): beco = o pedaço onde tu chega antes dele (ele é mais rápido) é
    pequeno e fechado, tipo o corredor de 1x2 da fortaleza ou um buraco de 1 bloco; **e** nenhum bloco em volta sai em até
    1 s com a melhor ferramenta que tu tem no inventário (eficiência, pressa e cansaço contam); **e** sem pérola do End nem
    fruta do coro; portal no beco ou água do lado = tem saída. Também funciona quando ele está te farejando (tu sumiu da
    vista dele no beco).
  - **Testado no jogo, 11 lugares** (com o `/froggydude semsaida`, que diz se o lugar conta e por quê):
    tijolo do Nether de mão vazia = sem saída (cada bloco leva 10 s); com picareta de **diamante** = tem saída (0,4 s);
    com picareta de **madeira** = sem saída (1,5 s); com **pérola** = tem saída; netherrack de mão = sem saída (2 s);
    netherrack com picareta de madeira = tem saída; **desvio** no corredor pro lado contrário dele = tem saída; **terra**
    de mão = tem saída (0,75 s); **campo aberto** = tem saída; **buraco** de 1x1 com 3 de fundo em pedra = sem saída;
    corredor de **2 de largura** = sem saída. E 3 vezes a cena toda no beco (com vídeo), e uma com picareta de diamante
    no inventário: ele não fez o susto e seguiu caçando normal.
  - Uma vez a cada 10 min no máximo. Com o jumpscare raro do "I see you" não briga: no beco vale só esse.
  - Comando de teste: `/froggydude semsaida` (diz se o lugar conta e por quê) e `/froggydude semsaida forcar`.

O que tinha pra testar na v0.7.57:
- **O fim da raiva 2** (LM 23/11: "se o jogador continuar perto, ele pula direto no jogador em velocidade absurda e já
  arranca o braço"). Quando acabam os 25 s parado na pose:
  - **tu ainda perto (até 12 blocos)**: ele se lança direto em ti, rápido (o dobro do bote normal), corrigindo a mira no
    ar; encostou, já **arranca o braço** (se tu ainda tiver o braço; senão, te derruba e esmaga);
  - **tu longe**: o grito de correr da fase 2 e ele dispara atrás de ti a toda velocidade (+70%) por 12 s, com a raiva lá
    em cima. Nada de chegar de mansinho, encarar, espreitar, cantar o alfabeto ou pular de longe no meio: corre até
    colar e aí ataca. Depois dos 12 s a raiva baixa e volta ao normal.
  - **Testado no jogo**: perto, o pulo e o braço arrancado; longe (35 blocos, de costas pra ele), ele correu os 35 blocos
    sem parar e te derrubou. Antes desse conserto ele parava a uns 10 blocos (a "chegada de mansinho" da IA Real e o
    pulo do céu de longe atrapalhavam a disparada).

O que tinha pra testar na v0.7.56:
- **Pente fino nas vozes** (LM 23/11: "as vezes do nada tocava o som novo enquanto o outro tava tocando"): agora toda a
  voz dele passa por **um canal só**. Achados e consertados:
  - quando uma fala "urgente" entrava cortando (o "give me your body" quando ele te derruba, o grito da transformação),
    ela só sabia cortar fala normal: os sons novos (a fala da emboscada, o grito correndo, o alfabeto) continuavam
    tocando por baixo. Agora corta qualquer um;
  - o som "à toa" dele (que o próprio Minecraft toca sozinho) e o gemido de dano não marcavam que ele estava falando:
    o alfabeto/grito correndo podiam começar por cima. Agora seguram o canal pelo tempo certo (medi cada som do
    pacote de voz);
  - os gemidos de dor seguravam o canal 1,5 s, mas tem gemido de 2,3 s: agora pela duração de verdade;
  - os "tai" dos socos não entram mais no meio de uma fala;
  - o "I see you" da IA Real cortava a fala da emboscada no meio do pulo (falando a mesma coisa): desligado por 1 min
    depois da emboscada;
  - a raiva 2 cala o que ele estiver falando quando começa; e o relógio da voz agora anda nas cenas paradas.
  - **Testado no jogo** (emboscada + derrubada, fase 2 com gemidos, grito e grito correndo, raiva 2): o jogo anotou cada
    som com o tick e a duração, e um script conferiu: **0 sobreposições**; e a gravação transcrita tem as falas uma de
    cada vez.
- **Ele não flutua mais** (LM: "além de ele voar se ficar sem blocos no chão"): nas cenas paradas (raiva 2, emboscada,
  entrada) o jogo desliga a física dele (mob sem IA não cai). Agora ele cai sozinho, na vertical. Testado: na raiva 2 em
  cima de um pilar de 3 blocos, tirei o pilar e ele caiu e ficou na pose no chão.

O que tinha pra testar na v0.7.55:
- **Emboscada: só pula quando tu vira** (LM: "ele aparece na frente do personagem, não quando ele se vira para trás"):
  o gatilho usava também o "ele aparece na tela" do teu jogo, que vale com câmera em 3ª pessoa (ele nas tuas costas
  aparece na tela), e no fim ele pulava pelas costas de qualquer jeito (e caía na tua frente). Agora:
  - só conta **o rumo do teu olhar** (virou até ~45° pro lado dele = pula na hora);
  - **nunca pula pelas costas**: se tu não vira, repete o graveto (3 sons ao todo) e no fim desiste quieto e volta a caçar;
  - se tu **anda pra longe** (mais de 7,5 blocos), ele se reposiciona atrás de ti de novo, sem tu ver (até 4 vezes).

O que tinha pra testar na v0.7.54:
- **Emboscada na floresta** (item 4; LM 23/11: "ele fica posicionado estrategicamente, faz um som de graveto quebrando, ou
  uma fala 'I can see you but you can't see me..', daí o personagem olha em direção ao barulho (sempre atrás dele), daí
  ele pula no jogador, bem raro em floresta fechada"; "o jogador não vê"; "dinâmico, onde é mais difícil enxergar"):
  - **quando:** ele te caçando, tu numa **mata fechada** (muita folha e tronco em volta) **com céu em cima** (em caverna
    não), sem tu estar vendo ele. Bem raro: nas condições, 1 chance em 6 a cada ~10 s; a 1ª só 5 min depois de ele
    aparecer, e depois de uma, nenhuma por 15-25 min;
  - **como:** ele aparece escondido **bem atrás de ti** (3,5-5,5 blocos, fora da tua vista, com caminho livre pro pulo),
    agachado e parado. Um tempinho depois, do lugar dele: **o graveto quebrando** (mais comum) **ou a fala "I can see
    you, but you can't see me"** (1 em 3). Tu vira pro barulho e **na hora que ele aparece na tua tela, ele pula em
    ti** (o bote baixo). Não virou: ~5 s depois, o outro som; mais ~6 s e ele pula pelas costas assim mesmo. Tu
    batendo nele escondido: pula na hora;
  - os dois sons são do vídeo que tu mandou (a fala separada da música; no pacote de voz). Sem o pacote: um estalo de
    madeira agudo e um som de caverna.
  - Pra testar sem esperar: `/froggydude emboscada` (sem precisar de mata nem do sorteio).

O que tinha pra testar na v0.7.53:
- **Bote com ragdoll raro e dinâmico** (LM 23/11: "deixa só como raro essa animação, pra não tocar toda hora"): na caça,
  quando o bote baixo ia virar marreta, a chance era 1 em 3; agora é **6%**, mais **até 10%** com a raiva dele alta e
  **+6%** se tu tava correndo na hora (o embalo joga longe); **nunca** com parede/bloco a menos de 4 blocos no rumo do
  voo; e no máximo **1 a cada 4 min**. O do pilar continua sempre (é o único jeito de te tirar de lá).

O que tinha pra testar na v0.7.52:
- **Pilar de blocos** (LM 23/11: "quando um jogador sobe um pilar e quebra os blocos de baixo, o froggydude não consegue
  pegar o jogador"; "faz uma varredura pra saber onde ele tá em específico, daí ele derruba (sempre com ragdoll)"):
  tu no topo de um pilar (3+ blocos acima dele, sem chão em volta dos teus pés, sem caminho até lá):
  1. **varredura** (~1,6 s): ele para embaixo, olha pra cima varrendo de um lado pro outro e fareja, e te acha;
  2. se de onde está o pulo não passa, **recua** pra um ponto a 4-7 blocos do pilar de onde passa;
  3. **o pulão** (o pulo do céu calculado), mirando em ti lá em cima (segue se tu andar);
  4. encostou: **o bote com ragdoll**, empurrando no rumo do pulo (tu sai pelo outro lado do pilar), os dois caem
     moles lá de cima juntos, e a marreta do lado do pilar.
  Nos dois modos de IA. Sem ponto de onde pular (pilar alto demais, cercado): ele tenta outro jeito e volta em ~20 s.
- **Conserto do bote com ragdoll** (valia também no chão): com a câmera do bote, o teu jogo parava de mandar a tua
  posição pro servidor (o Minecraft só manda quando a câmera é tu); o servidor achava que tu tinha ficado onde o bote
  pegou. Agora manda a cada tick enquanto voa. E a marreta só vem com os dois no chão na mesma altura; se ficarem
  separados (tu presa na quina, ele embaixo), o bote acaba sem marreta e a caça segue.

O que tinha pra testar na v0.7.51:
- **Bote com ragdoll v2** (LM 23/11: "o boneco todo duro", "câmera atrás do froggydude, 3 blocos, se tiver bloco
  tapando ela se corrige", "os dois caem juntos, bem colado", "sempre cair do lado do jogador por causa do martelo"):
  - **tu fica mole de verdade**: a mesma física do ragdoll do tiro dele (juntas com peso, tronco rígido, cabeça e
    pernas com limites de gente, cada parte batendo no chão), desenhada com o teu skin (com chapéu/jaqueta/mangas/calça;
    armadura e item na mão não aparecem nesse 1,5 s);
  - **ele também voa mole**, do teu lado (~0,7 bloco), com o mesmo empurrão: os dois voam juntos, giram e caem lado a
    lado; ficam um tico moles no chão e corta pra marreta (ele de joelhos do teu lado, como sempre);
  - **a câmera** para 3 blocos atrás dele no instante do bote, na altura dos olhos, e fica ali virando pra acompanhar
    os dois; bloco no caminho: ela anda pra frente até ver.
  - Pra testar: deixa ele te caçar em campo aberto a uns 4-7 blocos (1 em cada 3 botes que iam virar marreta).

O que tinha pra testar na v0.7.50:
- **Borrão da raiva 2 3x mais fraco** (LM: "ficou muito forte. Precisa ser quase imperceptível"): de 60% pra 20% do
  quadro anterior, só pra disfarçar de leve. O resto da raiva 2 é igual à 0.7.49 (abaixo).

O que tinha pra testar na v0.7.49:
- **Raiva 2 v3** (LM 23/11: "precisa ser extremamente detalhada", "precisa de um blur", "não tem o som dele se
  contorcendo", "veja se suas animações batem com a mesma duração do áudio"):
  - **as poses foram MEDIDAS**, uma por quadro do vídeo (os 30 quadros de 5,70 a 6,89 s do 9ed81736): a câmera do
    desenho do modelo foi calibrada no quadro dele parado e cada pose ajustada osso por osso até o desenho cobrir o
    quadro (pele verde, terno/sangue e coroa separados por cor). Algumas das antigas estavam bem erradas: os braços em
    "Y" iam pra trás do corpo e sumiam de frente; as curvas pra frente deitavam ele no chão. Acerto médio 76%, os
    piores (as curvas com o topo da cabeça pra câmera) ~66-72%;
  - **o som original dele** se contorcendo (o grito/glitch de 5,78 a 7,40 s do vídeo, só ele; no pacote de voz; sem o
    pacote, o grito do enderman grave). Os estalos de osso e o ribbit que eu tinha posto saíram (eram por cima);
  - **as trocas duram o som**: 1,6 s (32 ticks), uma pose a cada ~0,05 s, e trava na pose da bancada quando o som acaba;
  - **borrão nas trocas** (o mesmo da cena de morte: só ele borra, o cenário fica nítido), mais forte (60% do quadro
    anterior; na 0.7.50, 20%), pra cada pose deixar rastro e esconder o que não bate. Desliga quando ele trava na pose. Sai junto com
    "cena.borrao" da config;
  - **som e animação juntos**: carregar o borrão trava a tela um instante (aqui ~0,6 s) e a animação só começa depois;
    o som agora toca no teu jogo logo depois disso, então os dois começam juntos (testado: diferença < 0,05 s).
  - Pra testar: `/froggydude raiva2` perto dele, de frente. Diz se o borrão ficou forte ou fraco demais.

O que tinha pra testar na v0.7.48:
- **Raiva 2 corrigida** (LM 23/11: "ele para nessa mesma pose que temos no artefato. E precisa durar cerca de 1,7s essas
  trocas"): as trocas agora duram **1,7 s, uma pose por tick** (as poses do vídeo e, quando acabam, repetem), e ele
  **trava na pose da Bancada de Animações** (a contorção nova aos 2,65 s: cabeça caída pro lado, ombro direito
  deslocado pra cima, pernas tortas) em vez do "()". O resto igual: 25 s parado, sem dano, "⚠ FUJA! AGORA! ⚠".
  - Pra testar: `/froggydude raiva2` perto dele.
- **Bote com ragdoll** (item 3 da fila): 1 em cada 3 vezes que o bote baixo pega um jogador e ia virar marreta, a
  câmera corta pra um plano baixo de lado, no chão: tu voa pra frente e pra cima **girando mole**, com ele montado em
  cima, por ~1,1-1,7 s; quando tu cai no chão, volta pra marreta normal (os socos). Só pra quem é atingido; os outros
  veem o voo normal.
  - Pra testar: deixa ele te caçar em campo aberto e fica a uns 4-7 blocos (é o bote baixo; pode levar uns botes até
    sair o ragdoll, é sorteio).

O que tinha pra testar na v0.7.47:
- **Raiva 2** (vídeos do LM 23/11 14:33): extremamente irritado (a raiva dele no máximo, com quem ele caça a até 32
  blocos; no máximo a cada 15 min), ele fica louco: **troca de pose de repente, sem animação entre elas** (as 32 poses
  do vídeo, quadro a quadro, na mesma ordem: em pé, "T", curvado, braços em "Y", tombado com a perna chutada, de
  ponta-cabeça no alto, de cócoras, num pé só...; começa devagar e acelera pra uma por tick, ~2 s, com os ossos
  estalando) e **trava no "()" da raiva, parado 25 s, sem tomar dano**. Enquanto isso, em cima da hotbar: **"⚠ FUJA!
  AGORA! ⚠"**, o texto vermelho piscando e os ⚠ amarelos. Depois ele volta a caçar. É a janela pra fugir.
  - Pra testar: `/froggydude raiva2` perto dele.

O que tinha pra testar na v0.7.46:
- **Grito novo correndo na fase 2** (vídeos do LM 23/11; o grito do macaco do começo e as falas com "monkey" ficaram de
  fora): transformado, correndo atrás de ti, de vez em quando (a cada 8-14 s) ele grita/ri furioso. São dois gritos do
  vídeo, sorteados (1,7 s e 2,7 s, no pacote de voz); sem a voz, toca o rugido do ravager mais agudo. Ninguém fala por
  cima, e não toca no meio do grito longo da transformação.
  - Pra testar: `/froggydude fase2` perto dele e corre.
- **Ele canta o alfabeto escondido** (vídeos do LM 23/11, FroggyDude VS Grox: ele canta "A, B, C, D, E, F, G..." no
  labirinto sem o Grox ver): caçando alguém, a 8-40 blocos e FORA da tua vista, de vez em quando (no máximo a cada 1-2
  min) tu ouve ele cantar o alfabeto em algum lugar. Duas tomadas do vídeo no pacote de voz (só a música: as falas e os
  tiros do Grox ficaram de fora; dos 5 vídeos, só 2 tinham trecho sem o Grox por cima); sem a voz, um som de caverna
  baixo. Testado aqui com som: ele cantou preso numa caixa 15 blocos atrás do jogador. A base do "esconder na floresta".

O que tinha pra testar na v0.7.45:
- **A entrada corrigida** (LM: "a animação de entrada não é igual a do comecinho de antes de pular" e "o som não é o do
  vídeo fazendo Auuuuf"): a pose agora é a do quadro do vídeo, MEDIDA com o rigfit (skill video-motion-analysis: pontos
  do corpo marcados no quadro, ângulos ajustados no esqueleto do mod, resíduo < 1°) a partir da descrição do LM: pernas
  "||" encostando na barriga (a agachada do pulo do céu), corpo inclinado pra frente (a cabeça cobre o peito e aparece o
  topo dela), cabeça olhando pro chão e meio torta, braços em "/ \" (o direito aberto quase de lado, o esquerdo pra
  trás; o direito 35° pra trás; depois, a pedido do LM: as pernas "||" deslocadas pra frente, saindo retas de baixo da
  barriga, e sem o corpo torto pro lado), ele surge mais perto (3,5-5 blocos, como no vídeo) e o uivo é o "Ooooooh!" do próprio vídeo, tocando bem no corte pra câmera do céu (antes tocava
  uns décimos antes logo depois de carregar o mundo). Sem falas soltas por cima da cena. Gravado aqui com som.

O que tinha pra testar na v0.7.44:
- **Touhou Little Maid** (pedido do time do TLM, com o vídeo deles: as maids viravam pedaços com a roupa delas, numa
  poça de sangue). Opção nova **"Touhou Little Maid: gore"** (Mods > Froggydude > Configurar > Gore; só aparece com o
  TLM instalado; no arquivo: `[compatibilidade] touhou_little_maid_gore` em `froggydude-common.toml`).
  - **Desligada (o padrão): protege o mod deles.** Ele não ataca, não revida nem come as maids (e nada do mod deles),
    e não sai sangue nem pedaço delas, nem de briga com outro mob ou com o jogador.
  - **Ligada:** tudo normal, como antes.
  - Jogador continua igual, com ou sem Yes Steve Model.
  - Pra testar: põe uma maid perto dele com ele com fome (`/froggydude vontade fome 100`): ele não vai nela. Bate nela
    com espada: sem sangue. Liga a opção: volta tudo.
- **A armadilha de portas soltas** (prints do LM: portas de madeira em pé no campo, ele enroscado dentro de uma e o
  jogador cercando com mais portas). Antes ele só sabia lidar com porta fechada na frente. Agora, se ele quer andar
  (tem alvo ou caminho) e fica **meio segundo parado encostado ou dentro de uma porta** (aberta ou fechada), ele
  **arromba** a porta na hora (som de zumbi quebrando porta, sem soltar item). Com `mobGriefing` desligado (o mundo
  não deixa quebrar bloco), ele **pula pra fora** da porta em vez de quebrar.
  - Pra testar: põe umas portas soltas em volta dele, como nos prints. Ele não pode ficar preso nelas.
- **"Fica quieto e nem teleporta mais"** (relato de jogadores, sem log nem jeito de repetir; a causa não foi achada
  lendo o código). Entrou um **destravador**: com um jogador em sobrevivência a até 48 blocos, se ele ficar **30 s sem
  sair do lugar e no mesmo estado, sem motivo pra estar parado**, ele larga tudo (comida, vítima, o que estiver fazendo)
  e volta pra cima de quem está perto. Não conta como travado: tocaia, vislumbre, renascendo, ragdoll, raiva, cena da
  cabeça, trégua, escondido se curando, espreitando, segurado, comendo de verdade, banquete, indo embora, ou com NoAI
  posto por comando.
  - Quando destrava, **sempre** escreve no `latest.log` uma linha `[FROGGYDEBUG] destravei: ...` com o estado, o alvo,
    as metas que estavam rodando, a comida, a vítima e a intenção. **Se alguém reclamar de novo, pede o `latest.log`**
    e procura essa linha: ela diz o que prendia ele, e aí dá pra consertar a causa de verdade.
  - Teste aqui: compilou e rodou no jogo sem erro, mas não consegui fazer ele travar de verdade pra ver disparar (preso
    numa caixa de bedrock ele escapou e me pegou em 2 min, que é o certo). Então o disparo não foi visto rodando.
- **Cutscene de entrada** (vídeo do LM, 23/11; **uma vez por mundo**, só em mundo onde ele nunca apareceu): na 1ª vez
  que ele surge no mundo (invasão, manhunt, ovo, comando), com alguém em sobrevivência a até 64 blocos, ele aparece a
  5-7 blocos na tua frente **parado na pose de pulo, te olhando** (~2,5 s, com "FroggyDudeMC entrou no jogo" no chat),
  e **corta pra câmera baixa atrás dele** olhando pro céu: ele **uiva pra cima** ("Ooooooh!", o uivo do próprio vídeo,
  no pacote de voz; sem a voz, o uivo do lobo grave), tocando no corte. Aí solta e vem. Sem a fala do vídeo ("Where's
  the monkey?" saiu). A pose (LM: "o comecinho de antes de pular"): curvado pra frente, cabeça baixa e torta, braço
  direito aberto, o esquerdo pra frente e pra baixo, joelhos meio dobrados, copiada do quadro do vídeo. Durante a cena: sem mão, sem mira, sem andar; ele não toma dano.
  Testado aqui: os dois planos certos, nada de corpo do jogador na frente.
  - Pra testar: mundo novo, chama ele (ovo ou `/summon froggydude:froggydude`) longe de ti.
- **Preso no barco** (relato: "FroggyDude não pode perseguir porque ele está em um barco"). O jogo põe mob sozinho
  no barco ou carrinho de mina que encosta nele, e aí ele não andava mais. Agora, se ele estiver dentro de um, **arrebenta
  na hora** (som de madeira quebrando, o barco cai como item) e segue a caçada. Testado aqui: posto à força num barco com
  `/ride`, quebrou no tick seguinte e o item do barco caiu.
- **Nome "FroggyDudeMC"** (pedido do pessoal): o nome dele no jogo (mensagem de morte, nome em cima, "entrou no jogo" da
  invasão) e no chat (`<FroggyDudeMC> ...`). As legendas de som continuam "FroggyDude ...".
- **Easter egg do FroggyDude de verdade**: se quem joga é o **FroggyDudeMC**, 3 s depois de entrar no mundo aparece só
  no chat dele "<FroggyDudeMC> Vamos ver quem de nós dois sai vivo dessa... Impostor." (em inglês se o jogo estiver em
  inglês). **Uma vez na vida**: fica marcado no aparelho dele (`froggydude/impostor.flag` na pasta do jogo); nem mundo
  novo nem servidor mostram de novo (apagar esse arquivo faz aparecer de novo). Testado aqui com o nome FroggyDudeMC:
  apareceu na 1ª vez e não na 2ª.

O que tinha pra testar na v0.7.43:
- **O anti-trapaça com o "Death screen FNAF"** (tu, com a gravação: "No final, ele bugou com a minha tela de morte").
  O FNAF troca a tela de morte do jogo pela dele (1,75 s de chiado com som, depois a tela normal). A 0.7.42 também
  usava a tela de morte do jogo e trocava a dele de volta a cada tick: os dois ficavam brigando e o chiado recomeçava
  pra sempre, sem a mensagem. Agora a morte do anti-trapaça tem **uma tela própria** (igual à do jogo: "Você morreu!",
  "Você talvez esqueceu de uma coisa... Eu odeio TRAPAÇAS.", pontuação, "Renascer" apagado, "Menu principal" com
  "Deseja mesmo sair?" Menu principal / Voltar) que entra por último, por cima de qualquer mod de tela de morte, e cala o
  som de outro mod de morte enquanto está aberta.
  - **Primeiro a tela do FNAF, depois a nossa** (tu: "eu queria a tela de morte e depois a sua tela de morte"): o
    chiado do FNAF passa inteiro (1,75 s, com o som) e aí entra a nossa. Sair e voltar pro mundo: chiado de novo e a
    nossa. Sem o FNAF (ou com outro mod de tela de morte), a nossa entra direto. Nada mudou no FNAF.
  - **Nas mortes normais o FNAF continua igual** (chiado, "Você morreu!", renascer).
  - Testado aqui com o teu `FNAFuniverse.jar` de verdade (o mesmo do teu log): morte normal = chiado + tela + renascer;
    `/gamemode creative` = vídeo inteiro + a nossa tela (sem chiado, sem loop, sem som), com e sem "renascer na hora";
    "Menu principal" → "Voltar" e ESC voltam pra ela; sair e voltar pro mundo cai nela de novo.
  - Do teu log: no teu celular passaram 1805 de 2022 quadros (89%), 11,8 ms por quadro. O vídeo está bom.

Da v0.7.42:
- **O anti-trapaça** (tu: "Trapaças? Sim em vermelho, Não em verde... o vídeo... Você talvez esqueceu de uma coisa... Eu
  odeio TRAPAÇAS... não renasce nunca mais"; e 17/11: "60 FPS o vídeo + áudio", "só quando entra no criativo ou
  espectador").
  - **Criar mundo, aba Jogo**: embaixo de "Permitir trapaças" tem **"Trapaças?"**: **Não** (verde, o padrão) ou **Sim**
    (vermelho). Passa o dedo pra ler o que cada um faz. Some nas outras abas.
  - **Com "Não"**: entrou no **criativo ou no espectador** (comando, F3+F4, LAN, ou criou/entrou no mundo já nesse
    modo) = não entra. Volta pro sobrevivência, a tela fica preta e passa **o vídeo do FroggyDude em tela cheia, 60
    quadros por segundo, com o áudio** (34 s; não fecha com ESC, nada encosta em ti enquanto passa, os outros sons
    ficam mudos). Acabou: morre com **"Você talvez esqueceu de uma coisa... Eu odeio TRAPAÇAS."**
  - **Não renasce nunca mais nesse mundo**: o "Renascer" fica apagado; o "Menu principal" pergunta "Deseja mesmo
    sair?" com **Menu principal / Voltar** (a pergunta do jogo tinha outro "Renascer", e o ESC dela renascia: tirei);
    sair e voltar cai na mesma tela com a mesma mensagem; se renascer de outro jeito, morre de novo. Saiu no meio do
    vídeo? Volta e vê de novo, do começo.
  - Só criativo e espectador acionam (comandos, /give e o resto não). No **hardcore** o espectador é o "morto" do
    próprio jogo, então lá só o criativo aciona. **Mundo antigo** (de antes desta versão): desligado.
  - Comandos (só o console do servidor, ou mundo "-dev": um jogador com "Permitir trapaças" não desfaz a escolha):
    `/froggydude trapacas` (mostra; esse qualquer admin vê), `/froggydude trapacas sim|nao`, `/froggydude perdoar
    <jogador>`. Em servidor dedicado o mundo novo começa com "Não".
  - **O vídeo vem dentro do jar** (autorizado pelo FroggyDude; fica fora do Git, no pacote da voz): o jar foi de 3 MB
    pra **35 MB** (2022 quadros). O jar do GitHub só tem o vídeo se o zip do segredo `FROGGY_VOZ_URL` for atualizado;
    sem ele o anti-trapaça funciona igual, só sem o vídeo (morre direto com a mensagem).
  - **Celular**: o vídeo usa o leitor de JPEG do próprio jogo (nada nativo, nada de shader), 3 fios decodificando à
    frente (aqui 2-3 ms por quadro), e enquanto ele passa **o mundo atrás não é desenhado** (sem isso, aqui caía pra
    12 FPS; com isso, 57). Se o celular não der conta, ele pula quadro e o som não atrasa. O `latest.log` diz quantos
    quadros apareceram ("anti-trapaca: video acabou (X de 2022 quadros na tela...)"): manda se travar.
  - Testado no jogo: botão (Não/Sim, some na aba Mundo), mundo novo com Não, `/gamemode creative` = vídeo inteiro com
    som + morte com a mensagem; clicar em Renascer, Tab+Enter, ESC na pergunta de sair, sair e voltar (2 jeitos): morto
    sempre; mundo antigo no criativo: nada.
- **A IA dinâmica, etapa 1: as vontades e o decisor** (tu: "uma IA dinâmica, não uma qualquer que segue normas, mas que
  realmente age por si só"). **Só na IA Real**: os outros níveis ficam iguais.
  - **Três vontades** que sobem e descem e ficam salvas com ele: **fome** (sobe com o tempo e correndo, desce comendo),
    **raiva** (sobe quando apanha, leva tiro, perde o rastro ou a presa foge; esfria devagar e cai quando ele pega
    alguém) e **tédio** (sobe quando não acontece nada; passa quando acha alguma coisa ou sai explorando).
  - **O decisor**: a cada meio segundo ele dá nota pra tudo que pode fazer (caçar, tocaia, comer bicho, ir na vila,
    fugir pra se curar, explorar, ficar à toa) com as vontades, a vida dele e o que ele sabe da presa, e escolhe a
    melhor. Antes era uma ordem fixa (comer passava na frente de tudo; a tocaia e a vila eram cara ou coroa). Agora:
    com fome e tu longe, ele come o bicho; tu apareceu perto, larga a comida e vem; ferido e calmo, foge pra se curar;
    ferido com raiva, fica e briga; entediado sem ninguém, sai andando pelo mapa farejando (e às vezes vai bisbilhotar a
    tua cama, o teu baú, a tua mina). O cinema (I SEE YOU, o bote, o sumiço) continua igual.
  - **No mundo com "-dev" no nome** o chat mostra cada decisão com as notas ("decidi caçar (1.03), antes comer | caçar
    1.03 > à toa 0.15 | fome 41% raiva 0% tédio 0%").
  - Testes (só admin): **`/froggydude vontades`** mostra as vontades e o que ele está decidindo; **`/froggydude vontade
    <fome|raiva|tedio> <0-100>`** muda uma.
  - Testado no jogo (IA Real): com fome comeu as vacas; tu chegou perto, largou e caçou (1.03); tu sumiu, voltou a
    comer; entediado, saiu explorando; ferido e calmo, fugiu pra se curar (0.89 contra caçar 0.64); ferido com raiva,
    brigou (1.35 contra fugir 0.44).
  - Próximas etapas: o olheiro (o diretor vira quem estuda o mapa, a rotina e o tipo de jogador pro decisor), a
    escolha de caminho (o exemplo da caverna), a vida própria longe de ti, a memória das últimas lutas, a rede pequena.

Da v0.7.41:
- **A cutscene JOGÁVEL da cabeça** (tu: "Ele tentando arrancar a cabeça do jogador, vai ser uma cutscene que é jogável...
  piscando em vermelho com ícone de alerta... Se o jogador tiver uma espada... Precisa acertar 2 vezes... se o jogador
  tiver arma, o jogo pede para ele atirar... ou arco"; falhou: "Arranca a cabeça (morte)"; os teus vídeos 3 e 5).
  - **Quando:** no fim da raiva (ele avança e para no "()" pra tu recuar), em vez de atacar normal ele dá o bote em ti.
  - **Igual ao teu vídeo do Grox, em 3ª pessoa** (tu, 17/11: "pula em cima do player, derruba o jogador e olha
    levemente e morde a cabeça e começa a sacudir rapidamente com leve blur"; e "a cutscene é em 3 pessoa sempre"): ele
    pula, tu cai de costas embaixo dele se debatendo, ele **olha um instante** pra tua cara (~0,7 s, como no vídeo),
    recua a cabeça e **crava a boca na tua cabeça**. Daí **sacode pra direita e pra esquerda bem rápido, como cachorro
    rasgando pano** (tu: "a cabeça, que tá na boca do froggydude, vai junto porque tá preso entre os dentes"): um lado a
    cada 0,09 s, e a **tua cabeça vai junto**, tombando pro mesmo lado, e sobe e desce presa na boca (~2 vezes por
    segundo, como a do Grox no vídeo 3). **Só a cabeça dele sacode**: o corpo dele fica parado (tu: "o corpo fica parado,
    só a cabeça fica sacodindo"), com os **braços retos e as mãos no chão dos dois lados da tua cabeça**, como a mão dele
    do lado da cabeça do Grox no vídeo (antes ficavam em "()" apertando o teu corpo). **O teu corpo reage** como o do
    Grox: é levantado e largado pela cabeça, gira e é arrastado a cada sacudida, e as pernas se debatendo.
  - **A câmera igual à do teu vídeo** (tu: "consegue corrigir pra deixar igual ao do vídeo a posição da câmera?"):
    medida no plano aberto do vídeo, onde ele sacode (vídeo 5, 6,1-8,6 s; o mesmo do vídeo 3). A câmera fica parada,
    quase rente ao chão (um quarto de bloco), a 1,6 bloco das cabeças, de lado e um pouco na frente (pelo lado esquerdo
    dele), olhando de leve pra cima. Achei isso testando 60 posições no jogo, lado a lado com o quadro do vídeo, até a
    cabeça dele ficar do mesmo tamanho (~30% da tela), no mesmo lugar e com o horizonte na mesma altura. **Treme pouco,
    no compasso da sacudida**, e o **borrão** no que se mexe (ele e tu) ficou um pouco mais forte. Com o rugido de 4,2 s e o pescoço estalando. A tua mira continua presa
    no corpo dele: o tiro sai na direção
    dele e o soco/espada vai direto nele. Os corações, a fome e a hotbar continuam na tela. **Um clique =
    um golpe** (segurar o botão não conta).
  - **O alerta**, em cima da hotbar, no vão entre os corações e a fome: o triângulo vermelho piscando e, em cima dele,
    **"ATIRE NELE!"** (arma de fogo, arco ou besta: 1 tiro), **"BATA NELE! 0/2"** (espada, machado ou arma de mod: 2
    golpes) ou **"SOQUE ELE! 0/3"** (outra coisa: 3 socos), com uma barrinha do tempo que sobra (o rugido) diminuindo.
  - **Se soltou:** ele voa no ragdoll (com tiro, longe como levar bala parado; com golpe, bem menos) e tu levanta
    olhando pra frente (vê ele voando).
    O tiro conta quando tu DISPARA (a bala do TacZ disparada deitado não registrava o acerto: no teste ela saía, gastava
    a munição e o dano nunca chegava nele; agora disparar contra ele já te solta, com qualquer mod de arma ou arco).
  - Testado no jogo: o tiro soltou e ele voou 12,9 blocos; os 2 golpes de espada soltaram; sem fazer nada, ele arrancou
    a cabeça com a cena da zebra só da cabeça (a mensagem "despedaçado e devorado").
  - **Não deu:** a câmera vira cinema e ele **arranca a tua cabeça**, a mesma cena da zebra mas **só a cabeça** (os
    braços ficam), com o pedaço da trilha da zebra desse trecho. Morte.
  - Teste sem esperar a raiva: **`/froggydude cabeca`** (precisa estar no sobrevivência, perto dele).

Da v0.7.40:
- **O RAGDOLL do tiro, feito do zero** (tu: "ragdoll é ragdoll mesmo, nada de coisa duro... é necessário fazer o nosso
  próprio. E a rajada só funciona se ele tiver no chão parado"; e depois: "Incrível!"). Bala de mod de arma (TacZ ou
  outro) nele **parado no chão** joga ele longe: voa ~11 blocos em ~0,6 s girando pra trás, com braços e pernas soltos,
  quica, rola e fica caído torto (os teus vídeos 1 e 2). É o boneco de blocos do próprio modelo: cabeça, tronco, braços,
  coxas e canelas, presos nas juntas com limite de gente (a cabeça tomba até 70°, o joelho só dobra pra trás, nada
  atravessa o tronco), batendo nos blocos de verdade, com o barulho de queda do bloco onde cai. Java puro (o Physics Mod
  usa uma biblioteca da NVIDIA que fecha o jogo no celular). Correndo, pulando ou no meio de um ataque: a bala faz o de
  sempre (um décimo do dano e o gemido).
  - **Caído**, se tu chega perto **com arma de fogo na mão**, ele fala **"Yeah, I love pain"** e uns segundos depois
    **"Yeah, shoot me. I want to feel the bullets hit my body"** (a ordem do teu vídeo 1).
  - **Bala nele caído**: **metade do dano** (em pé é um décimo), o corpo dá um tranco a cada tiro, o gemido, e ele fica
    com mais raiva. Bater de perto (espada) levanta ele na hora.
  - **Levanta**: o corpo rola de bruços, faz a flexão e fica em pé, virando pra ti. Sozinho (ninguém armado perto) ele
    levanta depois de ~8 s.
  - Teste sem mod de arma: **`/froggydude ragdoll`** joga ele pra longe de ti.
- **A RAIVA depois das balas** (tu: "os braços dele em '()' e estralar do pescoço quando ele tá COM MUITA RAIVA após o
  jogador tentar matar ele com balas. Ele avança rápido e para só para o jogador recuar"; e depois: "olhando assim
  parece que é bug... O do vídeo fica bem mais intencional"). Levou bala caído e levantou: estala o pescoço (a cabeça
  tomba de lado num tranco), grita com a boca escancarada, **avança correndo agachado e PARA** a uns 3 blocos de ti no
  "()" do teu vídeo (tronco quase deitado pra frente, a cara de frente pra ti, um braço de cada lado da cabeça descendo
  até a mão no chão), respirando pesado, e estala o pescoço de novo. **Tu recuou? Ele avança e para de novo** (até 3
  vezes). Chegou perto dele ou bateu nele: aí ele parte pra cima.
- **Falas novas dele, tiradas das tuas gravações de 16/11** (tu: "separe somente as vozes do froggydude, atualize dentro
  do .jar o sons"). Separei a voz dele do barulho do jogo e tu aprovou de ouvido (1, 3, 5, 7, 8B e 10):
  - **levando tiro de mod de arma** (TacZ ou outro): o **gemido curto** dele (o 8B) a cada tiro, no máximo um a cada
    0,35 s (arma automática dá ~12 tiros por segundo; o som da arma cobre o resto). As falas das balas ("I love pain" e
    "Yeah, shoot me...") ficaram pra conversa dele caído (acima). Tiro de outra coisa (flecha, espada) continua igual;
  - **"Smell you from a mile away now"** entrou nas falas de quando ele te fareja, e **"Give me your body"** (mais uma
    versão) nas de quando te derruba;
  - **o rugido longo (~4 s)** já está no mod, guardado pra cutscene jogável da cabeça (ainda não toca).
  - **Legendas:** as falas dele agora mostram legenda (com as legendas de som ligadas nas opções do jogo). Antes, com
    o pacote de voz, as falas apareciam sem legenda nenhuma.
  - Como antes, a voz vai **dentro do jar** e nunca no GitHub.
  Testado no jogo (com a AK do TacZ, o som gravado num arquivo porque a nuvem não tem placa de som): o tiro com ele
  parado joga ele 11,1 blocos em 13 ticks; tu chegando armado, "I love pain" e "Yeah, shoot me..." com legenda; 3
  tiros nele caído contam, com sangue e gemido; ele levanta, estala o pescoço e entra na raiva. Dois defeitos achados e
  consertados no teste: o jogo religava a IA de ataque no meio do voo (ele dava o bote voando) e o 1º tick do voo
  pegava o atrito do chão (voava só 8 blocos). Nenhum som sem arquivo.

Da v0.7.39:
- **As frases amarelas da tela inicial** (tu: "Consegue deixar somente 6 sortidos para esses (depende do idioma do
  jogador)"). As frases sorteadas do lado do "Minecraft" agora são só estas 6, no idioma do teu jogo (português ou
  inglês; outro idioma cai no inglês):
  "Eu consigo sentir seu cheiro" / "I can smell you"; "Já pensou o quão bom é a sua carne?" / "Ever thought about how
  good your flesh is?"; "Hora de comer." / "Time to eat."; "FroggyDude?!!!"; "Made by LMzolaMC!"; "Quantos dias você
  consegue sobreviver a mim? [teu nome]" / "How many days can you survive me? [teu nome]". Sorteia uma a cada vez que a
  tela inicial abre (as de data do jogo, tipo Natal, também saíram).
- **A caixinha do TikTok** no canto de baixo à direita da tela inicial (acima do "Copyright Mojang"), com o ícone:
  passando o dedo/mouse mostra "TikTok: @lm54546"; tocando, abre a confirmação do próprio jogo com "Abrir no
  navegador", "Copiar para a área de transferência" e "Cancelar". **No celular confere se o "Abrir" funciona** (depende
  do Zalith abrir link); se não abrir, o "Copiar" sempre funciona.
  Testado: no jogo em português (a frase "FroggyDude?!!!" no lugar das do jogo; a caixinha, a dica e a confirmação com
  o link certo).

Da v0.7.38:
- **A voz do FroggyDude já vem dentro do mod** (tu: "da pra pegar o pacote de vozes agora e colocar dentro do mod, o
  froggydude autorizou"). O teu pacote "FroggyDude-Voz 0.5.0" agora está dentro do jar, como um pacote de recursos
  interno sempre ligado: **não precisa mais instalar o pacote à parte** (se continuar ligado, não atrapalha, é o mesmo).
  Ele cobre todas as falas (63 dos 72 sons do mod); os outros 9 são efeitos (pouso, mastigar, estalo, farejar...) que
  já usam sons do próprio Minecraft.
  - A voz **não vai pro GitHub** (o repositório é público): fica numa pasta fora do Git e entra só no jar. O jar que
    eu te mando já sai com ela. Pro jar do GitHub Actions sair com voz também, cria o segredo `FROGGY_VOZ_URL`
    (GitHub > Settings > Secrets and variables > Actions) com um link direto pro zip; sem ele, o Actions gera o jar
    sem voz, como antes.
  - Testado: o jogo carrega o pacote por cima dos sons do mod ("vanilla, mod_resources, froggydude_voz") e nenhum som
    ficou sem arquivo. **Ouvir eu não consigo daqui** (a nuvem não tem placa de som): confere no celular se ele fala.
  - Se a tua versão do pacote for mais nova que a 0.5.0, me manda que eu troco.

Da v0.7.37:
- **Tu se debatendo na cena de morte, igual à zebra** (tu: "o jogador não se mexe, tipo, não fica igual a zebra se
  debatendo. Só fica parado [...] Repare extremamente bem como a zebra se move").
  - **Por que ficava parado:** o mod já tinha o "se debater", mas a conta usava o tempo total do mundo. Passando de
    umas 2 horas de jogo no mesmo mundo, essa conta estourava e dava sempre zero: a vítima congelava pra sempre (no
    mundo de teste daqui, com 9 h de jogo, e no teu). Agora a conta usa o relógio da própria cena e não estoura mais.
  - **Como a zebra se mexe** (medi no vídeo a 60 quadros por segundo, descontando a câmera): a **cabeça vira de um
    lado pro outro sem parar**, do começo até ele morder a cabeça, e **não sossega nem na pausa**; ~2,4 vezes por
    segundo antes da 1ª mordida, ~3,2 enquanto ele come o 1º pedaço e ~2,75 daí em diante; vira uns **90° de ponta a
    ponta** (de cara pra câmera a de lado), parando um instante em cada ponta; o **corpo só dá tranquinhos** no mesmo
    compasso (mexe ~1/4 do que a cabeça mexe).
  - **No mod agora:** a tua cabeça faz isso (45° pra cada lado, no mesmo ritmo dos três trechos, o queixo subindo e
    descendo junto), o corpo escorrega um tico pro lado, gira um pouco e dá um pulinho a cada virada, e as pernas e o
    braço que sobrou só acompanham de leve (uns 16° pra cada lado; tu viu com ~32° e pediu "Faça as pernas chutarem
    menos"; antes, quando funcionava, chutavam forte). Com a tua cabeça
    na boca dele (da mordida até arrancar) ela quase não vira e o corpo é que se sacode; depois que a cabeça sai, uns
    espasmos que somem em 2,5 s. Antes (quando funcionava) ela só se debatia forte durante cada mordida e quase parava
    entre uma e outra.
  - O aldeão devorado usa a mesma conta. O tremor da câmera da cena também passou pro relógio da cena.
- **Aldeões tremendo de medo perto dele** (o mesmo estouro, achado junto; tu: "Conserta junto"): o tremor usava a idade
  do aldeão no teu jogo e, depois de uns 13 a 17 minutos com ele carregado, parava de tremer pra sempre. Agora o
  relógio do tremor dá a volta a cada 5 minutos e nunca estoura.
  Testado: no jogo, um aldeão a 3 blocos dele treme (~2 px por quadro, parado no lugar); o caso de aldeão velho só na
  conta (com o relógio antigo o tremor zerava a partir de ~20 mil ticks; com o novo continua em qualquer idade).
  Testado: no jogo, no mundo de 9 h: antes a tua cabeça ficava idêntica em todos os quadros; agora vira de um lado pro
  outro do começo ao fim, no ritmo da zebra (medido na gravação: 2,5 / 3,6 / 2,9 vezes por segundo nos três trechos,
  contra 2,4 / 3,2 / 2,75 da zebra; a gravação é de 30 quadros por segundo e os trechos são curtos, daí a diferença).
  Sem teste no jogo: o aldeão devorado (mesma conta, só compilado).
- **A sacudida da cabeça no close** (tu: "deixar levemente mais rápido a 'sacodida' da cabeça dele"). Medi no "Eating
  a Zebra" (8,7-10,4 s, a 60 quadros por segundo): ~7 sacudidas por segundo; no mod eram ~5 (cada lado 0,1 s). Agora
  cada lado leva 0,07 s, ~7 por segundo como no vídeo; o tamanho da sacudida e o resto da cena não mudaram. Com o
  borrão, a cabeça chicoteando borra igual ao resto do que se mexe.
  Testado: no jogo, lado a lado com o vídeo. A gravação daqui é de 30 quadros por segundo e não conta 7 sacudidas por
  segundo direito (o próprio original contado a 30 quadros dá a metade); o ritmo vem da animação (as chaves a cada
  0,07 s, no mesmo relógio da cena).

Da v0.7.36:
- **A boca na cena de morte** (o golpe final; `/froggydude golpefinal` em ti, em sobrevivência). Tu comparou com o
  "Eating a Zebra" em 16/11 ("No vídeo da zebra, o froggydude fica com a boca aberta quando tá comendo") e escolheu
  "Aberta a cena toda": agora a boca fica **escancarada, com os dentes, do começo ao fim** da cena. Ele morde,
  arranca, engole com o braço atravessado, fica na pausa depois do 2º braço e faz o close com a tua cabeça, sempre
  de boca aberta. Antes ela abria só da mordida até arrancar e enquanto ele sacudia o pedaço; engolindo, a boca
  fechava e o braço parecia grudado na cara. O resto da cena não mudou.
  Testado: no jogo, gravando a cena inteira e comparando lado a lado com o vídeo da zebra (as 3 mordidas batem):
  boca aberta em todos os quadros que conferi, do começo da cena ao close.
- **Depois do 2º braço, ele vai pra trás devagar e dá o bote na cabeça** (tu pediu "tronco com a cabeça indo
  levemente para trás", no print dos 6 s "as costas e braço e cabeça não vão para trás" e, por fim: "depois de ele
  comer o 2 braço, aí sim ele começa a inclinar devagar e dar o bote final na cabeça da velocidade do original"). Os
  **dois braços ele come em pé**, igual à v0.7.35. Quando o 2º braço some, parado em pé, ele **vai indo pra trás
  devagar, cada vez mais** (uns 1,8 s, como no vídeo): as costas até ~20° pra trás (o tronco leva junto os braços e a
  cabeça), a cabeça até ~40° virada pro céu e os braços soltos caindo pra trás junto com o ombro. Do mais inclinado
  ele **sai direto pro bote** na tua cabeça, **rápido como no vídeo** (~0,15 s até lá embaixo, com o borrão); antes
  ele se endireitava primeiro e o bote saía de pé.
  Testado: no jogo, lado a lado com o vídeo da zebra (antes do 2º braço sumir: nada mudou da v0.7.35; inclinando de
  6,5 a 7,7 s; o bote borrado aos 7,8-7,85 s junto com o vídeo, e lá embaixo um quadro depois dele). Da nossa câmera
  (mais de frente pra ele que a do vídeo), o que mais aparece é a cabeça virada pro céu; o tronco inclinado aparece
  menos que no vídeo.
- **O borrão de movimento (blur), só no que se mexe** (tu: "Borrão mais fraco", depois "o borrão do blur é só na
  carne" e o exemplo dele mergulhando aos 7,85 s). Durante a cena borra **só o que se move de verdade**: ele (o
  mergulho na tua cabeça, a cabeça chicoteando no close), a carne na boca e o sangue voando. O **cenário fica nítido**
  mesmo com a câmera tremendo ou virando (antes a tela inteira borrava quando a câmera mexia). No corte de um plano
  pro outro não borra. Só na cena; acabou, a tela volta ao normal. É um efeito de tela do próprio jogo (o mesmo tipo
  da visão de creeper do espectador), agora lendo também a profundidade da tela. **No celular eu não consigo testar
  daqui**: se o jogo engasgar ou a tela ficar estranha na cena (borrão no cenário, tela preta, piscando), desliga em
  `config/froggydude-client.toml`, seção `[cena]`, `borrao = false`. Se o shader não carregar, a cena só fica sem o
  borrão.
  Testado: no jogo, lado a lado com o vídeo da zebra: borra o corpo no mergulho (igual ao teu exemplo), a cabeça no
  close e o sangue espirrando. E medi quadro a quadro o horizonte (céu/grama) nos trancos de câmera: no borrão antigo
  ele aparecia dobrado (50% de um fantasma no lugar de antes); agora 0,6%, igual a sem borrão (0,4%).

Da v0.7.35:
- **O renascer com a língua** (o fim do vídeo vs AJTHEBOLD; tua réplica v3, aprovada em 16/11). Em vez de morrer, às
  vezes ele **se despedaça e se remonta**: 35% numa morte comum e **75% se morreu explodido**, em todos os modos
  (manhunt, aparece no teu mundo, /summon). Com /kill, caindo no fundo do mundo ou na borda, ele morre de verdade.
  1. Os pedaços (tronco, os dois braços, as duas pernas) **voam com física e sangue** e param no chão; a **cabeça cai
     de cara no chão** no lugar onde o corpo vai se montar.
  2. Fica **parado de 5 a 10 s** (sorteado).
  3. Cada puxada: a cabeça gira pro pedaço, **ergue a testa** pra língua passar, a língua sai, **pega o pedaço pela
     junta** (pescoço, ombro, quadril), **arrasta** (vem pra perto, dá a volta pelo lado da junta e entra por trás, com
     dois trancos pra cima) e **encaixa** (passa um tico e volta, com um espirro de sangue). A ordem: tronco, braço,
     braço, perna, perna.
  4. **Mortal pra trás**: flexão, gira no ar e cai em pé no lugar dos pés. **Sem espaço em cima** (menos de ~3 blocos
     livres): **só levanta com a flexão e sacode a cabeça de raiva** várias vezes, sem mortal.
  5. **Vira seco pra ti**, **estala o pescoço** e volta a caçar com **metade da vida**.
  - "É cinema": enquanto se remonta, nada machuca ele (só /kill, o fundo do mundo e a borda), ele não empurra nem é
    empurrado, e não dá pra mirar nele.
  - **A 1ª vez de cada mundo é a longa** (cada puxada ~4 s, uns 32-38 s ao todo); depois as puxadas levam metade (uns
    22-28 s).
  - **Gore desligado**: nada de pedaço nem de sangue; ele cai de bruços inteiro, fica deitado o mesmo tempo e levanta
    igual.
  - Se ele ainda não tinha passado da fase 2 (morreu de uma vez, ou pelo comando), como volta com metade da vida, a
    **fase 2 começa logo depois** (contorção e grito).
  - Pra testar sem matar: `/froggydude renascer` (ou `/froggydude renascer explosao`) faz ele se despedaçar na hora.
  - **A rede mudou** (protocolo 9): quem joga contigo no mesmo mundo (LAN/servidor) precisa da 0.7.35 também.
  - Testado no jogo, com a câmera do lado e de perto: a longa e a rápida, morte comum e explosão, com mortal e com teto
    de vidro (sacode a cabeça), e com o gore desligado. A troca dos pedaços pelo corpo inteiro **não dá pulo** (conferi
    quadro a quadro: o 1º quadro do corpo inteiro está na mesma pose dos pedaços, e o braço só começa a ir pra baixo do ombro dali). Corrigido no caminho:
    o levantar andava no relógio do cliente e, num jogo lento, atrasava em relação aos sons e à virada pro jogador (no
    teste, uma mistura de 3 ticks levou 4,5); agora anda no relógio do servidor, o mesmo dos pedaços.
- **A subida do pulo do céu** (tu marcou o original 29:48,65 em 16/11: "Essa é a última posição antes de ele pular
  inclusive, e ele continua até atingir uma certa altura"; réplica aprovada): ele **decola ainda agachado**, de cabeça
  baixa, com os braços abertos que vão **caindo até ficarem rentes ao corpo** (como no original de 29:48,65 a 48,72), e
  **sobe assim, feito um lápis**, até uns 80% da altura. Só perto do topo ele abre os braços no V pra cair em cima.
  Antes ele virava "zumbi" (braços pra frente) no instante em que saía do chão. A ameaça, a agachada, a queda e o
  **pisão** (a perna direita vindo em ti, a esquerda esticada pra trás) continuam iguais: conferi lado a lado com o
  original e já batiam. O BecomeLM tem a cópia dele (sky_air) e **não mudou**.
- **A altura do pulo do céu** (tu pediu em 16/11: "O froggydude pula alto o suficiente para sair do campo de visão do
  jogador rapidamente, o jogador precisa olhar bem pra cima pra ver onde ele tá"): agora é a do original. Medi no
  Every Opponent: em 29:48,65 ele sai do chão, sobe 5,5 blocos em 0,1 s, some do alto da tela e só cai em cima do AJ em
  29:51,75 (3,1 s no ar). No mod ele sai **quase o dobro mais rápido** (2,8 blocos por tick, era 1,5) e sobe uns **35
  blocos** (eram uns 12): olhando reto pra ele, ele **some do alto da tela em menos de 0,2 s**; pra achar, tu tem que
  olhar quase reto pra cima, e ele é um **bonequinho perto do sol**. A queda leva ~1,7 s e ele cai do teu lado
  (~3,2 s no ar, era ~1,8). A animação é a mesma, só esticada no ar pra casar com o voo maior (o "lápis", o V no topo, o
  pisão na queda). Ainda precisa de céu aberto em cima dele e de ti (em caverna ele não usa esse golpe).
  Testado: no jogo, quadro a quadro (parado, 10x devagar) a pose bate com a réplica; e num pulo de verdade (eu em
  sobrevivência, olhando reto pra ele a 10 blocos): ameaça, agachou, decolou agachado e em 0,2 s já tinha saído da tela;
  olhei pra cima e ele estava pequenininho perto do sol; veio caindo em cima de mim com a perna do pisão, caiu do meu
  lado 3,2 s depois de sair do chão e emendou o esmagamento.

Da v0.7.34:
- **O diretor de tensão** (PLANO.md 5.5; tuas escolhas de 10/11: só no "aparece no teu mundo", calmaria de 3 a 6
  minutos, todos os sinais, sempre fora da tua vista). Depois que ele chega, a caçada vira um RITMO em vez de caça sem
  parar ("se ele aparecer a cada 30 s, vira piada na terceira vez"). Manhunt e /summon não mudam nada, e o cinema
  (sumiço, I SEE YOU nas costas, a corrida, o bote) continua igual dentro da caçada.
  1. **Caçada** (a chegada já é uma): no máximo uns 4 min. Te pegou: ele come, se gaba e some. Tu sobreviveu: ele
     **recua** e vai embora andando (o falso alívio) e some quando tu não estiver olhando.
  2. **Calmaria** de 3 a 6 min: nada acontece. MAS se tu for **dormir** achando que acabou, ele volta pela cama: o jogo
     te acorda e ele tá ali (também vale se tu matou ele: tu acha que acabou...).
  3. **Sinais** (1 a 3 min, um a cada 20-40 s, nunca o mesmo duas vezes seguidas, sempre fora da tua vista):
     **ribbit** lá longe; **passos** atrás de ti, chegando, que **param quando tu vira**; um **bicho comido** (vira
     pedaços numa poça de sangue); **pegadas de sangue** cruzando o chão atrás de ti; uma **tocha** tua **apaga**
     (some com uma fumacinha); a **porta** que tu mexeu (ou uma da tua casa) aparece **aberta**; uma **placa "I SEE
     YOU"** com letra vermelha que brilha, perto da tua casa ou do teu caminho. Começa pelos de longe e termina nos da
     tua casa. Ele mede o quanto cada sinal te assustou (pelo jeito que tu mexe a câmera depois, a "paranoia") e guarda:
     o que mais te assusta aparece mais.
  4. **Vislumbre**: ele aparece **parado longe** (26-40 blocos, no escuro se tiver), olhando pra ti, **no canto do
     olho** (17 a 34 graus do meio da tela, nunca bem na mira). Se tu **olhar direto** pra ele, ele **some**, e 3 s
     depois a caçada começa (com a risada). Se tu **virar as costas**, quando tu virar de novo ele tá **mais perto** (até
     2 vezes); perto demais, ele vem.
  5. Volta pra caçada. E assim vai.
- **A rotina** (PLANO.md 5.2: "em que hora sai e quando volta pra casa"): os lugares que ele anota de ti (baú, cama,
  bancada, mina) agora guardam **em que hora do dia** tu usa cada um. Na IA Real, a tocaia escolhe o lugar em que tu
  costuma estar **naquela hora**. O diretor usa a tua casa (a cama) pra porta e placa.
- Testado (com o tempo do ciclo encolhido 10x, `-PdirectorScale=0.1`): chegou, caçou, recuou, calmaria, 4 sinais
  diferentes (bicho, sangue, passos, tocha), vislumbre a 40 blocos, caçada de novo. Um por um: sangue, tocha (apagou 1
  de 3), porta (abriu), bicho (a vaca virou pedaços), placa (apareceu lá longe); vislumbre: olhei, sumiu e veio; virei
  as costas, ele chegou de 36 pra 25 e 16 blocos; deitei na cama na calmaria: acordei com ele de volta.
- Testado de novo **no tempo normal**, gravando o vídeo-tour: tocha apagou, porta abriu, vaca comida, pegadas atrás,
  placa; vislumbre: olhei, sumiu, 3 s depois ele veio **pulando do céu** em cima; de costas ele chegou de 32 pra 18 e
  14 blocos; na cama: acordei com ele em pé a uns 12 blocos, e ele pulou em cima. Corrigido no caminho: o vislumbre
  nascia em qualquer ponto da tua frente e, em 1 de cada 3, caía **bem na mira** e sumia em 0,4 s, antes de tu
  perceber; agora nasce no canto do olho (10 de 10 ficaram parados até eu olhar).
- **Revisão** (o /code-review achou 10 coisas; 9 eram bug de verdade, todas consertadas):
  - a cama **dentro da trégua**: se tu deitasse logo depois dele ir embora (a trégua do recuo dura 60 s), ele voltava
    e ficava parado. Agora ataca (testado: deitei 16 s depois do recuo, ele pulou do céu e me prendeu);
  - ele podia ficar **congelado pra sempre** se o vislumbre parasse no meio (invasão desligada, manhunt começando).
    Agora se solta sozinho (testado nos dois: solto em 3 s);
  - o "bicho comido" não pega mais **cavalo, burro, mula ou lhama domados** (com o baú), nem bicho **na corda, de
    sela ou montado** (testado: com só esses perto, não deu; a vaca comum ele comeu);
  - o que ele **roubou não some** se o dragão morrer com ele guardado fora do mundo: cai do lado de quem matou
    (testado: a espada da barriga dele caiu e eu peguei). O manhunt e o `invasao agora/reiniciar` trazem ele de
    volta (o mesmo) em vez de criar outro;
  - os sinais começam pelos **de longe** mesmo quando a fase sorteia curta; ele **não some no meio de um golpe**
    nem comendo; a **rotina** não apaga as outras horas quando tu minera muito numa hora só (conta 1 por visita);
  - achar tocha/porta ficou **leve**: ~1 ms (antes eram ~40 mil blocos lidos no mesmo tick, pesado no celular).
- Pra testar sem esperar: `/froggydude invasao agora` (ele chega), `/froggydude diretor` (em que fase está),
  `/froggydude diretor fase calma|sinais|vislumbre|caca` e `/froggydude diretor sinal
  ribbit|sangue|passos|bicho|tocha|porta|placa`.

Da v0.7.33:
- **A captura com a língua** (as réplicas que tu aprovou em 09/11: "ficou perfeito a língua!"): ele fica **em pé e
  reto**, pernas juntas, braços pendurados; a língua estala e pega (0,3 s), **ergue a vítima até 4 blocos** em 0,7 s,
  ele segura lá em cima 2 s balançando de leve, olhando pra cima (a cabeça sobe até 50°) de boca aberta, e **puxa pra
  boca**; depois vem o de antes (arranca o braço, morde ou derruba e come). A língua é a **fita vermelha** da réplica (1
  px de grossura, grossa só na base, o meio mais claro e as beiradas mais escuras, nas cores do vídeo) e dá a volta no
  peito e nos braços em **pentágono** (a tua "opção A"), saindo por baixo da volta. Quem tá preso não sai com shift e não
  mexe; em 1ª pessoa vê a língua subindo até o peito e ele lá embaixo (a volta não aparece pra ela mesma, igual ao próprio
  corpo, senão tampava a tela). Testado: os pés chegam a 4,0 blocos a 2,4 dele em 1 s, balançam 0,1 e ele puxa até 1 bloco
  da boca em 3,3 s.
- **O arremesso** (bem raro: ~1 em cada 5-6 capturas, e só se tiver um lado livre): pega, **derruba e arrasta** a
  vítima deitada até perto dele, ergue, segura, **vira o tronco** (pega impulso pro outro lado e chicoteia) com a língua
  mole ficando pra trás, e **solta**: ela voa rodando mole ("ragdoll") **uns 40 blocos, subindo uns 8**, pro lado em que
  não tem parede, árvore nem teto (ele confere o caminho antes; sem lado livre, vira captura normal). A língua solta cai
  e volta pra boca. Em 1ª pessoa a câmera tomba de leve no voo. Testado: 40,1 blocos, ponto mais alto 7,7 acima do chão.
- Por dentro: a vítima fica num "gancho" invisível que o servidor move (como quem anda de barco), então a subida fica
  lisa e o servidor não expulsa ninguém por "voar". Com teto baixo ele ergue só o que cabe; nada é empurrado pra dentro de
  bloco. Empurrado no meio, ela vai junto. Se ele morrer (ou levar o boom do warden) no meio, a língua solta e quem tava
  preso levanta e se mexe na hora (testado: morto no meio da derrubada).
- Pra gravar de lado: `-PfreeCam` no runClient deixa a câmera livre na derrubada (no jogo normal ela vira pra cara dele).

Da v0.7.32:
- **Tiro de arma quase não machuca** (LM, 10/11: "No vídeo original, o froggydude literalmente ama dor, ou seja, tiros
  de armas são praticamente insignificantes"): bala de arma de mod (TaCZ e parecidos: a bala que voa, ou o dano do
  tipo "bala" das armas que acertam na hora) faz **um décimo** do dano, e levando tiro ele fala o "I love pain" bem
  mais (6 em 10 em vez de 3,5 em 10). Na **fase 2** a bala de mod agora também não faz nada ("bulletproof"): a bala
  do TaCZ não tinha a marca de "projétil" do jogo e passava. Flecha e tridente do jogo continuam normais; arma do
  Avaritia segue a regra dela.
- Testado (IA Real, AK do TaCZ, 10 tiros em cada, os dois parados): o golem de ferro perdeu 90 (9 por tiro); o
  FroggyDude perdeu 6,4 (0,64 por tiro, a armadura dele segura um pouco mais). Um pente inteiro tira uns 19 dos 250
  de vida dele (antes, um pente matava). A fase 2 não foi testada no jogo (ele correndo, a mira parada não acerta).

Da v0.7.31:
- **Porta** (LM, 10/11: "ele não consegue passar por portas (tem muita dificuldade) na IA real"): a causa era a
  largura dele. A porta aberta deixa um vão de 13/16 de bloco (a folha ocupa 3/16 de um lado) e ele tinha 0,7 de
  largura: andando pelo meio do bloco, raspava 0,04 na folha e ficava empurrando a porta aberta. Agora tem 0,6 (a
  largura do jogador e do aldeão; o desenho dele não muda). Testado numa casinha de pedra com porta de madeira, IA
  Real, eu dentro e ele fora: antes 32 s numa vez e não entrou em 2 min na outra; agora entrou em 3 a 6 s (abre a
  porta e passa direto).
- **A arma fica na boca** (LM: "a arma fica fora da boca", print dele na porta com a arma em cima da cabeça): a arma
  do TaCZ (e de mod que desenha a arma do jeito dele) era desenhada como "item no chão", e no chão cada arma do
  TaCZ tem uma posição própria, que vem do pacote de armas: a pistola ia pro queixo, o fuzil saía de lado e, no
  celular do LM, uma foi parar em cima da cabeça. Agora vai a figura de inventário da arma (de lado, centrada, igual
  pra todas), atravessada na altura da boca. Testado com a AK, a AWP e a Deagle.
- **O farelo cinza** (LM, 10/11: "Fica com erros de textura nas partículas dele comendo, tem como colocar uma textura
  cinza?"): quando ele morde a arma roubada, o farelo que voa da boca agora é sempre um pedacinho cinza liso, seja
  qual for a arma. Antes o farelo era tirado do desenho do próprio item: na espada infinita saíam quadradinhos
  coloridos soltos (pareciam erro de textura) e, em arma de mod sem desenho, o quadriculado roxo de "textura
  faltando".

Da v0.7.30:
- **A engolida** (LM, 10/11: "Ele sacode a cabeça rapidamente e vai engolindo a arma"; vídeo do Grox, 1:24,0-1:25,1):
  a arma que a língua roubou fica **atravessada na boca**, ele **sacode a cabeça rápido** pros lados (é a cabeça, o
  corpo quase parado) e ela **vai entrando aos poucos** (o pedaço de fora encurta), com farelo e barulho de mastigar;
  aí joga a cabeça pra trás, "glup", boca aberta vazia e arrota. Estado e animação novos (`weapon_eat`; antes ele
  usava a de comer braço). **No tempo do vídeo** (LM: "igual do vídeo"): da arma na boca ao "glup" ~1 s (1,6 s ao
  todo). Pra fazer ele cuspir, tem que bater nele nesse segundo.
- **Arma de fogo de mod, tipo o TaCZ** (LM: "armas como TaCZ"): testado com o TaCZ de verdade. Ele achou a arma do
  TaCZ no estudo dos mods (a mesa de fazer arma, a munição e os acessórios não contam), arrancou a AK da mão e comeu;
  morto, a AK caiu **sem as 30 balas** de dentro (ele comeu), e a munição da mochila ficou contigo. A arma do TaCZ é
  desenhada de outro jeito (modelo 3D sem textura): ela fica deitada atravessada na boca, saindo de lado, como a
  pistola do Grox (o farelo: ver a v0.7.31).
- **Ele come item do Avaritia** (LM: "o froggydude come itens de avaritia, como a arma do grox"): qualquer item do
  Avaritia (lingote, singularidade, ferramenta, totem, escudo...) virou alvo da língua, não só as armas, e vem antes
  das outras armas de mod. Da mão, da outra mão, da mochila e do chão. A armadura VESTIDA ele não arranca (aí a fúria
  continua enquanto tu estiver com ela). Pilha inteira: se tiver 16 lingotes no espaço, ele come os 16 (caem todos
  quando ele morre).
- **A fúria do Avaritia** (LM, 10/11: "Armaduras e ferramentas de avaritia o froggydude fica muito bravo"). Só na IA
  **Extra, Máx e Real**. Liga quando quem ele caça tem **qualquer item do Avaritia** no inventário (mochila, mão,
  armadura) e desliga quando não tem mais (vale pro Re:Avaritia e pro AvaritiaNeo: os dois se chamam "avaritia"):
  - ribbit de raiva e ele fica com o **triplo da velocidade e o triplo da força** contra essa pessoa;
  - **a proteção do Avaritia some contra ele**: a armadura infinita não segura o dano dele e o Avaritia não
    "ressuscita" quem ele mata (o resto do mundo continua sem conseguir te machucar);
  - **arma do Avaritia não machuca ele**: a espada infinita (que mata qualquer coisa com um clique), o ataque em área
    dela, flecha do arco infinito... fazem "clang" e nada; de vez em quando (1 em 10) passa um arranhão de 1 coração.
  - consertado antes de te mandar (revisão): o golpe que mataria quem veste a armadura infinita agora vira a
    **cutscene do golpe final**, como em qualquer um (antes ele matava direto, sem cutscene); o "clang" da espada
    infinita também vale na tua tela (antes, no celular, ele podia aparecer caído "morto" só pra ti); espinho, flecha
    de arco comum e TNT machucam ele normal mesmo tu segurando coisa do Avaritia (só golpe/tiro DO Avaritia é que
    não); e a armadura comum, a Resistência e os corações amarelos continuam valendo contra ele (só as peças do
    Avaritia é que não seguram).
- Testado aqui (Re:Avaritia e TaCZ, IA Real; vídeo mandado pro LM): ele roubou a espada infinita e a AK e engoliu
  sacudindo a cabeça (atravessada, sacode, encurta, "glup", boca vazia); roubou 16 lingotes de nêutron da mochila e
  comeu; com a matriz de cristal na mão, um soco nele comendo (0,5 s depois da língua) e ele cuspiu, e em 22 s não foi
  buscar de novo do chão; armadura
  infinita completa, sem resistência: 14 -> 4 -> 1,2 -> **golpe final** -> "Dev was torn apart and eaten by
  Froggydude" (o Avaritia não ressuscitou) e o corpo se desmontou; 20 golpes de espada infinita nele (criativo): 250
  -> 247,5 (2 arranhões), e ele em pé na tela.

Da v0.7.29:
- **Roubo de arma de mod com a língua** (ideia do LM, 09/11; referência: FroggyDude VS Grox MANHUNT 1:17,7-1:24,5 - a
  pistola do Grox no chão, a língua vai e volta com ela em ~0,35 s, "This looks tasty!" e ele come). Só na IA **Extra,
  Máx e Real** (escolha do LM). Só arma DE MOD: vanilla e o próprio Froggydude nunca.
  - Ele **estuda os mods** quando abre o mundo: espada, arco, besta, tridente, item que bate forte e item com nome de
    arma (gun, rifle, pistol, sword, katana...) contam; picareta, pá, machado de árvore, munição, peça e lingote não.
    Com o Re:Avaritia ele achou 9 armas (as espadas, os arcos, a besta e o tridente infinitos...).
  - **Aprende pelo que dói**: item de mod que machucou ele (mesmo não sendo "arma") vira alvo também.
  - Se tu tiver arma de mod **na mão** (ou na outra mão) ou **na mochila**, a língua vai em ti (até 9 blocos, colado
    também) e arranca - primeiro a da mão. Assim que ele te vê com ela, a língua vem antes do bote. Arma de mod **largada no chão** (inclusive a que cai quando tu morre) ele também
    pega, igual a pistola do Grox.
  - Na 1ª vez com cada pessoa ele fala no chat: "Can't wait to test your little toys" / "Não vejo a hora de testar
    seus brinquedinhos".
  - A arma vem na ponta da língua e fica **atravessada na boca**; ele mastiga (farelo do próprio item voando, barulho
    de metal) e engole em ~4 s. **Se tu bater nele mastigando, ele cospe ela inteira** na frente dele, e tu tem 30 s
    pra pegar de volta antes dele querer de novo.
  - Engoliu: fica na barriga e **cai quando ele morre - só a arma: a munição que estava dentro ele comeu junto** (a
    contagem de balas zera; o resto da arma fica igual); as outras balas da tua mochila continuam contigo (LM). Cai
    mesmo com o doMobLoot desligado, e também se ele sumir sem morrer (vai embora no fim do manhunt, trocado por outro
    FroggyDude). Mundo salvo no meio da mastigada: conta como engolida.
  - Aprender: só conta golpe na mão mais forte que um soco, ou tiro de bala de mod (segurar uma tocha de mod e dar soco
    não faz ele querer a tocha).
- Testado aqui com o Re:Avaritia 1.20.1 (IA Real): tirou a Sword of the Cosmos da mão (e soltou a fala no chat), a
  Blaze Skull Sword da mochila, pegou a Crystal Sword do chão, comeu as três; morto, as espadas caíram; batendo nele
  mastigando, cuspiu (e 15 s depois a espada ainda estava no chão); morto com o doMobLoot desligado, a espada caiu;
  trocado por outro FroggyDude, a espada caiu (e o novo pegou do chão); depois de apanhar com uma Pile of Neutrons
  ("aprendi: dói") roubou ela também.
- Pra testar no PC com mod de verdade: `./gradlew runClient -PtestMods` carrega o Re:Avaritia (e, da v0.7.30, o TaCZ)
  no Minecraft de teste (só lá; o jar do mod não muda).

Da v0.7.28:
- **O mod inteiro em inglês ou português, seguindo o idioma do Minecraft** (LM, 09-10/11: o FroggyDude original quer
  jogar e não entende português; "só as coisas do mod mesmo"; escolhas: comandos com o nome em português, idioma só
  automático, 3 abas). As falas, legendas e telas já seguiam o idioma do jogo; o que faltava eram as respostas dos
  comandos `/froggydude` (estavam fixas em português): agora todas vêm no idioma de quem joga (inglês, ou português
  com o jogo em "Português (Brasil)"). Os NOMES dos comandos continuam em português (invocar, zombar, fase2...).
  Ficaram em português só o `/froggydude cerebro` e o `/froggydude estudo` (são o teu painel de depuração) e o
  "[cérebro]" do mundo -dev.
- **Mods > Froggydude > Configurar em abas com ícone**:
  - IA (olho do Ender): o nível da IA com a explicação e, embaixo, o "Froggy's in your world" (agora com explicação).
  - Gore (redstone): o aviso, a violência gráfica com a explicação e o "Ver o aviso de novo...".
  - Idioma (a bandeirinha do idioma que vale agora): as bandeiras 🇺🇸 e 🇧🇷 desenhadas em pixel; a do idioma ativo fica
    acesa com moldura e a outra apagada. Embaixo, o idioma do Minecraft e o botão "Mudar o idioma do Minecraft..."
    (abre a tela de idioma do próprio jogo). Qualquer outro idioma (espanhol, português de Portugal...) mostra o mod
    em inglês e avisa.
  - A aba aberta continua aberta quando tu volta dos avisos ou da tela de idioma.
- Testado aqui: as 3 abas em inglês; troquei o jogo pra "Português (Brasil)" pelo botão da aba e a tela virou
  "Configurações", "IA / Gore / Idioma", a bandeira do Brasil acendeu (e o ícone da aba virou ela). Comandos em
  português: invocar, zombar sem ele carregado, info, invasao, ia, fase2 - tudo no idioma certo.

Da v0.7.27:
- **Transformado (fase 2), ele não fica mais parado do lado de onde tu se trancou** (LM, 09/11: "às vezes fica preso,
  parado, porque se prendeu nos blocos"; "parado apenas"): na fase 2 o "não consigo chegar nela" era desligado de
  propósito, então se tu se trancava (casa, caixa, buraco tapado) ele chegava na parede e ficava ali parado até a
  transformação acabar, sem comer a parede nem usar a língua. Agora conta igual ao normal: em ~1,5 s ele come o
  teto, dá língua na parede ou arromba a porta, transformado mesmo.
- Testado aqui (IA Real, eu trancado numa caixa de pedra 5x5, ele a 15 blocos): transformado, ANTES ficou ~27 s parado
  do lado da parede e só entrou 45 s depois; DEPOIS saiu da transformação, comeu o teto, deu língua na parede e entrou
  em ~10 s. Sem transformar continua igual (entrou em 7-8 s).
- Se tu ainda ver ele parado SEM estar transformado, me fala o lugar (que bloco, porta, cerca, escada, laje): o
  outro caso que achei lendo o código (ele te vendo, o caminho "chega", mas o corpo enganchado) eu não consegui
  reproduzir aqui, então não mexi.

Da v0.7.26:
- **Acabou a trégua de 20 min** (LM, 09/11: "tu tem razão, qual sua recomendação?"; "do nada ele para e não ataca, só
  volta quando eu ataco"): quando ele te matava 3 vezes no mesmo dia, ele zombava ("lol you're so bad", a dancinha,
  "Don't mess with me.") e te deixava em paz por UM DIA do jogo (20 min reais), mesmo passando do teu lado. Agora:
  - ele zomba igual e vai embora andando (uns 10 s, sempre pra longe de ti); depois disso, quando tu tirar o olho dele
    (ou ele passar de ~64 blocos), ele SOME: vai pra um lugar a 48-80 blocos que tu não vê. Se tu ficar olhando, ele
    continua andando (até 1 min). Se no caminho ele achar outra coisa (outro alvo, comida), larga o "ir embora";
  - a trégua dura de 1 a 2 min. Quando acaba, a caçada continua na hora: até 72 blocos ele vem de onde está, pelas
    costas se tu não estiver olhando (o alívio, depois o susto); mais longe ou noutra dimensão, reaparece escondido a
    28-44 blocos de ti e vem;
  - se tu bater nele durante a trégua, acaba na hora e ele briga ali mesmo (como antes), sem a volta pelas costas;
  - mundo salvo com trégua de um dia (versão velha): vira 1 min.
- Testado aqui (IA Real, `/froggydude zombar`): virei as costas depois que ele foi embora e ele sumiu no mesmo segundo
  (reapareceu escondido a 52-64 blocos), ficou parado até a trégua acabar e veio correndo me pegar sem eu ver (numa
  das vezes com o "I see you"). Olhando pra ele, ele foi andando e só sumiu depois dos 64 blocos; voltou quando a
  trégua acabou (94 s) e me mordeu. Batendo nele na trégua: brigou ali e não teve volta pelas costas depois.
- Como ver: mundo com "-dev" no nome mostra "[cérebro] zombou e foi embora: some e volta em X s", "sumiu da vista de
  ...", e no fim "acabou a trégua com ...: volto a caçar daqui" (ou "voltei escondido pelas costas", se estava longe).

Da v0.7.25:
- **Ir longe não acaba mais a caçada** (LM, 09-10/11: "às vezes ele some do nada. Se eu for longe dele, simplesmente
  acaba o manhunt/caçada porque ele não é mais carregado/não sabe mais onde tô"; "em todos" os modos): fora do manhunt e
  da invasão, ele só te achava pela vista e pelo cheiro, e a mais de ~60 blocos, noutra dimensão, de pérola ou de elytra
  te perdia pra sempre. Agora o mundo lembra quem ele está caçando (10 min desde a última vez que te viu, salvo no
  mundo). Se tu ficar longe (mais de 72 blocos, outra dimensão, ou ele descarregado) de 1 a 3 min, ele reaparece
  ESCONDIDO a 28-44 blocos de ti, fora da tua vista, e vem atrás. Na IA Real ele chega pelas costas (o "I see you").
  - Acaba quando ele te mata ou morre (a trégua, desde a v0.7.26, só pausa). Espera (sem contar o tempo) enquanto ele come, se esconde
    pra se curar, está de tocaia/no massacre da vila, briga com outro, e enquanto tu está morto, fora do jogo ou no
    Pacífico. Volta com a vida que tinha.
  - No manhunt e na invasão continua o de sempre (eles já traziam ele de volta). No manhunt, quando ele PEGA alguém, o
    manhunt acaba e ele vai embora em 8 s: isso é regra, não sumiço.
- Testado aqui: ele me viu a 20 blocos, eu fui 300 blocos pra longe; ele varreu onde o rastro acabou, perdeu, e 1,5-2
  min depois reapareceu escondido a 29-43 blocos e veio (numa das vezes chegou pelas costas com o "I see you"). Fui pro
  Nether: ele apareceu lá também, arrombou o bloco e me alcançou.
- Como ver: mundo com "-dev" no nome mostra "[cérebro] ... foi longe: reapareci escondido perto dela".

Da v0.7.24:
- **Com pouca vida e sem ter pra onde fugir, ele parte pra cima** (LM, 09/11: "do nada ele para e não ataca", "não
  foge às vezes quando tá com pouca vida", "parado apenas"; IA Real): na fuga pra se curar ele sorteava um esconderijo
  sem conferir se dava pra chegar lá. Em lugar fechado (caverna, casa, sala) o ponto caía em cima da pedra ou atrás da
  parede, e ele ficava até 20 s raspando a parede ou parado te olhando, sem fugir nem atacar. Agora:
  - só vale esconderijo a que ele chega andando; se o sorteio não acha, ele pergunta ao mapa de caminhos até onde dá
    pra ir pra longe de ti (acha o túnel, a curva dele, a saída de lado);
  - sem saída e tu vendo ele: ribbit de raiva e briga na hora (só tenta fugir de novo 20 s depois; 40 e 60 s se repetir);
  - sem saída mas fora da tua vista (o fim do túnel, atrás da quina): fica quieto escondido; se tu achar ele, briga;
  - correndo perto de ti sem conseguir abrir distância por 3 s (dando voltas, enroscado): também briga.
- Testado aqui antes e depois, ele com 40% de vida a 7 blocos de mim: sala fechada 11x11 - antes 20 s raspando a
  parede, agora briga em 0,5 s; salão fechado 21x21 - corre até a parede do fundo e briga em 1 s; sala com túnel de
  saída (reto, e com saída de lado e curvas) - escapa e some da vista em 3 s; campo aberto - foge como antes.
- Não mudou: quando ele decide fugir (abaixo de 50% de vida, com a transformação já feita), a fala da fuga, a volta
  "com um plano", e o resto da caçada (o sumiço com o "I SEE YOU", a perseguição, o bote colado).
- Como ver: num mundo com "-dev" no nome o chat mostra "[cérebro] vida baixa apanhando de ...: foge pra se curar" e
  depois "encurralado, sem pra onde fugir de ...: briga" ou "escapou de ...: vai comer e pensar num plano".

Da v0.7.23:
- **O faro só funcionava em metade das vezes** (LM, 09/11: "ele às vezes 'esquece' aonde foi o jogador"): o jogo só
  deixa ele decidir começar uma coisa nova em tick sim, tick não, e o faro só conferia o rastro em tick múltiplo de 10.
  Dependendo do tick em que ele nascia (ou o mundo carregava), os dois nunca batiam e o faro NUNCA ligava: tu sumia da
  vista e ele ficava parado ou passeando. Agora ele confere o rastro a cada 0,5 s pelo relógio dele. Testado aqui, 4
  FroggyDudes nascidos do outro lado de uma parede: antes, 2 de 4 nunca farejaram; agora 8 de 8 (duas rodadas) farejaram na hora e
  acharam o jogador em 2-3 s.
- **Transformado (fase 2) ele não esquece mais de ti**: na fase 2 o faro ficava desligado; sumindo 3 s da vista dele,
  ele largava o alvo e passava os 30 s da fase passeando. Agora vai no teu rastro correndo: sem parar pra farejar, sem
  as falas do faro ("I can smell him", "you can run...") e, varrendo em volta de onde o rastro acabou, chegou num ponto
  já vai pro próximo. Testado: escondido atrás de uma parede, ele começou a farejar logo depois do grito e me achou em
  4,5 s (antes: os 30 s parado no mesmo lugar).
- O mesmo defeito do tick deixava o speedrun às vezes sem sabotagem (ele nunca ia comer o portal): consertado junto.
- Não mudou: o sumiço com o "I SEE YOU" nas costas, a perseguição ~25% mais rápida, o bote colado e a chegada pelo
  lado cego.
- Como ver: num mundo com "-dev" no nome o cérebro conta no chat ("[cérebro] farejando o rastro de...", "achei ...").
  Some da vista dele atrás de uma parede ou casa e veja ele vir pelo rastro; depois o mesmo com ele transformado.

Da v0.7.22:
- **Nadando** (LM, 03/11: How many days 1:48-1:59, medido quadro a quadro a 60 qps com grade; "as pernas vão pra cima e
  pra baixo ao mesmo tempo, como se fosse um dardo", "ele impulsiona mais", "as mãos ficam retas na altura da cabeça"):
  - A ANIMAÇÃO: ele deita e inclina pra onde vai (de cabeça pra baixo mergulhando, até 50°), as pernas juntas e retas
    batem pra cima e pra baixo e o corpo gangorra no quadril junto; a batida pra baixo é rápida (o impulso). Braços
    esticados à frente, na altura da cabeça. Uma batida a cada 0,62 s. Mordendo, ele fica em pé na água.
  - NADA DE VERDADE ("em velocidade levemente superior"): dentro d'água ele vai em 3D direto pra ti (antes afundava e
    andava no fundo): ~12% mais rápido que tu, acelerando se tu tá longe (até ~1,8x) e quanto mais tempo atrás de ti
    (até +25% em 10 s). Colado, morde. Bateu na beirada, sobe pra sair da água.
  - DE BARCO: ele nada até o barco e sorteia: a LÍNGUA (te tira do barco e puxa), QUEBRAR o barco (cai o item) ou
    PULAR EM CIMA e afundar (o barco some e tu vai pro fundo, com um pouco de dano).
- **Lava** (LM: "a mesma de correr, levemente mais lento, sem queimar"): quando ele vai pela lava (a IA Real, sem outro
  caminho), agora corre ~15% mais devagar em cima dela. Continua sem queimar e com a animação de correr.

Da v0.7.21:
- **Esmagamento visto por quem apanha** (LM, 03/11: "deixa com a mesma perspectiva que esse do vídeo", "as mãos
  deveriam bater no chão, que no caso é o jogador", "os braços ainda tão levemente abertos pra fora"; aprovado vendo a
  gravação no jogo: "Perfeito!"):
  - Deitado e preso, a câmera fica PARADA olhando 31° pra cima na direção dele (antes ia atrás do rosto dele a cada
    soco e o golpe nunca "vinha"). Ele fica de joelhos a 1,5 bloco (antes 1,1): dá pra ver ele inteiro.
  - O martelo foi encaixado no vídeo do LM (8,25 s em cima e 10,1 s na pancada) pelos pontos e tamanhos medidos na
    grade (mãos, punhos, cabeça, ombros). EM CIMA: os braços pra cima, um de cada lado da cabeça. NA PANCADA: o tronco
    inclina ~50°, a cabeça dobra (o topo dela enche o alto da tela) e os braços FECHADOS descem reto, com os punhos
    nos cantos de baixo da tela, batendo em ti. O ritmo é o mesmo (2 socos por segundo) e a tremida de quem apanha também.
  - Testado no jogo (gravação em 1ª pessoa, a câmera cravada nos 31° o golpe inteiro).
  - Sobra uma diferença do boneco: a nossa cabeça é maior que a do vídeo, então em cima ela chega quase na altura das mãos.
  PRA VER: /data merge entity @e[type=froggydude:froggydude,limit=1] {DebugAttack:"SMASH"} e ficar a uns 5 blocos na
  frente dele (o bote sai de 3,5 a 7 blocos e termina sempre martelando; pra voltar ao normal: DebugAttack:"").

Da v0.7.20:
- **Parado de 4** (quando ele para um instante no meio da caçada): agora fica agachado de **SAPO** (LM, 03/11: "repara
  na perna, tá tipo /" -> "joelho dobrado, como um sapo"): a coxa pra frente e o joelho dobrado, o quadril baixo, o
  tronco meio erguido olhando pra frente e os braços quase em pé com as **mãos no chão** na frente, respirando. Antes as
  pernas ficavam retas e inclinadas embaixo da barriga (o "/") e as mãos ~0,2 bloco no ar.
  PRA VER: /data merge entity @e[type=froggydude:froggydude,limit=1] {DebugAnim:"crouch_idle"}   (pra voltar: DebugAnim:"")

Da v0.7.19:
- **Pulo do céu** (ele te vendo de 7 a 20 blocos, os dois no chão e com céu em cima): agora é a réplica do VS
  AJTHEBOLD (Every Opponent 29:48 e 29:51), medida pondo o boneco por cima do vídeo quadro a quadro; aprovada pelo LM
  em 02/11 ("tá ótimo já"):
  A) AMEAÇA: ergue os dois braços PELOS LADOS até um V em cima da cabeça, a cabeça pra trás no grito.
  B) AGACHADA: os braços caem, o direito dele vai pra frente antes do esquerdo; o corpo abaixa com as pernas RETAS e
     em pé ("||", nem dobradas nem jogadas pra trás), um pouco pra frente; no fim, os dois braços retos no ombro.
  C) VOO: decola de braço de ZUMBI levemente pra cima, aberto em "\ /" (antes os braços iam retos pro céu).
  D) QUEDA: a perna direita vai pra frente, a esquerda fica reta, e a cabeça balança de leve pros lados até cair em
     ti. Olhando pra cima (do jeito da vítima), é o desenho do vídeo. Testado no jogo, de frente e de baixo (ele parado,
     só a animação em câmera lenta); o pulo inteiro com a IA de verdade, confere tu.
  E) PRA VER sem esperar ele escolher o pulo (fica repetindo no lugar):
     /data merge entity @e[type=froggydude:froggydude,limit=1] {DebugAnim:"sky_drop"}   (pra voltar ao normal: DebugAnim:"")
- **Esmagamento ("tai tai tai")**: agora CADA soco tira vida na hora dele (se o punho bate, tu toma dano). Antes a
  invencibilidade do jogo depois de um dano (10 ticks, maior que os 5 entre socos) engolia 1 soco a cada 2. O total do
  golpe é o mesmo de antes (24 socos de 0,2; antes só 12 dos de 0,4 contavam). Compilado, mas ainda não testado no jogo: confere tu.

Da v0.7.18 - a flexão é a mesma da 0.7.17; mudou o TEMPO da mordida:
- O som, o sangue e o dano da mordida caem junto com a cabeça lá embaixo, do começo ao fim (comendo o jogador, bicho
  caído e os pedaços). Na 0.7.17 a animação começava 3 ticks depois da mordida e escorregava um tico a cada volta
  (o som vinha com a cabeça subindo).
- Comendo BICHO caído: agora é uma mordida por mergulho, com a cabeça embaixo (na 0.7.17 vinha uma a cada 2
  mergulhos).
- **Esmagamento ("tai tai tai")**: o punho dele bate na hora do soco, do "tai" e da tremida da tua tela, a cada
  0,25 s do começo ao fim (a animação agora anda no mesmo relógio dos socos; antes escorregava a cada volta e o "tai"
  vinha fora do golpe). O jeito do golpe é o mesmo de antes. Testado: 24 socos, os 24 no mesmo tick do punho.
- Um caso raro: se tu chegar de longe com ele JÁ no meio do esmagamento ou comendo, o teu jogo começa a contar dali e
  o punho/cabeça pode ficar fora do som até acabar aquele golpe. De perto desde o começo (o normal) fica certo.

Da v0.7.17 - a flexão de comer (medida quadro a quadro no Taste Testing perto da lava e no monte
do golem do Grox, réplica aprovada pelo LM em 02/11: "TA PERFEITO", com os braços retos "||"):
A) COMENDO O JOGADOR (pin_hold) E BICHO/ALDEÃO CAÍDO (feed_mob), e no banquete dos pedaços: o corpo inteiro é uma
   prancha deitada ("\" bem deitado, sem levantar a bunda) que GIRA NOS PÉS: na mordida o ombro desce quase o mesmo
   que a cabeça. Os braços ficam PARADOS e RETOS feito pilares "||" com a mão plantada; quem desce é o corpo entre
   eles - embaixo o topo do braço sobra acima das costas e a cabeça afunda no meio ("|-|").
B) RITMO: desce rápido, segura embaixo um tico, sobe devagar. Uma mordida a cada 0,35 s calmo; com fome/raiva
   (ferido, fase 2, irritado, apanhou agora) até ~0,25 s. O som e o dano da mordida vêm junto com a cabeça embaixo.
C) DISTÂNCIA: a prancha nova é mais comprida, então ele fica um pouco mais pra trás da vítima (1,9 bloco do jogador,
   1,8 do bicho) pra boca cair em cima dela - no jogador, a cara dele chega perto da tua câmera sem atravessar.
D) PRA VER: /data merge entity @e[type=froggydude:froggydude,limit=1] {DebugAnim:"pin_hold"} (o comando
   "/froggydude debug" que estava aqui não existe; corrigido na 0.7.19), ou deixa ele te pegar, ou mata um bicho perto dele.

Da v0.7.16 - "Froggy's in your world" (decidido pelo LM em 27/10, ver TAREFA.md):
A) LIGAR: Mods > Froggydude > Configurar > "Froggy's in your world" (ou /froggydude invasao ligar). Cada mundo
   sorteia escondido o dia em que ele chega: entre o dia 4 e o 10 (mundo que já passou do dia 10: em 1 a 3 dias).
B) A CHEGADA: no dia, uns minutos depois de amanhecer, aparece no chat "Jogo local hospedado na porta ..." (é
   mentira: nenhuma rede abre), 5 s depois "FroggyDude entrou no jogo" em amarelo e, uns 20 s depois (o tempo
   dele vir de longe), ele aparece fora da tua vista e caça direto, com a IA do config. Ele sabe onde tu está.
C) TE PEGOU: ele some uns 4 minutos e volta. O "zomba e vai embora" depois de 3 mortes no dia continua.
D) DRAGÃO MORTO: no chat "<FroggyDude> NAO! MERDA! Ah... Vá se ferrar" e "FroggyDude saiu do jogo" - acabou
   naquele mundo. (Testado no jogo: tudo isso saiu certo.)
E) PRA TESTAR SEM ESPERAR DIAS: /froggydude invasao (mostra o dia sorteado), /froggydude invasao agora (ele chega
   já), /froggydude invasao reiniciar (sorteia de novo).
AINDA NÃO: os sinais 1-2 dias antes (ribbit longe, passos, sangue, bicho comido), as falas no chat pelo lugar
onde tu está (o "EU QUERO SEU CORPO! Sniff sniff sniff..."), a transformação rara e menos língua. Vêm na próxima.

Da v0.7.15 - a IA (LM: "às vezes ele não sabe abrir uma porta (ficando preso) ou
simplesmente fica encarando o jogador, demorando agir" / "ou ele demora subir uma simples parede").
Medido no jogo, IA Real, antes x depois (segundos até chegar nela, contando de quando a porta fecha):
campo aberto com a brincadeira ativa 40+ (não atacou) x 2; campo aberto sem ela 14,5 x 4,5; porta de
madeira do lado dele: não entrou em 40 x 3; porta de ferro 11 x 4,5; portão de cerca 10 x 4.
A) "VIU, VAI" (escolha do LM, só na IA Real): saiu a brincadeira de 2-4 min antes de comer (o
   "tempero"), o "apavorar" (seguir de longe encarando e dançando), o barulho de longe antes da
   caçada, a espera parada no escuro e a espera na janela da casa. Ficou: encarar de longe no máximo
   uma vez por dia do jogo, só 2 s (a fala segue com ele já vindo), e o "I see you" só quando ele chega
   pelas COSTAS sem ser visto. A tocaia (esperar no lugar onde tu sempre volta) continua. O comando
   de teste "/froggydude estudo brincar" saiu junto.
B) PORTA NA HORA: porta, portão de cerca e alçapão fechados ele abre (ou arromba no tranco, como antes:
   4 em 10 caçando, quase sempre com raiva) sem parar - correndo reto atrás de ti também (antes só via
   porta seguindo caminho calculado e ficava empurrando). Porta e alçapão de FERRO: três socos e voa
   (~0,6 s). Tu escondida num buraco com alçapão: ele abre em cima e cai. Ele colado do lado de fora
   com tu logo atrás da porta: abre (antes ficava parado ali). Sem "arrombar" na config ou sem
   mobGriefing, ferro continua parede (ele come a parede com a língua). Teste: tranca a porta (de
   madeira e de ferro) e deixa ele te ver entrando.
C) PAREDE NA HORA: tu em cima de muro, pilar ou casa (com parede até o chão), ele sobe de quatro na
   hora - antes, às vezes, ia procurar de onde dar o pulo altíssimo ou fazia TORRE de blocos. Torre ele
   não faz mais (a ponte sobre buraco/lava ainda faz; sai quando ele aprender a nadar). Plataforma no
   ar sem parede até o chão: continua o pulo calculado. Teste: sobe num muro de 5 e num pilar.
D) De olho: ele ainda pode se irritar do nada e fazer a transformação da fase 2 (uns 8 s parado, num
   dos testes caiu no meio da volta na casa) - é a transformação "do nada quando irritado" que o LM
   pediu antes, não pausa nova. Se incomodar, dá pra encurtar ou deixar mais rara.

Da v0.7.14 - as animações que o LM achou estranhas:
A) AGACHAR (a dancinha, e na beira de bloco): o tronco ia pra TRÁS (o código usava o sinal ao
   contrário do GeckoLib) e as pernas afundavam 3,5 px no chão - parecia corcunda. Agora inclina
   pra FRENTE como o shift de jogador, cabeça reta, pés no chão. Teste: /froggydude dancar perto dele.
B) CORRENDO DE 4 NA PAREDE (Grox, RABIES 3:29-3:31): antes ele subia em pé, feito gente na escada.
   Agora é o MESMO galope do chão com a parede servindo de chão - patas na parede, costas pra fora,
   cabeça pra cima, e a empinada do galope descola o tronco da parede, como no vídeo. Na cadência do
   galope (antes a escalada ia 1,6x mais rápida). Teste: suba numa torre e deixe ele vir.
C) PARADO DE 4 CAÇANDO: era a "mesa" (cintura a 90 graus, braços e pernas retos). Agora fica agachado
   pronto pra disparar, na pose de onde o galope sai (pernas por baixo da barriga, mãos no chão na
   frente, olhando pra frente).

Da v0.7.13 - o sangue na skin:
A) SEM A CASCA (o "halo" que o LM viu): o sangue grudado na skin ia sempre na camada de fora (chapéu,
   jaqueta, mangas, calça), que fica meio pixel pra fora do corpo. Onde a skin não tem nada nessa camada,
   o sangue ficava boiando, uma casca meio transparente em volta da cabeça. Agora ele lê a skin (o PNG,
   nunca a placa de vídeo, que no celular é arriscado) e só põe o sangue na camada de fora onde ela tem
   pixel (cabelo, chapéu); no resto vai colado na pele. Vale no corpo normal, na mão em primeira pessoa e
   no corpo do BecomeLM. Skin que não dá pra ler: tudo na pele.

Da v0.7.12 - só pra quem usa o BecomeLM junto:
A) O SANGUE NA SKIN (LM: "o jogador fica limpo"): virado no FroggyDude pelo BecomeLM, o sangue que este
   mod gruda na skin não aparecia (a camada dele só desenhava no corpo de jogador normal). Agora tem uma
   porta (BloodStains.decalsFor) e o BecomeLM 0.2.1 desenha o mesmo sangue no corpo dele. Sem o BecomeLM
   nada muda. Atualiza os dois .jar juntos.

Da v0.7.11 - a fala do jumpscare:
A) A FALA INTEIRA (LM: "ele dá o jumpscare antes de terminar 'You can't hide from me'"): antes, virar
   pra trás no meio da fala já disparava o susto e cortava a frase. Agora ele espera o "...you can't hide
   from me!" acabar (sumido, nas tuas costas - virar não adianta) e pula 0,2 s depois do "me!".
   Medido na gravação: fala de 11,95 s a 18,63 s, clarão do susto em 18,85 s.
B) Pacote de voz 0.7.11: a fala do "I see you" já fica carregada na memória desde o começo do jogo
   (antes o celular carregava na hora de tocar e podia atrasar). Troca o pacote de voz pelo novo.

Da v0.7.10 - o escuro no jumpscare:
A) O EFEITO DO WARDEN (LM): quando ele some, a tela começa a escurecer em pulsos (a Escuridão do warden,
   sem ícone), fica escura durante o "I SEE YOU" e ele aparece no escuro em cima de ti; o escuro vai
   embora sozinho uns segundos depois, no meio da cutscene.
B) Virar a câmera não salva: enquanto ele está sumido, ele corre pras tuas costas toda vez que tu vira;
   quando a fala acaba, se tu já estiver virado pra ele, ele aparece na tua frente; se não, o jogo vira
   por ti. (Na v0.7.11 ele não aparece mais no meio da fala.)
   Testado (com som): some, escurece, a fala, o giro, ele no escuro, a cutscene, a luz volta.

Da v0.7.9 - o warden e largar a presa:
A) O WARDEN (LM: "o froggydude não tenta atacar o warden"): viu um warden a até 24 blocos (e não está
   no meio de uma caçada de gente), vai pra cima. O warden solta o boom antes dele chegar: ele voa longe,
   levanta e volta com o dobro da velocidade. Pega o warden, derruba e come vivo em rodadas: cada mordida
   tira 3,5% da vida do warden (o warden toma dano das mordidas, como tu pediu); no fim de cada rodada
   (2,5 s), se o warden ainda estiver forte, ele se solta e solta o boom à queima-roupa - lá vai o
   FroggyDude voando de novo. Fraco (35% ou menos): ele come o warden de vez e o corpo vira cacos (ciano).
   Testado: 500 -> 356 -> 212 -> comido, 3 rodadas, uns 50 s de briga.
B) LARGAR A PRESA (LM: "de vez em quando largar a presa e atacar quem está atacando ele - não tão raro,
   mas mediano - às vezes continua"): alguém bate nele no meio da refeição (bicho, os pedaços, o aldeão -
   até no meio de arrancar os braços) ou com gente presa embaixo dele: na primeira pancada, meio a meio,
   ou ele larga e vai pra cima de quem bateu, ou continua comendo com raiva (ribbit). Continuando, se
   apanhar mais de 25% da vida durante a refeição, larga de qualquer jeito. O aldeão largado antes de
   perder algum pedaço escapa vivo.
   Testado: golem batendo nele no banquete do aldeão - uma vez largou e comeu o golem, outra continuou
   comendo e pegou o golem depois.

Da v0.7.8 - o jumpscare te obriga a olhar:
A) LM: "o jogo deveria forçar o jogador a olhar pra trás e tomar o jumpscare". Agora, quando a fala acaba
   (ou tu vira sozinho), ele aparece EM PÉ colado nas tuas costas, de onde veio a voz, e o jogo vira a tua
   câmera à força num giro rápido (~0,3 s, com o clarão vermelho) até a cara dele, na altura do teu olho -
   mouse e controles travados. Aí ele se joga na câmera e vem a cutscene. Se tu já tinha virado, o giro só
   termina de alinhar.
   Testado: tu olhando pra frente, ele atrás: giro de 180 graus, a cara dele em pé, o pulo, a cutscene.

Da v0.7.7 - o jumpscare (ideia do LM):
A) BEM RARO: no máximo 1 a cada 3 dias do jogo por jogador (o primeiro vem em algum momento entre o 1º e
   o 3º dia de caçada). Acontece quando ele está te caçando e tu PERDE ELE DE VISTA (1,5 s sem ver).
B) A SEQUÊNCIA: ele SOME (invisível, sem passos, sem poeira) e vem pelas tuas costas. Silêncio. Atrás de
   ti, colado: "I SEE YOU! HIHIHI... you can't hide from me!" (pacote de voz; sem ele, um ribbit baixo).
   Quando tu vira pra ver de onde vem a voz - ou a fala acaba - já é tarde: ele aparece na tua cara e se
   joga em ti. Clarão vermelho, some o HUD, faixas pretas de cinema: ~5 s dele em cima de ti descendo os
   braços (o esmagamento). Depois sai de cima e a luta segue - tu começa perdendo, mas tem uns 3 s pra
   levantar e reagir (escolha do LM: "dá pra lutar").
C) PRA TESTAR SEM ESPERAR 3 DIAS: /froggydude susto (arma o jumpscare: na próxima vez que ele estiver te
   caçando, ele some...).
   Testado: ele a 20 blocos, some, a fala nas costas, aparece na cara, 5 s de cutscene, solta.

Da v0.7.6 - a boca:
A) "Ele fica abrindo a boca toda hora" (LM): a skin de boca aberta aparecia em toda fala, ribbit,
   pancada, mordida, mastigada, no grito e na fase 2 inteira. Agora (escolha do LM) só em três casos:
   a língua (o tiro, o chicote, a captura e o tiro na parede), o "vai usar a língua" logo antes, e
   arrancando um membro (o braço no combate e os braços/cabeça no golpe final, cravando e sacudindo).
   Falando, comendo, gritando e na fase 2: boca fechada.

Da v0.7.5 - a visão e o sorteio de longe:
A) VISÃO: do Alto pra cima (Alto, Extra, Máx, REAL) ele te enxerga até a tua distância de renderização
   (12 chunks = 192 blocos), não mais 48-72 blocos. Precisa estar à vista: árvore, morro e parede tapam.
   O jogo cortava a visão dos mobs em 128 blocos; a dele não corta mais. Mín e Médio continuam como eram
   (os níveis fáceis seguem fáceis).
B) O SORTEIO (escolha do LM): quando ele te vê de longe (mais de 32 blocos), sorteia meio a meio:
   - ATAQUE DIRETO: "Hey, humans!" e vem galopando, sem brincadeira antes.
   - O BARULHO SEM APARECER: calado (sem o "Hey, humans!"), chega por trás de ti sem ser visto e a uns 10
     blocos faz barulho: passos, ribbit, passos e a risadinha. Se tu virar e ver ele, ele some na hora.
     Depois fica sumido de 8 a 16 s e vem a caçada. Na REAL, esse sorteio substitui a brincadeira
     daquela caçada.
C) BICHO E ALDEÃO DE LONGE: ele também vê de longe, mas só vai atrás com fome (escolha do LM) - e só se
   não tiver nada perto. Testado: vaca a 100 blocos, ele foi lá, comeu e "want more".
   Testado: tu a 150 blocos de costas: chegou por trás, 4 barulhos, sumiu, voltou e te pegou ("I see you"
   na REAL). Tu a 150 blocos no ataque direto: correu os 150 blocos em ~17 s.
   No servidor dedicado vale a view-distance do servidor (o jogo não conta a de cada jogador).

Da v0.7.4 - o pulo altíssimo pra te pegar lá em cima (IA REAL):
A) O QUE O LM VIU: na árvore ele quebrou o bloco embaixo de ti com a língua, mas nem tentou pular. A
   conta do pulo calculado só rodava com 2 s preso, e nessa hora ele estava pendurado no tronco tentando
   escalar ("não está no chão": desistia por mais 2 s) - a língua, com 3 s, chegava antes.
B) AGORA: contigo lá em cima (2,5+ blocos acima dele, sem caminho andando), o pulo vem PRIMEIRO, em
   ~meio segundo. Se de onde ele está não passa (a copa no meio), ele vai pra um lugar de onde a conta
   passa e pula de lá; cai do teu lado lá em cima - ou em cima de ti, se não tem "do lado" (o topo da
   copa, pilar de 1 bloco) - e já começa o esmagamento ali. A língua no bloco e a torre de blocos viraram
   plano B (sem de onde pular, ou depois de 3 lugares tentados). Errou o pulo: tenta de novo em 15 s
   (antes, 2 minutos).
   Testado: tu na beirada da copa (5 blocos de altura): pulo de 3,3 blocos e esmagamento na copa; tu no
   topo da copa (7 blocos): pulo de 4,9 blocos, golpe final lá em cima.

Da v0.7.3 - tu em cima da árvore:
A) A CAUSA: na IA REAL, antes de comer ele passa 2 a 4 minutos "brincando" contigo (os sustos) e nesse
   tempo não ataca. Um dos sustos é chegar calado e rir no teu ouvido - contigo lá em cima da árvore ele
   nunca chega no ouvido e ficava até 20 s rodando embaixo, sumia, voltava... parecia não saber o que
   fazer (o teu print). Nos outros níveis e na caçada da REAL ele já se virava.
B) AGORA: subir onde ele não chega andando (árvore, pilar, telhado sem escada) conta como fugir, igual
   correr pra longe. Depois de ~8 s lá em cima ele encerra a brincadeira, te encara ("hora de comer") e
   parte pra caçada: arranca com a língua as folhas debaixo de ti, escala o tronco ou faz o pulo
   calculado. E enquanto tu tá lá em cima, o susto de rir no ouvido nem entra no sorteio.
   Testado: tu na beirada da copa de um carvalho (5 blocos de altura), com a brincadeira ativa: em ~8 s
   ele parte pra cima, derruba as folhas com a língua e te pega. No ALTO (padrão) e na caçada da REAL,
   também testado: língua nas folhas embaixo de ti.

Da v0.7.2 - o bug do "corre parado":
A) A CAUSA: o Minecraft congela os mobs que ficam fora da "distância de simulação" do jogador (no celular
   ela é curta). Ele parava no meio da corrida e o teu jogo continuava mostrando a última animação dele,
   correndo - por isso "corre parado no mesmo lugar" (e as partículas da poção paradas no teu vídeo).
   Agora o pedaço do mapa em volta dele (3x3 chunks) continua rodando enquanto tiver jogador na dimensão
   dele: longe de ti ele segue caçando, farejando, indo atrás. Testado: tu a 165 blocos, antes ele
   congelava; agora continua andando.
B) O FARO EM LOOP: quando o teu rastro some do nada (tp, pérola, portal), ele chegava no fim do rastro,
   varria, achava que tinha "cheiro novo" (o teu, lá longe), voltava pro fim do rastro velho... e ficava
   ciscando no mesmo ponto. Agora só cheiro novo PERTO dele faz ele voltar pro rastro; senão varre em
   volta (anéis de 6 e 11 blocos) e desiste depois de ~30 s.

Da v0.7.1 - os cacos:
A) CACOS TORTOS: o corpo não quebra mais em 3-8 blocos inteiros. Ele estilhaça em ~60 cacos tortos
   (aldeão 60, porco 61), cortados por planos aleatórios igual ao Physics Mod: por fora a skin/roupa/
   armadura de verdade, por dentro (a face do corte) a própria skin esticada e mais escura - por isso cada
   caco tem cara de pedaço de carne, não de bloco. Quem não sangra (esqueleto, golem, slime...) vira caco
   sem sangue. Config do cliente: pedacos.cacos (60, de 6 a 150) e pedacos.maximo (300 no mundo todo).
B) CHUTÁVEIS: passou por cima, empurra. Tu, ele, um mob - quem passar andando pelo monte chuta os cacos
   pra frente com um pulinho rasteiro e um "squish"; correndo/galopando espalha mais (com limite, pra não
   virar projétil). Parado em cima não mexe nada. Ele deitado comendo continua fazendo os cacos pularem a
   cada mordida.
C) PESO: os cacos dormem quando param (não gastam física), e cada caco desenha a metade dos vértices de
   antes. No PC de teste, 60 cacos = ~0,4 ms por tick depois que assentam. Se o celular engasgar, baixa
   pedacos.cacos pra 30.

Da v0.7.0 - o corpo despedaçado e o banquete:
POR QUE NÃO O PHYSICS MOD: o motor dele é o PhysX da NVIDIA, que vem compilado só pra PC (Windows,
   Linux x86, Mac). No celular (Linux ARM) ele tenta carregar a biblioteca do PC, dá erro e o jogo fecha -
   não tem plano B no código dele, e a licença (All rights reserved) não deixa mexer no jar. Então a
   física foi feita aqui dentro, em Java puro: roda no celular.
A) DESPEDAÇADO: quem o FroggyDude mata (jogador, aldeão, bicho, monstro) se desmonta nos cubos do próprio
   modelo - cabeça, tronco, braços, pernas, a aba do chapéu, com a skin, a roupa e a armadura - que caem,
   quicam, tombam, rolam e se amontoam de verdade (colidem com os blocos e uns com os outros), tingidos de
   sangue, pingando e deixando poça onde param. O que ele já arrancou (braço, cabeça) não aparece no monte.
   Ficam 90 s e afundam no chão (config do cliente: pedacos.segundos e pedacos.maximo). Gore Desligado =
   morte normal, sem pedaços. Testado: aldeão em 8 pedaços, porco em 6, o jogador de armadura em 3 (sem
   os braços e a cabeça, que ele comeu no golpe final).
B) O BANQUETE: depois de matar, ele deita em cima dos pedaços em "flexão" e fica "comendo" sem engolir nada
   (o vídeo do Grox e o "WHAT HAPPENED TO ME???" 2:50) por 3 a 7 s; a cada mordida os pedaços embaixo dele
   pulam e espirra sangue. O ritmo muda com a raiva (fase 2, boom do warden, irritado, apanhou agora) e
   a fome (ferido, barriga vazia): de 0,8x (cheio, calmo) a 1,4x (furioso e faminto). Só no fim vem o
   "that was so delicious". Se alguém bater nele, larga e revida.
C) O SOM: com o pacote de voz NOVO (FroggyDude-Voz.zip desta versão), o nhum nhum NHOM com o sangue
   escorrendo, tirado do vídeo que tu mandou, em loop perfeito (emenda no vale entre duas mordidas) e
   acelerado/desacelerado junto com o ritmo. Sem o pacote: mastigada + molhado do sangue a cada mordida.
D) Bicho: agora ele come 2,5 s com o bicho vivo e aí o bicho morre e se desmonta - o resto do tempo é em
   cima dos pedaços.

Da v0.6.4 - a transformação do nada:
A) IRRITADO DO NADA: na hora que ele decide partir pra cima de ti (o bote, a mordida, a língua...),
   às vezes, mesmo com a vida cheia, em vez do ataque vem a raiva: 5 ribbits cada vez mais altos,
   mais graves e mais colados (~2,4 s), ele vem chegando sem atacar, para na tua frente e se
   transforma - a fase 2 inteira (contorção, grito, 30 s feroz). Só contra jogador, nunca no meio
   do susto da IA Real (aí é medo, não ataque). Se ele estiver falando, a raiva espera a fala acabar.
   Testado: com a vida 250/250 ele irritou a 19,7 blocos, chegou ribbitando, contorceu, gritou e veio.
B) QUANTO: config "irritado_chance" (padrão 25%): sorteada no 1º ataque contra ti e depois no máximo
   a cada 30 s. Depois de uma transformação, só de novo em 60-90 s (como antes). 0 = só com a vida
   baixa, como era.
C) PRA VER NA HORA: /froggydude irritar (com ele já partindo pra cima de ti).

Da v0.6.3 - a velocidade:
A) LEVEMENTE MAIS RÁPIDO QUE TU: perseguindo, ele mede a tua velocidade (média de ~1 s, só no chão,
   sem contar pérola/teleporte) e corre ~25% mais que ela. Parado ou andando conta como quem corre
   pulando (~7 b/s): ele vem a ~9 b/s. Antes era um galope fixo de 15 b/s, quase 3x o teu.
B) TRANSFORMADO (fase 2): ~50% mais que tu - vem correndo e vai chegando rápido.
C) SE TU FICA MAIS RÁPIDO, ELE TAMBÉM: poção de velocidade, cavalo, elytra baixo - em ~1 s ele sobe
   junto, até o teto de 20 b/s. Se tu para de correr, ele desacelera em ~1 s.
   Medido no servidor com um porco andando reto em velocidade fixa (IA Real):
     porco parado       -> ele 0,445 b/t (8,9 b/s)
     porco 0,40 b/t (8)  -> ele 0,502 (+25%)      transformado -> 0,602 (+50%)
     porco 0,60 b/t (12) -> ele 0,753 (+25%)
     porco 0,90 b/t (18) -> ele 1,004 (o teto, 20 b/s)
   Nos níveis abaixo do Máx/Real a folga encolhe junto (Alto ~23%, Mín ~19%).
   O galope fora da perseguição (seguindo rastro, indo pra vila, se escondendo) continua o do config
   (caca_blocos_por_segundo, 15).

Da v0.6.2:
A) MAIS RESISTENTE: vida 150 -> 250 (125 corações), armadura 6 -> 10 e um pouco de dureza de armadura.
   Quem já tinha ele no mundo ganha a vida nova quando o mundo carrega (na mesma proporção).
   A fuga pra se curar e a fase 2 continuam nas mesmas porcentagens de vida.
B) O BOOM DO WARDEN JOGA ELE LONGE (com animação): voa uns 10 blocos pra trás, arqueado, se
   debatendo de braços e pernas abertos, cai de costas, ergue a cabeça olhando o warden, senta, volta
   pro agachado de sapo e aí vai com raiva, no dobro da velocidade, e come o warden vivo. Testado:
   o boom acertou, ele voou pra fora da tela e voltou pra comer o warden.

Da v0.6.1:
O que testar na v0.6.1 - SÓ o bug da skin (uma coisa por vez):
A) SKIN SUMINDO NO CELULAR (MobileGlues, Zalith Launcher 2): com sangue grudado na skin, o teu corpo
   sumia no F5 e na prévia do inventário, e a mão em primeira pessoa ficava preta. A 0.5.1 não resolveu.
   A culpa era a textura de sangue GERADA na hora (DynamicTexture) desenhada por cima do corpo: no
   MobileGlues ela apagava tudo. As poças de sangue no chão, que usam textura fixa, sempre funcionaram aí.
   Agora o sangue grudado não usa textura gerada: cada pingo é um quadradinho colado na camada de fora
   da skin (já na pose da animação), com uma textura branca fixa pintada pela cor do vértice, do mesmo
   jeito das poças. No PC: corpo aparece no F5, no inventário e na mão, com o sangue escorrendo igual.
   Confere aí: arranca o braço (ou deixa ele te sujar), F5, inventário e a mão vazia.

Da v0.6.0:
O que testar na v0.6.0. B a E são da IA Real (Mods > Froggydude > Configurar > IA: Real, ou
`/froggydude ia real`); o A vale em todos os níveis.
A) ESMAGAMENTO DE JOELHOS (vs AJTHEBOLD 2:06, debaixo d'água): o modelo ganhou JOELHO (a perna virou coxa
   + canela, sem mexer na skin: a canela usa as mesmas 6 fileiras de baixo da perna). No esmagamento ele cai
   de joelhos do teu lado, canelas deitadas pra trás, tronco quase reto, ergue os punhos acima da cabeça e
   desce. Tu fica a 1,1 bloco dele (antes 1,5): os punhos param a ~0,4 bloco do teu olho e a cabeça dele
   fica alta, longe da câmera. As outras animações não mudaram (a canela fica reta nelas).
B) ESTUDO DA PRESA: ele aprende a tua rotina - onde tu guarda as coisas (baú), dorme (cama), trabalha
   (bancada) e minera - e de quanto em quanto tempo tu volta pra cada lugar. Mede o teu medo pelo jeito que
   tu mexe a câmera (girando mais que o normal, olhando pra trás de repente, olhando pro teto).
   1. TEMPERO: uma vez por dia, antes de comer, brinca contigo uns 2-4 min: aparece de longe e some, chega
      calado e ri no teu ouvido, aparece na janela, faz barulho sem aparecer, come um bicho na tua frente.
      Cada susto ele mede (ficou paranoico? saiu correndo?) e repete o que funciona CONTIGO. Quando o medo
      chega no ponto: "I can smell the fear in you! Time to eat!" e aí é caçada. Bateu nele ou fugiu pra
      longe: acaba na hora.
   2. TOCAIA: longe de ti, ele vai pro lugar que tu está pra voltar e espera lá dentro - grudado no CANTO
      DO TETO (cômodo de 3+ de altura) ou parado no breu (caverna, mina).
C) O BOTE DO CANTO DO TETO (o teu pedido): de tocaia no teto, quando tu chega (ou abre o baú de costas),
   ele se solta, rola de barriga pra baixo no ar e mergulha em ti. Metade das vezes só EMPURRA: tu voa de
   costas, tonto e lento, e ele já sai correndo atrás. Na outra cai MONTADO e devora.
D) PORTA (o teu pedido): porta de madeira no caminho, caçando de cara limpa ele às vezes ARROMBA no tranco
   (4 em 10; com raiva, fase 2 ou o warden que jogou ele longe, quase sempre) - a porta voa em pedaços e
   quem está dentro ouve. De mansinho (calado, de tocaia) sempre abre quietinho. Precisa do mobGriefing.
E) MASSACRE DA VILA (o teu pedido): tu mora numa vila (a tua cama ou baú com 3+ aldeões em volta) e foi
   minerar (longe da vila, ou lá embaixo sem céu em cima)? Ele vai até lá e come os aldeões um por um, casa
   por casa (arromba a porta de mais da metade). Tu voltou e apareceu perto: ele larga a vila e vem atrás de
   ti. No máximo um massacre por dia do jogo. OS PEDAÇOS dos aldeões espalhados pelas casas dependem da
   física dos pedaços (o Physics Mod que tu mandou) - isso fica pra depois do teu veredito, como tu pediu.
F) Comandos de teste (`/froggydude estudo`): mostra o que ele sabe da tua rotina e o teu medo;
   `lugar bau|cama|bancada|mina` marca onde tu está; `tocaia` manda ele te esperar agora; `brincar <s>`
   começa o tempero (0 = sem brincadeira); `massacre` manda ele já pra tua vila.

Da v0.5.1:
Os bugs que tu achou na 0.4.8:
A) GOLEM: golem de ferro que vem brigar com ele vira comida, igual aos outros bichos. Ele não troca
   soco: dá o bote, prende no chão e come (antes ele brigava do jeito que briga com gente e morria).
   Vale pra qualquer bicho que venha pra cima dele (lobo, urso, abelha...), menos chefe e creeper.
B) WARDEN (em qualquer nível de IA): o warden sente ele chegando e muda o jeito de brigar - em vez
   das mãos, usa o BOOM pra jogar ele longe. Ele voa, levanta com raiva, corre o dobro e come o
   warden vivo de primeira (Grox, cidade antiga). Testado: um boom, ele voou, e comeu o warden.
C) PAREDE: ele não sobe mais parede feito aranha quando tem caminho andando. Antes qualquer
   encostada numa parede virava escalada - no teste, tu no 2º andar de uma torre com porta e escada
   por dentro, ele chegava na porta, raspava na parede do lado e subia por fora até o telhado, e
   ficava lá em cima. Agora ele entra pela porta e sobe a escada. Sobe parede só quando não tem
   caminho (torre, pilar, muro). E se estiver escalando sem ganhar altura (teto, beiral), larga.
D) SKIN SUMINDO (o teu vídeo das 23:22, no celular): depois do "banho de sangue" o teu corpo sumia
   (3ª pessoa e a prévia do inventário pretas) e voltava "do nada" - quando a chuva lavava o sangue.
   A culpa era a camada de sangue por cima da skin: ela é o modelo de novo, quase todo
   transparente, e no renderizador do celular o pixel transparente tapava o corpo de baixo.
   Agora ela só pinta a cor (não tapa nada), e a textura do sangue é criada e enviada fora do
   desenho. No PC eu não consigo reproduzir o sumiço (aqui sempre apareceu), então isso aqui é
   a correção mais provável - confere aí no teu: braço arrancado sangrando, F5, e o inventário.

Da v0.5.0:
A) IA REAL: Mods > Froggydude > Configurar > IA: Real (vermelho), ou `/froggydude ia real`. É a
   esperteza do Máx com o jeito do FroggyDude dos vídeos (VS Every Opponent, 10v1, How many days,
   Manhunt do Grox). O que ele faz:
   1. Sabe o que está na TUA TELA (o teu cliente conta pro servidor 4 vezes por segundo: se ele
      aparece na imagem, sem bloco no meio, e se tu está de tela aberta, comendo ou minerando).
   2. Chegando sem ser visto, sorteia como chegar e aprende contigo o que dá certo: o "I see
      you!... you can't hide from me!" e o bote de lado que esmaga (caverna do Grox); de mansinho
      e calado pelas costas; parado no breu esperando tu chegar perto; ou direto. Se tu virar e
      ver ele, ele parte pra cima na hora. No `-dev` o chat mostra o que ele escolheu.
   3. Às vezes, no começo, te encara de longe ("I can smell the fear in you! Time to eat!") e vem.
   4. Tu fugindo: corre atrás e dá o bote colado, sem pulo de longe. FASE 2: só corre e te derruba
      na trombada (nada de pulo, como tu viu no vídeo).
   5. Trancado em casa: ele come o que tem lá fora (aldeão, golem, bicho), aparece na janela rindo
      e olhando, e arromba quando tu abre bau/inventário ou depois de uns segundos.
   6. Lava: só atravessa quando não tem outro caminho, andando por cima e sem queimar.
   7. Pulo altíssimo: só quando não tem jeito nenhum de chegar (plataforma no ar, outro lado da
      lava), com a conta da física pra cair do teu lado. No máximo um a cada 2 minutos.
   8. Apanhando com a vida baixa: "Oh my god, I gotta get out of there now!", some da tua vista,
      "I'm very low on health, I need food and a plan", come, "Back to full health!" e volta com
      "Time for the plan!" (o plano diz se ele vai esmagar ou devorar).
   9. Faro: "I can smell him! He's nearby!".
B) Pacote de voz NOVO (0.5.0): 9 falas novas, do Grox e do VS Every Opponent ("I see you", "I can
   smell him", "I can smell the fear in you", "I gotta get out of there", "I'm very low on health",
   "Back to full health", e os dois "Time for the plan").
C) SAIU a cena de depois no Extremo (ele comendo e brincando com o teu corpo). O golpe final
   continua igual: braço, braço e cabeça. Tu morre quando ele engole a cabeça.
D) CONSERTADO: o jogador ficava invisível ao morrer/renascer, e renascia com sangue na skin (o jato
   do toco continuava no corpo novo, porque o jogador renasce com o mesmo número de entidade). Agora
   renasce limpo: sem sangue na skin, na tela, e fora da cutscene.
E) A fase 2 "uma vez" agora fica salva no mundo (saindo e voltando ele não se transforma de novo
   só pela vida baixa).
F) CONSERTADO (achado nos testes): com lava entre vocês ele entrava nela andando reto. Eram duas
   coisas: o "vai reto" do fim do caminho (que é pra subir parede) e um caminho "com lava" que ficava
   guardado depois que ele desistia de atravessar. Agora ele para na beira de lava, fogo e magma, e
   quando atravessa (IA Real, sem outro jeito) anda POR CIMA da lava, sem afundar. Testado: lava de
   12 blocos entre vocês - de céu aberto ele passa no pulo calculado; com teto baixo, faz ponte.
G) CONSERTADO: o pulo calculado não saía. Tu numa plataforma alta, ele: (1) largava o alvo depois
   de 3 s sem te ver lá debaixo; (2) conferia "tem caminho?" olhando o caminho errado (o do ponto
   pra onde estava andando, não até ti); (3) procurava um ponto de onde te VER, mas de perto a borda
   da plataforma tapa a vista e de longe (14+ blocos) o pulo não alcança (o ar freia). Agora ele sabe
   onde tu está lá em cima, procura um ponto de onde a CONTA do pulo passa (5 a 8 blocos), vai até
   lá e pula. Testado: plataforma 9 blocos acima, ele pulou de 3,6 blocos e caiu do teu lado.
H) Fugindo pra se curar, ele corre pra onde tem bicho pra comer (antes podia se esconder longe de
   tudo e ficar esperando a cura que não vinha).

Da v0.4.9:
A) Fase 2 com o pacote de voz NOVO: o grito inteiro do vídeo do Grox (5:20-5:34), 13,6 s,
   com as falas do Grox e os dois tiros tirados (os buracos foram tapados com o próprio
   grito, então a duração é a do vídeo). O grito agora vai junto com ele (antes ficava no
   lugar onde ele começou a gritar e sumia quando ele corria pra longe).
B) Esmagamento com o pacote: o som de cada soco é o da caverna do vídeo do Grox (2:02-2:08,
   23 socos, um a cada 0,25 s), limpo: alinhei os 23 e tirei a média, que apaga a voz e a
   música por baixo e deixa só a pancada.

Da v0.4.8:
A) Fase 2 com o pacote de voz NOVO: o grito agora segue como no vídeo do Grox, uns 9 s.
   Começa com o "AAAAAAHHH!!!" parado, entra a continuação quando ele dispara, e ele
   continua gritando enquanto corre atrás de ti (no vídeo o Grox atira e não adianta).
   Tirei do clipe as duas falas do Grox que ficavam no meio ("AHH! AHH! Leave me
   alone!" e "He's bulletproof now!"): são três pedaços do mesmo grito emendados.
   Atenção: o clipe da 0.4.7 ainda tinha o "AHH! AHH!" do Grox no finalzinho.
B) Enquanto ele grita, nenhuma fala entra por cima (nem o "give me your body" quando
   derruba, que antes cortava tudo), e o esmagamento soca sem o "tai!". Da contorção
   até o grito ele fica calado (antes podia sair um "I'm hungry" no silêncio). Se a
   cutscene final começar no meio do grito, o grito para e entra o áudio da zebra.

Da v0.4.7:
A) Fase 2 (`/froggydude fase2`) com o pacote de voz NOVO, nos tempos do vídeo do Grox
   ("Manhunt but I have RABIES", depois dos blazes, 5:15-5:25): o gemido da contorção,
   1 s de silêncio, e o grito "AAAAAAHHH!!!" ainda parado e torto (4,5 s depois do
   começo do gemido), que vai morrendo por 3,7 s; a continuação, alta, entra quando ele
   dispara (8,2 s). O grito é o do vídeo, cortado antes da fala do Grox; o "ah! ah! ah!"
   picotado de antes saiu do pacote. A contorção agora dura sempre 8,25 s (antes eram
   5-7 s sorteados) e, com o pacote, não tem grunhido no silêncio.

Da v0.4.6:
A) Fase 2 (`/froggydude fase2`) com o pacote de voz NOVO: a transformação toca o som
   original dele se contorcendo (3,4 s de gemido gutural com os ossos estalando, o mesmo
   som no short da fase 2, na versão longa e no TikTok "I'm the horror mod"). Ele entra
   quando a dobra rápida aparece (8 ticks depois do começo, a animação começa devagar).
   Os estalos de "bloco de osso" e os gemidos que o mod tocava por cima ficam mudos com
   o pacote (eventos próprios, froggydude.contort_crack/contort_grunt); sem o pacote,
   fica como era. O clipe que saiu do pacote na 0.4.3 era esse mesmo som, só que
   cortado (2,4 s), de qualidade pior e embolado com os estalos do mod; a transcrição
   automática tinha "ouvido" uma frase no gemido.

Da v0.4.5:
A) Cutscene (`/froggydude golpefinal`) refeita quadro a quadro em cima do "Eating a
   Zebra" (60 fps, em câmera lenta). O braço arrancado fica ATRAVESSADO na boca, de um
   lado ao outro do rosto (cachorro com osso, igual a perna da zebra), e não mais
   espetado pra frente. Ele come cada braço em duas engolidas: joga a cabeça pra trás,
   com a boca pro céu, dá um tranco lá em cima e o braço encurta; volta a cabeça pra
   frente e repete, até sumir (o esquerdo some em 3,2 s, o direito em 6 s). Depois do
   direito fica uns 2 s parado, em pé, boca fechada, como no vídeo.
B) A cabeça: morde, arranca, close quase parado, chicoteia rápido e então engole em
   duas vezes (pra trás, uma chicotada pro lado, pra trás de novo); ela fica PRESA na
   boca (antes era empurrada pra fora e flutuava solta em cima dele) e DIMINUI de
   verdade até sumir (antes encolhia só no comprimento, que aponta pra câmera
   do close, então parecia do mesmo tamanho). O escuro do fim só vem depois que ela
   desce.
C) O corpo dele andava uns 5 ticks atrasado em relação ao áudio, à câmera e ao pedaço
   na boca (o GeckoLib só começa a contar a animação depois da transição e de o estado
   chegar no cliente). Agora a animação da cutscene anda no mesmo relógio da tabela:
   mordida, arrancada, engolida e som caem juntos.
D) Vídeo lado a lado (zebra x mod, com o áudio original) e o mesmo em câmera lenta,
   pra comparar.

Da v0.4.4:
A) Cutscene (`/froggydude golpefinal`): o braço fica FIRME nos dentes (antes
   balançava solto, como se tivesse quebrado). Arrancou: meio segundo sacudindo,
   depois uma mastigada a cada 0,25 s (boca abre e fecha, a cabeça morde e puxa,
   som pesado com osso estalando uma sim, outra não), e o braço vai entrando na
   boca até sumir; ele engole ("glup") e só então vai pro outro. A cabeça também
   desce goela abaixo no fim.
B) Com o pacote de voz novo: a cutscene inteira toca o áudio dele comendo a zebra,
   tirado do próprio "Eating a Zebra" (a cutscene foi feita em cima desse vídeo, então
   cada mordida, arrancada e troca de câmera cai no lugar; o áudio entra 0,2 s depois
   do começo, que é onde o vídeo começa). Enquanto toca, os sons de cada golpe e o
   gemido da vítima ficam mudos pra não embolar. Sem o pacote, fica como antes.
C) Ele come o teu corpo (Extremo) em FLEXÃO de novo, deitado por cima, e emenda uma
   rodada na outra: a "mesa de quatro" da tua print era ele parado de quatro entre
   uma rodada e outra (a pose de "parado no meio da caçada").
D) Ferido, ele se cura comendo: abaixo de 50% de vida vai matando e comendo o que
   tiver por perto (procura mais longe) até voltar a 90%; cada mordida da flexão
   cura um tico. Antes: só abaixo de 30%, e uma refeição já tirava ele dali.
E) Ribbit = raiva (a lore): à toa ele quase não faz barulho (só o resmungo e a
   risada, bem de vez em quando); o ribbit sai quando ele apanha, quando tu foge
   dele, quando não consegue chegar em ti, quando tu escapa, e direto na fase 2.

Da v0.4.3:
A) IA em 5 níveis: Mods > Froggydude > Configurar > "IA do FroggyDude" (ou
   `/froggydude ia <min|medio|alto|extra|max>`; sem nada, mostra o atual).
   Alto = o de sempre. Mín: vê de perto, reage devagar, não prevê, não cerca,
   não põe bloco, não arromba, não sabota, chuta a tática. Médio: meio termo.
   Extra: enxerga/fareja 25% mais longe, reage 20% mais rápido, corta caminho
   até de quem vai pulando, vem em ZIGUEZAGUE quando tu mira arco/besta/tridente
   nele e DÁ A VOLTA no teu escudo. Máx: tudo isso mais forte (alcance 1,5x,
   reação 0,6x), quase não arrisca o que já falhou contra ti e não larga a pista.
   Velocidade e dano mudam pouco (0,85x no Mín, 1,1x/1,2x no Máx). Só um jogador
   por enquanto (a tela muda o config do mundo).
B) Pacote de voz novo (FroggyDude-Voz.zip): fora as falas do FroggyDoom (o
   "digest you", "you are mine", "bite your balls" e o "God damn it, I love
   pain" eram do vídeo "My Next Opponent Is... Me", outro personagem), o
   "last thing you see" que tinha sido cortado errado ("Listen."), os gritos de
   OUTRAS pessoas (vítima gritando "STOP", "WHAT THE H-", "I'll do it", "BRO",
   "Yes", "Bye") e as sobras do anti-trapaça. O "get back here" sem o "d-d-d-d"
   que parecia áudio travando. Ribbits com mais peso no som ambiente.
C) Contorção: o som era uma FALA ("This is what we want to do!") tocada no
   começo da dobra. Agora são estalos de osso nos trancos da animação (os ticks
   em que a pose anda mais rápido na rotoscopia) e um grunhido curto no 1º
   tranco e quando o ombro sobe. O grito continua no fim (ROAR).
D) Depois da cutscene (Extremo): ele não vira mais um boneco vinho sem cara (a
   skin "acabou de comer" no último estágio cobria TUDO de sangue escuro; agora
   é sangue no peito/mãos com a cara, a coroa e o terno aparecendo) e come o teu
   corpo DE PÉ, curvado, mergulhando a cabeça (o "Eating a Zebra"), em vez da
   flexão do lado do corpo - que de longe virava uma mesa de quatro pés.
E) Sangue na tela: no máximo 14 respingos (eram 28), menores, mais transparentes,
   escorridos mais curtos, nas bordas (o meio fica livre) e somem mais rápido.
F) Aldeões apavorados: quem vê ele (ou está a 10 blocos) entra em pânico, solta
   o "hmm!" e foge CORRENDO pra longe (mais rápido que o pânico de zumbi); com
   ele a 16 blocos ou menos eles tremem, mais forte quanto mais perto.
G) Sempre com fome: 15 s depois de comer um bicho (30 s se for aldeão ou gente),
   sem ninguém na mira, qualquer bicho por perto vira comida (vaca, porco,
   ovelha, golem, o cachorro de alguém) - no teste ele limpou 2 vacas, 1 porco,
   1 ovelha e 1 aldeão em ~1 min. À toa e de barriga vazia ele reclama: "I'm
   hungry", "I'm very hungry", "I want your flesh", "I want more". Ribbit a cada
   ~5 s em média (eram ~8 s), sem falar por cima de uma fala.

Da v0.4.2:
A) Fase 2 (`/froggydude fase2`): a contorção agora é ROTOSCOPIA do teu vídeo
   (60 fps, 89,28-91,75 s). Cada pose foi ajustada contra o quadro do vídeo pela
   cor de cada pixel (cara, coroa e lágrima pesam mais que o terno), com o
   esqueleto conferido contra prints do jogo de verdade tirados com a mesma
   câmera. 2,95 s. A v0.4.1 errava a cabeça (virava pra trás e mostrava o
   cocuruto) porque o ajuste antigo achava a cara e o topo da cabeça "o mesmo verde".
B) Jeito de jogador (a IA melhorada):
   - Sem caminho até ti (fosso de lava, buraco, tu numa plataforma no ar que ele
     não escala nem come), ele PÕE BLOCO: torre embaixo dele (olha pro pé, pula
     e põe o bloco onde estava) ou ponte agachado (olha pro lugar, põe, anda).
     Pedregulho, até 64 por vez. Respeita mobGriefing.
   - A dancinha: agacha e levanta rápido (shift spam), pulando ou socando o ar.
     Às vezes quando ele está "só olhando" de longe. `/froggydude dancar` testa.
   - Matou o mesmo jogador 3 vezes num dia: da próxima vez ele chega andando,
     ri, dança na tua frente, fala "kkkkkkk muito ruim" e "Não mexe comigo" no
     chat e vai embora. Um dia de trégua - se tu bater nele, acabou a trégua.
     `/froggydude zombar` testa.
   - Andando à toa (e no "só olhando"), uns pulos sem motivo, como gente.

Da v0.4.1 (do 7 em diante é o que mudou depois da v0.4.0):
1) Primeira vez que o jogo abre: a tela de aviso escolhe o gore (Desligado,
   Leve, Médio, Pesado, Extremo); o Extremo tem tela própria ("Atenção ⚠").
   Depois muda em Mods > Froggydude > Configurar.
2) Bate num porco com espada: sangra (chão, a tua skin, a tela). Esqueleto,
   slime e golem não sangram; creeper verde, enderman roxo, zumbi podre.
3) O golpe dele que te mataria vira a cutscene: tu cai de costas e ele arranca
   o braço esquerdo, o direito e a cabeça (câmera de cinema, igual à zebra).
   `/froggydude golpefinal` testa na hora (em sobrevivência).
4) Extremo: o sangue jorra em jato; o teu corpo fica e ele come, joga pro alto
   e sacode na boca - tu vê isso antes da tela de morte.
5) A língua é uma fatia chata rosa (boca aberta e braços em V antes).
6) Pulo do céu: braços em V 0,3 s, agacha num piscar e sai como foguete.
7) Ele come um golem de ferro: a boca fica esbranquiçada (cada bicho mancha a
   boca com a cor do sangue dele, e some em ~2 min).
8) Sangue na tua skin escorre e seca; cada gota mancha onde bateu.
9) Comer = "flexão" (vídeos "Taste testing Minecraft mobs" e "never kill my
   dog"): o bicho cai de lado e ele deita de bruços por cima, mãos plantadas,
   e a cabeça desce mordendo a cada 0,3 s (desce rápido, sobe devagar). Igual
   quando te derruba e te come vivo, e no teu corpo no Extremo. Golem/esqueleto
   soltam lasca da cor deles, não sangue.
10) Correndo de 4 levanta poeira clara nos pés a cada passada.
    O jorro do Extremo não é mais a "cobra" (fita ligando as gotas, que virava
    zigue-zague com o braço sacudindo): agora é uma coluna de cubinhos de
    sangue, igual ao ombro da zebra no vídeo. Ainda faz poça onde cai e suja
    a skin de quem acerta.
11) Cutscene: a câmera ficou mais longe nos planos de corpo inteiro (no vídeo
   ele ocupa metade da tela) e o close é na frente-direita dele, com a tua
   cabeça saindo da boca pro lado (não tampa mais a cara dele).
12) Contorção da fase 2 refeita quadro a quadro com o teu vídeo em 60 fps
   (89,2-91,6 s): dobra até quase deitar com o topo da cabeça pra frente
   (losango da coroa), desce pro lado direito dele, sobe com a cabeça ainda
   pendurada, levanta tombada com o braço direito pra fora, e a cabeça vai
   caindo PRA TRÁS até quebrar e deitar na frente do ombro esquerdo, enquanto
   os ombros encolhem (o esquerdo primeiro, depois o direito sobe e fica
   deslocado). 2,5 s. A boca fica fechada (cara de choro) até o grito.
13) Flexão com a cabeça reta (alinhada com o corpo).
14) Aldeão é a comida favorita: bote, flexão, e arranca os braços (juntos)
   e a cabeça, com o gore (bebê não).
15) A tela só começa a ficar vermelha com 1 coração.
16) Vitória-régia (fim do teu vídeo, 95,6-98,9 s): atravessando água com
   folha no rumo de quem ele caça, ele não nada - vai de folha em folha num
   salto de sapo rasante (deitado no ar, braços pra frente), pousa em pé com
   uma nuvem bege e já sai no próximo, um salto a cada 0,3 s (até 5,5 blocos).
   O último salto é pra margem. Sem folha, nada como antes.

Da v0.3.7 - o faro: esconde-te numa casa sem ele ver (ele fareja o rastro e
arromba); foge e dobra a esquina (ele segue o cheiro); na água o rastro some.

Da v0.3.6:
1) A cabeça não gira mais sozinha (andando, parado, caçando).
2) Língua: meio coração. Esmagamento: 24 socos com "tai!" em cada um, mais
   fraco por soco e mais longo (6,6 s).
3) Fase 2: contorção com o som original (ossos + gemido) e o grito ao levantar.
   Bate nele enquanto contorce: ele não sai do lugar nem gira.
5) Tranca-te numa casa: ele derruba a parede a tiros de língua (vidro e terra
   num tiro, tábua em dois). Em cima do teu telhado, come o telhado.
6) `/froggydude manhunt speedrun`: faz um portal do Nether e te afasta dele -
   ele vai lá e come a obsidiana; aldeões perto de ti viram comida.
7) Lava, fogo, explosão, cacto: onde ele se machucou, ele desvia depois.

## O que tem no pacote
Código (src/main/java/com/froggydude):
- entity/FroggydudeEntity.java - entidade (agora implementa GeoEntity)
- entity/FroggyState.java - estados e duração de cada um
- entity/PinTracker.java - jogador derrubado e preso (lado do servidor)
- entity/PacedAnimationController.java - controlador do GeckoLib que aceita
  velocidade mudando o tempo todo (o galope acelera e freia liso) e um relógio de
  fora (a cutscene anda no tick da tabela, junto com o áudio)
- player/ArmLoss.java - braço arrancado: vida máxima, mão secundária, sangramento
- entity/ai/ - FroggyCombatGoal (persegue aos saltos, escolhe o ataque,
  monta na vítima), FroggyFeedGoal (devora mobs com pouca vida, em "flexão"; o bicho fica
  caído e parado - entity/FeedLock e client/FeedVictimRender),
  FroggyFrenzyGoal (contorção + frenesi, desligada)
- client/ - FroggydudeModel (textura, cabeça encarando, comprimento da língua),
  FroggydudeRenderer (língua em fatia e o pedaço na boca), MouthStainLayer
  (a boca suja do que ele comeu), PlayerCorpseRenderer (o corpo do Extremo),
  ArmlessRendering (jogador sem braço: modelo, armadura, toco, 1ª pessoa),
  ClientModEvents e ClientForgeEvents (tremor, derrubado, câmera presa)
- network/ - ModNetwork, FroggyShakePacket, ClientShakeHandler,
  ArmStatePacket e ClientArmState (quem está sem braço)
- event/ModForgeEvents.java - tick do jogador preso/sem braço, tecla F,
  braço que volta na morte (e não volta saindo do End)
- event/FroggyServerEvents.java - Parte 4: um por mundo, manhunt, comando,
  aviso de mundo -dev
- event/GoreEvents.java - sangue de qualquer dano em qualquer mob (cor por tipo)
- event/FinisherEvents.java - o golpe que mataria vira a cutscene; a vítima não
  leva outro dano nem age durante ela
- entity/Finisher.java - a tabela de tempos e a geometria da cutscene (servidor
  e cliente contam do mesmo tick); entity/ai/FroggyFinisherGoal.java - o lado
  do servidor; client/cutscene/ - a câmera de cinema, o corpo deitado, os tocos
- entity/PlayerCorpse.java + entity/ai/FroggyCorpseGoal.java - Extremo: o corpo
  que fica, e ele comendo/jogando/sacudindo
- config/GoreLevel.java, config/FroggyClientConfig.java (cada jogador escolhe
  o seu gore), client/screen/ (aviso, aviso do Extremo, configurações)
- client/gore/ - BloodStains (sangue na skin), BloodStreams (o jorro do Extremo, em cubinhos),
  ScreenBlood (sangue na tela)
- entity/voice/ - VoiceLine (cada fala), VoiceSituation (situação -> sequência
  dos vídeos), FroggyVoice (em que fala de cada situação ele está)
- brain/ - o cérebro que aprende (FroggyBrain, PlayerMemory, Strategy, Style, Engagement)
- world/ - FroggyWorldData (data/froggydude.dat no save), FroggyKeeper (um por
  mundo, onde ele aparece), Manhunt e ManhuntMode
- entity/FroggyNavigation.java e FroggyNodeEvaluator.java - caminho de aranha,
  longe (80 blocos), abre porta, desvia de onde já se machucou
- brain/DangerMemory.java - onde ele se machucou (salvo no mundo, esquece em ~1 h)
- world/Sabotage.java e entity/ai/FroggySabotageGoal.java - o portal do Nether
  que ele vai comer no speedrun
- brain/Scent.java - o rastro de cheiro de cada jogador (só na memória)
- entity/ai/FroggyTrackGoal.java - o faro: segue o rastro e faz a varredura
- command/FroggyCommand.java - `/froggydude`
- config/FroggyConfig.java - `config/froggydude-common.toml`
- init/ - registro da entidade, atributos e sons

Recursos (src/main/resources/assets/froggydude):
- geo/froggydude.geo.json - modelo no formato de jogador (skin 64x64)
- animations/froggydude.animation.json - animações (corrida, salto, bote e
  montado são geradas por tools/anim/build_anims.py, veja abaixo)
- sounds.json - sons de categoria (com o "tai", a contorção, o farejar e o
  vidro) + 39 falas (froggydude.voice.*), com sons
  de reserva do Minecraft (a voz original vem no pacote de recursos
  FroggyDude-Voz.zip, que não fica no GitHub)
- textures/entity/arm_stump.png - toco do braço arrancado
- textures/entity/froggydude_<variante>_0..3.png - skins reais do FroggyDude
  (histórico dele no laby.net / NameMC), escolha provisória. Veja "Texturas"
- lang/ - nome da entidade, legendas dos sons (cada fala tem a sua), textos
  do manhunt e das telas do gore
Dados (src/main/resources/data): o tipo de dano `froggydude:devoured` (o fim do
golpe final: ignora totem, armadura e invencibilidade) e as tags dele.

tools/prepare_skins.py - prepara as skins do NameMC (veja "Texturas")
tools/anim/build_anims.py - gera as animações de locomoção, bote, esmagamento,
  pulo do céu, braço, contorção, língua, o golpe final e o corpo
tools/make_gore_textures.py - respingos da tela, poça, jato, nuvem na água e a
  mancha da boca

## Gerar o .jar
O projeto agora está completo nesta pasta (build.gradle, gradlew, mods.toml).
Não precisa mais do MDK nem de zip.

- **Pelo GitHub (celular):** todo push que mexe em `froggydude-mod/` compila
  sozinho. Abra a aba **Actions**, clique na última execução verde e baixe
  **froggydude-mods** em *Artifacts*. Dentro vêm os dois jars: o Froggydude
  e o GeckoLib 4.4.9. Também dá pra rodar na mão em Actions > "Compilar
  Froggydude (.jar)" > *Run workflow*.
- **No PC:** `./gradlew build` (Java 17). O jar sai em `build/libs/`.
- **Testar sem abrir o launcher:** `./gradlew runClient` ou `./gradlew runServer`.
  `./gradlew runClient -PquickWorld=nome_do_mundo` já entra direto no mundo.

## Testar no Zalith Launcher
1) Instale uma versão 1.20.1 com Forge (de preferência a mesma 47.x do
   MDK). Use uma versão separada da do FNaF, com isolamento de versão,
   pra os mods não se misturarem.
2) Na pasta mods dessa versão, coloque DOIS jars: o do Froggydude
   (build/libs/) e o do GeckoLib 4.4.9 para Forge 1.20.1 (Modrinth ou
   CurseForge). Sem o GeckoLib o jogo não abre.
3) Abra o jogo, crie um mundo criativo com cheats e use:
   /summon froggydude:froggydude
   Depois /gamemode survival pra ele te atacar.
4) Se crashar, veja logs/latest.log e a pasta crash-reports dentro da
   pasta da versão (o gerenciador de arquivos do Zalith abre).

## Como estado, animação e ataque se conectam
O estado (FroggyState) é sincronizado servidor -> cliente. O cliente toca
a animação do estado. O servidor aplica o dano no tick de impacto. Por
isso a duração da animação = duração do estado, e o golpe cai no frame
certo. Se mudar um, mude o outro.

| Estado          | Animação          | Duração   | Impacto                              |
|-----------------|-------------------|-----------|--------------------------------------|
| BITE            | bite              | 0,6 s     | 0,3 s                                |
| TONGUE_WHIP     | tongue_whip       | 0,7 s     | 0,4 s                                |
| TONGUE_GRAB     | tongue_grab       | 0,8 s     | 0,5 s                                |
| TONGUE_CAPTURE  | tongue_capture    | 1,4 s     | 0,6 s puxa, recolhe até 1,0 s        |
| JUMP_PIN        | jump_pin          | 1,0 s     | impulso 0,2 s, pouso ~0,75 s         |
| HIGH_JUMP       | high_jump         | 1,6 s     | impulso 0,3 s, pouso ~1,1 s          |
| SKY_DROP        | sky_drop          | até pousar| impulso 0,4 s, topo ~1,25 s, ~2,2 s  |
| PIN_HOLD        | pin_hold (1 s)    | 5 s       | mordida aos 0,5 s de cada segundo    |
| SMASH           | smash             | 6,6 s     | soco a cada 0,25 s (24x), "tai!" em cada |
| ARM_RIP         | arm_rip           | 2,0 s     | crava os dentes 0,4 s, sacode, arranca aos 1,1 s, solta aos 1,6 s |
| ARM_EAT         | arm_eat           | 4,5 s     | mordida + tranco a cada 0,75 s, engole aos 4 s |
| WEAPON_EAT      | weapon_eat        | 1,6 s     | dentada 0,1 s, sacode a cabeça a cada 0,1 s (a arma entra), "glup" 1,05 s, arroto 1,4 s |
| FEEDING         | feed (1 s, loop)  | 6,0 s     | mergulha e morde 0,34 s, arranca 0,52 s |
| FINISHER        | finisher / finisher_r | 11,6 s (8,6 sem o braço esq.) | arranca 1,6 s / 4,6 s / 8,3 s, engole 11,3 s |
| CORPSE_EAT      | feed_mob (loop)   | 2,0 s     | a flexão por cima do corpo; emenda as rodadas |
| CORPSE_TOSS     | corpse_toss       | 1,2 s     | solta o corpo pro alto aos 0,4 s     |
| CORPSE_SHAKE    | corpse_shake      | 1,7 s     | o corpo na boca sacudindo            |
| PAD_HOP         | pad_hop (loop)    | 0,3 s     | de vitória-régia em vitória-régia, pousa aos 0,2 s |
| CONTORTING      | contort + contort_hold | 2,95 s + 2 a 4 s | rotoscopia do vídeo (tools/anim/contort_fit.json); torto, ombro deslocado |
| BUILD           | walk / idle + agachar e braço (modelo) | - | pondo bloco: torre e ponte (ai.PlayerMoves) |
| TAUNT           | walk / idle + agachar e braço (modelo) | - | a dancinha; zombando                 |
| ROAR            | roar              | 0,9 s     | grito aos 0,2 s, depois o ataque feroz |
| perseguindo     | run / run_frenzy  | -         | galope de 4 (fase 2: mais esticado e rápido); poeira e barulho a cada patada |
| parou caçando   | crouch_idle       | -         | fica agachado (só levanta após 1,5 s)|
| escalando       | climb (loop)      | -         | parede/torre acima, igual aranha     |
| cansado         | tired (loop)      | -         | -                                    |
| parado / andando| idle / walk       | -         | -                                    |

Em pé ou de quatro quem decide é a INTENÇÃO (no servidor, sincronizado): com
uma vítima na mira ele anda sempre de quatro, rápido ou devagar; em pé só
passeando sem alvo. Antes era pela velocidade, que no celular oscila, e ele
ficava trocando de pose várias vezes por segundo.

A língua é um osso separado ("tongue"), filho da cabeça, com controlador
próprio: fica escondida (escala ~0) e as animações tongue_*_ext esticam
ela. O osso não tem cubo: o renderer desenha uma fatia chata
(da largura da boca, rosa-claro na boca e mais escura na ponta redonda). O comprimento é a distância da boca até o peito do alvo, e
ela mira porque a cabeça encara o alvo.

A velocidade da animação de correr/andar acompanha a velocidade real dele
(PacedAnimationController). Caçando pra matar ele corre a ~5,4 m/s; seguindo
de longe pra apavorar, ~2,7 m/s; na fase 2, ~8 m/s.

## Ossos do modelo (nomes que as animações usam)
root, waist (cintura: inclina o corpo), body, head, tongue, right_arm,
left_arm, right_leg, left_leg. Se você refizer o modelo no Blockbench,
mantenha esses nomes (ou renomeie também nas animações).

## Animações

Corrida de 4 (galope de cachorro, alto, membros esticados - vs AJ 0:34),
corrida da fase 2 (o mesmo galope, mais esticado e rápido - vs AJ 7:45),
parado de 4, escalada, salto de sapo, bote, salto alto, montado,
esmagamento, pulo do céu, arrancar e comer o braço (estilo "Eating a Zebra"),
contorção (dobrar, curvado, rugido), língua (braços erguidos) e comer mob são
geradas por `tools/anim/build_anims.py` (rode `python tools/anim/build_anims.py`).
As poses foram copiadas quadro a quadro dos vídeos (Parallax, FULL MOVIE 15:38;
vs AJTHEBOLD; vs Grox; "Eu sou o mod de terror"; "Eating a Zebra"). Ficam
como eram só idle, walk, tired, bite e a língua esticando (tongue_*_ext).

Convenções medidas no jogo (modelo de lado):
- waist X+ inclina o tronco pra frente; head X+ olha pra baixo;
- braço X- levanta pra frente; perna X+ vai pra trás;
- root X+ tomba o corpo todo; root position Y- abaixa.

A cabeça só soma o "olhar pro alvo" quando ele está EM PÉ (parado ou
andando), com limite de 50 graus pro lado e 30-35 pra cima/baixo; mirando a
língua ou mordendo, só o pra cima/baixo. De quatro, curvado, montado ou
comendo, a pose já aponta a cara pro lugar certo: somar o olhar ali fazia a
cabeça tombar de lado e pra cima/baixo do nada (o bug dos "tiques" da 0.3.1).
O RandomLookAroundGoal (olhar pros lados sem motivo) também saiu.

### Testar animação sem lutar (NBT de teste)
- `{DebugAnim:"run"}` toca uma animação em loop. Com o
  `python tools/anim/build_anims.py --debug`, nomes `dbg_<anim>_<tempo>`
  dão a pose congelada (arquivo local, fica fora do git).
- `{DebugHunt:1b}` faz ele caçar o porco mais perto (pra ver de lado).
- `{DebugAttack:"JUMP_PIN"}` faz ele só usar esse ataque. Também valem
  "SKY_DROP", "SMASH" e "PIN_HOLD" (bote que sempre esmaga / sempre devora)
  e "ARM_RIP" (língua de captura que sempre arranca o braço).
- `{DebugAnim:"tongue_whip"}` (ou grab/capture) estica a língua em loop.
- `{DebugStalk:1b}` faz ele sempre começar só olhando (modo apavorar).
- `{DebugPhase2In:60}` entra na fase 2 depois de 60 ticks (pra filmar a contorção do começo).
- `{DebugHeldArm:1b}` põe o braço do jogador mais perto na boca dele;
  `{DebugArmless:1b}` arranca o braço do jogador mais perto (sobrevivência).
- `./gradlew runClient -PquickWorld=<mundo> -PfroggyDebug=1` liga logs
  `[FROGGYDEBUG]` (pouso dos pulos, jogador preso, cada fala que ele diz,
  e o que o cérebro decide: pôr bloco, zombar...).
- Comparar animação com vídeo quadro a quadro (como foi feita a contorção da
  v0.4.2): `-PwinW=720 -PwinH=1280 -PanimSlow=0.05 -Pcapture=1` abre a janela
  em pé (igual TikTok), roda a animação 20x mais devagar e salva um print por
  quadro em `run/screenshots/cap_<tempo da animação>.png`. Com `{DebugAnim:"contort"}`,
  o jogador em espectador no lugar da câmera do vídeo e `fovEffectScale:0.0`
  (voando o jogo abre o campo de visão em 10%), cada print casa com o quadro
  do vídeo do mesmo tempo. As poses da contorção ficam em
  `tools/anim/contort_fit.json` (uma por tick; o build_anims lê de lá).

## Texturas (skins reais do FroggyDude)
O modelo é o de jogador com braços de 4 px (skin "clássica"), 64x64.
Cada variante tem 4 estágios, escolhidos pela vida: acima de 75% = 0,
50-75% = 1, 25-50% = 2, abaixo de 25% = 3. As skins vieram do histórico
dele (45 skins, ver `pesquisa/SKINS.md`). Escolha provisória, até a parte
de skins por evento:

| Variante | Quando | 0 | 1 | 2 | 3 |
|---|---|---|---|---|---|
| normal  | golpe comum      | oficial limpa (2023-03-26) | sangue leve (2026-05-10) | sangue médio (2026-07-03) | sangue pesado (2026-07-27) |
| burned  | fogo / lava      | cara em chamas (2026-06-17) | corpo em chamas (2026-07-17) | carbonizado em brasa (2026-07-17) | carbonizado + sangue (2026-07-25) |
| fed     | acabou de comer  | sangue na boca (2026-09-04) | peito e coroa (2026-07-15) | frente toda (2026-07-10) | banho de sangue (2026-09-06) |
| smashed | queda / explosão | escuro (2026-08-05) | boca preta (2026-08-09) | destroçado (2026-06-09) | destroçado (2026-06-09) |

Para trocar uma variante, rode da mais limpa para a mais suja:

    pip install pillow
    python tools/prepare_skins.py --variant burned a.png b.png c.png d.png

O script também pinta de rosa a região da língua (pixels 56..61 x 16..18),
que é vazia nas skins normais. Sem isso a língua fica invisível.

**Boca escancarada:** cada skin tem uma versão `_open.png` com o rosto de
grito (a skin do NameMC dele, 01/10/2026; a de boca com sangue, 31/08; e a
de boca preta, 09/08 pras carbonizadas/destroçadas). Ele abre a boca pra
soltar a língua, gritar, morder, mastigar e falar, e fecha logo depois; na
contorção fica FECHADA (geme de boca fechada) e no frenesi da fase 2 fica
aberta o tempo todo. Pra refazer depois de trocar uma
skin: `python tools/make_mouth_open.py`.

**Sangue grudado:** cada mordida, braço e vítima devorada suja ele mais
(até 3,5). A skin usa o pior entre isso e a vida perdida. Sai devagar com o
tempo (~6 min por estágio) e rápido na água ou na chuva.

## Braço arrancado
- A língua de captura puxa a vítima de volta; metade das vezes ele arranca o
  braço esquerdo em vez de morder. No "devorar", 1 em 3 vezes também.
- Sem braço (player/ArmLoss.java): -3 corações de vida máxima, sem mão
  secundária (vai pro inventário) e sem tecla F, sangramento contínuo
  (partículas + 1 de vida a cada 8 s até sobrar 3 corações). O faro dele acha
  quem está sangrando a 64 blocos.
- O braço volta só na morte (a marca fica em getPersistentData, que o Forge não
  copia quando o jogador morre; saindo do End a gente copia).
- Cliente: o braço some do modelo e da armadura (camada de armadura trocada por
  reflexão), aparece um toco no ombro, e a 1ª pessoa não desenha o braço.

## Sangue (partícula própria + poças)
- `blood` (client/BloodParticle): cubinho de sangue sólido, vermelho vivo, de
  tamanhos variados (igual ao "Eating a Zebra"), que sai com a velocidade do
  jato, cai com peso e fica um tempo no chão. Não tem névoa nem pó vermelho.
  Texturas em `textures/particle/blood_*.png` (`tools/make_blood_textures.py`).
  Some se passar colado na câmera (não tampa a tela de quem está preso).
- Poças (client/ClientBloodFx): mancha no chão que vai se espalhando; mais
  sangue no mesmo lugar engrossa a poça (até 2,8 blocos). Somem em ~3 min.
  Não aparecem na água. Quem perdeu o braço deixa rastro.
- O servidor manda um pacote por jato/poça (entity/BloodFx, rede id 2).
- Em quem está preso embaixo, o jato voa por cima do Froggy, não na câmera.

- `dust_puff` (client/DustPuffParticle): a nuvem de poeira do galope. Sai das
  patas a cada passada, cresce, sobe devagar e some; pega a cor do chão (grama
  levanta terra). Junto, cada passada toca `froggydude.gallop` e o passo do
  bloco do chão.

## Escalada
Navegação de aranha (WallClimberNavigation): encostou numa parede indo atrás
de alguém, ele sobe de quatro (0,3 bloco/tick; 0,42 na fase 2), seja qual for
a altura. Pendurado na parede só morde (fica grudado enquanto morde). Não
toma dano de queda se soltar da parede.

## Câmera e jogador preso
- Tremor: sacode em três eixos com ruído suave e some aos poucos. Quase
  sem giro de tela (o "vira pro lado e volta" da Parte 1 foi removido).
- Língua de captura: segura o jogador um instante (controles travados).
- Bote/salto alto que acerta: o jogador cai deitado (pose de rastejar,
  olho rente ao chão), controles travados, e a câmera fica presa no rosto
  do Froggy. Devorando, ele monta a 1,85 bloco e morde; esmagando, fica em
  pé a 1,15 e a câmera olha pra cima. Uma pancada de 5+ de dano nele
  solta. Solta também se ele morrer ou se afastar.
- O dano das mordidas montado não empurra (senão a vítima escorregava pra
  fora e o "preso" acabava antes da hora).

## Sons e falas
19 eventos de categoria em `sounds.json`: ambient (ribbit), hunt, hurt,
love_pain, death, scream (contorção da fase 2), pain (gemidos na fase 2), bite,
eat, chew (mastigando), tongue (estalo), taste, leap, pin, smash (soco),
sky_land (baque do pulo do céu), rip (braço arrancado), crack (ossos) e gallop.

E 38 falas, cada uma com o seu som (`froggydude.voice.<clipe>`), que o mod
escolhe NA ORDEM DOS VÍDEOS (entity/voice/VoiceSituation, com o tempo de cada
fala nas legendas dos vídeos do arco da raiva):
- avistou: "Hey, humans!" (só a 1ª vez), "I'm hungry", "I wanna eat you", "Come
  here, I want to eat you and digest you", "I'm very hungry", "I want your flesh";
- fugindo dele: "Get back here!", "You can run but you can't hide", "You will
  become my food", "I never lose my prey";
- subiu na torre e ele chegou: "You thought you could escape me?"; achou de
  novo quem sumiu: a risadinha;
- língua: pegou "I like the way you taste", desviaram "You're scared of my tongue";
- apanhando: "I love pain" (4 versões); derrubou: "Give me your body!";
  montado: "Stay on the ground", "You are mine", "I'm going to bite your balls";
  com a vítima quase morta: "I'll be the last thing you see";
- comendo: "Mmmm", "That was so delicious", "Very delicious"..., depois "I want
  more food"/"Who's next?"; braço: "I love the taste of humans"; panda: a fala
  do panda; bicho estranho: "Exotic meat"; blaze: "Freaking spicy!";
- morrendo: "No, no, noooo", "NOOOOO".
Não fala por cima de outra (espera o clipe acabar); derrubando alguém ele
corta a fala de antes. A posição de cada sequência fica no save
(data/froggydude.dat) e `/froggydude falas reiniciar` volta tudo pro começo.
Sem o pacote de voz, cada fala toca o som de reserva da categoria; a legenda
(se ligada) mostra o texto da fala.

## Manhunt (Parte 4)
`/froggydude manhunt speedrun`, `/froggydude manhunt sobrevivencia [dias]`,
`/froggydude manhunt iniciar` (o modo do config) e `/froggydude manhunt parar`.
- Ele aparece na tua frente, parado, te encarando durante a vantagem
  (`vantagem_segundos`, padrão 30) com contagem na tela; aí "CORRE".
- Speedrun: matou o Ender Dragon, tu vence. Sobrevivência: conta pelo tempo de
  jogo (dormir pula a noite, mas não pula os dias do manhunt).
- Te pegou: ele vence, come, fica uns segundos e vai embora.
- Morreu no meio: volta depois de `volta_segundos` (padrão 60), fora da tua vista.
- Foi pro Nether/End: depois de ~20 s ele vai atrás. Muito longe (72+ blocos):
  ele reaparece a ~30-44 blocos, sem tu ver (faro).

## Cérebro que aprende (começo da Parte 8)
Pequeno, offline, dentro do mod, e salvo no mundo (data/froggydude.dat).
- Observa o teu estilo: foge correndo, sobe em torre, briga de perto, atira
  de longe, se esconde (com esquecimento: se tu muda, ele acompanha).
- Escolhe COMO começar cada caçada: apavorar (segue de longe e encara), caçar
  direto, ou cercar por trás (vai pra trás de onde tu está olhando). É um
  bandido contextual: pra cada estilo teu, a média de recompensa de cada
  estratégia + bônus de curiosidade (UCB) pro que testou pouco, e otimismo
  pro que nunca testou.
- Recompensa: dano causado, derrubadas, matar (muito), menos o dano que tomou,
  a vítima escapar (sumiu 1 min), ele morrer, e o tempo gasto.
- Ataques: amostragem de Thompson - acertos/erros de cada ataque contra TI;
  quem sempre desvia da língua vê menos língua.
- No manhunt: speedrun - quanto mais perto do dragão (Nether, End, olho do
  End), mais direto ele vem; sobrevivência - de noite e no último dia também.
- `/froggydude cerebro [jogador]` mostra o que ele aprendeu;
  `/froggydude esquecer <jogador>` apaga. Em mundo `-dev`, o chat conta cada
  caçada ("caçada contra LM: cercar por trás, killed, recompensa +10.0").

## Gore (v0.4.0)
Cada jogador escolhe o seu (config/froggydude-client.toml, ou Mods > Froggydude >
Configurar). O servidor sabe o de cada um (pacote GoreLevel) pra decidir o corpo
do Extremo; o resto é só visual de quem está vendo.
- Desligado: nada de sangue; na cutscene a tela escurece em cada mordida.
- Leve: pouco sangue, sem poça nem na tela. Médio: poças, skin e tela (só golpe
  grande). Pesado (padrão): tudo. Extremo: o sangue JORRA em jato contínuo
  (BloodStreams), a skin só limpa na água ou na chuva, e o corpo fica.
- Sangue na skin (BloodStains): textura viva por jogador nas regiões da camada
  de fora da skin; molhado escorre pra baixo e seca escurecendo; cada gota
  (partícula) que bate num jogador mancha o ponto exato (na tua cara em
  primeira pessoa vira uma gota na tela).
- Na tela (ScreenBlood): respingos que escorrem e, preso embaixo dele, a tela
  inteira vai ficando vermelha (a opacidade sobe a cada soco).
- Cor por bicho (entity/BloodType): vermelho, podre (zumbi), verde (creeper,
  aranha), amarelo (abelha), roxo (ender), ciano (warden), tinta (lula); sem
  sangue: esqueleto, slime, golem, blaze, vex, allay, wither, ghast.
- A boca dele fica da cor do que comeu (golem de ferro: branca) e some em ~2 min.

## Golpe final (a cutscene da zebra)
O golpe dele que mataria o jogador (sem totem na mão) vira a cutscene: a vítima
cai de costas onde estava e ele, em pé por cima, arranca o braço esquerdo
(tick 32), o direito (92) e a cabeça (166), engolindo aos 226 (11,6 s; sem o
braço esquerdo começa no 60). Tempos e planos tirados quadro a quadro do vídeo
do LM (77,3-88,8 s em 60 fps). A vítima se debate como a zebra (cabeça virando
de um lado pro outro, trancos, pernas chutando) da mordida até arrancar.
- Câmera (client/cutscene/CinematicCamera): baixinha do lado da cabeça da vítima
  olhando pra cima; corte pro outro lado; close na cara dele com a cabeça na boca
  chicoteando ~5x por segundo. Não atravessa parede. Sem HUD, faixas pretas.
- Servidor e cliente contam do mesmo tick (entity.Finisher), a câmera e a pose
  são interpoladas por quadro: liso a 60 fps.
- Extremo: o corpo (PlayerCorpse) fica; ele come (as pernas somem primeiro),
  joga pro alto e sacode na boca. A vítima assiste uns 6,5 s antes de morrer de
  verdade (um jogador morto sai do mundo em 1 s e o cliente dele para de ver
  as entidades).

## Config (`config/froggydude-common.toml`)
- `manhunt.modo` (SPEEDRUN/SOBREVIVENCIA), `manhunt.dias` (5),
  `manhunt.vantagem_segundos` (30), `manhunt.volta_segundos` (60)
- `froggydude.caca_blocos_por_segundo` (15; um jogador correndo faz ~5,6)

## Um FroggyDude por mundo e o mundo `-dev`
- Só existe um: o último a nascer fica (o `/summon` ou `/froggydude invocar`
  "chama" ele pra perto e o antigo some); um antigo que aparece ao carregar um
  pedaço do mapa some sozinho.
- Mundo com `-dev` no nome (ou na pasta): o cérebro conta no chat o que
  aprende. Ao entrar, aparece um aviso.
- `/froggydude info`: modo do mundo, onde ele está, vida, estado, estratégia
  da caçada e o manhunt. `/froggydude fase2` força a fase 2.
  `/froggydude golpefinal` faz a cutscene em ti (sobrevivência).

## O que ainda não existe
Veja `../PLANO.md`: skins por evento, resto das animações, habilidades (água,
roubar arma com a língua), o resto da inteligência (faro de rastro, rotina da
base, diretor de tensão), o resto do terror, e como ele aparece no mundo sem
comando (Parte 10). Spawn egg e loot table também não existem.
Os números de dano, alcance, duração e cooldown ainda são ponto de partida.
