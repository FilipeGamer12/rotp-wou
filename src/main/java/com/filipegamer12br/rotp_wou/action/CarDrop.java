package com.filipegamer12br.rotp_wou.action;

import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.calamity.CalamityTargets;
import com.filipegamer12br.rotp_wou.calamity.CarSpawner;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.filipegamer12br.rotp_wou.init.InitSounds;
import com.github.standobyte.jojo.action.stand.StandEntityAction;

import net.minecraft.entity.LivingEntity;
import net.minecraft.world.server.ServerWorld;

/** Car Attack: um carro cai sobre o alvo na mira. */
public class CarDrop extends InstantCalamity {
    private static final double RANGE = 64;

    public CarDrop(StandEntityAction.Builder builder) {
        super(builder);
    }

    @Override
    protected boolean perform(ServerWorld world, WonderOfYouEntity stand, LivingEntity user) {
        LivingEntity target = CalamityTargets.aimAtLiving(stand, user, RANGE);
        if (target == null || !CarSpawner.summonCar(user, target, CarSpawner.Mode.DROP, true)) {
            return false;
        }
        stand.playSound(InitSounds.CALAMITY_CAR_ATTACK.get(), 1F, 1F);
        return true;
    }

    @Override
    protected int getSuccessCooldown() {
        return WouConfig.CAR_DROP_COOLDOWN.get();
    }
}
