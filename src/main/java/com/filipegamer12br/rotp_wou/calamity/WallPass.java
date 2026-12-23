package com.filipegamer12br.rotp_wou.calamity;

import java.util.EnumSet;

import javax.annotation.Nullable;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.play.server.SPlayerPositionLookPacket;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

/** Agachado e andando contra uma parede, o usuário aparece do outro lado dela. */
public class WallPass {
    private static final String LAST_PASS_TAG = WonderOfYouAddon.MOD_ID + ":last_wall_pass";
    private static final int COOLDOWN = 8;
    private static final int MAX_RESOLVE_LEVEL = 4;

    private WallPass() {}

    /** O cliente percebeu que o jogador está forçando a passagem. Tudo é conferido de novo aqui. */
    public static void tryPass(ServerPlayerEntity user) {
        WonderOfYouEntity stand = CalamityTargets.getActiveStand(user);
        if (!canPass(user, stand)) {
            return;
        }
        long now = user.level.getGameTime();
        long elapsed = now - user.getPersistentData().getLong(LAST_PASS_TAG);
        if (elapsed >= 0 && elapsed < COOLDOWN) {
            return;
        }
        Vector3d exit = findExit(user, maxThickness(stand.getUserPower().getResolveLevel()));
        if (exit == null) {
            return;
        }
        user.getPersistentData().putLong(LAST_PASS_TAG, now);
        ServerWorld world = (ServerWorld) user.level;
        smoke(world, user);
        user.connection.teleport(exit.x, exit.y, exit.z, user.yRot, user.xRot,
                EnumSet.of(SPlayerPositionLookPacket.Flags.X_ROT, SPlayerPositionLookPacket.Flags.Y_ROT)); // não mexe na câmera
        user.fallDistance = 0;
        smoke(world, user);
        world.playSound(null, exit.x, exit.y, exit.z, SoundEvents.SOUL_ESCAPE, SoundCategory.PLAYERS, 1.0F, 1.2F);
    }

    public static boolean canPass(PlayerEntity user, @Nullable WonderOfYouEntity stand) {
        return WouConfig.WALL_PASS.get() && stand != null && stand.getUserPower() != null && user.isAlive()
                && user.isShiftKeyDown() && !user.isPassenger() && !user.isSpectator() && !user.abilities.flying;
    }

    public static int maxThickness(int resolveLevel) {
        int min = WouConfig.WALL_PASS_MIN.get();
        int max = Math.max(WouConfig.WALL_PASS_MAX.get(), min);
        return Math.round(MathHelper.lerp(MathHelper.clamp(resolveLevel / (float) MAX_RESOLVE_LEVEL, 0, 1), min, max));
    }

    /** O primeiro espaço livre atrás da parede para onde o usuário está virado, ou null. */
    @Nullable
    public static Vector3d findExit(PlayerEntity user, int maxThickness) {
        World world = user.level;
        AxisAlignedBB body = user.getBoundingBox();
        Direction direction = findWall(user, body);
        if (direction == null) {
            return null;
        }
        boolean alongX = direction.getAxis() == Direction.Axis.X;
        int sign = direction.getAxisDirection().getStep();
        double front = alongX ? sign > 0 ? body.maxX : body.minX : sign > 0 ? body.maxZ : body.minZ;
        double halfWidth = user.getBbWidth() / 2 + 0.01D;
        // A face do bloco em que o corpo está encostado
        double face = sign > 0 ? Math.ceil(front - 0.05D) : Math.floor(front + 0.05D);

        // Com 0 blocos, passa por cercas, painéis e outros blocos finos
        for (int thickness = 0; thickness <= maxThickness; thickness++) {
            double along = face + sign * (thickness + halfWidth);
            double x = alongX ? along : user.getX();
            double z = alongX ? user.getZ() : along;
            if (thickness > 0 && !canPassThrough(world, body, direction, face + sign * (thickness - 0.5D))) {
                return null;
            }
            for (int step = 0; step <= 1; step++) {
                double y = step == 0 ? user.getY() : Math.floor(user.getY() + 0.01D) + 1;
                if (isFree(user, body.move(x - user.getX(), y - user.getY(), z - user.getZ()))) {
                    return new Vector3d(x, y, z);
                }
            }
        }
        return null;
    }

    /** A parede tem que bloquear também a parte de cima do corpo: um degrau não conta. */
    @Nullable
    private static Direction findWall(PlayerEntity user, AxisAlignedBB body) {
        AxisAlignedBB upper = new AxisAlignedBB(body.minX, body.maxY - 0.4D, body.minZ, body.maxX, body.maxY, body.maxZ);
        Vector3d look = Vector3d.directionFromRotation(0, user.yRot);
        Direction alongX = look.x > 0 ? Direction.EAST : Direction.WEST;
        Direction alongZ = look.z > 0 ? Direction.SOUTH : Direction.NORTH;
        boolean xFirst = Math.abs(look.x) > Math.abs(look.z);
        for (Direction direction : new Direction[] { xFirst ? alongX : alongZ, xFirst ? alongZ : alongX }) {
            double facing = look.x * direction.getStepX() + look.z * direction.getStepZ();
            if (facing > 0.5D && !user.level.noCollision(user, upper.move(direction.getStepX() * 0.1D, 0, direction.getStepZ() * 0.1D))) {
                return direction;
            }
        }
        return null;
    }

    /** Blocos inquebráveis, como a rocha matriz e as barreiras, não podem ser atravessados. */
    private static boolean canPassThrough(World world, AxisAlignedBB body, Direction direction, double along) {
        boolean alongX = direction.getAxis() == Direction.Axis.X;
        BlockPos min = new BlockPos(alongX ? along : body.minX, body.minY + 0.01D, alongX ? body.minZ : along);
        BlockPos max = new BlockPos(alongX ? along : body.maxX, body.maxY - 0.01D, alongX ? body.maxZ : along);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (!world.isLoaded(pos) || !world.getBlockState(pos).isAir(world, pos)
                    && world.getBlockState(pos).getDestroySpeed(world, pos) < 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean isFree(PlayerEntity user, AxisAlignedBB body) {
        World world = user.level;
        if (!world.getWorldBorder().isWithinBounds(body) || !world.noCollision(user, body)) {
            return false;
        }
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(body.minX, body.minY, body.minZ), new BlockPos(body.maxX, body.maxY, body.maxZ))) {
            if (world.getFluidState(pos).is(FluidTags.LAVA)) {
                return false;
            }
        }
        return true;
    }

    private static void smoke(ServerWorld world, PlayerEntity user) {
        world.sendParticles(ParticleTypes.LARGE_SMOKE, user.getX(), user.getY(0.5D), user.getZ(), 15, 0.25D, 0.5D, 0.25D, 0.01D);
    }
}
