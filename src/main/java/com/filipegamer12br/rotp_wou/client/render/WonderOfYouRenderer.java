package com.filipegamer12br.rotp_wou.client.render;

import com.github.standobyte.jojo.client.render.entity.model.stand.StandEntityModel;
import com.github.standobyte.jojo.client.render.entity.model.stand.StandModelRegistry;
import com.github.standobyte.jojo.client.render.entity.renderer.stand.StandEntityRenderer;
import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;

import com.mojang.blaze3d.matrix.MatrixStack;

import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;

public class WonderOfYouRenderer extends StandEntityRenderer<WonderOfYouEntity, StandEntityModel<WonderOfYouEntity>> {
    private final AkefuRenderer akefuRenderer;
    
    public WonderOfYouRenderer(EntityRendererManager renderManager) {
        super(renderManager, 
                StandModelRegistry.registerModel(new ResourceLocation(WonderOfYouAddon.MOD_ID, "wonder_of_you"), WonderOfYouModel::new),
                new ResourceLocation(WonderOfYouAddon.MOD_ID, "textures/entity/stand/wonder_of_you.png"), 0);
        this.akefuRenderer = new AkefuRenderer(renderManager);
    }

    /** Quem passeia pelos arredores não tampa a visão como um Stand logo atrás do usuário. */
    @Override
    protected ViewObstructionPrevention obstructsView(WonderOfYouEntity entity, float partialTick) {
        if (entity.isWandering() && entity.getUser() != null && entity.distanceToSqr(entity.getUser()) > 1) {
            return ViewObstructionPrevention.NONE;
        }
        return super.obstructsView(entity, partialTick);
    }

    @Override
    public void render(WonderOfYouEntity entity, float yRotation, float partialTick, MatrixStack matrixStack,
            IRenderTypeBuffer buffer, int packedLight) {
        if (!entity.isDisguised()) {
            super.render(entity, yRotation, partialTick, matrixStack, buffer, packedLight);
        } else if (obstructsView(entity, partialTick) == ViewObstructionPrevention.NONE) {
            // Em primeira pessoa, o disfarce não tampa a visão do usuário
            akefuRenderer.render(entity, yRotation, partialTick, matrixStack, buffer, packedLight);
        }
    }
}