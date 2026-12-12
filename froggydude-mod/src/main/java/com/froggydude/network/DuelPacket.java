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
 */
public class DuelPacket {

    public static final byte START = 0;
    public static final byte END = 1;

    final byte kind;
    final int froggyId;
    final int lookoutId;
    final long start;
    final double cx, cy, cz;
    final float fx, fz;

    public DuelPacket(byte kind, int froggyId, int lookoutId, long start, double cx, double cy, double cz, float fx, float fz) {
        this.kind = kind;
        this.froggyId = froggyId;
        this.lookoutId = lookoutId;
        this.start = start;
        this.cx = cx;
        this.cy = cy;
        this.cz = cz;
        this.fx = fx;
        this.fz = fz;
    }

    public static DuelPacket end() {
        return new DuelPacket(END, -1, -1, 0L, 0D, 0D, 0D, 0F, 0F);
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
    }

    public static DuelPacket decode(FriendlyByteBuf buf) {
        return new DuelPacket(buf.readByte(), buf.readVarInt(), buf.readVarInt(), buf.readLong(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(DuelPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.froggydude.client.cutscene.DuelCamera.onPacket(m.kind, m.froggyId, m.lookoutId, m.start,
                        m.cx, m.cy, m.cz, m.fx, m.fz)));
        ctx.get().setPacketHandled(true);
    }
}
