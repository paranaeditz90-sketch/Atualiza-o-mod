package com.becomehim.client;

import com.becomehim.BecomeHim;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Os ícones da roda com a skin de quem está jogando (0.7.1).
 *
 * Cada golpe/gesto tem um "mapa" pronto (textures/gui/wheel_map/ID.png, feito pelo tools/fotos_roda.py junto
 * com o ícone fixo): a mesma foto do movimento, só que em vez de cor cada pixel diz de qual pixel da skin ele
 * vem. Três quadros lado a lado, cada um 3x maior que o ícone: [camada de dentro | camada de fora | extras].
 * Vermelho = coluna da skin (0-63), verde = linha, azul = luz (200 = 100%), alfa 255 = tem corpo ali. Os
 * extras (língua, teto) já vêm na cor certa. Aqui junta o mapa com a skin do jogador, reduz pra 96x96 e põe o
 * contorno escuro, igual ao ícone fixo. Se não der pra ler a skin (ainda baixando, skin antiga 64x32, outro
 * mod), usa o ícone fixo com a skin do FroggyDude e tenta de novo depois.
 */
final class LmWheelIcons {

    private static final int OUT = 96;
    private static final int SS = 3;
    private static final int BIG = OUT * SS;
    private static final int SKIN = 64;
    /** O jogo descarta pixel com menos de 0,1 de alfa. */
    private static final int VISIBLE = 26;
    private static final long RETRY_MS = 5000L;

    /** Pra qual skin os ícones de agora foram feitos. */
    @Nullable
    private static ResourceLocation skinLoc;
    @Nullable
    private static int[] skin;
    private static long retryAt;
    private static final Map<String, ResourceLocation> MADE = new HashMap<>();
    /** Ícones sem mapa (ou com mapa ruim): ficam no fixo de vez. */
    private static final Set<String> NO_MAP = new HashSet<>();

    private LmWheelIcons() {
    }

    private static ResourceLocation fixed(String id) {
        return BecomeHim.id("textures/gui/wheel/" + id + ".png");
    }

    /** A textura do ícone (96x96, fundo transparente) pra desenhar. */
    static ResourceLocation icon(String id) {
        try {
            return make(id);
        } catch (Exception | LinkageError e) {
            NO_MAP.add(id);
            return fixed(id);
        }
    }

    private static ResourceLocation make(String id) {
        if (NO_MAP.contains(id)) return fixed(id);
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return fixed(id);
        ResourceLocation loc = p.getSkinTextureLocation();
        if (!loc.equals(skinLoc)) {
            release();
            skinLoc = loc;
            skin = null;
            retryAt = 0L;
        }
        ResourceLocation done = MADE.get(id);
        if (done != null) return done;
        if (skin == null) {
            long now = Util.getMillis();
            if (now < retryAt) return fixed(id);
            skin = LmSkinAlpha.pixels(loc);
            if (skin == null) {
                retryAt = now + RETRY_MS;
                return fixed(id);
            }
        }
        int[] map = readMap(id);
        if (map == null) {
            NO_MAP.add(id);
            return fixed(id);
        }
        NativeImage img = compose(map, skin);
        ResourceLocation key = BecomeHim.id("wheel_skin/" + id);
        mc.getTextureManager().register(key, new DynamicTexture(img));
        MADE.put(id, key);
        return key;
    }

    /** Solta as texturas feitas (skin trocou). */
    static void release() {
        Minecraft mc = Minecraft.getInstance();
        for (ResourceLocation key : MADE.values()) mc.getTextureManager().release(key);
        MADE.clear();
    }

    /** Saiu do mundo: solta tudo (na volta lê a skin de novo). */
    static void forget() {
        release();
        skinLoc = null;
        skin = null;
        retryAt = 0L;
    }

