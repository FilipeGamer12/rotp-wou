package com.filipegamer12br.rotp_wou.action;

import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.entity.CalamityTntEntity;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.filipegamer12br.rotp_wou.init.InitSounds;
import com.filipegamer12br.rotp_wou.calamity.CalamityTargets;
import com.github.standobyte.jojo.action.stand.StandEntityAction;
import com.github.standobyte.jojo.entity.stand.StandEntity;
import com.github.standobyte.jojo.entity.stand.StandEntityTask;
import com.github.standobyte.jojo.power.impl.stand.IStandPower;
import com.github.standobyte.jojo.util.mod.JojoModUtil;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.TNTEntity;
import net.minecraft.entity.monster.CreeperEntity;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;

public class ExplodeVariations extends StandEntityAction {
    private static final double RANGE = 100;

    // Nome do alvo exibido no HUD, recalculado no máximo uma vez por tick (só no cliente)
    private ITextComponent hudTargetName;
    private int hudTargetTick = -1;

    public ExplodeVariations(StandEntityAction.Builder builder) {
        super(builder);
    }

    @Override
    public void standPerform(World world, StandEntity standEntity, IStandPower userPower, StandEntityTask task) {
        if (world.isClientSide()) {
            return;
        }
        RayTraceResult target = CalamityTargets.aimWithStand(standEntity, userPower.getUser(), RANGE, task.getTarget());
        boolean hasTarget = target != null && target.getType() == RayTraceResult.Type.ENTITY;
        if (standEntity instanceof WonderOfYouEntity) {
            ((WonderOfYouEntity) standEntity).setActionCharged(this, hasTarget); // sem alvo, não gasta stamina
        }
        if (!hasTarget) {
            return;
        }

        Vector3d pos = target.getLocation();
        LivingEntity user = userPower.getUser();
        standEntity.playSound(InitSounds.CALAMITY4.get(), 1F, 1F);
        switch (world.random.nextInt(3)) {
            case 0:
                // TNT que explode após 0.5 segundo, sem afetar o terreno
                TNTEntity tnt = new CalamityTntEntity(world, pos.x, pos.y, pos.z, user);
                tnt.setFuse(10);
                world.addFreshEntity(tnt);
                break;
            case 1:
                Explosion.Mode mode = WouConfig.EXPLOSION_BREAKS_BLOCKS.get() && ForgeEventFactory.getMobGriefingEvent(world, standEntity)
                        ? Explosion.Mode.BREAK : Explosion.Mode.NONE;
                world.explode(standEntity, pos.x, pos.y, pos.z, 2.0F, false, mode);
                break;
            default:
                CreeperEntity creeper = new CreeperEntity(EntityType.CREEPER, world);
                creeper.setPos(pos.x, pos.y, pos.z);
                creeper.ignite();
                world.addFreshEntity(creeper);
                break;
        }
    }

    @Override
    public float getStaminaCost(IStandPower power) {
        if (power != null && power.getStandManifestation() instanceof WonderOfYouEntity
                && ((WonderOfYouEntity) power.getStandManifestation()).wasJustPerformedForFree(this)) {
            return 0;
        }
        return super.getStaminaCost(power);
    }

    @Override
    public IFormattableTextComponent getTranslatedName(IStandPower power, String key) {
        return new TranslationTextComponent(key, getTargetName(power));
    }

    private ITextComponent getTargetName(IStandPower power) {
        LivingEntity user = power != null ? power.getUser() : null;
        if (user == null || !user.level.isClientSide()) {
            return new TranslationTextComponent("rotp_wou.explosion.nothing");
        }
        if (hudTargetName == null || hudTargetTick != user.tickCount) {
            hudTargetTick = user.tickCount;
            RayTraceResult target = JojoModUtil.rayTrace(user, RANGE, entity -> entity != power.getStandManifestation());
            hudTargetName = target instanceof EntityRayTraceResult
                    ? ((EntityRayTraceResult) target).getEntity().getDisplayName()
                    : new TranslationTextComponent("rotp_wou.explosion.nothing");
        }
        return hudTargetName;
    }
}
