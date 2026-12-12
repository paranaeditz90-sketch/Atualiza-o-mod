/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover;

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
 * (v0.7.103) /froggydude vs lookout3d: o encontro do FroggyDude com o caçador do LookOut3D (só com o mod dele).
 *
 * Cena de TESTE, ~10 s, vista só por quem digitou (roteiro do LM, 12/12): o Lookout3D vem andando de longe; o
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
    /** O primeiro golpe acerta; corte pro preto; o Lookout3D sai; o título; o FroggyDude volta ao normal; acabou. */
    public static final int IMPACT = 140, CUT = IMPACT + 18, VANISH = CUT + 8, TITLE = CUT + 6, TITLE_END = TITLE + 46,
            RESET = TITLE_END - 4, END = TITLE_END + 4;
    /** Os planos da câmera: aberto; atrás do sapo (surge); o uivo; a corrida; o golpe. */
    public static final int SHOT2 = APPEAR - 2, SHOT3 = HOWL - 2, SHOT4 = LOOKOUT_RUN, SHOT5 = IMPACT - 10;

    /** Onde fica cada um, a partir do centro da arena (C) e da direção u (do sapo pro Lookout3D). */
    private static final double FROGGY_AT = -7.0D, LOOKOUT_FROM = 18.0D, LOOKOUT_WALK_TO = 12.5D, AHEAD = 12.0D;
    /** O sapo fica escondido debaixo do chão até surgir (sobe no meio da fumaça). */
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

        Strike strike = pickStrike(level, froggy, lookout);
        run = new Run(viewer, level, froggy, lookout, level.getGameTime(), center, fwd, strike);
        run.froggyY = fy;
        run.lookoutY = ly;
        LOGGER.info("[FroggyDude] duelo com {} ({}): primeiro golpe {}", Lookout3DCompat.idOf(lookout),
                Lookout3DCompat.modId(), strike);
        place(run, 0);
        ModNetwork.sendDuel(viewer, new DuelPacket(DuelPacket.START, froggy.getId(), lookout.getId(), run.start,
                center.x, center.y, center.z, (float) fwd.x, (float) fwd.z));
        return null;
    }

    /**
     * Quem acerta o primeiro golpe muda a cada vez, mas pende pro mais forte deste mundo (DuelOdds, pela semente): 60%
     * pra quem vence aqui quando é por um fio, até 75% quando é atropelo. O golpe, entre os de cada um, é sorteado.
     */
    private static Strike pickStrike(ServerLevel level, FroggydudeEntity froggy, Mob lookout) {
        DuelOdds odds = DuelOdds.of(level, froggy, lookout);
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
        if (!r.viewer.isAlive() || r.viewer.hasDisconnected() || r.viewer.level() != r.level || !r.froggy.isAlive()
                || r.froggy.level() != r.level || (!r.lookoutGone && r.lookout.isRemoved()) || t > END + 40) {
            finish(r);
            return;
        }
        place(r, t);
        events(r, t);
        if (t == VANISH && !r.lookoutGone) {
            r.lookoutGone = true;
            r.lookout.discard();
        }
        if (t == RESET) r.froggy.setDuelPose(FroggydudeEntity.DUEL_CROUCH);
        if (t >= END) finish(r);
    }

    /** Onde cada um está no tick {@code t}, virado pra onde, e em que pose. */
    private static void place(Run r, int t) {
        Vec3 lk = r.along(lookoutU(r, t));
        double lkLift = lookoutLift(r, t);
        if (!r.lookoutGone) {
            r.lookoutY = smoothGround(r.level, lk, r.lookoutY);
            r.lookout.setPos(lk.x, r.lookoutY + lkLift, lk.z);
            r.lookout.setDeltaMovement(Vec3.ZERO);
            r.lookout.fallDistance = 0F;
        }

        FroggydudeEntity f = r.froggy;
        double fu = froggyU(r, t);
        Vec3 fp = r.along(fu);
        if (t < APPEAR) {
            // escondido debaixo de onde vai surgir
            setFrozen(f, fp.x, groundOr(r, fp) - HIDDEN_DEPTH, fp.z);
        } else {
            r.froggyY = smoothGround(r.level, fp, r.froggyY);
            setFrozen(f, fp.x, r.froggyY + froggyLift(r, t), fp.z);
        }

        // sempre de frente um pro outro (o corpo, a cabeça e os valores de antes: sem girar no cliente)
        if (!r.lookoutGone) {
            Vec3 d = fp.subtract(lk);
            face(r.lookout, d.x, d.z);
            f.faceDirection(-d.x, -d.z);
        } else {
            f.faceDirection(r.u.x, r.u.z);
        }

        byte pose = froggyPose(r, t);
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
        if (t >= CUT) return FroggydudeEntity.DUEL_CROUCH;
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
            // surge: a fumaça subindo do chão e o "entrou no jogo" (como a entrada dele)
            Vec3 p = f.position();
            double gy = r.froggyY;
            lv.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, gy + 0.6D, p.z, 40, 0.5D, 0.8D, 0.5D, 0.02D);
            lv.sendParticles(ParticleTypes.POOF, p.x, gy + 0.3D, p.z, 30, 0.6D, 0.3D, 0.6D, 0.05D);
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

    private static void at(ServerLevel lv, Entity e, SoundEvent s, float vol, float pitch) {
        lv.playSound(null, e.getX(), e.getY(), e.getZ(), s, SoundSource.HOSTILE, vol, pitch);
    }

    // ---------------------------------------------------------------- fim

    private static void finish(Run r) {
        if (run == r) run = null;
        if (!r.lookoutGone && !r.lookout.isRemoved()) r.lookout.discard();
        r.lookoutGone = true;
        if (r.froggy.isAlive() && r.froggy.getFroggyState() == FroggyState.DUEL) {
            r.froggy.setDuelPose(FroggydudeEntity.DUEL_CROUCH);
            r.froggy.setFroggyState(FroggyState.IDLE);
        }
        if (!r.viewer.hasDisconnected()) {
            ModNetwork.sendDuel(r.viewer, DuelPacket.end());
            r.viewer.sendSystemMessage(Component.translatable("froggydude.cmd.vs.started", Lookout3DCompat.modId(),
                    Component.translatable("froggydude.duel.strike." + r.strike.name().toLowerCase(java.util.Locale.ROOT))));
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
}
