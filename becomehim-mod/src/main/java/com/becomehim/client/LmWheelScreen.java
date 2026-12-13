package com.becomehim.client;

import com.becomehim.BecomeHim;
import com.becomehim.LmAttack;
import com.becomehim.LmClientConfig;
import com.becomehim.LmMode;
import com.becomehim.network.LmNetwork;
import com.becomehim.LmModes;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * A roda (estilo a de emotes do Essential): no meio fica o "Humano" (desliga), em volta os jeitos do FroggyDude (galope à
 * esquerda, em pé à direita, a fase 2 embaixo) e, por fora, as ações, divididas em duas abas: os golpes (armados pro
 * próximo ataque) e os gestos (saem na hora). (0.7.0) Cada gomo é um "print" do movimento (os ícones do
 * tools/fotos_roda.py, tirados das animações) e o nome com o que faz aparecem no quadro do lado ao passar o mouse ou
 * segurar o dedo em cima; a câmera virou um botão só, que troca a cada toque.
 * <p>
 * Pensada pro celular: escolhe ao SOLTAR (o dedo em cima já mostra o que é; arrastar pra fora da roda desiste). No PC dá
 * também pra segurar a tecla, apontar e soltar. O jogo não pausa.
 */
public class LmWheelScreen extends Screen {

    /**
     * Os gomos e onde cada um fica (graus da tela: 0 = direita, 90 = embaixo): o galope e o
     * em pé continuam onde estavam (esquerda e direita); a fase 2 entra embaixo.
     */
    private static final LmMode[] MODES = {LmMode.GALLOP, LmMode.STAND, LmMode.FRENZY};
    private static final float[] FROM = {135F, 270F, 45F};
    private static final float[] TO = {270F, 405F, 135F};
    /** As duas abas do anel de fora. */
    private static final LmAttack[] MOVES = {LmAttack.ARM_RIP, LmAttack.HEAD_GRAB, LmAttack.STEAL, LmAttack.WHIP,
            LmAttack.PULL, LmAttack.CEILING};
    private static final LmAttack[] GESTURES = {LmAttack.NECK_CRACK, LmAttack.RAGE, LmAttack.TIRED, LmAttack.HOWL,
            LmAttack.GLITCH, LmAttack.SKY_RAGE, LmAttack.BACKFLIP};
    /** A aba aberta (fica a mesma da última vez). */
    private static boolean gestures;

    /** Os botões do quadro do lado. */
    private enum Button {
        TAB_MOVES, TAB_GESTURES, CAMERA, TONGUE
    }

    private static final int BASE = 0xC0141A14;
    private static final int ACTION_BASE = 0xC0201418;
    private static final int HOVER = 0xE0397A45;
    private static final int CURRENT = 0xD0244A2B;
    private static final int TEXT = 0xFFE8F5E0;
    private static final int TITLE = 0xFFF2D27A;
    private static final int MUTED = 0xB0E8F5E0;
    private static final int ICON_TEX = 96;

    /** Abriu pela tecla: soltar a tecla em cima de um gomo escolhe. */
    private final int heldKey;
    private final int openedAt;
    /** O que estava debaixo do dedo quando apertou (soltar escolhe). */
    private Object pressed;
    private boolean down;

    private int cx, cy, outer, inner, mid, ring;
    /** O quadro do lado: abas em cima, a descrição no meio, a câmera e (0.7.2) a língua liga/desliga embaixo. */
    private int px, pw, tabY, descY, descH, camY, tongueY;
    private static final int BTN_H = 20;
    private static final int GAP = 6;

    public LmWheelScreen(int heldKey) {
        super(Component.translatable("becomehim.wheel"));
        this.heldKey = heldKey;
        this.openedAt = LmClientEvents.ticks();
    }

    @Override
    protected void init() {
        descH = 56;
        int panelH = BTN_H + GAP + descH + GAP + BTN_H + GAP + BTN_H;
        if (width > height * 1.3F) {
            // deitado (o celular jogando): roda grande à esquerda, o quadro numa coluna à direita
            outer = Mth.clamp(Math.min(height / 2 - 12, width * 28 / 100), 48, 150);
            cx = Math.max(outer + 10, width * 36 / 100);
            cy = height / 2;
            px = cx + outer + 16;
            pw = Mth.clamp(width - px - 10, 90, 200);
            tabY = (height - panelH) / 2;
        } else {
            outer = Mth.clamp(Math.min(width / 2 - 8, (height - panelH - 24) / 2), 48, 150);
            cx = width / 2;
            cy = outer + 8;
            pw = Math.min(width - 16, 240);
            px = (width - pw) / 2;
            tabY = Math.min(height - panelH - 4, cy + outer + 10);
        }
        inner = outer * 30 / 100;
        mid = outer * 64 / 100;
        ring = mid + 3;
        descY = tabY + BTN_H + GAP;
        camY = descY + descH + GAP;
        tongueY = camY + BTN_H + GAP;
    }

