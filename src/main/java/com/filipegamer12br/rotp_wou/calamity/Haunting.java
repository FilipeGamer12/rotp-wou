package com.filipegamer12br.rotp_wou.calamity;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.entity.AkefuWander;
import com.filipegamer12br.rotp_wou.entity.PhantomEntity;
import com.filipegamer12br.rotp_wou.entity.PhantomEntity.Movement;
import com.filipegamer12br.rotp_wou.init.InitEntities;
import com.filipegamer12br.rotp_wou.init.InitSounds;

import net.minecraft.entity.CreatureEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.effect.LightningBoltEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.play.server.SPlaySoundEffectPacket;
import net.minecraft.network.play.server.SSpawnObjectPacket;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;

/** Projection: por alguns segundos, cópias falsas do Stand e sons de calamidade assombram o alvo. Só existe no servidor. */
public class Haunting {
    private static final int MIN_SKY_HEIGHT = 4;
    private static final int MAX_SKY_HEIGHT = 14;

    private static final List<Haunting> ACTIVE = new ArrayList<>();

    /** Um som e o tom em que é tocado. */
    private static class Scare {
        private final Supplier<SoundEvent> sound;
        private final float pitch;

        private Scare(Supplier<SoundEvent> sound, float pitch) {
            this.sound = sound;
            this.pitch = pitch;
        }
    }

    private static final Scare[] SCARES = {
            new Scare(() -> SoundEvents.CREEPER_PRIMED, 0.5F), // o mesmo tom de um creeper de verdade
            new Scare(() -> SoundEvents.CREEPER_PRIMED, 0.5F),
            new Scare(() -> SoundEvents.TNT_PRIMED, 1.0F),
            new Scare(() -> SoundEvents.GENERIC_EXPLODE, 0.8F),
            new Scare(() -> SoundEvents.GHAST_SCREAM, 0.7F),
            new Scare(() -> SoundEvents.ENDERMAN_STARE, 1.0F),
            new Scare(() -> SoundEvents.ENDERMAN_SCREAM, 0.6F),
            new Scare(() -> SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.8F),
            new Scare(() -> SoundEvents.WITHER_SPAWN, 0.6F),
            new Scare(() -> SoundEvents.RAVAGER_ROAR, 0.7F),
            new Scare(() -> SoundEvents.ANVIL_LAND, 0.6F),
            new Scare(() -> SoundEvents.ARROW_SHOOT, 0.8F),
            new Scare(() -> SoundEvents.AMBIENT_CAVE, 0.8F),
            new Scare(InitSounds.CAR_HORN, 1.0F),
            new Scare(InitSounds.CAR_ENGINE, 1.0F)
    };

    private final Random random = new Random();
    private final UUID owner;
    private final LivingEntity target;
    @Nullable
    private final ResourceLocation skin;
    private final List<PhantomEntity> phantoms = new ArrayList<>();
    private int ticksLeft;
    private int nextPhantom;
    private int nextSound = 10;
    private int nextLightning = 30 + random.nextInt(60);
    private boolean satoru;

    private Haunting(UUID owner, LivingEntity target, @Nullable ResourceLocation skin) {
        this.owner = owner;
        this.target = target;
        this.skin = skin;
        this.ticksLeft = WouConfig.PROJECTION_DURATION.get();
    }

    public static boolean start(LivingEntity user, LivingEntity target, Optional<ResourceLocation> skin) {
        if (!(target instanceof ServerPlayerEntity || target instanceof CreatureEntity)) {
            return false;
        }
        for (Haunting haunting : ACTIVE) {
            if (haunting.target == target) {
                haunting.ticksLeft = 0; // recomeça no lugar da anterior
            }
        }
        ACTIVE.add(new Haunting(user.getUUID(), target, skin.orElse(null)));
        return true;
    }

    public static void tickAll() {
        for (Haunting haunting : new ArrayList<>(ACTIVE)) {
            if (!haunting.tick()) {
                haunting.phantoms.forEach(PhantomEntity::vanish);
                ACTIVE.remove(haunting);
            }
        }
    }

    public static void clear() {
        ACTIVE.clear();
    }

