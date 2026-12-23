package com.filipegamer12br.rotp_wou.client.render;

import com.filipegamer12br.rotp_wou.entity.PhantomEntity;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.filipegamer12br.rotp_wou.init.InitStands;
import com.mojang.blaze3d.matrix.MatrixStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

/** Desenha a cópia com o mesmo renderizador do Stand, por meio de um Stand que nunca entra no mundo. */
public class PhantomRenderer extends EntityRenderer<PhantomEntity> {
    private static final float FADE_TICKS = 10;

    public PhantomRenderer(EntityRendererManager renderManager) {
        super(renderManager);
    }

    @Override
    public boolean shouldRender(PhantomEntity phantom, ClippingHelper clipping, double x, double y, double z) {
        if (!super.shouldRender(phantom, clipping, x, y, z)) {
            return false;
        }
        WonderOfYouEntity puppet = updatePuppet(phantom, Minecraft.getInstance().getFrameTime());
        // Também prepara o renderizador do Stand, que é compartilhado com os Stands de verdade
        return puppet != null && entityRenderDispatcher.getRenderer(puppet).shouldRender(puppet, clipping, x, y, z);
    }

    @Override
    public void render(PhantomEntity phantom, float yRotation, float partialTick, MatrixStack matrixStack,
            IRenderTypeBuffer buffer, int packedLight) {
        WonderOfYouEntity puppet = updatePuppet(phantom, partialTick);
        if (puppet != null) {
            entityRenderDispatcher.getRenderer(puppet).render(puppet, yRotation, partialTick, matrixStack, buffer, packedLight);
        }
    }

    private static WonderOfYouEntity updatePuppet(PhantomEntity phantom, float partialTick) {
        if (phantom.puppet == null) {
            phantom.puppet = InitStands.WONDER_OF_YOU.getEntityType().create(phantom.level);
            if (phantom.puppet == null) {
                return null;
            }
            phantom.puppet.setStandSkin(phantom.getSkin());
        }
        WonderOfYouEntity puppet = phantom.puppet;
        puppet.setPuppet(phantom.isSatoru(), MathHelper.clamp((phantom.tickCount + partialTick) / FADE_TICKS, 0, 1),
                MathHelper.lerp(partialTick, phantom.walkO, phantom.walk));
        puppet.tickCount = phantom.tickCount;
        puppet.setPos(phantom.getX(), phantom.getY(), phantom.getZ());
        puppet.xo = phantom.xo;
        puppet.yo = phantom.yo;
        puppet.zo = phantom.zo;
        puppet.xOld = phantom.xOld;
        puppet.yOld = phantom.yOld;
        puppet.zOld = phantom.zOld;
        puppet.yRot = puppet.yBodyRot = puppet.yHeadRot = phantom.yRot;
        puppet.yRotO = puppet.yBodyRotO = puppet.yHeadRotO = phantom.yRotO;
        puppet.xRot = phantom.xRot;
        puppet.xRotO = phantom.xRotO;
        puppet.animationSpeedOld = phantom.walkO * 0.6F;
        puppet.animationSpeed = phantom.walk * 0.6F;
        puppet.animationPosition = phantom.walkPos;
        return puppet;
    }

    // Saindo de dentro do chão, a cópia ficaria toda preta: usa a luz de cima do bloco

    @Override
    protected int getSkyLightLevel(PhantomEntity phantom, BlockPos pos) {
        return super.getSkyLightLevel(phantom, aboveGround(phantom, pos));
    }

    @Override
    protected int getBlockLightLevel(PhantomEntity phantom, BlockPos pos) {
        return super.getBlockLightLevel(phantom, aboveGround(phantom, pos));
    }

    private static BlockPos aboveGround(PhantomEntity phantom, BlockPos pos) {
        for (int i = 0; i < 3 && phantom.level.getBlockState(pos).isSolidRender(phantom.level, pos); i++) {
            pos = pos.above();
        }
        return pos;
    }

    @Override
    public ResourceLocation getTextureLocation(PhantomEntity phantom) {
        return null; // o renderizador do Stand escolhe a textura
    }
}
