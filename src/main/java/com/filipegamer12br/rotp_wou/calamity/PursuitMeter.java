package com.filipegamer12br.rotp_wou.calamity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;

/**
 * Mede o quanto cada inimigo está perseguindo o usuário (0 a 100).
 * Quanto maior o valor, mais frequentes e mais graves são os acidentes. Só existe no servidor.
 */
public class PursuitMeter {
    static final int SAMPLE_TICKS = 5;
    private static final float MAX = 100;
    private static final double SPRINT_SPEED = 0.28D;
    private static final int ATTACK_GAIN_INTERVAL = 10;

    private final WonderOfYouEntity stand;
    private final Map<UUID, Pursuer> pursuers = new HashMap<>();

    public PursuitMeter(WonderOfYouEntity stand) {
        this.stand = stand;
    }

    public float get(Entity entity) {
        Pursuer pursuer = pursuers.get(entity.getUUID());
        return pursuer == null ? 0 : pursuer.value;
    }

    public void clear() {
        pursuers.clear();
    }

    public void onAttack(LivingEntity user, Entity attacker) {
        if (!CalamityTargets.canBeAffected(user, attacker)) {
            return;
        }
        Pursuer pursuer = getOrCreate(attacker);
        long now = user.level.getGameTime();
        // Ataques em sequência (barragem) contam como um só
        if (now - pursuer.lastAttackGain >= ATTACK_GAIN_INTERVAL) {
            pursuer.lastAttackGain = now;
            pursuer.add(WouConfig.GAIN_ATTACK.get().floatValue());
        }
    }

    private Pursuer getOrCreate(Entity entity) {
        return pursuers.computeIfAbsent(entity.getUUID(), id -> new Pursuer(entity.position()));
    }

    public void tick(LivingEntity user) {
        if (stand.tickCount % SAMPLE_TICKS != 0 || !(user.level instanceof ServerWorld)) {
            return;
        }
        ServerWorld world = (ServerWorld) user.level;
        double radius = WouConfig.PURSUIT_RADIUS.get();

        Set<UUID> inRange = new HashSet<>();
        for (LivingEntity entity : world.getEntitiesOfClass(LivingEntity.class,
                user.getBoundingBox().inflate(radius), entity -> CalamityTargets.canBeAffected(user, entity))) {
            inRange.add(entity.getUUID());
            updateValue(user, entity, getOrCreate(entity));
        }

        for (Iterator<Map.Entry<UUID, Pursuer>> it = pursuers.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Pursuer> entry = it.next();
            Pursuer pursuer = entry.getValue();
            Entity entity = world.getEntity(entry.getKey());
            if (!CalamityTargets.canBeAffected(user, entity)) {
                it.remove();
                continue;
            }
            if (!inRange.contains(entry.getKey())) {
                pursuer.lastPos = entity.position();
                pursuer.add(-perSample(WouConfig.DECAY_IDLE.get()));
                if (pursuer.value <= 0) {
                    it.remove();
                    continue;
                }
            }
            tickAccidents(world, user, (LivingEntity) entity, pursuer);
        }
    }

    private void updateValue(LivingEntity user, LivingEntity entity, Pursuer pursuer) {
        Vector3d movement = entity.position().subtract(pursuer.lastPos);
        pursuer.lastPos = entity.position();

        double gain = pursuitGain(entity, user, movement);
        if (stand.isDisguised()) {
            // Disfarçado, perseguir o "Satoru Akefu" também atrai a calamidade
            gain = Math.max(gain, pursuitGain(entity, stand, movement));
        }
        if (gain > 0) {
            pursuer.add(perSample(gain));
        } else {
            boolean retreating = speedTowards(entity, user, movement) < -0.05D;
            pursuer.add(-perSample(retreating ? WouConfig.DECAY_RETREAT.get() : WouConfig.DECAY_IDLE.get()));
        }
    }

    private static double pursuitGain(LivingEntity entity, LivingEntity target, Vector3d movement) {
        double speed = speedTowards(entity, target, movement);
        boolean mob = entity instanceof MobEntity;
        // Um mob que só passa por perto não está perseguindo ninguém
        if (mob && ((MobEntity) entity).getTarget() != target) {
            return 0;
        }

        double gain = mob ? WouConfig.GAIN_MOB_TARGET.get() : 0;
        if (speed > 0.05D) {
            gain += WouConfig.GAIN_APPROACH.get() * Math.min(speed / SPRINT_SPEED, 1);
        }
        if (entity instanceof PlayerEntity && CalamityTargets.isLookingAt(entity, target)) {
            // Quem recua olhando para trás não está perseguindo
            if (speed > -0.05D || entity.isUsingItem()) {
                gain += WouConfig.GAIN_LOOK.get() * (entity.isUsingItem() ? 2 : 1);
            }
        }
        return gain;
    }

    /** Velocidade (blocos por tick) na direção do alvo; negativa quando se afasta. */
    static double speedTowards(LivingEntity entity, LivingEntity target, Vector3d movement) {
        Vector3d direction = target.position().subtract(entity.position()).multiply(1, 0, 1);
        double distance = direction.length();
        // Movimentos longos demais em um intervalo são teleportes
        if (distance < 1.0E-3D || movement.lengthSqr() > 100) {
            return 0;
        }
        return movement.dot(direction.scale(1 / distance)) / SAMPLE_TICKS;
    }

    private void tickAccidents(ServerWorld world, LivingEntity user, LivingEntity target, Pursuer pursuer) {
        long now = world.getGameTime();
        float threshold = WouConfig.ACCIDENT_THRESHOLD.get().floatValue();
        float severity = threshold >= MAX ? 1 : MathHelper.clamp((pursuer.value - threshold) / (MAX - threshold), 0, 1);

        if (pursuer.rainHits > 0 && now >= pursuer.nextRainHit) {
            pursuer.nextRainHit = now + 10;
            // Encontrar um abrigo acaba com a chuva de balas
            pursuer.rainHits = Accidents.rainHit(world, stand, user, target, severity) ? pursuer.rainHits - 1 : 0;
        }

        if (pursuer.value < threshold) {
            return;
        }
        // Único sinal visível de que a calamidade está a caminho
        world.sendParticles(ParticleTypes.SMOKE, target.getX(), target.getY(0.5D), target.getZ(),
                1 + (int) (severity * 4), 0.3D, 0.5D, 0.3D, 0.01D);

        if (pursuer.nextAccident == 0) {
            pursuer.nextAccident = now + 10; // o primeiro acidente não é instantâneo
        } else if (now >= pursuer.nextAccident) {
            int max = WouConfig.ACCIDENT_MAX_INTERVAL.get();
            int min = Math.min(WouConfig.ACCIDENT_MIN_INTERVAL.get(), max);
            pursuer.nextAccident = now + (int) MathHelper.lerp(severity, max, min) + world.random.nextInt(10);
            if (Accidents.trigger(world, stand, user, target, severity) == Accidents.Type.RAIN) {
                pursuer.rainHits = 4 + (int) (severity * 4);
                pursuer.nextRainHit = now;
            }
        }
    }

    private static float perSample(double perSecond) {
        return (float) (perSecond * SAMPLE_TICKS / 20);
    }

    private static class Pursuer {
        private float value;
        private Vector3d lastPos;
        private long lastAttackGain = Long.MIN_VALUE / 2;
        private long nextAccident;
        private long nextRainHit;
        private int rainHits;

        private Pursuer(Vector3d pos) {
            this.lastPos = pos;
        }

        private void add(float amount) {
            value = MathHelper.clamp(value + amount, 0, MAX);
        }
    }
}