    private static LmAttack[] actions() {
        return gestures ? GESTURES : MOVES;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partial) {
        Minecraft mc = Minecraft.getInstance();
        LmMode mode = mc.player == null ? LmMode.HUMAN : LmModes.get(mc.player);
        Object hover = hovered(mouseX, mouseY);
        LmAttack[] acts = actions();

        // gomos
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = gfx.pose().last().pose();
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < MODES.length; i++) {
            int col = hover == MODES[i] ? HOVER : mode == MODES[i] ? CURRENT : BASE;
            ring(bb, m, FROM[i] + 2F, TO[i] - 2F, inner + 3, mid, col);
        }
        LmAttack doing = actNow();
        for (int i = 0; i < acts.length; i++) {
            int col = hover == acts[i] ? HOVER : doing == acts[i] ? CURRENT : ACTION_BASE;
            ring(bb, m, actFrom(i, acts.length) + 1.5F, actTo(i, acts.length) - 1.5F, ring, outer, col);
        }
        int midCol = hover == LmMode.HUMAN ? HOVER : mode == LmMode.HUMAN ? CURRENT : BASE;
        ring(bb, m, 0F, 360F, 0, inner - 1, midCol);
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();

        // os "prints" de cada gomo
        for (int i = 0; i < MODES.length; i++) {
            float a = (FROM[i] + TO[i]) / 2F * Mth.DEG_TO_RAD;
            int r = (inner + mid) / 2;
            icon(gfx, MODES[i].id, cx + Math.round(Mth.cos(a) * r), cy + Math.round(Mth.sin(a) * r), mid - inner - 6);
        }
        int r = (ring + outer) / 2;
        int arc = Math.round(r * Mth.TWO_PI / acts.length * 0.85F);
        for (int i = 0; i < acts.length; i++) {
            float a = (actFrom(i, acts.length) + actTo(i, acts.length)) / 2F * Mth.DEG_TO_RAD;
            icon(gfx, id(acts[i]), cx + Math.round(Mth.cos(a) * r), cy + Math.round(Mth.sin(a) * r),
                    Math.min(outer - ring - 4, arc));
        }
        label(gfx, Component.translatable("becomehim.mode.human"), cx, cy);

