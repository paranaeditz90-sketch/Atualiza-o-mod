/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.cutscene;

import com.froggydude.entity.FroggyState;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * (v0.7.94, LM 30/11: "adicione um leve blur enquanto ele faz o movimento de ondas até chegar no player") O borrão de
 * movimento no mergulho da raiva do céu: o mesmo efeito da cena de morte e da raiva 2 (CinematicCamera, só borra o que se
 * mexe: ele), fraco.
 * <p>
 * Ligar o efeito trava a tela um instante (~0,6 s no PC da nuvem; Rage2Blur). Por isso ele liga quando chega o aviso
 * "RUN FOR YOUR LIFE" (SkyRageClient, 1,2 s antes do mergulho, com ele parado lá no alto), com força zero, e só borra
 * enquanto ele mergulha. Só pra quem recebeu o aviso (quem matou e quem está perto); quem só vê de longe, sem borrão.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SkyDiveBlur {

    /** Quanto do quadro anterior entra no que se mexe (a raiva 2, "quase imperceptível", usa 0,2; a cena de morte, 0,35). */
    static final float BLUR_MIX = 0.25F;
    /** Até quando (relógio de verdade) o efeito fica carregado depois do aviso. */
    private static long armedUntil = -1L;
    private static boolean on;
    private static boolean diving;

    private SkyDiveBlur() {
    }

    /** Chegou o aviso "RUN FOR YOUR LIFE": o mergulho vem daqui a pouco ({@code ticks} = a pausa e o grito). */
    public static void arm(int ticks) {
        armedUntil = Util.getMillis() + Math.max(1000L, ticks * 50L + 1500L);
    }

    static boolean active() {
        return on;
    }

    /** A força do borrão agora: zero com ele parado lá em cima (o efeito só está carregado), forte só no mergulho. */
    static float mix() {
        return diving ? BLUR_MIX : 0F;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            armedUntil = -1L;
            on = false;
            diving = false;
            return;
        }
        boolean other = CinematicCamera.active() || GrabCamera.active() || Rage2Blur.active();
        boolean armed = Util.getMillis() < armedUntil;
        boolean dive = false;
        if (armed) {
            for (FroggydudeEntity f : mc.level.getEntitiesOfClass(FroggydudeEntity.class, mc.player.getBoundingBox().inflate(96D))) {
                if (f.getFroggyState() == FroggyState.SKY_DIVE) {
                    dive = true;
                    break;
                }
            }
        }
        diving = dive;
        if (armed && !other) {
            CinematicCamera.blurOn(mc);
            on = true;
        } else if (on) {
            on = false;
            diving = false;
            if (!other) CinematicCamera.blurOff(mc);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        armedUntil = -1L;
        on = false;
        diving = false;
    }
}
