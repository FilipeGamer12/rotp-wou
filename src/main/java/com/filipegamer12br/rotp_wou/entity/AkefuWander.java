package com.filipegamer12br.rotp_wou.entity;

import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;

/** Faz o Stand disfarçado passear a pé nos arredores do usuário. Só existe no servidor. */
public class AkefuWander {
    private static final double MIN_RADIUS = 2.5D;
    private static final double MAX_RADIUS = 7.0D;
    private static final double HURRY_DISTANCE = 9.0D;
    private static final double TELEPORT_DISTANCE = 20.0D;
    private static final double WALK_SPEED = 0.11D;
    private static final double HURRY_SPEED = 0.36D;
    private static final int MAX_FALL = 3;

    private final WonderOfYouEntity stand;
    private final Random random = new Random();

    private boolean placed;
    @Nullable
    private Vector3d destination;
    private int walkTicks;
    private int pauseTicks;
    private int blockedTicks;
    private int farTicks;
    private double fallSpeed;
    @Nullable
    private Entity lookTarget;
    private float idleYaw;

    public AkefuWander(WonderOfYouEntity stand) {
        this.stand = stand;
    }

    public void reset() {
        placed = false;
        destination = null;
        lookTarget = null;
        pauseTicks = 0;
        blockedTicks = 0;
        farTicks = 0;
        fallSpeed = 0;
    }

    public void tick(LivingEntity user) {
        double distance = horizontalDistance(stand.position(), user.position());
        double height = Math.abs(stand.getY() - user.getY());
        // Preso longe do usuário (parede, buraco, outro andar): depois de um tempo, reaparece perto dele
        farTicks = distance > HURRY_DISTANCE || height > 4 ? farTicks + 1 : 0;
        if (!placed && !isInsideBlocks() && isSafeAhead(stand.position())
                && isLineClear(user.position().add(0, 1, 0), stand.position().add(0, 1, 0))) {
            placed = true; // já está em um bom lugar: começa a andar dali
            stop();
        }
        if (!placed || distance > TELEPORT_DISTANCE || height > 12 || farTicks > 100 || isInsideBlocks()) {
            if (stand.tickCount % 5 != 0 || !appearNear(user)) {
                return; // sem lugar no chão (usuário voando, por exemplo): espera onde está
            }
            distance = horizontalDistance(stand.position(), user.position());
        }

        boolean hurry = distance > HURRY_DISTANCE;
        boolean usingAbility = stand.getCurrentTask().isPresent();
        if (usingAbility) {
            destination = null; // para enquanto usa uma habilidade
            pauseTicks = Math.max(pauseTicks, 10);
        } else if (hurry && (destination == null || horizontalDistance(destination, user.position()) > HURRY_DISTANCE)) {
            pauseTicks = 0;
            destination = null;
        }
        if (destination == null && pauseTicks-- <= 0) {
            chooseDestination(user);
        }

        Vector3d step = Vector3d.ZERO;
        if (destination != null) {
            step = walk(hurry ? HURRY_SPEED : WALK_SPEED);
        }
        if (step == Vector3d.ZERO && !usingAbility) {
            lookAround();
        }

        if (stand.isInWater()) {
            fallSpeed = 0.05D;
        } else {
            fallSpeed = stand.isOnGround() ? -0.08D : (fallSpeed - 0.08D) * 0.98D;
        }
        stand.move(MoverType.SELF, new Vector3d(step.x, fallSpeed, step.z));
        stand.fallDistance = 0;

        if (step != Vector3d.ZERO) {
            blockedTicks = stand.horizontalCollision ? blockedTicks + 1 : 0;
            if (blockedTicks > 5 || --walkTicks <= 0) {
                stop();
            }
        }
    }

    private Vector3d walk(double speed) {
        Vector3d direction = destination.subtract(stand.position()).multiply(1, 0, 1);
        double left = direction.length();
        if (left < 0.3D) {
            stop();
            return Vector3d.ZERO;
        }
        direction = direction.scale(1 / left);
        // Não anda para dentro de buracos, líquidos ou fogo
        if (stand.isOnGround() && !isSafeAhead(stand.position().add(direction.scale(0.7D)))) {
            stop();
            return Vector3d.ZERO;
        }
        stand.yRot = turn(stand.yRot, yaw(direction), 15);
        stand.yHeadRot = turn(stand.yHeadRot, stand.yRot, 15);
        stand.xRot = turn(stand.xRot, 0, 5);
        return direction.scale(Math.min(speed, left));
    }

    private void stop() {
        destination = null;
        blockedTicks = 0;
        pauseTicks = 40 + random.nextInt(80);
        idleYaw = stand.yRot + (random.nextFloat() - 0.5F) * 100;
        lookTarget = null;
        if (random.nextInt(5) < 3) {
            // Enquanto está parado, observa alguém por perto
            lookTarget = stand.level.getEntitiesOfClass(PlayerEntity.class, stand.getBoundingBox().inflate(10), player -> !player.isSpectator())
                    .stream().min((a, b) -> Double.compare(a.distanceToSqr(stand), b.distanceToSqr(stand))).orElse(null);
        }
    }

