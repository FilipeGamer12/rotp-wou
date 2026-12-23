package com.filipegamer12br.rotp_wou;

import net.minecraftforge.common.ForgeConfigSpec;

/** Configuração do addon (config/rotp_wou-common.toml). */
public class WouConfig {
    public static final ForgeConfigSpec SPEC;

    // Calamity Passive
    public static final ForgeConfigSpec.DoubleValue PASSIVE_REDUCTION;
    public static final ForgeConfigSpec.DoubleValue PASSIVE_REFLECT;
    public static final ForgeConfigSpec.IntValue PASSIVE_SLOWNESS;
    public static final ForgeConfigSpec.DoubleValue PASSIVE_STUMBLE_RADIUS;
    public static final ForgeConfigSpec.IntValue PASSIVE_STUMBLE_INTERVAL;
    public static final ForgeConfigSpec.IntValue PASSIVE_NAUSEA;

    // Calamity Active
    public static final ForgeConfigSpec.DoubleValue PURSUIT_RADIUS;
    public static final ForgeConfigSpec.DoubleValue GAIN_APPROACH;
    public static final ForgeConfigSpec.DoubleValue GAIN_LOOK;
    public static final ForgeConfigSpec.DoubleValue GAIN_MOB_TARGET;
    public static final ForgeConfigSpec.DoubleValue GAIN_ATTACK;
    public static final ForgeConfigSpec.DoubleValue DECAY_IDLE;
    public static final ForgeConfigSpec.DoubleValue DECAY_RETREAT;
    public static final ForgeConfigSpec.DoubleValue ACCIDENT_THRESHOLD;
    public static final ForgeConfigSpec.IntValue ACCIDENT_MIN_INTERVAL;
    public static final ForgeConfigSpec.IntValue ACCIDENT_MAX_INTERVAL;
    public static final ForgeConfigSpec.DoubleValue ACCIDENT_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue ACCIDENT_DROPS_ITEM;
    public static final ForgeConfigSpec.BooleanValue RETURN_ARROWS;

    // Car Attack
    public static final ForgeConfigSpec.IntValue CAR_DROP_COOLDOWN;
    public static final ForgeConfigSpec.IntValue CAR_COOLDOWN;
    public static final ForgeConfigSpec.IntValue CAR_WARNING;
    public static final ForgeConfigSpec.DoubleValue CAR_EXPLOSION_RADIUS;
    public static final ForgeConfigSpec.DoubleValue CAR_RAM_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue CAR_RAM_MAX_SPEED;
    public static final ForgeConfigSpec.BooleanValue CAR_BREAKS_BLOCKS;

    public static final ForgeConfigSpec.BooleanValue EXPLOSION_BREAKS_BLOCKS;

    // Calamity Infuse
    public static final ForgeConfigSpec.IntValue INFUSE_MAX_BLOCKS;
    public static final ForgeConfigSpec.IntValue INFUSE_MINUTES;
    public static final ForgeConfigSpec.IntValue INFUSE_RECHARGE;

    // Projection
    public static final ForgeConfigSpec.IntValue PROJECTION_DURATION;
    public static final ForgeConfigSpec.IntValue PROJECTION_COOLDOWN;
    public static final ForgeConfigSpec.IntValue PROJECTION_COPIES;