        // o quadro do lado: as abas
        int half = (pw - 4) / 2;
        button(gfx, px, tabY, half, Component.translatable("becomehim.tab.moves"),
                hover == Button.TAB_MOVES ? HOVER : !gestures ? CURRENT : BASE);
        button(gfx, px + pw - half, tabY, half, Component.translatable("becomehim.tab.gestures"),
                hover == Button.TAB_GESTURES ? HOVER : gestures ? CURRENT : BASE);
        // o que faz o que está debaixo do dedo/mouse
        gfx.fill(px, descY, px + pw, descY + descH, BASE);
        String key = key(hover);
        if (key == null) {
            text(gfx, Component.translatable("becomehim.wheel.hint"), MUTED, px + 5, descY + 5, pw - 10, descH - 10);
        } else {
            Component name = Component.literal(Component.translatable(key).getString().replace('\n', ' '));
            gfx.drawString(font, name, px + 5, descY + 5, TITLE, false);
            text(gfx, Component.translatable(key + ".desc"), TEXT, px + 5, descY + 17, pw - 10, descH - 22);
        }
        // a câmera: um botão só, troca a cada toque
        button(gfx, px, camY, pw, Component.translatable("becomehim.camera").append(": ").append(LmCamera.shot().label()),
                hover == Button.CAMERA ? HOVER : BASE);
        // (0.7.2) os ataques de língua: liga/desliga a cada toque (fica salvo)
        boolean tongue = LmClientConfig.tongue();
        button(gfx, px, tongueY, pw, Component.translatable("becomehim.tongue").append(": ")
                        .append(Component.translatable(tongue ? "becomehim.tongue.on" : "becomehim.tongue.off")),
                hover == Button.TONGUE ? HOVER : tongue ? BASE : CURRENT);
    }

    /** A chave do nome (e, com ".desc", do que faz) do que está debaixo do dedo/mouse; null = nada. */
    @javax.annotation.Nullable
    private static String key(@javax.annotation.Nullable Object o) {
        if (o instanceof LmAttack a) return "becomehim.action." + id(a);
        if (o instanceof LmMode md) return "becomehim.mode." + md.id;
        if (o == Button.TAB_MOVES) return "becomehim.tab.moves";
        if (o == Button.TAB_GESTURES) return "becomehim.tab.gestures";
        if (o == Button.CAMERA) return "becomehim.camera.button";
        if (o == Button.TONGUE) return "becomehim.tongue.button";
        return null;
    }

    private static String id(LmAttack a) {
        return a.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** O ícone do gomo (96x96 com fundo transparente, com a skin de quem joga: LmWheelIcons), centrado. */
    private void icon(GuiGraphics gfx, String id, int x, int y, int size) {
        if (size < 8) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gfx.blit(LmWheelIcons.icon(id), x - size / 2, y - size / 2, size, size, 0F, 0F,
                ICON_TEX, ICON_TEX, ICON_TEX, ICON_TEX);
        RenderSystem.disableBlend();
    }

    private void button(GuiGraphics gfx, int x, int y, int w, Component t, int col) {
        gfx.fill(x, y, x + w, y + BTN_H, col);
        int tw = font.width(t);
        if (tw > w - 4) {
            // o nome não cabe (celular em pé): letra menor
            gfx.pose().pushPose();
            float s = (w - 4) / (float) tw;
            gfx.pose().translate(x + w / 2F, y + BTN_H / 2F, 0);
            gfx.pose().scale(s, s, 1F);
            gfx.drawString(font, t, -tw / 2, -4, TEXT, false);
            gfx.pose().popPose();
        } else {
            gfx.drawString(font, t, x + (w - tw) / 2, y + (BTN_H - 8) / 2, TEXT, false);
        }
    }

    /** Texto quebrado em linhas dentro da caixa (o que não couber fica de fora). */
    private void text(GuiGraphics gfx, Component c, int col, int x, int y, int w, int h) {
        int lines = 0;
        for (FormattedCharSequence line : font.split(c, w)) {
            if ((lines + 1) * 10 > h) break;
            gfx.drawString(font, line, x, y + lines * 10, col, false);
            lines++;
        }
    }

    /** O primeiro gomo de ação começa em cima (270°) e eles vão em volta no sentido do relógio. */
    private static float actFrom(int i, int n) {
        return 270F - 180F / n + 360F / n * i;
    }

    private static float actTo(int i, int n) {
        return actFrom(i + 1, n);
    }

    /** O gesto/golpe da roda que o jogador está fazendo agora (pra pintar o gomo). */
    @javax.annotation.Nullable
    private static LmAttack actNow() {
        Minecraft mc = Minecraft.getInstance();
        LmActsClient.Act a = mc.player == null ? null : LmActsClient.get(mc.player);
        return a == null ? LmActsClient.armed : a.kind;
    }

    private void label(GuiGraphics gfx, Component c, int x, int y) {
        String[] lines = c.getString().split("\\n");
        int y0 = y - lines.length * 5;
        for (int i = 0; i < lines.length; i++) {
            gfx.drawString(font, lines[i], x - font.width(lines[i]) / 2, y0 + i * 10 + 1, TEXT, false);
        }
    }

    /** Um pedaço de anel (ou disco, com dentro = 0), em fatias de 6 graus. */
    private void ring(BufferBuilder bb, Matrix4f m, float fromDeg, float toDeg, float rIn, float rOut, int argb) {
        int a = argb >>> 24, r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        int steps = Math.max(2, Math.round((toDeg - fromDeg) / 6F));
        for (int s = 0; s < steps; s++) {
            float a0 = (fromDeg + (toDeg - fromDeg) * s / steps) * Mth.DEG_TO_RAD;
            float a1 = (fromDeg + (toDeg - fromDeg) * (s + 1) / steps) * Mth.DEG_TO_RAD;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float ix0 = cx + c0 * rIn, iy0 = cy + s0 * rIn, ix1 = cx + c1 * rIn, iy1 = cy + s1 * rIn;
            float ox0 = cx + c0 * rOut, oy0 = cy + s0 * rOut, ox1 = cx + c1 * rOut, oy1 = cy + s1 * rOut;
            bb.vertex(m, ix0, iy0, 0).color(r, g, b, a).endVertex();
            bb.vertex(m, ox0, oy0, 0).color(r, g, b, a).endVertex();
            bb.vertex(m, ox1, oy1, 0).color(r, g, b, a).endVertex();
            if (rIn > 0F) {
                bb.vertex(m, ix0, iy0, 0).color(r, g, b, a).endVertex();
                bb.vertex(m, ox1, oy1, 0).color(r, g, b, a).endVertex();
                bb.vertex(m, ix1, iy1, 0).color(r, g, b, a).endVertex();
            }
        }
    }

    /** O que está debaixo do dedo/mouse: um LmMode, um LmAttack, um botão do quadro ou null. */
    @javax.annotation.Nullable
    private Object hovered(double mx, double my) {
        if (mx >= px && mx < px + pw) {
            if (my >= tabY && my < tabY + BTN_H) return mx < px + pw / 2D ? Button.TAB_MOVES : Button.TAB_GESTURES;
            if (my >= camY && my < camY + BTN_H) return Button.CAMERA;
            if (my >= tongueY && my < tongueY + BTN_H) return Button.TONGUE;
        }
        double dx = mx - cx, dy = my - cy;
        double d = Math.sqrt(dx * dx + dy * dy);
        if (d < inner) return LmMode.HUMAN;
        if (d > outer * 1.25D) return null;
        float ang = (float) (Mth.atan2(dy, dx) * Mth.RAD_TO_DEG);
        if (d >= ring) {
            LmAttack[] acts = actions();
            float rel = ((ang - actFrom(0, acts.length)) % 360F + 360F) % 360F;
            int i = (int) (rel / (360F / acts.length));
            return acts[Mth.clamp(i, 0, acts.length - 1)];
        }
        for (int i = 0; i < MODES.length; i++) {
            float rel = ((ang - FROM[i]) % 360F + 360F) % 360F;
            if (rel < TO[i] - FROM[i]) return MODES[i];
        }
        return null;
    }

    /** Escolheu: as abas e a câmera mudam aqui mesmo (a roda fica aberta); o resto fecha. */
    private boolean choose(@javax.annotation.Nullable Object o) {
        if (o == Button.TAB_MOVES || o == Button.TAB_GESTURES) {
            gestures = o == Button.TAB_GESTURES;
            return true;
        }
        if (o == Button.TONGUE) {
            LmClientConfig.toggleTongue();
            return true;
        }
        if (o == Button.CAMERA) {
            LmCamera.next();
            return true;
        }
        if (o instanceof LmAttack act) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || !LmModes.get(mc.player).froggy()) return false;
            if (act == LmAttack.CEILING) {
                LmActsClient.Act cur = LmActsClient.get(mc.player);
                if (cur != null && cur.kind == LmAttack.CEILING) {
                    LmCeilingClient.drop(mc.player, true);
                    LmActsClient.stopLocal(mc.player);
                } else if (cur == null) {
                    LmCeilingClient.start(mc.player);
                }
            } else if (act == LmAttack.ARM_RIP || act == LmAttack.HEAD_GRAB || act == LmAttack.STEAL || act == LmAttack.WHIP
                    || act == LmAttack.PULL) {
                // armado: sai no próximo ataque (tocar de novo desarma)
                LmActsClient.armed = LmActsClient.armed == act ? null : act;
                mc.gui.setOverlayMessage(Component.translatable(LmActsClient.armed == null ? "becomehim.armed.off"
                        : "becomehim.armed." + id(act)), false);
            } else {
                LmNetwork.CHANNEL.sendToServer(new LmNetwork.Attack(act, -1));
            }
        } else if (o instanceof LmMode mode) {
            LmClientEvents.chooseMode(mode);
        } else {
            return false;
        }
        onClose();
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        pressed = hovered(mx, my);
        down = true;
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (!down) return super.mouseReleased(mx, my, button);
        down = false;
        Object o = hovered(mx, my);
        Object was = pressed;
        pressed = null;
        if (o instanceof Button) {
            // os botões só valem soltando em cima do mesmo que apertou
            if (o == was) choose(o);
        } else if (o != null) {
            // na roda: vale o gomo onde soltou (dá pra apertar, arrastar lendo o que cada um faz e soltar no certo)
            if (!choose(o)) onClose();
        } else if (was == null) {
            // tocou fora de tudo: fecha
            onClose();
        }
        // apertou num gomo e arrastou pra fora: desistiu (a roda fica aberta)
        return true;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        // segurou a tecla, apontou e soltou: escolhe (uma batidinha só deixa a roda aberta)
        if (heldKey != InputConstants.UNKNOWN.getValue() && keyCode == heldKey
                && LmClientEvents.ticks() - openedAt > 6 && minecraft != null) {
            double mx = minecraft.mouseHandler.xpos() * width / minecraft.getWindow().getScreenWidth();
            double my = minecraft.mouseHandler.ypos() * height / minecraft.getWindow().getScreenHeight();
            Object o = hovered(mx, my);
            if (o instanceof Button) choose(o);
            else if (!choose(o)) onClose();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }
}
