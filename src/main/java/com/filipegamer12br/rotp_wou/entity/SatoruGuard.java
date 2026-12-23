package com.filipegamer12br.rotp_wou.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.calamity.Accidents;
import com.filipegamer12br.rotp_wou.calamity.CalamityTargets;
import com.filipegamer12br.rotp_wou.calamity.CarSpawner;
import com.filipegamer12br.rotp_wou.init.InitStands;
import com.github.standobyte.jojo.power.impl.stand.IStandPower;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.monster.EndermanEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.SpectralArrowEntity;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.UseAction;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Disfarçado de Satoru Akefu, o Stand protege o usuário por conta própria: sorteia
 * calamidades contra quem o ameaça, gastando a stamina dele. Só existe no servidor.
 */
public class SatoruGuard {
    private static final double RADIUS = 16;
    private static final double ATTACKER_RADIUS = 64; // quem já atacou é alcançado de mais longe
    private static final int ATTACKER_MEMORY = 100;
    private static final int REACTION = 10;
    private static final float ARROW_SPEED = 3; // rápida o bastante para acertar quem corre

    private enum Calamity {
        STUMBLE(WouConfig.GUARD_STUMBLE_CHANCE, WouConfig.GUARD_STUMBLE_STAMINA),
        ARROW(WouConfig.GUARD_ARROW_CHANCE, WouConfig.GUARD_ARROW_STAMINA),
        LIGHTNING(WouConfig.GUARD_LIGHTNING_CHANCE, WouConfig.GUARD_STAMINA),
        CAR(WouConfig.GUARD_CAR_CHANCE, WouConfig.GUARD_CAR_STAMINA);

        private final ForgeConfigSpec.IntValue chance;
        private final ForgeConfigSpec.DoubleValue stamina;

        Calamity(ForgeConfigSpec.IntValue chance, ForgeConfigSpec.DoubleValue stamina) {
            this.chance = chance;
            this.stamina = stamina;
        }
    }

    private final WonderOfYouEntity stand;
    @Nullable
    private UUID attacker;
    private long attackTime;
    private long nextStrike;

    public SatoruGuard(WonderOfYouEntity stand) {
        this.stand = stand;
    }

    public void onAttack(Entity attacker) {
        this.attacker = attacker.getUUID();
        this.attackTime = stand.level.getGameTime();
    }

    public void tick(LivingEntity user) {
        long now = stand.level.getGameTime();
        if (!WouConfig.GUARD.get() || stand.tickCount % REACTION != 0 || now < nextStrike) {
            return;
        }
        IStandPower power = stand.getUserPower();
        if (power == null || !InitStands.LIGHTNING_STRIKE.get().isUnlocked(power)) {
            return;
        }
        LivingEntity threat = findThreat(user, now);
        if (threat == null) {
            return;
        }
        // Logo depois de um golpe o alvo não sofre dano: espera, para não gastar stamina à toa
        if (threat.invulnerableTime > threat.invulnerableDuration / 2F) {
            return;
        }
        if (strike(power, user, threat)) {
            nextStrike = now + WouConfig.GUARD_COOLDOWN.get();
            stand.faceTowards(threat);
        }
    }

    /** Sorteia uma calamidade pelas chances da config. Se ela não for possível, sorteia entre as que sobraram. */
    private boolean strike(IStandPower power, LivingEntity user, LivingEntity threat) {
        List<Calamity> calamities = new ArrayList<>(Arrays.asList(Calamity.values()));
        while (true) {
            int total = calamities.stream().mapToInt(calamity -> calamity.chance.get()).sum();
            if (total <= 0) {
                return false;
            }
            int roll = stand.getRandom().nextInt(total);
            Calamity drawn = null;
            for (Calamity calamity : calamities) {
                roll -= calamity.chance.get();
                if (roll < 0) {
                    drawn = calamity;
                    break;
                }
            }
            float cost = (float) (drawn.stamina.get() * WouConfig.GUARD_STAMINA_MULTIPLIER.get());
            if (power.getStamina() >= cost && cause(drawn, user, threat)) {
                power.consumeStamina(cost);
                return true;
            }
            calamities.remove(drawn);
        }
    }

