/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.client;

import com.froggydude.client.gore.BodyStains;
import com.froggydude.entity.FroggydudeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * (v0.7.106) O sangue grudado no lugar onde ele apanhou (client.gore.BodyStains): o modelo é passado de novo só pra
 * achar onde cada face está nesta pose, e os pixels sujos viram quadradinhos colados nela.
 */
public class BodyStainLayer extends GeoRenderLayer<FroggydudeEntity> {

    public BodyStainLayer(GeoRenderer<FroggydudeEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, FroggydudeEntity froggy, BakedGeoModel model, RenderType renderType,
                       MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        BodyStains.Recorder rec = BodyStains.recorder(froggy, getRenderer().getTextureLocation(froggy));
        if (rec == null) return;
        getRenderer().reRender(model, poseStack, buffers, froggy, renderType, rec, partialTick, light, overlay,
                1F, 1F, 1F, 1F);
        rec.flush(buffers);
    }
}