    // Habilidades que não precisam ser ativadas
    public static final ForgeConfigSpec.BooleanValue WALL_PASS;
    public static final ForgeConfigSpec.IntValue WALL_PASS_MIN;
    public static final ForgeConfigSpec.IntValue WALL_PASS_MAX;
    public static final ForgeConfigSpec.BooleanValue GUARD;
    public static final ForgeConfigSpec.IntValue GUARD_COOLDOWN;
    public static final ForgeConfigSpec.DoubleValue GUARD_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue GUARD_STAMINA;
    public static final ForgeConfigSpec.DoubleValue GUARD_ARROW_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue GUARD_ARROW_STAMINA;
    public static final ForgeConfigSpec.IntValue GUARD_ARROW_POISON;
    public static final ForgeConfigSpec.DoubleValue GUARD_STUMBLE_STAMINA;
    public static final ForgeConfigSpec.DoubleValue GUARD_CAR_STAMINA;
    public static final ForgeConfigSpec.DoubleValue GUARD_STAMINA_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue GUARD_STUMBLE_CHANCE;
    public static final ForgeConfigSpec.IntValue GUARD_ARROW_CHANCE;
    public static final ForgeConfigSpec.IntValue GUARD_LIGHTNING_CHANCE;
    public static final ForgeConfigSpec.IntValue GUARD_CAR_CHANCE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("calamity_passive");
        PASSIVE_REDUCTION = b.comment("Fraction of the damage the user does not take",
                "Fracao do dano que o usuario deixa de receber")
                .defineInRange("damageReduction", 0.5D, 0D, 1D);
        PASSIVE_REFLECT = b.comment("Fraction of the damage reflected to the attacker",
                "Fracao do dano devolvida a quem atacou")
                .defineInRange("reflectedDamage", 0.5D, 0D, 5D);
        PASSIVE_SLOWNESS = b.comment("Ticks of Slowness II given to the attacker").defineInRange("slownessDuration", 100, 0, 12000);
        PASSIVE_STUMBLE_RADIUS = b.comment("Enemies trying to get closer than this stumble").defineInRange("stumbleRadius", 7D, 0D, 64D);
        PASSIVE_STUMBLE_INTERVAL = b.comment("Minimum ticks between two stumbles of the same enemy").defineInRange("stumbleInterval", 160, 20, 12000);
        PASSIVE_NAUSEA = b.comment("Ticks of Nausea given to who stumbles").defineInRange("nauseaDuration", 200, 0, 12000);
        b.pop();

        b.comment("The pursuit meter goes from 0 to 100. Gains and decays are per second, except attackGain (per attack)",
                "O medidor de perseguicao vai de 0 a 100. Ganhos e perdas sao por segundo, menos attackGain (por ataque)")
                .push("calamity_active");
        PURSUIT_RADIUS = b.defineInRange("radius", 32D, 1D, 128D);
        GAIN_APPROACH = b.comment("Moving towards the user at sprinting speed").defineInRange("approachGain", 14D, 0D, 100D);
        GAIN_LOOK = b.comment("Looking at the user (doubled while drawing a bow or using an item)").defineInRange("lookGain", 7D, 0D, 100D);
        GAIN_MOB_TARGET = b.comment("Mobs that have the user as their target").defineInRange("mobTargetGain", 10D, 0D, 100D);
        GAIN_ATTACK = b.defineInRange("attackGain", 20D, 0D, 100D);
        DECAY_IDLE = b.comment("Neither chasing nor looking").defineInRange("idleDecay", 6D, 0D, 100D);
        DECAY_RETREAT = b.comment("Moving away from the user").defineInRange("retreatDecay", 20D, 0D, 100D);
        ACCIDENT_THRESHOLD = b.comment("Accidents start happening from this value on").defineInRange("accidentThreshold", 25D, 1D, 100D);
        ACCIDENT_MIN_INTERVAL = b.comment("Ticks between accidents with the meter at 100").defineInRange("minInterval", 35, 5, 12000);
        ACCIDENT_MAX_INTERVAL = b.comment("Ticks between accidents with the meter at the threshold").defineInRange("maxInterval", 100, 5, 12000);
        ACCIDENT_DAMAGE = b.comment("Damage multiplier of all accidents").defineInRange("accidentDamage", 1D, 0D, 100D);
        ACCIDENT_DROPS_ITEM = b.comment("Accidents can make players drop the item in their hand").define("accidentsDropItems", true);
        RETURN_ARROWS = b.comment("Arrows fly back to whoever shot them (otherwise they just disappear)").define("returnArrows", true);
        b.pop();

        b.push("car_attack");
        CAR_DROP_COOLDOWN = b.comment("Ticks between two uses of the Car Attack").defineInRange("dropCooldown", 200, 0, 72000);
        CAR_COOLDOWN = b.comment("Ticks between two cars that run over whoever attacks the user").defineInRange("cooldown", 120, 0, 72000);
        CAR_WARNING = b.comment("Ticks of warning before the car falls (the ramming car waits half of it)").defineInRange("warning", 20, 0, 200);
        CAR_EXPLOSION_RADIUS = b.defineInRange("explosionRadius", 6D, 0D, 20D);
        CAR_RAM_DISTANCE = b.comment("How far behind the enemy the ramming car appears").defineInRange("ramDistance", 5D, 3D, 16D);
        CAR_RAM_MAX_SPEED = b.comment("Blocks per tick").defineInRange("ramMaxSpeed", 1.1D, 0.1D, 3D);
        CAR_BREAKS_BLOCKS = b.comment("Also requires the mobGriefing game rule").define("breaksBlocks", true);
        b.pop();

