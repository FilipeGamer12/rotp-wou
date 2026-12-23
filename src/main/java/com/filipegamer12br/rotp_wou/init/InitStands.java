package com.filipegamer12br.rotp_wou.init;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.action.*;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.github.standobyte.jojo.action.Action;
import com.github.standobyte.jojo.action.stand.*;
import com.github.standobyte.jojo.entity.stand.StandEntityType;
import com.github.standobyte.jojo.entity.stand.StandPose;
import com.github.standobyte.jojo.init.power.stand.EntityStandRegistryObject;
import com.github.standobyte.jojo.power.impl.stand.StandInstance.StandPart;
import com.github.standobyte.jojo.power.impl.stand.stats.StandStats;
import com.github.standobyte.jojo.power.impl.stand.type.EntityStandType;
import com.github.standobyte.jojo.power.impl.stand.type.StandType;
import com.github.standobyte.jojo.util.mod.StoryPart;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public class InitStands {
    @SuppressWarnings("unchecked")
    public static final DeferredRegister<Action<?>> ACTIONS = DeferredRegister.create(
            (Class<Action<?>>) ((Class<?>) Action.class), WonderOfYouAddon.MOD_ID);
    @SuppressWarnings("unchecked")
    public static final DeferredRegister<StandType<?>> STANDS = DeferredRegister.create(
            (Class<StandType<?>>) ((Class<?>) StandType.class), WonderOfYouAddon.MOD_ID);

    // ======================================== Wonder of You ========================================

    /** Pose usada ao invocar as calamidades (animação "calamity"). */
    public static final StandPose CALAMITY_POSE = new StandPose("calamity");
    public static final StandPose WALK_POSE = new StandPose("walk");

    // Progressão: o nível de Resolve necessário para desbloquear cada habilidade
    private static final int DISGUISE_RESOLVE = 1;
    private static final int LIGHTNING_RESOLVE = 1;
    private static final int EXPLOSION_RESOLVE = 2;
    private static final int PROJECTION_RESOLVE = 2;
    private static final int INFUSE_RESOLVE = 3;
    private static final int ACTIVE_RESOLVE = 3;
    private static final int CAR_ATTACK_RESOLVE = 4;

    public static final RegistryObject<StandEntityAction> PUNCH = ACTIONS.register("punch",
            () -> new StandEntityLightAttack(new StandEntityLightAttack.Builder()
                    .punchSound(InitSounds.PUNCH_LIGHT)));

    public static final RegistryObject<StandEntityHeavyAttack> FINISHER_PUNCH = ACTIONS.register("finisher_punch",
            () -> new StandEntityHeavyAttack(new StandEntityHeavyAttack.Builder()
                    .punchSound(InitSounds.PUNCH_HEAVY)
                    .partsRequired(StandPart.ARMS)));

    public static final RegistryObject<StandEntityHeavyAttack> HEAVY_PUNCH = ACTIONS.register("heavy_punch",
            () -> new StandEntityHeavyAttack(new StandEntityHeavyAttack.Builder()
                    .shiftVariationOf(PUNCH)
                    .setFinisherVariation(FINISHER_PUNCH)
                    .punchSound(InitSounds.PUNCH_HEAVY)
                    .partsRequired(StandPart.ARMS)));

    public static final RegistryObject<StandEntityAction> BLOCK = ACTIONS.register("block",
            StandEntityBlock::new);

    public static final RegistryObject<CalamityPassive> CALAMITY_PASSIVE = ACTIONS.register("calamity_passive",
            () -> new CalamityPassive(new CalamityPassive.Builder()
                    .standPose(CALAMITY_POSE)
                    .holdToFire(20, false)
                    .staminaCost(125)
                    .partsRequired(StandPart.MAIN_BODY)));

    public static final RegistryObject<CalamityActive> CALAMITY_ACTIVE = ACTIONS.register("calamity_active",
            () -> new CalamityActive(new CalamityActive.Builder()
                    .resolveLevelToUnlock(ACTIVE_RESOLVE)
                    .standPose(CALAMITY_POSE)
                    .holdToFire(30, false)
                    .staminaCost(200)
                    .staminaCostTick(10)
                    .partsRequired(StandPart.MAIN_BODY)));

    public static final RegistryObject<LightningStrike> LIGHTNING_STRIKE = ACTIONS.register("lightning_strike",
            () -> new LightningStrike(new LightningStrike.Builder()
                    .resolveLevelToUnlock(LIGHTNING_RESOLVE)
                    .standPose(CALAMITY_POSE)
                    .holdToFire(30, false)
                    .staminaCost(50) // Consome 50 de stamina
                    .partsRequired(StandPart.MAIN_BODY))); // Parte necessária para executar a habilidade

    public static final RegistryObject<ExplodeVariations> TNT_DROP = ACTIONS.register("explosion",
            () -> new ExplodeVariations(new ExplodeVariations.Builder()
                    .resolveLevelToUnlock(EXPLOSION_RESOLVE)
                    .standPose(CALAMITY_POSE)
                    .shiftVariationOf(LIGHTNING_STRIKE)
                    .holdToFire(20, false)
                    .staminaCost(80)
                    .partsRequired(StandPart.MAIN_BODY)));

    // O ID antigo (calamity_car_attack) ficava no clique direito, e o RotP salva a posição de cada ID no HUD dos jogadores
    public static final RegistryObject<CarDrop> CAR_DROP = ACTIONS.register("car_attack",
            () -> new CarDrop(new CarDrop.Builder()
                    .resolveLevelToUnlock(CAR_ATTACK_RESOLVE)
                    .standPose(CALAMITY_POSE)
                    .holdToFire(20, false)
                    .staminaCost(250)
                    .partsRequired(StandPart.MAIN_BODY)));

    public static final RegistryObject<CarRam> CALAMITY_CAR_RAM = ACTIONS.register("calamity_car_ram",
            () -> new CarRam(new CarRam.Builder()
                    .resolveLevelToUnlock(CAR_ATTACK_RESOLVE)
                    .standPose(CALAMITY_POSE)
                    .holdToFire(20, false)
                    .staminaCost(480)
                    .staminaCostTick(10)
                    .standWindupDuration(10)
                    .partsRequired(StandPart.MAIN_BODY)));

    public static final RegistryObject<CalamityInfuse> CALAMITY_INFUSE = ACTIONS.register("calamity_infuse",
            () -> new CalamityInfuse(new CalamityInfuse.Builder()
                    .resolveLevelToUnlock(INFUSE_RESOLVE)
                    .standPose(CALAMITY_POSE)
                    .holdToFire(20, false)
                    .staminaCost(100)
                    .partsRequired(StandPart.MAIN_BODY)));

    public static final RegistryObject<CalamityInfuseRemove> CALAMITY_INFUSE_REMOVE = ACTIONS.register("calamity_infuse_remove",
            () -> new CalamityInfuseRemove(new CalamityInfuseRemove.Builder()
                    .resolveLevelToUnlock(INFUSE_RESOLVE)
                    .standPose(CALAMITY_POSE)
                    .shiftVariationOf(CALAMITY_INFUSE)
                    .holdToFire(20, false)
                    .partsRequired(StandPart.MAIN_BODY)));

    public static final RegistryObject<Projection> PROJECTION = ACTIONS.register("projection",
            () -> new Projection(new Projection.Builder()
                    .resolveLevelToUnlock(PROJECTION_RESOLVE)
                    .standPose(CALAMITY_POSE)
                    .holdToFire(10, false)
                    .staminaCost(120)
                    .partsRequired(StandPart.MAIN_BODY)));

    public static final RegistryObject<AkefuDisguise> AKEFU_DISGUISE = ACTIONS.register("akefu_disguise",
            () -> new AkefuDisguise(new AkefuDisguise.Builder()
                    .resolveLevelToUnlock(DISGUISE_RESOLVE)
                    .holdToFire(10, false)
                    .staminaCost(60)
                    .partsRequired(StandPart.MAIN_BODY)));


    public static final EntityStandRegistryObject<EntityStandType<StandStats>, StandEntityType<WonderOfYouEntity>> WONDER_OF_YOU =
            new EntityStandRegistryObject<>("wonder_of_you",
                    STANDS,
                    () -> new EntityStandType.Builder<>()
                            .color(0x210314)
                            .storyPartName(StoryPart.JOJOLION.getName())
                            .leftClickHotbar(
                                    PUNCH.get(),
                                    LIGHTNING_STRIKE.get(),
                                    CAR_DROP.get(),
                                    CALAMITY_INFUSE.get()
                            )
                            .rightClickHotbar(
                                    BLOCK.get(),
                                    CALAMITY_PASSIVE.get(),
                                    CALAMITY_ACTIVE.get(),
                                    CALAMITY_CAR_RAM.get(),
                                    PROJECTION.get(),
                                    AKEFU_DISGUISE.get()
                            )
                            .defaultStats(StandStats.class, new StandStats.Builder()
                                    .power(18)
                                    .speed(8)
                                    .range(10000, 10000)
                                    .durability(9)
                                    .precision(14)
                                    .build())
                            .addOst(InitSounds.WOU_OST)
                            .build(),

                    InitEntities.ENTITIES,
                    () -> new StandEntityType<>(WonderOfYouEntity::new, 0.7F, 2.1F)
                            .summonSound(InitSounds.CALAMITY1)
                            .unsummonSound(InitSounds.UNSUMMON_SOUND))
                    .withDefaultStandAttributes();
}
