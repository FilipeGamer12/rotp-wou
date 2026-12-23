package com.filipegamer12br.rotp_wou.entity;

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.calamity.CalamityTargets;
import com.filipegamer12br.rotp_wou.init.InitSounds;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IndirectEntityDamageSource;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.ForgeEventFactory;

public class CarProjectileEntity extends MobEntity {
    private static final DataParameter<Optional<UUID>> OWNER =
            EntityDataManager.defineId(CarProjectileEntity.class, DataSerializers.OPTIONAL_UUID);
    private static final DataParameter<Boolean> RAMMING =
            EntityDataManager.defineId(CarProjectileEntity.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> WARNING =
            EntityDataManager.defineId(CarProjectileEntity.class, DataSerializers.BOOLEAN);

    private static final int RAM_MAX_TICKS = 60;
    private static final double RAM_ACCELERATION = 0.07D;
    private static final float RAM_TURN_RATE = 5.0F; // graus por tick

    @Nullable
    private UUID targetId;
    private int warningTicks;
    private boolean canBreakBlocks = true;
    private int ramTicks;
    private double ramSpeed;

    public CarProjectileEntity(EntityType<? extends CarProjectileEntity> type, World world) {
        super(type, world);
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return MonsterEntity.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(OWNER, Optional.empty());
        this.entityData.define(RAMMING, false);
        this.entityData.define(WARNING, false);
    }

    /** Fica invisível acima do alvo, marcando no chão onde vai cair, e depois despenca. */
    public void startDrop(int warningTicks) {
        this.warningTicks = warningTicks;
        this.entityData.set(WARNING, warningTicks > 0);
        this.setNoGravity(warningTicks > 0);
        if (warningTicks <= 0) {
            this.fall();
        }
    }

    /** Buzina parado e depois acelera na direção do alvo. */
    public void startRam(LivingEntity target, int warningTicks) {
        this.targetId = target.getUUID();
        this.warningTicks = warningTicks;
        this.entityData.set(RAMMING, true);
        this.entityData.set(WARNING, warningTicks > 0);
        this.maxUpStep = 1.0F;
        this.setYaw(yawTo(target));
    }

    public void setCanBreakBlocks(boolean canBreakBlocks) {
        this.canBreakBlocks = canBreakBlocks;
    }

    public boolean isRamming() {
        return this.entityData.get(RAMMING);
    }

    /** O carro que cai só aparece quando o aviso termina. */
    public boolean isHiddenByWarning() {
        return this.entityData.get(WARNING) && !this.isRamming();
    }

    private void setYaw(float yaw) {
        this.yRot = yaw;
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private float yawTo(Entity target) {
        return (float) Math.toDegrees(MathHelper.atan2(target.getZ() - this.getZ(), target.getX() - this.getX())) - 90.0F;
    }

    private void fall() {
        this.setNoGravity(false);
        this.setDeltaMovement(0, -0.5D, 0);
    }

    public void setOwner(@Nullable LivingEntity owner) {
        this.entityData.set(OWNER, Optional.ofNullable(owner).map(Entity::getUUID));
    }

    @Nullable
    public UUID getOwnerUUID() {
        return this.entityData.get(OWNER).orElse(null);
    }

    @Nullable
    public LivingEntity getOwner() {
        UUID id = this.getOwnerUUID();
        if (id == null) {
            return null;
        }
        if (this.level instanceof ServerWorld) {
            Entity owner = ((ServerWorld) this.level).getEntity(id);
            return owner instanceof LivingEntity ? (LivingEntity) owner : null;
        }
        return this.level.getPlayerByUUID(id);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level.isClientSide || !this.isAlive()) {
            return;
        }

        if (this.warningTicks > 0) {
            if (--this.warningTicks == 0) {
                this.entityData.set(WARNING, false);
                if (this.isRamming()) {
                    this.playSound(InitSounds.CAR_ENGINE.get(), 2.0F, 1.0F);
                } else {
                    this.fall();
                }
            } else if (!this.isRamming()) {
                this.markLandingSpot();
            }
        } else if (this.isRamming()) {
            this.tickRam();
        } else if (this.onGround || this.horizontalCollision || this.verticalCollision) {
            this.explodeCar();
        }
    }

    private void markLandingSpot() {
        Vector3d from = this.position();
        double ground = this.level.clip(new RayTraceContext(from, from.add(0, -24, 0),
                RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.ANY, this)).getLocation().y;
        ServerWorld world = (ServerWorld) this.level;
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2 * i / 12 + this.tickCount * 0.1D;
            world.sendParticles(ParticleTypes.FLAME, this.getX() + Math.cos(angle) * 1.8D, ground + 0.1D,
                    this.getZ() + Math.sin(angle) * 1.8D, 1, 0, 0, 0, 0);
        }
        world.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), ground + 0.2D, this.getZ(), 2, 0.6D, 0, 0.6D, 0.01D);
    }

    private void tickRam() {
        this.ramTicks++;
        LivingEntity owner = this.getOwner();
        for (LivingEntity entity : this.level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.6D, 0.1D, 0.6D),
                entity -> entity.getUUID().equals(this.targetId)
                        || owner != null && CalamityTargets.canBeAffected(owner, entity))) {
            this.explodeCar();
            return;
        }
        if (this.ramTicks > RAM_MAX_TICKS || this.ramTicks > 2 && this.horizontalCollision || this.isInWater()) {
            this.explodeCar();
            return;
        }
        if (this.onGround) {
            Vector3d back = Vector3d.directionFromRotation(0, this.yRot).scale(-1.8D);
            ((ServerWorld) this.level).sendParticles(ParticleTypes.LARGE_SMOKE, this.getX() + back.x, this.getY() + 0.2D,
                    this.getZ() + back.z, 4, 0.5D, 0.1D, 0.5D, 0.02D);
        }
    }

    @Override
    public void travel(Vector3d input) {
        if (!this.isRamming()) {
            super.travel(input);
            return;
        }
        if (this.level.isClientSide) {
            return; // a posição vem do servidor
        }
        double horizontal = 0;
        if (this.warningTicks <= 0) {
            Entity target = this.targetId != null ? ((ServerWorld) this.level).getEntity(this.targetId) : null;
            if (target != null && target.isAlive()) {
                float turn = MathHelper.wrapDegrees(this.yawTo(target) - this.yRot);
                this.setYaw(this.yRot + MathHelper.clamp(turn, -RAM_TURN_RATE, RAM_TURN_RATE));
            }
            this.ramSpeed = Math.min(this.ramSpeed + RAM_ACCELERATION, WouConfig.CAR_RAM_MAX_SPEED.get());
            horizontal = this.ramSpeed;
        }
        Vector3d motion = Vector3d.directionFromRotation(0, this.yRot).scale(horizontal);
        double fall = this.onGround ? -0.08D : this.getDeltaMovement().y - 0.08D;
        this.setDeltaMovement(motion.x, fall, motion.z);
        this.move(MoverType.SELF, this.getDeltaMovement());
    }

    @Override
    protected float tickHeadTurn(float bodyYaw, float distance) {
        this.yBodyRot = this.yRot;
        this.yHeadRot = this.yRot;
        return distance;
    }

    // Não empurra o alvo para longe antes do impacto
    @Override
    protected void pushEntities() {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !this.isHiddenByWarning() && super.isPickable();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return this.warningTicks > 0 || super.isInvulnerableTo(source);
    }

    private void explodeCar() {
        LivingEntity owner = this.getOwner();
        DamageSource source = owner != null
                ? new IndirectEntityDamageSource("explosion.player", this, owner).setScalesWithDifficulty().setExplosion()
                : DamageSource.explosion((LivingEntity) null);
        Explosion.Mode mode = this.canBreakBlocks && WouConfig.CAR_BREAKS_BLOCKS.get() && ForgeEventFactory.getMobGriefingEvent(this.level, this)
                ? Explosion.Mode.DESTROY : Explosion.Mode.NONE;
        this.level.explode(this, source, null, this.getX(), this.getY(), this.getZ(), WouConfig.CAR_EXPLOSION_RADIUS.get().floatValue(), false, mode);

        ServerWorld serverWorld = (ServerWorld) this.level;
        serverWorld.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 200, 3.0, 3.0, 3.0, 0.1);
        serverWorld.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 100, 3.0, 3.0, 3.0, 0.1);

        this.remove();
    }

    @Override
    public boolean canBeLeashed(PlayerEntity player) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT nbt) {
        super.addAdditionalSaveData(nbt);
        if (this.getOwnerUUID() != null) {
            nbt.putUUID("Owner", this.getOwnerUUID());
        }
        if (this.targetId != null) {
            nbt.putUUID("RamTarget", this.targetId);
        }
        nbt.putBoolean("Ramming", this.isRamming());
        nbt.putBoolean("KeepsBlocks", !this.canBreakBlocks);
        nbt.putInt("WarningTicks", this.warningTicks);
        nbt.putInt("RamTicks", this.ramTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT nbt) {
        super.readAdditionalSaveData(nbt);
        if (nbt.hasUUID("Owner")) {
            this.entityData.set(OWNER, Optional.of(nbt.getUUID("Owner")));
        }
        if (nbt.hasUUID("RamTarget")) {
            this.targetId = nbt.getUUID("RamTarget");
        }
        this.entityData.set(RAMMING, nbt.getBoolean("Ramming"));
        this.canBreakBlocks = !nbt.getBoolean("KeepsBlocks");
        this.maxUpStep = this.isRamming() ? 1.0F : 0.6F;
        this.warningTicks = nbt.getInt("WarningTicks");
        this.entityData.set(WARNING, this.warningTicks > 0);
        this.ramTicks = nbt.getInt("RamTicks");
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return InitSounds.CAR_HURT.get();
    }
}
