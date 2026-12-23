package com.filipegamer12br.rotp_wou.client.render;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.mojang.blaze3d.matrix.MatrixStack;

import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.LivingRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

/** Desenha o Stand disfarçado. É usado por WonderOfYouRenderer, sem registro próprio. */
public class AkefuRenderer extends LivingRenderer<WonderOfYouEntity, AkefuModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(WonderOfYouAddon.MOD_ID, "textures/entity/satoru_akefu.png");
    private static final double NAME_DISTANCE = 32;

    public AkefuRenderer(EntityRendererManager renderManager) {
        super(renderManager, new AkefuModel(), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(WonderOfYouEntity entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(WonderOfYouEntity entity, MatrixStack matrixStack, float partialTick) {
        matrixStack.scale(0.9375F, 0.9375F, 0.9375F); // a mesma escala dos jogadores
    }

    @Override
    protected boolean shouldShowName(WonderOfYouEntity entity) {
        return this.entityRenderDispatcher.distanceToSqr(entity) < NAME_DISTANCE * NAME_DISTANCE;
    }

    @Override
    protected void renderNameTag(WonderOfYouEntity entity, ITextComponent name, MatrixStack matrixStack,
            IRenderTypeBuffer buffer, int packedLight) {
        super.renderNameTag(entity, new TranslationTextComponent("entity.rotp_wou.satoru_akefu"), matrixStack, buffer, packedLight);
    }
}
