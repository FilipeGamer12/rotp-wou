package com.filipegamer12br.rotp_wou.util;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.calamity.Haunting;
import com.filipegamer12br.rotp_wou.calamity.InfusedBlocks;

import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.server.FMLServerStoppedEvent;
import net.minecraftforge.fml.server.ServerLifecycleHooks;

/** Calamity Infuse e Projection, que continuam mesmo com o Stand recolhido. */
@Mod.EventBusSubscriber(modid = WonderOfYouAddon.MOD_ID)
public class CalamityWorldEvents {

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (event.phase == TickEvent.Phase.END && server != null && server.isRunning()) {
            InfusedBlocks.get(server).tick(server);
            Haunting.tickAll();
        }
    }

    @SubscribeEvent
    public static void onServerStopped(FMLServerStoppedEvent event) {
        Haunting.clear();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        onBlockTouched(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        onBlockTouched(event);
    }

    private static void onBlockTouched(PlayerInteractEvent event) {
        if (event.getWorld() instanceof ServerWorld && !(event.getPlayer() instanceof FakePlayer)) {
            ServerWorld world = (ServerWorld) event.getWorld();
            InfusedBlocks.get(world.getServer()).onTouched(world, event.getPos(), event.getPlayer());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBroken(BlockEvent.BreakEvent event) {
        if (event.getWorld() instanceof ServerWorld) {
            ServerWorld world = (ServerWorld) event.getWorld();
            LivingEntity breaker = event.getPlayer() instanceof FakePlayer ? null : event.getPlayer();
            InfusedBlocks.get(world.getServer()).onBroken(world, event.getPos(), breaker);
        }
    }
}
