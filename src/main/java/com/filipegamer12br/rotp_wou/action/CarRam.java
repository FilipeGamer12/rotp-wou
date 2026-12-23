package com.filipegamer12br.rotp_wou.action;

import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.filipegamer12br.rotp_wou.init.InitSounds;
import com.github.standobyte.jojo.action.stand.StandEntityAction;

/** Enquanto ligado, quem ataca o usuário é atropelado por um carro que surge atrás. */
public class CarRam extends CalamityToggle {

    public CarRam(StandEntityAction.Builder builder) {
        super(builder, InitSounds.CALAMITY_CAR_ATTACK);
    }

    @Override
    protected boolean isEnabled(WonderOfYouEntity stand) {
        return stand.isCarAttackEnabled();
    }

    @Override
    protected void setEnabled(WonderOfYouEntity stand, boolean enabled) {
        stand.setCarAttackEnabled(enabled);
    }
}
