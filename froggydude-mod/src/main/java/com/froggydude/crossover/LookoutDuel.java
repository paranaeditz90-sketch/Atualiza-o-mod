/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover;

import com.froggydude.entity.BloodFx;
import com.froggydude.entity.FroggyState;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import com.froggydude.init.ModSounds;
import com.froggydude.network.DuelPacket;
import com.froggydude.network.ModNetwork;
import com.froggydude.world.FroggyKeeper;
import com.froggydude.world.FroggyWorldData;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.slf4j.Logger;

import javax.annotation.Nullable;

/**
 * (v0.7.104) /froggydude vs lookout3d: a luta do FroggyDude com o caçador do LookOut3D (só com o mod dele).
 *
 * v0.7.104 (LM 12/12, "pode continuar as cenas?"): depois do primeiro golpe a luta segue (Fight, montada inteira no
 * começo): troca de golpes dos dois mods até o vencedor deste mundo (DuelOdds: a semente decide quem é mais forte; o
 * resto, quais golpes e quem acerta, muda a cada vez), o golpe final (o sapo derruba e soca quem está no chão e uiva;
 * ou o Lookout3D agarra, esmaga no chão e ri) e o título com o vencedor.
 *
 * O começo (v0.7.103), vista só por quem digitou (roteiro do LM, 12/12): o Lookout3D vem andando de longe; o
 * FroggyDude surge no mundo (a pose da entrada dele, "entrou no jogo" no chat), uiva pro céu (a animação e o som da
 * entrada, FroggydudeEntity INTRO) e dispara de quatro (run_frenzy); o Lookout3D já começou a correr um pouco antes.
 * Quem acerta o primeiro golpe varia a cada vez (Strike): o pulo ou a mordida do sapo, ou o soco, a pancada no chão ou
 * o pulo do Lookout3D (pelo comando do mod dele, /lookout3d attack, rodado como a própria criatura). Logo depois do
 * golpe, corte seco pro preto e o título. A luta inteira (e quem vence: DuelOdds) vem depois.
 *
 * Os dois nascem e ficam SEMPRE de frente um pro outro (corpo, cabeça e os valores de antes, desde o 1º tick; o
 * cliente também trava: DuelCamera.lockFacing). Ficam sem IA e sem levar dano; quem manda é o tempo daqui (os ticks
 * abaixo, que o cliente também usa pra câmera). O Lookout3D da cena some no preto: ele é só ator.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LookoutDuel {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Marca o Lookout3D da cena (sobrou de um mundo fechado no meio: some ao carregar). */
    public static final String TAG = "froggydude_duel";

    // ---- o roteiro (ticks desde o começo; 20 = 1 s) ----
    /** O FroggyDude surge (a pose da entrada); o uivo (o mesmo tempo da entrada dele: INTRO_HOWL); a pose acaba. */
    public static final int APPEAR = 30, HOWL = APPEAR + FroggydudeEntity.INTRO_HOWL, RUN = APPEAR + FroggydudeEntity.INTRO_END;
    /** O Lookout3D anda desde o começo e começa a correr um pouco antes do sapo. */
    public static final int LOOKOUT_RUN = 100;
    /** O primeiro golpe acerta. Daí pra frente o tempo vem da luta (Fight): o corte pro preto e o título dependem dela. */
    public static final int IMPACT = 140;
    /** Depois do corte: o título (com o vencedor) e quanto ele fica; o Lookout3D sai no preto. */
    public static final int TITLE_DELAY = 6, TITLE_LEN = 70, VANISH_DELAY = 8;

    public static int titleAt(int cut) {
        return cut + TITLE_DELAY;
    }

    public static int titleEnd(int cut) {
        return titleAt(cut) + TITLE_LEN;
    }

    public static int endAt(int cut) {
        return titleEnd(cut) + 4;
    }
    /** Os planos da câmera: aberto; atrás do sapo (surge); o uivo; a corrida; o golpe. */
    public static final int SHOT2 = APPEAR - 2, SHOT3 = HOWL - 2, SHOT4 = LOOKOUT_RUN, SHOT5 = IMPACT - 10;

    /** Onde fica cada um, a partir do centro da arena (C) e da direção u (do sapo pro Lookout3D). */
    private static final double FROGGY_AT = -7.0D, LOOKOUT_FROM = 18.0D, LOOKOUT_WALK_TO = 12.5D, AHEAD = 12.0D;
    /** O sapo fica escondido debaixo do chão até surgir (sobe numa fumaça baixa, na frente dele). */
    private static final double HIDDEN_DEPTH = 2.6D;
    /** Velocidade do galope (blocos por tick) e de quanto em quanto tempo ele chega no embalo. */
    private static final double GALLOP = 0.45D;

    /** O primeiro golpe: de quem e qual. */
    public enum Strike {
        /** O sapo pula em cima dele (jump_pin): sai de 4,5 blocos, cai no peito dele e empurra pra trás. */
        FROGGY_POUNCE(true, 4.5D, 10, null),
        /** O sapo chega colado e morde (bite: o bote é aos 0,3 s). */
        FROGGY_BITE(true, 1.3D, 6, null),
        /** O Lookout3D soca: o sapo voa pra trás (flung). */
        LOOKOUT_PUNCH(false, 1.6D, 2, "punch"),
        /** A pancada de cima pra baixo: o sapo é esmagado no chão (voa baixo, pouco). */
        LOOKOUT_SLAM(false, 1.6D, 2, "slam"),
        /** O Lookout3D pula os últimos blocos e cai em cima do sapo. */
        LOOKOUT_JUMP(false, 1.4D, 2, "jump");

        final boolean froggyHits;
        /** Distância do sapo pro Lookout3D quando ele para de correr; e quantos ticks antes do impacto. */
        final double gap;
        final int lead;
        /** O ataque do mod dele (/lookout3d attack ...), ou null. */
        @Nullable
        final String lookoutMove;

        Strike(boolean froggyHits, double gap, int lead, @Nullable String lookoutMove) {
            this.froggyHits = froggyHits;
            this.gap = gap;
            this.lead = lead;
            this.lookoutMove = lookoutMove;
        }
    }

    @Nullable
    private static Run run;

    private LookoutDuel() {
    }

    private static final class Run {
        final ServerPlayer viewer;
        final ServerLevel level;
        final FroggydudeEntity froggy;
        final Mob lookout;
        final long start;
        final Vec3 center, fwd, u;
        final Strike strike;
        /** Onde o Lookout3D está no impacto (em u), e onde o sapo para de correr. */
        final double meet, froggyStop;
        /** Quando o sapo para de correr (a partir daí, o golpe). */
        final int froggyStopAt;
        double froggyY, lookoutY;
        boolean lookoutGone;
        /** O resto da luta, montado no começo (depois do primeiro golpe). */
        Fight fight;
        /** (v0.7.105) O que ele tinha nas mãos (uma arma roubada): fica guardado durante a luta e volta no fim. */
        net.minecraft.world.item.ItemStack savedMain = net.minecraft.world.item.ItemStack.EMPTY,
                savedOff = net.minecraft.world.item.ItemStack.EMPTY;

        Run(ServerPlayer viewer, ServerLevel level, FroggydudeEntity froggy, Mob lookout, long start, Vec3 center, Vec3 fwd,
            Strike strike) {
            this.viewer = viewer;
            this.level = level;
            this.froggy = froggy;
            this.lookout = lookout;
            this.start = start;
            this.center = center;
            this.fwd = fwd;
            this.u = new Vec3(-fwd.z, 0, fwd.x);
            this.strike = strike;
            this.froggyStopAt = IMPACT - strike.lead;
            // o sapo galopa de FROGGY_AT a partir de RUN; onde ele chega no froggyStopAt define onde os dois se encontram
            this.froggyStop = FROGGY_AT + run(froggyStopAt - RUN);
            this.meet = froggyStop + strike.gap;
            this.froggyY = center.y;
            this.lookoutY = center.y;
        }

        Vec3 along(double k) {
            return center.add(u.scale(k));
        }

        /** Quanto o galope anda em {@code ticks} (arranca em ~5 ticks, depois velocidade cheia). */
        static double run(double ticks) {
            double a = 5D;
            if (ticks <= 0D) return 0D;
            return ticks < a ? GALLOP * ticks * ticks / (2D * a) : GALLOP * (ticks - a / 2D);
        }
    }

    /** A cena está mandando nesse FroggyDude (FroggydudeEntity.tick: sem ela, ele sai do estado DUEL). */
    public static boolean controls(FroggydudeEntity froggy) {
        return run != null && run.froggy == froggy;
    }

    public static boolean running() {
        return run != null;
    }

    // ---------------------------------------------------------------- começo

    /** Começa a cena pra {@code viewer}. Devolve o motivo de não começar (null = começou). */
    @Nullable
    public static Component start(ServerPlayer viewer) {
        if (!Lookout3DCompat.loaded()) return Component.translatable("froggydude.cmd.vs.no_mod");
        if (run != null) return Component.translatable("froggydude.cmd.vs.busy");
        ServerLevel level = viewer.serverLevel();
        MinecraftServer server = level.getServer();

        float yaw = viewer.getYRot() * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)).normalize();
        Vec3 base = viewer.position().add(fwd.scale(AHEAD));
        Double cy = ground(level, base.x, base.z, viewer.getY());
        if (cy == null) return Component.translatable("froggydude.cmd.vs.no_space");
        Vec3 center = new Vec3(base.x, cy, base.z);
        Vec3 u = new Vec3(-fwd.z, 0, fwd.x);
        Vec3 f0 = center.add(u.scale(FROGGY_AT)), l0 = center.add(u.scale(LOOKOUT_FROM));
        Double fy = ground(level, f0.x, f0.z, cy), ly = ground(level, l0.x, l0.z, cy);
        if (fy == null || ly == null) return Component.translatable("froggydude.cmd.vs.no_space");
        // de frente um pro outro desde o 1º tick (LM 12/12: nasciam de costas e giravam)
        float froggyYaw = yawOf(u.x, u.z), lookoutYaw = yawOf(-u.x, -u.z);

        // o FroggyDude: o do mundo (um por mundo), ou um novo; escondido debaixo do chão até surgir
        FroggydudeEntity froggy = FroggyKeeper.find(server);
        if (froggy != null) {
            FroggyState s = froggy.getFroggyState();
            if (froggy.isReviving() || !(s == FroggyState.IDLE || s == FroggyState.CHASE || s == FroggyState.TAUNT
                    || s == FroggyState.BUILD)) {
                return Component.translatable("froggydude.cmd.vs.froggy_busy");
            }
            if (froggy.level() != level) {
                if (!FroggyKeeper.bringNear(froggy, viewer, 8.0D, 20.0D, FroggyKeeper.Sight.ANY)) {
                    return Component.translatable("froggydude.cmd.vs.froggy_busy");
                }
                froggy = FroggyKeeper.find(server); // trocar de dimensão cria uma entidade nova
                if (froggy == null || froggy.level() != level) return Component.translatable("froggydude.cmd.vs.froggy_busy");
            }
            froggy.teleportTo(f0.x, fy - HIDDEN_DEPTH, f0.z);
            froggy.faceDirection(u.x, u.z);
        } else {
            froggy = ModEntityTypes.FROGGYDUDE.get().create(level);
            if (froggy == null) return Component.translatable("froggydude.cmd.vs.froggy_busy");
            // sem a cutscene de entrada no meio desta (FroggyKeeper.onJoin)
            FroggyWorldData data = FroggyWorldData.get(server);
            data.introDone = true;
            data.setDirty();
            froggy.moveTo(f0.x, fy - HIDDEN_DEPTH, f0.z, froggyYaw, 0F);
            froggy.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(f0.x, fy, f0.z)), MobSpawnType.COMMAND, null, null);
            froggy.faceDirection(u.x, u.z);
            level.addFreshEntity(froggy);
        }

        // o Lookout3D: o ator da cena (o que já estiver no mundo fica onde está), já virado pro sapo
        Mob lookout = Lookout3DCompat.create(level);
        if (lookout == null) return Component.translatable("froggydude.cmd.vs.no_entity", String.valueOf(Lookout3DCompat.modId()));
        lookout.moveTo(l0.x, ly, l0.z, lookoutYaw, 0F);
        try {
            lookout.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(l0.x, ly, l0.z)), MobSpawnType.COMMAND, null, null);
        } catch (RuntimeException ignored) {
            // o mod dele pode querer coisas que a cena não tem; o ator fica do jeito que nasceu
        }
        lookout.setNoAi(true);
        lookout.setInvulnerable(true);
        lookout.setPersistenceRequired();
        lookout.setSilent(false);
        lookout.addTag(TAG);
        face(lookout, -u.x, -u.z);
        if (!level.addFreshEntity(lookout)) return Component.translatable("froggydude.cmd.vs.no_entity", Lookout3DCompat.idOf(lookout));

        froggy.setTarget(null);
        froggy.getNavigation().stop();
        froggy.setDuelPose(FroggydudeEntity.DUEL_CROUCH);
        froggy.setFroggyState(FroggyState.DUEL);
        ModNetwork.sendRelease(viewer); // se estava preso/pego, solta

        DuelOdds odds = DuelOdds.of(level, froggy, lookout);
        Strike strike = pickStrike(level, odds);
        Run r = new Run(viewer, level, froggy, lookout, level.getGameTime(), center, fwd, strike);
        // (v0.7.105, LM 13/12: "O froggydude não possui espada") sem nada nas mãos durante a luta
        r.savedMain = froggy.getMainHandItem().copy();
        r.savedOff = froggy.getOffhandItem().copy();
        froggy.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        froggy.setItemInHand(InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        r.froggyY = fy;
        r.lookoutY = ly;
        r.fight = Fight.build(r, odds, level.getRandom());
        run = r;
        LOGGER.info("[FroggyDude] duelo com {} ({}): primeiro golpe {}; vence {} (folga {}); luta: {}; corte aos {} ticks",
                Lookout3DCompat.idOf(lookout), Lookout3DCompat.modId(), strike, r.fight.froggyWins ? "o FroggyDude" : "o Lookout3D",
                String.format(java.util.Locale.ROOT, "%.2f", odds.margin()), r.fight.log, r.fight.cut);
        place(r, 0);
        ModNetwork.sendDuel(viewer, new DuelPacket(DuelPacket.START, froggy.getId(), lookout.getId(), r.start,
                center.x, center.y, center.z, (float) fwd.x, (float) fwd.z, r.fight.cut, r.fight.froggyWins,
                r.fight.cueTicks(), r.fight.cueShots(), r.fight.impactTicks(), r.fight.downTicks()));
        return null;
    }

    /**
     * Quem acerta o primeiro golpe muda a cada vez, mas pende pro mais forte deste mundo (DuelOdds, pela semente): 60%
     * pra quem vence aqui quando é por um fio, até 75% quando é atropelo. O golpe, entre os de cada um, é sorteado.
     */
    private static Strike pickStrike(ServerLevel level, DuelOdds odds) {
        double lean = 0.10D + 0.15D * odds.margin();
        double froggyFirst = 0.5D + (odds.froggyWins() ? lean : -lean);
        var rnd = level.getRandom();
        if (rnd.nextDouble() < froggyFirst) return rnd.nextBoolean() ? Strike.FROGGY_POUNCE : Strike.FROGGY_BITE;
        return switch (rnd.nextInt(3)) {
            case 0 -> Strike.LOOKOUT_PUNCH;
            case 1 -> Strike.LOOKOUT_SLAM;
            default -> Strike.LOOKOUT_JUMP;
        };
    }

    // ---------------------------------------------------------------- a cena

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || run == null) return;
        Run r = run;
        int t = (int) (r.level.getGameTime() - r.start);
        int cut = r.fight.cut, end = endAt(cut);
        if (!r.viewer.isAlive() || r.viewer.hasDisconnected() || r.viewer.level() != r.level || !r.froggy.isAlive()
                || r.froggy.level() != r.level || (!r.lookoutGone && r.lookout.isRemoved()) || t > end + 40) {
            finish(r);
            return;
        }
        // (v0.7.105) o relógio da cena: a câmera segue o servidor (no celular o servidor fica lento e os sons saíam
        // fora de hora)
        if (t % 5 == 0 && t <= end) ModNetwork.sendDuel(r.viewer, DuelPacket.sync(t));
        if (actResetAt >= 0L && r.level.getGameTime() >= actResetAt) {
            actResetAt = -1L;
            if (!r.lookoutGone) lookoutAct(r, "idle");
        }
        if (t < cut) {
            place(r, t);
            if (t <= IMPACT) events(r, t);
            r.fight.fire(r, t);
        }
        if (t == cut) {
            r.froggy.setTongueLength(0F);
            r.froggy.setDuelPose(FroggydudeEntity.DUEL_CROUCH);
        }
        if (t == cut + VANISH_DELAY && !r.lookoutGone) {
            r.lookoutGone = true;
            r.lookout.discard();
        }
        if (t >= end) finish(r);
    }

    /** Onde cada um está no tick {@code t}, virado pra onde, e em que pose. */
    private static void place(Run r, int t) {
        Fight fi = r.fight;
        boolean scripted = t >= fi.from;
        Vec3 lk = r.along(scripted ? fi.lu(t) : lookoutU(r, t));
        double lkLift = scripted ? fi.ll(t) : lookoutLift(r, t);
        if (!r.lookoutGone) {
            r.lookoutY = smoothGround(r.level, lk, r.lookoutY);
            r.lookout.setPos(lk.x, r.lookoutY + lkLift, lk.z);
            r.lookout.setDeltaMovement(Vec3.ZERO);
            r.lookout.fallDistance = 0F;
        }

        FroggydudeEntity f = r.froggy;
        double fu = scripted ? fi.fu(t) : froggyU(r, t);
        Vec3 fp = r.along(fu);
        if (t < APPEAR) {
            // escondido debaixo de onde vai surgir
            setFrozen(f, fp.x, groundOr(r, fp) - HIDDEN_DEPTH, fp.z);
        } else {
            r.froggyY = smoothGround(r.level, fp, r.froggyY);
            setFrozen(f, fp.x, r.froggyY + (scripted ? fi.fl(t) : froggyLift(r, t)), fp.z);
        }

        // sempre de frente um pro outro (o corpo, a cabeça e os valores de antes: sem girar no cliente)
        if (!r.lookoutGone) {
            Vec3 d = fp.subtract(lk);
            face(r.lookout, d.x, d.z);
            f.faceDirection(-d.x, -d.z);
        } else {
            f.faceDirection(r.u.x, r.u.z);
        }

        byte pose = scripted ? fi.pose(t) : froggyPose(r, t);
        if (f.getDuelPose() != pose) f.setDuelPose(pose);
    }

    private static void setFrozen(FroggydudeEntity f, double x, double y, double z) {
        f.setPos(x, y, z);
        f.setDeltaMovement(Vec3.ZERO);
        f.fallDistance = 0F;
    }

    private static double groundOr(Run r, Vec3 at) {
        Double g = ground(r.level, at.x, at.z, r.froggyY);
        return g == null ? r.froggyY : g;
    }

    /** O Lookout3D (em u): anda devagar da beira; corre um pouco antes do sapo; no golpe, para, pula ou é empurrado. */
    private static double lookoutU(Run r, int t) {
        if (t < LOOKOUT_RUN) return Mth.lerp(t / (double) LOOKOUT_RUN, LOOKOUT_FROM, LOOKOUT_WALK_TO);
        Strike s = r.strike;
        if (s == Strike.LOOKOUT_JUMP && t >= IMPACT - 12) {
            // os últimos blocos no pulo, caindo em cima do sapo
            double j = Mth.clamp((t - (IMPACT - 12)) / 12D, 0D, 1D);
            return Mth.lerp(j, lookoutRunAt(r, IMPACT - 12), r.froggyStop + 0.9D);
        }
        if (t < arrive(s)) return lookoutRunAt(r, t);
        if (!s.froggyHits) return r.meet; // plantou o pé pra bater
        // apanhou: é empurrado pra trás, freando
        double k = Mth.clamp((t - IMPACT) / 10D, 0D, 1D);
        double push = s == Strike.FROGGY_POUNCE ? 3.0D : 1.4D;
        return r.meet + push * (1D - (1D - k) * (1D - k));
    }

    /** Quando ele termina a corrida: quem bate chega um pouco antes e planta o pé; quem apanha vem até o impacto. */
    private static int arrive(Strike s) {
        return s.froggyHits || s == Strike.LOOKOUT_JUMP ? IMPACT : IMPACT - 6;
    }

    /** Correndo: arranca (acelerando no começo) e vem reto até o ponto do encontro. */
    private static double lookoutRunAt(Run r, int t) {
        double k = Mth.clamp((t - LOOKOUT_RUN) / (double) (arrive(r.strike) - LOOKOUT_RUN), 0D, 1D);
        double e = k < 0.15D ? k * k / 0.3D : (k - 0.075D) / 0.925D;
        return Mth.lerp(e, LOOKOUT_WALK_TO, r.meet);
    }

    private static double lookoutLift(Run r, int t) {
        if (r.strike != Strike.LOOKOUT_JUMP || t < IMPACT - 12 || t >= IMPACT) return 0D;
        return 1.5D * Math.sin(Math.PI * (t - (IMPACT - 12)) / 12D);
    }

    /** O FroggyDude (em u): parado até a pose acabar; galopa; o golpe dele, ou voa pra trás com o do Lookout3D. */
    private static double froggyU(Run r, int t) {
        if (t < RUN) return FROGGY_AT;
        Strike s = r.strike;
        if (t < r.froggyStopAt) return FROGGY_AT + Run.run(t - RUN);
        if (s == Strike.FROGGY_POUNCE) {
            // o pulo: de 4,5 blocos até o peito dele; depois vai junto com ele, por cima
            if (t < IMPACT) return Mth.lerp((t - r.froggyStopAt) / (double) s.lead, r.froggyStop, r.meet - 0.7D);
            return lookoutU(r, t) - 0.6D;
        }
        if (s == Strike.FROGGY_BITE) {
            // o bote: um passo pra frente na mordida, acompanha o empurrão
            if (t < IMPACT) return r.froggyStop + 0.3D * (t - r.froggyStopAt) / s.lead;
            return Math.max(r.froggyStop + 0.3D, lookoutU(r, t) - 1.1D);
        }
        // apanhou: voa pra trás
        if (t < IMPACT) return r.froggyStop;
        double k = Mth.clamp((t - IMPACT) / 12D, 0D, 1D);
        double back = s == Strike.LOOKOUT_SLAM ? 1.6D : s == Strike.LOOKOUT_JUMP ? 3.0D : 4.2D;
        return r.froggyStop - back * (1D - (1D - k) * (1D - k));
    }

    private static double froggyLift(Run r, int t) {
        Strike s = r.strike;
        if (s == Strike.FROGGY_POUNCE && t >= r.froggyStopAt) {
            if (t < IMPACT) return 1.7D * Math.sin(Math.PI * 0.62D * (t - r.froggyStopAt) / s.lead);
            return Mth.lerp(Mth.clamp((t - IMPACT) / 10D, 0D, 1D), 1.5D, 0.4D); // por cima dele, descendo
        }
        if (!s.froggyHits && t >= IMPACT) {
            double k = Mth.clamp((t - IMPACT) / 12D, 0D, 1D);
            double h = s == Strike.LOOKOUT_SLAM ? 0.25D : s == Strike.LOOKOUT_JUMP ? 0.8D : 1.3D;
            return h * Math.sin(Math.PI * k);
        }
        return 0D;
    }

    private static byte froggyPose(Run r, int t) {
        Strike s = r.strike;
        if (t < APPEAR) return FroggydudeEntity.DUEL_CROUCH;
        if (t < RUN) return FroggydudeEntity.DUEL_INTRO;
        if (t < r.froggyStopAt) return FroggydudeEntity.DUEL_RUN;
        return switch (s) {
            case FROGGY_POUNCE -> FroggydudeEntity.DUEL_POUNCE;
            case FROGGY_BITE -> FroggydudeEntity.DUEL_BITE;
            default -> t < IMPACT ? FroggydudeEntity.DUEL_RUN : FroggydudeEntity.DUEL_FLUNG;
        };
    }

    /** Sons, partículas, o chat e o golpe do mod dele, nos ticks certos. */
    private static void events(Run r, int t) {
        ServerLevel lv = r.level;
        FroggydudeEntity f = r.froggy;
        Strike s = r.strike;
        // os passos do caçador: andando, depois correndo
        if (!r.lookoutGone && t < IMPACT) {
            if (t < LOOKOUT_RUN ? t % 11 == 0 : (t - LOOKOUT_RUN) % 6 == 0) {
                at(lv, r.lookout, SoundEvents.WARDEN_STEP, t < LOOKOUT_RUN ? 1.0F : 1.4F, t < LOOKOUT_RUN ? 0.7F : 0.8F);
            }
        }
        if (t == APPEAR) {
            // surge: uma fumaça baixa, na frente dele (v0.7.104: a de antes, grande e em volta, tapava a câmera que fica
            // atrás do ombro dele por ~1,5 s) e o "entrou no jogo" (como a entrada dele)
            Vec3 p = f.position().add(r.u.scale(0.9D));
            double gy = r.froggyY;
            lv.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, gy + 0.25D, p.z, 10, 0.35D, 0.12D, 0.35D, 0.01D);
            lv.sendParticles(ParticleTypes.POOF, p.x, gy + 0.15D, p.z, 12, 0.4D, 0.08D, 0.4D, 0.03D);
            lv.playSound(null, p.x, gy, p.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.5F);
            r.viewer.sendSystemMessage(Component.translatable("multiplayer.player.joined",
                    com.froggydude.world.Invasion.NAME).withStyle(ChatFormatting.YELLOW));
        }
        if (t == HOWL) lv.playSound(null, f.getX(), f.getY(), f.getZ(), ModSounds.INTRO_HOWL.get(), SoundSource.HOSTILE, 2.2F, 1.0F);
        if (t == RUN) f.playSound(ModSounds.FRENZY_RUN.get(), 2.0F, 1.0F);
        if (t >= RUN && t < r.froggyStopAt && (t - RUN) % 6 == 0) f.playSound(ModSounds.GALLOP.get(), 1.5F, 1.0F);

        // o golpe
        if (s == Strike.FROGGY_POUNCE && t == r.froggyStopAt) f.playSound(ModSounds.LEAP.get(), 2.0F, 1.0F);
        if (s.lookoutMove != null && t == IMPACT - 10) lookoutMove(r, s.lookoutMove);
        if (s.lookoutMove != null && t == IMPACT - 3 && !r.lookoutGone) r.lookout.swing(InteractionHand.MAIN_HAND);
        if (t == IMPACT) {
            LivingEntity hit = s.froggyHits ? r.lookout : f;
            LivingEntity by = s.froggyHits ? f : r.lookout;
            if (!r.lookoutGone) lv.broadcastDamageEvent(hit, lv.damageSources().mobAttack(by));
            Vec3 c = hit.position().add(0, hit.getBbHeight() * 0.6D, 0);
            lv.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 24, 0.4D, 0.4D, 0.4D, 0.4D);
            lv.sendParticles(ParticleTypes.DAMAGE_INDICATOR, c.x, c.y, c.z, 6, 0.3D, 0.3D, 0.3D, 0.1D);
            lv.playSound(null, c.x, c.y, c.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 2.0F, 0.7F);
            switch (s) {
                case FROGGY_POUNCE -> lv.playSound(null, c.x, c.y, c.z, ModSounds.SMASH.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
                case FROGGY_BITE -> lv.playSound(null, c.x, c.y, c.z, ModSounds.BITE.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
                case LOOKOUT_SLAM -> {
                    lv.playSound(null, c.x, c.y, c.z, SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 2.0F, 0.6F);
                    lv.sendParticles(ParticleTypes.EXPLOSION, f.getX(), r.froggyY + 0.2D, f.getZ(), 1, 0D, 0D, 0D, 0D);
                }
                default -> lv.playSound(null, c.x, c.y, c.z, SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 2.0F, 0.8F);
            }
            if (!s.froggyHits) f.vocalize(ModSounds.PAIN.get(), 1.8F);
        }
    }

    /**
     * O golpe do mod dele: /lookout3d attack &lt;golpe&gt;, rodado COMO a criatura da cena (fonte = ela, permissão de
     * servidor, sem mensagem no chat). Sem o comando (ou se ele recusar), o golpe fica só com o que a cena faz (o
     * braço, o som e o sapo voando). O resultado vai pro latest.log, pra conferir se pegou a criatura certa.
     */
    private static void lookoutMove(Run r, String move) {
        if (r.lookoutGone) return;
        // (v0.7.104, testado com o LookOut3D 2.0 de verdade) o /lookout3d attack só bate em JOGADOR e só na caçada do
        // mod dele ("A player is required..."): a cena toca a animação do golpe direto (o "ato" sincronizado dele)
        if (lookoutAct(r, move)) {
            int keep = switch (move) {
                case "laugh", "pin", "idle" -> -1; // o próximo ato troca (ou a cena acaba)
                case "barrage" -> 46;
                default -> ACT_TICKS;
            };
            actResetAt = keep < 0 ? -1L : r.level.getGameTime() + keep;
            return;
        }
        MinecraftServer server = r.level.getServer();
        var dispatcher = server.getCommands().getDispatcher();
        if (dispatcher.getRoot().getChild("lookout3d") == null) {
            LOGGER.info("[FroggyDude] duelo: sem o comando /lookout3d; golpe '{}' só com a cena", move);
            return;
        }
        CommandSourceStack src = r.lookout.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        try {
            int res = dispatcher.execute("lookout3d attack " + move, src);
            LOGGER.info("[FroggyDude] duelo: /lookout3d attack {} -> {}", move, res);
        } catch (Exception e) {
            LOGGER.info("[FroggyDude] duelo: /lookout3d attack {} falhou: {}", move, e.getMessage());
        }
    }

    /** Quanto o golpe dele fica tocando antes da cena devolver ele pro normal (o ato não acaba sozinho sem a IA dele). */
    private static final int ACT_TICKS = 30;
    /** Quando devolver o Lookout3D pro ato normal (tick do jogo), ou -1. */
    private static long actResetAt = -1L;
    private static boolean actWarned;

    /**
     * O golpe pela animação do mod dele: LookOutEntity.set(Act) (privado; o ato vai sincronizado pra quem assiste, com
     * um número novo a cada vez, e o desenho dele toca o golpe). Só a animação: o dano e o resto quem faz é a cena. Se o
     * mod dele mudar e isso não existir mais, volta pro comando (e a cena segue igual).
     */
    private static boolean lookoutAct(Run r, String move) {
        String act = switch (move) {
            case "punch" -> "SWING";
            case "slam" -> "SLAM";
            case "jump" -> "JUMP";
            case "grab" -> "GRAB";
            case "laugh" -> "LAUGH";
            case "pin" -> "PIN";
            case "barrage" -> "BARRAGE";
            case "stomp" -> "STOMP";
            case "idle" -> "IDLE";
            default -> null;
        };
        if (act == null) return false;
        try {
            Class<?> actCls = Class.forName("com.pkfl.lookout3d.entity.Act", false, r.lookout.getClass().getClassLoader());
            Object value = actCls.getMethod("valueOf", String.class).invoke(null, act);
            java.lang.reflect.Method set = null;
            for (Class<?> c = r.lookout.getClass(); c != null && set == null; c = c.getSuperclass()) {
                try {
                    set = c.getDeclaredMethod("set", actCls);
                } catch (NoSuchMethodException ignored) {
                    // sobe pra classe de cima
                }
            }
            if (set == null) throw new NoSuchMethodException("set(Act)");
            set.setAccessible(true);
            set.invoke(r.lookout, value);
            LOGGER.info("[FroggyDude] duelo: golpe '{}' pela animação dele ({})", move, act);
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (!actWarned) {
                actWarned = true;
                LOGGER.info("[FroggyDude] duelo: sem a animação dos golpes do mod dele ({}); tento o comando", e.toString());
            }
            return false;
        }
    }

    private static void at(ServerLevel lv, Entity e, SoundEvent s, float vol, float pitch) {
        lv.playSound(null, e.getX(), e.getY(), e.getZ(), s, SoundSource.HOSTILE, vol, pitch);
    }

    // ---------------------------------------------------------------- fim

    private static void finish(Run r) {
        if (run == r) run = null;
        actResetAt = -1L;
        if (!r.lookoutGone && !r.lookout.isRemoved()) r.lookout.discard();
        r.lookoutGone = true;
        if (r.froggy.isAlive()) {
            if (!r.savedMain.isEmpty() && r.froggy.getMainHandItem().isEmpty()) r.froggy.setItemInHand(InteractionHand.MAIN_HAND, r.savedMain);
            if (!r.savedOff.isEmpty() && r.froggy.getOffhandItem().isEmpty()) r.froggy.setItemInHand(InteractionHand.OFF_HAND, r.savedOff);
        }
        if (r.froggy.isAlive() && r.froggy.getFroggyState() == FroggyState.DUEL) {
            r.froggy.setTongueLength(0F);
            r.froggy.setDuelPose(FroggydudeEntity.DUEL_CROUCH);
            r.froggy.setFroggyState(FroggyState.IDLE);
        }
        if (!r.viewer.hasDisconnected()) {
            ModNetwork.sendDuel(r.viewer, DuelPacket.end());
            r.viewer.sendSystemMessage(Component.translatable("froggydude.cmd.vs.started", Lookout3DCompat.modId(),
                    Component.translatable("froggydude.duel.strike." + r.strike.name().toLowerCase(java.util.Locale.ROOT))));
            r.viewer.sendSystemMessage(Component.translatable(r.fight.froggyWins ? "froggydude.cmd.vs.won.froggy"
                    : "froggydude.cmd.vs.won.lookout", r.fight.blows));
        }
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        if (run != null) finish(run);
    }

    /** Quem assiste não leva dano no meio da cena (está sem controle nenhum). */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (run != null && event.getEntity() == run.viewer) event.setCanceled(true);
    }

    /** Um ator que sobrou de um mundo fechado no meio da cena: some. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !event.loadedFromDisk()) return;
        if (event.getEntity().getTags().contains(TAG)) event.setCanceled(true);
    }

    // ---------------------------------------------------------------- utilidades

    /** O chão em (x, z) perto da altura {@code ref}: bloco firme com 2 de ar em cima. Null se não tiver. */
    @Nullable
    private static Double ground(ServerLevel level, double x, double z, double ref) {
        int bx = Mth.floor(x), bz = Mth.floor(z), top = Mth.floor(ref) + 6, bottom = Mth.floor(ref) - 8;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = top; y >= bottom; y--) {
            p.set(bx, y, bz);
            if (!level.getBlockState(p).isFaceSturdy(level, p, net.minecraft.core.Direction.UP)) continue;
            if (!level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) continue;
            if (!level.getBlockState(p.above(2)).getCollisionShape(level, p.above(2)).isEmpty()) continue;
            if (!level.getFluidState(p.above()).isEmpty()) continue;
            return (double) (y + 1);
        }
        return null;
    }

    /** O chão debaixo de {@code at}, suavizado (sem pulo de um bloco num tick só); sem chão, fica na altura de antes. */
    private static double smoothGround(ServerLevel level, Vec3 at, double prev) {
        Double g = ground(level, at.x, at.z, prev);
        if (g == null) return prev;
        return Math.abs(g - prev) <= 0.05D ? g : prev + Mth.clamp(g - prev, -0.35D, 0.35D);
    }

    private static float yawOf(double dx, double dz) {
        return (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90F;
    }

    private static void face(Mob m, double dx, double dz) {
        float yaw = yawOf(dx, dz);
        m.setYRot(yaw);
        m.yRotO = yaw;
        m.setYBodyRot(yaw);
        m.yBodyRotO = yaw;
        m.setYHeadRot(yaw);
        m.yHeadRotO = yaw;
        m.setXRot(0F);
    }

    // ---------------------------------------------------------------- (v0.7.104) a luta depois do primeiro golpe

    /** Os planos da câmera da luta (DuelCamera): de lado; atrás do sapo; atrás do Lookout3D; baixo; no chão; o vencedor. */
    public static final byte SHOT_SIDE = 0, SHOT_OTS_FROGGY = 1, SHOT_OTS_LOOKOUT = 2, SHOT_LOW = 3, SHOT_PIN = 4,
            SHOT_HERO = 5;
    /**
     * (v0.7.105) Os planos do roteiro novo: aberto acompanhando um voo; close da cara do sapo / do Lookout3D; rente ao
     * chão na cara de quem caiu (o sapo / o Lookout3D); baixo no caminho da investida; de baixo, o choque no ar; do chão
     * olhando o céu (o sapo caindo lá de cima).
     */
    public static final byte SHOT_WIDE = 6, SHOT_CLOSE_FROGGY = 7, SHOT_CLOSE_LOOKOUT = 8, SHOT_DOWN_FROGGY = 9,
            SHOT_DOWN_LOOKOUT = 10, SHOT_CHARGE = 11, SHOT_AIR = 12, SHOT_SKY_UP = 13;

    /** Os golpes da troca: os do sapo e os do Lookout3D (os dele com o comando do mod dele). */
    private enum Move {
        BITE(true), POUNCE(true), WHIP(true), PUNCH(false), SLAM(false), JUMP(false), GRAB(false);

        final boolean froggy;

        Move(boolean froggy) {
            this.froggy = froggy;
        }
    }

    /**
     * A luta inteira, tick a tick, montada no começo: onde cada um está (em u, e a altura), a pose do sapo, os sons e
     * golpes de cada tick, os cortes da câmera e quando cada pancada acerta (a câmera treme). Do primeiro golpe pra
     * frente (from); antes disso vale o começo da v0.7.103 (as funções acima).
     */
    private static final class Fight {
        private static final int MAX = 2400;
        final int from;
        final boolean froggyWins;
        private final double[] fu = new double[MAX], fl = new double[MAX], lu = new double[MAX], ll = new double[MAX];
        private final byte[] pose = new byte[MAX];
        private int n;
        private final java.util.Map<Integer, java.util.List<java.util.function.Consumer<Run>>> ev = new java.util.HashMap<>();
        private final java.util.List<int[]> cues = new java.util.ArrayList<>();
        private final java.util.List<Integer> impacts = new java.util.ArrayList<>();
        /** (v0.7.105) Quando o Lookout3D fica deitado: [começo, fim] (o cliente gira o desenho dele). */
        private final java.util.List<int[]> downs = new java.util.ArrayList<>();
        /** Quando o perdedor cai de vez (o Lookout3D deitado, ou o sapo no chão); o corte pro preto; golpes que acertaram. */
        int ko = -1, cut;
        int blows;
        final StringBuilder log = new StringBuilder();
        // onde está cada um agora (o último tick posto)
        double cf, cfl, cl, cll;
        byte cp;
        private final net.minecraft.util.RandomSource rnd;

        private Fight(int from, boolean froggyWins, net.minecraft.util.RandomSource rnd) {
            this.from = from;
            this.froggyWins = froggyWins;
            this.rnd = rnd;
        }

        private int idx(int t) {
            return Mth.clamp(t - from, 0, Math.max(0, n - 1));
        }

        double fu(int t) {
            return fu[idx(t)];
        }

        double fl(int t) {
            return fl[idx(t)];
        }

        double lu(int t) {
            return lu[idx(t)];
        }

        double ll(int t) {
            return ll[idx(t)];
        }

        byte pose(int t) {
            return pose[idx(t)];
        }

        void fire(Run r, int t) {
            var list = ev.get(t);
            if (list != null) for (var e : list) e.accept(r);
        }

        int[] cueTicks() {
            return cues.stream().mapToInt(c -> c[0]).toArray();
        }

        byte[] cueShots() {
            byte[] b = new byte[cues.size()];
            for (int i = 0; i < b.length; i++) b[i] = (byte) cues.get(i)[1];
            return b;
        }

        int[] impactTicks() {
            return impacts.stream().mapToInt(Integer::intValue).toArray();
        }

        int[] downTicks() {
            int[] out = new int[downs.size() * 2];
            for (int i = 0; i < downs.size(); i++) {
                out[2 * i] = downs.get(i)[0];
                out[2 * i + 1] = downs.get(i)[1];
            }
            return out;
        }

        void down(int from, int to) {
            downs.add(new int[] {from, to});
        }

        // ---- montar

        int now() {
            return from + n;
        }

        void put(double f, double flift, double l, double llift, byte p) {
            if (n >= MAX) return;
            // o sapo nunca passa pro outro lado do Lookout3D (senão os dois giram)
            f = Math.min(f, l - 0.15D);
            fu[n] = f;
            fl[n] = flift;
            lu[n] = l;
            ll[n] = llift;
            pose[n] = p;
            cf = f;
            cfl = flift;
            cl = l;
            cll = llift;
            cp = p;
            n++;
        }

        void hold(int ticks, byte p) {
            for (int i = 0; i < ticks; i++) put(cf, cfl, cl, cll, p);
        }

        void on(int tick, java.util.function.Consumer<Run> e) {
            ev.computeIfAbsent(tick, k -> new java.util.ArrayList<>()).add(e);
        }

        void cue(int tick, byte shot) {
            cues.add(new int[] {tick, shot});
        }

        void impact(int tick) {
            impacts.add(tick);
        }

        static double easeOut(double k) {
            k = Mth.clamp(k, 0D, 1D);
            return 1D - (1D - k) * (1D - k);
        }

        static double smooth(double k) {
            k = Mth.clamp(k, 0D, 1D);
            return k * k * (3D - 2D * k);
        }

        /**
         * Os dois indo pra distância {@code gap} em {@code ticks}. who: 0 os dois (o meio puxa de leve pro centro da
         * arena, pra luta não sair do quadro), 1 só o sapo, 2 só o Lookout3D. O sapo galopa se for longe, senão fica em
         * guarda; o Lookout3D faz barulho de passo quando anda.
         */
        void approach(double gap, int ticks, int who) {
            double f0 = cf, l0 = cl, fl0 = cfl, ll0 = cll;
            double mid = (f0 + l0) / 2D;
            mid = Mth.lerp(0.3D, mid, 2.5D);
            double ft = who == 2 ? f0 : who == 1 ? l0 - gap : mid - gap / 2D;
            double lt = who == 1 ? l0 : who == 2 ? f0 + gap : mid + gap / 2D;
            boolean gallop = Math.abs(ft - f0) > 1.6D;
            boolean walks = Math.abs(lt - l0) > 0.4D;
            int t0 = now();
            for (int i = 1; i <= ticks; i++) {
                double k = smooth(i / (double) ticks);
                put(Mth.lerp(k, f0, ft), fl0 * (1D - k), Mth.lerp(k, l0, lt), ll0 * (1D - k),
                        gallop && i < ticks - 1 ? FroggydudeEntity.DUEL_RUN : FroggydudeEntity.DUEL_READY);
                if (walks && i % 6 == 1) on(t0 + i, r -> step(r, true));
                if (gallop && i % 6 == 1) on(t0 + i, r -> r.froggy.playSound(ModSounds.GALLOP.get(), 1.4F, 1.0F));
            }
        }

        // ---- os golpes do sapo

        void bite(boolean hit) {
            approach(2.1D, 9, 1);
            int t0 = now();
            double f0 = cf, l0 = cl;
            cue(t0 - 9, SHOT_OTS_FROGGY);
            cue(t0 + 3, SHOT_SIDE);
            on(t0, r -> r.froggy.vocalize(ModSounds.HUNT.get(), 1.4F));
            for (int i = 1; i <= 20; i++) {
                double f = f0 + 0.7D * smooth(i / 6D);
                double l = hit ? l0 + 1.4D * easeOut((i - 6) / 8D) : l0 + 1.7D * easeOut((i - 2) / 5D);
                put(f, 0D, l, 0D, i < 15 ? FroggydudeEntity.DUEL_BITE : FroggydudeEntity.DUEL_READY);
            }
            int at = t0 + 6;
            impact(at);
            on(at, r -> {
                sfx(r, r.froggy, ModSounds.BITE.get(), 2.0F, hit ? 1.0F : 1.2F);
                if (hit) hitLookout(r, 0.35F);
                else whoosh(r, r.froggy);
            });
        }

        void pounce(boolean hit, boolean finisher) {
            approach(4.6D, 10, 0);
            int c0 = now();
            cue(c0 - 10, SHOT_SIDE);
            on(c0, r -> r.froggy.vocalize(ModSounds.SCREAM.get(), 1.6F));
            hold(7, FroggydudeEntity.DUEL_CROUCH);
            int t0 = now();
            double f0 = cf, l0 = cl;
            double target = hit ? l0 - 0.7D : l0 - 0.4D;
            on(t0, r -> r.froggy.playSound(ModSounds.LEAP.get(), 2.0F, 1.0F));
            for (int i = 1; i <= 10; i++) {
                double k = i / 10D;
                double lift = hit ? 1.7D * Math.sin(Math.PI * 0.62D * k) : 1.8D * Math.sin(Math.PI * k);
                double l = hit ? l0 : l0 + 2.6D * easeOut((i - 4) / 6D);
                put(Mth.lerp(k, f0, target), lift, l, 0D, FroggydudeEntity.DUEL_POUNCE);
            }
            int at = now();
            impact(at);
            if (!hit) {
                on(at, r -> {
                    whoosh(r, r.lookout);
                    r.level.playSound(null, r.froggy.getX(), r.froggy.getY(), r.froggy.getZ(), SoundEvents.GENERIC_BIG_FALL,
                            SoundSource.HOSTILE, 1.4F, 0.8F);
                });
                hold(8, FroggydudeEntity.DUEL_CROUCH);
                hold(3, FroggydudeEntity.DUEL_READY);
                return;
            }
            double l1 = cl;
            on(at, r -> {
                sfx(r, r.lookout, ModSounds.SMASH.get(), 2.0F, 1.0F);
                hitLookout(r, 0.5F);
            });
            if (!finisher) {
                for (int i = 1; i <= 10; i++) {
                    double l = l1 + 3.0D * easeOut(i / 10D);
                    put(l - 0.6D, Mth.lerp(i / 10D, 1.5D, 0.4D), l, 0D, FroggydudeEntity.DUEL_POUNCE);
                }
                // pula de cima dele pra trás
                double fA = cf, lB = cl;
                for (int i = 1; i <= 10; i++) {
                    double k = i / 10D;
                    put(Mth.lerp(smooth(k), fA, lB - 3.0D), 0.4D * (1D - k) + 0.9D * Math.sin(Math.PI * k), lB, 0D,
                            FroggydudeEntity.DUEL_READY);
                }
                return;
            }
            // o golpe final: ele cai de costas, o sapo vai junto por cima e soca
            ko = at;
            cue(at, SHOT_LOW);
            on(at + 6, r -> r.level.playSound(null, r.lookout.getX(), r.lookout.getY(), r.lookout.getZ(),
                    SoundEvents.GENERIC_BIG_FALL, SoundSource.HOSTILE, 2.0F, 0.6F));
            for (int i = 1; i <= 10; i++) {
                double l = l1 + 2.0D * easeOut(i / 10D);
                put(l - 0.2D, Mth.lerp(i / 10D, 1.5D, 0.65D), l, 0D, FroggydudeEntity.DUEL_POUNCE);
            }
            int p0 = now();
            cue(p0, SHOT_PIN);
            hold(50, FroggydudeEntity.DUEL_SMASH);
            for (int k = 0; k < 5; k++) {
                int hitAt = p0 + 5 + k * 10;
                impact(hitAt);
                on(hitAt, r -> {
                    sfx(r, r.lookout, ModSounds.SMASH.get(), 1.8F, 0.9F + 0.05F * r.level.getRandom().nextFloat());
                    hitLookout(r, 0.3F);
                });
            }
            on(p0 + 8, r -> r.froggy.vocalize(ModSounds.SMASH_CHANT.get(), 1.8F));
            // sai de cima e uiva
            double fA = cf, lB = cl;
            for (int i = 1; i <= 10; i++) {
                double k = i / 10D;
                put(Mth.lerp(smooth(k), fA, lB - 2.4D), 0.65D * (1D - k) + 0.8D * Math.sin(Math.PI * k), lB, 0D,
                        FroggydudeEntity.DUEL_READY);
            }
            int h0 = now();
            cue(h0, SHOT_HERO);
            on(h0, r -> r.level.playSound(null, r.froggy.getX(), r.froggy.getY(), r.froggy.getZ(), ModSounds.INTRO_HOWL.get(),
                    SoundSource.HOSTILE, 2.2F, 1.0F));
            hold(56, FroggydudeEntity.DUEL_ROAR);
        }

        void whip(boolean hit) {
            approach(3.4D, 9, 0);
            int t0 = now();
            cue(t0 - 9, SHOT_OTS_FROGGY);
            cue(t0 + 4, SHOT_SIDE);
            double f0 = cf, l0 = cl;
            float len = (float) Math.max(1.5D, l0 - f0 - 0.4D);
            on(t0, r -> {
                r.froggy.setTongueLength(len);
                r.froggy.playSound(ModSounds.TONGUE.get(), 2.0F, 1.0F);
            });
            for (int i = 1; i <= 20; i++) {
                double l = hit ? l0 + 1.0D * easeOut((i - 6) / 8D) : l0 + 1.4D * easeOut((i - 2) / 5D);
                put(f0, 0D, l, hit ? 0.25D * Math.sin(Math.PI * Mth.clamp((i - 6) / 8D, 0D, 1D)) : 0D,
                        i < 15 ? FroggydudeEntity.DUEL_WHIP : FroggydudeEntity.DUEL_READY);
            }
            int at = t0 + 6;
            impact(at);
            on(at, r -> {
                if (hit) {
                    sfx(r, r.lookout, SoundEvents.PLAYER_ATTACK_STRONG, 2.0F, 0.6F);
                    hitLookout(r, 0.3F);
                } else {
                    whoosh(r, r.lookout);
                }
            });
            on(t0 + 15, r -> r.froggy.setTongueLength(0F));
        }

        // ---- os golpes do Lookout3D

        /** Ele chega perto, arma o golpe (o comando do mod dele) e bate; quem errou, o sapo dá um mortal pra trás. */
        void lookoutHit(Move m, boolean hit, boolean finisher) {
            String cmd = switch (m) {
                case PUNCH -> "punch";
                case SLAM -> "slam";
                case JUMP -> "jump";
                default -> "grab";
            };
            if (m == Move.JUMP) approach(5.0D, 10, 2);
            else approach(m == Move.GRAB ? 1.3D : 1.6D, 10, 2);
            int t0 = now();
            cue(t0 - 10, SHOT_OTS_LOOKOUT);
            on(t0, r -> lookoutMove(r, cmd));
            on(t0 + 7, r -> {
                if (!r.lookoutGone) r.lookout.swing(InteractionHand.MAIN_HAND);
            });
            double f0 = cf, l0 = cl;
            int wind = m == Move.JUMP ? 12 : 10;
            cue(t0 + wind - 3, SHOT_SIDE);
            for (int i = 1; i <= wind; i++) {
                double l = l0, lift = 0D;
                if (m == Move.JUMP) {
                    double k = i / (double) wind;
                    l = Mth.lerp(k, l0, f0 + 0.9D);
                    lift = 1.5D * Math.sin(Math.PI * k);
                }
                double f = f0, fl = 0D;
                byte p = FroggydudeEntity.DUEL_READY;
                if (!hit && i >= wind - 4) {
                    int j = i - (wind - 4);
                    f = f0 - 2.6D * smooth(j / 16D);
                    fl = 1.1D * Math.sin(Math.PI * Mth.clamp(j / 16D, 0D, 1D));
                    p = FroggydudeEntity.DUEL_FLIP;
                }
                put(f, fl, l, lift, p);
            }
            int at = now();
            impact(at);
            if (!hit) {
                on(at, r -> {
                    whoosh(r, r.lookout);
                    if (m == Move.SLAM || m == Move.JUMP) groundHit(r, r.lookout.position().add(r.u.scale(-1.2D)));
                });
                // o resto do mortal
                for (int j = 5; j <= 22; j++) {
                    double f = f0 - 2.6D * smooth(j / 16D);
                    double fl = 1.1D * Math.sin(Math.PI * Mth.clamp(j / 16D, 0D, 1D));
                    put(f, fl, cl, 0D, j < 21 ? FroggydudeEntity.DUEL_FLIP : FroggydudeEntity.DUEL_READY);
                }
                return;
            }
            if (m == Move.GRAB) {
                grabbed(finisher);
                return;
            }
            double back = m == Move.SLAM ? 1.6D : m == Move.JUMP ? 3.0D : 4.2D;
            double h = m == Move.SLAM ? 0.25D : m == Move.JUMP ? 0.8D : 1.3D;
            on(at, r -> {
                sfx(r, r.froggy, SoundEvents.IRON_GOLEM_ATTACK, 2.0F, m == Move.SLAM ? 0.6F : 0.8F);
                if (m == Move.SLAM) groundHit(r, r.froggy.position());
                hitFroggy(r, m == Move.SLAM ? 0.5F : 0.4F);
            });
            for (int j = 1; j <= 34; j++) {
                double k = Mth.clamp(j / 12D, 0D, 1D);
                put(f0 - back * easeOut(k), h * Math.sin(Math.PI * k), cl, 0D, FroggydudeEntity.DUEL_FLUNG);
            }
            on(at + 12, r -> r.level.playSound(null, r.froggy.getX(), r.froggy.getY(), r.froggy.getZ(),
                    SoundEvents.GENERIC_BIG_FALL, SoundSource.HOSTILE, 1.4F, 0.8F));
            angry();
        }

        /** Agarrado: sobe na mão dele e é jogado longe; no golpe final, esmagado no chão e fica lá. */
        private void grabbed(boolean finisher) {
            int at = now();
            double lA = cl;
            on(at, r -> {
                r.froggy.vocalize(ModSounds.PAIN.get(), 1.8F);
                sfx(r, r.froggy, SoundEvents.IRON_GOLEM_ATTACK, 1.6F, 1.0F);
                hitFroggy(r, 0.2F);
            });
            for (int i = 1; i <= 12; i++) put(lA - 0.8D, 1.6D * smooth(i / 12D), lA, 0D, FroggydudeEntity.DUEL_CROUCH);
            int s0 = now();
            on(s0, r -> {
                if (!r.lookoutGone) r.lookout.swing(InteractionHand.MAIN_HAND);
            });
            if (finisher) {
                // esmaga no chão, na frente dele
                for (int i = 1; i <= 6; i++) {
                    double k = i / 6D;
                    put(Mth.lerp(k, lA - 0.8D, lA - 1.6D), 1.6D * (1D - k * k), lA, 0D, FroggydudeEntity.DUEL_FLUNG);
                }
                int slam = now();
                ko = slam;
                impact(slam);
                cue(slam, SHOT_LOW);
                on(slam, r -> {
                    groundHit(r, r.froggy.position());
                    r.level.playSound(null, r.froggy.getX(), r.froggy.getY(), r.froggy.getZ(), SoundEvents.ANVIL_LAND,
                            SoundSource.HOSTILE, 1.6F, 0.5F);
                    hitFroggy(r, 0.8F);
                    BloodFx.pool(r.level, r.froggy.position(), 1.4F);
                });
                hold(10, FroggydudeEntity.DUEL_FLUNG);
                on(slam + 14, r -> lookoutMove(r, "laugh"));
                on(slam + 16, r -> sfx(r, r.lookout, SoundEvents.WARDEN_ROAR, 1.2F, 1.4F));
                hold(60, FroggydudeEntity.DUEL_LIE);
                return;
            }
            // joga longe
            for (int i = 1; i <= 14; i++) {
                double k = i / 14D;
                put(Mth.lerp(easeOut(k), lA - 0.8D, lA - 7.0D), 1.6D * (1D - k) + 1.4D * Math.sin(Math.PI * k), lA, 0D,
                        FroggydudeEntity.DUEL_FLUNG);
            }
            int land = now();
            impact(land);
            on(land, r -> {
                r.level.playSound(null, r.froggy.getX(), r.froggy.getY(), r.froggy.getZ(), SoundEvents.GENERIC_BIG_FALL,
                        SoundSource.HOSTILE, 1.8F, 0.7F);
                hitFroggy(r, 0.3F);
            });
            hold(22, FroggydudeEntity.DUEL_FLUNG);
            angry();
        }

        /** Às vezes, depois de apanhar, o sapo levanta urrando. */
        private void angry() {
            if (rnd.nextFloat() < 0.4F) {
                int t0 = now();
                on(t0, r -> r.froggy.vocalize(ModSounds.SCREAM.get(), 1.8F));
                hold(14, FroggydudeEntity.DUEL_ROAR);
            }
            hold(4, FroggydudeEntity.DUEL_READY);
        }

        /** Uma pausa em guarda entre os golpes (às vezes um rosnado). */
        void standoff() {
            int t0 = now();
            if (rnd.nextFloat() < 0.35F) on(t0 + 2, r -> r.froggy.vocalize(ModSounds.HUNT.get(), 1.2F));
            approach(Math.max(3.0D, Math.min(5.0D, cl - cf)), 6 + rnd.nextInt(6), 0);
        }

        /** Depois do primeiro golpe: o sapo sai de cima dele (se pulou) e os dois se afastam pra começar a troca. */
        void separate() {
            if (cfl > 0.1D) {
                double fA = cf, flA = cfl, lB = cl;
                for (int i = 1; i <= 10; i++) {
                    double k = i / 10D;
                    put(Mth.lerp(smooth(k), fA, lB - 3.0D), flA * (1D - k) + 0.9D * Math.sin(Math.PI * k), lB, 0D,
                            FroggydudeEntity.DUEL_READY);
                }
            }
            hold(4, FroggydudeEntity.DUEL_READY);
        }

        // ---- a luta toda

        static Fight build(Run r, DuelOdds odds, net.minecraft.util.RandomSource rnd) {
            Strike s = r.strike;
            // (v0.7.105) o roteiro toma conta logo depois do primeiro golpe (o voo de quem apanhou já é dele)
            int firstEnd = IMPACT + 2;
            // teste (-PduelWinner=froggy|lookout): força o vencedor, pra ver os dois finais
            String force = System.getProperty("froggydude.duelWinner", "");
            boolean froggyWins = force.equals("froggy") || !force.equals("lookout") && odds.froggyWins();
            Fight fi = new Fight(firstEnd, froggyWins, rnd);
            fi.cf = froggyU(r, firstEnd - 1);
            fi.cfl = froggyLift(r, firstEnd - 1);
            fi.cl = lookoutU(r, firstEnd - 1);
            fi.cll = lookoutLift(r, firstEnd - 1);
            fi.cp = froggyPose(r, firstEnd - 1);
            boolean fw = fi.froggyWins;
            fi.blows = 1;
            fi.log.append(s.name());
            // (LM 13/12: "Refaz como base, não como cópia") a ordem da luta do Ajthebold: quem apanha voa longe e fica
            // caído; a língua arremessa; a investida e o choque no ar; o final de quem vence
            fi.beatFlight(s.froggyHits);
            fi.beatTongue();
            fi.blows++;
            fi.beatAirClash(fw);
            fi.blows++;
            if (fw) fi.froggyFinale();
            else fi.lookoutFinale();
            fi.blows++;
            fi.log.append(", VOO, LINGUA, CHOQUE NO AR, FINAL ").append(fw ? "CEU" : "SOCOS");
            fi.cut = fi.now();
            return fi;
        }

        // ---- (v0.7.105) o roteiro novo

        /** Cai no chão: o baque, a poeira e a terra (o sapo ou o Lookout3D). */
        private static void landThud(Run r, boolean froggy) {
            Entity e = froggy ? r.froggy : r.lookout;
            if (!froggy && r.lookoutGone) return;
            r.level.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.GENERIC_BIG_FALL, SoundSource.HOSTILE, 1.8F, 0.7F);
            r.level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, e.getX(), e.getY() + 0.1D, e.getZ(), 3, 0.5D, 0.05D, 0.5D, 0.01D);
            r.level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY() + 0.2D, e.getZ(), 10, 0.6D, 0.1D, 0.6D, 0.04D);
        }

        /**
         * A. O primeiro golpe lança quem apanhou longe, num arco alto (a referência, 16-19 s); ele fica caído (o close
         * torto rente ao chão), o outro reage (ri / ruge em close) e ele levanta.
         */
        void beatFlight(boolean froggyHitFirst) {
            int t0 = now();
            cue(t0 - 1, SHOT_WIDE);
            double f0 = cf, fl0 = cfl, l0 = cl, ll0 = cll;
            if (!froggyHitFirst) {
                on(t0, r -> r.froggy.vocalize(ModSounds.PAIN.get(), 1.8F));
                for (int i = 1; i <= 24; i++) {
                    double k = i / 24D;
                    put(f0 - 9.0D * easeOut(k), Math.max(0D, 4.2D * Math.sin(Math.PI * k) + fl0 * (1D - k)), l0, 0D,
                            FroggydudeEntity.DUEL_FLUNG);
                }
                int land = now();
                impact(land);
                on(land, r -> landThud(r, true));
                cue(land, SHOT_DOWN_FROGGY);
                hold(12, FroggydudeEntity.DUEL_LIE);
                // o plano de reação: ele ri do sapo caído
                on(land + 6, r -> lookoutMove(r, "laugh"));
                cue(land + 12, SHOT_CLOSE_LOOKOUT);
                hold(24, FroggydudeEntity.DUEL_LIE);
                cue(now(), SHOT_DOWN_FROGGY);
                hold(4, FroggydudeEntity.DUEL_LIE);
                hold(20, FroggydudeEntity.DUEL_GETUP);
                // de pé, encara a câmera e ruge em close (a referência, 22-23 s)
                int r0 = now();
                cue(r0, SHOT_CLOSE_FROGGY);
                on(r0 + 3, r -> r.froggy.vocalize(ModSounds.SCREAM.get(), 2.0F));
                hold(30, FroggydudeEntity.DUEL_ROAR);
                return;
            }
            // o golpe do sapo joga o Lookout3D longe; ele cai de costas
            on(t0, r -> sfx(r, r.lookout, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2.0F, 0.6F));
            down(t0 + 2, t0 + 22 + 30);
            for (int i = 1; i <= 22; i++) {
                double k = i / 22D;
                double ff = Math.min(f0 + 0.6D * k, l0 - 1.2D);
                put(ff, fl0 * (1D - smooth(k)), l0 + 7.5D * easeOut(k), Math.max(0D, 3.4D * Math.sin(Math.PI * k) + ll0 * (1D - k)),
                        i < 12 ? FroggydudeEntity.DUEL_POUNCE : FroggydudeEntity.DUEL_READY);
            }
            int land = now();
            impact(land);
            on(land, r -> landThud(r, false));
            cue(land, SHOT_DOWN_LOOKOUT);
            hold(14, FroggydudeEntity.DUEL_READY);
            // o sapo encara e ruge em close enquanto ele está no chão
            int r0 = now();
            cue(r0, SHOT_CLOSE_FROGGY);
            on(r0 + 3, r -> r.froggy.vocalize(ModSounds.SCREAM.get(), 2.0F));
            hold(28, FroggydudeEntity.DUEL_ROAR);
            // ele levanta (o fim do "deitado") e ri, de raiva
            cue(now(), SHOT_CLOSE_LOOKOUT);
            on(now() + 4, r -> lookoutMove(r, "laugh"));
            hold(22, FroggydudeEntity.DUEL_READY);
        }

        /**
         * B. A língua (a referência, 25-26 s): de longe, o sapo ergue os braços e a língua vem na câmera (por cima do
         * ombro do Lookout3D), agarra ele, puxa pro alto e arremessa longe; ele cai de costas. O sapo encara em close.
         */
        void beatTongue() {
            approach(7.5D, 14, 0);
            cue(now() - 14, SHOT_SIDE);
            int t0 = now();
            cue(t0, SHOT_OTS_LOOKOUT);
            double f0 = cf, l0 = cl;
            on(t0, r -> r.froggy.vocalize(ModSounds.HUNT.get(), 1.6F));
            hold(6, FroggydudeEntity.DUEL_WHIP);
            int hit = now();
            impact(hit);
            on(hit, r -> {
                sfx(r, r.froggy, ModSounds.TONGUE.get(), 2.0F, 1.0F);
                hitLookout(r, 0.3F);
            });
            // agarrado na língua: puxado pro alto, na direção do sapo
            for (int i = 1; i <= 12; i++) {
                double k = smooth(i / 12D);
                double l = l0 - 1.6D * k;
                float len = (float) Math.max(1.2D, l - f0 - 0.5D);
                on(hit + i - 1, r -> r.froggy.setTongueLength(len));
                put(f0, 0D, l, 2.8D * k, FroggydudeEntity.DUEL_WHIP);
            }
            // e arremessado longe, de costas
            int thr = now();
            cue(thr, SHOT_WIDE);
            on(thr, r -> {
                r.froggy.setTongueLength(0F);
                whoosh(r, r.lookout);
            });
            double lA = cl, llA = cll;
            for (int i = 1; i <= 24; i++) {
                double k = i / 24D;
                put(f0, 0D, lA + 9.0D * easeOut(k), Math.max(0D, llA * (1D - k) + 3.6D * Math.sin(Math.PI * k)),
                        i < 4 ? FroggydudeEntity.DUEL_WHIP : FroggydudeEntity.DUEL_READY);
            }
            int land = now();
            down(thr + 2, land + 44);
            impact(land);
            on(land, r -> landThud(r, false));
            // o sapo encarando em close (a referência, 27-29 s), em pé, e ele levantando, rente ao chão
            cue(land + 4, SHOT_CLOSE_FROGGY);
            hold(24, FroggydudeEntity.DUEL_STAND);
            cue(now(), SHOT_DOWN_LOOKOUT);
            hold(26, FroggydudeEntity.DUEL_READY);
        }

        /**
         * C. A investida e o choque no ar (a referência, 31-38 s): o sapo dispara de quatro passando rente à câmera; os
         * dois saltam e se chocam no ar. Quem vence agarra o outro lá em cima e esmaga no chão.
         */
        void beatAirClash(boolean fw) {
            int t0 = now();
            cue(t0, SHOT_CHARGE);
            double f0 = cf, l0 = cl;
            double stop = l0 - 3.6D;
            int run = (int) Mth.clamp(Math.round((stop - f0) / GALLOP), 10, 40);
            for (int i = 1; i <= run; i++) {
                put(Mth.lerp(i / (double) run, f0, stop), 0D, l0, 0D, FroggydudeEntity.DUEL_RUN);
                if (i % 6 == 1) on(t0 + i, r -> r.froggy.playSound(ModSounds.GALLOP.get(), 1.4F, 1.0F));
            }
            on(t0 + run - 8, r -> r.froggy.vocalize(ModSounds.FRENZY_RUN.get(), 1.8F));
            int j0 = now();
            cue(j0 - 3, SHOT_AIR);
            on(j0, r -> {
                r.froggy.playSound(ModSounds.LEAP.get(), 2.0F, 1.0F);
                lookoutMove(r, "jump");
            });
            double fA = cf, lA = cl, mid = (fA + lA) / 2D;
            for (int i = 1; i <= 10; i++) {
                double k = i / 10D;
                double up = Math.sin(Math.PI * 0.5D * k);
                put(Mth.lerp(k, fA, mid - 0.5D), 3.2D * up, Mth.lerp(k, lA, mid + 0.5D), 2.8D * up, FroggydudeEntity.DUEL_POUNCE);
            }
            int clash = now();
            impact(clash);
            on(clash, r -> {
                sfx(r, r.froggy, SoundEvents.ANVIL_LAND, 1.2F, 0.55F);
                r.level.sendParticles(ParticleTypes.CRIT, r.froggy.getX(), r.froggy.getY() + 1.6D, r.froggy.getZ(), 20,
                        0.6D, 0.6D, 0.6D, 0.5D);
            });
            hold(4, fw ? FroggydudeEntity.DUEL_SMASH : FroggydudeEntity.DUEL_FLUNG);
            double fC = cf, flC = cfl, lC = cl, llC = cll;
            if (fw) {
                // o sapo agarra ele no ar e esmaga no chão (LM: "o froggydude esmaga no ar o lookout3d")
                for (int i = 1; i <= 6; i++) {
                    double k = i / 6D;
                    put(fC + 0.2D * k, Math.max(0.6D, flC * (1D - k * k)), lC + 0.3D * k, llC * (1D - k * k), FroggydudeEntity.DUEL_SMASH);
                }
                int slam = now();
                impact(slam);
                cue(slam, SHOT_LOW);
                down(clash + 2, Integer.MAX_VALUE / 4); // fica no chão até o fim
                on(slam, r -> {
                    groundHit(r, r.lookout.position());
                    sfx(r, r.lookout, ModSounds.SMASH.get(), 2.2F, 0.7F);
                    hitLookout(r, 0.8F);
                    landThud(r, false);
                });
                for (int i = 1; i <= 8; i++) put(cf, 0.6D * (1D - i / 8D), cl, 0D, FroggydudeEntity.DUEL_SMASH);
                hold(6, FroggydudeEntity.DUEL_READY);
                return;
            }
            // o Lookout3D agarra o sapo no ar e esmaga ele no chão
            on(clash, r -> lookoutMove(r, "grab"));
            for (int i = 1; i <= 6; i++) {
                double k = i / 6D;
                put(fC - 0.3D * k, flC * (1D - k * k), lC, llC * (1D - k * k), FroggydudeEntity.DUEL_FLUNG);
            }
            int slam = now();
            on(slam - 2, r -> lookoutMove(r, "slam"));
            impact(slam);
            cue(slam, SHOT_LOW);
            on(slam, r -> {
                groundHit(r, r.froggy.position());
                sfx(r, r.froggy, SoundEvents.IRON_GOLEM_ATTACK, 2.0F, 0.6F);
                hitFroggy(r, 0.8F);
                landThud(r, true);
            });
            hold(14, FroggydudeEntity.DUEL_LIE);
        }

        /**
         * D (o sapo vence). Ele está no chão; o sapo salta pro céu e cai esmagando (a câmera do chão olhando pra cima),
         * marreta 5 vezes em cima dele e uiva.
         */
        void froggyFinale() {
            int t0 = now();
            double fA = cf, lA = cl;
            cue(t0, SHOT_SIDE);
            on(t0, r -> {
                r.froggy.playSound(ModSounds.LEAP.get(), 2.0F, 0.8F);
                sfx(r, r.froggy, ModSounds.SKY_DROP_YELL.get(), 2.2F, 1.0F);
            });
            for (int i = 1; i <= 12; i++) {
                double k = i / 12D;
                put(Mth.lerp(k, fA, lA - 0.5D), 15.0D * easeOut(k), lA, 0D, FroggydudeEntity.DUEL_HIGH);
            }
            hold(6, FroggydudeEntity.DUEL_HIGH);
            int fall = now();
            cue(fall - 4, SHOT_SKY_UP);
            for (int i = 1; i <= 10; i++) {
                double k = i / 10D;
                put(lA - 0.5D, 15.0D * (1D - k * k), lA, 0D, FroggydudeEntity.DUEL_POUNCE);
            }
            int crash = now();
            ko = crash;
            impact(crash);
            cue(crash, SHOT_LOW);
            on(crash, r -> {
                groundHit(r, r.lookout.position());
                r.level.sendParticles(ParticleTypes.EXPLOSION, r.lookout.getX(), r.lookout.getY() + 0.3D,
                        r.lookout.getZ(), 3, 0.8D, 0.2D, 0.8D, 0D);
                sfx(r, r.lookout, ModSounds.SKY_LAND.get(), 2.4F, 1.0F);
                hitLookout(r, 1.0F);
            });
            hold(6, FroggydudeEntity.DUEL_PIN);
            int p0 = now();
            cue(p0, SHOT_PIN);
            hold(50, FroggydudeEntity.DUEL_SMASH);
            for (int k = 0; k < 5; k++) {
                int hitAt = p0 + 5 + k * 10;
                impact(hitAt);
                on(hitAt, r -> {
                    sfx(r, r.lookout, ModSounds.SMASH.get(), 1.8F, 0.9F + 0.05F * r.level.getRandom().nextFloat());
                    hitLookout(r, 0.3F);
                });
            }
            on(p0 + 8, r -> r.froggy.vocalize(ModSounds.SMASH_CHANT.get(), 1.8F));
            double fB = cf, lB = cl;
            for (int i = 1; i <= 10; i++) {
                double k = i / 10D;
                put(Mth.lerp(smooth(k), fB, lB - 2.4D), 0.8D * Math.sin(Math.PI * k), lB, 0D, FroggydudeEntity.DUEL_READY);
            }
            int h0 = now();
            cue(h0, SHOT_HERO);
            on(h0, r -> r.level.playSound(null, r.froggy.getX(), r.froggy.getY(), r.froggy.getZ(), ModSounds.INTRO_HOWL.get(),
                    SoundSource.HOSTILE, 2.2F, 1.0F));
            hold(56, FroggydudeEntity.DUEL_ROAR);
        }

        /**
         * D (o Lookout3D vence). O sapo no chão; ele monta em cima e soca (os closes borrados da referência, 40-45 s), o
         * golpe final no chão e ri.
         */
        void lookoutFinale() {
            int t0 = now();
            double fA = cf, lA = cl;
            on(t0, r -> lookoutMove(r, "pin"));
            for (int i = 1; i <= 8; i++) {
                double k = smooth(i / 8D);
                put(fA, 0D, Mth.lerp(k, lA, fA + 0.6D), 0.5D * Math.sin(Math.PI * i / 8D), FroggydudeEntity.DUEL_LIE);
            }
            int p0 = now();
            cue(p0, SHOT_PIN);
            on(p0 + 2, r -> lookoutMove(r, "barrage"));
            for (int k = 0; k < 6; k++) {
                int hitAt = p0 + 5 + k * 6;
                impact(hitAt);
                on(hitAt, r -> {
                    sfx(r, r.froggy, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.8F, 0.6F + 0.1F * r.level.getRandom().nextFloat());
                    hitFroggy(r, 0.3F);
                });
            }
            cue(p0 + 20, SHOT_DOWN_FROGGY);
            hold(44, FroggydudeEntity.DUEL_LIE);
            int s0 = now();
            cue(s0, SHOT_LOW);
            on(s0, r -> lookoutMove(r, "slam"));
            int hit = s0 + 8;
            ko = hit;
            impact(hit);
            on(hit, r -> {
                groundHit(r, r.froggy.position());
                sfx(r, r.froggy, SoundEvents.IRON_GOLEM_ATTACK, 2.2F, 0.5F);
                hitFroggy(r, 1.0F);
            });
            hold(20, FroggydudeEntity.DUEL_LIE);
            int h0 = now();
            cue(h0, SHOT_HERO);
            on(h0, r -> {
                lookoutMove(r, "laugh");
                sfx(r, r.lookout, SoundEvents.WARDEN_ROAR, 1.2F, 1.4F);
            });
            hold(54, FroggydudeEntity.DUEL_LIE);
        }

        private static Move pick(net.minecraft.util.RandomSource rnd, boolean froggy, @Nullable Move last, boolean fin) {
            Move[] options = froggy ? new Move[] {Move.BITE, Move.POUNCE, Move.WHIP}
                    : new Move[] {Move.PUNCH, Move.SLAM, Move.JUMP, Move.GRAB};
            Move mv;
            do {
                mv = options[rnd.nextInt(options.length)];
            } while (mv == last);
            return mv;
        }

        void play(Move mv, boolean hit, boolean finisher) {
            switch (mv) {
                case BITE -> bite(hit);
                case POUNCE -> pounce(hit, finisher);
                case WHIP -> whip(hit);
                default -> lookoutHit(mv, hit, finisher);
            }
        }
    }

    // ---- efeitos da luta

    private static void sfx(Run r, Entity e, SoundEvent s, float vol, float pitch) {
        r.level.playSound(null, e.getX(), e.getY(), e.getZ(), s, SoundSource.HOSTILE, vol, pitch);
    }

    private static void step(Run r, boolean run) {
        if (!r.lookoutGone) at(r.level, r.lookout, SoundEvents.WARDEN_STEP, run ? 1.4F : 1.0F, 0.8F);
    }

    /** O sapo acertou o Lookout3D: o piscar de dano, faíscas, sangue (pelo nível de gore de cada um) e o baque. */
    private static void hitLookout(Run r, float power) {
        if (r.lookoutGone) return;
        ServerLevel lv = r.level;
        lv.broadcastDamageEvent(r.lookout, lv.damageSources().mobAttack(r.froggy));
        Vec3 c = r.lookout.position().add(0, r.lookout.getBbHeight() * 0.6D, 0).subtract(r.u.scale(0.3D));
        lv.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 18, 0.35D, 0.35D, 0.35D, 0.4D);
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 2.0F, 0.7F);
        com.froggydude.entity.BloodFx.hit(r.lookout, r.froggy, c, r.u, 4F + 10F * power, com.froggydude.entity.BloodFx.RED);
    }

    /** O Lookout3D acertou o sapo. */
    private static void hitFroggy(Run r, float power) {
        ServerLevel lv = r.level;
        FroggydudeEntity f = r.froggy;
        if (!r.lookoutGone) lv.broadcastDamageEvent(f, lv.damageSources().mobAttack(r.lookout));
        Vec3 c = f.position().add(0, f.getBbHeight() * 0.6D, 0);
        lv.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 18, 0.35D, 0.35D, 0.35D, 0.4D);
        lv.sendParticles(ParticleTypes.DAMAGE_INDICATOR, c.x, c.y, c.z, 4, 0.3D, 0.3D, 0.3D, 0.1D);
        lv.playSound(null, c.x, c.y, c.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 2.0F, 0.7F);
        f.vocalize(ModSounds.PAIN.get(), 1.8F);
        com.froggydude.entity.BloodFx.hit(f, r.lookout, c, r.u.reverse(), 4F + 10F * power, com.froggydude.entity.BloodFx.RED);
    }

    /** Um golpe que passou raspando. */
    private static void whoosh(Run r, Entity near) {
        Vec3 c = near.position().add(0, 1.0D, 0);
        // (v0.7.105, LM 13/12: "O froggydude não possui espada") era o corte de espada do Minecraft: agora um deslocamento
        // de ar (poeira e o bater de asa grave)
        r.level.sendParticles(ParticleTypes.POOF, c.x, c.y, c.z, 6, 0.3D, 0.3D, 0.3D, 0.05D);
        r.level.playSound(null, c.x, c.y, c.z, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.0F, 1.5F);
    }

    /** A pancada no chão: estouro, terra subindo. */
    private static void groundHit(Run r, Vec3 at) {
        double gy = r.froggyY;
        r.level.sendParticles(ParticleTypes.EXPLOSION, at.x, gy + 0.2D, at.z, 1, 0D, 0D, 0D, 0D);
        r.level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, gy + 0.1D, at.z, 4, 0.6D, 0.05D, 0.6D, 0.01D);
        r.level.playSound(null, at.x, gy, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.8F, 1.4F);
    }
}
