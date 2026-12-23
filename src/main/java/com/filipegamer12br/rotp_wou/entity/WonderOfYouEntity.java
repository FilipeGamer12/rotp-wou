package com.filipegamer12br.rotp_wou.entity;

import com.filipegamer12br.rotp_wou.calamity.ApproachGuard;
import com.filipegamer12br.rotp_wou.calamity.EffectImmunity;
import com.filipegamer12br.rotp_wou.calamity.PursuitMeter;
import com.filipegamer12br.rotp_wou.init.InitStands;
import com.github.standobyte.jojo.action.stand.IHasStandPunch;
import com.github.standobyte.jojo.action.stand.StandEntityAction;
import com.github.standobyte.jojo.action.stand.StandEntityBlock;
import com.github.standobyte.jojo.action.stand.StandEntityUnsummon;
import com.github.standobyte.jojo.client.ClientUtil;
import com.github.standobyte.jojo.entity.stand.StandEntity;
import com.github.standobyte.jojo.entity.stand.StandEntityType;
import com.github.standobyte.jojo.entity.stand.StandPose;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

public class WonderOfYouEntity extends StandEntity {
    private static final DataParameter<Boolean> IS_CALAMITY_PASSIVE_ENABLED =
            EntityDataManager.defineId(WonderOfYouEntity.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> IS_CALAMITY_ACTIVE_ENABLED =
            EntityDataManager.defineId(WonderOfYouEntity.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> IS_CAR_ATTACK_ENABLED =
            EntityDataManager.defineId(WonderOfYouEntity.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> IS_DISGUISED =
            EntityDataManager.defineId(WonderOfYouEntity.class, DataSerializers.BOOLEAN);

    private static final DataParameter<Boolean> IS_FLYING =
            EntityDataManager.defineId(WonderOfYouEntity.class, DataSerializers.BOOLEAN);

    private static final double WALK_START_SPEED = 0.05D; // blocos por tick
    private static final double WALK_STOP_SPEED = 0.02D;

    private final PursuitMeter pursuitMeter = new PursuitMeter(this);
    private final ApproachGuard approachGuard = new ApproachGuard(this);
    private final AkefuWander wander = new AkefuWander(this);
    private final SatoruGuard guard = new SatoruGuard(this);

    // Usados pelas cópias da habilidade Projection, que só emprestam a aparência do Stand no cliente
    private boolean puppet;
    private float puppetAlpha;

    private final StandWalkControl walkControl = new StandWalkControl(this);

    // Animação de andar, só no cliente
    private boolean posingWalk;
    private boolean walking;
    private double walkSpeed;
    private int airTicks;
    private float walkBlend;
    private float prevWalkBlend;
    private Entity walkMover;
    private Vector3d walkLastPos;

    // Usados só no servidor, para definir o custo da habilidade que acabou de ser executada
    private StandEntityAction lastFreeAction;
    private StandEntityAction lastPaidAction;
    private int lastActionTick = -1;

    public WonderOfYouEntity(StandEntityType<WonderOfYouEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(IS_CALAMITY_PASSIVE_ENABLED, false);
        entityData.define(IS_CALAMITY_ACTIVE_ENABLED, false);
        entityData.define(IS_CAR_ATTACK_ENABLED, false);
        entityData.define(IS_DISGUISED, false);
        entityData.define(IS_FLYING, false);
    }

    public boolean isCalamityPassiveEnabled() {
        return entityData.get(IS_CALAMITY_PASSIVE_ENABLED);
    }

    public void setIsCalamityPassiveEnabled(boolean status) {
        entityData.set(IS_CALAMITY_PASSIVE_ENABLED, status);
    }

    public boolean isCalamityActiveEnabled() {
        return entityData.get(IS_CALAMITY_ACTIVE_ENABLED);
    }

    public void setIsCalamityActiveEnabled(boolean status) {
        entityData.set(IS_CALAMITY_ACTIVE_ENABLED, status);
    }

    /** O carro que atropela quem ataca o usuário. */
    public boolean isCarAttackEnabled() {
        return entityData.get(IS_CAR_ATTACK_ENABLED);
    }

    public void setCarAttackEnabled(boolean status) {
        entityData.set(IS_CAR_ATTACK_ENABLED, status);
    }

    // Disfarce de Satoru Akefu
    public boolean isDisguised() {
        return entityData.get(IS_DISGUISED);
    }

    public void setDisguised(boolean disguised) {
        if (disguised == isDisguised()) {
            return;
        }
        entityData.set(IS_DISGUISED, disguised);
        maxUpStep = disguised ? 1.0F : 0.6F;
        wander.reset();
        updateNoPhysics(); // passeando, ele colide com o cenário
        if (!level.isClientSide()) {
            poof();
        }
    }

    public void poof() {
        ((ServerWorld) level).sendParticles(ParticleTypes.POOF, getX(), getY(0.5D), getZ(), 25, 0.3D, 0.6D, 0.3D, 0.02D);
    }

    /** Disfarçado, ele passeia por conta própria em vez de seguir o usuário. */
    public boolean isWandering() {
        return isDisguised() && !isArmsOnlyMode() && !isManuallyControlled() && !isRemotePositionFixed() && !isBeingRetracted();
    }

    @Override
    public boolean isFollowingUser() {
        return super.isFollowingUser() && !isWandering();
    }

    @Override
    protected boolean shouldHaveNoPhysics() {
        return super.shouldHaveNoPhysics() && !isWandering();
    }

    @Override
    public void updatePosition() {
        if (!isWandering()) {
            super.updatePosition();
        } else if (!level.isClientSide() && getUser() != null) { // nos clientes, a posição vem do servidor
            wander.tick(getUser());
        }
    }

    @Override
    public void defaultRotation() {
        if (!isWandering()) {
            super.defaultRotation();
        }
    }

    @Override
    public void retractStand(boolean toUnsummon) {
        // Ao sair do controle manual, volta a passear em vez de voar até o usuário
        if (isDisguised() && !toUnsummon) {
            return;
        }
        super.retractStand(toUnsummon);
    }

    // ---------------------------------------- Controle remoto ----------------------------------------

    @Override
    public void setManualControl(boolean manualControl, boolean fixRemotePosition) {
        super.setManualControl(manualControl, fixRemotePosition);
        setFlying(false); // sempre começa andando
    }

    /** No servidor, avisa os outros jogadores se o Stand controlado está voando ou andando. */
    public void setFlying(boolean flying) {
        entityData.set(IS_FLYING, flying);
    }

    private boolean isFlyingManually() {
        return isManuallyControlled() && (isControlledByThisClient() ? walkControl.isFlying() : entityData.get(IS_FLYING));
    }

    private boolean isControlledByThisClient() {
        return level.isClientSide() && isManuallyControlled() && getUser() == ClientUtil.getClientPlayer();
    }

    /** O RotP chama este método a cada tick, no cliente de quem controla o Stand. */
    @Override
    public void moveStandManually(float strafe, float forward, boolean jumping, boolean sneaking) {
        if (!isManuallyControlled() || !canMoveManually() || walkControl.updateFlight(jumping, sneaking)) {
            super.moveStandManually(strafe, forward, jumping, sneaking);
            return;
        }
        super.moveStandManually(strafe, forward, false, false);
        setDeltaMovement(walkControl.walk(getDeltaMovement().multiply(hadInput() ? 1 : 0, 0, hadInput() ? 1 : 0),
                getAttributeValue(Attributes.MOVEMENT_SPEED), getManualMovementLocks().up(jumping), sneaking));
    }

    /** Disfarçado de humano, até quem não é usuário de Stand o enxerga. */
    @Override
    public boolean isVisibleForAll() {
        return puppet || isDisguised() || super.isVisibleForAll();
    }

    @Override
    public StandPose getStandPose() {
        return posingWalk ? InitStands.WALK_POSE : puppet ? StandPose.IDLE : super.getStandPose();
    }

    /** Usado pelo modelo para calcular a pose de andar, que é misturada com a de repouso. */
    public void setPosingWalk(boolean posingWalk) {
        this.posingWalk = posingWalk;
    }

    /** O quanto o Stand está andando (0 = parado, 1 = andando). Só no cliente. */
    public float getWalkBlend(float partialTick) {
        float blend = MathHelper.lerp(partialTick, prevWalkBlend, walkBlend);
        return blend * blend * (3 - 2 * blend);
    }

    /**
     * Seguindo o usuário, a posição do Stand oscila entre a do servidor e a do cliente. Por isso, quem
     * define se ele anda é o deslocamento do próprio usuário.
     */
    private void tickWalk() {
        LivingEntity user = getUser();
        Entity mover = user != null && isFollowingUser() ? user : this;
        double distance = 0;
        double height = 0;
        if (mover == walkMover && walkLastPos != null) {
            distance = Math.hypot(mover.getX() - walkLastPos.x, mover.getZ() - walkLastPos.z);
            height = Math.abs(mover.getY() - walkLastPos.y);
            if (distance > 3) {
                distance = 0; // teleporte
            }
        }
        walkMover = mover;
        walkLastPos = mover.position();
        walkSpeed += (distance - walkSpeed) * 0.35D;

        // Voando, caindo ou montado, o usuário não anda, e o Stand volta a flutuar. Um pulo não interrompe a caminhada
        // No controle remoto, o servidor não informa se o Stand está no chão: uma queda é percebida pela velocidade
        boolean inAir = mover == user ? !user.isOnGround() : isManuallyControlled() && height > 0.3D;
        airTicks = inAir ? airTicks + 1 : 0;
        boolean canWalk = airTicks < 15 && !isFlyingManually() && !mover.isPassenger() && !isBeingRetracted();
        // Limites diferentes para começar e parar, para não ficar alternando
        walking = canWalk && walkSpeed > (walking ? WALK_STOP_SPEED : WALK_START_SPEED);

        prevWalkBlend = walkBlend;
        walkBlend = MathHelper.clamp(walkBlend + (walking ? 0.2F : -0.2F), 0, 1);
    }

    public PursuitMeter getPursuitMeter() {
        return pursuitMeter;
    }

    public SatoruGuard getGuard() {
        return guard;
    }

    void faceTowards(Entity target) {
        float yaw = (float) Math.toDegrees(MathHelper.atan2(target.getZ() - getZ(), target.getX() - getX())) - 90;
        yRot = yaw;
        yHeadRot = yaw;
    }

    /** Transforma esta entidade, criada só no cliente e fora do mundo, na aparência de uma cópia. */
    public void setPuppet(boolean disguised, float alpha, float walk) {
        puppet = true;
        puppetAlpha = alpha;
        entityData.set(IS_DISGUISED, disguised);
        walkBlend = walk;
        prevWalkBlend = walk;
        overlayTickCount = 100; // sem o brilho branco da invocação
    }

    @Override
    public float getAlpha(float partialTick) {
        return puppet ? puppetAlpha : super.getAlpha(partialTick);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide()) {
            if (!isManuallyControlled()) {
                walkControl.reset();
            }
            tickWalk();
            return;
        }
        if (!isAlive()) {
            return;
        }
        LivingEntity user = getUser();
        if (isCalamityActiveEnabled() && user != null && user.isAlive()) {
            pursuitMeter.tick(user);
        } else {
            pursuitMeter.clear();
        }
        if (isCalamityPassiveEnabled() && user != null && user.isAlive()) {
            approachGuard.tick(user);
            EffectImmunity.cure(user);
        } else {
            approachGuard.clear();
        }
        if (isWandering() && user != null && user.isAlive()) {
            guard.tick(user);
        }

        if (isDisguised()) {
            StandEntityAction action = getCurrentTaskAction();
            // Um médico não luta: atacar ou defender revela o Stand. Ao ser recolhido, ele também se revela
            if (action instanceof IHasStandPunch || action instanceof StandEntityBlock
                    || action instanceof StandEntityUnsummon) {
                setDisguised(false);
            }
        }
    }

    /** O RotP cobra a stamina logo depois de standPerform, no mesmo tick. */
    public void setActionCharged(StandEntityAction action, boolean charged) {
        lastPaidAction = charged ? action : null;
        lastFreeAction = charged ? null : action;
        lastActionTick = tickCount;
    }

    public boolean wasJustPerformedForFree(StandEntityAction action) {
        return lastActionTick == tickCount && lastFreeAction == action;
    }

    public boolean wasJustPerformedAsPaid(StandEntityAction action) {
        return lastActionTick == tickCount && lastPaidAction == action;
    }
}
