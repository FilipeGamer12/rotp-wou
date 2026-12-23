package com.filipegamer12br.rotp_wou.calamity;

import java.util.UUID;

import javax.annotation.Nullable;

import com.filipegamer12br.rotp_wou.entity.CarProjectileEntity;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.filipegamer12br.rotp_wou.init.InitStands;
import com.github.standobyte.jojo.action.ActionTarget;
import com.github.standobyte.jojo.entity.stand.StandEntity;
import com.github.standobyte.jojo.power.impl.stand.IStandPower;
import com.github.standobyte.jojo.util.mod.JojoModUtil;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.merchant.villager.AbstractVillagerEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IndirectEntityDamageSource;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;

public class CalamityTargets {
    private static final double LOOK_COS = Math.cos(Math.toRadians(12));

    private CalamityTargets() {}

    /** Retorna o Wonder of You invocado por esta entidade, ou null. */
    @Nullable
    public static WonderOfYouEntity getActiveStand(LivingEntity user) {
        IStandPower power = IStandPower.getStandPowerOptional(user).orElse(null);
        if (power != null && power.getType() == InitStands.WONDER_OF_YOU.getStandType() && power.isActive()
                && power.getStandManifestation() instanceof WonderOfYouEntity) {
            return (WonderOfYouEntity) power.getStandManifestation();
        }
        return null;
    }

    /** Se o atacante for um Stand, quem sofre a calamidade é o usuário dele. */
    @Nullable
    public static Entity getResponsible(@Nullable Entity attacker) {
        return attacker instanceof StandEntity ? ((StandEntity) attacker).getUser() : attacker;
    }

    /** Aliados, pets, aldeões e Stands não são atingidos pela calamidade. */
    public static boolean canBeAffected(LivingEntity user, @Nullable Entity entity) {
        return entity != null && entity.level == user.level && canBeAffected(user.getUUID(), user, entity);
    }

    /** Como acima, mas o usuário pode estar em outra dimensão ou fora do servidor (user == null). */
    public static boolean canBeAffected(UUID userId, @Nullable LivingEntity user, @Nullable Entity entity) {
        if (!(entity instanceof PlayerEntity || entity instanceof MobEntity)
                || entity.getUUID().equals(userId) || !entity.isAlive() || entity.isSpectator()
                || user != null && user.isAlliedTo(entity)) {
            return false;
        }
        if (entity instanceof PlayerEntity && ((PlayerEntity) entity).abilities.invulnerable) {
            return false;
        }
        if (entity instanceof TameableEntity && userId.equals(((TameableEntity) entity).getOwnerUUID())) {
            return false;
        }
        return !(entity instanceof AbstractVillagerEntity) && !(entity instanceof CarProjectileEntity)
                && !(entity instanceof StandEntity);
    }

    /** Para onde o usuário mira. Passeando longe dele, o Stand disfarçado não consegue mirar por ele. */
    public static RayTraceResult aim(WonderOfYouEntity stand, LivingEntity user, double range) {
        Entity aiming = stand.isManuallyControlled() ? stand : user;
        return JojoModUtil.rayTrace(aiming, range, entity -> entity != stand && entity != user, 0.25D);
    }

    /** Mira como as outras habilidades do RotP, a não ser que o Stand esteja longe do usuário, passeando. */
    public static RayTraceResult aimWithStand(StandEntity stand, @Nullable LivingEntity user, double range, ActionTarget target) {
        if (user != null && stand instanceof WonderOfYouEntity && ((WonderOfYouEntity) stand).isWandering()) {
            return aim((WonderOfYouEntity) stand, user, range);
        }
        return stand.aimWithStandOrUser(range, target);
    }

    /** O ser vivo na mira do usuário. Mirando em um Stand, o alvo é o usuário dele. */
    @Nullable
    public static LivingEntity aimAtLiving(WonderOfYouEntity stand, LivingEntity user, double range) {
        RayTraceResult aim = aim(stand, user, range);
        if (!(aim instanceof EntityRayTraceResult)) {
            return null;
        }
        Entity target = getResponsible(((EntityRayTraceResult) aim).getEntity());
        return target instanceof LivingEntity && target != user && target.isAlive()
                && !(target instanceof CarProjectileEntity) ? (LivingEntity) target : null;
    }

    public static boolean isLookingAt(LivingEntity entity, Entity target) {
        Vector3d toTarget = target.getBoundingBox().getCenter().subtract(entity.getEyePosition(1.0F));
        double distance = toTarget.length();
        if (distance < 1.0E-4D) {
            return true;
        }
        // De perto o alvo ocupa um ângulo maior da visão
        double cos = distance < 5 ? 0.75D : LOOK_COS;
        return entity.getLookAngle().dot(toTarget.scale(1 / distance)) > cos && entity.canSee(target);
    }

    public static DamageSource damageSource(Entity direct, LivingEntity user) {
        return new IndirectEntityDamageSource("rotp_wou.calamity", direct, user);
    }
}
