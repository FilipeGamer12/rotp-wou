package com.filipegamer12br.rotp_wou.entity;

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.filipegamer12br.rotp_wou.calamity.CalamityTargets;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.particles.BlockParticleData;
import net.minecraft.particles.IParticleData;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.NetworkHooks;

/**
 * Cópia falsa do Stand (Projection). Só o alvo e quem usou a habilidade a enxergam. Encara o alvo, andando ou voando, chega mais
 * perto quando ele não está olhando e some quando ele se aproxima, bate nela ou a encara por muito tempo.
 */
public class PhantomEntity extends Entity {
    private static final DataParameter<Boolean> SATORU =
            EntityDataManager.defineId(PhantomEntity.class, DataSerializers.BOOLEAN);
    private static final DataParameter<String> SKIN =
            EntityDataManager.defineId(PhantomEntity.class, DataSerializers.STRING);

    private static final DataParameter<Boolean> OFF_GROUND =
            EntityDataManager.defineId(PhantomEntity.class, DataSerializers.BOOLEAN);

    /** Anda, voa em volta do alvo como um vex, sai de dentro do chão ou desce do céu. */
    public enum Movement { WALK, FLOAT, RISE, DESCEND }

    private static final double RISE_SPEED = 0.06D;
    private static final double DESCEND_SPEED = 0.22D;
    // Os mesmos valores dos vexes
    private static final double FLY_SPEED = 0.25D;
    private static final double CHARGE_SPEED = 1.0D;
    private static final int MIN_CHARGE_AGE = 80;
    private static final int CHARGE_CHANCE = 40;
    private static final double VANISH_DISTANCE = 2.5D;
    private static final double MAX_DISTANCE = 24;
    private static final double STOP_DISTANCE = 3.5D;
    private static final double WALK_SPEED = 0.12D;
    private static final int MAX_STARE = 50;
    private static final int MAX_STARE_FLYING = 100;
    private static final int LIFE = 200;

    // Servidor
    @Nullable
    private LivingEntity target;
    @Nullable
    private UUID owner;
    private int stareTicks;
    private Movement movement = Movement.WALK;
    private Movement movementAfterArrival = Movement.WALK;
    private double arrivalY;
    private Vector3d velocity = Vector3d.ZERO;
    @Nullable
    private Vector3d destination;
    private boolean charging;

    // Cliente
    private int lerpSteps;
    private Vector3d lerpPos = Vector3d.ZERO;
    private float lerpYaw;
    private float lerpPitch;
    public float walk;
    public float walkO;
    public float walkPos;
    /** A aparência desenhada pelo renderizador. */
    @Nullable
    public WonderOfYouEntity puppet;

    public PhantomEntity(EntityType<? extends PhantomEntity> type, World world) {
        super(type, world);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(SATORU, false);
        this.entityData.define(SKIN, "");
        this.entityData.define(OFF_GROUND, false);
    }

    public void haunt(LivingEntity target, UUID owner, boolean satoru, @Nullable ResourceLocation skin) {
        this.target = target;
        this.owner = owner;
        this.entityData.set(SATORU, satoru);
        this.entityData.set(SKIN, skin == null ? "" : skin.toString());
        this.lookAtTarget();
    }

    /** Para FLOAT e WALK, a cópia já deve estar no lugar certo. */
    public void setMovement(Movement movement) {
        this.movement = movement;
        this.entityData.set(OFF_GROUND, movement != Movement.WALK);
        if (movement == Movement.FLOAT) {
            this.velocity = Vector3d.ZERO;
            this.destination = null;
            this.charging = false;
        }
    }

    /** Para RISE e DESCEND: chegando à altura do chão, a cópia passa a andar ou voar. */
    public void arriveBy(Movement movement, double groundY, Movement next) {
        this.setMovement(movement);
        this.arrivalY = groundY;
        this.movementAfterArrival = next;
    }

    public boolean isSatoru() {
        return this.entityData.get(SATORU);
    }

