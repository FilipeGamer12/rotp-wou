package com.filipegamer12br.rotp_wou.entity;

import javax.annotation.Nullable;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.TNTEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

/** TNT que não destrói o terreno. Para os clientes é uma TNT comum, então não precisa de registro próprio. */
public class CalamityTntEntity extends TNTEntity {

    public CalamityTntEntity(World world, double x, double y, double z, @Nullable LivingEntity owner) {
        super(world, x, y, z, owner);
    }

    @Override
    protected void explode() {
        this.level.explode(this, DamageSource.explosion(this.getOwner()), null,
                this.getX(), this.getY(0.0625D), this.getZ(), 4.0F, false, Explosion.Mode.NONE);
    }
}
