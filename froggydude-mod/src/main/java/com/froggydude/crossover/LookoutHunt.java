/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover;

import com.froggydude.crossover.speedrun.LookoutRunner;
import com.froggydude.entity.FroggyState;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import com.froggydude.world.FroggyWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * (LM 21/12: "mod froggydude perseguindo ele, pra testar se fica legal de assistir ou se fica bem ruim") PROTÓTIPO da caçada:
 * o FroggyDude caça o Lookout3D enquanto ele zera o jogo ({@link LookoutRunner}), em ondas (escolha do LM): calmaria, o
 * sapo aparece escondido perto, persegue, os dois se pegam com os golpes já aprovados ({@link LookoutHeld}), um cai e
 * levanta, o sapo uiva e some; depois de um tempo, de novo. O Lookout3D corre quando vê ou ouve ele
 * ({@code LookoutRunner.hunted}). Liga com /froggydude lookout cacada (uma caçada por vez; fica guardada nele).
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LookoutHunt {

    private enum Phase { CALM, CHASE, HIT, GETUP, DOWN, LEAVE }

    /**
     * De quanto em quanto tempo o sapo aparece (LM 22/12: "uns 3 minutos e 50 segundos fica bom"), uns 10 s pra mais ou pra
     * menos, contando de uma aparição até a outra; e o mínimo de sossego depois de uma briga comprida.
     */
    private static final int EVERY = 20 * 230, EVERY_VAR = 200, CALM_MIN = 1200;
    /** Perseguindo há tanto tempo sem se pegar: perdeu ele. Aí aparece de novo por outro lado (até BACKS vezes na onda). */
    private static final int CHASE_MAX = 320, BACKS = 3;
    /**
     * Quanto o golpe tira de vida (parte da vida máxima) e o mínimo que sobra: o sapo nunca mata ele, mas deixa no ponto pra
     * outro monstro terminar (LM 22/12: pode morrer pros outros, "daí aumenta a dificuldade do froggydude em relação a
     * ele"). A primeira onda tira uns 45%; cada onda bate mais forte ({@link #hard}), até uns 70% na quinta. (LM 22/12: "mais
     * luta entre eles": são mais golpes por onda, cada um mais leve; a marreta no meio da briga pesa menos que a do fim.)
     */
    private static final float BITE_DMG = 0.045F, MID_SMASH_DMG = 0.09F, SMASH_DMG = 0.22F, COUNTER_DMG = 0.08F, FLOOR = 0.2F;
    /**
     * Colados: de cada 100 golpes, em quantos o Lookout3D não foge e o próximo já emenda; e quanto tempo ele espera o sapo
     * de pé, encarando (senão corre).
     */
    private static final int STAY = 80, STAND_MAX = 80;
    /** Na calmaria ele recupera o fôlego: parte da vida máxima por segundo (uma onda inteira em uns 80 s). */
    private static final float BREATH = 0.005F;

    @Nullable
    private static MinecraftServer server;
    @Nullable
    private static UUID prey, frog;
    private static Phase phase = Phase.CALM;
    private static int t, rest, move, wave, backs;
    /** Quando a onda de agora começou (ticks do servidor). */
    private static int waveAt;
    /** O roteiro da onda: quem bate em cada contato (S = sapo, L = Lookout3D); o último é o que decide. */
    private static String script = "";
    private static int step;
    /** O último golpe de cada um (não repete o mesmo duas vezes seguidas); o Lookout3D encarando até quando (tick da fase). */
    private static int lastPrey, lastFrog;
    private static boolean stand;
    /**
     * Escolhido uma vez por golpe (a cada tick, a chance pequena virava quase certa enquanto o sapo chegava): o do sapo é a
     * marreta no meio da briga; o do Lookout3D é colado (espera ele chegar), e não o salto de longe.
     */
    private static boolean midSmash, close;
    /** Colados num lugar sem espaço pra golpe nenhum (o poço de 1 bloco): há quantos ticks; o sapo sai e volta depois. */
    private static int cramped;
    private static boolean again;

    private static void nextBlow() {
        midSmash = lastFrog != LookoutHeld.MARRETA && RNG.nextInt(100) < 30;
        close = RNG.nextInt(100) < 55;
    }
    private static final RandomSource RNG = RandomSource.create();

    private LookoutHunt() {
    }

    /** Começa a caçada (a primeira onda depois de firstWave ticks). */
    public static void start(Mob lookout, int firstWave) {
        server = lookout.getServer();
        prey = lookout.getUUID();
        frog = null;
        TRAIL.clear();
        phase = Phase.CALM;
        t = 0;
        rest = firstWave;
        wave = 0;
        stand = false;
        lookout.getPersistentData().putBoolean(SAVE_KEY, true); // o mundo fechou e abriu: ela continua (onJoin)
    }

    private static final String SAVE_KEY = "FroggyHunted";

    /** Tem uma caçada ligada. */
    public static boolean on() {
        return prey != null;
    }

    /** O mundo abriu de novo com a caçada ligada nele: continua, com a próxima onda no tempo dela. */
    @SubscribeEvent
    public static void onJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || prey != null || !(event.getEntity() instanceof Mob m)) return;
        if (m.getPersistentData().getBoolean(SAVE_KEY) && Lookout3DCompat.candidates().contains(m.getType())) start(m, EVERY);
    }

    public static void stop() {
        FroggydudeEntity f = froggy();
        if (f != null) {
            LookoutHeld.stop(f);
            f.discard();
        }
        Mob l = lookout();
        if (l != null) {
            l.setNoAi(false);
            l.getPersistentData().remove(SAVE_KEY);
            LookoutRunner r = LookoutRunner.of(l);
            if (r != null) r.hunted(null);
        }
        prey = frog = null;
    }

    /** Morreu (pra outro monstro): acabou a caçada. */
    @SubscribeEvent
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (!isPrey(event.getEntity())) return;
        FroggydudeEntity f = froggy();
        if (f != null) ((ServerLevel) f.level()).sendParticles(ParticleTypes.LARGE_SMOKE, f.getX(), f.getY() + 1D, f.getZ(), 30, 0.4D, 0.8D, 0.4D, 0.02D);
        stop();
    }

    /** O mundo fechou: a caçada não passa pro próximo. */
    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        prey = frog = null;
        server = null;
        TRAIL.clear();
    }

    /** É o Lookout3D da caçada (o sapo não trata ele como comida: no 1º teste ele prendeu e comeu vivo em 3 s). */
    public static boolean isPrey(@Nullable net.minecraft.world.entity.Entity e) {
        return prey != null && e != null && prey.equals(e.getUUID());
    }

    /** Esse sapo está no meio de uma onda da caçada ao Lookout3D. */
    public static boolean hunts(FroggydudeEntity f) {
        return frog != null && frog.equals(f.getUUID());
    }

    /** Rede de segurança: nada do sapo mata o Lookout3D na caçada (ele cai e levanta). */
    @SubscribeEvent
    public static void onDamage(net.minecraftforge.event.entity.living.LivingDamageEvent event) {
        if (!isPrey(event.getEntity()) || !(event.getSource().getEntity() instanceof FroggydudeEntity)) return;
        net.minecraft.world.entity.LivingEntity l = event.getEntity();
        event.setAmount(Math.min(event.getAmount(), Math.max(0F, l.getHealth() - l.getMaxHealth() * FLOOR)));
    }

    /** O sapo da caçada (a câmera do teste enquadra os dois). null = calmaria. */
    @Nullable
    public static FroggydudeEntity froggy() {
        return frog != null && find(frog) instanceof FroggydudeEntity f && f.isAlive() ? f : null;
    }

    @Nullable
    private static Mob lookout() {
        return prey != null && find(prey) instanceof Mob m && m.isAlive() ? m : null;
    }

    @Nullable
    private static net.minecraft.world.entity.Entity find(UUID id) {
        if (server == null) return null;
        for (ServerLevel lv : server.getAllLevels()) {
            net.minecraft.world.entity.Entity e = lv.getEntity(id);
            if (e != null && !e.isRemoved()) return e;
        }
        return null;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || prey == null) return;
        Mob l = lookout();
        if (l == null) return; // no meio do portal (a cópia do outro lado chega no tick seguinte)
        t++;
        if (event.getServer().getTickCount() % 20 == 0 && l.onGround()
                && (TRAIL.isEmpty() || TRAIL.peekFirst().distManhattan(l.blockPosition()) > 1)) {
            if (!TRAIL.isEmpty() && TRAIL.peekFirst().distManhattan(l.blockPosition()) > 40) TRAIL.clear(); // atravessou um portal
            TRAIL.addFirst(l.blockPosition());
            if (TRAIL.size() > 60) TRAIL.removeLast();
        }
        FroggydudeEntity f = froggy();
        if (phase != Phase.CALM && (f == null || f.level() != l.level())) { // ele atravessou o portal: o sapo ficou pra trás
            if (f != null) f.discard();
            l.setNoAi(false);
            calm(l);
            return;
        }
        switch (phase) {
            case CALM -> {
                if (t % 20 == 0 && backs == 0 && l.getHealth() < l.getMaxHealth()) l.heal(l.getMaxHealth() * BREATH);
                if (t >= rest && t % 20 == 0) appear((ServerLevel) l.level(), l, backs > 0);
            }
            case CHASE -> chase((ServerLevel) l.level(), l, f);
            case HIT -> hit(l, f);
            case GETUP -> { // o sapo levanta do golpe que levou (ou dá uma respirada); o Lookout3D já está correndo, ou encarando
                if (t >= 12) { // (era 24, depois 14: LM 22/12, "mais frenético", "mais luta")
                    f.setFroggyState(FroggyState.IDLE);
                    if (step >= script.length()) leave(l, f); // apanhou no último: vai embora (volta na próxima)
                    else to(Phase.CHASE);
                }
            }
            case DOWN -> { // a marreta que vence: olha ele caído um instante e vai embora (LM 22/12: "depois que usa o martelo nem deveria ficar uivando")
                if (t >= 14) {
                    LookoutHeld.stop(f);
                    l.setNoAi(false);
                    f.setFroggyState(FroggyState.IDLE);
                    leave(l, f);
                }
            }
            case LEAVE -> {
                f.setTarget(null);
                if (t % 20 == 1) {
                    Vec3 away = f.position().subtract(l.position()).multiply(1D, 0D, 1D);
                    away = away.lengthSqr() < 1E-3D ? new Vec3(1D, 0D, 0D) : away.normalize();
                    Vec3 to = f.position().add(away.scale(14D));
                    f.getNavigation().moveTo(to.x, to.y, to.z, 1.6D);
                }
                boolean hidden = !l.hasLineOfSight(f);
                if (t > 40 && hidden || t > 160) {
                    if (!hidden) ((ServerLevel) f.level()).sendParticles(ParticleTypes.LARGE_SMOKE, f.getX(), f.getY() + 1D, f.getZ(), 30, 0.4D, 0.8D, 0.4D, 0.02D);
                    f.discard();
                    if (again) { // a mesma onda continua, quando ele sair do buraco
                        again = false;
                        frog = null;
                        cramped = 0;
                        rest = 100;
                        backs = Math.max(1, backs);
                        to(Phase.CALM);
                    } else {
                        calm(l);
                    }
                }
            }
        }
    }

    /** O quanto o sapo já esquentou: 0 na primeira onda, 1 da quinta em diante (bate mais forte e ganha mais). */
    private static float hard() {
        return Mth.clamp((wave - 1) * 0.25F, 0F, 1F);
    }

    /**
     * Quem dá cada golpe da onda: 8 a 10 (11 quando ele esquentou), nunca três seguidos do mesmo lado; o último decide a onda,
     * e o sapo leva de 60% (no começo) a 85% delas. (Eram 5 a 7: LM 22/12, "só falta mais ação mesmo, tipo mais luta entre
     * eles".)
     */
    private static String fight() {
        int n = 8 + RNG.nextInt(3) + (RNG.nextFloat() < hard() ? 1 : 0);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            char c = RNG.nextFloat() < (i == n - 1 ? 0.6F + 0.25F * hard() : 0.5F + 0.15F * hard()) ? 'S' : 'L';
            if (i >= 2 && sb.charAt(i - 1) == c && sb.charAt(i - 2) == c) {
                if (i == n - 1) sb.setCharAt(i - 1, c == 'S' ? 'L' : 'S');
                else c = c == 'S' ? 'L' : 'S';
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static void to(Phase p) {
        phase = p;
        t = 0;
    }

    private static void calm(Mob l) {
        frog = null;
        stand = again = false;
        cramped = 0;
        backs = 0;
        int since = server == null ? 0 : server.getTickCount() - waveAt;
        rest = Math.max(CALM_MIN, EVERY - EVERY_VAR + RNG.nextInt(2 * EVERY_VAR + 1) - since);
        LookoutRunner r = LookoutRunner.of(l);
        if (r != null) r.hunted(null);
        to(Phase.CALM);
    }

    private static void leave(Mob l, FroggydudeEntity f) {
        LookoutRunner r = LookoutRunner.of(l);
        if (r != null) r.hunted(null);
        f.setTarget(null);
        to(Phase.LEAVE);
    }

    // ------------------------------------------------------------------ aparecer

    /** Por onde o Lookout3D passou (um ponto por segundo, os últimos 60): o túnel que ele cavou liga nele com certeza. */
    private static final java.util.ArrayDeque<BlockPos> TRAIL = new java.util.ArrayDeque<>();

    /**
     * O sapo surge a 20-32 blocos, no mesmo andar, onde o Lookout3D não está vendo (atrás de algo ou nas costas dele) e de
     * onde dá pra chegar nele andando: na caverna ele surgia num buraco fechado e a onda se perdia (22/12). Sem lugar assim,
     * vem por onde o Lookout3D passou: o túnel atrás dele.
     */
    private static void appear(ServerLevel lv, Mob l, boolean again) {
        if (l.isInWater() || l.isInLava() || l.isNoAi() || lv.getBlockState(l.blockPosition()).is(Blocks.NETHER_PORTAL)) return;
        if (t < rest + 1200 && !room(lv, l)) return; // enfiado num túnel: espera ele sair pro aberto (até 1 min)
        java.util.List<BlockPos> spots = new java.util.ArrayList<>();
        for (int k = 0; k < 24; k++) {
            double ang = RNG.nextDouble() * Math.PI * 2D, d = 20D + RNG.nextDouble() * 12D;
            BlockPos g = ground(lv, Mth.floor(l.getX() + Math.cos(ang) * d), l.getBlockY(), Mth.floor(l.getZ() + Math.sin(ang) * d));
            if (g != null) spots.add(g);
        }
        int far = spots.size(), paths = 0;
        for (BlockPos q : TRAIL) { // do mais novo pro mais velho
            double d = Math.sqrt(q.distSqr(l.blockPosition()));
            if (d >= 10D && d <= 32D && floor(lv, q)) spots.add(q);
        }
        for (int k = 0; k < spots.size(); k++) {
            BlockPos spot = spots.get(k);
            double d = Math.sqrt(spot.distSqr(l.blockPosition()));
            Vec3 at = Vec3.atBottomCenterOf(spot);
            Vec3 look = Vec3.directionFromRotation(0F, l.getYHeadRot());
            boolean behind = look.dot(at.subtract(l.position()).multiply(1D, 0D, 1D).normalize()) < 0D;
            boolean clear = lv.clip(new ClipContext(l.getEyePosition(), at.add(0D, 1.5D, 0D), ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE, l)).getType() == HitResult.Type.MISS;
            if (clear && !behind) continue;
            if (k < far && ++paths > 8) continue; // a conta do caminho custa: no máximo 8 lugares por tentativa
            FroggydudeEntity f = ModEntityTypes.FROGGYDUDE.get().create(lv);
            if (f == null) return;
            f.moveTo(at.x, at.y, at.z, 0F, 0F);
            f.setOnGround(true); // (o jogo só pensa caminho de quem está no chão)
            if (k < far) {
                var way = f.getNavigation().createPath(l, 1);
                if (way == null || !way.canReach()) continue;
            }
            f.finalizeSpawn(lv, lv.getCurrentDifficultyAt(spot), MobSpawnType.COMMAND, null, null);
            f.faceDirection(l.getX() - at.x, l.getZ() - at.z);
            f.setPersistenceRequired();
            FroggyWorldData data = FroggyWorldData.get(lv.getServer());
            boolean intro = data.introDone;
            data.introDone = true; // sem a cutscene de entrada (é pro jogador): aqui ele já surge caçando
            boolean in = lv.addFreshEntity(f);
            data.introDone = intro;
            data.setDirty();
            if (!in) return;
            frog = f.getUUID();
            if (!again) {
                wave++;
                step = backs = 0;
                waveAt = lv.getServer().getTickCount();
                // (LM 21/12: "eles brigam de verdade?") uma briga, não um tapa: 8 a 10 trocas de golpe (22/12: com uma onda a
                // cada 3 min e 50 s, a briga é mais comprida), os dois batendo e apanhando; quem dá o último vence a onda
                script = fight();
                lastPrey = lastFrog = 0;
                nextBlow();
            }
            f.setTarget(l);
            LookoutRunner r = LookoutRunner.of(l);
            if (r != null) r.hunted(f);
            to(Phase.CHASE);
            log("onda " + wave + " (" + script + (again ? ", contato " + (step + 1) : "") + "): o sapo surgiu a " + Math.round(d) + " blocos em " + spot.toShortString());
            return;
        }
    }

    /** Um chão firme com 3 de altura livre, até 8 pra cima ou pra baixo da altura dada. */
    @Nullable
    private static BlockPos ground(ServerLevel lv, int x, int y0, int z) {
        if (!lv.isLoaded(new BlockPos(x, y0, z))) return null;
        for (int dy = 0; dy <= 8; dy++) {
            for (int sign : new int[] {1, -1}) {
                BlockPos p = new BlockPos(x, y0 + dy * sign, z);
                if (floor(lv, p) && lv.getBlockState(p.above(2)).getCollisionShape(lv, p.above(2)).isEmpty()) return p;
            }
        }
        return null;
    }

    private static boolean floor(ServerLevel lv, BlockPos p) {
        return lv.getBlockState(p.below()).isFaceSturdy(lv, p.below(), Direction.UP) && lv.getFluidState(p).isEmpty()
                && lv.getBlockState(p).getCollisionShape(lv, p).isEmpty() && lv.getBlockState(p.above()).getCollisionShape(lv, p.above()).isEmpty();
    }

    // ------------------------------------------------------------------ perseguir e se pegar

    private static void chase(ServerLevel lv, Mob l, FroggydudeEntity f) {
        if (f.getTarget() != l) f.setTarget(l);
        // quanto mais dura a corrida, mais ele acelera: depois de 2,5 s, até 80% a mais aos 8 s (na prévia ele levou 45 s pra
        // chegar: LM 22/12, "momentos sem briga")
        if (t % 10 == 0) speed(f, Mth.clamp((t - 50) / 110F, 0F, 1F) * 0.8F);
        if (LookoutRunner.verbose && t % 40 == 0) {
            StringBuilder g = new StringBuilder();
            f.goalSelector.getRunningGoals().forEach(w -> g.append(w.getGoal().getClass().getSimpleName()).append(' '));
            log("perseguindo t=" + t + " a " + Math.round(f.distanceTo(l)) + " em " + f.blockPosition().toShortString() + " estado=" + f.getFroggyState()
                    + " ve=" + f.hasLineOfSight(l) + " nav=" + !f.getNavigation().isDone() + " chao=" + f.onGround() + " semIA=" + f.isNoAi() + " stand=" + stand + " | " + g);
        }
        f.setAttackCooldown(20); // os golpes dele de sempre (prender e comer vivo) não: os da caçada vêm daqui
        // perdeu ele de vista: some e surge por outro lado, com a briga de onde parou (toda onda tem um vencedor: na prévia
        // uma acabou com os dois se perdendo). Só fora da vista do Lookout3D; e depois de BACKS vezes, desiste mesmo
        if (t > CHASE_MAX && (!l.hasLineOfSight(f) || t > CHASE_MAX * 2)) {
            LookoutRunner r = LookoutRunner.of(l);
            if (r != null) r.hunted(null);
            f.discard();
            if (++backs > BACKS) {
                log("não pegou: desistiu da onda " + wave);
                calm(l);
            } else {
                log("perdeu ele de vista: vai surgir por outro lado");
                frog = null;
                rest = 40;
                to(Phase.CALM);
            }
            return;
        }
        if (stand) { // colado: ele não foge, espera o sapo de pé, olhando pra ele
            if (t > STAND_MAX) {
                stand = false;
                l.setNoAi(false);
            } else {
                hold(l, f);
            }
        }
        if (l.isNoAi() && !stand || t < (stand ? 3 : 10)) return;
        double dy = Math.abs(f.getY() - l.getY()), d = f.distanceTo(l);
        if (dy > 1.1D || d > 6.5D || !f.hasLineOfSight(l) || !l.onGround() || !f.onGround() || l.isInWater() || l.isInLava()) {
            if (d < 3D && t % 2 == 0 && !room(lv, l) && ++cramped > 60) {
                log("sem espaço pra briga: volta daqui a pouco");
                again = true;
                leave(l, f);
            }
            return;
        }
        if (!strike(lv, l, f, d, false) && d < 3D && !room(lv, l)) {
            // no poço que ele cava não cabe golpe: ficavam os dois 30 s ali, um em cima do outro. O sapo larga e volta quando ele
            // estiver num lugar aberto, com a briga de onde parou
            if (++cramped > 40) {
                log("sem espaço pra briga: volta daqui a pouco");
                again = true;
                leave(l, f);
            }
        }
    }

    /** Tem espaço pra briga em volta dele: uma reta de 4 blocos de chão livre pra algum lado. */
    private static boolean room(ServerLevel lv, Mob l) {
        BlockPos c = l.blockPosition();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int n = 0;
            for (int k = -2; k <= 4; k++) if (floor(lv, c.relative(d, k))) n++;
                else if (k > 0) break;
                else n = 0;
            if (n >= 5) return true;
        }
        return false;
    }

    /**
     * O próximo golpe do roteiro, se der daqui. answer = o troco: o Lookout3D acabou de ser mordido e revida na hora, colado
     * (LM 22/12: "momentos sem briga ou tensão ou preparo": metade das corridas entre um golpe e outro era só isso).
     */
    private static boolean strike(ServerLevel lv, Mob l, FroggydudeEntity f, double d, boolean answer) {
        boolean last = step == script.length() - 1, frogTurn = script.charAt(step) == 'S';
        int mv;
        if (frogTurn) {
            // a marreta: a do fim e, de vez em quando, uma no meio da briga (ele cai e levanta); sai de uns 4 blocos (o bote);
            // a mordida, colado
            // correndo atrás dele a 3 blocos sem alcançar pra morder: dá o bote da marreta
            boolean smash = last || midSmash || !stand && t > 60 && d > 2.6D && lastFrog != LookoutHeld.MARRETA;
            if (d > (smash ? 4.8D : 2.6D)) return false;
            mv = smash ? LookoutHeld.MARRETA : LookoutHeld.MORDIDA;
        } else {
            if (close && d > 3D && t < 60) return false;
            mv = preyMove(d);
        }
        if (!arena(lv, f, l, Math.max(d, LookoutHeld.reach(mv)))) return false;
        if (!LookoutHeld.start(lv, f, l, mv, l.position())) return false;
        move = mv;
        if (frogTurn) lastFrog = mv;
        else lastPrey = mv;
        stand = false;
        cramped = 0;
        speed(f, 0F);
        log("contato " + (step + 1) + "/" + script.length() + ": " + (frogTurn ? "o sapo " : "o Lookout3D ") + mv + " a "
                + String.format(java.util.Locale.ROOT, "%.1f", d) + (answer ? " (o troco)" : ""));
        to(Phase.HIT);
        return true;
    }

    /** O golpe do Lookout3D, pela distância, sem repetir o último (os compridos, de 8 a 10 s, saem menos). */
    private static int preyMove(double d) {
        int[][] far = {{LookoutHeld.SLAM, 5}, {LookoutHeld.PIN, 2}},
                near = {{LookoutHeld.BARRAGE, 4}, {LookoutHeld.SWING, 4}, {LookoutHeld.STOMP, 1}, {LookoutHeld.POWERHOLD, 1}};
        int[][] of = d > 3D ? far : near;
        int sum = 0;
        for (int[] m : of) if (m[0] != lastPrey) sum += m[1];
        int r = RNG.nextInt(sum);
        for (int[] m : of) {
            if (m[0] == lastPrey) continue;
            r -= m[1];
            if (r < 0) return m[0];
        }
        return of[0][0];
    }

    /**
     * A marreta termina com um em cima do outro, no mesmo lugar: ele levanta a uns passos do sapo (sem direção entre os dois, o
     * próximo golpe não saía e os dois ficavam 4 s parados, um dentro do outro).
     */
    private static void apart(ServerLevel lv, Mob l, FroggydudeEntity f) {
        if (Math.sqrt(l.distanceToSqr(f)) > 0.9D) return;
        for (int k = 0; k < 8; k++) { // na frente do sapo, senão em volta
            Vec3 d = Vec3.directionFromRotation(0F, f.yBodyRot + (k % 2 == 0 ? 1F : -1F) * 45F * ((k + 1) / 2));
            Vec3 to = f.position().add(d.scale(1.6D));
            if (!floor(lv, BlockPos.containing(to.x, f.getY() + 0.1D, to.z))) continue;
            l.setPos(to.x, f.getY(), to.z);
            return;
        }
    }

    /** Parado, de frente pro sapo. */
    private static void hold(Mob l, FroggydudeEntity f) {
        l.setNoAi(true);
        l.setDeltaMovement(Vec3.ZERO);
        l.setOnGround(true); // (sem IA o corpo não confere o chão; o golpe só sai em chão reto, então ele está pisando)
        float yaw = (float) (Mth.atan2(f.getZ() - l.getZ(), f.getX() - l.getX()) * Mth.RAD_TO_DEG) - 90F;
        l.setYRot(yaw);
        l.setYBodyRot(yaw);
        l.setYHeadRot(yaw);
    }

    /** O fôlego a mais da perseguição (parte da velocidade dele; 0 = nenhum). */
    private static void speed(FroggydudeEntity f, float more) {
        var at = f.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (at == null) return;
        at.removeModifier(RUSH);
        if (more > 0F) at.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(RUSH, "caçada: fôlego", more,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    private static final UUID RUSH = UUID.fromString("5d0c0f0e-6a1b-4b6e-9a77-3c0a5e1f2d90");

    /** O chão entre os dois (e 1 pra trás de cada um) reto e livre: o golpe não acontece dentro da parede nem no barranco. */
    private static boolean arena(ServerLevel lv, FroggydudeEntity f, Mob l, double len) {
        Vec3 u = l.position().subtract(f.position()).multiply(1D, 0D, 1D);
        if (u.lengthSqr() < 1E-4D) return false;
        u = u.normalize();
        for (double k = -1D; k <= len + 1D; k += 0.5D) {
            if (!floor(lv, BlockPos.containing(f.getX() + u.x * k, f.getY() + 0.1D, f.getZ() + u.z * k))) return false;
        }
        return true;
    }

    private static void hit(Mob l, FroggydudeEntity f) {
        if (t < LookoutHeld.length(move)) return;
        boolean frogHit = LookoutHeld.froggyHits(move);
        // a marreta que vence a onda: ele fica caído um instante (DOWN), com o sapo em cima
        boolean down = move == LookoutHeld.MARRETA && step + 1 >= script.length();
        if (!down) {
            LookoutHeld.stop(f);
            l.setNoAi(false);
        }
        boolean last = step + 1 >= script.length();
        if (frogHit) {
            float dmg = l.getMaxHealth() * (move != LookoutHeld.MARRETA ? BITE_DMG : last ? SMASH_DMG : MID_SMASH_DMG) * (1F + 0.6F * hard());
            l.setHealth(Math.max(l.getMaxHealth() * FLOOR, l.getHealth() - dmg));
        } else {
            f.setHealth(Math.max(f.getMaxHealth() * 0.3F, f.getHealth() - f.getMaxHealth() * COUNTER_DMG));
        }
        step++;
        nextBlow();
        if (!last) apart((ServerLevel) l.level(), l, f);
        if (last) {
            if (!down) f.setFroggyState(FroggyState.DUEL);
            if (frogHit) log("o sapo venceu a onda " + wave + ": Lookout3D com " + Math.round(l.getHealth()) + " de vida");
            else log("o Lookout3D venceu a onda " + wave + ": ficou com " + Math.round(l.getHealth()) + " de vida");
            f.setDuelPose(frogHit ? FroggydudeEntity.DUEL_STAND : FroggydudeEntity.DUEL_GETUP);
            to(down ? Phase.DOWN : Phase.GETUP);
            return;
        }
        // emenda: ninguém foge, o próximo golpe já sai (o troco do Lookout3D na hora; o do sapo, assim que ele levanta).
        // Senão ele corre e o sapo vai atrás
        boolean stay = RNG.nextInt(100) < STAY;
        if (stay && frogHit && move == LookoutHeld.MORDIDA && script.charAt(step) == 'L'
                && strike((ServerLevel) l.level(), l, f, f.distanceTo(l), true)) return;
        stand = stay;
        f.setFroggyState(FroggyState.DUEL);
        f.setDuelPose(frogHit ? FroggydudeEntity.DUEL_STAND : FroggydudeEntity.DUEL_GETUP);
        to(Phase.GETUP);
        if (stand) hold(l, f);
    }

    private static void log(String s) {
        if (LookoutRunner.verbose) System.out.println("[HUNT] " + s);
    }
}
