/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.trapaca;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * (v0.7.85, LM 26/11 e 29/11) A tela dos mods de trapaça: preta, só o texto do LM em vermelho, grande. Nenhum botão,
 * não sai com Esc, e nenhuma outra tela do jogo passa na frente (TrapacaClient). Fechar o jogo continua funcionando.
 */
public class TrapacaScreen extends Screen {

    /**
     * O texto do LM, palavra por palavra ("Odeio trapaças, que tal jogar limpo? Humano."), com o "Humano." embaixo. (v0.7.86,
     * LM 30/11: "pelo idioma do jogo") Quem joga em português vê a frase dele; em outro idioma, em inglês ("I hate
     * cheating, how about playing fair? / Human."): froggydude.trapaca.* nos arquivos de idioma.
     */
    private static final Component[] LINHAS = {
            Component.translatable("froggydude.trapaca.linha1"),
            Component.translatable("froggydude.trapaca.linha2")};
    private static final int VERMELHO = 0xFFD01818;

    public TrapacaScreen() {
        super(Component.empty());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, this.width, this.height, 0xFF000000);
        // grande: 2x (1,5x em tela estreita), quebrando a linha se não couber (celular em pé)
        float scale = this.width >= 300 ? 2.0F : 1.5F;
        int maxW = Math.max(60, (int) ((this.width - 24) / scale));
        List<FormattedCharSequence> linhas = new ArrayList<>();
        for (Component c : LINHAS) linhas.addAll(this.font.split(c, maxW));
        float w = this.width / scale;
        float h = this.height / scale;
        int lineH = 11;
        float y = (h - linhas.size() * lineH - 4) / 2.0F;
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1.0F);
        for (int i = 0; i < linhas.size(); i++) {
            FormattedCharSequence l = linhas.get(i);
            // o "Humano." um pouco mais embaixo, como assinatura
            float extra = i == linhas.size() - 1 && linhas.size() > 1 ? 4 : 0;
            g.drawString(this.font, l, Math.round((w - this.font.width(l)) / 2.0F), Math.round(y + i * lineH + extra),
                    VERMELHO, false);
        }
        g.pose().popPose();
    }

    @Override
    public void tick() {
        // só a mensagem: a música do menu (que entra depois de um tempo) não toca por trás
        if (this.minecraft != null) this.minecraft.getMusicManager().stopPlaying();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}
