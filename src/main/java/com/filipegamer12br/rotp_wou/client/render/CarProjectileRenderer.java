package com.filipegamer12br.rotp_wou.client.render;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.entity.CarProjectileEntity;
import com.filipegamer12br.rotp_wou.init.InitStands;
import com.github.standobyte.jojo.client.standskin.StandSkinsManager;
import com.github.standobyte.jojo.power.impl.stand.IStandPower;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ResourceLocation;

public class CarProjectileRenderer extends MobRenderer<CarProjectileEntity,CarProjectileModel> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(WonderOfYouAddon.MOD_ID, "textures/entity/car_projectile.png");

    public CarProjectileRenderer(EntityRendererManager renderManager) {
        super(renderManager, new CarProjectileModel(),0F);
    }

    /** Durante o aviso, o carro que vai cair ainda não é visível. */
    @Override
    public boolean shouldRender(CarProjectileEntity entity, ClippingHelper clipping, double x, double y, double z) {
        return !entity.isHiddenByWarning() && super.shouldRender(entity, clipping, x, y, z);
    }

    @Override
    public ResourceLocation getTextureLocation(CarProjectileEntity entity) {
        StandSkinsManager skins = StandSkinsManager.getInstance();
        LivingEntity owner = entity.getOwner();
        if (skins == null || owner == null) {
            return TEXTURE;
        }
        return IStandPower.getStandPowerOptional(owner).resolve()
                .filter(power -> power.getType() == InitStands.WONDER_OF_YOU.getStandType())
                .flatMap(IStandPower::getStandInstance)
                .map(stand -> skins.getRemappedResPath(manager -> manager.getStandSkin(stand), TEXTURE))
                .orElse(TEXTURE);
    }
}