        b.push("explosion");
        EXPLOSION_BREAKS_BLOCKS = b.comment("Also requires the mobGriefing game rule").define("breaksBlocks", true);
        b.pop();

        b.push("calamity_infuse");
        INFUSE_MAX_BLOCKS = b.comment("Blocks each user can keep infused at the same time").defineInRange("maxBlocks", 5, 1, 64);
        INFUSE_MINUTES = b.comment("Duration in minutes").defineInRange("minutes", 15, 1, 1440);
        INFUSE_RECHARGE = b.comment("Ticks before the same block can cause another calamity").defineInRange("recharge", 100, 10, 72000);
        b.pop();

        b.push("projection");
        PROJECTION_DURATION = b.comment("In ticks").defineInRange("duration", 400, 20, 12000);
        PROJECTION_COOLDOWN = b.comment("In ticks").defineInRange("cooldown", 600, 0, 72000);
        PROJECTION_COPIES = b.comment("Copies haunting the target at the same time").defineInRange("copies", 3, 1, 10);
        b.pop();

        b.comment("Sneaking and walking against a wall for half a second takes the user to the other side",
                "Agachar e andar contra uma parede por meio segundo leva o usuario para o outro lado")
                .push("wall_pass");
        WALL_PASS = b.define("enabled", true);
        WALL_PASS_MIN = b.comment("Thickest wall, in blocks, with the lowest Resolve level").defineInRange("minBlocks", 3, 1, 32);
        WALL_PASS_MAX = b.comment("Thickest wall, in blocks, with the highest Resolve level").defineInRange("maxBlocks", 10, 1, 32);
        b.pop();

        b.comment("While disguised as Satoru Akefu, the Stand strikes threats to the user with lightning",
                "Disfarcado de Satoru Akefu, o Stand usa raios contra quem ameaca o usuario")
                .push("satoru_guard");
        GUARD = b.define("enabled", true);
        GUARD_COOLDOWN = b.comment("In ticks").defineInRange("cooldown", 100, 10, 72000);
        GUARD_DAMAGE = b.defineInRange("damage", 5D, 0D, 100D);
        GUARD_STAMINA = b.comment("Stamina of the user spent by each lightning").defineInRange("lightningStamina", 50D, 0D, 10000D);
        GUARD_ARROW_DAMAGE = b.defineInRange("arrowDamage", 3D, 0D, 100D);
        GUARD_ARROW_STAMINA = b.comment("Stamina of the user spent by each arrow").defineInRange("arrowStamina", 30D, 0D, 10000D);
        GUARD_ARROW_POISON = b.comment("Poison duration in ticks, only for players (mobs are hit by spectral arrows). 0 disables the poisoned arrows")
                .defineInRange("arrowPoisonDuration", 100, 0, 12000);
        GUARD_STUMBLE_STAMINA = b.comment("Stamina of the user spent by each stumble").defineInRange("stumbleStamina", 20D, 0D, 10000D);
        GUARD_CAR_STAMINA = b.comment("Stamina of the user spent by each car").defineInRange("carStamina", 250D, 0D, 10000D);
        GUARD_STAMINA_MULTIPLIER = b.comment("All the stamina costs above are multiplied by this",
                "Todos os custos de stamina acima sao multiplicados por este valor")
                .defineInRange("staminaMultiplier", 2.5D, 0D, 100D);
        GUARD_STUMBLE_CHANCE = b.comment("Chances of each calamity, relative to each other. 0 disables it",
                "Chances de cada calamidade, em relacao as outras. 0 desativa")
                .defineInRange("stumbleChance", 40, 0, 1000);
        GUARD_ARROW_CHANCE = b.defineInRange("arrowChance", 40, 0, 1000);
        GUARD_LIGHTNING_CHANCE = b.defineInRange("lightningChance", 19, 0, 1000);
        GUARD_CAR_CHANCE = b.defineInRange("carChance", 1, 0, 1000);
        b.pop();

        SPEC = b.build();
    }
}
