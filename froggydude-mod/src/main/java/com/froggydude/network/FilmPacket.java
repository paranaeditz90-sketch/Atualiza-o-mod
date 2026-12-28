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

/** (v0.7.116) Servidor -> quem filma: a câmera de vídeo segue esse Lookout3D (id; -1 = parou de filmar). */
public class FilmPacket {

    final int lookoutId;

    public FilmPacket(int lookoutId) {
        this.lookoutId = lookoutId;
    }

    public static void encode(FilmPacket m, FriendlyByteBuf buf) {
        buf.writeInt(m.lookoutId);
    }

    public static FilmPacket decode(FriendlyByteBuf buf) {
        return new FilmPacket(buf.readInt());
    }

    public static void handle(FilmPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.froggydude.client.cutscene.HuntCamera.film(m.lookoutId)));
        ctx.get().setPacketHandled(true);
    }
}