    private void lookAround() {
        float yaw = idleYaw;
        float pitch = 0;
        if (lookTarget != null && lookTarget.isAlive()) {
            Vector3d toTarget = lookTarget.getEyePosition(1.0F).subtract(stand.getEyePosition(1.0F));
            yaw = yaw(toTarget);
            pitch = MathHelper.clamp((float) -Math.toDegrees(MathHelper.atan2(toTarget.y,
                    MathHelper.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z))), -40, 40);
        }
        stand.yHeadRot = turn(stand.yHeadRot, yaw, 8);
        stand.xRot = turn(stand.xRot, pitch, 5);
        // O corpo só gira quando o pescoço não alcança
        float neck = MathHelper.wrapDegrees(stand.yHeadRot - stand.yRot);
        if (Math.abs(neck) > 50) {
            stand.yRot += neck - Math.signum(neck) * 50;
        }
    }

    private void chooseDestination(LivingEntity user) {
        for (int i = 0; i < 12; i++) {
            Vector3d spot = randomSpot(user, MIN_RADIUS, MAX_RADIUS, 2);
            if (spot != null && isPathClear(spot)) {
                destination = spot;
                walkTicks = 160;
                return;
            }
        }
        pauseTicks = 20;
    }

    private boolean appearNear(LivingEntity user) {
        for (int i = 0; i < 24; i++) {
            // Quanto mais tentativas falham, mais perto do usuário procura
            Vector3d spot = randomSpot(user, i < 12 ? MIN_RADIUS : 0.8D, i < 12 ? 5 : 2.5D, 4);
            if (spot != null && isLineClear(user.position().add(0, 1, 0), spot.add(0, 1, 0))) {
                stand.poof();
                stand.moveTo(spot.x, spot.y, spot.z, user.yRot, 0);
                stand.poof();
                stop();
                placed = true;
                farTicks = 0;
                fallSpeed = 0;
                return true;
            }
        }
        return false;
    }

    /** Um lugar firme, seguro e com espaço, a uma distância sorteada do usuário. */
    @Nullable
    private Vector3d randomSpot(LivingEntity user, double minRadius, double maxRadius, int heightRange) {
        double angle = random.nextDouble() * Math.PI * 2;
        double radius = minRadius + random.nextDouble() * (maxRadius - minRadius);
        double x = user.getX() + Math.cos(angle) * radius;
        double z = user.getZ() + Math.sin(angle) * radius;
        int top = MathHelper.floor(user.getY()) + heightRange;
        return findGround(stand, x, z, top, top - heightRange * 2 - 1);
    }

    /** Procura de cima para baixo um lugar firme, seguro e com espaço para a entidade ficar em pé. */
    @Nullable
    public static Vector3d findGround(Entity entity, double x, double z, int topY, int bottomY) {
        World world = entity.level;
        for (int groundY = topY; groundY >= bottomY; groundY--) {
            BlockPos ground = new BlockPos(x, groundY, z);
            BlockState state = world.getBlockState(ground);
            VoxelShape shape = state.getCollisionShape(world, ground);
            if (shape.isEmpty() || isDangerous(state)) {
                continue;
            }
            double y = groundY + shape.max(Direction.Axis.Y) + 0.01D;
            BlockPos feet = new BlockPos(x, y, z);
            if (world.getFluidState(feet).isEmpty() && !isDangerous(world.getBlockState(feet))
                    && world.noCollision(entity.getType().getAABB(x, y, z))) {
                return new Vector3d(x, y, z);
            }
        }
        return null;
    }

    private static boolean isDangerous(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES) || state.is(Blocks.CACTUS)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE);
    }

    private boolean isSafeAhead(Vector3d pos) {
        BlockPos.Mutable block = new BlockPos.Mutable();
        int feet = MathHelper.floor(pos.y + 0.01D);
        for (int y = feet + 1; y >= feet - MAX_FALL; y--) {
            block.set(MathHelper.floor(pos.x), y, MathHelper.floor(pos.z));
            BlockState state = stand.level.getBlockState(block);
            if (isDangerous(state) || !stand.level.getFluidState(block).isEmpty()) {
                return false;
            }
            if (y <= feet && !state.getCollisionShape(stand.level, block).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private boolean isPathClear(Vector3d spot) {
        return isLineClear(stand.position().add(0, 1.2D, 0), spot.add(0, 1.2D, 0));
    }

    private boolean isLineClear(Vector3d from, Vector3d to) {
        return stand.level.clip(new RayTraceContext(from, to, RayTraceContext.BlockMode.COLLIDER,
                RayTraceContext.FluidMode.NONE, stand)).getType() == RayTraceResult.Type.MISS;
    }

    private boolean isInsideBlocks() {
        return !stand.level.noCollision(boxAt(stand.getX(), stand.getY() + 0.05D, stand.getZ()).inflate(-0.1D, -0.05D, -0.1D));
    }

    private AxisAlignedBB boxAt(double x, double y, double z) {
        return stand.getType().getAABB(x, y, z);
    }

    private static double horizontalDistance(Vector3d a, Vector3d b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    private static float yaw(Vector3d direction) {
        return (float) Math.toDegrees(MathHelper.atan2(direction.z, direction.x)) - 90;
    }

    private static float turn(float from, float to, float max) {
        return from + MathHelper.clamp(MathHelper.wrapDegrees(to - from), -max, max);
    }
}
