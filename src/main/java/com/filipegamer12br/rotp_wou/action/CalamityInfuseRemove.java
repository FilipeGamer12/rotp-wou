package com.filipegamer12br.rotp_wou.action;

import java.util.List;

import com.filipegamer12br.rotp_wou.WouConfig;
import com.filipegamer12br.rotp_wou.calamity.CalamityTargets;
import com.filipegamer12br.rotp_wou.calamity.InfusedBlocks;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.github.standobyte.jojo.action.stand.StandEntityAction;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.server.ServerWorld;

/**
 * Variação com shift do Calamity Infuse: tira a calamidade que o usuário colocou no bloco.
 * Apontando para o nada, tira de todos os blocos dele.
 */
public class CalamityInfuseRemove extends InstantCalamity {
    private static final double FAR_RANGE = 64;

    public CalamityInfuseRemove(StandEntityAction.Builder builder) {
        super(builder);
    }

    @Override
    protected boolean perform(ServerWorld world, WonderOfYouEntity stand, LivingEntity user) {
        InfusedBlocks blocks = InfusedBlocks.get(world.getServer());
        LivingEntity aiming = stand.isManuallyControlled() ? stand : user;
        // De longe só valem os blocos infundidos: mirar em um deles não pode remover todos por engano
        RayTraceResult aim = CalamityTargets.aim(stand, user, FAR_RANGE);
        boolean near = aim != null && aim.getType() != RayTraceResult.Type.MISS
                && aim.getLocation().distanceTo(aiming.getEyePosition(1.0F)) <= CalamityInfuse.RANGE;
        if (aim instanceof BlockRayTraceResult && aim.getType() == RayTraceResult.Type.BLOCK) {
            BlockPos pos = ((BlockRayTraceResult) aim).getBlockPos();
            if (blocks.cleanse(world, pos, user.getUUID())) {
                showCleansed(world, pos);
                tell(user, new TranslationTextComponent("rotp_wou.infuse.count",
                        blocks.count(user.getUUID()), WouConfig.INFUSE_MAX_BLOCKS.get()));
                return true;
            }
        }
        if (near) {
            tell(user, new TranslationTextComponent("rotp_wou.infuse.not_infused"));
            return false;
        }

        List<GlobalPos> cleansed = blocks.cleanseAll(user.getUUID());
        for (GlobalPos pos : cleansed) {
            if (pos.dimension() == world.dimension()) {
                showCleansed(world, pos.pos());
            }
        }
        tell(user, cleansed.isEmpty() ? new TranslationTextComponent("rotp_wou.infuse.none")
                : new TranslationTextComponent("rotp_wou.infuse.all_removed", cleansed.size()));
        return !cleansed.isEmpty();
    }

    private static void showCleansed(ServerWorld world, BlockPos pos) {
        world.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 15, 0.4D, 0.4D, 0.4D, 0.01D);
        world.playSound(null, pos, SoundEvents.SOUL_ESCAPE, SoundCategory.PLAYERS, 1.5F, 1.4F);
    }

    private static void tell(LivingEntity user, ITextComponent message) {
        if (user instanceof PlayerEntity) {
            ((PlayerEntity) user).displayClientMessage(message, true);
        }
    }
}
