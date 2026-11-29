/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** (v0.7.67) Servidor -> cliente: o sistema de fuga. 0 = a adrenalina disparou (ticks de duração). */
public class EscapePacket {

    final byte kind;
    final int ticks;

    public EscapePacket(byte kind, int ticks) {
        this.kind = kind;
        this.ticks = ticks;
    }

    public static void encode(EscapePacket m, FriendlyByteBuf buf) {
        buf.writeByte(m.kind);
        buf.writeVarInt(m.ticks);
    }

    public static EscapePacket decode(FriendlyByteBuf buf) {
        return new EscapePacket(buf.readByte(), buf.readVarInt());
    }

    public static void handle(EscapePacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.froggydude.client.EscapeClient.onPacket(m.kind, m.ticks)));
        ctx.get().setPacketHandled(true);
    }
}
