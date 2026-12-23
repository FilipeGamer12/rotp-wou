package com.filipegamer12br.rotp_wou.action;

import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.github.standobyte.jojo.action.stand.StandEntityAction;

/** O Stand assume a aparência de Satoru Akefu, diretor do hospital, visível até para quem não é usuário de Stand. */
public class AkefuDisguise extends CalamityToggle {

    public AkefuDisguise(StandEntityAction.Builder builder) {
        super(builder, null);
    }

    @Override
    protected boolean isEnabled(WonderOfYouEntity stand) {
        return stand.isDisguised();
    }

    @Override
    protected void setEnabled(WonderOfYouEntity stand, boolean enabled) {
        stand.setDisguised(enabled);
        if (!enabled && !stand.isCloseToUser()) {
            stand.retractStand(false); // volta para perto do usuário
        }
    }
}