    @Nullable
    private static int[] readMap(String id) {
        ResourceLocation loc = BecomeHim.id("textures/gui/wheel_map/" + id + ".png");
        Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(loc);
        if (res.isEmpty()) return null;
        try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
            if (img.getWidth() != BIG * 3 || img.getHeight() != BIG) return null;
            int w = img.getWidth();
            int[] out = new int[w * BIG];
            for (int y = 0; y < BIG; y++) {
                for (int x = 0; x < w; x++) out[y * w + x] = img.getPixelRGBA(x, y);
            }
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    // NativeImage guarda ABGR: vermelho no byte de baixo
    private static int r(int c) {
        return c & 255;
    }

    private static int g(int c) {
        return (c >> 8) & 255;
    }

    private static int b(int c) {
        return (c >> 16) & 255;
    }

    private static int a(int c) {
        return (c >>> 24) & 255;
    }

    private static int skinAt(int[] sk, int m) {
        int u = r(m), v = g(m);
        if (u >= SKIN || v >= SKIN) return 0;
        return sk[v * SKIN + u];
    }

    private static NativeImage compose(int[] map, int[] sk) {
        int w = BIG * 3;
        // soma pré-multiplicada de cada bloco 3x3
        float[] sr = new float[OUT * OUT], sg = new float[OUT * OUT], sb = new float[OUT * OUT], sa = new float[OUT * OUT];
        for (int y = 0; y < BIG; y++) {
            for (int x = 0; x < BIG; x++) {
                int row = y * w;
                int in = map[row + x], ou = map[row + BIG + x], ex = map[row + 2 * BIG + x];
                float cr, cg, cb, ca;
                if (a(ex) > 0) {
                    cr = r(ex);
                    cg = g(ex);
                    cb = b(ex);
                    ca = 255F;
                } else {
                    boolean base = false;
                    cr = cg = cb = 0F;
                    ca = 0F;
                    if (a(in) > 0) {
                        int c = skinAt(sk, in);
                        float sh = b(in) / 200F;
                        cr = Math.min(255F, r(c) * sh);
                        cg = Math.min(255F, g(c) * sh);
                        cb = Math.min(255F, b(c) * sh);
                        ca = 255F;
                        base = true;
                    }
                    if (a(ou) > 0) {
                        int c = skinAt(sk, ou);
                        int al = a(c);
                        if (al >= VISIBLE) {
                            float k = al / 255F, sh = b(ou) / 200F;
                            float or = Math.min(255F, r(c) * sh), og = Math.min(255F, g(c) * sh), ob = Math.min(255F, b(c) * sh);
                            if (base) {
                                cr = or * k + cr * (1F - k);
                                cg = og * k + cg * (1F - k);
                                cb = ob * k + cb * (1F - k);
                            } else {
                                cr = or;
                                cg = og;
                                cb = ob;
                                ca = 255F * k;
                            }
                        }
                    }
                }
                if (ca <= 0F) continue;
                int o = (y / SS) * OUT + x / SS;
                float f = ca / 255F;
                sr[o] += cr * f;
                sg[o] += cg * f;
                sb[o] += cb * f;
                sa[o] += ca;
            }
        }
        int n = SS * SS;
        int[] icon = new int[OUT * OUT];
        for (int i = 0; i < icon.length; i++) {
            float al = sa[i] / n;
            if (al <= 0F) continue;
            float f = 255F / sa[i];
            icon[i] = pack(sr[i] * f, sg[i] * f, sb[i] * f, al);
        }
        // contorno escuro em volta (como no ícone fixo), por baixo do desenho
        NativeImage img = new NativeImage(OUT, OUT, true);
        for (int y = 0; y < OUT; y++) {
            for (int x = 0; x < OUT; x++) {
                int grow = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int xx = x + dx, yy = y + dy;
                        if (xx < 0 || yy < 0 || xx >= OUT || yy >= OUT) continue;
                        grow = Math.max(grow, a(icon[yy * OUT + xx]));
                    }
                }
                int c = icon[y * OUT + x];
                float fa = a(c) / 255F;
                float er = 0F, eg = 0F, eb = 0F, ea = 0F;
                if (grow > 40) {
                    er = 8F;
                    eg = 10F;
                    eb = 8F;
                    ea = 230F;
                }
                float outR = r(c) * fa + er * (1F - fa);
                float outG = g(c) * fa + eg * (1F - fa);
                float outB = b(c) * fa + eb * (1F - fa);
                float outA = a(c) + ea * (1F - fa);
                img.setPixelRGBA(x, y, pack(outR, outG, outB, outA));
            }
        }
        return img;
    }

    private static int pack(float r, float g, float b, float a) {
        int ir = clamp(r), ig = clamp(g), ib = clamp(b), ia = clamp(a);
        return ia << 24 | ib << 16 | ig << 8 | ir;
    }

    private static int clamp(float v) {
        return Math.max(0, Math.min(255, Math.round(v)));
    }
}