    private boolean cause(Calamity calamity, LivingEntity user, LivingEntity threat) {
        switch (calamity) {
            case STUMBLE:
                if (!threat.isOnGround() || threat.isPassenger()) {
                    return false;
                }
                Accidents.stumble(damageSource(user, threat), user.position(), threat, 0);
                return true;
            case ARROW:
                return arrow(user, threat);
            case LIGHTNING:
                Accidents.lightning((ServerWorld) stand.level, damageSource(user, threat), threat, WouConfig.GUARD_DAMAGE.get().floatValue());
                return true;
            default:
                return CarSpawner.summonCar(user, threat, CarSpawner.Mode.RAM, true);
        }
    }

    private DamageSource damageSource(LivingEntity user, LivingEntity threat) {
        // Endermen escapam de qualquer dano indireto
        return threat instanceof EndermanEntity ? new EntityDamageSource("rotp_wou.calamity", user)
                : CalamityTargets.damageSource(stand, user);
    }

    /**
     * Habilidade oculta: só o Stand disfarçado a usa. A flecha envenena jogadores e, nos mobs, causa brilho.
     */
    private boolean arrow(LivingEntity user, LivingEntity threat) {
        if (threat instanceof EndermanEntity) {
            return false;
        }
        AbstractArrowEntity arrow = threat instanceof PlayerEntity ? poisonedArrow(threat)
                : new SpectralArrowEntity(EntityType.SPECTRAL_ARROW, stand.level);
        if (arrow == null) {
            return false;
        }
        arrow.setBaseDamage(WouConfig.GUARD_ARROW_DAMAGE.get() / ARROW_SPEED);
        return Accidents.shootFromNowhere((ServerWorld) stand.level, user, threat, arrow, ARROW_SPEED, 0, user, stand);
    }

    /** Retorna null se o veneno estiver desligado ou não afetar o alvo. */
    @Nullable
    private AbstractArrowEntity poisonedArrow(LivingEntity threat) {
        int duration = WouConfig.GUARD_ARROW_POISON.get();
        EffectInstance poison = new EffectInstance(Effects.POISON, duration);
        if (duration <= 0 || !threat.canBeAffected(poison)) {
            return null;
        }
        ArrowEntity arrow = new ArrowEntity(EntityType.ARROW, stand.level);
        arrow.addEffect(poison);
        return arrow;
    }

    @Nullable
    private LivingEntity findThreat(LivingEntity user, long now) {
        if (attacker != null) {
            Entity entity = now - attackTime <= ATTACKER_MEMORY ? ((ServerWorld) stand.level).getEntity(attacker) : null;
            if (entity instanceof LivingEntity && CalamityTargets.canBeAffected(user, entity)
                    && entity.distanceToSqr(user) < ATTACKER_RADIUS * ATTACKER_RADIUS) {
                return (LivingEntity) entity;
            }
            attacker = null;
        }
        LivingEntity nearest = null;
        for (LivingEntity entity : stand.level.getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(RADIUS),
                entity -> CalamityTargets.canBeAffected(user, entity) && isThreat(entity, user))) {
            if (nearest == null || entity.distanceToSqr(user) < nearest.distanceToSqr(user)) {
                nearest = entity;
            }
        }
        return nearest;
    }

    private boolean isThreat(LivingEntity entity, LivingEntity user) {
        if (entity instanceof MobEntity) {
            LivingEntity target = ((MobEntity) entity).getTarget();
            return (target == user || target == stand) && entity.canSee(target);
        }
        // Um jogador só é ameaça antes de atacar se já estiver com uma arma de longe apontada para o usuário
        return entity instanceof PlayerEntity && isAimingWeapon(entity) && CalamityTargets.isLookingAt(entity, user);
    }

    private static boolean isAimingWeapon(LivingEntity entity) {
        if (entity.isUsingItem()) {
            UseAction action = entity.getUseItem().getUseAnimation();
            return action == UseAction.BOW || action == UseAction.SPEAR || action == UseAction.CROSSBOW;
        }
        ItemStack held = entity.getMainHandItem();
        return held.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(held);
    }
}
