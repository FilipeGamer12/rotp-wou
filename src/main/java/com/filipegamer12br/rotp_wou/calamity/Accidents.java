package com.filipegamer12br.rotp_wou.calamity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.entity.CalamityDebrisEntity;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;

import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.LightningBoltEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;

/** Os acidentes da Calamity Active, escolhidos conforme o que existe em volta do alvo. */
public class Accidents {
    private static final int CEILING_RANGE = 12;
    private static final int MIN_FALL = 3;

    public enum Type { RAIN, DEBRIS, STUMBLE, DROP_ITEM }

    private Accidents() {}

    @Nullable
    public static Type trigger(ServerWorld world, WonderOfYouEntity stand, LivingEntity user, LivingEntity target, float severity) {
        Random random = world.random;
        List<Type> options = new ArrayList<>();

        if (isInRain(world, target)) {
            add(options, Type.RAIN, 4);
        }
        Debris debris = findDebris(world, target, random);
        if (debris != null) {
            add(options, Type.DEBRIS, 4);
        }
        if (target.isOnGround() && !target.isPassenger()) {
            add(options, Type.STUMBLE, 2);
        }
        // Perder o item da mão é grave: só com o medidor já alto
        if (severity >= 0.35F && canDropItem(target)) {
            add(options, Type.DROP_ITEM, 1);
        }
        if (options.isEmpty()) {
            return null;
        }

        Type type = options.get(random.nextInt(options.size()));
        switch (type) {
            case DEBRIS:
                dropDebris(world, user, target, debris, severity);
                break;
            case STUMBLE:
                stumble(CalamityTargets.damageSource(stand, user), user.position(), target, severity);
                break;
            case DROP_ITEM:
                dropItem((PlayerEntity) target);
                break;
            default: // a chuva é aplicada aos poucos por PursuitMeter
                break;
        }
        return type;
    }

    private static void add(List<Type> options, Type type, int weight) {
        for (int i = 0; i < weight; i++) {
            options.add(type);
        }
    }

    public static float damage(float base, float severity) {
        return (float) (base * (0.5F + severity) * WouConfig.ACCIDENT_DAMAGE.get());
    }

    // ---------------------------------------- Chuva ----------------------------------------

    private static boolean isInRain(ServerWorld world, LivingEntity target) {
        return world.isRainingAt(new BlockPos(target.getX(), target.getBoundingBox().maxY, target.getZ()));
    }

