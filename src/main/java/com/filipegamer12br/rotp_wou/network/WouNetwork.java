package com.filipegamer12br.rotp_wou.network;

import java.util.Optional;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.calamity.CalamityTargets;
import com.filipegamer12br.rotp_wou.calamity.WallPass;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

public class WouNetwork {
    private static final String VERSION = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(WonderOfYouAddon.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private WouNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(0, WallPassPacket.class, (packet, buffer) -> {}, buffer -> new WallPassPacket(), (packet, context) -> {
            context.get().enqueueWork(() -> {
                ServerPlayerEntity sender = context.get().getSender();
                if (sender != null) {
                    WallPass.tryPass(sender);
                }
            });
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(1, StandFlightPacket.class, (packet, buffer) -> buffer.writeBoolean(packet.flying),
                buffer -> new StandFlightPacket(buffer.readBoolean()), (packet, context) -> {
            context.get().enqueueWork(() -> {
                ServerPlayerEntity sender = context.get().getSender();
                WonderOfYouEntity stand = sender != null ? CalamityTargets.getActiveStand(sender) : null;
                if (stand != null && stand.isManuallyControlled()) {
                    stand.setFlying(packet.flying);
                }
            });
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    /** O jogador alternou entre andar e voar com o Stand no controle remoto. */
    public static void sendStandFlight(boolean flying) {
        CHANNEL.sendToServer(new StandFlightPacket(flying));
    }

    public static void sendWallPass() {
        CHANNEL.sendToServer(new WallPassPacket());
    }

    /** O jogador está agachado, andando contra uma parede. */
    private static class WallPassPacket {}

    private static class StandFlightPacket {
        private final boolean flying;

        private StandFlightPacket(boolean flying) {
            this.flying = flying;
        }
    }
}
