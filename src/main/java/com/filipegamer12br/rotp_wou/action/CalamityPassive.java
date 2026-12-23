package com.filipegamer12br.rotp_wou.action;

import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.filipegamer12br.rotp_wou.init.InitSounds;
import com.github.standobyte.jojo.action.stand.StandEntityAction;

public class CalamityPassive extends CalamityToggle {

    public CalamityPassive(StandEntityAction.Builder builder) {
        super(builder, InitSounds.CALAMITY2);
    }

    @Override
    protected boolean isEnabled(WonderOfYouEntity stand) {
        return stand.isCalamityPassiveEnabled();
    }

    @Override
    protected void setEnabled(WonderOfYouEntity stand, boolean enabled) {
        stand.setIsCalamityPassiveEnabled(enabled);
        if (enabled) {
            stand.setIsCalamityActiveEnabled(false); // as duas não ficam ativas juntas
        }
    }
}