    private boolean tick() {
        if (ticksLeft-- <= 0 || !target.isAlive() || target.removed) {
            return false;
        }
        ServerWorld world = (ServerWorld) target.level;
        phantoms.removeIf(phantom -> phantom.removed);
        if (--nextPhantom <= 0) {
            nextPhantom = 15 + random.nextInt(30);
            if (phantoms.size() < WouConfig.PROJECTION_COPIES.get()) {
                spawnPhantom(world);
            }
        }
        if (target instanceof ServerPlayerEntity) {
            ServerPlayerEntity player = (ServerPlayerEntity) target;
            if (--nextSound <= 0) {
                nextSound = 20 + random.nextInt(35);
                Scare scare = SCARES[random.nextInt(SCARES.length)];
                playSound(player, scare.sound.get(), around(3, 8), 1.0F, scare.pitch);
            }
            if (--nextLightning <= 0) {
                nextLightning = 90 + random.nextInt(80);
                fakeLightning(world, player);
            }
        } else {
            ((CreatureEntity) target).setTarget(null);
            if (ticksLeft % 10 == 0) {
                scareAway((CreatureEntity) target);
            }
        }
        return true;
    }

    /** Um ponto em volta do alvo, de preferência fora do campo de visão. */
    private Vector3d around(double minDistance, double maxDistance) {
        float angle = target.yHeadRot + 180 + (random.nextFloat() - 0.5F) * 260;
        double distance = MathHelper.lerp(random.nextDouble(), minDistance, maxDistance);
        return target.position().add(Vector3d.directionFromRotation(0, angle).scale(distance));
    }

    private void spawnPhantom(ServerWorld world) {
        PhantomEntity phantom = new PhantomEntity(InitEntities.PHANTOM.get(), world);
        Movement chosen = Movement.values()[random.nextInt(Movement.values().length)];
        for (int i = 0; i < 20; i++) {
            // Se o lugar não permitir a entrada sorteada, vem andando; sem chão por perto, flutuando
            if (place(world, phantom, i < 8 ? chosen : i < 14 ? Movement.WALK : Movement.FLOAT)) {
                satoru = !satoru;
                phantom.haunt(target, owner, satoru, skin);
                world.addFreshEntity(phantom);
                phantoms.add(phantom);
                return;
            }
        }
    }

    private boolean place(ServerWorld world, PhantomEntity phantom, Movement movement) {
        Vector3d pos = around(4, 11);
        if (movement == Movement.FLOAT) {
            double y = pos.y + 1 + random.nextDouble() * 3;
            if (!world.noCollision(phantom.getType().getAABB(pos.x, y, pos.z))) {
                return false;
            }
            phantom.setPos(pos.x, y, pos.z);
            phantom.setMovement(movement);
            return true;
        }
        int y = MathHelper.floor(target.getY());
        Vector3d ground = AkefuWander.findGround(phantom, pos.x, pos.z, y + 3, y - 4);
        if (ground == null) {
            return false;
        }
        if (movement == Movement.WALK) {
            phantom.setPos(ground.x, ground.y, ground.z);
            phantom.setMovement(movement);
            return true;
        }
        double startY = ground.y - phantom.getBbHeight();
        if (movement == Movement.DESCEND) {
            int height = 0;
            while (height < MAX_SKY_HEIGHT && world.noCollision(phantom.getType().getAABB(ground.x, ground.y + height + 1, ground.z))) {
                height++;
            }
            if (height < MIN_SKY_HEIGHT) {
                return false;
            }
            startY = ground.y + height;
        }
        phantom.setPos(ground.x, startY, ground.z);
        phantom.arriveBy(movement, ground.y, random.nextBoolean() ? Movement.WALK : Movement.FLOAT);
        return true;
    }

    // Os pacotes vão só para o alvo: ninguém mais ouve nem vê nada

    private static void playSound(ServerPlayerEntity player, SoundEvent sound, Vector3d pos, float volume, float pitch) {
        player.connection.send(new SPlaySoundEffectPacket(sound, SoundCategory.HOSTILE, pos.x, pos.y + 1, pos.z, volume, pitch));
    }

    private void fakeLightning(ServerWorld world, ServerPlayerEntity player) {
        Vector3d pos = around(6, 14);
        LightningBoltEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
        if (bolt != null) {
            bolt.moveTo(pos);
            player.connection.send(new SSpawnObjectPacket(bolt)); // nunca entra no mundo de verdade
        }
        playSound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, pos, 5.0F, 0.8F + random.nextFloat() * 0.2F);
        playSound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, pos, 2.0F, 0.5F + random.nextFloat() * 0.2F);
    }

    private void scareAway(CreatureEntity mob) {
        Vector3d from = phantoms.isEmpty() ? mob.position() : phantoms.get(0).position();
        if (mob.getNavigation().isDone() || ticksLeft % 40 == 0) {
            Vector3d escape = RandomPositionGenerator.getPosAvoid(mob, 16, 7, from);
            if (escape != null) {
                mob.getNavigation().moveTo(escape.x, escape.y, escape.z, 1.5D);
            }
        }
    }
}
