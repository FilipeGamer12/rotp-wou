package com.filipegamer12br.rotp_wou.action;

import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.github.standobyte.jojo.action.ActionConditionResult;
import com.github.standobyte.jojo.action.stand.StandEntityAction;
import com.github.standobyte.jojo.entity.stand.StandEntity;
import com.github.standobyte.jojo.entity.stand.StandEntityTask;
import com.github.standobyte.jojo.power.impl.stand.IStandPower;

import net.minecraft.util.SoundEvent;
import net.minecraft.world.World;

/** Habilidade que liga e desliga uma calamidade. Só ligar custa stamina. */
public abstract class CalamityToggle extends StandEntityAction {
    private final Supplier<SoundEvent> enableSound;

    protected CalamityToggle(StandEntityAction.Builder builder, @Nullable Supplier<SoundEvent> enableSound) {
        super(builder);
        this.enableSound = enableSound;
    }

    protected abstract boolean isEnabled(WonderOfYouEntity stand);

    protected abstract void setEnabled(WonderOfYouEntity stand, boolean enabled);

    /** O custo já foi pago, então desligar (ou trocar de variação) é de graça. */
    protected boolean isAlreadyPaid(WonderOfYouEntity stand) {
        return isEnabled(stand);
    }

    @Override
    public void standPerform(World world, StandEntity standEntity, IStandPower userPower, StandEntityTask task) {
        if (!world.isClientSide() && standEntity instanceof WonderOfYouEntity) {
            WonderOfYouEntity stand = (WonderOfYouEntity) standEntity;
            boolean enable = !isEnabled(stand);
            boolean charged = enable && !isAlreadyPaid(stand);
            setEnabled(stand, enable);
            stand.setActionCharged(this, charged);
            if (enable && enableSound != null) {
                stand.playSound(enableSound.get(), 1F, 1F);
            }
        }
    }

    @Override
    public float getStaminaCost(IStandPower power) {
        return isFree(power) ? 0 : super.getStaminaCost(power);
    }

    @Override
    public float getStaminaCostTicking(IStandPower power) {
        return isFree(power) ? 0 : super.getStaminaCostTicking(power);
    }

    private boolean isFree(IStandPower power) {
        if (power == null || !(power.getStandManifestation() instanceof WonderOfYouEntity)) {
            return false;
        }
        WonderOfYouEntity stand = (WonderOfYouEntity) power.getStandManifestation();
        if (stand.wasJustPerformedForFree(this)) {
            return true;
        }
        return isAlreadyPaid(stand) && !stand.wasJustPerformedAsPaid(this);
    }

    @Override
    public boolean greenSelection(IStandPower power, ActionConditionResult conditionCheck) {
        return power != null && power.getStandManifestation() instanceof WonderOfYouEntity
                && isEnabled((WonderOfYouEntity) power.getStandManifestation());
    }
}
