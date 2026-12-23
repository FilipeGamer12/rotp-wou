package com.filipegamer12br.rotp_wou.calamity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IndirectEntityDamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.Explosion;
import net.minecraft.world.server.ServerWorld;

/** As calamidades que um bloco infundido (Calamity Infuse) causa em quem encosta nele. */
public class BlockCalamity {
    private static final int FALL_RANGE = 8;
    private static final int MIN_FALL = 2;
    private static final int ARROWS = 3;

    public enum Type { CAR, LIGHTNING, BLOCK, ANVIL, EXPLOSION, ARROWS, DROP_ITEM, STUMBLE }

    private BlockCalamity() {}

    /** Sorteia uma calamidade entre as que cabem no lugar. */
    @Nullable
    public static Type cause(ServerWorld world, BlockPos pos, BlockState state, UUID ownerId, @Nullable LivingEntity owner, LivingEntity victim) {
        List<Type> types = new ArrayList<>(Arrays.asList(Type.values()));
        Collections.shuffle(types, world.random);
        for (Type type : types) {
            if (cause(type, world, pos, state, ownerId, owner, victim)) {
                world.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                        SoundEvents.SOUL_ESCAPE, SoundCategory.HOSTILE, 2.0F, 0.5F);
                return type;
            }
        }
        return null;
    }

    public static boolean cause(Type type, ServerWorld world, BlockPos pos, BlockState state, UUID ownerId,
            @Nullable LivingEntity owner, LivingEntity victim) {
        LivingEntity nearOwner = owner != null && owner.level == world ? owner : null;
        DamageSource source = nearOwner != null ? new IndirectEntityDamageSource("rotp_wou.infused", nearOwner, nearOwner)
                : new DamageSource("rotp_wou.infused_unknown");
        Predicate<LivingEntity> victims = entity -> CalamityTargets.canBeAffected(ownerId, owner, entity);
        switch (type) {
            case CAR:
                // Sem quebrar blocos, para não destruir a construção em volta nem o próprio bloco
                return CarSpawner.summonCar(nearOwner, victim, CarSpawner.Mode.RAM, false);
            case LIGHTNING:
                Accidents.lightning(world, source, victim, Accidents.damage(5.0F, 0.5F));
                return true;
            case BLOCK:
                return dropBlock(world, victim, Accidents.canFall(world, pos, state) ? state : Blocks.GRAVEL.defaultBlockState(),
                        source, victims, Accidents.damage(6.0F, 0.5F));
            case ANVIL:
                return dropBlock(world, victim, Blocks.ANVIL.defaultBlockState(), source, victims, Accidents.damage(9.0F, 0.5F));
            case EXPLOSION:
                explode(world, pos, nearOwner, victim);
                return true;
            case ARROWS:
                return shootArrows(world, nearOwner, victim);
            case DROP_ITEM:
                if (!Accidents.canDropItem(victim)) {
                    return false;
                }
                Accidents.dropItem((PlayerEntity) victim);
                return true;
            default:
                Accidents.stumble(source, Vector3d.atCenterOf(pos), victim, 0.5F);
                return true;
        }
    }

    private static boolean dropBlock(ServerWorld world, LivingEntity victim, BlockState state, DamageSource source,
            Predicate<LivingEntity> victims, float damage) {
        AxisAlignedBB body = victim.getBoundingBox();
        double y = Math.ceil(body.maxY);
        int free = 0;
        while (free < FALL_RANGE && world.noCollision(new AxisAlignedBB(
                victim.getX() - 0.49D, y + free, victim.getZ() - 0.49D,
                victim.getX() + 0.49D, y + free + 1, victim.getZ() + 0.49D))) {
            free++;
        }
        if (free < MIN_FALL) {
            return false;
        }
        Accidents.dropBlock(world, victim, y + free - 1, state, source, victims, damage);
        return true;
    }

    /** A explosão sai da superfície do bloco virada para a vítima; de dentro dele, não atingiria ninguém. */
    private static void explode(ServerWorld world, BlockPos pos, @Nullable LivingEntity owner, LivingEntity victim) {
        Vector3d center = victim.getBoundingBox().getCenter();
        AxisAlignedBB block = new AxisAlignedBB(pos).inflate(0.15D);
        double x = MathHelper.clamp(center.x, block.minX, block.maxX);
        double y = MathHelper.clamp(center.y, block.minY, block.maxY);
        double z = MathHelper.clamp(center.z, block.minZ, block.maxZ);
        world.explode(null, DamageSource.explosion(owner), null, x, y, z, 2.0F, false, Explosion.Mode.NONE);
    }

    private static boolean shootArrows(ServerWorld world, @Nullable LivingEntity owner, LivingEntity victim) {
        int shot = 0;
        while (shot < ARROWS && Accidents.shootFromNowhere(world, owner, victim, new ArrowEntity(EntityType.ARROW, world), 1.6F, 2.0F)) {
            shot++;
        }
        return shot > 0;
    }
}
