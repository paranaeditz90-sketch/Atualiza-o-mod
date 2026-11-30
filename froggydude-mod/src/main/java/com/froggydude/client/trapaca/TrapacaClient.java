/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.trapaca;

import com.froggydude.client.porte.PorteScreen;
import com.froggydude.init.ModEntityTypes;
import com.froggydude.integrity.Integridade;
import com.froggydude.integrity.ModsDeTrapaca;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * (v0.7.85) Mod de trapaça instalado ({@link ModsDeTrapaca}): toda tela que o jogo for abrir (a tela inicial, o menu de
 * pausa, a de outro mod) vira a {@link TrapacaScreen}, e sem tela nenhuma ela volta. Igual ao anti-porte (PorteClient),
 * roda por último (LOWEST). O anti-porte vem antes: mod alterado mostra a tela do código primeiro.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TrapacaClient {

    private TrapacaClient() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenOpening(ScreenEvent.Opening event) {
        Screen next = event.getNewScreen();
        if (next instanceof TrapacaScreen || next instanceof PorteScreen || !ModsDeTrapaca.bloqueia()) return;
        event.setNewScreen(new TrapacaScreen());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null && mc.getOverlay() == null && !Integridade.travado() && ModsDeTrapaca.bloqueia()) {
            mc.setScreen(new TrapacaScreen());
        }
    }
}
