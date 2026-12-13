/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * (v0.7.102) Servidor -> quem assiste: começou (ou acabou) o FroggyDude vs Lookout3D (crossover.LookoutDuel). O
 * cliente conta a cena a partir de {@code start} (tick do jogo) e acha os dois pelos ids; a arena vem no centro e na
 * direção "pra frente" de quem digitou o comando.
 * <p>
 * (v0.7.104) A luta inteira é montada no servidor no começo; vem junto o que a câmera precisa: o corte pro preto, quando
 * o perdedor cai de vez (ko), quem vence, os planos (tick e qual) e os ticks de cada pancada (a câmera treme).
 */
public class DuelPacket {

    public static final byte START = 0;
    public static final byte END = 1;
    /** (v0.7.105) O relógio: em que tick da cena o servidor está ({@code start}); a câmera segue ele. */
    public static final byte SYNC = 2;
    /** Mais que isso no pacote = pacote estragado (a luta tem uns 10 planos e umas 8 pancadas). */
    private static final int MAX_CUES = 64;

    final byte kind;
    final int froggyId;
    final int lookoutId;
    final long start;
    final double cx, cy, cz;
    final float fx, fz;
    final int cut;
    final boolean froggyWins;
    final int[] cueTicks;
    final byte[] cueShots;
    final int[] impactTicks;
    /** (v0.7.105) Quando o Lookout3D fica deitado: pares [começo, fim]. */
    final int[] downs;

    public DuelPacket(byte kind, int froggyId, int lookoutId, long start, double cx, double cy, double cz, float fx, float fz,
                      int cut, boolean froggyWins, int[] cueTicks, byte[] cueShots, int[] impactTicks, int[] downs) {
        this.kind = kind;
        this.froggyId = froggyId;
        this.lookoutId = lookoutId;
        this.start = start;
        this.cx = cx;
        this.cy = cy;
        this.cz = cz;
        this.fx = fx;
        this.fz = fz;
        this.cut = cut;
        this.froggyWins = froggyWins;
        this.cueTicks = cueTicks;
        this.cueShots = cueShots;
        this.impactTicks = impactTicks;
        this.downs = downs;
    }

    public static DuelPacket end() {
        return new DuelPacket(END, -1, -1, 0L, 0D, 0D, 0D, 0F, 0F, 0, false, new int[0], new byte[0], new int[0], new int[0]);
    }

    public static DuelPacket sync(int tick) {
        return new DuelPacket(SYNC, -1, -1, tick, 0D, 0D, 0D, 0F, 0F, 0, false, new int[0], new byte[0], new int[0], new int[0]);
    }

    public static void encode(DuelPacket m, FriendlyByteBuf buf) {
        buf.writeByte(m.kind);
        buf.writeVarInt(m.froggyId);
        buf.writeVarInt(m.lookoutId);
        buf.writeLong(m.start);
        buf.writeDouble(m.cx);
        buf.writeDouble(m.cy);
        buf.writeDouble(m.cz);
        buf.writeFloat(m.fx);
        buf.writeFloat(m.fz);
        buf.writeVarInt(m.cut);
        buf.writeBoolean(m.froggyWins);
        int cues = Math.min(MAX_CUES, Math.min(m.cueTicks.length, m.cueShots.length));
        buf.writeVarInt(cues);
        for (int i = 0; i < cues; i++) {
            buf.writeVarInt(m.cueTicks[i]);
            buf.writeByte(m.cueShots[i]);
        }
        int hits = Math.min(MAX_CUES, m.impactTicks.length);
        buf.writeVarInt(hits);
        for (int i = 0; i < hits; i++) buf.writeVarInt(m.impactTicks[i]);
        int downs = Math.min(MAX_CUES, m.downs.length);
        buf.writeVarInt(downs);
        for (int i = 0; i < downs; i++) buf.writeVarInt(m.downs[i]);
    }

    public static DuelPacket decode(FriendlyByteBuf buf) {
        byte kind = buf.readByte();
        int froggy = buf.readVarInt();
        int lookout = buf.readVarInt();
        long start = buf.readLong();
        double cx = buf.readDouble(), cy = buf.readDouble(), cz = buf.readDouble();
        float fx = buf.readFloat(), fz = buf.readFloat();
        int cut = buf.readVarInt();
        boolean froggyWins = buf.readBoolean();
        int cues = buf.readVarInt();
        if (cues < 0 || cues > MAX_CUES) throw new IllegalArgumentException("duelo: planos demais: " + cues);
        int[] cueTicks = new int[cues];
        byte[] cueShots = new byte[cues];
        for (int i = 0; i < cues; i++) {
            cueTicks[i] = buf.readVarInt();
            cueShots[i] = buf.readByte();
        }
        int hits = buf.readVarInt();
        if (hits < 0 || hits > MAX_CUES) throw new IllegalArgumentException("duelo: pancadas demais: " + hits);
        int[] impacts = new int[hits];
        for (int i = 0; i < hits; i++) impacts[i] = buf.readVarInt();
        int nd = buf.readVarInt();
        if (nd < 0 || nd > MAX_CUES) throw new IllegalArgumentException("duelo: deitados demais: " + nd);
        int[] downs = new int[nd];
        for (int i = 0; i < nd; i++) downs[i] = buf.readVarInt();
        return new DuelPacket(kind, froggy, lookout, start, cx, cy, cz, fx, fz, cut, froggyWins, cueTicks, cueShots, impacts, downs);
    }

    public static void handle(DuelPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.froggydude.client.cutscene.DuelCamera.onPacket(m.kind, m.froggyId, m.lookoutId, m.start,
                        m.cx, m.cy, m.cz, m.fx, m.fz, m.cut, m.froggyWins, m.cueTicks, m.cueShots, m.impactTicks, m.downs)));
        ctx.get().setPacketHandled(true);
    }
}
