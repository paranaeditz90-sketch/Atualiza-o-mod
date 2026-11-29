/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.porte;

import com.froggydude.init.ModEntityTypes;
import com.froggydude.integrity.Integridade;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * (v0.7.75) Mod alterado e instalação não liberada: toda tela que o jogo for abrir (a tela inicial, o menu de pausa,
 * outra tela de outro mod) vira a {@link PorteScreen}, e sem tela nenhuma ela volta. Roda por último (LOWEST), depois de
 * qualquer outro mod que troque telas. Não mexe em mais nada: fechar o jogo funciona.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PorteClient {

    private PorteClient() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof PorteScreen || !Integridade.travado()) return;
        event.setNewScreen(new PorteScreen());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null && mc.getOverlay() == null && Integridade.travado()) mc.setScreen(new PorteScreen());
    }
}
