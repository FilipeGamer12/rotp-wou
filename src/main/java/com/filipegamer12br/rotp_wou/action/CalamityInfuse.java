package com.filipegamer12br.rotp_wou.action;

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
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.server.ServerWorld;

/** Coloca calamidade em um bloco: quem encostar nele ou quebrá-lo sofre um acidente. */
public class CalamityInfuse extends InstantCalamity {
    static final double RANGE = 8;

    public CalamityInfuse(StandEntityAction.Builder builder) {
        super(builder);
    }

    @Override
    protected boolean perform(ServerWorld world, WonderOfYouEntity stand, LivingEntity user) {
        RayTraceResult aim = CalamityTargets.aim(stand, user, RANGE);
        if (!(aim instanceof BlockRayTraceResult) || aim.getType() != RayTraceResult.Type.BLOCK) {
            return false;
        }
        BlockPos pos = ((BlockRayTraceResult) aim).getBlockPos();
        if (world.isEmptyBlock(pos)) {
            return false;
        }
        int count = InfusedBlocks.get(world.getServer()).infuse(world, pos, user.getUUID());
        world.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 30, 0.4D, 0.4D, 0.4D, 0);
        world.playSound(null, pos, SoundEvents.SOUL_ESCAPE, SoundCategory.PLAYERS, 1.5F, 0.6F);
        if (user instanceof PlayerEntity) {
            ((PlayerEntity) user).displayClientMessage(new TranslationTextComponent("rotp_wou.infuse.count",
                    count, WouConfig.INFUSE_MAX_BLOCKS.get()), true);
        }
        return true;
    }
}
