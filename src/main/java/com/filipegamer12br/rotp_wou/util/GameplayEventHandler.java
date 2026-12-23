package com.filipegamer12br.rotp_wou.util;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.calamity.CalamityTargets;
import com.filipegamer12br.rotp_wou.calamity.CarSpawner;
import com.filipegamer12br.rotp_wou.calamity.EffectImmunity;
import com.filipegamer12br.rotp_wou.entity.CarProjectileEntity;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.github.standobyte.jojo.power.impl.stand.IStandPower;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.PotionEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WonderOfYouAddon.MOD_ID)
public class GameplayEventHandler {
    private static final double TRIDENT_DROP_DISTANCE = 2.0D;

    private static final float ACTIVE_STAMINA_DRAIN = 2.0F;
    private static final float CAR_ATTACK_STAMINA_DRAIN = 4.0F;

    private static final String RETURNED_ARROW_TAG = WonderOfYouAddon.MOD_ID + ":returned";

    // Calamity Passive
    @SubscribeEvent
    public static void onHurtEvent(LivingHurtEvent event) {
        LivingEntity user = event.getEntityLiving();
        if (user.level.isClientSide() || !user.isAlive()) {
            return;
        }
        WonderOfYouEntity stand = CalamityTargets.getActiveStand(user);
        if (stand == null || !stand.isCalamityPassiveEnabled()) {
            return;
        }

        float damage = event.getAmount();
        event.setAmount(damage * (1 - WouConfig.PASSIVE_REDUCTION.get().floatValue()));

        DamageSource source = event.getSource();
        // Dano que já é um reflexo não é refletido de novo
        if (source instanceof EntityDamageSource && ((EntityDamageSource) source).isThorns()) {
            return;
        }

        Entity attacker = CalamityTargets.getResponsible(source.getEntity());
        if (attacker == user || !(attacker instanceof PlayerEntity || attacker instanceof MobEntity)) {
            return;
        }
        LivingEntity victim = (LivingEntity) attacker;
        float reflected = damage * WouConfig.PASSIVE_REFLECT.get().floatValue();
        if (reflected > 0) {
            victim.hurt(DamageSource.thorns(user), reflected);
        }
        int slowness = WouConfig.PASSIVE_SLOWNESS.get();
        if (slowness > 0) {
            victim.addEffect(new EffectInstance(Effects.MOVEMENT_SLOWDOWN, slowness, 1, false, false, true)); // Lentidão II
        }
    }

    // Calamity Passive: nega fome, veneno e wither
    @SubscribeEvent
    public static void onEffectApplicable(PotionEvent.PotionApplicableEvent event) {
        if (!EffectImmunity.isNegated(event.getPotionEffect().getEffect())) {
            return;
        }
        WonderOfYouEntity stand = CalamityTargets.getActiveStand(event.getEntityLiving());
        if (stand != null && stand.isCalamityPassiveEnabled()) {
            event.setResult(Event.Result.DENY);
        }
    }

