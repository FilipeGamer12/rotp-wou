package com.filipegamer12br.rotp_wou.calamity;

import net.minecraft.entity.LivingEntity;
import net.minecraft.potion.Effect;
import net.minecraft.potion.Effects;

/** Calamity Passive: o usuário não sofre com fome, veneno nem wither. */
public class EffectImmunity {
    private static final Effect[] NEGATED = { Effects.HUNGER, Effects.POISON, Effects.WITHER };

    private EffectImmunity() {}

    public static boolean isNegated(Effect effect) {
        for (Effect negated : NEGATED) {
            if (negated == effect) {
                return true;
            }
        }
        return false;
    }

    /** Tira os efeitos que o usuário já tinha antes de ligar a habilidade. */
    public static void cure(LivingEntity user) {
        for (Effect negated : NEGATED) {
            if (user.hasEffect(negated)) {
                user.removeEffect(negated);
            }
        }
    }
}
