package com.filipegamer12br.rotp_wou.client;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.calamity.CalamityTargets;
import com.filipegamer12br.rotp_wou.calamity.WallPass;
import com.filipegamer12br.rotp_wou.network.WouNetwork;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Só o cliente sabe que o jogador está forçando o movimento contra a parede. */
@EventBusSubscriber(modid = WonderOfYouAddon.MOD_ID, value = Dist.CLIENT)
public class WallPassInput {
    private static final int PUSH_TICKS = 10;

    private static int pushTicks;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ClientPlayerEntity player = Minecraft.getInstance().player;
        if (player == null || player.input == null || !player.isShiftKeyDown() || player.input.forwardImpulse <= 0
                || !player.horizontalCollision || !WallPass.canPass(player, CalamityTargets.getActiveStand(player))) {
            pushTicks = 0;
            return;
        }
        if (++pushTicks >= PUSH_TICKS) {
            pushTicks = 0;
            WouNetwork.sendWallPass();
        }
    }
}
