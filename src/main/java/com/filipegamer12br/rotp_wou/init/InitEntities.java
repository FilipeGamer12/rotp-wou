package com.filipegamer12br.rotp_wou.init;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.entity.CarProjectileEntity;
import com.filipegamer12br.rotp_wou.entity.PhantomEntity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.EntityClassification;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class InitEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(
            ForgeRegistries.ENTITIES, WonderOfYouAddon.MOD_ID);

    public static final RegistryObject<EntityType<CarProjectileEntity>> CAR_PROJECTILE = ENTITIES.register("car_projectile",
            () -> EntityType.Builder.<CarProjectileEntity>of(CarProjectileEntity::new, EntityClassification.MISC)
                    .sized(2F, 2F)
                    .setUpdateInterval(2) // Intervalo em ticks para atualização
                    .build(WonderOfYouAddon.MOD_ID + ":car_projectile"));

    public static final RegistryObject<EntityType<PhantomEntity>> PHANTOM = ENTITIES.register("projection_phantom",
            () -> EntityType.Builder.<PhantomEntity>of(PhantomEntity::new, EntityClassification.MISC)
                    .sized(0.7F, 2.1F)
                    .clientTrackingRange(4)
                    .setUpdateInterval(2)
                    .noSave()
                    .noSummon()
                    .build(WonderOfYouAddon.MOD_ID + ":projection_phantom"));
    }