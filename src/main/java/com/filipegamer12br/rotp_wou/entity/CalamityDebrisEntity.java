package com.filipegamer12br.rotp_wou.entity;

import java.util.function.Predicate;


import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.item.FallingBlockEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.BlockParticleData;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

/**
 * Bloco que cai sobre um alvo e se despedaça, sem nunca ser colocado no mundo nem virar item.
 * Para os clientes é um bloco em queda comum, então não precisa de registro próprio.
 */
public class CalamityDebrisEntity extends FallingBlockEntity {
    private static final int MAX_TICKS = 100;

    private final DamageSource source;
    private final Predicate<LivingEntity> victims;
    private final float damage;

    public CalamityDebrisEntity(World world, double x, double y, double z, BlockState state,
            DamageSource source, Predicate<LivingEntity> victims, float damage) {
        super(world, x, y, z, state);
        this.source = source;
        this.victims = victims;
        this.damage = damage;
        this.dropItem = false;
    }

    @Override
    public void tick() {
        this.time++;
        this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.05D, 0.0D));
        this.move(MoverType.SELF, this.getDeltaMovement());
        if (this.level.isClientSide()) {
            return;
        }
        for (LivingEntity target : this.level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.1D), this.victims)) {
            target.hurt(this.source, this.damage);
            this.shatter();
            return;
        }
        if (this.onGround || this.time > MAX_TICKS) {
            this.shatter();
        }
    }

    private void shatter() {
        ((ServerWorld) this.level).sendParticles(new BlockParticleData(ParticleTypes.BLOCK, this.getBlockState()),
                this.getX(), this.getY() + 0.5D, this.getZ(), 40, 0.3D, 0.3D, 0.3D, 0.1D);
        this.level.playSound(null, this.getX(), this.getY(), this.getZ(),
                this.getBlockState().getSoundType().getBreakSound(), SoundCategory.HOSTILE, 1.0F, 0.9F);
        this.remove();
    }

    // Recarregado do disco, seria um bloco em queda comum e poderia ser colocado no mundo
    @Override
    public boolean save(CompoundNBT nbt) {
        return false;
    }

    @Override
    public boolean saveAsPassenger(CompoundNBT nbt) {
        return false;
    }
}
