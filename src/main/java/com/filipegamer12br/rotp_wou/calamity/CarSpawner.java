package com.filipegamer12br.rotp_wou.calamity;

import javax.annotation.Nullable;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.entity.CarProjectileEntity;
import com.filipegamer12br.rotp_wou.init.InitEntities;
import com.filipegamer12br.rotp_wou.init.InitSounds;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;

/** Escolhe onde o carro do Car Attack aparece, sem nunca surgir dentro de blocos. */
public class CarSpawner {
    /** Cair sobre o alvo ou surgir atrás dele e atropelá-lo. */
    public enum Mode { DROP, RAM }

    // Salvo no usuário (e não no Stand), para que desinvocar o Stand não zere o cooldown
    private static final String COOLDOWN_TAG = WonderOfYouAddon.MOD_ID + ":last_car_spawn";

    private static final int DROP_HEIGHT = 7;
    private static final double[][] DROP_OFFSETS = {
            {0, 0}, {0.75D, 0}, {-0.75D, 0}, {0, 0.75D}, {0, -0.75D}, {0.75D, 0.75D}, {0.75D, -0.75D}, {-0.75D, 0.75D}, {-0.75D, -0.75D}
    };
    // Primeiro bem atrás do alvo; os outros ângulos só servem se não houver espaço
    private static final float[] RAM_ANGLES = {0, 25, -25, 50, -50, 90, -90, 180};
    private static final double[] RAM_HEIGHTS = {0, 1, -1, 2, -2};
    private static final double RAM_MIN_DISTANCE = 3;

    private CarSpawner() {}

    /** Atropela quem atacou o usuário, se a recarga já terminou. */
    public static boolean ramAttacker(LivingEntity user, LivingEntity attacker) {
        long now = user.level.getGameTime();
        if (user.getPersistentData().contains(COOLDOWN_TAG)) {
            long elapsed = now - user.getPersistentData().getLong(COOLDOWN_TAG);
            if (elapsed >= 0 && elapsed < WouConfig.CAR_COOLDOWN.get()) {
                return false;
            }
        }
        if (!summonCar(user, attacker, Mode.RAM, true)) {
            return false;
        }
        user.getPersistentData().putLong(COOLDOWN_TAG, now);
        return true;
    }

    public static boolean summonCar(@Nullable LivingEntity owner, LivingEntity target, Mode mode, boolean canBreakBlocks) {
        World world = target.level;
        CarProjectileEntity car = new CarProjectileEntity(InitEntities.CAR_PROJECTILE.get(), world);
        car.setOwner(owner);
        car.setCanBreakBlocks(canBreakBlocks);
        // Sob um teto baixo o carro atropela; sem espaço para acelerar, ele cai
        Vector3d ramPos = null;
        Vector3d dropPos = null;
        if (mode == Mode.RAM) {
            ramPos = findRamPos(car, target);
            dropPos = ramPos == null ? findDropPos(car, target) : null;
        } else {
            dropPos = findDropPos(car, target);
            ramPos = dropPos == null ? findRamPos(car, target) : null;
        }

        int warning = WouConfig.CAR_WARNING.get();
        if (ramPos != null) {
            car.moveTo(ramPos.x, ramPos.y, ramPos.z, 0, 0);
            car.startRam(target, warning / 2);
        } else if (dropPos != null) {
            car.moveTo(dropPos.x, dropPos.y, dropPos.z, target.yRot, 0);
            car.startDrop(warning);
        } else {
            return false;
        }
        if (!world.addFreshEntity(car)) {
            return false;
        }
        // Tocado no alvo, para ser ouvido mesmo que o carro ainda não esteja visível
        world.playSound(null, car.getX(), Math.min(car.getY(), target.getEyeY()), car.getZ(),
                InitSounds.CAR_HORN.get(), car.getSoundSource(), 2.0F, 1.0F);
        return true;
    }

    private static boolean fits(CarProjectileEntity car, double x, double y, double z) {
        return car.level.noCollision(car.getType().getAABB(x, y, z));
    }

    /** O ponto mais alto (até 7 blocos) de onde o carro consegue cair livre sobre o alvo. */
    @Nullable
    private static Vector3d findDropPos(CarProjectileEntity car, LivingEntity target) {
        int lowest = MathHelper.ceil(target.getBbHeight()) + 1;
        for (double[] offset : DROP_OFFSETS) {
            double x = target.getX() + offset[0];
            double z = target.getZ() + offset[1];
            Vector3d best = null;
            for (int height = lowest; height <= Math.max(DROP_HEIGHT, lowest); height++) {
                if (!fits(car, x, target.getY() + height, z)) {
                    break;
                }
                best = new Vector3d(x, target.getY() + height, z);
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }

    /** Atrás do alvo, no chão e com o caminho livre até ele. */
    @Nullable
    private static Vector3d findRamPos(CarProjectileEntity car, LivingEntity target) {
        Vector3d targetCenter = target.position().add(0, 0.9D, 0);
        for (double distance = WouConfig.CAR_RAM_DISTANCE.get(); distance >= RAM_MIN_DISTANCE; distance--) {
            for (float angle : RAM_ANGLES) {
                Vector3d behind = Vector3d.directionFromRotation(0, target.yHeadRot + 180 + angle).scale(distance);
                for (double height : RAM_HEIGHTS) {
                    double x = target.getX() + behind.x;
                    double y = Math.floor(target.getY() + 1.0E-3D) + height;
                    double z = target.getZ() + behind.z;
                    if (fits(car, x, y + 0.01D, z) && !fits(car, x, y - 0.6D, z)
                            && car.level.clip(new RayTraceContext(new Vector3d(x, y + 1, z), targetCenter,
                                    RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, car))
                                    .getType() == RayTraceResult.Type.MISS) {
                        return new Vector3d(x, y + 0.01D, z);
                    }
                }
            }
        }
        return null;
    }
}
