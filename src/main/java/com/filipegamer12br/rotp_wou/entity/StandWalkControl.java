package com.filipegamer12br.rotp_wou.entity;

import com.filipegamer12br.rotp_wou.network.WouNetwork;

import net.minecraft.util.math.vector.Vector3d;

/**
 * No controle remoto, o Stand anda no chão, com gravidade e pulo. Apertar o pulo duas vezes alterna para o voo
 * normal do RotP, como no modo criativo. Só existe no cliente de quem o controla: o servidor recebe a posição pronta.
 */
class StandWalkControl {
    private static final double MAX_WALK_SPEED = 0.28D; // a corrida de um jogador
    private static final double SNEAK_FACTOR = 0.3D;
    private static final double GRAVITY = 0.08D;
    private static final double DRAG = 0.98D;
    private static final double JUMP = 0.42D;
    private static final double SWIM = 0.12D;
    private static final int DOUBLE_TAP_TICKS = 7;

    private final WonderOfYouEntity stand;
    private boolean flying;
    private boolean wasJumping;
    private int tapTicks;
    private double fallSpeed;
    private double lastY;

    StandWalkControl(WonderOfYouEntity stand) {
        this.stand = stand;
    }

    boolean isFlying() {
        return flying;
    }

    void reset() {
        flying = false;
        wasJumping = true; // um pulo já apertado ao assumir o controle não conta
        tapTicks = 0;
        fallSpeed = 0;
        lastY = stand.getY();
    }

    /** Chamado uma vez por tick, antes do movimento. Retorna se o Stand está voando. */
    boolean updateFlight(boolean jumping, boolean sneaking) {
        if (tapTicks > 0) {
            tapTicks--;
        }
        if (jumping && !wasJumping) {
            if (tapTicks > 0) {
                setFlying(!flying);
                tapTicks = 0;
            } else {
                tapTicks = DOUBLE_TAP_TICKS;
            }
        }
        wasJumping = jumping;
        if (flying && sneaking && stand.isOnGround()) {
            setFlying(false); // pousou
        } else if (!flying && stand.getY() < 0) {
            setFlying(true); // não cai no vazio
        }
        return flying;
    }

    private void setFlying(boolean flying) {
        this.flying = flying;
        fallSpeed = 0;
        lastY = stand.getY();
        stand.setDeltaMovement(Vector3d.ZERO); // não leva o embalo da queda para o voo
        WouNetwork.sendStandFlight(flying);
    }

    /** Transforma o movimento de voo, já na direção certa, em um passo no chão. */
    Vector3d walk(Vector3d motion, double speed, boolean jumping, boolean sneaking) {
        double moved = stand.getY() - lastY;
        lastY = stand.getY();
        if (stand.isInWater() || stand.isInLava()) {
            fallSpeed = jumping ? SWIM : Math.max(fallSpeed - 0.02D, -SWIM);
        } else if (stand.isOnGround()) {
            fallSpeed = jumping ? JUMP : -GRAVITY;
        } else {
            // Bateu a cabeça ou foi segurado pelo alcance do Stand
            if (fallSpeed > 0 && moved < fallSpeed * 0.5D || fallSpeed < -0.5D && moved > fallSpeed * 0.5D) {
                fallSpeed = 0;
            }
            fallSpeed = (fallSpeed - GRAVITY) * DRAG;
        }
        double factor = (speed > MAX_WALK_SPEED ? MAX_WALK_SPEED / speed : 1) * (sneaking ? SNEAK_FACTOR : 1);
        return new Vector3d(motion.x * factor, fallSpeed, motion.z * factor);
    }
}