    // Calamity Active: projéteis
    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getEntity() instanceof ProjectileEntity)
                || event.getRayTraceResult().getType() != RayTraceResult.Type.ENTITY) {
            return;
        }
        Entity entityHit = ((EntityRayTraceResult) event.getRayTraceResult()).getEntity();
        if (!(entityHit instanceof LivingEntity)) {
            return;
        }
        LivingEntity user = (LivingEntity) entityHit;
        WonderOfYouEntity stand = CalamityTargets.getActiveStand(user);
        if (stand == null || !stand.isCalamityActiveEnabled()) {
            return;
        }

        ProjectileEntity projectile = (ProjectileEntity) event.getEntity();
        event.setCanceled(true);
        if (projectile instanceof AbstractArrowEntity) {
            // Com perfuração, a flecha testaria o mesmo impacto cancelado para sempre
            ((AbstractArrowEntity) projectile).setPierceLevel((byte) 0);
        }
        Entity shooter = projectile.getOwner();
        if (shooter == user) {
            return; // a flecha que acabou de ser devolvida ainda está saindo de perto do usuário
        }
        if (user.level.isClientSide()) {
            // Se a flecha volta ou some, quem decide é o servidor
            if (!(projectile instanceof AbstractArrowEntity)) {
                projectile.remove();
            }
            return;
        }
        stand.getPursuitMeter().onAttack(user, CalamityTargets.getResponsible(shooter));

        if (projectile instanceof TridentEntity) {
            dropTrident(user, (TridentEntity) projectile);
        } else if (!(projectile instanceof AbstractArrowEntity)
                || !returnArrow(user, shooter, (AbstractArrowEntity) projectile)) {
            projectile.remove();
        }
    }

    /** "Por azar", a flecha volta para quem atirou. */
    private static boolean returnArrow(LivingEntity user, Entity shooter, AbstractArrowEntity arrow) {
        if (!WouConfig.RETURN_ARROWS.get() || !CalamityTargets.canBeAffected(user, shooter)
                || arrow.getTags().contains(RETURNED_ARROW_TAG)) {
            return false;
        }
        arrow.addTag(RETURNED_ARROW_TAG); // entre dois usuários do Stand, não fica indo e voltando
        arrow.setOwner(user);
        arrow.pickup = AbstractArrowEntity.PickupStatus.DISALLOWED;
        double x = shooter.getX() - arrow.getX();
        double y = shooter.getY(0.4D) - arrow.getY();
        double z = shooter.getZ() - arrow.getZ();
        double distance = Math.sqrt(x * x + z * z);
        double speed = 2.0D;
        // Compensa a queda da flecha durante o voo
        double flight = distance / speed;
        arrow.shoot(x, y + 0.025D * flight * flight, z, (float) speed, 1.0F);
        arrow.hasImpulse = true;
        return true;
    }

    /** O tridente perde toda a energia cinética e cai a cerca de 2 blocos do usuário, no lado de onde veio. */
    private static void dropTrident(LivingEntity user, TridentEntity trident) {
        Vector3d motion = trident.getDeltaMovement();
        Vector3d away = new Vector3d(-motion.x, 0, -motion.z);
        boolean movesSideways = away.lengthSqr() > 1.0E-4D;
        if (!movesSideways) {
            if (motion.lengthSqr() < 0.25D) {
                return; // já foi parado e está apenas caindo
            }
            away = new Vector3d(trident.getX() - user.getX(), 0, trident.getZ() - user.getZ());
            if (away.lengthSqr() < 1.0E-4D) {
                away = new Vector3d(1, 0, 0);
            }
        }
        away = away.normalize();

        double y = Math.min(trident.getY(), user.getY() + user.getBbHeight());
        y = Math.max(y, user.getY() + 0.1D);
        Vector3d start = new Vector3d(user.getX(), y, user.getZ());
        Vector3d end = start.add(away.scale(TRIDENT_DROP_DISTANCE));
        // Não atravessa paredes
        RayTraceResult wall = user.level.clip(new RayTraceContext(start, end,
                RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, trident));
        if (wall.getType() != RayTraceResult.Type.MISS) {
            end = wall.getLocation().subtract(away.scale(0.1D));
        }

        trident.setDeltaMovement(Vector3d.ZERO);
        trident.setPos(end.x, end.y, end.z);
        trident.hasImpulse = true; // envia a nova posição aos clientes imediatamente
    }

    // Calamity Active e Car Attack: gasto contínuo de stamina
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        // O evento é disparado duas vezes por tick (START e END)
        if (event.phase != TickEvent.Phase.END || event.player.level.isClientSide()) {
            return;
        }
        PlayerEntity user = event.player;
        WonderOfYouEntity stand = CalamityTargets.getActiveStand(user);
        if (stand == null) {
            return;
        }

        float drain = 0;
        if (stand.isCalamityActiveEnabled()) {
            drain += ACTIVE_STAMINA_DRAIN;
        }
        if (stand.isCarAttackEnabled()) {
            drain += CAR_ATTACK_STAMINA_DRAIN;
        }
        if (drain > 0) {
            drainStamina(stand, drain);
        }
    }

    private static void drainStamina(WonderOfYouEntity stand, float amount) {
        IStandPower power = stand.getUserPower();
        if (power == null || power.getMaxStamina() <= 0) {
            return;
        }
        // Compensa a regeneração natural, para que o valor seja a perda real por tick
        amount += Math.max(power.getStaminaTickGain(), 0);
        power.consumeStamina(Math.min(amount, power.getStamina()));
        if (power.getStamina() <= 0) {
            stand.setIsCalamityActiveEnabled(false);
            stand.setCarAttackEnabled(false);
        }
    }

    // Car Attack
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        LivingEntity target = event.getEntityLiving();
        if (target.level.isClientSide()) {
            return;
        }
        WonderOfYouEntity stand = target instanceof WonderOfYouEntity ? (WonderOfYouEntity) target : CalamityTargets.getActiveStand(target);
        if (stand == null) {
            return;
        }
        LivingEntity user = stand.getUser() != null ? stand.getUser() : stand;

        // O usuário não é ferido pela explosão do próprio carro
        Entity directEntity = event.getSource().getDirectEntity();
        if (directEntity instanceof CarProjectileEntity
                && user.getUUID().equals(((CarProjectileEntity) directEntity).getOwnerUUID())) {
            event.setCanceled(true);
            return;
        }

        Entity attacker = CalamityTargets.getResponsible(event.getSource().getEntity());
        if (attacker == null || attacker == user) {
            return;
        }
        stand.getGuard().onAttack(attacker);
        if (stand.isCalamityActiveEnabled()) {
            stand.getPursuitMeter().onAttack(user, attacker);
        }
        if (stand.isCarAttackEnabled() && attacker instanceof LivingEntity
                && attacker.level == user.level
                && CarSpawner.ramAttacker(user, (LivingEntity) attacker)) {
            // Só o ataque que faz o carro surgir é anulado; durante o cooldown o dano é normal
            event.setCanceled(true);
        }
    }
}
