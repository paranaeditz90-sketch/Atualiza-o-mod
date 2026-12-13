/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.cutscene;

import com.froggydude.crossover.LookoutDuel;
import com.froggydude.entity.CutsceneCamera;
import com.froggydude.init.ModEntityTypes;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

import static com.froggydude.crossover.LookoutDuel.SHOT_AIR;
import static com.froggydude.crossover.LookoutDuel.SHOT_CHARGE;
import static com.froggydude.crossover.LookoutDuel.SHOT_CLOSE_FROGGY;
import static com.froggydude.crossover.LookoutDuel.SHOT_CLOSE_LOOKOUT;
import static com.froggydude.crossover.LookoutDuel.SHOT_DOWN_FROGGY;
import static com.froggydude.crossover.LookoutDuel.SHOT_DOWN_LOOKOUT;
import static com.froggydude.crossover.LookoutDuel.SHOT_HERO;
import static com.froggydude.crossover.LookoutDuel.SHOT_SKY_UP;
import static com.froggydude.crossover.LookoutDuel.SHOT_WIDE;
import static com.froggydude.crossover.LookoutDuel.SHOT_LOW;
import static com.froggydude.crossover.LookoutDuel.SHOT_OTS_FROGGY;
import static com.froggydude.crossover.LookoutDuel.SHOT_OTS_LOOKOUT;
import static com.froggydude.crossover.LookoutDuel.SHOT_PIN;