    /** As gotas ferem como balas. Retorna false se o alvo não está mais na chuva. */
    public static boolean rainHit(ServerWorld world, WonderOfYouEntity stand, LivingEntity user, LivingEntity target, float severity) {
        if (!isInRain(world, target)) {
            return false;
        }
        target.hurt(CalamityTargets.damageSource(stand, user), damage(1.25F, severity));
        world.sendParticles(ParticleTypes.FALLING_WATER, target.getX(), target.getY(1.0D) + 1.5D, target.getZ(),
                30, 0.5D, 0.5D, 0.5D, 0);
        world.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.7D), target.getZ(),
                8, 0.3D, 0.4D, 0.3D, 0.2D);
        world.playSound(null, target.blockPosition(), SoundEvents.ARROW_HIT, SoundCategory.HOSTILE, 0.6F, 1.8F);
        return true;
    }

    // ---------------------------------------- Raio ----------------------------------------

    /** Um raio que só fere o alvo: não põe fogo no cenário nem atinge quem está em volta. */
    public static void lightning(ServerWorld world, DamageSource source, LivingEntity target, float damage) {
        LightningBoltEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
        if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.moveTo(target.position());
            world.addFreshEntity(bolt);
        }
        if (target.hurt(source, damage)) {
            target.setSecondsOnFire(3);
        }
    }

    // ---------------------------------------- Flecha ----------------------------------------

    /**
     * A flecha surge do nada a poucos blocos do alvo, com o caminho livre até ele.
     * Retorna false se não houver de onde atirar. As entidades de "bystanders" nunca ficam na linha de tiro.
     */
    public static boolean shootFromNowhere(ServerWorld world, @Nullable LivingEntity owner, LivingEntity victim,
            AbstractArrowEntity arrow, float speed, float inaccuracy, Entity... bystanders) {
        Vector3d target = victim.getBoundingBox().getCenter();
        for (int i = 0; i < 24; i++) {
            Vector3d direction = Vector3d.directionFromRotation(-10 - world.random.nextFloat() * 40, world.random.nextFloat() * 360);
            Vector3d from = target.add(direction.scale(5));
            if (world.clip(new RayTraceContext(from, target, RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, victim))
                    .getType() != RayTraceResult.Type.MISS || !world.noCollision(new AxisAlignedBB(from, from).inflate(0.3D))
                    || Arrays.stream(bystanders).anyMatch(entity -> isInTheWay(entity, from, target))) {
                continue;
            }
            arrow.moveTo(from.x, from.y, from.z);
            arrow.setOwner(owner);
            arrow.pickup = AbstractArrowEntity.PickupStatus.DISALLOWED;
            arrow.shoot(-direction.x, -direction.y, -direction.z, speed, inaccuracy);
            world.addFreshEntity(arrow);
            world.playSound(null, from.x, from.y, from.z, SoundEvents.ARROW_SHOOT, SoundCategory.HOSTILE, 1.0F, 0.9F);
            return true;
        }
        return false;
    }

    private static boolean isInTheWay(Entity entity, Vector3d from, Vector3d to) {
        AxisAlignedBB box = entity.getBoundingBox().inflate(0.5D);
        return box.contains(from) || box.clip(from, to).isPresent();
    }

    // ---------------------------------------- Bloco que cai ----------------------------------------

    private static class Debris {
        private final BlockState state;
        private final double y;

        private Debris(BlockState state, double y) {
            this.state = state;
            this.y = y;
        }
    }

    /** Procura o teto acima do alvo ou, a céu aberto, uma árvore ou construção por perto. */
    @Nullable
    private static Debris findDebris(ServerWorld world, LivingEntity target, Random random) {
        BlockPos head = new BlockPos(target.getX(), target.getBoundingBox().maxY, target.getZ());
        int free = 0; // blocos livres acima da cabeça
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos ceiling = null;
        for (int i = 1; i <= CEILING_RANGE; i++) {
            pos.set(head.getX(), head.getY() + i, head.getZ());
            if (!world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()) {
                ceiling = pos.immutable();
                break;
            }
            free = i;
        }
        if (free < MIN_FALL) {
            return null;
        }
        if (ceiling != null) {
            BlockState state = world.getBlockState(ceiling);
            // Nas cavernas também pode ser cascalho solto
            boolean cave = !world.canSeeSky(ceiling) && random.nextInt(3) == 0;
            return new Debris(cave || !canFall(world, ceiling, state) ? Blocks.GRAVEL.defaultBlockState() : state,
                    head.getY() + free);
        }
        for (int i = 0; i < 60; i++) {
            int height = MIN_FALL + random.nextInt(free - MIN_FALL + 1);
            pos.set(head.getX() + random.nextInt(11) - 5, head.getY() + height, head.getZ() + random.nextInt(11) - 5);
            BlockState state = world.getBlockState(pos);
            if (canFall(world, pos, state)) {
                return new Debris(state, head.getY() + height);
            }
        }
        return null;
    }

    public static boolean canFall(ServerWorld world, BlockPos pos, BlockState state) {
        return !state.hasTileEntity() && state.getRenderShape() == BlockRenderType.MODEL
                && !state.getCollisionShape(world, pos).isEmpty() && state.getDestroySpeed(world, pos) >= 0;
    }

    private static void dropDebris(ServerWorld world, LivingEntity user, LivingEntity target, Debris debris, float severity) {
        dropBlock(world, target, debris.y, debris.state, CalamityTargets.damageSource(user, user),
                entity -> CalamityTargets.canBeAffected(user, entity), damage(6.0F, severity));
    }

    /** Solta um bloco sobre o alvo. Só fere quem passar pelo filtro. */
    public static void dropBlock(ServerWorld world, LivingEntity target, double y, BlockState state, DamageSource source,
            Predicate<LivingEntity> victims, float damage) {
        CalamityDebrisEntity entity = new CalamityDebrisEntity(world, target.getX(), y, target.getZ(), state, source, victims, damage);
        world.addFreshEntity(entity);
        world.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                state.getSoundType().getBreakSound(), SoundCategory.HOSTILE, 1.5F, 0.7F);
    }

    // ---------------------------------------- Tropeço ----------------------------------------

    /** O alvo cai para trás, para longe de "from". */
    public static void stumble(DamageSource source, Vector3d from, LivingEntity target, float severity) {
        target.hurt(source, damage(2.0F, severity));
        target.addEffect(new EffectInstance(Effects.MOVEMENT_SLOWDOWN, 20 + (int) (severity * 40), 4, false, false, true));
        Vector3d away = target.position().subtract(from).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-4D) {
            away = Vector3d.directionFromRotation(0, target.yRot + 180);
        }
        double strength = 0.3D + severity * 0.3D;
        away = away.normalize().scale(strength);
        target.setDeltaMovement(away.x, 0.2D, away.z);
        target.hurtMarked = true; // envia a velocidade ao jogador
        target.level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_SMALL_FALL, SoundCategory.HOSTILE, 1.0F, 0.8F);
    }

    // ---------------------------------------- Item derrubado ----------------------------------------

    public static boolean canDropItem(LivingEntity target) {
        return WouConfig.ACCIDENT_DROPS_ITEM.get() && target instanceof PlayerEntity && !target.getMainHandItem().isEmpty();
    }

    public static void dropItem(PlayerEntity target) {
        ItemStack stack = target.getMainHandItem();
        target.setItemInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        ItemEntity item = target.drop(stack, false, true);
        if (item == null) {
            // Outro mod cancelou: o item não pode sumir
            target.setItemInHand(Hand.MAIN_HAND, stack);
        } else {
            item.setPickUpDelay(40);
        }
    }
}