    public Optional<ResourceLocation> getSkin() {
        String skin = this.entityData.get(SKIN);
        return skin.isEmpty() ? Optional.empty() : Optional.ofNullable(ResourceLocation.tryParse(skin));
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayerEntity player) {
        return player == this.target || player.getUUID().equals(this.owner);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level.isClientSide()) {
            this.tickClient();
            return;
        }
        if (this.target == null || !this.target.isAlive() || this.target.level != this.level || this.tickCount > LIFE) {
            this.vanish();
            return;
        }
        double distance = this.distanceTo(this.target);
        boolean seen = CalamityTargets.isLookingAt(this.target, this);
        boolean arriving = this.movement == Movement.RISE || this.movement == Movement.DESCEND;
        this.stareTicks += seen && !arriving ? 1 : 0;
        if (distance < VANISH_DISTANCE || distance > MAX_DISTANCE || this.stareTicks > (this.movement == Movement.FLOAT ? MAX_STARE_FLYING : MAX_STARE)) {
            this.vanish();
            return;
        }
        this.lookAtTarget();
        if (arriving) {
            this.arrive();
        } else if (this.movement == Movement.FLOAT) {
            this.flyLikeVex(seen);
        } else if (!seen && distance > STOP_DISTANCE) {
            this.walkTo(this.target.position());
        }
    }

    private void lookAtTarget() {
        Vector3d direction = this.target.getEyePosition(1.0F).subtract(this.getEyePosition(1.0F));
        this.yRot = (float) Math.toDegrees(MathHelper.atan2(direction.z, direction.x)) - 90;
        this.xRot = (float) -Math.toDegrees(MathHelper.atan2(direction.y, MathHelper.sqrt(direction.x * direction.x + direction.z * direction.z)));
    }

    private void walkTo(Vector3d destination) {
        Vector3d step = destination.subtract(this.position()).multiply(1, 0, 1).normalize().scale(WALK_SPEED);
        int y = MathHelper.floor(this.getY());
        Vector3d ground = AkefuWander.findGround(this, this.getX() + step.x, this.getZ() + step.z, y, y - 2);
        if (ground != null) {
            this.setPos(ground.x, ground.y, ground.z);
        }
    }

    private void arrive() {
        if (this.movement == Movement.RISE && this.tickCount % 4 == 0) {
            BlockState ground = this.level.getBlockState(new BlockPos(this.getX(), this.arrivalY - 0.1D, this.getZ()));
            this.showParticles(new BlockParticleData(ParticleTypes.BLOCK, ground), this.arrivalY, 8, 0.05D);
        }
        double left = this.arrivalY - this.getY();
        double speed = this.movement == Movement.RISE ? RISE_SPEED : DESCEND_SPEED;
        if (Math.abs(left) <= speed) {
            this.setPos(this.getX(), this.arrivalY, this.getZ());
            this.setMovement(this.movementAfterArrival);
        } else {
            this.setPos(this.getX(), this.getY() + Math.signum(left) * speed, this.getZ());
        }
    }

    /**
     * O mesmo voo dos vexes: atravessa blocos, deslizando de um ponto a outro em volta do alvo, e às vezes
     * investe contra ele. Ao chegar perto demais, some na cara dele.
     */
    private void flyLikeVex(boolean seen) {
        if (this.charging) {
            this.destination = this.target.getEyePosition(1.0F).subtract(0, this.getEyeHeight(), 0);
        } else if (this.destination == null) {
            if (!seen && this.tickCount > MIN_CHARGE_AGE && this.random.nextInt(CHARGE_CHANCE) == 0) {
                this.charging = true;
            } else if (this.random.nextInt(7) == 0) {
                this.destination = this.findAirSpot();
            }
        }
        if (this.destination != null) {
            Vector3d path = this.destination.subtract(this.position());
            double distance = path.length();
            if (distance < this.getBoundingBox().getSize()) {
                this.destination = null;
                this.velocity = this.velocity.scale(0.5D);
            } else {
                this.velocity = this.velocity.add(path.scale((this.charging ? CHARGE_SPEED : FLY_SPEED) * 0.05D / distance));
            }
        }
        this.setPos(this.getX() + this.velocity.x, this.getY() + this.velocity.y, this.getZ() + this.velocity.z);
        this.velocity = this.velocity.scale(0.91D);
    }

    /** Um ponto livre em volta do alvo, sem passar por cima dele no caminho. */
    @Nullable
    private Vector3d findAirSpot() {
        AxisAlignedBB avoided = this.target.getBoundingBox().inflate(VANISH_DISTANCE + 0.5D);
        for (int i = 0; i < 8; i++) {
            Vector3d offset = Vector3d.directionFromRotation(0, this.random.nextFloat() * 360).scale(4 + this.random.nextDouble() * 5);
            Vector3d spot = this.target.position().add(offset.x, this.random.nextDouble() * 5, offset.z);
            if (this.level.noCollision(this.getType().getAABB(spot.x, spot.y, spot.z))
                    && !avoided.clip(this.position(), spot).isPresent()) {
                return spot;
            }
        }
        return null;
    }

    /** Só quem enxerga a cópia vê as partículas. */
    private void showParticles(IParticleData particle, double y, int count, double height) {
        for (ServerPlayerEntity player : ((ServerWorld) this.level).players()) {
            if (this.broadcastToPlayer(player)) {
                ((ServerWorld) this.level).sendParticles(player, particle, false, this.getX(), y, this.getZ(), count, 0.2D, height, 0.2D, 0.01D);
            }
        }
    }

    public void vanish() {
        if (!this.removed && this.level instanceof ServerWorld) {
            this.showParticles(ParticleTypes.LARGE_SMOKE, this.getY(0.5D), 20, 0.6D);
        }
        this.remove();
    }

    // ---------------------------------------- Cliente ----------------------------------------

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        this.lerpPos = new Vector3d(x, y, z);
        this.lerpYaw = yaw;
        this.lerpPitch = pitch;
        this.lerpSteps = steps;
    }

    private void tickClient() {
        double moved = 0;
        if (this.lerpSteps > 0) {
            Vector3d step = this.lerpPos.subtract(this.position()).scale(1.0D / this.lerpSteps);
            moved = Math.hypot(step.x, step.z);
            this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
            this.yRot += MathHelper.wrapDegrees(this.lerpYaw - this.yRot) / this.lerpSteps;
            this.xRot += (this.lerpPitch - this.xRot) / this.lerpSteps;
            this.lerpSteps--;
        }
        this.walkO = this.walk;
        this.walk = MathHelper.clamp(this.walk + (moved > 0.02D && !this.entityData.get(OFF_GROUND) ? 0.2F : -0.2F), 0, 1);
        this.walkPos += this.walk * 0.45F;
    }

    // ---------------------------------------- Interação ----------------------------------------

    @Override
    public boolean isPickable() {
        // O alvo consegue bater nela, mas os projéteis de quem não a enxerga passam direto
        return this.level.isClientSide();
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        this.vanish();
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean isMovementNoisy() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundNBT nbt) {}

    @Override
    protected void addAdditionalSaveData(CompoundNBT nbt) {}

    @Override
    public IPacket<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
