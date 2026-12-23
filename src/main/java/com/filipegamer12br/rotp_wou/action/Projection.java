package com.filipegamer12br.rotp_wou.action;

import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.calamity.CalamityTargets;
import com.filipegamer12br.rotp_wou.calamity.Haunting;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.filipegamer12br.rotp_wou.init.InitSounds;
import com.github.standobyte.jojo.action.stand.StandEntityAction;

import net.minecraft.entity.LivingEntity;
import net.minecraft.world.server.ServerWorld;

/** Cópias falsas do Stand e sons de calamidade assombram o alvo. Não causa dano. */
public class Projection extends InstantCalamity {
    private static final double RANGE = 64;

    public Projection(StandEntityAction.Builder builder) {
        super(builder);
    }

    @Override
    protected boolean perform(ServerWorld world, WonderOfYouEntity stand, LivingEntity user) {
        LivingEntity target = CalamityTargets.aimAtLiving(stand, user, RANGE);
        if (target == null || !Haunting.start(user, target, stand.getStandSkin())) {
            return false;
        }
        stand.playSound(InitSounds.CALAMITY3.get(), 1F, 1F);
        return true;
    }

    @Override
    protected int getSuccessCooldown() {
        return WouConfig.PROJECTION_COOLDOWN.get();
    }
}
