/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client.porte;

import com.froggydude.integrity.Integridade;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * (v0.7.75, LM 29/11) A tela do mod alterado: preta, só o texto bem apagado e o campo do código. Não sai com Esc e
 * nenhuma outra tela do jogo passa na frente ({@link PorteClient}); com o código certo, esta instalação fica liberada e o
 * jogo segue. Fechar o jogo continua funcionando normalmente.
 */
public class PorteScreen extends Screen {

    /** O texto do LM, palavra por palavra. */
    private static final Component TEXTO = Component.literal(
            "Se eu fosse você, eu pedia permissão para o criador do mod para continuar o porte...");
    /** Bem apagado: cinza-escuro no preto. */
    private static final int COR_TEXTO = 0xFF3C3C3C;
    private static final int COR_ERRO = 0xFF4A1A1A;

    private EditBox campo;
    private int erroTicks;

    public PorteScreen() {
        super(Component.empty());
    }

    @Override
    protected void init() {
        int w = 120;
        campo = new EditBox(this.font, this.width / 2 - w / 2 - 12, this.height / 2 + 14, w, 16, Component.empty());
        campo.setMaxLength(32);
        campo.setTextColor(0x8A8A8A);
        campo.setHint(Component.literal("código").withStyle(s -> s.withColor(0x2E2E2E)));
        this.addRenderableWidget(campo);
        // no celular o "enter" do teclado da tela às vezes não chega: o botãozinho do lado faz o mesmo
        this.addRenderableWidget(Button.builder(Component.literal(">"), b -> tentar())
                .bounds(this.width / 2 + w / 2 - 8, this.height / 2 + 13, 20, 18).build());
        this.setInitialFocus(campo);
    }

    private void tentar() {
        if (campo == null || campo.getValue().isBlank()) return;
        if (Integridade.confere(campo.getValue())) {
            Integridade.liberar();
            this.minecraft.setScreen(this.minecraft.level == null ? new TitleScreen() : null);
            return;
        }
        campo.setValue("");
        erroTicks = 40;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            tentar();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void tick() {
        if (campo != null) campo.tick();
        if (erroTicks > 0) erroTicks--;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, this.width, this.height, 0xFF000000);
        List<FormattedCharSequence> linhas = this.font.split(TEXTO, Math.min(this.width - 40, 300));
        int y = this.height / 2 - 12 - linhas.size() * 10;
        for (FormattedCharSequence l : linhas) {
            g.drawString(this.font, l, (this.width - this.font.width(l)) / 2, y, COR_TEXTO, false);
            y += 10;
        }
        if (erroTicks > 0) {
            Component e = Component.literal("não");
            g.drawString(this.font, e, (this.width - this.font.width(e)) / 2, this.height / 2 + 36, COR_ERRO, false);
        }
        super.render(g, mouseX, mouseY, partial);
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
