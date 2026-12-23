package com.filipegamer12br.rotp_wou.calamity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.math.vector.Vector3d;

/** Calamity Passive: quem tenta chegar perto do usuário tropeça e fica com náusea. Só existe no servidor. */
public class ApproachGuard {
    private static final double MIN_SPEED = 0.05D;

    private final WonderOfYouEntity stand;
    private final Map<UUID, Approach> approaches = new HashMap<>();

    public ApproachGuard(WonderOfYouEntity stand) {
        this.stand = stand;
    }

    public void clear() {
        approaches.clear();
    }

    public void tick(LivingEntity user) {
        if (stand.tickCount % PursuitMeter.SAMPLE_TICKS != 0) {
            return;
        }
        long now = user.level.getGameTime();
        double radius = WouConfig.PASSIVE_STUMBLE_RADIUS.get();
        for (LivingEntity entity : user.level.getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(radius),
                entity -> CalamityTargets.canBeAffected(user, entity) && entity.distanceToSqr(user) < radius * radius)) {
            Approach approach = approaches.get(entity.getUUID());
            if (approach == null) {
                approaches.put(entity.getUUID(), new Approach(entity.position(), now));
                continue;
            }
            // Fora do raio a posição anterior fica desatualizada
            boolean continuous = now - approach.lastSeen <= PursuitMeter.SAMPLE_TICKS;
            Vector3d movement = entity.position().subtract(approach.lastPos);
            approach.lastPos = entity.position();
            approach.lastSeen = now;
            if (continuous && now >= approach.nextStumble && entity.isOnGround() && !entity.isPassenger()
                    && isApproaching(entity, user, movement)) {
                approach.nextStumble = now + WouConfig.PASSIVE_STUMBLE_INTERVAL.get() + entity.getRandom().nextInt(40);
                stumble(user, entity);
            }
        }
        approaches.values().removeIf(approach -> now - approach.lastSeen > 20 && now >= approach.nextStumble);
    }

    private static boolean isApproaching(LivingEntity entity, LivingEntity user, Vector3d movement) {
        // Um mob que só passa por perto não está atrás do usuário
        return (!(entity instanceof MobEntity) || ((MobEntity) entity).getTarget() == user)
                && PursuitMeter.speedTowards(entity, user, movement) > MIN_SPEED;
    }

    private void stumble(LivingEntity user, LivingEntity entity) {
        Accidents.stumble(CalamityTargets.damageSource(stand, user), user.position(), entity, 0);
        int nausea = WouConfig.PASSIVE_NAUSEA.get();
        if (nausea > 0) {
            entity.addEffect(new EffectInstance(Effects.CONFUSION, nausea, 0, false, false, true));
        }
    }

    private static class Approach {
        private Vector3d lastPos;
        private long lastSeen;
        private long nextStumble;

        private Approach(Vector3d pos, long now) {
            this.lastPos = pos;
            this.lastSeen = now;
        }
    }
}
