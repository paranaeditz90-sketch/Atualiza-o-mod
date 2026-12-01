/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.entity.ai;

import com.froggydude.entity.FroggyState;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.entity.PinTracker;
import com.froggydude.entity.Ragdoll;
import com.froggydude.brain.Strategy;
import com.froggydude.brain.Style;
import com.froggydude.config.AiLevel;
import com.froggydude.config.FroggyConfig;
import com.froggydude.entity.voice.VoiceSituation;
import com.froggydude.network.ModNetwork;
import com.froggydude.player.ArmLoss;
import com.froggydude.player.PlayerSight;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.Boat;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * O "cérebro" de combate. A regra principal: só começa um ataque se ele tem
 * chance real de acertar (alcance, linha de visão, alvo no chão e parado o
 * bastante pros pulos). Se nenhum ataque serve, ele persegue: de longe, aos
 * saltos de sapo (como nos vídeos); de perto, em pulinhos de quatro.
 *
 * Quando um pulo acerta, a vítima vai pro chão e ele escolhe: devorar (montado,
 * mordendo) ou esmagar (em pé, socando com os dois punhos). O pulo altíssimo
 * sempre termina em esmagamento. A língua pode puxar a vítima pra ele arrancar
 * o braço esquerdo e comer na frente dela.
 *
 * "Matar" x "apavorar": às vezes ele não ataca de cara; segue de longe,
 * devagar, e fica encarando (ver FroggydudeEntity#isStalking). A inteligência
 * de verdade pra decidir isso vem na Parte 7.
 */
public class FroggyCombatGoal extends Goal {

    private static final FroggyState[] ATTACKS = {
            FroggyState.BITE, FroggyState.TONGUE_WHIP, FroggyState.TONGUE_GRAB, FroggyState.TONGUE_CAPTURE,
            FroggyState.JUMP_PIN, FroggyState.HIGH_JUMP, FroggyState.SKY_DROP};

    // Física do Minecraft pros pulos: y += vy; vy = (vy - 0.08) * 0.98; no ar vx *= 0.91
    // (o primeiro tick, ainda no chão, usa atrito 0.546). Valores calculados pra
    // o tempo de voo bater com o frame de impacto da animação.
    private static final double AIR_FRICTION = 0.91D;
    private static final double GROUND_FRICTION = 0.546D;
    private static final double JUMP_PIN_VY = 0.40D;    // 11 ticks no ar, ~1,1 bloco de altura
    private static final int JUMP_PIN_AIR = 11;
    private static final int JUMP_PIN_LAUNCH = 4;
    private static final double HIGH_JUMP_VY = 0.62D;   // 16 ticks no ar, ~2,5 blocos de altura
    private static final int HIGH_JUMP_AIR = 16;
    private static final int HIGH_JUMP_LAUNCH = 6;

    // Pulo altíssimo (vs AJ, 0:56). (v0.7.35, LM 16/11: "pula alto o suficiente para sair do campo de visão do jogador
    // rapidamente, o jogador precisa olhar bem pra cima pra ver onde ele tá") a altura do original (Every Opponent
    // 29:48,65: sobe 5,5 blocos em 0,1 s e cai 3,1 s depois): sai a 2,8 blocos/tick, sobe ~35 blocos em 27 ticks e cai
    // no plano no tick 61. Era 1,5 (~12 blocos, 36 ticks): dava pra acompanhar ele subindo sem tirar o olho.
    // A animação "sky_drop" tem os tempos no ar tirados desta mesma conta (tools/anim/build_anims.py, SKY_VY).
    private static final double SKY_VY = 2.8D;
    // (v0.7.96) a decolagem do emote (os braços jogados pra trás) chega aos 0,4 s da animação, e a animação no cliente
    // começa a contar só depois da mistura (FroggydudeEntity.MAIN_BLEND = 3 ticks): no tick 8 ele saía do chão ainda de
    // braços pra cima. Sai no 0,4 s da animação, como na conta do build_anims (SKY_DECOLA).
    private static final int SKY_LAUNCH = 8 + FroggydudeEntity.MAIN_BLEND;
    private static final double SKY_MIN_DIST = 7.0D;
    private static final double SKY_MAX_DIST = 20.0D;

    /** Vítima mais alta que isso (blocos): ele sobe atrás em vez de atacar de baixo. */
    private static final double ELEVATED = 2.5D;

    /**
     * Galope fora da perseguição (seguindo rastro, indo pra vila, se escondendo):
     * ~0,75 bloco/tick (15 blocos/s), a do original (RACING A CHEETAH: ~15 b/s,
     * passada de ~3,8 blocos). A velocidade real cresce ~2,15 x (atributo x isto)^2:
     * 1,72 dava 0,5 b/t (v0.3.4). Ajustável no config (caca_blocos_por_segundo); 15
     * b/s dá 2,11. Perseguindo alguém, quem manda é chaseSpeed().
     */
    static double huntSpeed() {
        double perTick = FroggyConfig.get(FroggyConfig.CACA_BLOCOS_POR_SEGUNDO) / 20.0D;
        return Math.sqrt(perTick / 2.15D) / 0.28D * FroggyConfig.ai().speed;
    }
    /** Apavorando: galope lento, de longe. */
    private static final double STALK_SPEED = 0.9D;

    // Perseguindo (v0.6.3, LM: "levemente mais rápido que o player"): ele mede a
    // velocidade da vítima (média de ~1 s) e corre ~25% mais que ela; transformado,
    // ~50%, vai chegando rápido. Parada ou andando conta como quem corre pulando
    // (~7 b/s, ele a ~9). Poção, cavalo, elytra: ele sobe junto, até 20 b/s. A folga
    // é a do Máx/Real; nos níveis abaixo ela encolhe junto (Mín: ~19%).
    private static final double PACE_FLOOR = 0.355D;
    private static final double PACE_EDGE = 1.25D;
    private static final double PACE_EDGE_FRENZY = 1.5D;
    private static final double PACE_CAP = 1.0D;
    /** Contra-ataque (a vítima avançou, ele avança junto e derruba): no máximo a cada 3 s. */
    private static final int COUNTER_COOLDOWN = 60;

    // Em cima da vítima: distância dos pés dele até ela. Medidas com
    // tools/anim/check_poses.py junto com as poses (v0.3.4): a 1,5 bloco as mãos
    // seguram/socam a vítima, a cabeça nunca entra na câmera dela (fica a 0,2-0,5
    // bloco no ponto mais perto) e os pés dele ficam no chão. (v0.7.17) A flexão nova é
    // uma prancha comprida (boca a 1,73 bloco dos pés): a 1,9 a cara dele chega a 0,16
    // bloco da câmera na mordida, como antes, sem o peito atravessar.
    private static final double PIN_DISTANCE = 1.9D;
    // (v0.7.21, LM: "deixa com a mesma perspectiva que esse do vídeo") No vídeo a vítima, deitada, vê ele INTEIRO de
    // joelhos (dos joelhos até as mãos lá em cima, a cabeça ~12% da largura da tela): com o campo de visão normal isso é
    // a 1,5 bloco do olho dela (antes 1,1, e da vítima só se via a cara e o peito). A animação do martelo é a mesma.
    private static final double SMASH_DISTANCE = 1.5D;
    private static final double RIP_DISTANCE = 1.5D;

    // Devorar: 5 s comendo em "flexão" (pin_hold): a cabeça desce mordendo a cada 0,35 s (mais rápido com
    // fome/raiva). O jogador fica 10 ticks invencível depois de cada dano, então a mordida que
    // tira vida é uma sim, uma não (a cada 14 ticks na velocidade 1, 1,05) - dá o mesmo dano de antes
    // (1,5 por segundo); as outras só sangram e sacodem.
    private static final int PIN_TICKS = 100;
    private static final int PIN_FIRST_BITE = 9;
    private static final float PIN_BITE_DAMAGE = 1.05F;

    // Esmagar: 8 socos, dois por segundo (soco aos 0,25 s de cada volta de 0,5 s da
    // animação; o primeiro conta os 3 ticks de transição da pose anterior). O
    // dano total é o mesmo de antes (4 x 2), só que vem duas vezes mais rápido.
    // Esmagamento (v0.3.6, LM): bem mais socos, mais fracos e por mais tempo - nos
    // vídeos ele desce os punhos sem parar, ~4 por segundo, com um "tai!" a cada
    // soco (vs AJTHEBOLD: "tai tai tai tai tai tai", sílabas a cada ~0,25 s).
    // 24 socos, um a cada 5 ticks (~6 s); a animação acelera pra bater junto
    // (FroggydudeEntity#mainAnimSpeed: ciclo de 0,5 s em 5 ticks).
    // (v0.7.19, LM: "se eu acerto, tu recebe dano") Cada soco tira vida na hora dele. Antes a invencibilidade do
    // vanilla depois de um dano (10 ticks) recusava 1 soco a cada 2 (eram de 0,4, mas só 12 contavam): agora ela
    // é zerada a cada soco, e o soco ficou de 0,2 pra o total do esmagamento ser o mesmo que o LM já sentia.
    public static final int SMASH_EVERY = 5;
    /** O 1º soco do esmagamento (tick do estado); o relógio do "smash" no cliente usa o mesmo (FroggydudeEntity). */
    public static final int SMASH_FIRST = 5;
    /** Quantos socos tem a marreta (o tranco da câmera da vítima conta os mesmos, ClientForgeEvents). */
    public static final int SMASH_HITS = 24;
    private static final float SMASH_DAMAGE = 0.2F;
    /** (v0.7.80) Quanto o "preso" da marreta passa do fim dela, pra ela emendar no comer vivo sem soltar. */
    private static final int SMASH_PIN_SPARE = 5;
    /** Língua: só meio coração (LM), mesmo na fase 2. */
    private static final float TONGUE_DAMAGE = 1.0F;

    // Arrancar o braço: agarra, arranca aos 22 ticks, solta a vítima aos 32.
    private static final int RIP_AT = 22;
    /** Crava os dentes no ombro (animação arm_rip, 0,42 s) e sacode como cachorro até arrancar. */
    private static final int RIP_BITE = 8;
    private static final float FRENZY_DAMAGE = 1.6F;
    private static final int RIP_RELEASE = 32;
    // Comer o braço: mastiga a cada 15 ticks, engole aos 80, digere até 90.
    private static final int EAT_SWALLOW = 80;
    /** Mordidas do arm_eat (0,30 s, 1,45 s e 2,60 s): crava, arranca e sacode (Eating a Zebra). */
    private static final int[] EAT_BITES = {6, 29, 52};

    private final FroggydudeEntity froggy;
    /** IA Real: o jeito dos vídeos (ver RealTactics). */
    private final RealTactics real;
    private final FarScare farScare;
    private final JumpScare jumpScare;
    /** (v0.7.58) O jumpscare sem saída (o beco). */
    private final NoEscape noEscape;
    /** O esmagamento do jumpscare: no fim ele sai de cima (a luta segue) em vez de comer vivo. */
    private boolean jumpscareRelease;
    /** O pulo altíssimo calculado da IA Real: onde ele vai cair (null = o pulo comum). */
    private Vec3 arcLand;
    /** Jeito de jogador: pôr bloco, a dancinha, zombar e ir embora. */
    private final PlayerMoves moves;

    private LivingEntity trackedTarget;
    private Vec3 lastTargetPos;
    private Vec3 targetVel = Vec3.ZERO;

    /** (v0.7.94) O tick da última medida do alvo (o combate parado não mede: a velocidade fica velha). */
    private int targetVelAt = -100;

    /** (v0.7.94) A velocidade do alvo, suavizada (blocos/tick); zero se o combate não mediu nos últimos 5 ticks. */
    public Vec3 targetVelocity() {
        return froggy.tickCount - targetVelAt <= 5 ? targetVel : Vec3.ZERO;
    }
    /** Quanto a vítima anda por tick no chão (blocos, média de ~1 s). */
    private double targetPace;
    /** Irritado do nada: em quem foi o último sorteio e quando vem o próximo. */
    private LivingEntity irkRolledFor;
    private int irkRollAt;
    /** Ticks até poder gritar de novo atrás de quem foge ("get back here!"). */
    private int chaseTalk = 0;
    /** Já falou montado nessa vítima ("stay on the ground" / "the last thing you see")? */
    private boolean pinTalked = false;
    /** O ataque em andamento já acertou? (o cérebro aprende com isso) */
    private boolean attackHit = false;
    /** Bloco que ele está derrubando pra passar (null = nenhum). */
    @javax.annotation.Nullable
    private BlockPos eating;
    private int eatProgress;
    private int eatNeeded;
    /**
     * Parede/porta/janela na frente: derruba com tiros de língua ("How strong is
     * my tongue?": vidro e terra num tiro, tábua em dois). O chão embaixo dele
     * (telhado de quem se escondeu lá embaixo) continua sendo comido.
     */
    private boolean shooting;
    private int shotsLeft;
    private int shotsTotal;
    /** Pausa entre um tiro e outro (a língua volta pra boca). */
    private int shotGap;
    /** Pra saber se está preso: a menor distância até a vítima e há quanto tempo não melhora. */
    private double bestDist = Double.MAX_VALUE;
    private int stuckTicks;
    private static final int STUCK_TICKS = 60;
    /** (v0.7.71) Seguindo o caminho que ela fez (o rastro): o ponto de agora e até quando insiste nele. */
    @javax.annotation.Nullable
    private Vec3 routeGoal;
    private int routeUntil, routeRetryAt;
    /** A menor distância até o ponto do caminho (avançando = continua; 3 s sem avançar = replaneja dali). */
    private double routeBest;
    /** (v0.7.71) Subindo até ela: desde quando tenta, de que altura, e até quando desistiu de subir. */
    private int climbTrySince = -1, climbGiveUpUntil;
    private double climbTryY;
    private int repathTicks;
    /** Colado atrás de quem foge (vídeo da zebra: ~0,4 s correndo junto antes do bote). */
    private int tailTicks;
    private static final int TAIL_TICKS = 8;
    private int counterCooldown;
    private int tongueCooldown;
    private boolean fired1;
    private boolean fired2;
    private boolean launched;
    /** (v0.7.90) Este bote saiu de uma emboscada: o grito do bote toca sempre (FroggydudeEntity.onPounceLaunch). */
    private boolean ambushLeap;
    /** (v0.7.76) O aviso do pulo do céu (o áudio inteiro) já começou. */
    private boolean skyWarned;
    /** Bote do teto (ceilingDive): true = só empurra. */
    private boolean diveShove;
    private int stateLength;
    private int hits;
    private boolean ripPlanned;
    private int ripAt = -1;
    /** (v0.7.33) A captura e o arremesso com a língua (o gancho, o caminho da vítima, o giro e a soltura). */
    private final TongueCapture capture;
    /** (v0.7.33) De cada captura, quantas viram arremesso (LM: "um ataque BEM RARO"), se tiver um lado livre. */
    private static final float THROW_CHANCE = 0.18F;

    public FroggyCombatGoal(FroggydudeEntity froggy) {
        this.froggy = froggy;
        this.moves = new PlayerMoves(froggy);
        this.real = new RealTactics(froggy, this);
        this.farScare = new FarScare(froggy, real);
        this.jumpScare = new JumpScare(froggy, this, real);
        this.noEscape = new NoEscape(froggy);
        this.capture = new TongueCapture(froggy);
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Sem isso o Minecraft só roda a Goal a cada 2 ticks e o timing dos golpes falha. */
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean canUse() {
        if (froggy.getFroggyState() == FroggyState.ARM_EAT) return true;
        LivingEntity target = froggy.getTarget();
        // (v0.7.69) sem a trava da 0.7.68 ("só luta com quem percebe"): com ela, sem ver o alvo ninguém escalava, arrombava
        // nem saía de buraco e ele congelava. Quem perdeu de vista por 8 s larga o alvo e vai no faro (FroggydudeEntity).
        return target != null && target.isAlive() && !froggy.isVulnerableState();
    }

    @Override
    public boolean canContinueToUse() {
        FroggyState state = froggy.getFroggyState();
        if (state == FroggyState.ARM_EAT) return true; // termina de comer, com ou sem alvo
        LivingEntity target = froggy.getTarget();
        return target != null && target.isAlive()
                && (state == FroggyState.CHASE || state.isCombatAction() || eating != null
                || state == FroggyState.BUILD || state == FroggyState.TAUNT);
    }

    @Override
    public void start() {
        repathTicks = 0;
        if (froggy.getFroggyState() == FroggyState.IDLE) {
            froggy.setFroggyState(FroggyState.CHASE);
        }
    }

    /** Comando de teste (/froggydude dancar). */
    public void danceNow() {
        moves.forceDance();
    }

    @Override
    public void stop() {
        // (v0.7.94) parou no meio do pulo do céu (alvo morreu/saiu, foi arremessado, outra meta): cala o grito do pulo
        if (froggy.skyDropYelling()) froggy.stopSpeaking();
        dropCut();
        routeGoal = null; // (v0.7.71) o caminho e a subida eram dessa caçada
        climbTrySince = -1;
        moves.reset();
        real.reset();
        farScare.stop();
        farFor = null;
        jumpScare.stop();
        noEscape.stop("parou a caçada");
        arcLand = null;
        if (froggy.getFroggyState() == FroggyState.BUILD || froggy.getFroggyState() == FroggyState.TAUNT) {
            froggy.setFroggyState(FroggyState.CHASE);
        }
        stopEating();
        releaseVictim();
        capture.reset();
        froggy.setHeldArm(null);
        if (froggy.getFroggyState().isCombatAction() && froggy.getFroggyState() != FroggyState.FLUNG) {
            froggy.setFroggyState(FroggyState.CHASE);
        }
        froggy.setTongueLength(0F);
    }

    @Override
    public void tick() {
        if (tongueCooldown > 0) tongueCooldown--;
        if (counterCooldown > 0) counterCooldown--;
        if (chaseTalk > 0) chaseTalk--;
        FroggyState state = froggy.getFroggyState();
        // voando longe (o boom do warden): nada até levantar
        if (state == FroggyState.FLUNG) return;
        if (state == FroggyState.ARM_EAT) {
            runArmEat();
            return;
        }

        LivingEntity target = froggy.getTarget();
        if (target == null) return;
        // teste com ataque forçado: espera o jogador terminar de entrar no mundo
        if (froggy.getDebugAttack() != null && froggy.tickCount < 60) return;

        trackTarget(target);
        double dist = froggy.distanceTo(target);
        if (froggy.tickCount % 10 == 0) observe(target, dist);
        if (froggy.tickCount % 20 == 0) lateWatch(target, dist, state);
        // o jumpscare raro: some, "I see you" nas costas, na tua cara (JumpScare)
        boolean rush = froggy.rage2Rushing();
        if (rush && froggy.tickCount % 20 == 0) {
            debug(String.format(java.util.Locale.ROOT, "disparada: estado=%s dist=%.2f espreita=%s irritado=%s ataqueCd=%d navFeita=%s",
                    state, dist, froggy.isStalking(), froggy.isIrked(), froggy.getAttackCooldown(), froggy.getNavigation().isDone()));
        }
        // (v0.7.58) o beco sem saída vem antes do jumpscare raro (os dois não brigam: com ela no beco, só o do beco)
        if (!rush && noEscape.tick(target)) return;
        // (v0.7.84) cortando caminho, o susto espera: escondido esperando ela, ele "sumia" da vista e o susto pegava a cena
        if (!rush && !noEscape.pending() && !cutting() && jumpScare.tick(target, dist)) return;

        switch (state) {
            case PIN_HOLD -> {
                runPinHold(target, dist);
                return;
            }
            case SMASH -> {
                runSmash(target, dist);
                return;
            }
            case TACKLE -> {
                runTackle(target);
                return;
            }
            case ARM_RIP -> {
                runArmRip();
                return;
            }
            default -> {
            }
        }
        // (v0.7.52) quem subiu num pilar e quebrou a base: varredura, recua e o pulão que derruba (com ragdoll)
        if (state == FroggyState.CHASE && runPillar(target)) return;
        // derrubando o que tapa o caminho (porta, parede, telhado de quem se trancou).
        // Vem antes dos ataques: o tiro de língua no bloco usa o estado TONGUE_WHIP.
        if (eating != null) {
            runEatObstacle(target);
            return;
        }
        if (state.isAttack()) {
            runAttack(state, target, dist);
            return;
        }
        moves.tickCooldowns();
        // zombar (matou demais esse jogador), pôr bloco, a dancinha
        if (froggy.isMocking(target)) {
            moves.tickMock(target, dist);
            return;
        }
        if (moves.building()) {
            if (moves.tickBuild(target)) return;
            stuckTicks = 0;
            bestDist = dist;
        }
        if (moves.dancing()) {
            moves.tickDance(target);
            return;
        }
        if (state != FroggyState.CHASE) {
            froggy.setFroggyState(FroggyState.CHASE);
        }

        froggy.getLookControl().setLookAt(target, 40.0F, 40.0F);

        // (v0.7.22) dentro d'água: nada de verdade atrás dela (e o barco)
        if (swimChase(target, dist)) return;
        // (v0.7.80) o plano do manhunt abre com emboscada na mata ou com o susto no escuro: em vez de partir pra cima à
        // vista (antes de qualquer outra tática, até a da IA Real), ele some (vai pra trás/pro lado dela, fora da vista) e
        // a cena pega quando ela não estiver vendo (FroggydudeEntity.maybeAmbush / JumpScare). No máximo 8 s; colada
        // nele (3 blocos) ou lá no alto, a caçada normal.
        if (froggy.meltingAway() && target instanceof ServerPlayer sp && dist > 3.0D
                && target.getY() - froggy.getY() <= ELEVATED) {
            meltAway(sp);
            return;
        }
        // (v0.7.84) manhunt: o "corta caminho e espera" (e ele segue mapeando em volta de quem caça)
        if (target instanceof ServerPlayer runner && froggy.level() instanceof ServerLevel cutLevel
                && com.froggydude.world.Manhunt.hunting(cutLevel.getServer())) {
            com.froggydude.world.HuntPlan.trail(cutLevel, runner, targetVel);
            // carregou o mundo no meio do manhunt (nada disso é salvo): arma de novo, com a mesma espera do começo
            if (cutReadyAt < 0) armCutoffs(600);
            if (DEBUG_ON && froggy.tickCount % 5 == 0) {
                debug(String.format(java.util.Locale.ROOT, "mapa t=%d eu=%.1f,%.1f ela=%.1f,%.1f corte=%s", froggy.tickCount, froggy.getX(),
                        froggy.getZ(), runner.getX(), runner.getZ(), cut));
            }
            if (!rush && tickCut(runner, dist)) return;
            if (rush) dropCut();
        } else {
            dropCut(); // o manhunt acabou (ou o alvo não é jogador) no meio: nada de ficar "cortando caminho" pra sempre
        }
        // (v0.7.88) autocorreção: demorando demais pra chegar nela (muda o caminho; depois sai escondido de onde empacou)
        if (!rush && lateAct(target, dist)) return;
        // te viu de longe e sorteou o medo: o barulho sem aparecer antes da caçada (FarScare)
        if (!rush && farScare.tick(target, dist)) return;

        // a vítima subiu numa torre/parede: ele vai atrás, de quatro, parede acima.
        // Nada de ficar olhando de longe nem de puxar com a língua lá de baixo - antes,
        // se ela ficava na beirada (dava pra ver de baixo), ele usava a língua ou ficava
        // parado, e só subia se ela ficasse bem no meio, escondida.
        boolean elevated = target.getY() - froggy.getY() > ELEVATED;
        // IA Real: chegar sem ser visto ("I see you"), esperar no escuro, encarar de longe
        if (real.active() && real.tick(target, dist, elevated)) return;
        // a vítima veio pra cima dele: ele NÃO recua - avança junto e derruba (v0.3.4;
        // antes, no modo "só olhando", ele fugia de quem se aproximava e voltava depois)
        boolean charging = !elevated && dist <= 8.0D && approachSpeed(target) > 0.06D;
        // perto (ou lá em cima, ou vindo pra cima dele): acabou o "só olhando"
        if (froggy.isStalking() && (rush || dist <= 7.0D || elevated || charging)) {
            froggy.stopStalking();
        }
        if (froggy.isStalking()) {
            runStalk(target, dist);
            return;
        }
        // irritado: os ribbits sobem e ele só vem chegando - o ataque é depois de transformar
        boolean irked = froggy.isIrked();
        // (na fase 2 da IA Real ele não pula: a trombada vem do tail)
        if (!irked && charging && froggy.getAttackCooldown() <= 0 && !(real.active() && froggy.isFrenzyActive())
                && !irkNow(target, dist) && counterPounce(target, dist)) {
            return;
        }
        // alcançou quem foge: corre COLADO atrás uns 0,4 s (a zebra do vídeo) e dá o bote
        if (!irked && tail(target, dist, elevated)) return;
        // Extra/Máx: escudo levantado na cara dele - dá a volta antes de atacar
        if (!elevated && sidestepShield(target, dist)) return;

        // (v0.7.57) na disparada do fim da raiva 2 nada de pulo de longe: corre até colar e aí ataca
        if (!irked && froggy.getAttackCooldown() <= 0 && !(rush && dist > 4.0D)) {
            FroggyState next = pickAttack(target, dist, elevated);
            if (next != null) {
                // na hora de partir pra cima, às vezes a raiva vem antes do bote
                if (irkNow(target, dist)) return;
                beginAttack(next, target, dist);
                return;
            }
        }

        // fugindo dele: "get back here!", "you can run but you can't hide"... (na ordem)
        if (chaseTalk <= 0 && target instanceof Player && dist > 6.0D && approachSpeed(target) < -0.12D) {
            chaseTalk = froggy.speak(VoiceSituation.CHASE) ? 200 + froggy.getRandom().nextInt(200) : 20;
        } else if (dist > 6.0D && approachSpeed(target) < -0.12D && froggy.tickCount % 50 == 0
                && froggy.getRandom().nextBoolean()) {
            // fugindo dele, entre uma fala e outra: ribbit de raiva
            froggy.ribbit(2.0F);
        }

        // IA Real sem caminho: o cerco (come em volta, aparece na janela), a lava, o pulo calculado
        if (real.active() && real.stuck(target, dist, stuckTicks)) return;

        // sem salto de sapo na perseguição (v0.3.5): o salto cobria 7,5 blocos em 24
        // ticks (0,31 b/t), mais devagar que o galope - "parece um sapo pulando, bem
        // lento" (LM). Agora é galope o caminho todo, como o guepardo do original.
        if (dist > 2.0D) {
            double speed = chaseSpeed();
            if (routeStep(target, speed) || climbStep(target, speed)) {
                repathTicks = 0;
            } else if (dodgeAim(target, dist, speed) || beeline(target, dist, speed)) {
                repathTicks = 0;
            } else if (--repathTicks <= 0) {
                repathTicks = FroggyConfig.ai().ticks(4);
                if (!flank(target, dist) && !intercept(target, dist, speed)) {
                    froggy.getNavigation().moveTo(target, speed);
                }
            }
        } else {
            froggy.getNavigation().stop();
        }
        // preso do lado de fora (a vítima se trancou em casa / num buraco): come a passagem
        // o caminho acabou na beirada (lava, buraco, ela numa plataforma no ar) e ela está
        // ali, à vista: põe bloco na hora, como jogador - antes ele dava a volta procurando
        // e acabava entrando na lava
        // IA Real com ela lá em cima: o pulo calculado vem antes da torre e da língua no bloco dela
        boolean jumpFirst = real.active() && real.jumpFirst(target);
        if (!jumpFirst && froggy.tickCount % 10 == 0 && atPathEnd(target, dist) && moves.startBuilding(target)) return;
        // preso: come a passagem, arromba a porta - ou põe bloco
        // não consegue chegar nela: raiva
        if (stuckFor(target, dist) >= STUCK_TICKS / 2 && froggy.tickCount % 40 == 0) froggy.ribbit(2.0F);
        // (v0.7.71, LM 28/11: "ele se perde e quebra os blocos errados em vez de seguir o caminho que ela fez"; "ficou
        // quebrando blocos com a língua, sendo que dava pra subir") a ordem agora: o caminho dela (o rastro), subir (ela lá
        // em cima, com parede até ela), a porta da toca dela, e só então a parede em linha reta ou a torre
        if (!jumpFirst && stuckFor(target, dist) >= STUCK_TICKS
                && (followRoute(target) || climbToward(target)
                || (FroggyConfig.ai().breakIn && (startEatObstacle(target) || approachDoor(target)))
                || moves.startBuilding(target))) return;
        if (froggy.tickCount % 10 == 0) {
            net.minecraft.world.level.pathfinder.Path path = froggy.getNavigation().getPath();
            debug("persegue: dist=" + String.format("%.2f", dist) + " dy=" + String.format("%.2f", target.getY() - froggy.getY())
                    + " ela=" + String.format("%.3f", targetPace)
                    + " navFeita=" + froggy.getNavigation().isDone()
                    + " fim=" + (path == null ? "sem" : path.getEndNode() == null ? "?" : path.getEndNode().asBlockPos().toShortString()
                    + (path.canReach() ? " alcanca" : " parcial"))
                    + " pos=" + String.format("%.2f %.2f %.2f", froggy.getX(), froggy.getY(), froggy.getZ())
                    + " bateu=" + froggy.horizontalCollision + " subindo=" + froggy.isClimbing()
                    + " chao=" + froggy.onGround() + " visao=" + froggy.hasLineOfSight(target)
                    + " olhando=" + froggy.isStalking());
        }
    }

    // ---------------------------------------------------------------- cérebro

    /** O que a vítima está fazendo agora (o cérebro junta isso no "estilo" dela). */
    private void observe(LivingEntity target, double dist) {
        if (!(target instanceof Player)) return;
        if (target.getY() - froggy.getY() > ELEVATED) {
            froggy.observe(target, Style.TOWER, 0.5F);
        } else if (dist > 4.0D && approachSpeed(target) < -0.12D) {
            froggy.observe(target, Style.FLEE, 0.5F);
        }
        if (dist < 24.0D && !froggy.hasLineOfSight(target)) {
            froggy.observe(target, Style.HIDE, 0.5F);
        }
    }

    /**
     * Estratégia "cercar por trás": de longe, vai pra um ponto atrás de onde a
     * vítima está olhando (quem encara pra bater ou mirar o arco não vê ele
     * chegando); de perto, vai direto. Devolve false se não é pra cercar agora.
     */
    private boolean flank(LivingEntity target, double dist) {
        if (!FroggyConfig.ai().flank || froggy.getStrategy() != Strategy.FLANK || froggy.isFrenzyActive()
                || dist < 9.0D || dist > 40.0D) return false;
        Vec3 look = target.getViewVector(1.0F).multiply(1, 0, 1);
        if (look.lengthSqr() < 1.0E-4D) return false;
        Vec3 behind = target.position().subtract(look.normalize().scale(6.0D));
        return froggy.getNavigation().moveTo(behind.x, target.getY(), behind.z, chaseSpeed());
    }

    /**
     * Quem foge em linha reta é interceptado: ele corre pra onde a vítima VAI
     * estar (o rumo dela x o tempo que ele leva pra chegar), não pras costas
     * dela - corta caminho em curva, em volta de árvore, de casa. Devolve false
     * se não é pra interceptar agora.
     */
    private boolean intercept(LivingEntity target, double dist, double speed) {
        AiLevel ai = FroggyConfig.ai();
        if (!ai.intercept) return false;
        // Extra/Máx: corta caminho também de quem vai pulando enquanto corre (o pulo
        // correndo deixava a vítima "no ar" metade do tempo, e aí ele só ia atrás)
        if (dist < (ai.tricks ? 3.0D : 6.0D) || dist > 40.0D * ai.sense || (!target.onGround() && !ai.tricks)) return false;
        if (Math.abs(target.getY() - froggy.getY()) > 3.0D || approachSpeed(target) > -0.08D) return false;
        double lead = Math.min(30.0D, dist / 0.75D) * ai.lead;
        Vec3 aim = target.position().add(targetVel.x * lead, 0, targetVel.z * lead);
        return froggy.getNavigation().moveTo(aim.x, target.getY(), aim.z, speed);
    }

    /**
     * Caminho mais curto de verdade: vendo a vítima, no mesmo nível e com chão firme
     * e livre em linha reta até ela (sem buraco, lava, água funda nem parede), ele
     * corre RETO, sem os zigue-zagues do caminho de bloco em bloco do jogo. Mirando
     * onde ela vai estar, se está fugindo. Qualquer coisa no meio: volta pro
     * caminho calculado (que contorna, sobe e desce).
     */
    private boolean beeline(LivingEntity target, double dist, double speed) {
        AiLevel ai = FroggyConfig.ai();
        if (dist > 48.0D * ai.sense || froggy.isClimbing() || !froggy.onGround()) return false;
        if (!target.onGround() && !ai.tricks) return false;
        double up = target.onGround() ? 1.1D : 1.7D;
        if (Math.abs(target.getY() - froggy.getY()) > up || !froggy.hasLineOfSight(target)) return false;
        double lead = approachSpeed(target) < -0.08D ? Math.min(12.0D, dist / 0.75D) * ai.lead : 0.0D;
        Vec3 aim = target.position().add(targetVel.x * lead, 0, targetVel.z * lead);
        if (!clearRun(froggy.position(), aim)) {
            aim = target.position();
            if (!clearRun(froggy.position(), aim)) return false;
        }
        froggy.getNavigation().stop();
        froggy.getMoveControl().setWantedPosition(aim.x, target.getY(), aim.z, speed);
        return true;
    }

    /** Chão firme e passagem livre (1 bloco de degrau no máximo) em linha reta de a até b. */
    private boolean clearRun(Vec3 a, Vec3 b) {
        Level level = froggy.level();
        Vec3 d = b.subtract(a).multiply(1, 0, 1);
        double len = d.length();
        if (len < 0.5D) return true;
        Vec3 step = d.scale(0.5D / len);
        double y = a.y;
        Vec3 p = a;
        for (double done = 0.5D; done < len; done += 0.5D) {
            p = p.add(step);
            BlockPos feet = BlockPos.containing(p.x, y + 0.1D, p.z);
            if (!level.getFluidState(feet).isEmpty() || !level.getFluidState(feet.below()).isEmpty()) return false;
            boolean feetFree = level.getBlockState(feet).getCollisionShape(level, feet).isEmpty();
            boolean headFree = level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                    && level.getBlockState(feet.above(2)).getCollisionShape(level, feet.above(2)).isEmpty();
            if (!headFree) return false;
            if (!feetFree) {
                // degrau de 1 bloco: sobe (o pulo do MoveControl resolve)
                BlockPos up = feet.above();
                if (!level.getBlockState(up.above(2)).getCollisionShape(level, up.above(2)).isEmpty()) return false;
                y += 1.0D;
                continue;
            }
            BlockPos below = feet.below();
            if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                // degrau pra baixo de 1 bloco ainda vai; buraco mais fundo, não
                BlockPos below2 = below.below();
                if (level.getBlockState(below2).getCollisionShape(level, below2).isEmpty()) return false;
                y -= 1.0D;
            }
            var st = level.getBlockState(BlockPos.containing(p.x, y - 0.5D, p.z));
            if (st.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) || st.is(net.minecraft.world.level.block.Blocks.CAMPFIRE)
                    || st.is(net.minecraft.world.level.block.Blocks.CACTUS) || st.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH)
                    || st.is(net.minecraft.world.level.block.Blocks.POWDER_SNOW)) return false;
            if (level.getBlockState(feet).is(net.minecraft.world.level.block.Blocks.FIRE)
                    || level.getBlockState(feet).is(net.minecraft.world.level.block.Blocks.COBWEB)) return false;
        }
        return Math.abs(y - b.y) < 1.6D;
    }

    /**
     * Extra/Máx: miraram arco, besta ou tridente nele - em vez de vir reto (alvo
     * fácil), vem em ziguezague, trocando de lado a cada 0,4 s.
     */
    private boolean dodgeAim(LivingEntity target, double dist, double speed) {
        if (!FroggyConfig.ai().tricks || dist < 4.0D || dist > 40.0D || !froggy.onGround() || froggy.isClimbing()) {
            return false;
        }
        if (!aimingAtMe(target)) return false;
        Vec3 to = target.position().subtract(froggy.position()).multiply(1, 0, 1);
        if (to.lengthSqr() < 1.0E-4D) return false;
        to = to.normalize();
        Vec3 side = new Vec3(-to.z, 0, to.x).scale((froggy.tickCount / 8) % 2 == 0 ? 1.0D : -1.0D);
        Vec3 aim = froggy.position().add(to.scale(4.0D)).add(side.scale(2.5D));
        if (!clearRun(froggy.position(), aim)) return false;
        froggy.getNavigation().stop();
        froggy.getMoveControl().setWantedPosition(aim.x, froggy.getY(), aim.z, speed);
        return true;
    }

    /** Arco puxado, tridente pronto ou besta carregada, apontado pra ele (~20°). */
    private boolean aimingAtMe(LivingEntity target) {
        boolean ranged = false;
        if (target.isUsingItem()) {
            Item use = target.getUseItem().getItem();
            ranged = use instanceof BowItem || use instanceof CrossbowItem || use instanceof TridentItem;
        }
        if (!ranged) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack held = target.getItemInHand(hand);
                if (held.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(held)) {
                    ranged = true;
                    break;
                }
            }
        }
        if (!ranged) return false;
        Vec3 toMe = froggy.getEyePosition().subtract(target.getEyePosition());
        if (toMe.lengthSqr() < 1.0E-4D) return false;
        return target.getViewVector(1.0F).dot(toMe.normalize()) > 0.93D;
    }

    /**
     * Extra/Máx: a vítima com o escudo levantado virada pra ele - mordida e soco ali
     * não entram. Ele dá a volta pelo lado mais perto até sair da frente do escudo
     * e aí ataca (o escudo só para o que vem pela frente).
     */
    private boolean sidestepShield(LivingEntity target, double dist) {
        // (v0.7.72, LM 28/11: "os jogadores usam toda hora escudos... ele arranca o escudo e joga longe") do jogador
        // ele não desvia mais: vai de frente, o escudo segura o golpe e sai voando (FroggyHits.onShield)
        if (target instanceof Player) return false;
        if (!FroggyConfig.ai().tricks || !target.isBlocking() || dist > 6.0D || froggy.isClimbing()) return false;
        Vec3 look = target.getViewVector(1.0F).multiply(1, 0, 1);
        Vec3 toMe = froggy.position().subtract(target.position()).multiply(1, 0, 1);
        if (look.lengthSqr() < 1.0E-4D || toMe.lengthSqr() < 1.0E-4D) return false;
        look = look.normalize();
        toMe = toMe.normalize();
        if (look.dot(toMe) < 0.25D) return false; // já está fora da frente do escudo
        Vec3 side = new Vec3(-look.z, 0, look.x);
        if (side.dot(toMe) < 0) side = side.scale(-1.0D);
        Vec3 spot = target.position().add(side.scale(2.2D)).subtract(look.scale(1.2D));
        froggy.getNavigation().stop();
        froggy.getMoveControl().setWantedPosition(spot.x, target.getY(), spot.z, huntSpeed() * 0.8D);
        froggy.getLookControl().setLookAt(target, 40.0F, 40.0F);
        return true;
    }

    /**
     * Correndo colado atrás de quem foge (vídeo da zebra, 72,2-73,6 s: alcança,
     * corre junto ~0,4 s e dá o bote). Devolve true enquanto está colando ou se
     * acabou de dar o bote.
     */
    private boolean tail(LivingEntity target, double dist, boolean elevated) {
        boolean fleeing = !elevated && target.onGround() && approachSpeed(target) < -0.08D
                && Math.abs(target.getY() - froggy.getY()) < 1.2D && froggy.hasLineOfSight(target);
        if (!fleeing || dist > 3.4D || froggy.isClimbing()) {
            tailTicks = 0;
            return false;
        }
        if (froggy.getAttackCooldown() > 0 && tailTicks == 0) return false;
        tailTicks++;
        boolean ram = real.active() && froggy.isFrenzyActive();
        if (tailTicks < TAIL_TICKS || ram && dist > 2.2D && !touching(target, 0.4D)) {
            // 1,2 bloco atrás dela, no mesmo passo (um pouco mais rápido pra não perder);
            // na fase 2 da IA Real, colado até encostar
            Vec3 v = targetVel.multiply(1, 0, 1);
            Vec3 back = v.lengthSqr() > 1.0E-4D ? v.normalize().scale(ram ? -0.4D : -1.2D) : Vec3.ZERO;
            Vec3 aim = target.position().add(back).add(targetVel.scale(2.0D));
            froggy.getNavigation().stop();
            froggy.getMoveControl().setWantedPosition(aim.x, target.getY(), aim.z,
                    chaseSpeed() * 1.05D);
            froggy.getLookControl().setLookAt(target, 60.0F, 60.0F);
            return true;
        }
        if (ram) {
            // fase 2 da IA Real (Grox 5:28): nada de pulo - cola até encostar e derruba na trombada
            tailTicks = 0;
            debug("fase 2 real: trombada sem pulo, dist=" + String.format("%.2f", dist));
            hurtNoKnockback(target, 5.0F);
            froggy.spawnBlood(target, 5);
            beginSmash(FroggyState.CHASE, target, 1.4F);
            return true;
        }
        tailTicks = 0;
        FroggyState only = debugAttackKind();
        if (only != null && only != FroggyState.JUMP_PIN) return false;
        debug("colou atrás " + TAIL_TICKS + " ticks: bote, dist=" + String.format("%.2f", dist));
        // de perto o bote baixo agarra na trombada (ver runAttack JUMP_PIN)
        beginAttack(FroggyState.JUMP_PIN, target, dist);
        return true;
    }

    /**
     * Há quanto tempo ele não consegue chegar mais perto da vítima, sem enxergar ela
     * ou sem caminho até ela (trancada). Conta mesmo se ele estiver se mexendo: na
     * caixa fechada ele subia a parede, caía e subia de novo sem nunca "ficar parado".
     */
    private int stuckFor(LivingEntity target, double dist) {
        net.minecraft.world.level.pathfinder.Path path = froggy.getNavigation().getPath();
        boolean cantReach = path == null || !path.canReach() || froggy.getNavigation().isDone();
        // sem ver ela mas correndo por um caminho que chega (dando a volta na casa até a
        // porta do outro lado): não é estar preso. Antes contava, e no meio da volta ele
        // largava o caminho pro cerco e pra língua na parede
        Vec3 v = froggy.getDeltaMovement();
        boolean running = !cantReach && v.x * v.x + v.z * v.z > 0.0025D;
        boolean blocked = cantReach || !froggy.hasLineOfSight(target) && !running;
        // (v0.7.27) transformado também conta: antes, na fase 2 o contador zerava sempre e ele ficava ~30 s parado do
        // lado da caixa/casa onde ela se trancou, sem comer a parede nem usar a língua, até a transformação acabar
        if (dist <= 2.5D || dist > 24.0D || !blocked) {
            bestDist = dist;
            stuckTicks = 0;
            return 0;
        }
        if (dist < bestDist - 0.75D) {
            bestDist = dist;
            stuckTicks = 0;
        }
        return ++stuckTicks;
    }

    /**
     * (v0.7.71, LM 28/11: "ele se perde e quebra os blocos errados, em vez de seguir o caminho que ela fez") Empacou:
     * antes de quebrar parede, vai pelo CAMINHO DELA (o rastro de cheiro, na ordem em que ela passou: a porta por onde
     * entrou, a escada que subiu, a volta que deu). Pega o ponto mais adiantado do rastro que dá pra alcançar andando
     * daqui (o caminho do jogo desiste em rota longa ou torta; de ponto em ponto ele chega).
     */
    private boolean followRoute(LivingEntity target) {
        if (!(target instanceof net.minecraft.server.level.ServerPlayer p)
                || !(froggy.level() instanceof net.minecraft.server.level.ServerLevel sl)) return false;
        if (froggy.tickCount < routeRetryAt) return false;
        routeRetryAt = froggy.tickCount + 20;
        java.util.List<Vec3> route = com.froggydude.brain.Scent.route(sl, p.getUUID(), froggy.position(), 16.0D);
        if (route.size() < 2) return false;
        // o ponto do caminho dela a ~20, 12, 6 e 3 blocos daqui (medido PELO caminho): o mais adiantado que dá pra
        // alcançar andando. Pontos perto um do outro: ele não larga o caminho no meio (antes ia 45 blocos de uma vez,
        // o tempo vencia no meio e ele voltava pro ponto mais perto em linha reta: o vai e volta)
        double[] along = new double[route.size()];
        for (int i = 1; i < route.size(); i++) along[i] = along[i - 1] + route.get(i).distanceTo(route.get(i - 1));
        int last = -1;
        for (double want : new double[]{20.0D, 12.0D, 6.0D, 3.0D}) {
            int i = 0;
            while (i < route.size() - 1 && along[i] < want) i++;
            if (i == last) continue;
            last = i;
            Vec3 m = route.get(i);
            if (m.distanceToSqr(froggy.position()) < 4.0D) continue;
            net.minecraft.world.level.pathfinder.Path path = froggy.getNavigation().createPath(BlockPos.containing(m), 0);
            if (path == null || !path.canReach()) continue;
            routeGoal = m;
            routeBest = froggy.position().distanceTo(m);
            routeUntil = froggy.tickCount + 60;
            froggy.getNavigation().moveTo(path, chaseSpeed());
            stuckTicks = 0;
            froggy.brainLog(String.format(java.util.Locale.ROOT, "seguindo o caminho que %s fez (%.0f blocos adiante no rastro)",
                    p.getScoreboardName(), along[i]));
            return true;
        }
        return false;
    }

    /**
     * Indo pelo caminho dela: chegou no ponto, o próximo; viu ela perto, vai direto. Enquanto avança, insiste; 3 s sem
     * avançar, replaneja dali (sem voltar pro começo).
     */
    private boolean routeStep(LivingEntity target, double speed) {
        if (routeGoal == null) return false;
        if (froggy.distanceTo(target) < 10.0D && froggy.hasLineOfSight(target)) {
            routeGoal = null;
            return false;
        }
        double d = froggy.position().distanceTo(routeGoal);
        if (d < 2.0D || froggy.tickCount >= routeUntil) {
            routeGoal = null;
            routeRetryAt = 0;
            return followRoute(target);
        }
        if (d < routeBest - 0.5D) {
            routeBest = d;
            routeUntil = froggy.tickCount + 60;
        }
        if (froggy.tickCount % 10 == 0 || froggy.getNavigation().isDone()) {
            froggy.getNavigation().moveTo(routeGoal.x, routeGoal.y, routeGoal.z, speed);
        }
        return true;
    }

    /**
     * (v0.7.71, LM 28/11: "ficou quebrando os blocos com a língua, sendo que dava pra subir") Ela está lá em cima e tem
     * parede até ela (muro, torre, casa): sobe, em vez de quebrar. Liga o modo "subindo" ({@link #climbStep}).
     */
    private boolean climbToward(LivingEntity target) {
        if (froggy.tickCount < climbGiveUpUntil || target.getY() - froggy.getY() <= 1.5D || !froggy.canClimbTo(target)) {
            return false;
        }
        if (climbTrySince < 0) {
            climbTrySince = froggy.tickCount;
            climbTryY = froggy.getY();
            froggy.brainLog("dá pra subir até " + target.getName().getString() + ": subindo (sem quebrar nada)");
        }
        stuckTicks = 0;
        return true;
    }

    /**
     * Subindo até ela, a cada tick: de perto vai reto até a parede (encostando, a escalada liga sozinha); de longe, o
     * caminho até o pé dela. 5 s sem ganhar altura: desiste por 10 s (a porta, a língua e a torre tentam).
     */
    private boolean climbStep(LivingEntity target, double speed) {
        if (climbTrySince < 0) return false;
        if (target.getY() - froggy.getY() <= 1.0D) {
            climbTrySince = -1; // chegou lá em cima
            return false;
        }
        if (froggy.getY() > climbTryY + 1.0D) {
            climbTrySince = froggy.tickCount;
            climbTryY = froggy.getY();
        } else if (froggy.tickCount - climbTrySince > 100) {
            climbGiveUpUntil = froggy.tickCount + 200;
            climbTrySince = -1;
            froggy.brainLog("não consegui subir até " + target.getName().getString() + ": outro jeito");
            return false;
        }
        double dx = target.getX() - froggy.getX(), dz = target.getZ() - froggy.getZ();
        if (dx * dx + dz * dz < 36.0D || froggy.isClimbing()) {
            froggy.getNavigation().stop();
            froggy.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), speed);
        } else if (froggy.tickCount % 10 == 0 || froggy.getNavigation().isDone()) {
            froggy.getNavigation().moveTo(target.getX(), target.getY(), target.getZ(), speed);
        }
        return true;
    }

    /**
     * Ele já está no ponto mais perto que dá pra chegar andando (o fim do caminho
     * parcial), a vítima ainda longe e à vista: andar não resolve mais.
     */
    private boolean atPathEnd(LivingEntity target, double dist) {
        if (dist <= 2.5D || dist > 24.0D || !froggy.onGround() || !froggy.hasLineOfSight(target)) return false;
        net.minecraft.world.level.pathfinder.Path p = froggy.getNavigation().createPath(target, 0);
        if (p == null || p.canReach() || p.getEndNode() == null) return false;
        // até 3 blocos antes: galopando ele passava da beirada e caía na lava antes de checar
        return p.getEndNode().asBlockPos().distSqr(froggy.blockPosition()) <= 9;
    }

    /**
     * A vítima se trancou: ele derruba o bloco entre os dois (porta de madeira,
     * tábua, vidro, terra, pedra - nada de ferro, obsidiana, bedrock). Na frente
     * (parede, porta, janela): tiros de língua, até 6 blocos. Lá em cima do
     * telhado com ela embaixo: come o telhado. Respeita mobGriefing.
     */
    private boolean startEatObstacle(LivingEntity target) {
        Level level = froggy.level();
        if (!froggy.onGround() || !net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(level, froggy)) return false;
        BlockPos pick = null;
        boolean below = false;
        double hdx = target.getX() - froggy.getX(), hdz = target.getZ() - froggy.getZ();
        double hd = Math.sqrt(hdx * hdx + hdz * hdz);
        if (target.getY() < froggy.getY() - 1.5D && hd < 3.0D) {
            BlockPos under = froggy.blockPosition().below();
            if (edible(level, under)) {
                pick = under;
                below = true;
            }
        }
        // (v0.7.71) a porta da toca dela primeiro (é por onde ela entrou); a parede em linha reta só sem porta ao alcance
        if (pick == null) pick = doorInReach(level, target);
        if (pick == null) {
            Vec3 from = froggy.position().add(0, 0.5D, 0);
            for (double y : new double[]{0.5D, 1.5D}) {
                var hit = level.clip(new net.minecraft.world.level.ClipContext(froggy.position().add(0, y, 0),
                        target.position().add(0, Math.min(y, target.getBbHeight() - 0.2D), 0),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, froggy));
                if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                        && hit.getLocation().distanceTo(from) < TONGUE_BREAK_RANGE && edible(level, hit.getBlockPos())) {
                    pick = hit.getBlockPos();
                    break;
                }
            }
        }
        if (pick == null) return false;
        eating = pick;
        eatProgress = 0;
        float hardness = level.getBlockState(pick).getDestroySpeed(level, pick);
        froggy.getNavigation().stop();
        String name = level.getBlockState(pick).getBlock().getName().getString();
        if (below) {
            shooting = false;
            eatNeeded = 10 + Math.round(hardness * 8.0F);
            froggy.setFroggyState(FroggyState.FEEDING);
            froggy.brainLog("a vítima se escondeu embaixo: comendo " + name + " em " + pick.toShortString());
        } else {
            shooting = true;
            shotsTotal = shotsLeft = Math.max(1, Math.round(hardness));
            beginShot(pick);
            froggy.brainLog("a vítima se trancou: língua em " + name + " em " + pick.toShortString()
                    + " (" + shotsTotal + (shotsTotal == 1 ? " tiro)" : " tiros)"));
        }
        return true;
    }

    /** Porta/alçapão/portão da toca da vítima que dá pra acertar com a língua daqui. */
    @javax.annotation.Nullable
    private BlockPos doorInReach(Level level, LivingEntity target) {
        BlockPos at = froggy.blockPosition();
        Vec3 mouth = froggy.position().add(0, froggy.getBbHeight() * 0.88D, 0);
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-6, -2, -6), at.offset(6, 3, 6))) {
            if (!isDoorLike(level, pos) || !edible(level, pos)) continue;
            if (pos.distSqr(target.blockPosition()) > 8 * 8) continue; // é da toca dela
            Vec3 c = Vec3.atCenterOf(pos);
            double d = c.distanceTo(mouth);
            if (d > TONGUE_BREAK_RANGE || d >= bestD) continue;
            var hit = level.clip(new net.minecraft.world.level.ClipContext(mouth, c,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, froggy));
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)) {
                best = pos.immutable();
                bestD = d;
            }
        }
        return best;
    }

    /** Trancada sem parede que ele quebre: vai pra frente da porta (o próximo tique arromba). */
    private boolean approachDoor(LivingEntity target) {
        if (froggy.tickCount % 20 != 0) return doorWalk != null;
        Level level = froggy.level();
        BlockPos t = target.blockPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(t.offset(-8, -3, -8), t.offset(8, 3, 8))) {
            if (!isDoorLike(level, pos) || !edible(level, pos)) continue;
            double d = pos.distSqr(froggy.blockPosition());
            if (d < bestD) {
                bestD = d;
                best = pos.immutable();
            }
        }
        boolean changed = best != null && !best.equals(doorWalk);
        doorWalk = best;
        if (best == null) return false;
        // um ponto 2 blocos pra fora da porta, do lado oposto ao da vítima
        Vec3 door = Vec3.atBottomCenterOf(best);
        Vec3 out = door.subtract(target.position()).multiply(1, 0, 1);
        out = out.lengthSqr() < 1.0E-4D ? new Vec3(1, 0, 0) : out.normalize();
        Vec3 spot = door.add(out.scale(2.0D));
        froggy.getNavigation().moveTo(spot.x, door.y, spot.z, huntSpeed());
        if (changed) froggy.brainLog("trancada sem parede que quebre: indo arrombar a porta em " + best.toShortString());
        return true;
    }

    @javax.annotation.Nullable
    private BlockPos doorWalk;

    /**
     * Quebra sem deixar item. Porta tem duas metades: quebrando uma, o jogo
     * derrubava a outra como item (a vítima ganhava a porta de volta).
     */
    private void destroyNoDrops(Level level, BlockPos pos) {
        FroggyDoorGoal.destroyNoDrops(level, pos, froggy);
    }

    private static boolean isDoorLike(Level level, BlockPos pos) {
        var block = level.getBlockState(pos).getBlock();
        return block instanceof net.minecraft.world.level.block.DoorBlock
                || block instanceof net.minecraft.world.level.block.TrapDoorBlock
                || block instanceof net.minecraft.world.level.block.FenceGateBlock;
    }

    /** Até onde ele derruba parede com a língua (o chicote alcança 8). */
    private static final double TONGUE_BREAK_RANGE = 6.0D;

    private void beginShot(BlockPos pos) {
        fired1 = false;
        shotGap = 0;
        froggy.setFroggyState(FroggyState.TONGUE_WHIP);
        froggy.openMouth(FroggyState.TONGUE_WHIP.durationTicks + 4);
        aimAtBlock(pos);
        froggy.onTongueOut();
    }

    private void aimAtBlock(BlockPos pos) {
        Vec3 c = Vec3.atCenterOf(pos);
        froggy.faceDirection(c.x - froggy.getX(), c.z - froggy.getZ());
        froggy.getLookControl().setLookAt(c.x, c.y, c.z, 90.0F, 90.0F);
        Vec3 mouth = froggy.position().add(0, froggy.getBbHeight() * 0.88D, 0);
        froggy.setTongueLength((float) Math.min(mouth.distanceTo(c), 8.0D));
    }

    /** Um tiro de língua no bloco por vez; quebra no último. */
    private void runTongueShots(LivingEntity target) {
        Level level = froggy.level();
        BlockPos pos = eating;
        boolean reachable = froggy.distanceTo(target) < 3.0D && froggy.hasLineOfSight(target);
        if (pos == null || reachable || !edible(level, pos)
                || froggy.position().add(0, 1.0D, 0).distanceTo(Vec3.atCenterOf(pos)) > TONGUE_BREAK_RANGE + 1.5D) {
            stopEating();
            return;
        }
        froggy.getNavigation().stop();
        froggy.setDeltaMovement(0, froggy.getDeltaMovement().y, 0);
        if (shotGap > 0) {
            // a língua voltou pra boca; mais um
            if (--shotGap == 0) beginShot(pos);
            else aimAtBlock(pos);
            return;
        }
        int t = froggy.getStateTicks();
        if (t < 8) aimAtBlock(pos);
        if (!fired1 && t >= 8) {
            fired1 = true;
            shotsLeft--;
            var st = level.getBlockState(pos);
            level.playSound(null, pos, st.getSoundType().getHitSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.2F, 0.8F);
            if (level instanceof net.minecraft.server.level.ServerLevel sl) {
                Vec3 c = Vec3.atCenterOf(pos);
                sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, st),
                        c.x, c.y, c.z, 12, 0.3D, 0.3D, 0.3D, 0.1D);
            }
            if (shotsLeft <= 0) {
                level.destroyBlockProgress(froggy.getId(), pos, -1);
                if (net.minecraftforge.event.ForgeEventFactory.onEntityDestroyBlock(froggy, pos, st)) {
                    destroyNoDrops(level, pos); // estourou: não sobra nada
                }
            } else {
                level.destroyBlockProgress(froggy.getId(), pos, Math.min(9, (shotsTotal - shotsLeft) * 10 / shotsTotal));
            }
        }
        if (t >= FroggyState.TONGUE_WHIP.durationTicks) {
            froggy.setTongueLength(0F);
            if (shotsLeft > 0) {
                // a língua volta, e o cliente precisa ver outro estado pra recomeçar a animação
                froggy.setFroggyState(FroggyState.CHASE);
                shotGap = 4;
            } else {
                stopEating();
                repathTicks = 0;
                // se ainda estiver tapado, emenda o próximo bloco logo
                stuckTicks = STUCK_TICKS - 10;
            }
        }
    }

    private static boolean edible(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.isAir() || state.getCollisionShape(level, pos).isEmpty()) return false;
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0.0F || state.hasBlockEntity()) return false;
        // porta, alçapão e portão ele arromba até de ferro (5 tiros de língua)
        var block = state.getBlock();
        if (block instanceof net.minecraft.world.level.block.DoorBlock
                || block instanceof net.minecraft.world.level.block.TrapDoorBlock
                || block instanceof net.minecraft.world.level.block.FenceGateBlock) {
            return hardness <= 5.0F;
        }
        return hardness <= 3.0F;
    }

    private void runEatObstacle(LivingEntity target) {
        if (shooting) {
            runTongueShots(target);
            return;
        }
        Level level = froggy.level();
        BlockPos pos = eating;
        // abriu passagem de outro jeito ou a vítima veio pra perto: larga o bloco e ataca
        boolean reachable = froggy.distanceTo(target) < 3.0D && froggy.hasLineOfSight(target);
        if (pos == null || reachable || !edible(level, pos) || froggy.position().distanceTo(Vec3.atCenterOf(pos)) > 3.5D) {
            stopEating();
            return;
        }
        froggy.getNavigation().stop();
        froggy.setDeltaMovement(0, froggy.getDeltaMovement().y, 0);
        froggy.faceDirection(pos.getX() + 0.5D - froggy.getX(), pos.getZ() + 0.5D - froggy.getZ());
        if (froggy.getFroggyState() != FroggyState.FEEDING) froggy.setFroggyState(FroggyState.FEEDING);
        eatProgress++;
        level.destroyBlockProgress(froggy.getId(), pos, Math.min(9, eatProgress * 10 / eatNeeded));
        if (eatProgress % 7 == 0) froggy.onChew();
        if (eatProgress >= eatNeeded) {
            if (net.minecraftforge.event.ForgeEventFactory.onEntityDestroyBlock(froggy, pos, level.getBlockState(pos))) {
                destroyNoDrops(level, pos); // comeu: não sobra nada
            }
            stopEating();
            repathTicks = 0;
            // se ainda estiver tapado, emenda o próximo bloco logo
            stuckTicks = STUCK_TICKS - 10;
        }
    }

    private void stopEating() {
        if (eating != null) froggy.level().destroyBlockProgress(froggy.getId(), eating, -1);
        eating = null;
        FroggyState st = froggy.getFroggyState();
        if (st == FroggyState.FEEDING || shooting && st == FroggyState.TONGUE_WHIP) froggy.setFroggyState(FroggyState.CHASE);
        if (shooting) froggy.setTongueLength(0F);
        shooting = false;
        shotGap = 0;
    }

    /** Derrubando algo que tapa o caminho (não larga o alvo por não ver: ele está ali atrás). */
    public boolean isBreaking() {
        return eating != null;
    }

    /** (v0.7.71) Indo pelo caminho que ela fez, ou subindo até ela: também não larga o alvo por não ver (o muro tapa). */
    public boolean isOnRoute() {
        return routeGoal != null || climbTrySince >= 0;
    }

    // ---------------------------------------------------------------- apavorar

    /**
     * Segue de longe (7 a 13 blocos) num galope lento, para e encara. Nunca
     * recua: se a vítima chega perto (ou vem pra cima dele), o "só olhando"
     * acaba e ele ataca (ver tick).
     */
    private void runStalk(LivingEntity target, double dist) {
        froggy.getLookControl().setLookAt(target, 30.0F, 30.0F);
        // brincando com a vítima de longe: às vezes a dancinha de jogador
        if (froggy.tickCount % 20 == 0 && moves.maybeDance(target, dist)) return;
        // andando como gente: de vez em quando um pulo à toa
        if (froggy.onGround() && froggy.getNavigation().isInProgress() && froggy.getRandom().nextInt(60) == 0) {
            froggy.getJumpControl().jump();
        }
        if (--repathTicks > 0) return;
        repathTicks = 10;
        if (dist > 13.0D) {
            froggy.getNavigation().moveTo(target, STALK_SPEED);
        } else {
            froggy.getNavigation().stop();
        }
    }

    /** Quanto a vítima está vindo NA DIREÇÃO dele (blocos por tick; < 0 = se afastando). */
    double approachSpeed(LivingEntity target) {
        Vec3 toFroggy = froggy.position().subtract(target.position()).multiply(1, 0, 1);
        double len = toFroggy.length();
        if (len < 1.0E-3D) return 0.0D;
        return (targetVel.x * toFroggy.x + targetVel.z * toFroggy.z) / len;
    }

    /**
     * Contra-ataque: a vítima avançou pra cima dele, ele avança junto e derruba.
     * Usa o bote baixo (JUMP_PIN), que já agarra na trombada quando ela chega
     * antes do pulo - então vale de perto também (antes só a partir de 3,5 blocos).
     */
    private boolean counterPounce(LivingEntity target, double dist) {
        if (dist < 1.2D || counterCooldown > 0) return false;
        if (!target.onGround() || Math.abs(target.getY() - froggy.getY()) > 1.4D) return false;
        if (!froggy.hasLineOfSight(target) || froggy.isClimbing()) return false;
        FroggyState only = debugAttackKind();
        if (only != null && only != FroggyState.JUMP_PIN) return false;
        debug("contra-ataque: vítima vindo a " + String.format("%.2f", approachSpeed(target)) + " b/t, dist=" + String.format("%.2f", dist));
        counterCooldown = FroggyConfig.ai().ticks(COUNTER_COOLDOWN);
        beginAttack(FroggyState.JUMP_PIN, target, dist);
        return true;
    }

    // ---------------------------------------------------------------- IA Real

    /**
     * O bote agora (o fim do "I see you", a vítima chegando no escuro): de 2,5 a
     * 7,5 blocos, no chão e à vista; mais perto que isso, a trombada do bote baixo.
     */
    boolean realPounce(LivingEntity target, double dist) {
        if (dist > 7.5D || !froggy.onGround() || froggy.isClimbing() || !froggy.hasLineOfSight(target)) return false;
        if (dist >= 2.5D && (!canPounce(target, JUMP_PIN_LAUNCH + JUMP_PIN_AIR, 7.5D)
                || !pounceClear(target, JUMP_PIN_VY, JUMP_PIN_AIR))) return false;
        beginAttack(FroggyState.JUMP_PIN, target, dist);
        return true;
    }

    /**
     * IA Real: o arco do bote até onde ela vai estar passa livre (sem tronco, galho,
     * folha nem parede no meio)? Na floresta o bote batia na árvore e caía longe.
     */
    private boolean pounceClear(LivingEntity target, double vy0, int airTicks) {
        Vec3 aim = target.position().add(targetVel.x * airTicks, 0, targetVel.z * airTicks);
        double dx = aim.x - froggy.getX(), dz = aim.z - froggy.getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < 1.0E-3D) return true;
        double vh = Math.max(1.0D, d - PIN_DISTANCE) / horizontalFactor(airTicks);
        return RealTactics.clearArc(froggy, froggy.position(), new Vec3(dx / d * vh, vy0, dz / d * vh), airTicks);
    }

    /** Há quanto tempo ele não chega mais perto (ver stuckFor). */
    int stuckTicks() {
        return stuckTicks;
    }

    /**
     * IA Real (v0.6): de tocaia no canto do teto, ele se solta e se joga em cima dela
     * (LM: "pulando contra o jogador, empurrando ou derrubando o jogador"). Metade das
     * vezes só empurra: ela voa de costas e ele já sai correndo atrás; na outra cai
     * montado, como no bote (o fim que a tocaia mandou: devorar).
     */
    public void ceilingDive(LivingEntity target) {
        beginAttack(FroggyState.CEILING_DIVE, target, froggy.distanceTo(target));
        launched = true;
        diveShove = froggy.getRandom().nextBoolean();
        double dx = target.getX() - froggy.getX(), dz = target.getZ() - froggy.getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        // se solta sem impulso pra cima: conta os ticks da queda até a altura dela
        double dy = target.getY() - froggy.getY(), y = 0.0D, vy = 0.0D;
        int n = 1;
        for (; n < 40 && y > dy; n++) {
            y += vy;
            vy = (vy - 0.08D) * 0.98D;
        }
        // no ar a velocidade de lado perde 9% por tick: chega meio bloco antes dela
        double vh = Math.min(1.4D, Math.max(0.0D, d - 0.5D) * (1.0D - AIR_FRICTION) / (1.0D - Math.pow(AIR_FRICTION, n)));
        if (d > 1.0E-3D) {
            froggy.faceDirection(dx, dz);
            froggy.setDeltaMovement(dx / d * vh, 0.0D, dz / d * vh);
        }
        froggy.setNoFallTicks(60);
        froggy.hasImpulse = true;
        debug(String.format("bote do teto: dist=%.1f queda=%.1f ticks=%d %s", d, -dy, n, diveShove ? "empurra" : "monta"));
    }

    /** O bote do teto que só empurra: ela voa de costas, tonta, e ele já vai atrás. */
    private void shove(LivingEntity target) {
        hurtNoKnockback(target, 4.0F);
        froggy.spawnBlood(target, 3);
        target.knockback(1.3D, froggy.getX() - target.getX(), froggy.getZ() - target.getZ());
        target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.25D, 0.0D));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, false, false));
        if (target instanceof ServerPlayer player) {
            player.setSprinting(false);
            player.hurtMarked = true;
            ModNetwork.sendEffects(player, 1.3F, 14, 0, froggy.getId());
        }
        attackHit = true;
        froggy.ribbit(1.5F);
    }

    /** IA Real indo pra um ponto de onde vê a vítima (pro pulo calculado): não larga o alvo. */
    /** Começar a caçada mais longe que isso é "te ver de longe" (o sorteio do FarScare). */
    public static final double FAR_SPOT = FarScare.FAR;

    /** Quem ele viu de longe nessa caçada (já sorteou: atacar direto ou o barulho sem aparecer). */
    @javax.annotation.Nullable
    private java.util.UUID farFor;

    /**
     * Começo de caçada com a vítima longe (mais de {@link FarScare#FAR}): o sorteio do LM -
     * {@code scare} = primeiro o barulho sem aparecer, senão ataca direto (sem brincadeira).
     */
    public void decideFar(net.minecraft.server.level.ServerPlayer p, boolean scare) {
        farFor = p.getUUID();
        if (scare) farScare.start(p);
        else farScare.stop();
    }

    /** Assustando de outro jeito agora (o barulho de longe): sem jumpscare. */
    boolean scaring() {
        return farScare.active();
    }

    /** O jumpscare caiu em cima dela: o esmagamento curto (a cutscene) e depois solta. */
    void jumpscareSmash(net.minecraft.server.level.ServerPlayer p) {
        beginSmash(FroggyState.JUMP_PIN, p, 2.2F);
        stateLength = JumpScare.SMASH_TICKS;
        jumpscareRelease = true;
    }

    boolean farDecided(net.minecraft.world.entity.player.Player p) {
        return farFor != null && farFor.equals(p.getUUID());
    }

    public boolean holdsTarget() {
        // no susto de longe e no jumpscare ele some de propósito: sabe onde ela está
        if (farScare.active() || jumpScare.active() || noEscape.active()) return true;
        // (v0.7.84) cortando caminho: escondido atrás da moita ele também não vê ela, mas sabe pra onde ela vem (antes,
        // 3 s sem ver e o alvo caía bem na hora do bote: ia farejar o rastro)
        if (cutting()) return true;
        if (!real.active()) return false;
        if (real.planningReach()) return true;
        // ela subiu num lugar logo acima dele (plataforma, torre): ele sabe onde ela está,
        // mesmo sem ver lá debaixo (antes largava o alvo antes de procurar de onde pular)
        LivingEntity t = froggy.getTarget();
        if (t == null || t.getY() - froggy.getY() <= 2.0D) return false;
        double dx = t.getX() - froggy.getX(), dz = t.getZ() - froggy.getZ();
        return dx * dx + dz * dz < 144.0D;
    }

    /** (v0.7.54) O fim da emboscada na floresta: ela virou pro barulho e ele pula (o bote baixo). */
    /** (v0.7.57) O fim da raiva 2 com ela ainda perto: o pulo teleguiado em velocidade absurda que arranca o braço. */
    private boolean rage2Strike;

    /**
     * (v0.7.57, LM 23/11: "se o jogador continuar perto, ele pula direto no jogador em velocidade absurda e já arranca o
     * braço") o castigo de quem não fugiu da raiva 2: o bote baixo, mas sai na hora e voa reto e teleguiado nela
     * (~1,6 blocos/tick), e ao encostar já crava os dentes no ombro e arranca o braço (sem braço pra arrancar: a marreta).
     */
    public void rage2Strike(LivingEntity target) {
        real.skipAnnounce(1200);
        rage2Strike = true;
        beginAttack(FroggyState.JUMP_PIN, target, froggy.distanceTo(target));
    }

    /** (v0.7.57) A disparada do fim da raiva 2: nada de parar pra anunciar o "I see you" no meio. */
    public void skipAnnounce(int ticks) {
        real.skipAnnounce(ticks);
    }

    /** (v0.7.58) Pelo comando: a análise do beco agora (texto) e o próximo sem esperar o intervalo. */
    public String noEscapeCheck(net.minecraft.server.level.ServerPlayer p, boolean force) {
        if (force) noEscape.force();
        if (!(froggy.level() instanceof net.minecraft.server.level.ServerLevel level)) return "?";
        NoEscape.Result r = NoEscape.analyze(level, p, froggy);
        return String.format(java.util.Locale.ROOT, "%s: %s (beco %d células, caminho %d, parede mais fácil %s)",
                r.trapped() ? "SEM SAÍDA" : "tem saída", r.why(), r.region(), r.path().size(),
                r.digTicks() < 0 ? "inquebrável" : r.digTicks() + " ticks"
                        + (r.digAt() == null ? "" : " em " + r.digAt().toShortString()));
    }

    public boolean noEscapeActive() {
        return noEscape.active();
    }

    /** (v0.7.58) Farejando: ela entrou num beco sem saída? (FroggyTrackGoal: aí ele "sabe" onde ela está). */
    public boolean noEscapeSmell(net.minecraft.server.level.ServerPlayer p) {
        if (!noEscape.ready() || !(froggy.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
        return NoEscape.analyze(level, p, froggy).trapped();
    }

    // ---------------------------------------------------------------- plano do manhunt (v0.7.80)

    /** O 1º ataque que o plano do manhunt escolheu pelo terreno (null = nenhum) e até quando ele vale. */
    @javax.annotation.Nullable
    private FroggyState plannedFirst;
    private int plannedUntil;

    /** O plano (HuntPlan): o próximo ataque que der contra ela é esse, sem sorteio, até {@code ticks} daqui. */
    public void planFirstAttack(FroggyState s, int ticks) {
        plannedFirst = s;
        plannedUntil = froggy.tickCount + ticks;
    }

    /** O plano: o susto no escuro na 1ª vez que ela perder ele de vista, sem sorteio nem esperar dias. */
    public void planJumpscare(int ticks) {
        jumpScare.plan(froggy.tickCount + ticks);
    }

    // ---------------------------------------------------------------- autocorreção (v0.7.88)

    /** Sem chegar mais perto dela por tanto tempo (caçando de verdade): muda o caminho. */
    private static final int LATE_REPLAN = 500;
    /** Depois de mudar o caminho, mais tanto tempo sem chegar perto: sai escondido de onde empacou. */
    private static final int LATE_ESCAPE = 400;
    /** Entre uma saída escondida e outra. */
    private static final int LATE_ESCAPE_COOLDOWN = 1200;

    @javax.annotation.Nullable
    private LivingEntity lateFor;
    private double lateBest = Double.MAX_VALUE;
    private int lateBestAt;
    /** 0 = normal; 1 = já mudou o caminho e segue sem chegar. */
    private int lateStage;
    private int lateEscapeReady;
    private int lateSeenLogAt = -1000;

    /**
     * (v0.7.88, LM 25/11: "autocorreção do mod: o froggydude vê que tá demorando demais para pegar o player, sendo que já
     * era para ele ter chegado. Aí ele vê o local onde tá e planeja para sair dali/teleporta") O relógio, a cada 1 s: a
     * menor distância até ela e quando ele chegou nela. Não corre enquanto ele faz alguma coisa de propósito (atacando,
     * comendo parede, encarando de longe, chegando de mansinho, cortando caminho, sumindo pro plano, no susto, na
     * espreita, colado nela): aí não é "demorar", é a tática.
     */
    private void lateWatch(LivingEntity target, double dist, FroggyState state) {
        int now = froggy.tickCount;
        if (target != lateFor) {
            lateFor = target;
            lateBest = dist;
            lateBestAt = now;
            lateStage = 0;
            return;
        }
        boolean busy = !(target instanceof ServerPlayer p) || p.isCreative() || p.isSpectator() || dist <= 4.0D
                || state != FroggyState.CHASE || eating != null || cutting() || froggy.isStalking() || froggy.meltingAway()
                || farScare.active() || jumpScare.active() || noEscape.active() || moves.building() || moves.dancing()
                || froggy.isMocking(target) || froggy.rage2Rushing() || real.active() && real.deliberate();
        if (busy || dist < lateBest - 2.0D) {
            lateBest = Math.min(lateBest, dist);
            lateBestAt = now;
            if (!busy) lateStage = 0;
        }
    }

    /** True = cuidou do tick (saiu escondido de onde empacou). */
    private boolean lateAct(LivingEntity target, double dist) {
        if (!(target instanceof ServerPlayer p) || lateFor != target) return false;
        int now = froggy.tickCount;
        int waited = now - lateBestAt;
        if (lateStage == 0 && waited >= LATE_REPLAN) {
            lateStage = 1;
            lateBestAt = now;
            froggy.getNavigation().stop();
            routeGoal = null;
            stuckTicks = 0;
            bestDist = dist;
            repathTicks = 0;
            froggy.brainLog(String.format(java.util.Locale.ROOT,
                    "autocorreção: demorando demais pra chegar em %s (%.0f blocos, 25 s sem chegar mais perto): mudando o caminho",
                    p.getScoreboardName(), dist));
            return false;
        }
        if (lateStage < 1 || waited < LATE_ESCAPE || now < lateEscapeReady || now % 20 != 0) return false;
        if (!(froggy.level() instanceof ServerLevel level)) return false;
        // ninguém pode ver ele sumir: alguém olhando, espera
        if (com.froggydude.world.FroggyKeeper.seenByAnyone(froggy)) {
            if (now - lateSeenLogAt >= 200) {
                lateSeenLogAt = now;
                froggy.brainLog("autocorreção: empacado, mas tem gente me vendo: espero sair da vista");
            }
            return false;
        }
        BlockPos spot = com.froggydude.world.FroggyKeeper.findHiddenFromAll(level, p, 10.0D, 18.0D, froggy.getRandom());
        if (spot == null) {
            lateEscapeReady = now + 100; // nenhum lugar fora da vista de todo mundo agora: tenta de novo em 5 s
            return false;
        }
        Vec3 from = froggy.position();
        froggy.getNavigation().stop();
        froggy.teleportTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);
        froggy.faceDirection(p.getX() - froggy.getX(), p.getZ() - froggy.getZ());
        routeGoal = null;
        stuckTicks = 0;
        lateStage = 0;
        lateBest = froggy.distanceTo(p);
        lateBestAt = now;
        lateEscapeReady = now + LATE_ESCAPE_COOLDOWN;
        froggy.brainLog(String.format(java.util.Locale.ROOT,
                "autocorreção: empacado longe de %s (%.0f blocos, 45 s sem chegar); saí escondido de %.0f %.0f %.0f e voltei"
                        + " nas costas dela, fora da vista de todo mundo (%.0f blocos)",
                p.getScoreboardName(), dist, from.x, from.y, from.z, lateBest));
        return true;
    }

    // ---------------------------------------------------------------- corta caminho (v0.7.84)

    /** Correndo pro esconderijo na frente dela, ou esperando lá. */
    private enum Cut { NONE, RUN, WAIT }

    /**
     * Quanto ele faz por tick no galope por fora (o huntSpeed: caca_blocos_por_segundo, 15 b/s = 0,75 b/t no Máx), com
     * 10% de folga pras arrancadas: a conta do "chega antes dela".
     */
    private static double cutRunBpt() {
        double ai = FroggyConfig.ai().speed;
        return FroggyConfig.get(FroggyConfig.CACA_BLOCOS_POR_SEGUNDO) / 20.0D * ai * ai * 0.9D;
    }
    /** Entre um corta caminho e outro (~2 min, e mais um pouco sorteado). */
    private static final int CUT_COOLDOWN = 2400;
    /** Ele chega e se acomoda antes de ela estar a essa distância do esconderijo (blocos). */
    private static final double CUT_SETTLE = 14.0D;

    private Cut cut = Cut.NONE;
    /** -1 = não armado ainda (o plano do manhunt arma; carregou o mundo no meio do manhunt, o gancho do tick arma). */
    private int cutReadyAt = -1;
    private int cutStageAt;
    private int cutDeadline;
    @javax.annotation.Nullable
    private Vec3 cutSpot;
    /** Por onde ele passa antes do canto: por fora dela (longe da vista) e por trás do que tapa (chega escondido). */
    private Vec3[] cutWays = new Vec3[0];
    private int cutWayIdx;
    private Vec3 cutHeading = Vec3.ZERO;
    private double cutBest;
    private String cutKind = "";
    /** Ticks em que ela o viu nesse corta caminho (um relance não conta; vista firme = ela viu). */
    private int cutSeen;
    /** Procurou e não achou lugar tapado na frente dela: só procura de novo depois desse tick. */
    private int cutRetryAt;
    /** Ticks com ela indo pra outro lado que não o esconderijo (desviar de uma árvore não conta; virar, sim). */
    private int cutAstray;
    @javax.annotation.Nullable
    private Vec3 cutMeasureFrom;
    /** O último tick em que o corta caminho andou (ver cutting()) e quem ele está cortando. */
    private int cutTickedAt;
    @javax.annotation.Nullable
    private java.util.UUID cutPrey;

    /**
     * Correndo pro esconderijo na frente dela ou esperando lá (o diretor de voz cala as falas soltas, o susto e a emboscada
     * esperam). Só vale se o corta caminho andou nos últimos 2 ticks: um estado que ficou pra trás (a luta pegou outra coisa
     * no meio) não segura nada.
     */
    public boolean cutting() {
        return cut != Cut.NONE && froggy.tickCount - cutTickedAt <= 2;
    }

    /** Larga o corta caminho sem log nem espera nova (o manhunt acabou, a disparada da raiva, trocou de alvo). */
    private void dropCut() {
        if (cut == Cut.NONE) return;
        cut = Cut.NONE;
        cutWays = new Vec3[0];
        cutSpot = null;
    }

    /** O plano do manhunt: o corta caminho pode acontecer daqui a {@code ticks}. */
    public void armCutoffs(int ticks) {
        cutReadyAt = froggy.tickCount + ticks;
        cutRetryAt = 0;
    }

    /** (v0.7.84) Teste ({@code /froggydude cortacaminho}): esquece a abertura do plano (1º ataque, susto) e arma já. */
    public void armCutoffsNow() {
        plannedFirst = null;
        plannedUntil = 0;
        jumpScare.plan(0);
        armCutoffs(0);
    }

    /**
     * (v0.7.84, LM 30/11, "corta caminho e espera": "quando tu foge na frente dele, ele adivinha teu rumo, corre fora da
     * tua vista até um esconderijo marcado na tua frente e te espera; passou perto sem ver = bote; mudou de rumo ou viu
     * ele: volta a caçar normal") Só no manhunt, depois de solto, uns 2 min entre um e outro. True = ele está nisso neste
     * tick (o resto do combate espera).
     */
    private boolean tickCut(ServerPlayer p, double dist) {
        if (cut != Cut.NONE && !p.getUUID().equals(cutPrey)) dropCut(); // trocou de alvo no meio
        if (cut == Cut.NONE) return startCut(p, dist);
        int now = froggy.tickCount;
        cutTickedAt = now;
        Vec3 v = targetVel.multiply(1, 0, 1);
        // ela ainda vai pro esconderijo? (o esconderijo continua na frente dela, até ~50° do rumo)
        if (v.length() > 0.05D) {
            Vec3 toSpot = cutSpot.subtract(p.position()).multiply(1, 0, 1);
            boolean ahead = toSpot.lengthSqr() < 49.0D || toSpot.normalize().dot(v.normalize()) >= 0.64D;
            if (!ahead) cutAstray++;
            else if (cutAstray > 0) cutAstray--;
            if (cutAstray >= 12) return endCut("ela mudou de rumo");
        }
        if (cut == Cut.RUN) {
            if (now % 20 == 0 && DEBUG_ON) {
                Vec3 at = froggy.position();
                debug(String.format(java.util.Locale.ROOT, "corta caminho: correndo %.2f b/t, falta %.1f até o esconderijo, ela a %.1f",
                        cutMeasureFrom == null ? 0.0D : at.subtract(cutMeasureFrom).multiply(1, 0, 1).length() / 20.0D,
                        at.distanceTo(cutSpot), dist));
                cutMeasureFrom = at;
            }
            // um relance entre as árvores não conta; vista firme (~1 s) ou de perto, sim
            if (PlayerSight.sees(p, froggy) && dist < 32.0D) cutSeen += 1;
            else if (cutSeen > 0) cutSeen--;
            if (cutSeen >= 20 || dist < 10.0D && cutSeen >= 4) return endCut("ela me viu correndo");
            if (now > cutDeadline) return endCut("não deu tempo de chegar antes");
            Vec3 me = froggy.position();
            if (cutWayIdx < cutWays.length) {
                Vec3 w = cutWays[cutWayIdx];
                if (me.subtract(w).multiply(1, 0, 1).lengthSqr() < 4.0D || froggy.getNavigation().isDone() && now - cutStageAt > 5) {
                    cutWayIdx++;
                    cutStageAt = now;
                    Vec3 next = cutWayIdx < cutWays.length ? cutWays[cutWayIdx] : cutSpot;
                    froggy.getNavigation().moveTo(next.x, next.y, next.z, huntSpeed());
                }
                return true;
            }
            double left = me.subtract(cutSpot).multiply(1, 0, 1).length();
            if (left <= 0.35D && Math.abs(me.y - cutSpot.y) < 1.0D) {
                cut = Cut.WAIT;
                cutStageAt = now;
                cutBest = dist;
                cutSeen = 0;
                froggy.getNavigation().stop();
                froggy.setDeltaMovement(0, froggy.getDeltaMovement().y, 0);
                froggy.brainLog("corta caminho: esperando " + p.getScoreboardName() + " no esconderijo (" + cutKind + ")");
                if (DEBUG_ON) {
                    debug("corta caminho: tapado de onde ela está agora? "
                            + cutHidden((ServerLevel) froggy.level(), p, new Vec3[]{p.getEyePosition()}, me, cutHeading, 0.22D));
                }
            } else if (left <= 2.0D) {
                // os últimos 2 blocos reto até o ponto exato (o caminho para a ~1 bloco: do lado da moita ele aparecia)
                froggy.getNavigation().stop();
                froggy.getMoveControl().setWantedPosition(cutSpot.x, cutSpot.y, cutSpot.z, 1.0D);
            } else if (froggy.getNavigation().isDone() && now % 10 == 0) {
                froggy.getNavigation().moveTo(cutSpot.x, cutSpot.y, cutSpot.z, huntSpeed());
            }
            return true;
        }
        // esperando: parado, agachado de quatro (com alvo e parado é a pose da caçada), olhando ela chegar
        froggy.getNavigation().stop();
        froggy.setDeltaMovement(0, froggy.getDeltaMovement().y, 0);
        froggy.getLookControl().setLookAt(p, 30.0F, 30.0F);
        if (dist < 2.0D) return endCut(null); // colada nele: a luta normal
        if (dist <= 7.0D) {
            cut = Cut.NONE;
            cutReadyAt = now + CUT_COOLDOWN + froggy.getRandom().nextInt(600);
            froggy.brainLog("corta caminho: bote do esconderijo em " + p.getScoreboardName());
            ambushPounce(p);
            return true;
        }
        if (PlayerSight.sees(p, froggy)) cutSeen += 2;
        else if (cutSeen > 0) cutSeen--;
        if (cutSeen >= 12) return endCut("ela me viu esperando");
        cutBest = Math.min(cutBest, dist);
        if (dist > cutBest + 3.0D) return endCut("ela passou longe");
        if (now - cutStageAt > 240) return endCut("cansou de esperar");
        return true;
    }

    /** Ela foge dele no manhunt e tem esconderijo marcado na frente dela, onde ele chega antes? Então vai. */
    private boolean startCut(ServerPlayer p, double dist) {
        int now = froggy.tickCount;
        if (cutReadyAt < 0 || now < cutReadyAt || now < cutRetryAt || now % 10 != 0) return false;
        if (dist < 8.0D || dist > 40.0D || froggy.isFrenzyActive() || froggy.isStalking()
                || froggy.getFroggyState() != FroggyState.CHASE) {
            return false;
        }
        Vec3 v = targetVel.multiply(1, 0, 1);
        double speed = v.length();
        if (speed < 0.12D || approachSpeed(p) > -0.06D) return false; // tem que estar fugindo dele
        Vec3 dir = v.scale(1.0D / speed);
        Vec3 perp = new Vec3(-dir.z, 0, dir.x);
        Vec3 her = p.position();
        double mySide = Math.signum(froggy.position().subtract(her).dot(perp));
        // os candidatos com folga (ele chega antes dela), do de mais folga pro de menos
        java.util.List<Object[]> fits = new java.util.ArrayList<>();
        int ahead = 0;
        double topSlack = -1.0E9D;
        double topAlong = 0;
        for (com.froggydude.world.HuntPlan.Spot s : com.froggydude.world.HuntPlan.spots()) {
            if (s.kind() == com.froggydude.world.HuntPlan.Kind.AGUA || s.kind() == com.froggydude.world.HuntPlan.Kind.MIRANTE) continue;
            Vec3 c = Vec3.atBottomCenterOf(s.pos());
            if (Math.abs(c.y - her.y) > 4.0D) continue;
            Vec3 rel = c.subtract(her).multiply(1, 0, 1);
            double along = rel.dot(dir);
            double lateral = rel.dot(perp);
            // na frente dela (24 a 56 blocos), colado no rumo (até 6 blocos de lado): ela passa perto
            if (along < 24.0D || along > 56.0D || Math.abs(lateral) > 6.0D) continue;
            double side = Math.abs(lateral) >= 1.0D ? Math.signum(lateral) : (mySide != 0 ? mySide : 1.0D);
            // por fora da vista: passa 12 blocos de lado dela, não por trás nem pelo meio do caminho
            Vec3 way = her.add(perp.scale(side * 12.0D)).add(dir.scale(6.0D));
            double len = froggy.position().distanceTo(way) + way.distanceTo(c);
            double mine = len * 1.1D / cutRunBpt(); // o caminho não é reto
            // ele tem que estar lá, parado e tapado, antes de ela chegar a CUT_SETTLE blocos do lugar (antes disso ela
            // via ele chegando: no teste, chegar só 10 ticks antes dela deu "ela me viu correndo" com ela a 5 blocos)
            double hers = (along - CUT_SETTLE) / speed;
            double slack = hers - mine;
            ahead++;
            if (slack > topSlack) {
                topSlack = slack;
                topAlong = along;
            }
            if (slack < 10.0D) continue;
            fits.add(new Object[]{c, way, s.kind().label, slack, along / speed, along});
        }
        if (fits.isEmpty()) {
            if (DEBUG_ON && now % 40 == 0) {
                debug(String.format(java.util.Locale.ROOT, "corta caminho: nada serve (%d lugares marcados, %d na frente dela; melhor folga %.0f ticks a %.0f blocos; ela a %.1f, %.2f b/t; eu faço ~%.2f b/t)",
                        com.froggydude.world.HuntPlan.spots().size(), ahead, topSlack, topAlong, dist, speed, cutRunBpt()));
            }
            return false;
        }
        fits.sort((a, b) -> Double.compare((double) b[3], (double) a[3]));
        Vec3 best = null;
        Object[] pick = null;
        for (int i = 0; i < fits.size() && i < 2 && best == null; i++) {
            pick = fits.get(i);
            best = cutHide((ServerLevel) froggy.level(), p, (Vec3) pick[0], dir, (double) pick[5]);
        }
        if (best == null) {
            // tem esconderijo na frente, mas nenhum canto tapado de onde ela vem: em aberto ele seria visto, não vai
            if (DEBUG_ON) debug("corta caminho: " + fits.size() + " esconderijos na frente, nenhum canto tapado de onde ela vem");
            cutRetryAt = now + 40;
            return false;
        }
        // o desvio por fora vai pelo lado do canto tapado (não cruza na frente dela) e chega por trás do que tapa
        double hideSide = Math.signum(best.subtract(her).dot(perp));
        if (hideSide == 0) hideSide = 1.0D;
        Vec3 bestWay = her.add(perp.scale(hideSide * 12.0D)).add(dir.scale(6.0D));
        Vec3 behind = best.add(dir.scale(3.0D)).add(perp.scale(hideSide * 2.5D));
        double len = froggy.position().distanceTo(bestWay) + bestWay.distanceTo(behind) + behind.distanceTo(best);
        double along = best.subtract(her).multiply(1, 0, 1).dot(dir);
        if (len * 1.1D / cutRunBpt() > (along - CUT_SETTLE) / speed) {
            // com a volta por trás do canto não dá mais tempo
            if (DEBUG_ON) debug("corta caminho: com a volta por trás do canto não dá tempo");
            cutRetryAt = now + 40;
            return false;
        }
        cut = Cut.RUN;
        cutStageAt = now;
        cutTickedAt = now;
        cutPrey = p.getUUID();
        cutSeen = 0;
        cutAstray = 0;
        cutMeasureFrom = null;
        cutSpot = best;
        cutWays = new Vec3[]{bestWay, behind};
        cutWayIdx = 0;
        cutHeading = dir;
        cutKind = (String) pick[2];
        cutDeadline = now + (int) (double) pick[4] + 60;
        froggy.getNavigation().moveTo(bestWay.x, bestWay.y, bestWay.z, huntSpeed());
        if (DEBUG_ON) {
            debug(String.format(java.util.Locale.ROOT, "corta caminho: canto %.1f,%.1f por fora %.1f,%.1f por trás %.1f,%.1f", best.x, best.z,
                    bestWay.x, bestWay.z, behind.x, behind.z));
        }
        froggy.brainLog(String.format(java.util.Locale.ROOT, "corta caminho: %s foge pra lá, vou por fora até o esconderijo (%s) a %.0f blocos na frente dela",
                p.getScoreboardName(), cutKind, best.subtract(her).multiply(1, 0, 1).dot(dir)));
        return true;
    }

    /**
     * Um canto perto do esconderijo ({@code spot}, a {@code along} blocos na frente dela) onde ele fica TAPADO pra quem
     * vem pelo rumo dela (tronco, moita, morro entre os dois), de 1,5 a 5,5 blocos do caminho dela (passa perto, mas não
     * tromba nele). A vista é a mesma conta do cliente (ClientSight: pedaços da caixa dele contra os blocos que tapam a
     * visão), de onde ela vai estar a ~18, ~12 e ~7 blocos dele, com folga (a caixa um pouco maior: na quina da moita,
     * um passo pro lado e ele aparecia). Preferido: atrás do que tapa, a ~3,5 blocos do caminho. Null = não tem.
     */
    @javax.annotation.Nullable
    private Vec3 cutHide(ServerLevel level, ServerPlayer p, Vec3 spot, Vec3 dir, double along) {
        cutClips = 0;
        Vec3 her = p.position();
        Vec3 perp = new Vec3(-dir.z, 0, dir.x);
        double eyeY = p.getEyeY() - p.getY();
        double[] back = {18.0D, 12.0D, 7.0D};
        Vec3[] from = new Vec3[back.length];
        for (int k = 0; k < back.length; k++) {
            Vec3 at = her.add(dir.scale(Math.max(0.0D, along - back[k])));
            from[k] = new Vec3(at.x, spot.y + eyeY, at.z);
        }
        // em volta do ponto do caminho dela na altura do esconderijo: de 1,5 a 5,5 blocos de lado, até 4 pra frente ou pra
        // trás (a grade dos lugares marcados é de 4 em 4 e não bate com as moitas: só em volta dela, o "atrás da moita"
        // ficava de fora), do preferido pro pior; o 1º tapado é o escolhido
        Vec3 mid = her.add(dir.scale(along));
        BlockPos base = BlockPos.containing(mid.x, spot.y, mid.z);
        java.util.List<double[]> cands = new java.util.ArrayList<>();
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                Vec3 c = Vec3.atBottomCenterOf(base.offset(dx, 0, dz));
                Vec3 rel = c.subtract(mid).multiply(1, 0, 1);
                double lateral = Math.abs(rel.dot(perp));
                double da = rel.dot(dir);
                if (lateral < 1.5D || lateral > 5.5D || Math.abs(da) > 4.0D) continue;
                cands.add(new double[]{Math.abs(lateral - 3.5D) + Math.abs(da) * 0.3D, dx, dz});
            }
        }
        cands.sort((x, y) -> Double.compare(x[0], y[0]));
        int tested = 0;
        for (double[] cd : cands) {
            if (tested >= 40) break;
            for (int dy : CUT_DY) { // a altura mais perto da do caminho primeiro (não em cima da moita)
                BlockPos at = base.offset((int) cd[1], dy, (int) cd[2]);
                if (!cutStandable(level, at)) continue;
                tested++;
                Vec3 c = Vec3.atBottomCenterOf(at);
                if (cutHidden(level, p, from, c, dir, 0.4D)) return c;
                break;
            }
        }
        return null;
    }

    private static final int[] CUT_DY = {0, -1, 1, -2, 2};

    /** Chão firme com 2 de ar em cima (cabe ele de pé). */
    private static boolean cutStandable(ServerLevel level, BlockPos at) {
        return level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
                && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP);
    }

    /** (v0.7.94) Teto de raios de visão por busca de esconderijo (o pior caso eram ~2160 num tick: o celular sente). */
    private static final int CUT_CLIP_BUDGET = 400;
    private static int cutClips;

    /**
     * De nenhum desses pontos de vista dá pra ver um pedaço dele parado em {@code c} (blocos que tapam a vista)? A caixa
     * dele (0,6 x 1,95) vai com {@code margin} pros lados e pra frente/trás (0,22 = a do ClientSight; mais = folga).
     * (v0.7.94) Passou do teto de raios: conta como visto (o lugar não serve).
     */
    private static boolean cutHidden(ServerLevel level, ServerPlayer p, Vec3[] from, Vec3 c, Vec3 dir, double margin) {
        if (cutClips >= CUT_CLIP_BUDGET) return false;
        Vec3 side = new Vec3(-dir.z, 0, dir.x).scale(margin);
        Vec3 depth = dir.scale(margin);
        Vec3[] body = {c.add(0, 0.15D, 0), c.add(0, 0.95D, 0), c.add(0, 1.85D, 0),
                c.add(side).add(0, 0.95D, 0), c.subtract(side).add(0, 0.95D, 0),
                c.add(side).add(0, 1.85D, 0), c.subtract(side).add(0, 1.85D, 0),
                c.add(depth).add(0, 0.95D, 0), c.subtract(depth).add(0, 0.95D, 0)};
        for (Vec3 eye : from) {
            for (Vec3 b : body) {
                cutClips++;
                if (level.clip(new net.minecraft.world.level.ClipContext(eye, b, net.minecraft.world.level.ClipContext.Block.VISUAL,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Larga o corta caminho (com o motivo no log; null = sem log) e volta a caçar normal. */
    private boolean endCut(@javax.annotation.Nullable String why) {
        cut = Cut.NONE;
        cutWays = new Vec3[0];
        cutSpot = null;
        cutReadyAt = froggy.tickCount + CUT_COOLDOWN + froggy.getRandom().nextInt(600);
        if (why != null) froggy.brainLog("corta caminho: desisti (" + why + ")");
        return false;
    }

    @javax.annotation.Nullable
    private Vec3 meltTo;
    /** (v0.7.94) Sem caminho pra sumir da vista: tenta de novo só daqui a 1 s. */
    private int meltRetryAt;

    /**
     * (v0.7.80) Sumir da vista dela pro plano: um lugar a 12-18 blocos dela, do lado em que ele já está (sem passar por
     * ela: indo pra trás dela ele passava colado e mordia), fora do campo de visão dela (65°+ do olhar) e, se der, atrás
     * de alguma coisa (tronco, folha, pedra). Corre pra lá; escolhe de novo quando chega ou a cada 2 s.
     */
    private void meltAway(ServerPlayer p) {
        boolean arrived = meltTo != null && froggy.position().distanceToSqr(meltTo) < 4.0D;
        if (meltTo != null && !arrived && froggy.tickCount % 40 != 0 && !froggy.getNavigation().isDone()) return;
        // (v0.7.94, pente fino) sem caminho (ou o caminho parou no meio): antes recalculava até 6 caminhos TODO tick
        if (!arrived && froggy.tickCount < meltRetryAt) return;
        meltRetryAt = froggy.tickCount + 20;
        meltTo = null;
        Vec3 look = p.getViewVector(1.0F).multiply(1, 0, 1);
        look = look.lengthSqr() < 1.0E-4D ? new Vec3(0, 0, 1) : look.normalize();
        Vec3 toMe = froggy.position().subtract(p.position()).multiply(1, 0, 1);
        double mine = toMe.lengthSqr() < 1.0E-4D ? Math.atan2(-look.z, -look.x) : Math.atan2(toMe.z, toMe.x);
        Vec3 eye = p.getEyePosition();
        Vec3 best = null;
        net.minecraft.world.level.pathfinder.Path bestPath = null;
        int bestScore = -1;
        int paths = 0; // no máximo 6 caminhos calculados por escolha (o celular agradece)
        for (int k = 0; k < 16 && bestScore < 2 && paths < 6; k++) {
            double a = mine + Math.toRadians(froggy.getRandom().nextInt(221) - 110);
            double r = 12.0D + froggy.getRandom().nextDouble() * 6.0D;
            Vec3 c = new Vec3(p.getX() + Math.cos(a) * r, p.getY(), p.getZ() + Math.sin(a) * r);
            Vec3 dir = c.subtract(p.position()).multiply(1, 0, 1).normalize();
            boolean offView = dir.dot(look) <= 0.42D; // cos 65°
            boolean covered = froggy.level().clip(new net.minecraft.world.level.ClipContext(eye, c.add(0, 1.0D, 0),
                    net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, p))
                    .getType() != net.minecraft.world.phys.HitResult.Type.MISS;
            int score = (offView ? 1 : 0) + (covered ? 1 : 0);
            if (score <= bestScore) continue;
            paths++;
            var path = froggy.getNavigation().createPath(BlockPos.containing(c), 1);
            if (path == null || !path.canReach()) continue;
            best = c;
            bestPath = path;
            bestScore = score;
        }
        if (best != null) {
            meltTo = best;
            froggy.getNavigation().moveTo(bestPath, huntSpeed());
            debug(String.format(java.util.Locale.ROOT, "plano: sumindo da vista, indo pra %.0f %.0f (fora da vista=%s, atrás de algo=%s)",
                    best.x, best.z, bestScore >= 1, bestScore >= 2));
            return;
        }
        Vec3 away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(froggy, 16, 7, p.position());
        if (away != null) {
            meltTo = away;
            froggy.getNavigation().moveTo(away.x, away.y, away.z, huntSpeed());
        }
    }

    public void ambushPounce(LivingEntity target) {
        real.skipAnnounce(1200);
        beginAttack(FroggyState.JUMP_PIN, target, froggy.distanceTo(target));
        ambushLeap = true;
    }

    /** O pulo altíssimo calculado (RealTactics.solveArc), pra cair do lado dela em {@code land}. */
    void beginArc(LivingEntity target, Vec3 land) {
        arcLand = land;
        beginAttack(FroggyState.SKY_DROP, target, froggy.distanceTo(target));
    }

    // ---------------------------------------------------------------- decisão

    /** Velocidade do alvo por tick (suavizada), pra prever onde ele vai estar. */
    // ----- Nado (v0.7.22, LM 03/11) -----
    /** Há quanto tempo ele nada atrás dela ("cada vez mais rápido") e o plano contra quem está de barco. */
    private int swimTicks;
    private int boatPlan = -1, boatTicks, boatCooldown;

    /**
     * (v0.7.22, LM: "fazer nadar de verdade, em velocidade levemente superior; se o jogador tá no barco, ele chega perto,
     * usa a língua, quebra o barco ou pula em cima do barco e afunda; e o jogador nadando, ele vai cada vez mais rápido,
     * se o jogador tá muito longe ele aumenta a velocidade") Dentro d'água ele nada em 3D direto pra ela (antes afundava
     * e andava no fundo): um pouco mais rápido que ela, acelerando com a distância e com o tempo.
     */
    private boolean swimChase(LivingEntity target, double dist) {
        Boat boat = target.getVehicle() instanceof Boat b ? b : null;
        // no meio do salto pro barco (já fora d'água): continua o plano até afundar
        if (boatPlan == 2 && boatTicks > 0) {
            if (boat != null) return boatAction(target, boat);
            boatPlan = -1;
        }
        if (!froggy.isInWater() || froggy.getFluidHeight(FluidTags.WATER) < 0.4D) {
            swimTicks = 0;
            boatPlan = -1;
            return false;
        }
        swimTicks++;
        if (boatCooldown > 0) boatCooldown--;
        if (boat != null && boatAction(target, boat)) return true;
        // colado nela, nadando: a mordida de sempre
        if (boat == null && dist <= 2.4D && froggy.getAttackCooldown() <= 0 && froggy.isReady(FroggyState.BITE)) {
            beginAttack(FroggyState.BITE, target, dist);
            return true;
        }
        Vec3 aim = boat != null ? boat.position().add(0, 0.3D, 0) : target.position().add(0, target.getBbHeight() * 0.4D, 0);
        Vec3 to = aim.subtract(froggy.position().add(0, froggy.getBbHeight() * 0.4D, 0));
        double len = to.length();
        if (len < 1.0E-3D) return true;
        double her = Math.min(0.6D, targetVel.length());
        double far = 1.0D + Mth.clamp((dist - 5.0D) / 15.0D, 0.0D, 1.0D) * 0.8D;
        double ramp = 1.0D + Math.min(swimTicks / 200.0D, 1.0D) * 0.25D;
        double speed = Math.min(0.5D, Math.max(0.16D, her * 1.12D) * far * ramp);
        Vec3 want = to.scale(speed / len);
        if (froggy.horizontalCollision) want = want.add(0, 0.25D, 0);   // bateu na beirada: sobe pra sair da água
        froggy.driveSwim(froggy.getDeltaMovement().scale(0.7D).add(want.scale(0.3D)));
        froggy.getNavigation().stop();
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        froggy.setYRot(yaw);
        froggy.setYBodyRot(yaw);
        froggy.setYHeadRot(yaw);
        if (froggy.tickCount % 20 == 0) {
            debug("nadando: dist=" + String.format("%.2f", dist) + " ela=" + String.format("%.3f", her) + " ele="
                    + String.format("%.3f", speed) + (boat != null ? " (barco)" : ""));
        }
        return true;
    }

    /** De barco: chega perto e sorteia a língua (tira do barco e puxa), quebrar o barco ou pular em cima e afundar. */
    private boolean boatAction(LivingEntity target, Boat boat) {
        if (boatPlan < 0) {
            if (froggy.distanceTo(boat) > 3.0D || boatCooldown > 0) return false;   // ainda nadando até lá
            boatPlan = froggy.getRandom().nextInt(3);
            boatTicks = 0;
            debug("barco: plano " + (boatPlan == 0 ? "língua" : boatPlan == 1 ? "quebrar" : "pular em cima e afundar"));
        }
        boatTicks++;
        if (boatPlan == 0) {
            target.stopRiding();
            boatPlan = -1;
            boatCooldown = 60;
            beginAttack(FroggyState.TONGUE_GRAB, target, froggy.distanceTo(target));
            return true;
        }
        if (boatPlan == 1) {
            froggy.swing(InteractionHand.MAIN_HAND);
            froggy.playSound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.2F, 0.9F);
            boat.hurt(froggy.damageSources().mobAttack(froggy), 1000.0F);   // passa de 40: quebra e solta o item
            boatPlan = -1;
            boatCooldown = 40;
            return true;
        }
        // pula em cima: sai d'água num salto até o barco, e no pouso o barco afunda com ela
        Vec3 to = boat.position().subtract(froggy.position());
        if (boatTicks <= 3 && froggy.isInWater()) {
            froggy.driveSwim(new Vec3(to.x * 0.22D, 0.55D, to.z * 0.22D));
            return true;
        }
        if (boatTicks >= 14 || (boatTicks > 4 && froggy.distanceTo(boat) < 1.6D)) {
            froggy.playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.4F, 0.8F);
            target.stopRiding();
            boat.kill();
            target.setDeltaMovement(0.0D, -0.8D, 0.0D);
            target.hurtMarked = true;
            hurtNoKnockback(target, 3.0F);
            boatPlan = -1;
            boatCooldown = 60;
        }
        return true;
    }

    private void trackTarget(LivingEntity target) {
        Vec3 pos = target.position();
        if (target != trackedTarget) {
            trackedTarget = target;
            lastTargetPos = null;
            targetVel = Vec3.ZERO;
            targetPace = 0.0D;
        } else if (froggy.tickCount - targetVelAt > 5) {
            // (v0.7.94) o combate ficou parado (outra cena): a posição velha daria um pulo falso na velocidade
            lastTargetPos = null;
            targetVel = Vec3.ZERO;
        }
        if (lastTargetPos != null) {
            Vec3 step = pos.subtract(lastTargetPos);
            targetVel = targetVel.scale(0.5D).add(step.scale(0.5D));
            // acelera junto em ~7 ticks, desacelera em ~1 s; teleporte (pérola) não conta
            double run = Math.sqrt(step.x * step.x + step.z * step.z);
            if (run < 4.0D) targetPace += (run - targetPace) * (run > targetPace ? 0.15D : 0.05D);
        }
        lastTargetPos = pos;
        targetVelAt = froggy.tickCount;
    }

    /**
     * Vai atacar um jogador: às vezes, em vez do ataque, ele se irrita do nada e se
     * transforma (ver FroggydudeEntity.irk). Sorteado no 1º ataque contra a pessoa e
     * depois no máximo a cada 30 s. Devolve true se irritou (o ataque fica pra depois).
     */
    private boolean irkNow(LivingEntity target, double dist) {
        if (!(target instanceof Player) || dist > 32.0D) return false;
        if (target != irkRolledFor) {
            irkRolledFor = target;
            irkRollAt = froggy.tickCount;
        }
        if (froggy.tickCount < irkRollAt) return false;
        irkRollAt = froggy.tickCount + 600;
        if (froggy.getRandom().nextInt(100) >= FroggyConfig.get(FroggyConfig.IRRITADO_CHANCE) || !froggy.irk()) return false;
        debug("irritado do nada (dist=" + String.format("%.1f", dist) + "): ribbits e transformação");
        return true;
    }

    /** Modificador de velocidade pra correr ~25% (transformado, ~50%) mais que a vítima. */
    private double chaseSpeed() {
        double edge = (froggy.isFrenzyActive() ? PACE_EDGE_FRENZY : PACE_EDGE) - 1.0D;
        edge = 1.0D + edge * FroggyConfig.ai().speed / AiLevel.MAX.speed;
        double perTick = Math.min(PACE_CAP, Math.max(PACE_FLOOR, targetPace) * edge);
        return Math.sqrt(perTick / 2.15D) / froggy.getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    /** Peso de cada ataque no sorteio: a língua é rara (é especial, não spam). */
    private static int weight(FroggyState s) {
        return switch (s) {
            case BITE, JUMP_PIN -> 3;
            case HIGH_JUMP, SKY_DROP -> 2;
            default -> 1;
        };
    }

    /** Teste: DebugAttack "SMASH"/"PIN_HOLD" usam o bote, "ARM_RIP" usa a língua de captura. */
    private FroggyState debugAttackKind() {
        FroggyState only = froggy.getDebugAttack();
        if (only == null) return null;
        return switch (only) {
            case SMASH, PIN_HOLD -> FroggyState.JUMP_PIN;
            case ARM_RIP, ARM_EAT, TONGUE_THROW -> FroggyState.TONGUE_CAPTURE;
            default -> only;
        };
    }

    private FroggyState pickAttack(LivingEntity target, double dist, boolean elevated) {
        if (!froggy.hasLineOfSight(target)) return null;

        List<FroggyState> valid = new ArrayList<>();
        FroggyState only = debugAttackKind();
        // pendurado na parede (ou com a vítima lá no alto): só dá pra morder quando chegar
        boolean onWall = (froggy.isClimbing() && !froggy.onGround()) || elevated;
        for (FroggyState s : ATTACKS) {
            if (only != null && s != only) continue;
            if (onWall && s != FroggyState.BITE) continue;
            if (s.isTongue() && tongueCooldown > 0 && only == null) continue;
            // (v0.7.94) o 1º ataque do plano do manhunt (o pulo do céu, que a IA Real não sorteia sozinha) passa
            boolean planned = s == plannedFirst && froggy.tickCount <= plannedUntil && !froggy.isFrenzyActive();
            if (only == null && real.active() && !planned && !real.allows(s, approachSpeed(target))) continue;
            if (froggy.isReady(s) && canHit(s, target, dist)) {
                valid.add(s);
            }
        }
        if (valid.isEmpty()) return null;
        // (v0.7.80) o plano do manhunt: o 1º ataque pelo terreno, assim que ele der
        if (plannedFirst != null && only == null) {
            if (froggy.tickCount > plannedUntil) {
                plannedFirst = null;
            } else if (valid.contains(plannedFirst)) {
                FroggyState s = plannedFirst;
                plannedFirst = null;
                froggy.brainLog("plano: abre com " + s.name().toLowerCase(java.util.Locale.ROOT) + String.format(java.util.Locale.ROOT, " (dist %.1f)", dist));
                return s;
            }
        }
        // nunca repete o último ataque, se houver outra opção
        if (valid.size() > 1) {
            valid.remove(froggy.getLastAttack());
        }
        // peso do projeto x taxa de acerto plausível contra ESSA vítima (Thompson):
        // o que ela sempre desvia aparece menos, o que pega nela aparece mais
        float[] w = new float[valid.size()];
        float total = 0F;
        for (int i = 0; i < valid.size(); i++) {
            FroggyState s = valid.get(i);
            w[i] = weight(s) * (0.25F + 1.5F * froggy.attackHitChance(target, s));
            total += w[i];
        }
        float roll = froggy.getRandom().nextFloat() * total;
        for (int i = 0; i < valid.size(); i++) {
            roll -= w[i];
            if (roll <= 0F) return valid.get(i);
        }
        return valid.get(valid.size() - 1);
    }

    private boolean canHit(FroggyState s, LivingEntity target, double dist) {
        return switch (s) {
            case BITE -> dist <= 2.6D;
            case TONGUE_WHIP -> dist >= 2.8D && dist <= 8.0D;
            case TONGUE_GRAB -> dist >= 4.0D && dist <= 8.0D;
            case TONGUE_CAPTURE -> dist >= 5.0D && dist <= 10.0D && target.onGround();
            case JUMP_PIN -> dist >= 3.5D && dist <= 7.0D && canPounce(target, JUMP_PIN_LAUNCH + JUMP_PIN_AIR, 7.5D)
                    && (!real.active() || pounceClear(target, JUMP_PIN_VY, JUMP_PIN_AIR));
            case HIGH_JUMP -> dist >= 5.0D && dist <= 9.0D && canPounce(target, HIGH_JUMP_LAUNCH + HIGH_JUMP_AIR, 10.0D)
                    && (!real.active() || pounceClear(target, HIGH_JUMP_VY, HIGH_JUMP_AIR));
            case SKY_DROP -> dist >= SKY_MIN_DIST && dist <= SKY_MAX_DIST && canSkyDrop(target);
            default -> false;
        };
    }

    /** O alvo está no chão, na mesma altura e não está correndo pra longe? */
    private boolean canPounce(LivingEntity target, int totalTicks, double maxReach) {
        if (!target.onGround()) return false;
        if (Math.abs(target.getY() - froggy.getY()) > 1.4D) return false;
        // só desiste se a vítima estiver fugindo rápido; vindo NA DIREÇÃO dele, pode pular
        Vec3 toTarget = target.position().subtract(froggy.position()).multiply(1, 0, 1);
        double away = toTarget.lengthSqr() < 1.0E-4D ? 0
                : (targetVel.x * toTarget.x + targetVel.z * toTarget.z) / toTarget.length();
        if (away > 0.25D) return false;
        double lead = totalTicks * FroggyConfig.ai().lead;
        Vec3 aim = target.position().add(targetVel.x * lead, 0, targetVel.z * lead);
        double dx = aim.x - froggy.getX();
        double dz = aim.z - froggy.getZ();
        return Math.sqrt(dx * dx + dz * dz) <= maxReach;
    }

    /** Pulo altíssimo: precisa de céu aberto em cima dele e em cima da vítima (nada de caverna). */
    private boolean canSkyDrop(LivingEntity target) {
        if (!froggy.onGround() || froggy.isInWater() || !target.onGround()) return false;
        if (Math.abs(target.getY() - froggy.getY()) > 3.0D) return false;
        Level level = froggy.level();
        return level.canSeeSky(froggy.blockPosition().above()) && level.canSeeSky(target.blockPosition().above());
    }

    private void beginAttack(FroggyState s, LivingEntity target, double dist) {
        attackHit = false;
        fired1 = false;
        fired2 = false;
        launched = false;
        ambushLeap = false;
        skyWarned = false;
        froggy.faceTarget(target);
        froggy.getNavigation().stop();
        froggy.setFroggyState(s);
        if (s.isTongue()) froggy.openMouth(s.durationTicks + 4);
        switch (s) {
            case TONGUE_WHIP, TONGUE_GRAB -> {
                froggy.setTongueLength(tongueLength(target, 8.0D));
                froggy.onTongueOut();
            }
            case TONGUE_CAPTURE -> {
                froggy.setTongueLength(tongueLength(target, 10.0D));
                froggy.onTongueOut();
                FroggyState dbg = froggy.getDebugAttack();
                boolean force = dbg == FroggyState.ARM_RIP || dbg == FroggyState.ARM_EAT;
                capture.reset();
                // (v0.7.33) bem raro: em vez de puxar pra boca, gira e arremessa (só se tiver um lado livre)
                boolean throwIt = dbg == FroggyState.TONGUE_THROW || (dbg == null
                        && froggy.isReady(FroggyState.TONGUE_THROW) && froggy.getRandom().nextFloat() < THROW_CHANCE);
                if (throwIt && capture.planThrow(target)) {
                    froggy.setFroggyState(FroggyState.TONGUE_THROW);
                    froggy.openMouth(FroggyState.TONGUE_THROW.durationTicks + 4);
                    froggy.setThrowSweep(capture.sweep());
                    ripPlanned = false;
                    debug("arremesso planejado: giro=" + capture.sweep());
                } else {
                    froggy.setThrowSweep(0F);
                    ripPlanned = target instanceof ServerPlayer p && ArmLoss.canLoseArm(p)
                            && (force || froggy.getRandom().nextFloat() < 0.5F);
                }
            }
            default -> froggy.setTongueLength(0F);
        }
    }

    /** Da boca dele até o peito do alvo (em 3D), um pouco além pra "entrar" no corpo. */
    private float tongueLength(LivingEntity target, double max) {
        Vec3 mouth = froggy.position().add(0, froggy.getBbHeight() * 0.88D, 0);
        Vec3 chest = target.position().add(0, target.getBbHeight() * 0.6D, 0);
        return (float) Math.min(mouth.distanceTo(chest), max) + 0.25F;
    }

    static double horizontalFactor(int airTicks) {
        return 1.0D + GROUND_FRICTION * (1.0D - Math.pow(AIR_FRICTION, airTicks - 1)) / (1.0D - AIR_FRICTION);
    }

    // ---------------------------------------------------------------- execução

    private void runAttack(FroggyState state, LivingEntity target, double dist) {
        int t = froggy.getStateTicks();

        switch (state) {
            case BITE -> {
                if (t < 6) froggy.faceTarget(target);
                if (!fired1 && t >= 6) {
                    fired1 = true;
                    if (dist <= 3.0D && froggy.hasLineOfSight(target)) {
                        hurt(target, 8.0F);
                        froggy.spawnBlood(target, 8);
                        froggy.onBiteHit();
                    }
                }
            }
            case TONGUE_WHIP -> {
                if (t < 8) aimTongue(target, 8.0D);
                if (!fired1 && t >= 8) {
                    fired1 = true;
                    if (tongueReaches(target, dist, 8.5D)) {
                        hurtExact(target, TONGUE_DAMAGE);
                        push(target, 1.4D, 0.3D);
                        froggy.spawnBlood(target, 6);
                        froggy.onTongueTaste();
                    } else {
                        froggy.onTongueMiss();
                    }
                }
            }
            case TONGUE_GRAB -> {
                if (t < 10) aimTongue(target, 8.0D);
                if (!fired1 && t >= 10) {
                    fired1 = true;
                    if (tongueReaches(target, dist, 8.5D)) {
                        pull(target, 1.3D);
                        hurtExact(target, TONGUE_DAMAGE);
                        froggy.onTongueTaste();
                    } else {
                        froggy.onTongueMiss();
                    }
                }
            }
            case TONGUE_CAPTURE, TONGUE_THROW -> {
                if (runCapture(state, target, t, dist)) return;
            }
            case JUMP_PIN, HIGH_JUMP -> {
                boolean high = state == FroggyState.HIGH_JUMP;
                int launchAt = high ? HIGH_JUMP_LAUNCH : JUMP_PIN_LAUNCH;
                if (!launched && t < launchAt) {
                    froggy.faceTarget(target);
                    // a vítima veio correndo pra cima dele: nem pula, agarra e derruba na hora
                    if (touching(target, 0.6D)) {
                        debug("tackle antes do pulo: dist=" + dist);
                        pounceHit(state, target);
                        return;
                    }
                }
                if (rage2Strike && !launched && t >= 2) {
                    // o pulo absurdo do fim da raiva 2: sai já, reto nela
                    launched = true;
                    Vec3 d = target.position().add(0, 0.6D, 0).subtract(froggy.position());
                    froggy.setDeltaMovement(d.normalize().scale(RAGE2_STRIKE_SPEED).add(0, 0.25D, 0));
                    froggy.setNoFallTicks(60);
                    froggy.hasImpulse = true;
                    froggy.onLeapLaunch();
                    return;
                }
                if (!launched && t >= launchAt) {
                    launched = true;
                    boolean ok = high ? launch(target, HIGH_JUMP_VY, HIGH_JUMP_AIR, 3.5D, 10.0D)
                            : launch(target, JUMP_PIN_VY, JUMP_PIN_AIR, 2.5D, 7.5D);
                    // (v0.7.90) no ar: o grito do bote (o "give me your body" do derrubar corta ele)
                    if (ok) froggy.onPounceLaunch(target, ambushLeap);
                    if (!ok) {
                        if (froggy.distanceTo(target) <= 3.0D && froggy.hasLineOfSight(target)) {
                            // perto demais pra pular (vinha correndo na direção dele): se joga em cima
                            debug("tackle no lugar do pulo: dist=" + froggy.distanceTo(target));
                            pounceHit(state, target);
                        } else {
                            abort(state);
                        }
                        return;
                    }
                }
                if (rage2Strike && launched && !fired1) {
                    // teleguiado: corrige o rumo todo tick, em cheio nela
                    if (touching(target, 0.7D) || froggy.distanceTo(target) <= 1.6D) {
                        fired1 = true;
                        rage2Strike = false;
                        attackHit = true;
                        froggy.setDeltaMovement(Vec3.ZERO);
                        hurtNoKnockback(target, 4.0F);
                        froggy.spawnBlood(target, 8);
                        if (target instanceof ServerPlayer rp && ArmLoss.canLoseArm(rp)) {
                            debug("raiva 2: pulo absurdo, arranca o braço");
                            finishAttack(state);
                            beginArmRip(target);
                        } else {
                            beginSmash(state, target, 1.8F);
                        }
                        return;
                    }
                    if (t > 40) {
                        rage2Strike = false;
                        abort(state);
                        return;
                    }
                    Vec3 d = target.position().add(0, 0.6D, 0).subtract(froggy.position());
                    froggy.setDeltaMovement(d.normalize().scale(RAGE2_STRIKE_SPEED));
                    froggy.faceTarget(target);
                    return;
                }
                if (launched && !fired1) {
                    // no ar ele confere TODO tick se trombou na vítima (de frente ela passava por baixo)
                    boolean contact = t > launchAt && touching(target, 0.45D);
                    if (contact || landed(t, launchAt, state)) {
                        fired1 = true;
                        debug((contact ? "trombou no ar" : "pousou") + ": t=" + t + " dist="
                                + froggy.distanceTo(target) + " chao=" + froggy.onGround());
                        if (contact || froggy.distanceTo(target) <= (high ? 3.4D : 3.0D)) {
                            froggy.setDeltaMovement(0, Math.min(0, froggy.getDeltaMovement().y), 0);
                            pounceHit(state, target);
                            return;
                        }
                        // errou: volta a correr na hora. Antes o estado durava até o fim e a
                        // animação ficava na pose de "montado" no chão, sem vítima (os pranchões)
                        finishAttack(state);
                        return;
                    }
                }
            }
            case CEILING_DIVE -> {
                // caindo do teto: confere todo tick se já pegou nela
                boolean contact = touching(target, 0.45D);
                if (contact || (froggy.onGround() && t >= 2) || t >= state.durationTicks - 1) {
                    debug((contact ? "bote do teto pegou" : "bote do teto pousou") + ": t=" + t
                            + " dist=" + froggy.distanceTo(target));
                    if (contact || froggy.distanceTo(target) <= 2.2D) {
                        froggy.setDeltaMovement(0, Math.min(0, froggy.getDeltaMovement().y), 0);
                        if (!diveShove) {
                            pounceHit(state, target);
                            return;
                        }
                        shove(target);
                    }
                    finishAttack(state);
                    return;
                }
            }
            case SKY_DROP -> {
                if (runSkyDrop(target, t)) return;
                // no ar até pousar (o pulo do céu leva ~3,5 s no plano, mais se o chão for mais baixo; o arco calculado
                // também): o estado só acaba antes disso se cair na água
                if (launched && t < 200 && !froggy.isInWater()) return;
            }
            default -> {
            }
        }

        if (t >= state.durationTicks) {
            finishAttack(state);
        }
    }

    /**
     * (v0.7.33) A captura (réplica v8) e o arremesso (réplica v3) com a língua: TongueCapture move a vítima presa no
     * gancho; aqui ficam a mira, o acerto e o que vem depois de puxar pra boca (morde, arranca o braço ou derruba, como
     * antes). Devolve true se já trocou de estado.
     */
    private boolean runCapture(FroggyState state, LivingEntity target, int t, double dist) {
        boolean throwing = state == FroggyState.TONGUE_THROW;
        if (!fired1) {
            if (t < TongueCapture.HIT) {
                aimTongue(target, 10.0D);
                return false;
            }
            fired1 = true;
            boolean reach = tongueReaches(target, dist, 10.5D);
            debug((throwing ? "arremesso" : "lingua de captura") + ": t=" + t + " dist=" + String.format("%.1f", dist)
                    + " acerta=" + reach + " braco=" + ripPlanned);
            if (reach && capture.grab(target, throwing)) {
                attackHit = true;
                froggy.spawnBlood(target, 4);
                froggy.onTongueTaste();
            } else {
                fired2 = true; // errou: a língua volta (0,6 s) e acabou
                froggy.onTongueMiss();
            }
            return false;
        }
        if (fired2) {
            if (t >= 12) {
                finishAttack(state);
                return true;
            }
            return false;
        }
        switch (capture.tick(t)) {
            case LOST -> {
                // soltou no meio (ela morreu, desceu ou teleportou)
                debug("captura soltou no meio: t=" + t);
                finishAttack(state);
                return true;
            }
            case PULLED -> {
                LivingEntity v = capture.victim();
                capture.release();
                if (v == null || !v.isAlive()) {
                    finishAttack(state);
                    return true;
                }
                froggy.faceTarget(v);
                double d = froggy.distanceTo(v);
                debug("captura puxou: dist=" + String.format("%.1f", d) + " braco=" + ripPlanned);
                if (d <= 4.2D && ripPlanned && v instanceof ServerPlayer p && ArmLoss.canLoseArm(p)) {
                    // puxou de volta com a língua: agora arranca o braço (vs AJ, 2:21)
                    finishAttack(state);
                    beginArmRip(v);
                    return true;
                }
                if (d <= 3.5D) {
                    hurt(v, 5.0F);
                    froggy.spawnBlood(v, 6);
                    froggy.onBiteHit();
                    // puxou até a boca: metade das vezes já derruba e come vivo
                    if (v.isAlive() && froggy.getRandom().nextBoolean()) {
                        pinVictim(state, v, 1.0F);
                        return true;
                    }
                }
                finishAttack(state);
                return true;
            }
            default -> {
            }
        }
        return false; // o fim (durationTicks) é o mesmo dos outros ataques, no runAttack
    }

    /** Enquanto a língua ainda "carrega", ele continua virado pro alvo e mira no peito. */
    private void aimTongue(LivingEntity target, double max) {
        froggy.faceTarget(target);
        froggy.getLookControl().setLookAt(target.getX(), target.getY() + target.getBbHeight() * 0.6D,
                target.getZ(), 90.0F, 90.0F);
        froggy.setTongueLength(tongueLength(target, max));
    }

    private boolean tongueReaches(LivingEntity target, double dist, double max) {
        if (dist > max || !froggy.hasLineOfSight(target)) return false;
        Vec3 look = froggy.getViewVector(1.0F);
        Vec3 to = target.position().subtract(froggy.position());
        double lookLen = Math.sqrt(look.x * look.x + look.z * look.z);
        double toLen = Math.sqrt(to.x * to.x + to.z * to.z);
        if (lookLen < 1.0E-4D || toLen < 0.3D) return true;
        double dot = (look.x * to.x + look.z * to.z) / (lookLen * toLen);
        return dot > 0.7D;
    }

    /**
     * Lança o Froggy num arco que termina em cima da posição PREVISTA do alvo.
     * Devolve false (sem pular) se o alvo se mexeu e não dá mais pra acertar.
     */
    private boolean launch(LivingEntity target, double vy0, int airTicks, double minD, double maxD) {
        if (!target.onGround() || !froggy.hasLineOfSight(target)) return false;
        if (Math.abs(target.getY() - froggy.getY()) > 1.4D) return false;

        Vec3 aim = target.position().add(targetVel.x * airTicks, 0, targetVel.z * airTicks);
        double dx = aim.x - froggy.getX();
        double dz = aim.z - froggy.getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < minD || d > maxD) return false;

        // cai na frente do alvo, na distância de montar nele (nunca em cima: a
        // câmera do jogador entraria no modelo)
        double landDist = Math.max(1.0D, d - PIN_DISTANCE);
        double vh = landDist / horizontalFactor(airTicks);

        froggy.faceDirection(dx, dz);
        froggy.setDeltaMovement(dx / d * vh, vy0, dz / d * vh);
        froggy.setNoFallTicks(80);
        froggy.hasImpulse = true;
        return true;
    }

    /** As caixas de colisão (com uma folga) se encostam. */
    private boolean touching(LivingEntity target, double slack) {
        return froggy.getBoundingBox().inflate(slack, 0.2D, slack).intersects(target.getBoundingBox());
    }

    /**
     * O bote pegou: derruba. O bote baixo às vezes devora, às vezes esmaga; o
     * salto alto bate mais forte e sempre monta em cima pra devorar.
     */
    private void pounceHit(FroggyState state, LivingEntity target) {
        if (state == FroggyState.HIGH_JUMP) {
            hurtNoKnockback(target, 7.0F);
            froggy.spawnBlood(target, 6);
            pinVictim(state, target, 1.6F);
            return;
        }
        hurtNoKnockback(target, 5.0F);
        froggy.spawnBlood(target, 5);
        FroggyState dbg = froggy.getDebugAttack();
        // IA Real: o "I see you" e o plano já dizem como termina (esmagar ou devorar)
        FroggyState forced = froggy.takeForcedFinish();
        if (dbg == null && forced != null) dbg = forced;
        boolean smash = dbg == FroggyState.SMASH
                || (dbg != FroggyState.PIN_HOLD && froggy.getRandom().nextBoolean());
        // (v0.7.48/53) o bote com ragdoll, quando o bote baixo ia pra marreta num jogador: RARO e dinâmico (LM 23/11:
        // "deixa só como raro essa animação, pra não tocar toda hora"), ver tackleRoll (froggydude.tackleAlways: todo bote
        // baixo que pega um jogador, pra testar)
        boolean always = Boolean.getBoolean("froggydude.tackleAlways");
        if ((smash || always) && (dbg == null || always) && target instanceof ServerPlayer p && (always || tackleRoll(p))) {
            tackleReadyAt = froggy.tickCount + TACKLE_COOLDOWN;
            startTackle(p, FroggyState.JUMP_PIN, null);
            return;
        }
        if (smash) beginSmash(state, target, 1.4F);
        else pinVictim(state, target, 1.2F);
    }

    // ---------------------------------------------------------------- (v0.7.48) o bote com ragdoll

    /** Pra onde quem voa foi arremessado (horizontal, unitário). */
    @javax.annotation.Nullable
    private Vec3 tackleDir;
    /** (v0.7.51) O empurrão do bote (blocos/tick): ~6 blocos pra frente, ~0,7 s no ar. Os dois levam o mesmo. */
    private static final double TACKLE_SPEED = 0.8D, TACKLE_UP = 0.55D;
    /** Ele voa do lado de quem leva o bote (blocos), pra cair do lado dela (a marreta é de joelhos do lado). */
    private static final double TACKLE_SIDE = 0.75D;
    /** (v0.7.53) Depois de um bote com ragdoll na caça, nenhum outro por 4 min (o do pilar não conta: é o único jeito). */
    private static final int TACKLE_COOLDOWN = 4800;
    private int tackleReadyAt;

    /**
     * A chance do bote com ragdoll num bote baixo que ia virar marreta: base de 6%, mais com a raiva dele (até +10%) e
     * com ela correndo na hora (+6%: o embalo joga longe), nunca com parede/bloco no caminho do voo (o voo bateria logo);
     * e uma vez a cada 4 min no máximo.
     */
    private boolean tackleRoll(ServerPlayer p) {
        if (froggy.tickCount < tackleReadyAt) return false;
        Vec3 d = p.position().subtract(froggy.position()).multiply(1, 0, 1);
        if (d.lengthSqr() < 1.0E-4D) return false;
        Vec3 dir = d.normalize();
        // 4 blocos de espaço livre no rumo do voo (na altura do corpo)
        for (double k = 1.0D; k <= 4.0D; k += 1.0D) {
            if (!froggy.level().noCollision(p, p.getBoundingBox().move(dir.scale(k)).move(0, 0.6D, 0))) return false;
        }
        double chance = 0.06D + 0.10D * Mth.clamp(froggy.drives().anger, 0F, 1F) + (targetPace > 0.18D ? 0.06D : 0.0D);
        return froggy.getRandom().nextDouble() < chance;
    }

    /** O pulo absurdo do fim da raiva 2 (blocos/tick; o bote baixo normal sai a ~0,6). */
    private static final double RAGE2_STRIKE_SPEED = 1.6D;

    /** No máximo isso no ar (caindo de um pilar bem alto). */
    private static final int TACKLE_MAX = 120;
    /** De que lado dela ele voa (horizontal, unitário). */
    @javax.annotation.Nullable
    private Vec3 tackleSide;

    // ---------------------------------------------------------------- (v0.7.52) o pilar

    /** A varredura (ticks) e o máximo recuando até o ponto do pulão. */
    private static final int PILLAR_SCAN = 32, PILLAR_BACK_MAX = 100;
    /** 0 = nada; 1 = varredura; 2 = recuando. */
    private int pillarPhase;
    private int pillarT, pillarCheckAt, pillarReadyAt;
    @javax.annotation.Nullable
    private Vec3 pillarSpot;
    /** O pulo do céu de agora é o pulão do pilar (encostou nela = bote com ragdoll). */
    private boolean pillarStrike;

    /**
     * (v0.7.52, LM 23/11: "quando um jogador sobe um pilar e quebra os blocos de baixo, o froggydude não consegue pegar o
     * jogador"; "ele sabe que o jogador tá alto, faz uma varredura pra saber onde ele tá em específico, daí ele derruba
     * (sempre com ragdoll)") quem está no topo de um pilar (lá em cima, sem chão em volta dos pés e sem caminho até lá):
     * <ol>
     * <li>varredura (~1,6 s): para embaixo, olha pra cima e varre de um lado pro outro farejando, e acha ela;</li>
     * <li>recua até um ponto de onde o pulão passa limpo até ela (4-7 blocos do pilar), se de onde está não dá;</li>
     * <li>o pulão (o pulo do céu calculado, mirando em cima dela, seguindo ela se andar lá em cima);</li>
     * <li>encostou nela: o bote com ragdoll, os dois caem moles lá de cima, e a marreta no chão.</li>
     * </ol>
     * Nos dois modos de IA. Devolve true enquanto isso manda nele (o resto da caça espera).
     */
    private boolean runPillar(LivingEntity target) {
        if (!(target instanceof ServerPlayer p) || froggy.isInWater() || froggy.getDebugAttack() != null) {
            pillarPhase = 0;
            return false;
        }
        if (pillarPhase == 0) {
            if (froggy.tickCount < pillarCheckAt || froggy.tickCount < pillarReadyAt || !froggy.onGround()) return false;
            pillarCheckAt = froggy.tickCount + 10;
            if (!onPillar(p)) return false;
            pillarPhase = 1;
            pillarT = 0;
            pillarSpot = null;
            froggy.brainLog(p.getScoreboardName() + " no alto de um pilar: varredura");
        }
        pillarT++;
        // desceu/caiu do pilar no meio: a caça normal volta
        if (pillarT % 10 == 0 && !onPillar(p)) {
            pillarPhase = 0;
            return false;
        }
        if (pillarPhase == 1) {
            froggy.getNavigation().stop();
            // olha pra cima e varre de um lado pro outro (cada vez mais perto dela), farejando
            double a = Math.sin(pillarT * 0.32D) * (1.0D - pillarT / (double) PILLAR_SCAN) * 4.0D;
            Vec3 to = p.position().subtract(froggy.position()).multiply(1, 0, 1);
            Vec3 side = to.lengthSqr() < 1.0E-4D ? new Vec3(1, 0, 0) : new Vec3(-to.z, 0, to.x).normalize();
            Vec3 look = p.getEyePosition().add(side.scale(a)).add(0, 1.0D - pillarT / (double) PILLAR_SCAN, 0);
            froggy.getLookControl().setLookAt(look.x, look.y, look.z, 40.0F, 40.0F);
            if (pillarT == 4 || pillarT == 16) froggy.playSound(com.froggydude.init.ModSounds.SNIFF.get(), 1.6F, 0.9F);
            if (pillarT < PILLAR_SCAN) return true;
            // achou: de onde está o pulão passa? senão, recua pra um ponto bom
            froggy.faceTarget(p);
            froggy.ribbit(2.0F);
            Vec3 top = p.position();
            double h = horizontal(froggy.position(), top);
            if (h >= 3.0D && RealTactics.solveArc(froggy, froggy.position(), top) != null) {
                launchPillar(p, top);
                return true;
            }
            pillarSpot = pillarSpot(p, top);
            if (pillarSpot == null) {
                froggy.brainLog("sem de onde dar o pulão até " + p.getScoreboardName() + ": outro jeito");
                pillarPhase = 0;
                pillarReadyAt = froggy.tickCount + 400;
                return false;
            }
            pillarPhase = 2;
            pillarT = 0;
            return true;
        }
        // recuando até o ponto do pulão, de olho nela
        Vec3 spot = pillarSpot;
        if (spot == null || pillarT > PILLAR_BACK_MAX) {
            pillarPhase = 0;
            pillarReadyAt = froggy.tickCount + 200;
            return false;
        }
        froggy.getLookControl().setLookAt(p, 30.0F, 30.0F);
        if (horizontal(froggy.position(), spot) < 0.9D && froggy.onGround()) {
            froggy.getNavigation().stop();
            Vec3 top = p.position();
            if (RealTactics.solveArc(froggy, froggy.position(), top) != null) {
                launchPillar(p, top);
                return true;
            }
            pillarSpot = pillarSpot(p, top); // ela andou lá em cima: outro ponto
            pillarT = 0;
            return true;
        }
        if (pillarT % 10 == 1) froggy.getNavigation().moveTo(spot.x, spot.y, spot.z, huntSpeed());
        return true;
    }

    private void launchPillar(ServerPlayer p, Vec3 top) {
        pillarPhase = 0;
        pillarReadyAt = froggy.tickCount + 200;
        pillarStrike = true;
        froggy.brainLog("pulão no pilar de " + p.getScoreboardName());
        beginArc(p, top);
    }

    /**
     * No topo de um pilar: no chão, 3+ blocos acima dele, perto (16 blocos), sem chão em volta dos pés dela (nos 8 do
     * lado, embaixo, é ar: não é plataforma nem telhado) e sem caminho andando até lá.
     */
    private boolean onPillar(ServerPlayer p) {
        if (!p.onGround() || p.isPassenger() || p.getAbilities().flying || p.isInWater()) return false;
        if (p.getY() - froggy.getY() < 3.0D || horizontal(froggy.position(), p.position()) > 16.0D) return false;
        Level level = froggy.level();
        BlockPos feet = BlockPos.containing(p.getX(), p.getY() + 0.01D, p.getZ());
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos under = feet.offset(dx, -1, dz);
                if (!level.getBlockState(under).getCollisionShape(level, under).isEmpty()) return false;
            }
        }
        return !real.pathTo(p);
    }

    /** Um ponto no chão a 4-7 blocos do pilar de onde o pulão passa limpo até ela e que ele alcança andando. */
    @javax.annotation.Nullable
    private Vec3 pillarSpot(ServerPlayer p, Vec3 top) {
        Level level = froggy.level();
        List<Vec3> spots = new ArrayList<>();
        for (double r : new double[]{4.5D, 6.0D, 7.5D}) {
            for (int i = 0; i < 12; i++) {
                double ang = Math.PI * 2 * i / 12;
                double x = p.getX() + Math.cos(ang) * r, z = p.getZ() + Math.sin(ang) * r;
                for (int y = (int) Math.floor(froggy.getY()) + 3; y >= (int) Math.floor(froggy.getY()) - 4; y--) {
                    BlockPos at = BlockPos.containing(x, y, z);
                    if (RealTactics.free(level, at) && RealTactics.free(level, at.above()) && !RealTactics.free(level, at.below())
                            && level.getFluidState(at.below()).isEmpty()) {
                        Vec3 v = Vec3.atBottomCenterOf(at);
                        if (RealTactics.solveArc(froggy, v, top) != null) spots.add(v);
                        break;
                    }
                }
            }
        }
        spots.sort(java.util.Comparator.comparingDouble(v -> v.distanceToSqr(froggy.position())));
        int tried = 0;
        for (Vec3 v : spots) {
            if (tried++ >= 6) break;
            var path = froggy.getNavigation().createPath(BlockPos.containing(v), 0);
            if (path != null && path.canReach()) return v;
        }
        return null;
    }

    /**
     * No chão de verdade: a marca do jogo OU um bloco logo embaixo da caixa (a marca do jogador vem do cliente e, caído
     * no bote, às vezes não chega).
     */
    private static boolean grounded(LivingEntity e) {
        return e.onGround() || !e.level().noCollision(e, e.getBoundingBox().move(0, -0.08D, 0));
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * O bote pegou em cheio (v0.7.51, LM 23/11: "o jogador ter realmente ragdoll junto com o FroggyDude", "o froggydude
     * cai sempre bem colado com o jogador (não como cola)", "sempre cair do lado do jogador por causa do martelo"): os
     * dois saem com o mesmo empurrão, ele um passo do lado dela, e voam de verdade (cada um com a própria física);
     * no cliente os dois corpos ficam moles (client.pieces.RagdollScene e PlayerRagdollScene).
     */
    private void startTackle(ServerPlayer p, FroggyState from, @javax.annotation.Nullable Vec3 push0) {
        finishAttack(from);
        Vec3 d = push0 != null && push0.lengthSqr() > 1.0E-3D ? push0 : p.position().subtract(froggy.position()).multiply(1, 0, 1);
        if (d.lengthSqr() < 1.0E-4D) d = froggy.getLookAngle().multiply(1, 0, 1);
        if (d.lengthSqr() < 1.0E-4D) d = new Vec3(0, 0, 1);
        tackleDir = d.normalize();
        Vec3 side = new Vec3(-tackleDir.z, 0, tackleDir.x);
        tackleSide = side;
        // o lado que tem espaço (sem bloco onde ele ficaria)
        Vec3 at = p.position().add(side.scale(TACKLE_SIDE)).subtract(tackleDir.scale(0.2D));
        if (!froggy.level().noCollision(froggy, froggy.getBoundingBox().move(at.subtract(froggy.position())))) {
            side = side.scale(-1D);
            tackleSide = side;
            at = p.position().add(side.scale(TACKLE_SIDE)).subtract(tackleDir.scale(0.2D));
            if (!froggy.level().noCollision(froggy, froggy.getBoundingBox().move(at.subtract(froggy.position())))) {
                at = froggy.position();
            }
        }
        Vec3 push = new Vec3(tackleDir.x * TACKLE_SPEED, TACKLE_UP, tackleDir.z * TACKLE_SPEED);
        p.setSprinting(false);
        p.setDeltaMovement(push);
        p.hurtMarked = true;
        p.fallDistance = 0F;
        froggy.getNavigation().stop();
        froggy.setPos(at.x, at.y, at.z);
        froggy.faceDirection(tackleDir.x, tackleDir.z);
        froggy.setDeltaMovement(push);
        froggy.setOnGround(false);
        froggy.hurtMarked = true;
        froggy.hasImpulse = true;
        froggy.setNoFallTicks(60);
        froggy.setTackleRagdoll(new Ragdoll.Params(froggy.level().getGameTime(), (float) tackleDir.x, (float) tackleDir.z,
                (float) TACKLE_SPEED, (float) TACKLE_UP, froggy.getRandom().nextInt(), -1L, -1L));
        froggy.setTackleVictim(p.getId());
        froggy.setFroggyState(FroggyState.TACKLE);
        debug("bote com ragdoll: " + p.getScoreboardName() + " e ele voam moles");
    }

    /** Voando os dois: ele não anda sozinho (só a física); os dois no chão (ou o tempo acabou), corta pra marreta. */
    private void runTackle(LivingEntity target) {
        int t = froggy.getStateTicks();
        froggy.getNavigation().stop();
        froggy.setSpeed(0F);
        froggy.setZza(0F);
        froggy.setXxa(0F);
        target.fallDistance = 0F;
        froggy.fallDistance = 0F;
        // bem colado, mas não como cola: a cada tick o voo dele é puxado um tico pra um passo do lado dela (cada um tem a
        // própria física; sem isso, ela saindo do topo de um pilar com menos força, caíam longe um do outro)
        if (tackleSide != null && !(grounded(froggy) && grounded(target))) {
            Vec3 want = target.position().add(tackleSide.scale(TACKLE_SIDE));
            Vec3 off = want.subtract(froggy.position()).multiply(1, 0, 1);
            if (off.lengthSqr() > 0.09D) {
                Vec3 v = froggy.getDeltaMovement();
                Vec3 pull = off.scale(0.4D);
                if (pull.length() > 0.5D) pull = pull.normalize().scale(0.5D);
                froggy.setDeltaMovement(v.x * 0.6D + pull.x, v.y, v.z * 0.6D + pull.z);
                froggy.hurtMarked = true;
            }
        }
        // caíram e ficaram um tico moles no chão (o "1,5-2 s" do LM); do alto de um pilar a queda é mais longa. Os dois no
        // chão e na mesma altura (ela enroscada na quina do pilar não conta)
        boolean down = grounded(target) && grounded(froggy) && Math.abs(target.getY() - froggy.getY()) < 1.5D;
        if (t >= TACKLE_MAX && !down) {
            // ficaram separados (ela presa lá em cima, ele embaixo): acaba o bote, a caça segue
            froggy.setTackleVictim(-1);
            froggy.setTackleRagdoll(null);
            tackleDir = null;
            debug("bote com ragdoll: separados, sem marreta");
            froggy.setFroggyState(FroggyState.CHASE);
            return;
        }
        if (t >= 28 && down) {
            froggy.setTackleVictim(-1);
            froggy.setTackleRagdoll(null);
            tackleDir = null;
            beginSmash(FroggyState.JUMP_PIN, target, 1.6F);
        }
    }

    private boolean landed(int t, int launchTick, FroggyState state) {
        return (froggy.onGround() && t >= launchTick + 5) || t >= state.durationTicks - 1;
    }

    private void abort(FroggyState state) {
        rage2Strike = false;
        if (state.isCapture()) capture.reset();
        froggy.setCooldown(state, 30);
        froggy.setAttackCooldown(10);
        froggy.setFroggyState(FroggyState.CHASE);
        froggy.setTongueLength(0F);
    }

    /** (v0.7.67) A distância (blocos) em que o empurrão vale: ~0,3 s antes dele chegar, no ar. */
    private static final double PARRY_DIST = 4.0D;

    /**
     * (v0.7.67) O empurrão na hora certa (item 7 da fila; LM 24/11: "bater no bote dele"): quem ele caça bate nele com a mão
     * (ou arma de mão) enquanto ele está no ar no bote baixo, já perto (~0,3 s antes de chegar): o bote acaba ali, ele é
     * jogado pra trás e fica tonto ~2 s. Fora disso (cedo, longe, ou já pegou) não vale: o bote derruba como sempre.
     */
    public boolean tryParry(Player p) {
        FroggyState st = froggy.getFroggyState();
        debug("empurrão? estado=" + st + " no ar=" + launched + " pegou=" + fired1 + " dist=" + froggy.distanceTo(p));
        if (st != FroggyState.JUMP_PIN || !launched || fired1 || rage2Strike) return false;
        if (froggy.getTarget() != p || froggy.distanceTo(p) > PARRY_DIST) return false;
        fired1 = true;
        attackHit = false;
        debug("empurrão na hora certa: dist=" + froggy.distanceTo(p));
        finishAttack(st);
        froggy.parried(p);
        return true;
    }

    private void finishAttack(FroggyState state) {
        LivingEntity target = froggy.getTarget();
        if (target != null) {
            froggy.recordAttack(target, state, attackHit);
            if (real.active()) real.onAttackResolved(target, attackHit);
        }
        attackHit = false;
        froggy.setLastAttack(state);
        AiLevel ai = FroggyConfig.ai();
        int cd = ai.ticks(cooldownFor(state));
        froggy.setCooldown(state, froggy.isFrenzyActive() ? cd / 2 : cd);
        if (state.isCapture()) {
            capture.reset();
            // o arremesso conta como uma captura (as duas descansam)
            if (state == FroggyState.TONGUE_THROW) {
                int capCd = ai.ticks(cooldownFor(FroggyState.TONGUE_CAPTURE));
                froggy.setCooldown(FroggyState.TONGUE_CAPTURE, froggy.isFrenzyActive() ? capCd / 2 : capCd);
            }
        }
        if (state.isTongue()) {
            // depois de qualquer língua, a língua toda descansa um tempo
            int rest = ai.ticks(160 + froggy.getRandom().nextInt(100));
            tongueCooldown = froggy.isFrenzyActive() ? rest / 2 : rest;
        }
        int gap = ai.ticks(12 + froggy.getRandom().nextInt(10));
        froggy.setAttackCooldown(froggy.isFrenzyActive() ? gap / 2 : gap);
        froggy.setFroggyState(FroggyState.CHASE);
        froggy.setTongueLength(0F);
    }

    private static int cooldownFor(FroggyState s) {
        return switch (s) {
            case BITE -> 25;
            case TONGUE_WHIP -> 140;
            case TONGUE_GRAB -> 220;
            case TONGUE_CAPTURE -> 320;
            case TONGUE_THROW -> 600;
            case JUMP_PIN -> 180;
            case HIGH_JUMP -> 240;
            case SKY_DROP -> 500;
            default -> 40;
        };
    }

    // ---------------------------------------------------------------- pulo altíssimo

    /** Devolve true se já trocou de estado (pousou). */
    private boolean runSkyDrop(LivingEntity target, int t) {
        if (t < SKY_LAUNCH) {
            froggy.faceTarget(target);
            froggy.getNavigation().stop();
            // (v0.7.76) o "raratatato" é o aviso: começa no agachar, antes de sair do chão (como no original)
            if (!skyWarned) {
                skyWarned = true;
                froggy.onSkyDropWarn(target);
            }
        }
        if (!launched && t >= SKY_LAUNCH && arcLand != null) {
            launched = true;
            // a conta de novo, com ela onde está agora (8 ticks depois de decidir)
            Vec3 land = real.landingBeside(target);
            Vec3 v = land == null ? null : RealTactics.solveArc(froggy, froggy.position(), land);
            if (v == null) v = RealTactics.solveArc(froggy, froggy.position(), arcLand);
            else arcLand = land;
            if (v == null || !froggy.onGround()) {
                arcLand = null;
                froggy.cancelSkyDropYell();
                abort(FroggyState.SKY_DROP);
                return true;
            }
            debug("arco: v=" + v + " pouso=" + arcLand);
            froggy.getNavigation().stop();
            froggy.setDeltaMovement(v);
            froggy.setNoFallTicks(200);
            froggy.hasImpulse = true;
            return false;
        }
        if (!launched && t >= SKY_LAUNCH) {
            launched = true;
            if (!froggy.onGround() || !canSkyDrop(target)) {
                froggy.cancelSkyDropYell();
                abort(FroggyState.SKY_DROP);
                return true;
            }
            Vec3 dir = target.position().subtract(froggy.position()).multiply(1, 0, 1);
            dir = dir.lengthSqr() < 1.0E-4D ? Vec3.ZERO : dir.normalize().scale(0.15D);
            froggy.setDeltaMovement(dir.x, SKY_VY, dir.z);
            froggy.setNoFallTicks(120);
            froggy.hasImpulse = true;
            return false;
        }
        if (launched && !fired1) {
            // (v0.7.52) o pulão do pilar: encostou nela (no ar ou ao pousar do lado dela lá em cima) = o bote com ragdoll,
            // os dois caem moles do pilar
            if (pillarStrike && t > SKY_LAUNCH + 2 && target instanceof ServerPlayer sp && sp.isAlive()
                    && (froggy.getBoundingBox().inflate(0.5D).intersects(sp.getBoundingBox())
                    || (froggy.onGround() && froggy.distanceTo(sp) <= 2.6D))) {
                pillarStrike = false;
                fired1 = true;
                arcLand = null;
                attackHit = true;
                hurtNoKnockback(sp, 5.0F);
                froggy.spawnBlood(sp, 5);
                froggy.cancelSkyDropYell(); // (v0.7.83) caiu em cima dela: o grito acaba no impacto
                // empurra no rumo do pulo dele: ela sai pelo outro lado do pilar (não volta por cima dele)
                startTackle(sp, FroggyState.SKY_DROP, froggy.getDeltaMovement().multiply(1, 0, 1));
                return true;
            }
            if (t > SKY_LAUNCH + 1) {
                if (arcLand != null) real.steerArc(target, arcLand);
                else steerSkyDrop(target);
            }
            if (froggy.onGround() && t >= SKY_LAUNCH + 6) {
                fired1 = true;
                arcLand = null;
                pillarStrike = false;
                landSkyDrop(target);
                return true;
            }
        }
        return false;
    }

    /** No ar ele "mira": sobe quase reto e, na queda, corrige pra cair do lado da vítima, mesmo se ela correr. */
    private void steerSkyDrop(LivingEntity target) {
        Vec3 side = froggy.position().subtract(target.position()).multiply(1, 0, 1);
        side = side.lengthSqr() < 1.0E-4D ? new Vec3(0, 0, 1) : side.normalize();
        Vec3 aim = target.position().add(side.scale(SMASH_DISTANCE));
        double dx = aim.x - froggy.getX();
        double dz = aim.z - froggy.getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        Vec3 now = froggy.getDeltaMovement();
        // subindo: quase reto pra cima (some no céu); caindo: mira em cheio na vítima
        double v = now.y > 0.0D ? Math.min(d * 0.08D, 0.3D) : Math.min(d * 0.2D, 1.0D);
        if (d > 1.0E-3D) {
            froggy.setDeltaMovement(dx / d * v, now.y, dz / d * v);
        } else {
            froggy.setDeltaMovement(0, now.y, 0);
        }
        froggy.faceTarget(target);
    }

    private void landSkyDrop(LivingEntity target) {
        froggy.onSkyLand();
        if (froggy.level() instanceof ServerLevel server) {
            BlockState ground = froggy.getBlockStateOn();
            if (!ground.isAir()) {
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground),
                        froggy.getX(), froggy.getY() + 0.1D, froggy.getZ(), 60, 1.2D, 0.2D, 1.2D, 0.3D);
            }
            server.sendParticles(ParticleTypes.CLOUD, froggy.getX(), froggy.getY() + 0.2D, froggy.getZ(),
                    20, 1.0D, 0.1D, 1.0D, 0.05D);
            // o chão treme pra todo mundo por perto
            for (ServerPlayer p : server.players()) {
                double d = p.distanceTo(froggy);
                if (d < 16.0D) ModNetwork.sendShake(p, (float) (1.6D * (1.0D - d / 16.0D)), 16);
            }
        }
        // quem estiver colado é jogado pra longe (menos a vítima, que vai pro chão)
        for (LivingEntity e : froggy.level().getEntitiesOfClass(LivingEntity.class,
                froggy.getBoundingBox().inflate(3.0D), e -> e != froggy && e != target && e.isAlive())) {
            push(e, 1.2D, 0.4D);
        }
        if (froggy.distanceTo(target) <= 2.6D && Math.abs(target.getY() - froggy.getY()) < 1.5D) {
            hurtNoKnockback(target, 6.0F);
            froggy.spawnBlood(target, 6);
            beginSmash(FroggyState.SKY_DROP, target, 1.8F);
        } else {
            finishAttack(FroggyState.SKY_DROP);
        }
    }

    // ---------------------------------------------------------------- em cima da vítima

    /** Põe o Froggy do lado em que caiu, na distância certa (sem "teletransportar" em volta). */
    private void placeBeside(LivingEntity target, double distance) {
        Vec3 dir = froggy.position().subtract(target.position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 0.04D) {
            Vec3 look = target.getLookAngle();
            dir = new Vec3(look.x, 0, look.z);
        }
        dir = dir.lengthSqr() < 1.0E-4D ? new Vec3(0, 0, 1) : dir.normalize();
        froggy.setPos(target.getX() + dir.x * distance, target.getY(), target.getZ() + dir.z * distance);
        froggy.setDeltaMovement(Vec3.ZERO);
        froggy.faceTarget(target);
        froggy.getNavigation().stop();
    }

    /** Derruba a vítima: jogador deitado, controles travados, câmera presa no rosto dele. */
    private void knockDown(LivingEntity target, int ticks, float shake) {
        if (target instanceof ServerPlayer player) {
            player.setSprinting(false);
            player.setDeltaMovement(0.0D, Math.min(player.getDeltaMovement().y, 0.0D), 0.0D);
            player.hurtMarked = true;
            PinTracker.pin(player, froggy, ticks);
            ModNetwork.sendEffects(player, shake, 18, ticks, froggy.getId());
        } else {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, false));
        }
        froggy.setPinnedVictim(target);
    }

    /** O pulo acertou: monta em cima pra devorar. Às vezes, no meio, arranca o braço. */
    private void pinVictim(FroggyState jump, LivingEntity target, float shake) {
        finishAttack(jump);
        placeBeside(target, PIN_DISTANCE);
        knockDown(target, PIN_TICKS, shake);
        stateLength = PIN_TICKS;
        boolean canRip = target instanceof ServerPlayer p && ArmLoss.canLoseArm(p);
        ripAt = canRip && froggy.getRandom().nextFloat() < 0.35F ? 50 : -1;
        froggy.setFroggyState(FroggyState.PIN_HOLD);
        froggy.onPinStart();
        froggy.onPinnedVictim(target);
        pinTalked = false;
    }

    private static final boolean DEBUG_ON = Boolean.getBoolean("froggydude.debug");

    private static void debug(String msg) {
        if (DEBUG_ON) System.out.println("[FROGGYDEBUG] " + msg);
    }

    /** A vítima continua presa embaixo dele? */
    private boolean stillPinned(LivingEntity victim, LivingEntity target, double dist) {
        return victim != null && victim.isAlive() && victim == target && dist <= 2.8D
                && (!(victim instanceof ServerPlayer p) || PinTracker.isPinnedBy(p, froggy));
    }

    /**
     * Montado, depois do "give me your body": "stay on the ground", "you are
     * mine"... e, com a vítima quase morta, "I'll be the last thing you see".
     */
    private void talkOnTop(LivingEntity victim, int t) {
        if (pinTalked || t < 15) return;
        boolean dying = victim instanceof Player && victim.getHealth() <= 6.0F;
        pinTalked = froggy.speak(dying ? VoiceSituation.LAST_BITE : VoiceSituation.ON_TOP);
    }

    private void holdOver(LivingEntity victim, double distance) {
        froggy.getNavigation().stop();
        froggy.setDeltaMovement(0, froggy.getDeltaMovement().y, 0);
        froggy.faceTarget(victim);
        froggy.getLookControl().setLookAt(victim.getX(), victim.getEyeY(), victim.getZ(), 90.0F, 90.0F);
        keepDistance(victim, distance);
    }

    private void runPinHold(LivingEntity target, double dist) {
        int t = froggy.getStateTicks();
        LivingEntity victim = froggy.getPinnedVictim();
        if (!stillPinned(victim, target, dist) || t >= stateLength) {
            debug("solta: t=" + t + "/" + stateLength + " dist=" + dist);
            endOnVictim();
            return;
        }
        holdOver(victim, PIN_DISTANCE);
        talkOnTop(victim, t);

        if (t == ripAt && victim instanceof ServerPlayer p && ArmLoss.canLoseArm(p)) {
            beginArmRip(victim);
            return;
        }
        // a cabeça bate embaixo uma vez por ciclo da flexão, no ritmo da fome/raiva (a fase anda todo
        // tick, junto com a animação; a primeira mordida que conta vem logo depois de cair em cima)
        boolean bite = froggy.pushupStep();
        if (t >= PIN_FIRST_BITE && bite) {
            boolean hurts = froggy.getPushupBites() % 2 == 1;
            if (hurts) hurtNoKnockback(victim, PIN_BITE_DAMAGE);
            froggy.spawnBlood(victim, hurts ? 3 : 1);
            froggy.onPushupBite();
            shake(victim, hurts ? 0.6F : 0.35F, 4);
        }
    }

    // ---------------------------------------------------------------- esmagamento

    /** Derruba e fica em pé por cima, pra descer os punhos (vs AJ, 0:57). */
    private void beginSmash(FroggyState from, LivingEntity target, float shake) {
        finishAttack(from);
        placeBeside(target, SMASH_DISTANCE);
        // (v0.7.80, LM 30/11: "conserta: marreta e come vivo") o preso dura uns ticks a mais que a marreta: antes acabava
        // no mesmo tick do último, a vítima era solta e o "em seguida come vivo" nunca acontecia com jogador
        knockDown(target, FroggyState.SMASH.durationTicks + SMASH_PIN_SPARE, shake);
        stateLength = FroggyState.SMASH.durationTicks;
        hits = 0;
        froggy.setFroggyState(FroggyState.SMASH);
        froggy.onSmashStart();
        froggy.onPinnedVictim(target);
        pinTalked = false;
    }

    private void runSmash(LivingEntity target, double dist) {
        int t = froggy.getStateTicks();
        LivingEntity victim = froggy.getPinnedVictim();
        if (!stillPinned(victim, target, dist)) {
            debug("fim do esmagamento: t=" + t + "/" + stateLength + " dist=" + dist);
            endOnVictim();
            return;
        }
        if (t >= stateLength && jumpscareRelease) {
            // o fim da cutscene do jumpscare: sai de cima e a luta segue (tu começa perdendo,
            // mas tem uns 3 s pra levantar - senão ele pegava de novo na hora)
            debug("jumpscare: fim da cutscene, solta");
            endOnVictim();
            froggy.setAttackCooldown(60);
            return;
        }
        if (t >= stateLength) {
            // a sequência (LM): cai em cima, ESMAGA e em seguida começa a comer vivo.
            // A mordida que mataria vira o golpe final (FinisherEvents)
            debug("esmagou: agora come vivo");
            devourAlive(victim);
            return;
        }
        holdOver(victim, SMASH_DISTANCE);
        // (v0.7.79) com a voz no jar quem fala na marreta é o canto ("tai tai tai"), do 1º soco ao fim
        if (!froggy.smashChantMode()) talkOnTop(victim, t);
        if (t % 3 == 0) {
            double vx = victim.getX() - froggy.getX(), vz = victim.getZ() - froggy.getZ();
            float toV = (float) (Math.atan2(vz, vx) * 180.0D / Math.PI) - 90F;
            var mc = froggy.getMoveControl();
            debug("esmaga t=" + t + String.format(" yRot=%.0f corpo=%.0f paraVitima=%.0f", net.minecraft.util.Mth.wrapDegrees(froggy.getYRot()),
                    net.minecraft.util.Mth.wrapDegrees(froggy.yBodyRot), net.minecraft.util.Mth.wrapDegrees(toV))
                    + " moveQuer=" + mc.hasWanted() + String.format(" alvoMove=%.2f %.2f", mc.getWantedX(), mc.getWantedZ())
                    + String.format(" pos=%.2f %.2f vit=%.2f %.2f", froggy.getX(), froggy.getZ(), victim.getX(), victim.getZ()));
        }

        if (hits < SMASH_HITS && t >= SMASH_FIRST && (t - SMASH_FIRST) % SMASH_EVERY == 0) {
            hits++;
            // cada soco é um dano novo (sem a invencibilidade de 10 ticks do vanilla, que é maior que os 5 do soco)
            int invul = victim.invulnerableTime;
            victim.invulnerableTime = 0;
            boolean hurt = hurtNoKnockback(victim, SMASH_DAMAGE);
            debug("soco " + hits + " t=" + t + " dist=" + dist + " jogo=" + froggy.level().getGameTime()
                    + " invencivel_antes=" + invul + " dano=" + hurt);
            froggy.spawnBlood(victim, 5);
            froggy.onSmashHit();
            shake(victim, 1.1F, 10);
        }
    }

    /** Do esmagamento direto pra comer vivo, sem soltar (ela continua no chão). */
    private void devourAlive(LivingEntity victim) {
        froggy.endSmashChant();
        placeBeside(victim, PIN_DISTANCE);
        knockDown(victim, PIN_TICKS, 0.8F);
        stateLength = PIN_TICKS;
        boolean canRip = victim instanceof ServerPlayer p && ArmLoss.canLoseArm(p);
        ripAt = canRip && froggy.getRandom().nextFloat() < 0.35F ? 50 : -1;
        froggy.setFroggyState(FroggyState.PIN_HOLD);
        froggy.onPinnedVictim(victim);
        froggy.speak(VoiceSituation.PIN);
        pinTalked = false;
    }

    // ---------------------------------------------------------------- braço

    /** Vítima presa: agarra o braço esquerdo e puxa até arrancar. */
    private void beginArmRip(LivingEntity target) {
        placeBeside(target, RIP_DISTANCE);
        knockDown(target, FroggyState.ARM_RIP.durationTicks, 0.8F);
        froggy.setFroggyState(FroggyState.ARM_RIP);
        froggy.speak(VoiceSituation.PIN);
    }

    private void runArmRip() {
        int t = froggy.getStateTicks();
        LivingEntity victim = froggy.getPinnedVictim();
        double dist = victim == null ? Double.MAX_VALUE : froggy.distanceTo(victim);
        if (t < RIP_AT) {
            boolean ok = victim != null && victim.isAlive() && dist <= 3.2D
                    && (!(victim instanceof ServerPlayer p) || PinTracker.isPinnedBy(p, froggy));
            if (!ok) {
                endOnVictim();
                return;
            }
            holdOver(victim, RIP_DISTANCE);
            if (t == RIP_BITE) {
                // crava os dentes no ombro (boca aberta até arrancar)
                hurtNoKnockback(victim, 1.0F);
                froggy.onBiteHit();
                froggy.openMouth(4);
                froggy.spawnBlood(victim, 8);
                shake(victim, 0.9F, 8);
            } else if (t > RIP_BITE && t < RIP_AT - 1 && (t - RIP_BITE) % 2 == 0) {
                // sacode a cabeça rasgando a carne (a cada tranco espirra)
                froggy.spawnBlood(victim, 3);
                shake(victim, 0.5F, 4);
                froggy.openMouth(4);
            }
            return;
        }
        if (t == RIP_AT && victim != null) {
            froggy.faceTarget(victim);
            Vec3 wound = victim instanceof Player pl ? ArmLoss.shoulder(pl)
                    : victim.position().add(0, victim.getBbHeight() * 0.6D, 0);
            if (victim instanceof ServerPlayer p && ArmLoss.canLoseArm(p)) {
                ArmLoss.removeArm(p);
                froggy.setHeldArm(p);
            }
            hurtNoKnockback(victim, 4.0F);
            froggy.spawnBlood(victim, 20);
            // o jato sai do braço que ficou na boca dele (meio caminho entre o ombro e a
            // boca), pra cima e pra trás dele - nascendo no ombro, em primeira pessoa,
            // a nuvem inteira passava na frente da câmera de quem perdeu o braço
            Vec3 mouth = froggy.getFacePosition(1.0F);
            Vec3 at = wound.add(mouth.subtract(wound).scale(0.55D));
            Vec3 back = froggy.position().subtract(victim.position()).multiply(1, 0, 1);
            Vec3 dir = back.lengthSqr() < 1.0E-4D ? new Vec3(0, 1, 0) : back.normalize().add(0, 1.6D, 0);
            froggy.bloodBurst(at, dir, 60, 0.5F, 1.6F);
            froggy.addGore(0.6F);
            shake(victim, 1.4F, 20);
        }
        if (t > RIP_AT && t <= RIP_AT + 18 && (t - RIP_AT) % 2 == 0) {
            // o braço atravessado na boca, sacudindo (animação: 1,2-1,9 s): jorro de sangue
            froggy.spawnMouthBlood(4);
            froggy.openMouth(4);
        }
        if (t == RIP_RELEASE) {
            // larga a vítima: ela pode fugir enquanto ele come
            releaseVictim();
        }
        if (t >= FroggyState.ARM_RIP.durationTicks) {
            releaseVictim();
            if (froggy.getHeldArmOwner().isPresent()) {
                froggy.setFroggyState(FroggyState.ARM_EAT);
            } else {
                froggy.setAttackCooldown(15);
                froggy.setFroggyState(FroggyState.CHASE);
            }
        }
    }

    /** Come o braço na frente da vítima: mastiga, engole e digere. Não persegue enquanto isso. */
    private void runArmEat() {
        int t = froggy.getStateTicks();
        froggy.getNavigation().stop();
        froggy.setDeltaMovement(0, froggy.getDeltaMovement().y, 0);
        LivingEntity target = froggy.getTarget();
        if (target != null) froggy.getLookControl().setLookAt(target, 10.0F, 10.0F);

        for (int bite : EAT_BITES) {
            if (t == bite) {
                froggy.onChew();                       // crava
                froggy.stainMouth(com.froggydude.entity.BloodType.RED.color, 0.2F);
                froggy.speak(VoiceSituation.CHEWING);  // "mmmm" (se não estiver falando)
            } else if (t == bite + 2) {
                froggy.spawnMouthBlood(8);             // tranco: arranca o pedaço
            } else if (t > bite + 4 && t <= bite + 19 && (t - bite) % 2 == 0) {
                froggy.spawnMouthBlood(3);             // sacudindo o pedaço na boca
            }
        }
        if (t == EAT_SWALLOW) {
            froggy.finishEatingArm();
            froggy.speak(VoiceSituation.ATE_ARM, true); // "I love the taste of humans"
        }
        if (t >= FroggyState.ARM_EAT.durationTicks) {
            froggy.setHeldArm(null);
            froggy.setAttackCooldown(20);
            froggy.setFroggyState(FroggyState.CHASE);
        }
    }

    /** Se a vítima escorregou, ele se ajeita (ele vai até ela, não o contrário). */
    private void keepDistance(LivingEntity victim, double distance) {
        Vec3 dir = froggy.position().subtract(victim.position()).multiply(1, 0, 1);
        double d = dir.length();
        if (d < 1.0E-3D || Math.abs(d - distance) < 0.08D) return;
        Vec3 spot = victim.position().add(dir.scale(distance / d));
        froggy.setPos(spot.x, froggy.getY(), spot.z);
    }

    /** Sai de cima da vítima e continua a caçada (não recua: ele não foge de ninguém). */
    private void endOnVictim() {
        froggy.endSmashChant();
        jumpscareRelease = false;
        releaseVictim();
        froggy.setAttackCooldown(20);
        froggy.setFroggyState(FroggyState.CHASE);
    }

    private void releaseVictim() {
        LivingEntity victim = froggy.getPinnedVictim();
        if (victim instanceof ServerPlayer player && PinTracker.isPinnedBy(player, froggy)) {
            PinTracker.release(player);
        }
        froggy.setPinnedVictim(null);
    }

    // ---------------------------------------------------------------- efeitos

    /**
     * Fase 2 (ataque feroz): TODO ataque bate mais forte - língua, mordida,
     * esmagamento, pulo, comer vivo e arrancar o braço.
     */
    private float dmg(float base) {
        float d = base * FroggyConfig.ai().damage;
        return froggy.isFrenzyActive() ? d * FRENZY_DAMAGE : d;
    }

    /** Dano exato (sem o bônus da fase 2). */
    private void hurtExact(LivingEntity target, float amount) {
        float before = target.getHealth();
        if (target.hurt(froggy.damageSources().mobAttack(froggy), amount)) dealt(target, before);
    }

    private void hurt(LivingEntity target, float base) {
        float before = target.getHealth();
        if (target.hurt(froggy.damageSources().mobAttack(froggy), dmg(base))) dealt(target, before);
    }

    /** Conta o dano que entrou de verdade (depois da armadura) pro cérebro. */
    private void dealt(LivingEntity target, float healthBefore) {
        if (froggy.getFroggyState().isAttack()) attackHit = true;
        froggy.onDealtDamage(target, Math.max(0F, healthBefore - target.getHealth()));
    }

    /** Dano sem o empurrão normal (vítima no chão fica no chão). @return se o dano entrou */
    private boolean hurtNoKnockback(LivingEntity target, float base) {
        double kb = 0;
        AttributeInstance res = target.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (res != null) {
            kb = res.getBaseValue();
            res.setBaseValue(1.0D);
        }
        float before = target.getHealth();
        boolean hurt = target.hurt(froggy.damageSources().mobAttack(froggy), dmg(base));
        if (hurt) dealt(target, before);
        if (res != null) res.setBaseValue(kb);
        if (target instanceof ServerPlayer player) {
            player.setDeltaMovement(0.0D, Math.min(player.getDeltaMovement().y, 0.0D), 0.0D);
            player.hurtMarked = true;
        }
        return hurt;
    }

    private void shake(LivingEntity target, float intensity, int ticks) {
        if (target instanceof ServerPlayer player) {
            ModNetwork.sendShake(player, intensity, ticks);
        }
    }

    private void push(LivingEntity target, double horizontal, double vertical) {
        Vec3 dir = target.position().subtract(froggy.position());
        dir = new Vec3(dir.x, 0, dir.z);
        dir = dir.lengthSqr() < 1.0E-4D ? new Vec3(1, 0, 0) : dir.normalize();
        dir = dir.scale(horizontal);
        target.push(dir.x, vertical, dir.z);
        target.hurtMarked = true; // sem isso o jogador não sente o empurrão
    }

    private void pull(LivingEntity target, double horizontal) {
        Vec3 dir = froggy.position().subtract(target.position());
        dir = new Vec3(dir.x, 0, dir.z).normalize().scale(horizontal);
        target.push(dir.x, 0.1D, dir.z);
        target.hurtMarked = true;
    }
}
