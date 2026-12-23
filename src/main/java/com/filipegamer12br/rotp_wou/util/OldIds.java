package com.filipegamer12br.rotp_wou.util;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.github.standobyte.jojo.action.Action;

import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Mundos salvos com versões antigas não acusam a falta das habilidades cujo ID mudou. */
@Mod.EventBusSubscriber(modid = WonderOfYouAddon.MOD_ID)
public class OldIds {

    @SubscribeEvent
    public static void onMissingActions(RegistryEvent.MissingMappings<Action<?>> event) {
        event.getMappings(WonderOfYouAddon.MOD_ID).forEach(RegistryEvent.MissingMappings.Mapping::ignore);
    }
}