/**
 * (v0.7.103) A câmera do FroggyDude vs Lookout3D (crossover.LookoutDuel), em 5 planos e o corte:
 *
 *   1. aberto, do lado de quem assiste, andando devagar: o Lookout3D vem andando da beira, o lugar do sapo vazio;
 *   2. baixo, por cima do ombro do sapo (de costas pra câmera): ele surge na fumaça, o Lookout3D lá na frente;
 *   3. o uivo: atrás dele, baixo e de lado, olhando pro céu por cima da cabeça (como na entrada dele);
 *   4. de lado, os dois no quadro, seguindo com atraso: o Lookout3D dispara, o sapo sai de quatro;
 *   5. o golpe: parada no ponto do encontro, o zoom fecha e treme no impacto.
 *
 * (v0.7.104) Depois do primeiro golpe, a luta inteira (montada no servidor, LookoutDuel.Fight) vem com os planos e as
 * pancadas no pacote. Os planos seguem o vídeo de referência do LM (a luta do Ajthebold, 12/12: um corte a cada ~2 s,
 * aberto de lado, por cima do ombro de quem ataca, rente ao chão quando alguém cai, de baixo pra cima com o vencedor
 * em cima do perdedor e o vencedor no fim), sempre do mesmo lado do eixo da luta (o sapo na esquerda da tela, o
 * Lookout3D na direita). Cada pancada treme a câmera e dá um soco de zoom. No ko o Lookout3D deita (o mod dele não tem
 * animação de cair: a gente gira o desenho dele). No fim, o preto, a pancada e o título com o vencedor.
 *
 * Os dois ficam travados de frente um pro outro também aqui no cliente (lockFacing): o mod do Lookout3D pode virar
 * a criatura sozinho, e o corpo não pode girar atrasado (LM 12/12: "nascem de costas e depois se viram, fica estranho").
 * Sem HUD (só as faixas pretas, o chat do "entrou no jogo" e o título), sem mão, sem andar, sem o corpo de quem assiste.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DuelCamera {

    private static final ResourceLocation OVERLAY_ID = new ResourceLocation(ModEntityTypes.MOD_ID, "cutscene");

    private static boolean active;
    private static int froggyId, lookoutId;
    private static long start;
    private static Vec3 center = Vec3.ZERO, fwd = new Vec3(0, 0, 1), u = new Vec3(-1, 0, 0);
    @Nullable
    private static CutsceneCamera cam;
    @Nullable
    private static CameraType savedType;
    private static float fov = 70F, roll;
    private static boolean thud;
    /** Onde a câmera estava (o plano 4 segue os dois com atraso). */
    @Nullable
    private static Vec3 follow;
    /** O ponto do encontro (o plano 5 fica parado ali). */
    @Nullable
    private static Vec3 anchor;
    /** (v0.7.104) A luta: o corte pro preto e quem vence. */
    private static int cut;
    /** (v0.7.105) Quando o Lookout3D fica deitado: pares [começo, fim]. */
    private static int[] downs = new int[0];
    /** (v0.7.105) O relógio da cena: o último tick que o servidor mandou e quando chegou (tick do cliente). */
    private static int syncT;
    private static long syncAt;
    /** O ponto fixo dos planos parados num lugar (a investida, o choque no ar), marcado no corte. */
    @Nullable
    private static Vec3 shotAnchor;
    private static boolean froggyWins;
    /** Os planos da luta (tick e qual, em ordem) e os ticks das pancadas. */
    private static int[] cueTicks = new int[0];
    private static byte[] cueShots = new byte[0];
    private static int[] impactTicks = new int[0];
    /** O plano da luta em que a câmera está (o atraso do "seguir" recomeça a cada corte). */
    private static int shotIdx = -1;
    /** O enquadramento do plano de lado agora (0 ou 1; muda = corte). */
    private static int sideVariant = -1;

    private DuelCamera() {
    }

    public static boolean active() {
        return active;
    }

    public static void onPacket(byte kind, int froggy, int lookout, long startTick, double cx, double cy, double cz, float fx, float fz,
                                int cutAt, boolean frogWins, int[] cues, byte[] shots, int[] impacts, int[] downTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (kind == com.froggydude.network.DuelPacket.END) {
            stop(mc);
            return;
        }
        if (kind == com.froggydude.network.DuelPacket.SYNC) {
            if (active && mc.level != null) {
                syncT = (int) startTick;
                syncAt = mc.level.getGameTime();
            }
            return;
        }
        syncT = 0;
        syncAt = mc.level != null ? mc.level.getGameTime() : 0L;
        downs = downTicks.clone();
        shotAnchor = null;
        froggyId = froggy;
        lookoutId = lookout;
        start = startTick;
        center = new Vec3(cx, cy, cz);
        fwd = new Vec3(fx, 0, fz).normalize();
        u = new Vec3(-fwd.z, 0, fwd.x);
        cut = cutAt;
        froggyWins = frogWins;
        int n = Math.min(cues.length, shots.length);
        cueTicks = java.util.Arrays.copyOf(cues, n);
        cueShots = java.util.Arrays.copyOf(shots, n);
        impactTicks = impacts.clone();
        shotIdx = -1;
        sideVariant = -1;
        thud = false;
        follow = null;
        anchor = null;
        active = true;
    }

    private static void stop(Minecraft mc) {
        if (!active) return;
        active = false;
        if (mc.player != null && mc.getCameraEntity() == cam) mc.setCameraEntity(mc.player);
        if (savedType != null) mc.options.setCameraType(savedType);
        savedType = null;
        fov = 70F;
        roll = 0F;
    }

    /**
     * (v0.7.105) O tempo da cena segue o SERVIDOR (o tick que ele manda a cada 5), andando no máximo 6 ticks na frente
     * do último: com o servidor lento (no celular), a câmera espera junto em vez de cortar antes da hora e deixar os
     * sons (que vêm do servidor) atrasados.
     */
    private static float t(Minecraft mc, float partial) {
        return syncT + Math.min(mc.level.getGameTime() - syncAt, 6L) + partial;
    }

    // ---------------------------------------------------------------- câmera

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            active = false;
            savedType = null;
            return;
        }
        float t = t(mc, event.renderTickTime);
        Entity f = mc.level.getEntity(froggyId);
        if (t > LookoutDuel.endAt(cut) + 40 || f == null && t < cut) {
            stop(mc);
            return;
        }
        if (cam == null || cam.level() != mc.level) {
            cam = new CutsceneCamera(ModEntityTypes.CUTSCENE_CAMERA.get(), mc.level);
            cam.setId(-91_7102);
        }
        if (savedType == null) savedType = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        if (f != null && t < cut) {
            Entity lookout = mc.level.getEntity(lookoutId);
            lockFacing(f, lookout, event.renderTickTime);
            place(mc, f, lookout, t, event.renderTickTime);
        }
        if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);
        if (!thud && t >= cut) {
            // o corte: some tudo, uma pancada seca no preto
            thud = true;
            mc.getSoundManager().stop();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_LAND, 0.55F, 0.9F));
        }
    }

    private static void place(Minecraft mc, Entity f, @Nullable Entity lookout, float t, float partial) {
        Vec3 fp = f.getPosition(partial);
        if (t < LookoutDuel.APPEAR + 4) fp = center.add(u.scale(-7.0D)); // debaixo do chão / subindo: o lugar onde surge
        Vec3 lp = lookout != null ? lookout.getPosition(partial) : center.add(u.scale(4));
        double lh = lookout != null ? lookout.getBbHeight() : 2.6D;
        Vec3 lookHead = lp.add(0, lh * 0.88D, 0);
        Vec3 pos, aim;
        float wantFov = 70F, wantRoll = 0F;
        double shake = 0D;
        int cue = cueAt(t);
        if (cue >= 0) {
            // (v0.7.104) a luta: o plano que o servidor marcou pra este momento
            if (cue != shotIdx) {
                shotIdx = cue;
                follow = null;
                shotAnchor = fp.lerp(lp, 0.5D);
            }
            Shot s = fightShot(cueShots[cue], t - cueTicks[cue], fp, f.getBbHeight(), lp, lh);
            pos = s.pos;
            aim = s.aim;
            wantFov = s.fov;
            wantRoll = s.roll;
            shake = s.shake;
        } else if (t < LookoutDuel.SHOT2) {
            // 1. aberto, do lado de quem assiste, andando de lado devagar: o caçador chegando
            double s = t / LookoutDuel.SHOT2;
            pos = center.subtract(fwd.scale(9.5D)).add(u.scale(-2.0D + 3.0D * s)).add(0, 2.2D - 0.3D * s, 0);
            aim = fp.lerp(lp, 0.6D).add(0, 1.2D, 0);
            wantFov = 62F;
        } else if (t < LookoutDuel.SHOT3) {
            // 2. baixo, atrás do ombro do sapo: ele surge; o Lookout3D lá na frente, vindo
            double s = (t - LookoutDuel.SHOT2) / (LookoutDuel.SHOT3 - LookoutDuel.SHOT2);
            pos = fp.subtract(u.scale(2.1D - 0.5D * s)).subtract(fwd.scale(0.95D)).add(0, 0.75D, 0);
            aim = lookHead.add(0, -0.3D, 0);
            wantFov = 58F;
            if (t >= LookoutDuel.APPEAR && t < LookoutDuel.APPEAR + 5) shake = 0.06D;
        } else if (t < LookoutDuel.SHOT4) {
            // 3. o uivo: atrás dele, baixo e de lado, olhando pro céu por cima da cabeça
            Vec3 left = new Vec3(u.z, 0, -u.x);
            double s = (t - LookoutDuel.SHOT3) / (LookoutDuel.SHOT4 - LookoutDuel.SHOT3);
            pos = fp.subtract(u.scale(1.5D + 0.3D * s)).add(left.scale(0.8D)).add(0, 0.35D, 0);
            aim = fp.add(u.scale(3.0D)).add(0, 6.5D - 2.0D * s, 0);
            wantFov = 66F;
            if (t >= LookoutDuel.HOWL && t < LookoutDuel.HOWL + 14) shake = 0.03D;
        } else if (t < LookoutDuel.SHOT5) {
            // 4. de lado, os dois no quadro, seguindo com atraso: a disparada
            Vec3 mid = fp.lerp(lp, 0.5D);
            double dist = Math.max(5.0D, fp.distanceTo(lp) * 0.62D);
            Vec3 want = mid.subtract(fwd.scale(dist)).add(0, 0.7D, 0);
            follow = follow == null ? want : follow.lerp(want, 0.15D);
            pos = follow;
            aim = mid.add(0, 1.0D, 0);
            wantFov = 74F;
            shake = t >= LookoutDuel.RUN ? 0.03D : 0D;
        } else {
            // 5. o golpe: parada onde eles se encontram, fechando; treme no impacto
            if (anchor == null) anchor = fp.lerp(lp, 0.5D);
            pos = anchor.subtract(fwd.scale(3.4D)).subtract(u.scale(0.6D)).add(0, 0.95D, 0);
            aim = fp.lerp(lookHead, 0.5D).add(0, 0.2D, 0);
            float k = Mth.clamp((t - LookoutDuel.IMPACT) / 6F, 0F, 1F);
            wantFov = t < LookoutDuel.IMPACT ? 64F - 8F * (t - LookoutDuel.SHOT5) / (LookoutDuel.IMPACT - LookoutDuel.SHOT5)
                    : 56F + 10F * k;
            if (t >= LookoutDuel.IMPACT) shake = 0.14D * (1D - Mth.clamp((t - LookoutDuel.IMPACT) / 10D, 0D, 1D));
        }
        // cada pancada da luta: treme e dá um soco de zoom
        shake = Math.max(shake, impactShake(t));
        wantFov -= impactKick(t);
        if (shake > 0D) {
            double k = t * 2.3D;
            pos = pos.add(Math.sin(k * 7.1D) * shake, Math.sin(k * 9.3D + 1D) * shake, Math.cos(k * 8.7D) * shake);
        }
        // sem atravessar parede
        var hit = mc.level.clip(new ClipContext(aim, pos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() == HitResult.Type.BLOCK) pos = hit.getLocation().add(aim.subtract(pos).normalize().scale(0.2D));
        fov = wantFov;
        roll = wantRoll;
        Vec3 d = aim.subtract(pos);
        float yawDeg = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        cam.setPos(pos.x, pos.y - cam.getEyeHeight(), pos.z);
        cam.xo = cam.xOld = cam.getX();
        cam.yo = cam.yOld = cam.getY();
        cam.zo = cam.zOld = cam.getZ();
        cam.setYRot(yawDeg);
        cam.setXRot(pitch);
        cam.yRotO = yawDeg;
        cam.xRotO = pitch;
    }

    /** O plano da luta valendo em t (o último marcado até agora), ou -1 antes do primeiro (ainda o começo). */
    private static int cueAt(float t) {
        int found = -1;
        for (int i = 0; i < cueTicks.length && cueTicks[i] <= t; i++) found = i;
        return found;
    }

    private record Shot(Vec3 pos, Vec3 aim, float fov, float roll, double shake) {
    }

    /**
     * (v0.7.104) Um plano da luta, como no vídeo de referência. A câmera fica sempre do lado de quem assiste (-fwd),
     * sem cruzar o eixo: o sapo na esquerda da tela, o Lookout3D na direita, em todos os planos.
     *
     * @param since ticks desde o corte pra este plano (o movimento lento dentro dele)
     */
    private static Shot fightShot(byte shot, float since, Vec3 fp, double fh, Vec3 lp, double lh) {
        Vec3 mid = fp.lerp(lp, 0.5D);
        double sep = Math.sqrt((lp.x - fp.x) * (lp.x - fp.x) + (lp.z - fp.z) * (lp.z - fp.z));
        Vec3 win = froggyWins ? fp : lp, lose = froggyWins ? lp : fp;
        double winH = froggyWins ? fh : lh;
        // do vencedor pro perdedor (o perdedor cai pra longe dele)
        Vec3 away = froggyWins ? u : u.scale(-1D);
        float ease = Mth.clamp(since / 10F, 0F, 1F);
        switch (shot) {
            case SHOT_OTS_FROGGY -> {
                // por cima do ombro do sapo, baixo: o Lookout3D lá na frente; chega um pouco mais perto
                Vec3 pos = fp.subtract(u.scale(1.7D - Math.min(0.6D, since * 0.03D))).subtract(fwd.scale(0.85D))
                        .add(0, fh * 0.72D, 0);
                return new Shot(pos, lp.add(0, lh * 0.62D, 0), 58F, 0F, 0D);
            }
            case SHOT_OTS_LOOKOUT -> {
                // por cima do ombro do Lookout3D: o sapo vindo de frente pra câmera (a referência, 8-10 s)
                Vec3 pos = lp.add(u.scale(2.8D - Math.min(0.6D, since * 0.03D))).subtract(fwd.scale(1.5D))
                        .add(0, lh * 0.95D, 0);
                return new Shot(pos, fp.add(0, fh * 0.7D, 0), 60F, 0F, 0D);
            }
            case SHOT_LOW -> {
                // o ko: rente ao chão, de lado, o corpo caindo; a câmera tomba um pouco
                Vec3 pos = lose.subtract(fwd.scale(2.4D)).subtract(away.scale(0.6D)).add(0, 0.22D, 0);
                Vec3 aim = lose.add(away.scale(froggyWins ? 1.0D : 0.3D)).add(0, 0.45D, 0);
                double shake = since < 6F ? 0.08D * (1D - since / 6D) : 0D;
                return new Shot(pos, aim, 74F, 9F * ease, shake);
            }
            case SHOT_PIN -> {
                // de baixo, além da cabeça de quem está no chão, olhando pro vencedor em cima (a referência, 39-42 s);
                // o corpo deitado fica embaixo, na frente (antes a câmera caía dentro dele)
                double loseH = froggyWins ? lh : fh;
                Vec3 pos = lose.add(away.scale(loseH + 0.7D)).subtract(fwd.scale(1.2D)).add(0, 0.3D + since * 0.004D, 0);
                return new Shot(pos, win.add(0, winH * 0.9D, 0), 76F, -4F * ease, 0D);
            }
            case SHOT_HERO -> {
                // o vencedor sozinho: baixo, na frente e de lado, girando devagar em volta dele; o zoom fecha
                Vec3 face = away; // ele olha pra onde o perdedor está
                double ang = Math.toRadians(55D + since * 0.5D);
                Vec3 dir = face.scale(Math.cos(ang)).add(fwd.scale(-Math.sin(ang)));
                Vec3 pos = win.add(dir.scale(3.3D)).add(0, 0.55D, 0);
                return new Shot(pos, win.add(0, winH * 0.85D, 0), 60F - 6F * Mth.clamp(since / 60F, 0F, 1F), 0F, 0D);
            }
            case SHOT_WIDE -> {
                // aberto, de longe, acompanhando o voo de quem apanhou (a referência, 18-19 s)
                double dist = Mth.clamp(sep * 0.55D + 6.0D, 9.0D, 16.0D);
                double top = Math.max(fp.y, lp.y);
                Vec3 want = mid.subtract(fwd.scale(dist)).add(0, 2.0D + (top - Math.min(fp.y, lp.y)) * 0.3D, 0);
                follow = follow == null ? want : follow.lerp(want, 0.14D);
                return new Shot(follow, new Vec3(mid.x, top + 1.0D, mid.z), 58F, 0F, 0D);
            }
            case SHOT_CLOSE_FROGGY -> {
                // close da cara dele, de frente e um pouco de lado, chegando devagar (a referência, 9-10 s e 22-23 s)
                // (curvado na pose de guarda a cabeça vem ~0,4 bloco pra frente: a câmera fica mais longe e mira ali)
                Vec3 face = fp.add(u.scale(0.3D)).add(0, fh * 0.78D, 0);
                Vec3 pos = face.add(u.scale(1.9D - Math.min(0.4D, since * 0.012D))).subtract(fwd.scale(0.45D));
                return new Shot(pos, face, 50F, 5F * ease, 0D);
            }
            case SHOT_CLOSE_LOOKOUT -> {
                Vec3 face = lp.add(0, lh * 0.86D, 0);
                Vec3 pos = face.subtract(u.scale(1.9D - Math.min(0.4D, since * 0.012D))).subtract(fwd.scale(0.45D));
                return new Shot(pos, face, 50F, -5F * ease, 0D);
            }
            case SHOT_DOWN_FROGGY -> {
                // rente ao chão, a cara de quem caiu, a câmera tombada (a referência, 20-21 s)
                Vec3 pos = fp.subtract(fwd.scale(1.5D)).subtract(u.scale(0.4D)).add(0, 0.3D, 0);
                return new Shot(pos, fp.add(0, 0.35D, 0), 62F, 22F, 0D);
            }
            case SHOT_DOWN_LOOKOUT -> {
                // ele deitado de costas, a cabeça pra longe do sapo
                Vec3 head = lp.add(u.scale(lh * 0.8D)).add(0, 0.3D, 0);
                Vec3 pos = head.subtract(fwd.scale(1.6D)).add(u.scale(0.7D)).add(0, 0.05D, 0);
                return new Shot(pos, head, 62F, -22F, 0D);
            }
            case SHOT_CHARGE -> {
                // parada baixa ao lado do caminho: ele vem galopando e passa rente (a referência, 31-32 s)
                Vec3 a = shotAnchor != null ? shotAnchor : mid;
                Vec3 pos = a.subtract(fwd.scale(1.5D)).add(0, 0.45D, 0);
                return new Shot(pos, fp.add(0, 0.9D, 0), 74F, 0F, 0D);
            }
            case SHOT_AIR -> {
                // de baixo, olhando pra cima: os dois se chocando no ar (a referência, 36-38 s)
                Vec3 a = shotAnchor != null ? shotAnchor : mid;
                Vec3 pos = a.subtract(fwd.scale(3.2D)).subtract(u.scale(0.5D)).add(0, 0.25D, 0);
                Vec3 aim = new Vec3(mid.x, Math.max(fp.y, lp.y) + 1.4D, mid.z);
                return new Shot(pos, aim, 74F, 4F, 0D);
            }
            case SHOT_SKY_UP -> {
                // do chão, do lado de quem está caído, olhando pro céu: o sapo vindo lá de cima
                Vec3 pos = lose.add(away.scale(0.8D)).subtract(fwd.scale(0.9D)).add(0, 0.3D, 0);
                return new Shot(pos, win.add(0, winH * 0.5D, 0), 76F, 0F, 0D);
            }
            default -> {
                // SHOT_SIDE, em dois enquadramentos que se alternam a cada plano e a cada ~2 s dentro de um plano longo
                // (a referência corta a cada ~2 s): de lado à altura do peito, ou baixo de três quartos do lado do sapo
                int variant = (shotIdx + (int) (since / 45F)) & 1;
                if (variant != sideVariant) {
                    sideVariant = variant;
                    follow = null; // corte seco, sem deslizar de um pro outro
                }
                double dist = Mth.clamp(sep * 0.55D + 2.2D, 3.8D, 10.0D);
                Vec3 want, aimAt;
                if (variant == 0) {
                    want = mid.subtract(fwd.scale(dist)).add(u.scale((since % 45F) * 0.012D)).add(0, 0.9D, 0);
                    aimAt = mid.add(0, 1.15D, 0);
                } else {
                    want = mid.subtract(fwd.scale(dist * 0.8D)).subtract(u.scale(sep * 0.45D + 1.0D)).add(0, 0.35D, 0);
                    aimAt = mid.add(u.scale(0.4D)).add(0, 1.3D, 0);
                }
                follow = follow == null ? want : follow.lerp(want, 0.18D);
                return new Shot(follow, aimAt, variant == 0 ? 66F : 62F, 0F, 0D);
            }
        }
    }

    /** Treme por ~0,45 s depois de cada pancada (a mais recente manda). */
    private static double impactShake(float t) {
        double s = 0D;
        for (int i : impactTicks) {
            float d = t - i;
            if (d >= 0F && d < 9F) s = Math.max(s, 0.17D * (1D - d / 9D));
        }
        return s;
    }

    /** O soco de zoom de cada pancada: fecha ~7° na hora e volta em 0,25 s. */
    private static float impactKick(float t) {
        float k = 0F;
        for (int i : impactTicks) {
            float d = t - i;
            if (d >= 0F && d < 5F) k = Math.max(k, 7F * (1F - d / 5F));
        }
        return k;
    }

    /**
     * Os dois de frente um pro outro, aqui no cliente também: corpo, cabeça e os valores de antes (sem o giro
     * interpolado de quando a criatura nasce, e sem o mod do Lookout3D virar ele pra quem joga).
     */
    private static void lockFacing(Entity f, @Nullable Entity lookout, float partial) {
        if (lookout == null || lookout.isRemoved()) return;
        Vec3 d = f.getPosition(partial).subtract(lookout.getPosition(partial));
        if (d.x * d.x + d.z * d.z < 1.0E-4D) return;
        float toFroggy = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
        lock(lookout, toFroggy);
        lock(f, toFroggy + 180F);
    }

    private static void lock(Entity e, float yaw) {
        yaw = Mth.wrapDegrees(yaw);
        e.setYRot(yaw);
        e.yRotO = yaw;
        if (e instanceof net.minecraft.world.entity.LivingEntity le) {
            le.yBodyRot = yaw;
            le.yBodyRotO = yaw;
            le.yHeadRot = yaw;
            le.yHeadRotO = yaw;
        }
    }

    @SubscribeEvent
    public static void onClientTickEnd(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity f = mc.level.getEntity(froggyId);
        if (f != null && t(mc, 0F) < cut) lockFacing(f, mc.level.getEntity(lookoutId), 1F);
    }

    // ---------------------------------------------------------------- (v0.7.104) o Lookout3D deitado no ko

    /** O ângulo do tombo do Lookout3D agora (0 = em pé, 90 = deitado de costas, longe do sapo), ou -1 = não mexe. */
    private static float laidAngle(float t) {
        if (!active) return -1F;
        float best = -1F;
        for (int i = 0; i + 1 < downs.length; i += 2) {
            int a = downs[i], b = downs[i + 1];
            if (t < a || t > b + 10) continue;
            float k = Mth.clamp((t - a) / 7F, 0F, 1F);
            float ang = 90F * k * k; // cai acelerando, como um corpo
            if (t > b) ang *= 1F - Mth.clamp((t - b) / 10F, 0F, 1F); // levanta em 0,5 s
            best = Math.max(best, ang);
        }
        return best;
    }

    /** Onde o Lookout3D estava antes de sair do desenho normal neste quadro (x, y, z, xOld, yOld, zOld). */
    @Nullable
    private static double[] laidSaved;
    @Nullable
    private static Entity laidEntity;
    /** O renderer dele deu erro desenhado por nós: sem o tombo até o jogo fechar. */
    private static boolean laidFailed;

    /**
     * O mod do Lookout3D desenha a criatura com um renderer próprio (nem o das criaturas do Minecraft nem o do GeckoLib),
     * então não dá pra girar o desenho dele por evento. No ko: antes das criaturas serem desenhadas ele sai do lugar
     * (bem pra baixo, fora da tela) e, depois delas, a gente desenha ele de novo com o renderer dele, deitado de costas:
     * girado em volta do eixo "pra frente" (no chão, de lado pra câmera), a cabeça pra longe do sapo (+u). Vale pra
     * qualquer renderer (o husk do teste também).
     */
    @SubscribeEvent
    public static void onRenderStage(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        if (!active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var stage = event.getStage();
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            Entity e = mc.level.getEntity(lookoutId);
            if (e == null || laidFailed || laidAngle(t(mc, event.getPartialTick())) < 0F) return;
            laidSaved = new double[] {e.getX(), e.getY(), e.getZ(), e.xOld, e.yOld, e.zOld};
            laidEntity = e;
            e.setPosRaw(e.getX(), e.getY() - 4096D, e.getZ());
            e.yOld -= 4096D;
        } else if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES && laidSaved != null) {
            Entity e = laidEntity;
            double[] v = laidSaved;
            laidSaved = null;
            laidEntity = null;
            if (e == null) return;
            e.setPosRaw(v[0], v[1], v[2]);
            e.xOld = v[3];
            e.yOld = v[4];
            e.zOld = v[5];
            float partial = event.getPartialTick();
            float ang = laidAngle(t(mc, partial));
            if (ang < 0F || e.isRemoved()) return;
            Vec3 cam = event.getCamera().getPosition();
            var ps = event.getPoseStack();
            var buffers = mc.renderBuffers().bufferSource();
            var dispatcher = mc.getEntityRenderDispatcher();
            @SuppressWarnings("unchecked")
            var renderer = (net.minecraft.client.renderer.entity.EntityRenderer<Entity>) dispatcher.getRenderer(e);
            ps.pushPose();
            ps.translate(Mth.lerp(partial, e.xOld, e.getX()) - cam.x, Mth.lerp(partial, e.yOld, e.getY()) - cam.y + 0.12D * ang / 90D,
                    Mth.lerp(partial, e.zOld, e.getZ()) - cam.z);
            ps.mulPose(new org.joml.Quaternionf().rotateAxis(ang * Mth.DEG_TO_RAD, (float) fwd.x, 0F, (float) fwd.z));
            try {
                renderer.render(e, Mth.lerp(partial, e.yRotO, e.getYRot()), partial, ps, buffers, dispatcher.getPackedLightCoords(e, partial));
            } catch (RuntimeException ex) {
                // o renderer de outro mod pode não gostar de ser chamado fora de hora: desliga o tombo (ele volta a ser
                // desenhado em pé pelo jogo), mas não derruba o jogo
                laidFailed = true;
            } finally {
                ps.popPose();
                buffers.endBatch();
            }
        }
    }

    // ---------------------------------------------------------------- controle e tela

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !active) return;
        Minecraft mc = Minecraft.getInstance();
        KeyMapping[] keys = {mc.options.keyInventory, mc.options.keyDrop, mc.options.keySwapOffhand,
                mc.options.keyTogglePerspective, mc.options.keyPickItem, mc.options.keyAttack, mc.options.keyUse,
                mc.options.keyAdvancements};
        for (KeyMapping k : keys) {
            while (k.consumeClick()) {
                // engole
            }
        }
        for (KeyMapping k : mc.options.keyHotbarSlots) {
            while (k.consumeClick()) {
                // engole
            }
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!active) return;
        Input in = event.getInput();
        in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
        in.forwardImpulse = 0F;
        in.leftImpulse = 0F;
    }

    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (!active) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    /** (v0.7.104) Sem nome em cima dos dois na cena (com a câmera colada no Lookout3D deitado, o nome enchia a tela). */
    @SubscribeEvent
    public static void onNameTag(net.minecraftforge.client.event.RenderNameTagEvent event) {
        if (active && (event.getEntity().getId() == lookoutId || event.getEntity().getId() == froggyId)) {
            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (active) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (active && event.getEntity() == Minecraft.getInstance().player) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        // o chat fica (o "entrou no jogo" de quando ele surge, como na entrada dele)
        if (active && !OVERLAY_ID.equals(event.getOverlay().id())
                && !net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CHAT_PANEL.id().equals(event.getOverlay().id())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        if (active && Minecraft.getInstance().getCameraEntity() == cam) event.setRoll(event.getRoll() + roll);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (active && event.usedConfiguredFov() && Minecraft.getInstance().getCameraEntity() == cam) event.setFOV(fov);
    }

    /** As faixas pretas, o preto do corte e o título (ClientModEvents, overlay "cutscene"). */
    public static void renderOverlay(GuiGraphics gfx, float partial, int w, int h) {
        if (!active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float t = t(mc, partial);
        float in = Mth.clamp(t / 12F, 0F, 1F);
        int bar = (int) (h * 0.11F * (in * in * (3F - 2F * in)));
        if (bar > 0) {
            gfx.fill(0, 0, w, bar, 0xFF000000);
            gfx.fill(0, h - bar, w, h, 0xFF000000);
        }
        float black = 1F - Mth.clamp(t / 8F, 0F, 1F);
        if (t >= cut) black = 1F;
        if (black > 0.004F) gfx.fill(0, 0, w, h, ((int) (Mth.clamp(black, 0F, 1F) * 255F) << 24));
        int titleAt = LookoutDuel.titleAt(cut), titleEnd = LookoutDuel.titleEnd(cut);
        if (t >= titleAt && t < titleEnd) {
            float a = Math.min(Mth.clamp((t - titleAt) / 8F, 0F, 1F), Mth.clamp((titleEnd - t) / 8F, 0F, 1F));
            int alpha = Math.max(5, (int) (a * 255F)) << 24;
            var pose = gfx.pose();
            pose.pushPose();
            pose.translate(w / 2F, h / 2F - 14F, 0F);
            pose.scale(2.4F, 2.4F, 1F);
            Component title = Component.translatable("froggydude.duel.title");
            gfx.drawString(mc.font, title, -mc.font.width(title) / 2, -4, 0xE01010 | alpha, false);
            pose.popPose();
            if (t >= titleAt + 14) {
                // (v0.7.104) quem venceu, no lugar do "continua..."
                Component more = Component.translatable(froggyWins ? "froggydude.duel.winner.froggy" : "froggydude.duel.winner.lookout");
                float a2 = Math.min(a, Mth.clamp((t - titleAt - 14) / 8F, 0F, 1F));
                pose.pushPose();
                pose.translate(w / 2F, h / 2F + 20F, 0F);
                pose.scale(1.5F, 1.5F, 1F);
                gfx.drawString(mc.font, more, -mc.font.width(more) / 2, -4,
                        0xFFFFFF | (Math.max(5, (int) (a2 * 255F)) << 24), false);
                pose.popPose();
            }
        }
    }
}
