/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.cutscene;

import com.froggydude.crossover.LookoutHeld;
import com.froggydude.entity.CutsceneCamera;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayDeque;

/**
 * (LM 22/12, sobre a prévia da caçada: "Tinha que ser mais frenético, como se fosse um vídeo editado sabe? [...] só para deixar
 * com cara de vídeo do froggydude mesmo") A câmera de vídeo da caçada do FroggyDude ao Lookout3D, com os planos que ele usa: o
 * rosto enchendo a tela, a vista de cada um (o outro vindo), rente ao chão, de baixo pra cima. É o estilo, não a cópia de uma
 * cena (LM: "Não a ponto de dizer: Foi roubado!").
 *
 * <p>(LM 22/12, sobre a prévia 3: "Passou do ponto o ritmo, ele corta para momentos sem briga ou tensão ou preparo") A versão
 * que cortava pelo relógio (51 cortes por minuto) mostrava mato, parede e o sapo minúsculo lá longe. Agora todo corte tem um
 * motivo ({@link Beat}): o sapo surgiu, está chegando nele, o golpe saindo, a pancada. Sem motivo não tem corte: a
 * câmera segue o Lookout3D, contínua.</p>
 *
 * <p>(v0.7.116) Liga com /froggydude lookout filmar ({@link #film}; o servidor leva o corpo do jogador junto: LookoutFilm).
 * Não mexe em nada do jogo: só escolhe de onde olhar.</p>
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HuntCamera {

    public static boolean on;
    /** Filmando esse Lookout3D (id; -1 = não). */
    private static int filmId = -1;
    @Nullable
    private static CutsceneCamera filmCam;
    @Nullable
    private static CameraType savedType;
    /** Desde quando ele não aparece no mundo do cliente (atravessando o portal). */
    private static float gone = -1F;

    private enum Shot { FROG_FACE, PREY_FACE, PREY_EYES, FROG_EYES, SIDE, GROUND, HERO_FROG, HERO_PREY, FOLLOW, GUN, GUN_BACK }

    /** Os planos da escopeta, por parte (e o de reserva, se o lugar não deixa). */
    private static final Shot[][] GUN_CUTS = {{Shot.GUN, Shot.HERO_PREY}, {Shot.GUN_BACK, Shot.SIDE}, {Shot.GUN, Shot.HERO_PREY}, {Shot.GUN_BACK, Shot.SIDE}, {Shot.GUN, Shot.PREY_FACE}};
    private static int gunPart = -1;

    /**
     * O que está acontecendo: nada pra mostrar (a câmera de sempre), o sapo acabou de surgir, a perseguição (uma tomada só,
     * sem corte, com o Lookout3D sempre no quadro), está em cima dele (tensão) e o golpe (do preparo à última pancada).
     */
    private enum Beat { QUIET, SIGHT, CHASE, CLOSE, HIT }

    /** Onde está a cabeça e pra onde o rosto aponta. */
    private record Head(Vec3 at, Vec3 face) {
    }

    private record View(Vec3 pos, Vec3 aim, float fov, float roll) {
    }

    private static final RandomSource RNG = RandomSource.create();
    private static final ArrayDeque<Shot> LAST = new ArrayDeque<>();
    @Nullable
    private static Shot shot;
    private static float cutAt, endAt, side = 1F, dutch, fov = 70F, roll, kickAt = -100F;
    private static Beat beat = Beat.QUIET;
    /** Desde quando está assim; o último golpe; a última vez que um viu o outro; até quando não achou plano nenhum. */
    private static float beatAt, moveAt = -100F, eyeAt = -100F, seeAt = -100F, noneUntil = -100F, comingAt = -100F;
    /** A tomada da perseguição: o ângulo em volta dele, a distância, a altura (sem tremer no pulo), pra onde quer ir. */
    private static float followAng, followWant, followAt, followNext, followBlocked;
    private static double followDist, followDistWant, followY;
    /** O sapo desta onda; se o surgimento dele já foi mostrado. */
    private static int who = -1;
    private static boolean shown;
    /** Quantos planos a aproximação já teve: depois de 2 sem golpe, volta pra tomada única até o golpe sair. */
    private static int closeShots;
    /** O último plano que valeu e quando (um galho que tapa por um instante não troca a câmera). */
    @Nullable
    private static View good;
    private static float goodAt;
    private static final int[] NONE = {};
    private static boolean kickHeavy, active;
    private static int serial = -1, impacts;
    /** O ponto fixo do plano parado no chão; a posição que desliza no plano de lado. */
    @Nullable
    private static Vec3 anchor, slide;
    /** A cabeça do sapo de verdade (do desenho dele: FroggydudeRenderer), relativa ao corpo. */
    @Nullable
    private static Vec3 headRel, headFace;
    private static int headId = -1;
    private static long headTick;
    private static CutsceneCamera owner;

    private HuntCamera() {
    }

    // ------------------------------------------------------------------ filmar (o comando)

    /** O servidor mandou: filma esse Lookout3D (-1 = parou). Vem de novo a cada 5 s e quando ele atravessa um portal. */
    public static void film(int id) {
        if (id < 0) {
            release(Minecraft.getInstance());
            return;
        }
        filmId = id;
        on = true;
    }

    private static void release(Minecraft mc) {
        if (filmId < 0) return;
        filmId = -1;
        on = active = false;
        calm = false;
        gone = -1F;
        giveBack(mc);
    }

    private static void giveBack(Minecraft mc) {
        if (mc.player != null && filmCam != null && mc.getCameraEntity() == filmCam) mc.setCameraEntity(mc.player);
        if (savedType != null) mc.options.setCameraType(savedType);
        savedType = null;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        release(Minecraft.getInstance());
        filmCam = null;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || filmId < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return; // trocando de dimensão
        // outra cena do mod no comando (o jogador foi pego, o duelo): ela manda
        if (CinematicCamera.active() || GrabCamera.active() || IntroCamera.active() || TackleCamera.active() || DuelCamera.active()) {
            active = false;
            return;
        }
        float partial = event.renderTickTime, now = mc.level.getGameTime() + partial;
        Entity e = mc.level.getEntity(filmId);
        if (!(e instanceof LivingEntity prey) || !prey.isAlive()) {
            active = false;
            if (gone < 0F || now < gone) gone = now;
            if (now - gone > 40F || filmCam == null || filmCam.level() != mc.level) giveBack(mc); // 2 s parada onde estava
            return;
        }
        gone = -1F;
        if (filmCam == null || filmCam.level() != mc.level) {
            filmCam = new CutsceneCamera(ModEntityTypes.CUTSCENE_CAMERA.get(), mc.level);
            filmCam.setId(-91_7116);
            calm = false;
        }
        if (savedType == null) savedType = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        FroggydudeEntity frog = null;
        double best = 36D;
        for (FroggydudeEntity f : mc.level.getEntitiesOfClass(FroggydudeEntity.class, prey.getBoundingBox().inflate(36D))) {
            if (f.isAlive() && f.distanceTo(prey) < best) {
                frog = f;
                best = f.distanceTo(prey);
            }
        }
        if (frog != null && frame(mc, filmCam, prey, frog, partial)) {
            calm = false;
            return;
        }
        EnderDragon dragon = null;
        for (EnderDragon d : mc.level.getEntitiesOfClass(EnderDragon.class, prey.getBoundingBox().inflate(110D))) if (!d.isRemoved()) dragon = d;
        if (dragon != null) {
            View v = withDragon(mc, prey, dragon, partial, now);
            if (v != null) {
                calm = false;
                put(mc, filmCam, v, now);
                return;
            }
        }
        dragonAt = -100F;
        calmly(mc, filmCam, prey, partial, now);
    }

    /** O ângulo em volta dele (graus), a distância, a altura e pra onde a câmera aponta na luta do dragão; e quando foi. */
    private static float dragonAng, dragonAt = -100F;
    private static double dragonDist, dragonUp;
    @Nullable
    private static Vec3 dragonDir;

    /**
     * A luta com o dragão (LM: a câmera cortava o bicho na hora boa): baixa, atrás dele, do lado contrário do dragão, olhando
     * pra cima: ele embaixo, o dragão atrás e por cima dele. Uma tomada só, girando devagar.
     */
    @Nullable
    private static View withDragon(Minecraft mc, LivingEntity prey, EnderDragon dragon, float partial, float now) {
        Vec3 head = prey.getPosition(partial).add(0D, prey.getBbHeight() * 0.87D, 0D);
        Vec3 beast = dragon.getPosition(partial);
        boolean close = beast.distanceTo(head) < 28D;
        // de perto o meio é entre a cabeça e o corpo dele (as asas aparecem); voando, o corpo
        Vec3 face = beast.add(dragon.head.position().subtract(dragon.position()));
        Vec3 mark = close ? beast.add(face).scale(0.5D).add(0D, 1.5D, 0D) : beast.add(0D, 1D, 0D);
        Vec3 off = head.subtract(mark).multiply(1D, 0D, 1D);
        if (off.lengthSqr() < 1D) return null;
        float base = (float) (Mth.atan2(off.z, off.x) * Mth.RAD_TO_DEG);
        boolean first = now < dragonAt || now - dragonAt > 20F || dragonDir == null;
        float dt = first ? 0F : Mth.clamp(now - dragonAt, 0F, 3F);
        float want = base;
        double wantDist = 0D, wantUp = 0D, best = -1.0E9D;
        for (float turn : new float[] {24F, -24F, 48F, -48F, 80F, -80F, 5F}) {
            for (double dist : new double[] {5.4D, 4.2D, 3.1D}) {
                for (double up : new double[] {-0.5D, 0.3D, 1.2D}) {
                    Vec3 pos = around(head, base + turn, dist, up);
                    if (!clear(mc, head, pos, null)) continue;
                    double sc = dist * 0.5D - up * 0.5D - Math.abs(turn) * 0.02D;
                    if (!first) sc -= Math.abs(Mth.wrapDegrees(base + turn - dragonAng)) * 0.03D;
                    if (sc > best) {
                        best = sc;
                        want = base + turn;
                        wantDist = dist;
                        wantUp = up;
                    }
                }
            }
        }
        if (best < -1.0E8D) return null;
        if (first) {
            dragonAng = want;
            dragonDist = wantDist;
            dragonUp = wantUp;
        }
        dragonAt = now;
        dragonAng += Mth.clamp(Mth.wrapDegrees(want - dragonAng), -3.5F * dt, 3.5F * dt);
        dragonDist += (wantDist - dragonDist) * Math.min(1D, dt * 0.1D);
        dragonUp += (wantUp - dragonUp) * Math.min(1D, dt * 0.1D);
        Vec3 pos = around(head, dragonAng, dragonDist, dragonUp);
        if (!clear(mc, head, pos, null)) { // uma quina no caminho: chega mais perto dele
            HitResult hit = mc.level.clip(new ClipContext(head, pos, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            double room = hit.getType() == HitResult.Type.MISS ? dragonDist : hit.getLocation().distanceTo(head) - 0.3D;
            if (room < 1D) return null;
            pos = head.add(pos.subtract(head).normalize().scale(room));
        }
        Vec3 him = head.subtract(0D, 0.4D, 0D).subtract(pos).normalize(), it = mark.subtract(pos).normalize();
        // os dois no quadro: ele embaixo, o dragão em cima; longe demais um do outro, ele manda e o dragão só puxa a câmera
        double pull = him.dot(it) > 0.45D ? 0.5D : 0.22D;
        Vec3 aim = him.scale(1D - pull).add(it.scale(pull)).normalize();
        dragonDir = first ? aim : dragonDir.add(aim.subtract(dragonDir).scale(Math.min(1D, dt * 0.16D))).normalize();
        return new View(pos, pos.add(dragonDir.scale(6D)), close ? 80F : 72F, 0F);
    }

    /** Sem caçada: atrás dele, uma tomada só, girando devagar em volta quando algo tapa. */
    private static void calmly(Minecraft mc, CutsceneCamera cam, LivingEntity prey, float partial, float now) {
        Vec3 pp = prey.getPosition(partial);
        Vec3 back = Vec3.directionFromRotation(0F, Mth.rotLerp(partial, prey.yBodyRotO, prey.yBodyRot)).scale(-1D);
        View v = follow(mc, prey, pp, back, null, !calm, now);
        calm = v != null;
        if (v != null) {
            calmPos = v.pos;
            calmAt = now;
        } else if (calmPos != null && now >= calmAt && now - calmAt < 100F && calmPos.distanceTo(pp) < 7D) {
            v = new View(calmPos, pp.add(0D, 1.3D, 0D), 66F, 0F); // enfiado num buraco: a câmera espera do lado de fora
        } else { // sem lugar nenhum: pelos olhos dele
            Vec3 look = Vec3.directionFromRotation(prey.getViewXRot(partial), Mth.rotLerp(partial, prey.yHeadRotO, prey.yHeadRot));
            Vec3 eye = prey.getEyePosition(partial).add(look.scale(0.6D));
            v = new View(eye, eye.add(look.scale(3D)), 70F, 0F);
        }
        put(mc, cam, v, now);
    }

    /** A tomada calma está em andamento (a próxima continua de onde ela está). */
    private static boolean calm;
    /** O último lugar bom dela, e quando. */
    @Nullable
    private static Vec3 calmPos;
    private static float calmAt;

    /** Filmando, a tela é a do vídeo: sem barra, mira nem mão (o chat fica, pra digitar o comando). */
    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!filming()) return;
        var id = event.getOverlay().id();
        if (id.equals(VanillaGuiOverlay.CHAT_PANEL.id()) || id.equals(VanillaGuiOverlay.TITLE_TEXT.id())
                || id.equals(VanillaGuiOverlay.SUBTITLES.id()) || id.equals(VanillaGuiOverlay.DEBUG_TEXT.id())) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (filming()) event.setCanceled(true);
    }

    /** O corpo de quem filma vai junto da câmera, voando: não aparece no quadro. */
    @SubscribeEvent
    public static void onRenderPlayer(net.minecraftforge.client.event.RenderPlayerEvent.Pre event) {
        if (filming() && event.getEntity() == Minecraft.getInstance().player) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHighlight(RenderHighlightEvent.Block event) {
        if (filming()) event.setCanceled(true);
    }

    /** Sem o nome boiando em cima dele. */
    @SubscribeEvent
    public static void onNameTag(net.minecraftforge.client.event.RenderNameTagEvent event) {
        if (filming()) event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }

    private static boolean filming() {
        return filmId >= 0 && filmCam != null && Minecraft.getInstance().getCameraEntity() == filmCam;
    }

    // ------------------------------------------------------------------ a caçada

    /** O desenho do sapo avisa onde a cabeça ficou neste quadro. */
    public static void frogHead(FroggydudeEntity f, Vec3 rel, Vec3 face) {
        headId = f.getId();
        headRel = rel;
        headFace = face.lengthSqr() < 1.0E-6D ? null : face.normalize();
        headTick = f.level().getGameTime();
    }

    /** Põe a câmera neste quadro. false = nada pra mostrar, ou nenhum plano bom daqui (quem chamou usa a câmera de sempre). */
    public static boolean frame(Minecraft mc, CutsceneCamera cam, LivingEntity prey, FroggydudeEntity frog, float partial) {
        active = false;
        if (!on || mc.level == null) return false;
        float now = mc.level.getGameTime() + partial;
        int move = frog.heldMove();
        if (frog.getId() != who || now < beatAt - 5F) { // outro sapo (outra onda), ou outro mundo
            who = frog.getId();
            shown = false;
            closeShots = 0;
            serial = move == 0 ? frog.heldSerial() : -1;
            moveAt = eyeAt = seeAt = noneUntil = kickAt = comingAt = now - 100F;
            to(Beat.QUIET, now - 100F);
        }
        float t = move == 0 ? 0F : frog.heldTime(partial);
        boolean frogHits = LookoutHeld.froggyHits(move), strike = false, blow = false;
        if (frog.heldSerial() != serial) {
            serial = frog.heldSerial();
            impacts = 0;
            strike = move != 0;
        }
        // cada pancada: o soco de zoom; e, na que pesa, o corte pro rosto de quem levou
        int[] at = move == 0 ? NONE : LookoutHeld.impacts(move);
        int n = 0;
        while (n < at.length && at[n] <= t) n++;
        if (n > impacts) {
            impacts = n;
            kickAt = now;
            kickHeavy = n == at.length || at.length <= 4;
            blow = kickHeavy || n == 1;
        }
        boolean soon = n < at.length && at[n] - t < 6F; // a pancada está saindo: não corta bem na hora dela
        Head fh = frogHead(frog, partial), ph = preyHead(prey, frog, move, t, partial);
        Beat b = beat(mc, prey, frog, fh, ph, move, now);
        boolean wide = shot == Shot.SIDE || shot == Shot.GROUND, cut = shot == null, face = false;
        if (b != beat) {
            // o plano que já mostra os dois segura: o golpe sai dentro dele
            cut |= !(wide && now - cutAt < 30F && (beat == Beat.CLOSE && b == Beat.HIT || beat == Beat.HIT && b == Beat.CLOSE));
            to(b, now);
        } else if (strike) {
            cut |= now - cutAt > 16F;
        } else if (blow && now - cutAt > 16F) {
            cut = face = true;
        } else if (now >= endAt && !soon && b != Beat.CHASE && !(move == 0 && b == Beat.HIT)) {
            cut = true;
        }
        // a escopeta tem os planos certos: ele sacando, a língua por trás do ombro dele, o giro da arma, o tiro que joga o sapo longe, e ele engatilhando
        int part = move != LookoutHeld.SHOTGUN || b != Beat.HIT ? -1 : t < 20F ? 0 : t < 45F ? 1 : t < 67F ? 2 : t < 90F ? 3 : 4;
        if (part >= 0) {
            cut = shot == null || part != gunPart;
            face = false;
        }
        gunPart = part;
        // no golpe o desenho sai do lugar da criatura (o sapo jogado longe): o jogo achava que ele estava fora da tela e não
        // desenhava, e a câmera filmava a parede
        frog.noCulling = prey.noCulling = b != Beat.QUIET;
        if (b == Beat.QUIET || now < noneUntil) {
            shot = null;
            return false;
        }
        for (int tries = 0; tries < 14; tries++) {
            if (cut) {
                shot = part >= 0 && tries < 4 ? GUN_CUTS[part][tries / 2] : pick(b, frogHits, strike || n == 0, face, tries);
                side = RNG.nextBoolean() ? 1F : -1F;
                dutch = (RNG.nextFloat() * 2F - 1F) * (b == Beat.HIT ? 5F : 2F);
                cutAt = now;
                endAt = now + switch (b) {
                    case SIGHT -> 60F;
                    case CLOSE -> 44F + RNG.nextFloat() * 22F;
                    default -> face ? 24F + RNG.nextFloat() * 8F : 30F + RNG.nextFloat() * 18F;
                };
                anchor = slide = null;
            }
            View v = view(mc, shot, b, prey, frog, fh, ph, move, now - cutAt, now, partial);
            // dentro (ou colada) da cabeça de um deles: não (menos na vista do próprio, que sai da frente do rosto)
            boolean inside = v != null && (shot != Shot.PREY_EYES && v.pos.distanceToSqr(ph.at) < 0.62D * 0.62D
                    || shot != Shot.FROG_EYES && v.pos.distanceToSqr(fh.at) < 0.62D * 0.62D);
            // a cabeça veio pra cima da câmera no meio da tomada: recua, em vez de trocar (o rosto piscava 1 a 4 ticks)
            if (inside && !cut && now - cutAt < 22F) {
                Vec3 h = v.pos.distanceToSqr(ph.at) < v.pos.distanceToSqr(fh.at) ? ph.at : fh.at, away = v.pos.subtract(h);
                Vec3 back = h.add((away.lengthSqr() < 1.0E-3D ? new Vec3(0D, 1D, 0D) : away.normalize()).scale(0.85D));
                if (clear(mc, h.lerp(back, 0.6D), back, null)) {
                    v = new View(back, v.aim, v.fov, v.roll);
                    inside = false;
                }
            }
            if (cut && v != null && tries < 8 && shot != Shot.FOLLOW && walled(mc, v)) v = null; // meia tela de tronco: outro plano
            if (inside || v != null && crowded(mc, v.pos, v.aim, shot == Shot.PREY_EYES ? prey : shot == Shot.FROG_EYES ? frog : null,
                    switch (shot) {
                        case FROG_FACE, HERO_FROG, PREY_EYES -> frog;
                        case PREY_FACE, HERO_PREY, FROG_EYES, FOLLOW, GUN, GUN_BACK -> prey;
                        default -> null;
                    }) && !(shot == Shot.SIDE || shot == Shot.GROUND) || v != null && (shot == Shot.SIDE || shot == Shot.GROUND) && hugged(mc, v.pos, prey, frog)) v = null;
            if (v != null) {
                good = v;
                goodAt = now;
            } else if (!cut && !inside && good != null && now - goodAt < 8F) {
                v = good; // um tronco passou na frente: segura um instante em vez de trocar
            } else {
                cut = true;
                continue;
            }
            if (cut) {
                if (b == Beat.CLOSE) closeShots++;
                LAST.addLast(shot);
                if (LAST.size() > 2) LAST.removeFirst();
                if (com.froggydude.crossover.speedrun.LookoutRunner.verbose) {
                    System.out.println("[CAM] " + (long) now + " corta: " + b + " " + shot + (face ? " (pancada)" : ""));
                }
            }
            put(mc, cam, v, now);
            return true;
        }
        shot = null;
        if (b == Beat.SIGHT) shown = true;
        noneUntil = now + 20F; // daqui não se vê nada: a câmera de sempre por 1 s (e não uma tentativa por quadro)
        return false;
    }

    private static void to(Beat b, float now) {
        beat = b;
        beatAt = now;
        if (b == Beat.QUIET) shot = null;
        if (com.froggydude.crossover.speedrun.LookoutRunner.verbose) System.out.println("[CAM] " + (long) now + " momento: " + b);
    }

    /** O que está acontecendo agora entre os dois (com folga pra não ficar trocando). */
    private static Beat beat(Minecraft mc, LivingEntity prey, FroggydudeEntity frog, Head fh, Head ph, int move, float now) {
        if (move != 0) {
            moveAt = now;
            closeShots = 0;
            shown = true;
            return Beat.HIT;
        }
        if (now - moveAt < 12F && beat != Beat.QUIET) return beat; // o golpe acabou: um instante pra ver como ficou
        boolean after = beat == Beat.HIT; // acabou de sair do golpe: a perseguição já emenda
        double d = prey.distanceTo(frog);
        if (now - eyeAt > 2F) {
            eyeAt = now;
            if (mc.player != null && mc.level.clip(new ClipContext(fh.at, ph.at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS) seeAt = now;
        }
        boolean sees = now - seeAt < 20F;
        if (!shown) { // surgiu: uma vez, 2 s nele (o Lookout3D ainda nem sabe)
            if (beat != Beat.SIGHT) return Beat.SIGHT;
            if (now - beatAt < 42F && d > 6.5D) return Beat.SIGHT;
            shown = true;
        }
        // o sapo vindo na direção dele (indo embora no fim da onda não é tensão)
        Vec3 go = new Vec3(frog.getX() - frog.xo, 0D, frog.getZ() - frog.zo), to = prey.position().subtract(frog.position());
        if (go.dot(to) > 0.05D * d || after) comingAt = now;
        // (com folga: numa volta do caminho o sapo "ia embora" por meio segundo e a tomada se partia)
        boolean coming = now - comingAt < (beat == Beat.CHASE || beat == Beat.CLOSE ? 90F : 20F);
        if (beat == Beat.CLOSE && closeShots <= 2 && (sees && coming && d < 9.5D || now - beatAt < 25F)) return Beat.CLOSE;
        if (closeShots < 2 && sees && coming && d < 6.5D && Math.abs(to.y) < 3D
                && (beat != Beat.CHASE && beat != Beat.QUIET || now - beatAt > 40F)) return Beat.CLOSE;
        return coming && d < (beat == Beat.CHASE ? 34D : 28D) ? Beat.CHASE : Beat.QUIET;
    }

    /** O próximo plano: sorteio com peso pro que está acontecendo, sem repetir os dois últimos. */
    private static Shot pick(Beat b, boolean frogHits, boolean windup, boolean face, int tries) {
        if (b == Beat.CHASE) return Shot.FOLLOW;
        if (b != Beat.SIGHT && tries > 9) return Shot.SIDE;
        if (face && tries == 0) return frogHits ? Shot.PREY_FACE : Shot.FROG_FACE;
        // FROG_FACE, PREY_FACE, PREY_EYES, FROG_EYES, SIDE, GROUND, HERO_FROG, HERO_PREY, FOLLOW
        float[] w = switch (b) {
            case SIGHT -> new float[] {0F, 0F, 0F, 0F, 0F, 0F, 1F, 0F, 0F}; // (galopando, de perto só se via a coroa)
            case CLOSE -> new float[] {3F, 3F, 3F, 0F, 4F, 2F, 0F, 0F, 0F};
            default -> windup ? (frogHits ? new float[] {2F, 0F, 1F, 0F, 4F, 0F, 3F, 0F, 0F} : new float[] {0F, 1F, 0F, 1F, 4F, 0F, 0F, 3F, 0F})
                    : frogHits ? new float[] {2F, 2F, 2F, 0F, 5F, 1F, 1F, 0F, 0F} : new float[] {2F, 1F, 0F, 1F, 5F, 1F, 0F, 2F, 0F};
        };
        w = java.util.Arrays.copyOf(w, Shot.values().length); // (o plano da escopeta não entra no sorteio)
        float sum = 0F;
        for (Shot s : Shot.values()) {
            if (b != Beat.SIGHT && LAST.contains(s) && tries < 6) w[s.ordinal()] = 0F;
            sum += w[s.ordinal()];
        }
        float r = RNG.nextFloat() * sum;
        for (Shot s : Shot.values()) {
            r -= w[s.ordinal()];
            if (r < 0F) return s;
        }
        return b == Beat.SIGHT ? Shot.HERO_FROG : Shot.SIDE;
    }

    /** De onde e pra onde olhar neste plano; null = tapado ou dentro de alguém. */
    @Nullable
    private static View view(Minecraft mc, Shot s, Beat b, LivingEntity prey, FroggydudeEntity frog, Head fh, Head ph, int move, float since, float now, float partial) {
        Vec3 fp = frog.getPosition(partial), pp = prey.getPosition(partial);
        Vec3 u = flat(pp.subtract(fp), prey);              // do sapo pro Lookout3D
        Vec3 r = new Vec3(-u.z, 0D, u.x).scale(side);      // de lado
        Vec3 mid = fp.lerp(pp, 0.5D);
        double sep = Math.sqrt((pp.x - fp.x) * (pp.x - fp.x) + (pp.z - fp.z) * (pp.z - fp.z));
        boolean lying = ph.face.y > 0.7D;
        float push = Math.min(6F, since * 0.25F);          // o zoom fecha devagar durante a tomada
        switch (s) {
            case FROG_FACE -> {
                // presa no corpo dele, não no rosto (que gira e balança): o rosto se mexe dentro do quadro
                if (anchor == null && (anchor = front(mc, fh, ph, pp, fp, 1.45D, 0.9D)) == null) return null;
                Vec3 pos = fp.add(anchor);
                // (mira nos olhos, não na coroa)
                return clear(mc, fh.at.add(pos.subtract(fh.at).normalize().scale(0.5D)), pos, prey) ? new View(pos, fh.at.subtract(0D, 0.2D, 0D), 58F - push, dutch) : null;
            }
            case PREY_FACE -> {
                if (lying) { // caído: de cima, o rosto dele apanhando
                    Vec3 pos = ph.at.add(0D, 1.15D, 0D).add(r.scale(0.45D)).add(u.scale(0.25D));
                    return clear(mc, ph.at.add(0D, 0.35D, 0D), pos, frog) ? new View(pos, ph.at, 60F - push, dutch * 2F) : null;
                }
                // de frente, um pouco de lado: o sapo aparece atrás do ombro dele
                if (b == Beat.CLOSE && face(ph.face).dot(u) < 0.45D) return null; // sem o sapo atrás dele, é só um rosto parado
                if (anchor == null && (anchor = front(mc, ph, fh, fp, pp, 1.6D, 0.8D)) == null) return null;
                Vec3 pos = pp.add(anchor);
                return clear(mc, ph.at.add(pos.subtract(ph.at).normalize().scale(0.4D)), pos, null) ? new View(pos, ph.at, 60F - push, dutch) : null;
            }
            case PREY_EYES -> { // a vista do Lookout3D: o sapo vindo (ou em cima dele, batendo)
                Vec3 to = fh.at.subtract(ph.at);
                if (to.lengthSqr() < (lying ? 0.6D : 1.5D * 1.5D)) return null; // colados: só se vê a camisa
                Vec3 pos = lying ? ph.at.add(0D, 0.3D, 0D).subtract(u.scale(-0.35D)) : ph.at.add(to.normalize().scale(0.5D)).add(0D, 0.08D, 0D);
                return clear(mc, pos, fh.at, null) ? new View(pos, fh.at.subtract(0D, lying ? 0D : 0.25D, 0D), (sep > 9D ? 52F : 72F) - push, dutch * 0.6F) : null;
            }
            case FROG_EYES -> { // a vista do sapo: o Lookout3D na frente
                Vec3 to = ph.at.subtract(fh.at);
                if (to.lengthSqr() < 1.6D * 1.6D) return null; // colados: o chapéu dele enchia a tela
                Vec3 pos = fh.at.add(to.normalize().scale(0.62D)).add(0D, 0.08D, 0D);
                return clear(mc, pos, ph.at, null) ? new View(pos, ph.at.subtract(0D, 0.25D, 0D), (sep > 9D ? 55F : 76F) - push, dutch * 0.6F) : null;
            }
            case GROUND -> { // parada, rente ao chão: eles passam por cima
                if (anchor == null) {
                    Vec3 go = prey.getDeltaMovement().multiply(1D, 0D, 1D);
                    Vec3 ahead = move != 0 || go.lengthSqr() < 0.004D ? Vec3.ZERO : go.normalize().scale(Math.min(5D, 2.5D + sep * 0.3D));
                    anchor = (move != 0 ? mid : pp).add(ahead).add(r.scale(move != 0 ? 2.0D : 1.1D)).add(0D, 0.45D, 0D);
                }
                Vec3 aim = ph.at.lerp(fh.at, sep > 7D ? 0.25D : 0.5D);
                if (anchor.distanceTo(aim) > 8D) return null; // já passaram
                return clear(mc, ph.at, anchor, null) && clear(mc, fh.at, anchor, null) ? new View(anchor, aim, 78F - push, dutch) : null;
            }
            case HERO_FROG -> { // de baixo, na frente dele
                boolean run = b == Beat.SIGHT; // galopando: mais longe, na frente dele
                Vec3 pos = fp.add(u.scale(run ? 2.8D : Math.min(1.7D, 1.2D + sep * 0.2D))).add(r.scale(run ? 1.3D : 0.9D)).add(0D, run ? 0.6D : 0.35D, 0D);
                return clear(mc, fh.at, pos, prey) && pos.distanceTo(fh.at) > 1D
                        ? new View(pos, fh.at.lerp(fp.add(0D, 0.9D, 0D), 0.35D), 70F - push, dutch) : null;
            }
            case HERO_PREY -> {
                Vec3 pos = pp.subtract(u.scale(Math.min(1.5D, 0.9D + sep * 0.2D))).add(r.scale(1.6D)).add(0D, 0.35D, 0D);
                // (a mira entre a cabeça e o peito: abaixado no golpe, só a cabeça deixava a tela no céu)
                return clear(mc, ph.at, pos, frog) ? new View(pos, ph.at.lerp(pp.add(0D, 0.9D, 0D), 0.4D), 74F - push, dutch) : null;
            }
            case GUN -> { // a escopeta: de perto, na frente e do lado esquerdo dele (o lado aberto quando ele mira)
                Vec3 left = new Vec3(-u.z, 0D, u.x), aim = pp.add(0D, 1.4D, 0D).subtract(u.scale(0.35D));
                for (int k = 0; k < 2; k++) {
                    Vec3 pos = pp.subtract(u.scale(1.75D)).add(left.scale(k == 0 ? 1.75D : -1.75D)).add(0D, 1.75D, 0D);
                    if (clear(mc, ph.at, pos, frog)) return new View(pos, aim, 68F - push, 0F);
                }
                return null;
            }
            case GUN_BACK -> { // por trás do ombro direito dele, como no vídeo: o sapo com a língua inteira no quadro; e depois voando pra longe
                Vec3 left = new Vec3(-u.z, 0D, u.x);
                Vec3 aim = gunPart == 1 ? pp.lerp(fp, 0.8D).add(0D, 2.7D, 0D) : fp.add(0D, 1.1D, 0D);
                for (int k = 0; k < 2; k++) {
                    Vec3 pos = pp.add(u.scale(1.6D)).add(left.scale(k == 0 ? -1.45D : 1.45D)).add(0D, gunPart == 1 ? 1.75D : 2.1D, 0D);
                    if (clear(mc, ph.at, pos, frog)) return new View(pos, aim, 78F - push, 0F);
                }
                return null;
            }
            case FOLLOW -> {
                return follow(mc, prey, pp, u, fh, since == 0F, now);
            }
            default -> { // de lado, os dois no quadro, seguindo com um atrasinho
                double dist = Mth.clamp(sep * 0.65D + 2.1D, 2.8D, 8D);
                Vec3 aim = mid.add(0D, 1.0D, 0D);
                Vec3 want = aim.add(r.scale(dist)).subtract(u.scale(0.6D));
                slide = slide == null ? want : slide.lerp(want, 0.25D);
                return clear(mc, ph.at, slide, null) && clear(mc, fh.at, slide, null) ? new View(slide, aim, 66F - push, dutch * 0.5F) : null;
            }
        }
    }

    /**
     * Um lugar de onde se vê o rosto (relativo aos pés de quem aparece), a pelo menos room da cabeça do outro e sem o corpo
     * dele no meio: na mordida o sapo está colado na frente, então vai mais pra trás e por cima do ombro. null = nenhum livre.
     */
    @Nullable
    private static Vec3 front(Minecraft mc, Head who, Head other, Vec3 otherFeet, Vec3 feet, double dist, double room) {
        Vec3 f = face(who.face), best = null;
        double bestS = -1.0E9D;
        for (float deg : new float[] {15F, -15F, 32F, -32F, 50F, -50F}) {
            for (double k : new double[] {1D, 1.5D}) {
                for (double up : new double[] {0.03D, 0.6D}) {
                    Vec3 at = who.at.add(f.yRot(deg * Mth.DEG_TO_RAD).scale(dist * k)).add(0D, up, 0D);
                    if (at.distanceToSqr(other.at) < room * room || off(other.at, who.at, at) < 0.5D
                            || off(otherFeet.add(0D, 1.1D, 0D), who.at, at) < 0.45D) continue;
                    double sc = -Math.abs(deg) * 0.02D - (k > 1D ? 0.5D : 0D) - up * 0.4D + (Math.signum(deg) == side ? 0.2D : 0D);
                    if (sc > bestS && clear(mc, who.at.lerp(at, 0.35D), at, null)) {
                        bestS = sc;
                        best = at.subtract(feet);
                    }
                }
            }
        }
        return best;
    }

    /** A distância do ponto p até a linha entre a e b. */
    private static double off(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double k = Mth.clamp(p.subtract(a).dot(ab) / Math.max(1.0E-6D, ab.lengthSqr()), 0D, 1D);
        return p.distanceTo(a.add(ab.scale(k)));
    }

    /**
     * A perseguição, numa tomada só: na frente do Lookout3D, olhando pra trás (ele correndo pra câmera, o sapo vindo no fundo),
     * presa no corpo dele: ele nunca sai do quadro. Com árvore ou parede na frente, gira em volta dele devagar; só pula de
     * lugar se ficou tapada mais de 5 ticks. (A câmera do teste mirava entre os dois e filmava grama: LM 22/12.)
     */
    @Nullable
    private static View follow(Minecraft mc, LivingEntity prey, Vec3 pp, Vec3 u, @Nullable Head fh, boolean first, float now) {
        double top = pp.y + prey.getBbHeight() * 0.87D;
        float dt = first ? 0F : Mth.clamp(now - followAt, 0F, 3F);
        followAt = now;
        if (first || Math.abs(top - followY) > 4D) followY = top;
        followY += (top - followY) * Math.min(1D, dt * 0.35D);
        Vec3 head = new Vec3(pp.x, followY, pp.z), vel = new Vec3(prey.getX() - prey.xo, 0D, prey.getZ() - prey.zo).scale(10D);
        if (first || now >= followNext) {
            followNext = now + 3F;
            float base = (float) (Mth.atan2(u.z, u.x) * Mth.RAD_TO_DEG);
            double bestS = -1.0E9D;
            for (float off : new float[] {22F, -22F, 50F, -50F, 85F, -85F, 125F, -125F, 165F}) {
                for (double[] at : fh != null ? CHASING : CALM) {
                    Vec3 pos = around(head, base + off, at[0], at[1]);
                    if (!clear(mc, head, pos, null) || crowded(mc, pos, head, null, prey)) continue;
                    double sc = at[0] * 0.8D - Math.abs(at[1] - 0.7D) * 0.5D - Math.abs(off) * (fh != null ? 0.01D : 0.006D);
                    if (clear(mc, head.add(vel), pos.add(vel), null)) sc += 2.5D; // e daqui a meio segundo também
                    if (fh != null) {
                        Vec3 toFrog = fh.at.subtract(pos).normalize(), look = head.subtract(pos).normalize();
                        if (toFrog.dot(look) > 0.8D && clear(mc, fh.at, pos, null)) sc += 1.5D; // com o sapo no quadro
                    }
                    if (!first) sc -= Math.abs(Mth.wrapDegrees(base + off - followAng)) * 0.015D;
                    if (sc > bestS) {
                        bestS = sc;
                        followWant = base + off;
                        followDistWant = at[0];
                        followHighWant = at[1];
                    }
                }
            }
            if (first && bestS < -1.0E8D) return null;
        }
        if (first) {
            followAng = followWant;
            followDist = followDistWant;
            followHigh = followHighWant;
            followBlocked = 0F;
        }
        float turn = (fh != null ? 4F : 2.5F) * dt;
        followAng += Mth.clamp(Mth.wrapDegrees(followWant - followAng), -turn, turn);
        followDist += (followDistWant - followDist) * Math.min(1D, dt * 0.12D);
        followHigh += (followHighWant - followHigh) * Math.min(1D, dt * 0.12D);
        Vec3 pos = around(head, followAng, followDist, followHigh);
        if (clear(mc, head, pos, null) && !crowded(mc, pos, head, null, prey)) {
            followBlocked = 0F;
        } else {
            followBlocked += dt;
            if (followBlocked > 5F) { // tapada: vai de uma vez pro lugar bom
                followAng = followWant;
                followDist = followDistWant;
                followHigh = followHighWant;
                pos = around(head, followAng, followDist, followHigh);
                if (!clear(mc, head, pos, null)) return null;
                followBlocked = 0F;
            } else { // um tronco passando: chega mais perto dele
                HitResult hit = mc.level.clip(new ClipContext(head, pos, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
                double far = hit.getType() == HitResult.Type.MISS ? followDist : hit.getLocation().distanceTo(head) - 0.3D;
                if (far > 1.0D) pos = head.add(pos.subtract(head).normalize().scale(far));
            }
        }
        Vec3 lean = Vec3.ZERO;
        if (fh != null) {
            lean = fh.at.subtract(head).multiply(1D, 0D, 1D);
            lean = lean.lengthSqr() < 1.0E-3D ? Vec3.ZERO : lean.normalize().scale(Math.min(0.6D, lean.length() * 0.1D));
        }
        return new View(pos, head.add(lean).subtract(0D, 0.3D, 0D), 66F, 0F);
    }

    /** Os lugares que ela tenta em volta dele: distância e altura acima da cabeça (na calma, também os do túnel apertado). */
    private static final double[][] CHASING = {{4.4D, 0.78D}, {3.1D, 0.62D}},
            CALM = {{4.4D, 0.9D}, {3.1D, 0.7D}, {2.1D, 1.1D}, {2.1D, 0.1D}, {2.1D, -0.7D}, {1.3D, 0.1D}, {0.7D, 2.4D}, {0.45D, 1.5D}};
    private static double followHigh, followHighWant;

    private static Vec3 around(Vec3 head, float deg, double dist, double up) {
        return head.add(Math.cos(deg * Mth.DEG_TO_RAD) * dist, up, Math.sin(deg * Mth.DEG_TO_RAD) * dist);
    }

    /**
     * Um corpo na frente da lente: alguém (os dois da briga ou outro bicho: um zumbi, um porco) colado nela, ou entre ela e
     * quem aparece no plano. own = de quem é a vista (nos planos "pelos olhos dele"): esse não conta.
     */
    private static boolean crowded(Minecraft mc, Vec3 at, Vec3 aim, @Nullable LivingEntity own, @Nullable LivingEntity subject) {
        if (mc.level == null) return false;
        Vec3 end = at.add(aim.subtract(at).normalize().scale(Math.max(0D, aim.distanceTo(at) - 0.7D)));
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, aim).inflate(1.2D),
                e -> e != own && e != mc.player && !e.isSpectator() && !e.isInvisible())) {
            Vec3 feet = e.position(), low = feet.add(0D, 0.3D, 0D), top = feet.add(0D, e.getBbHeight() * 0.9D, 0D);
            if (off(at, low, top) < e.getBbWidth() * 0.5D + 0.42D) return true; // colado na lente (o porco é largo)
            if (e == subject) continue;
            Vec3 chest = feet.add(0D, e.getBbHeight() * 0.55D, 0D);
            double wide = Math.max(0.35D, e.getBbWidth() * 0.55D);
            if (off(chest, at, end) < wide || off(top, at, end) < 0.35D) return true; // na frente de quem aparece
        }
        return false;
    }

    /** Uma parede (ou tronco) colada na lente tapando um lado do quadro. */
    private static boolean walled(Minecraft mc, View v) {
        if (mc.level == null || mc.player == null) return false;
        Vec3 look = v.aim.subtract(v.pos).normalize();
        for (float deg : new float[] {-24F, 24F}) {
            Vec3 to = v.pos.add(look.yRot(deg * Mth.DEG_TO_RAD).scale(1.7D));
            if (mc.level.clip(new ClipContext(v.pos, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) return true;
        }
        return false;
    }

    /** De lado, com os dois no quadro: só vale tirar quem está colado na lente, ou um terceiro bicho tapando os dois. */
    private static boolean hugged(Minecraft mc, Vec3 at, LivingEntity prey, FroggydudeEntity frog) {
        if (mc.level == null) return false;
        Vec3 a = prey.position().add(0D, 1.1D, 0D), b = frog.position().add(0D, 1.1D, 0D);
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, a.lerp(b, 0.5D)).inflate(1.5D),
                e -> e != mc.player && !e.isSpectator() && !e.isInvisible())) {
            Vec3 feet = e.position(), top = feet.add(0D, e.getBbHeight() * 0.9D, 0D), chest = feet.add(0D, e.getBbHeight() * 0.55D, 0D);
            if (off(at, feet.add(0D, 0.3D, 0D), top) < 0.8D) return true;
            if (e != prey && e != frog && chest.distanceTo(at) < 3D && (off(chest, at, a) < 0.4D || off(chest, at, b) < 0.4D)) return true;
        }
        return false;
    }

    /** Nada entre os dois pontos (nem capim colado na lente), e a câmera não está dentro do outro corpo. */
    private static boolean clear(Minecraft mc, Vec3 from, Vec3 pos, @Nullable LivingEntity other) {
        if (mc.level == null || mc.player == null) return false;
        if (mc.level.clip(new ClipContext(from, pos, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) return false;
        Vec3 near = from.subtract(pos);
        if (near.lengthSqr() > 1.5D * 1.5D) near = near.normalize().scale(1.5D);
        if (mc.level.clip(new ClipContext(pos, pos.add(near), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) return false;
        // folga em volta da lente: rente ao chão ou à parede ela mostrava o mundo por dentro do bloco
        if (!mc.level.noCollision(new net.minecraft.world.phys.AABB(pos, pos).inflate(0.2D))) return false;
        return other == null || !other.getBoundingBox().inflate(0.25D).contains(pos);
    }

    private static void put(Minecraft mc, CutsceneCamera cam, View v, float now) {
        float d = now - kickAt;
        double shake = d < 0F || d > 9F ? 0D : (kickHeavy ? 0.09D : 0.035D) * (1D - d / 9D);
        double hand = 0.022D; // na mão: nunca parada de verdade
        Vec3 pos = v.pos.add(Math.sin(now * 0.71D) * hand + (RNG.nextDouble() - 0.5D) * 2D * shake,
                Math.sin(now * 0.93D + 1D) * hand + (RNG.nextDouble() - 0.5D) * 2D * shake, Math.cos(now * 0.63D) * hand + (RNG.nextDouble() - 0.5D) * 2D * shake);
        fov = v.fov - (d < 0F || d > 5F ? 0F : (kickHeavy ? 9F : 3.5F) * (1F - d / 5F));
        roll = v.roll;
        Vec3 look = v.aim.subtract(pos);
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG);
        cam.setPos(pos.x, pos.y - cam.getEyeHeight(), pos.z);
        cam.xo = cam.xOld = cam.getX();
        cam.yo = cam.yOld = cam.getY();
        cam.zo = cam.zOld = cam.getZ();
        cam.setYRot(yaw);
        cam.setXRot(pitch);
        cam.yRotO = yaw;
        cam.xRotO = pitch;
        owner = cam;
        active = true;
        if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);
    }

    // ------------------------------------------------------------------ as cabeças

    private static Head frogHead(FroggydudeEntity f, float partial) {
        Vec3 p = f.getPosition(partial);
        if (headRel != null && headFace != null && headId == f.getId() && f.level().getGameTime() - headTick <= 5L) return new Head(p.add(headRel), headFace);
        Vec3 look = Vec3.directionFromRotation(0F, f.yBodyRot);
        return new Head(p.add(look.scale(0.4D)).add(0D, f.getBbHeight() * 0.78D, 0D), look); // fora da tela: mais ou menos
    }

    private static Head preyHead(LivingEntity l, FroggydudeEntity frog, int move, float t, float partial) {
        Vec3 p = l.getPosition(partial);
        Vec3 look = Vec3.directionFromRotation(0F, Mth.rotLerp(partial, l.yBodyRotO, l.yBodyRot));
        if (move == LookoutHeld.MARRETA && t > LookoutHeld.SMASH_START + 3) { // de costas no chão, a cabeça pra longe do sapo
            return new Head(p.subtract(look.scale(1.6D)).add(0D, 0.3D, 0D), new Vec3(0D, 1D, 0D));
        }
        Vec3 ahead = Vec3.directionFromRotation(0F, Mth.rotLerp(partial, l.yHeadRotO, l.yHeadRot));
        // a cabeça desenhada de verdade: nos golpes dele (o salto, os socos no chão) o corpo sai do lugar da criatura, e a
        // câmera entrava dentro da cabeça
        Vec3[] h = LookoutPoseFx.head(l, partial);
        if (h != null && h[0].distanceToSqr(p) < 6D * 6D && h[0].distanceToSqr(h[1]) > 1.0E-4D) {
            Vec3 f = h[1].subtract(h[0]).normalize();
            if (faceSign == 0F && move == 0) faceSign = f.dot(ahead) >= 0D ? 1F : -1F; // pra que lado do modelo fica o rosto
            return new Head(h[0], faceSign == 0F ? ahead : f.scale(faceSign));
        }
        return new Head(p.add(0D, l.getBbHeight() * 0.87D, 0D), ahead);
    }

    private static float faceSign;

    /** O rosto quase na horizontal (a câmera não entra no chão com ele olhando pra baixo). */
    private static Vec3 face(Vec3 f) {
        return new Vec3(f.x, Mth.clamp(f.y, -0.25D, 0.35D), f.z).normalize();
    }

    private static Vec3 cross(Vec3 f) {
        Vec3 c = new Vec3(-f.z, 0D, f.x);
        return c.lengthSqr() < 1.0E-4D ? new Vec3(1D, 0D, 0D) : c.normalize();
    }

    private static Vec3 flat(Vec3 v, LivingEntity prey) {
        Vec3 f = new Vec3(v.x, 0D, v.z);
        return f.lengthSqr() < 0.09D ? Vec3.directionFromRotation(0F, prey.yBodyRot).scale(-1D) : f.normalize();
    }

    // ------------------------------------------------------------------ a tela

    @SubscribeEvent
    public static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        if (active && Minecraft.getInstance().getCameraEntity() == owner) event.setRoll(event.getRoll() + roll);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (active && event.usedConfiguredFov() && Minecraft.getInstance().getCameraEntity() == owner) event.setFOV(fov);
    }

    /** A tela preta de quem está com a cabeça dentro de um bloco é a do jogador; quem está filmando é a câmera. */
    @SubscribeEvent
    public static void onBlockOverlay(net.minecraftforge.client.event.RenderBlockScreenEffectEvent event) {
        if (active && Minecraft.getInstance().getCameraEntity() == owner) event.setCanceled(true);
    }

    /** O clarão de um quadro ou dois na pancada pesada. */
    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!active || !kickHeavy || mc.level == null) return;
        float d = mc.level.getGameTime() + event.getPartialTick() - kickAt;
        if (d < 0F || d > 1.6F) return;
        int a = (int) (70F * (1F - d / 1.6F));
        event.getGuiGraphics().fill(0, 0, event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight(), a << 24 | 0xFFFFFF);
    }
}
