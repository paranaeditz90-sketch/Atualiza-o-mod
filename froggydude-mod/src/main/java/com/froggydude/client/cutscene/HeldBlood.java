/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.cutscene;

import com.froggydude.client.gore.BodyStains;
import com.froggydude.client.gore.BodyStains.Region;
import com.froggydude.crossover.LookoutHeld;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * (v0.7.106, LM 13/12) Cada golpe do teste FroggyDude x Lookout3D suja o corpo de quem apanhou no lugar certo: soco na
 * cara suja a cara, pisão suja o peito, o chão da batida suja as costas, o ombro de onde saiu o braço jorra. Quanto
 * mais forte o golpe, mais sangue (e o nível de gore multiplica, BodyStains).
 *
 * Tudo pelo relógio do golpe (o mesmo que anima os dois), sem mensagem nova do servidor: o mesmo golpe dá o mesmo
 * sangue em todo mundo que está vendo.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HeldBlood {

    /** Por sapo: o número do golpe e até onde (tick) o sangue já saiu. */
    private static final Map<Integer, float[]> DONE = new HashMap<>();
    private static final float[] SQUEEZES = {24F, 40F, 56F, 72F, 88F};

    private HeldBlood() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            if (mc.level == null) DONE.clear();
            return;
        }
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof FroggydudeEntity f)) continue;
            int move = f.heldMove();
            if (move == 0) {
                DONE.remove(f.getId());
                continue;
            }
            float t = f.heldTime(0F);
            float[] d = DONE.get(f.getId());
            if (d == null || d[0] != f.heldSerial()) {
                d = new float[] {f.heldSerial(), -1F};
                DONE.put(f.getId(), d);
            }
            Entity other = mc.level.getEntity(f.heldBy());
            // o Minecraft perde o giro de quem vira e logo anda (o pacote de posição corta a volta no meio): o corpo dele ficava uns 50
            // graus torto o golpe inteiro. A cabeça chega certa: o corpo vai com ela (no golpe os dois apontam sempre pro mesmo lado)
            if (other instanceof net.minecraft.world.entity.LivingEntity l) {
                l.setYRot(l.yHeadRot);
                l.yRotO = l.yBodyRotO = l.yHeadRotO;
                l.yBodyRot = l.yHeadRot;
            }
            if (t <= d[1]) continue;
            hits(f, other, move, d[1], t);
            d[1] = t;
        }
    }

    private static boolean in(float h, float from, float to) {
        return h > from && h <= to;
    }

    /** Os golpes que caíram entre from (fora) e to (dentro). */
    private static void hits(FroggydudeEntity f, Entity other, int move, float from, float to) {
        switch (move) {
            case LookoutHeld.STOMP -> {
                for (float h : HeldPose.STOMP_HITS) if (in(h, from, to)) BodyStains.splash(f, Region.CHEST, 0.45F);
            }
            case LookoutHeld.PIN -> {
                float[] hs = HeldPose.PIN_HITS;
                for (int i = 0; i < hs.length; i++) {
                    if (!in(hs[i], from, to)) continue;
                    boolean last = i == hs.length - 1;
                    BodyStains.splash(f, Region.FACE, last ? 1.3F : 0.3F);
                    if (last) BodyStains.splash(f, Region.CHEST, 0.6F);
                }
            }
            case LookoutHeld.POWERHOLD -> {
                for (float h : SQUEEZES) if (in(h, from, to)) BodyStains.splash(f, Region.CHEST, 0.25F);
                if (in(106F, from, to)) {
                    BodyStains.splash(f, Region.CHEST, 1.0F);
                    BodyStains.splash(f, Region.BACK, 0.9F);
                    BodyStains.splash(f, Region.FACE, 0.5F);
                }
            }
            case LookoutHeld.BARRAGE -> {
                float[] hs = HeldPose.BARRAGE_HITS;
                for (int i = 0; i < hs.length; i++) {
                    if (!in(hs[i], from, to)) continue;
                    boolean last = i == hs.length - 1;
                    BodyStains.splash(f, last || i % 2 == 0 ? Region.FACE : Region.CHEST, last ? 1.1F : 0.35F);
                }
            }
            case LookoutHeld.SHOTGUN -> {
                if (in(LookoutHeld.GUN_LAST, from, to)) {
                    BodyStains.splash(f, Region.CHEST, 1.4F);
                    BodyStains.splash(f, Region.FACE, 0.9F);
                    BodyStains.splash(f, Region.BACK, 1.2F);
                }
            }
            case LookoutHeld.SLAM -> {
                if (in(48F, from, to)) {
                    BodyStains.splash(f, Region.BACK, 1.3F);
                    BodyStains.splash(f, Region.HEAD, 0.7F);
                }
            }
            case LookoutHeld.SWING -> {
                float[] hs = HeldPose.SWING_HITS;
                for (int i = 0; i < hs.length; i++) {
                    if (in(hs[i], from, to)) BodyStains.splash(f, i % 2 == 0 ? Region.BACK : Region.CHEST, 0.7F);
                }
            }
            case LookoutHeld.MARRETA -> {
                if (other == null) return;
                int[] hs = LookoutHeld.SMASH_HIT_TICKS;
                for (int i = 0; i < hs.length; i++) {
                    if (!in(LookoutHeld.SMASH_START + hs[i], from, to)) continue;
                    boolean last = i == hs.length - 1;
                    BodyStains.splash(other, Region.CHEST, last ? 1.2F : 0.35F);
                    if (last) BodyStains.splash(other, Region.FACE, 0.5F);
                    // o sangue de quem apanha volta nos punhos de quem bate (depois dos primeiros socos)
                    if (i >= 3) {
                        BodyStains.splash(f, Region.RIGHT_ARM, 0.12F);
                        BodyStains.splash(f, Region.LEFT_ARM, 0.12F);
                    }
                }
            }
            case LookoutHeld.LINGUA -> {
                if (other == null) return;
                if (in(LookoutHeld.TONGUE_HIT, from, to)) BodyStains.splash(other, Region.CHEST, 0.3F);
                if (in(LookoutHeld.RIP_BITE, from, to)) BodyStains.splash(other, Region.LEFT_SHOULDER, 0.9F);
                if (in(LookoutHeld.RIP_TEAR, from, to)) {
                    BodyStains.splash(other, Region.LEFT_SHOULDER, 2.0F);
                    BodyStains.splash(other, Region.CHEST, 0.8F);
                    BodyStains.splash(f, Region.FACE, 0.5F);
                    BodyStains.splash(f, Region.CHEST, 0.4F);
                }
                // o ombro jorrando: escorre pelo peito e pelo lado
                for (int k = 1; k <= 8; k++) {
                    int h = LookoutHeld.RIP_TEAR + 4 * k;
                    if (in(h, from, to)) BodyStains.splash(other, k % 2 == 0 ? Region.CHEST : Region.LEFT_SHOULDER, 0.3F);
                }
            }
            case LookoutHeld.MORDIDA -> {
                if (other == null) return;
                for (int b : LookoutHeld.BITES) {
                    if (!in(b + 6, from, to)) continue;
                    BodyStains.splash(other, Region.FACE, 0.6F);
                    BodyStains.splash(other, Region.CHEST, 0.3F);
                    BodyStains.splash(f, Region.FACE, 0.2F);
                }
            }
            default -> {
            }
        }
    }
}
