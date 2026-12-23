package com.filipegamer12br.rotp_wou.action;

import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.filipegamer12br.rotp_wou.init.InitSounds;
import com.github.standobyte.jojo.action.stand.StandEntityAction;

public class CalamityActive extends CalamityToggle {

    public CalamityActive(StandEntityAction.Builder builder) {
        super(builder, InitSounds.CALAMITY3);
    }

    @Override
    protected boolean isEnabled(WonderOfYouEntity stand) {
        return stand.isCalamityActiveEnabled();
    }

    @Override
    protected void setEnabled(WonderOfYouEntity stand, boolean enabled) {
        stand.setIsCalamityActiveEnabled(enabled);
        if (enabled) {
            stand.setIsCalamityPassiveEnabled(false); // as duas não ficam ativas juntas
        }
    }
}
