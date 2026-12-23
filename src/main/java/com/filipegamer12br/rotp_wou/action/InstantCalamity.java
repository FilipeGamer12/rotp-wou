package com.filipegamer12br.rotp_wou.action;

import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.github.standobyte.jojo.action.stand.StandEntityAction;
import com.github.standobyte.jojo.entity.stand.StandEntity;
import com.github.standobyte.jojo.entity.stand.StandEntityTask;
import com.github.standobyte.jojo.power.impl.stand.IStandPower;

import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

/** Habilidade com alvo. Se não acontecer nada (sem alvo, por exemplo), não gasta stamina nem entra em recarga. */
public abstract class InstantCalamity extends StandEntityAction {

    protected InstantCalamity(StandEntityAction.Builder builder) {
        super(builder);
    }

    /** Só no servidor. Retorna se a habilidade teve efeito. */
    protected abstract boolean perform(ServerWorld world, WonderOfYouEntity stand, LivingEntity user);

    /** Recarga em ticks depois de um uso com efeito. */
    protected int getSuccessCooldown() {
        return 0;
    }

    @Override
    public void standPerform(World world, StandEntity standEntity, IStandPower userPower, StandEntityTask task) {
        if (world.isClientSide() || !(standEntity instanceof WonderOfYouEntity) || userPower.getUser() == null) {
            return;
        }
        WonderOfYouEntity stand = (WonderOfYouEntity) standEntity;
        boolean success = perform((ServerWorld) world, stand, userPower.getUser());
        stand.setActionCharged(this, success);
        if (success && getSuccessCooldown() > 0 && !userPower.isUserCreative()) {
            userPower.setCooldownTimer(this, getSuccessCooldown());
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
}
