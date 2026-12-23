package com.filipegamer12br.rotp_wou.calamity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.filipegamer12br.rotp_wou.WonderOfYouAddon;
import com.filipegamer12br.rotp_wou.WouConfig;

import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

/** Os blocos com calamidade (Calamity Infuse) de todas as dimensões, salvos com o mundo. */
public class InfusedBlocks extends WorldSavedData {
    private static final String ID = WonderOfYouAddon.MOD_ID + "_infused_blocks";
    private static final double TOUCH_DISTANCE = 0.06D;
    private static final double MARK_DISTANCE = 32;
    private static final int BREAK_DELAY = 20;

    // Na ordem em que foram infundidos
    private final Map<GlobalPos, Infused> blocks = new LinkedHashMap<>();

    public InfusedBlocks() {
        super(ID);
    }

    public static InfusedBlocks get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(InfusedBlocks::new, ID);
    }

    /** Acima do limite, o bloco mais antigo do usuário volta ao normal. Retorna quantos ele tem agora. */
    public int infuse(ServerWorld world, BlockPos pos, UUID owner) {
        GlobalPos key = GlobalPos.of(world.dimension(), pos.immutable());
        blocks.remove(key);
        blocks.put(key, new Infused(owner, world.getGameTime() + WouConfig.INFUSE_MINUTES.get() * 60L * 20L));
        List<GlobalPos> owned = ownedBy(owner);
        int extra = Math.max(owned.size() - WouConfig.INFUSE_MAX_BLOCKS.get(), 0);
        owned.subList(0, extra).forEach(blocks::remove);
        setDirty();
        return owned.size() - extra;
    }

    /** Tira a calamidade do bloco. Retorna false se ele não tinha uma colocada por este usuário. */
    public boolean cleanse(World world, BlockPos pos, UUID owner) {
        GlobalPos key = GlobalPos.of(world.dimension(), pos.immutable());
        Infused infused = blocks.get(key);
        if (infused == null || !infused.owner.equals(owner)) {
            return false;
        }
        remove(key);
        return true;
    }

    /** Tira todas as calamidades do usuário, em todas as dimensões. Retorna os blocos que tinham uma. */
    public List<GlobalPos> cleanseAll(UUID owner) {
        List<GlobalPos> owned = ownedBy(owner);
        owned.forEach(this::remove);
        return owned;
    }

    public int count(UUID owner) {
        return ownedBy(owner).size();
    }

    private List<GlobalPos> ownedBy(UUID owner) {
        List<GlobalPos> owned = new ArrayList<>();
        blocks.forEach((pos, infused) -> {
            if (infused.owner.equals(owner)) {
                owned.add(pos);
            }
        });
        return owned;
    }

    public boolean isInfused(World world, BlockPos pos) {
        return blocks.containsKey(GlobalPos.of(world.dimension(), pos));
    }

    /** Procura quem está encostando nos blocos e mostra ao dono onde eles estão. */
    public void tick(MinecraftServer server) {
        if (blocks.isEmpty() || server.getTickCount() % 2 != 0) {
            return;
        }
        for (Map.Entry<GlobalPos, Infused> entry : new ArrayList<>(blocks.entrySet())) {
            Infused infused = entry.getValue();
            BlockPos pos = entry.getKey().pos();
            ServerWorld world = server.getLevel(entry.getKey().dimension());
            if (world == null || world.getGameTime() >= infused.expires) {
                remove(entry.getKey());
                continue;
            }
            if (!world.isLoaded(pos)) {
                continue;
            }
            BlockState state = world.getBlockState(pos);
            if (state.isAir(world, pos)) {
                remove(entry.getKey()); // destruído por uma explosão, movido por um pistão...
                continue;
            }
            ServerPlayerEntity owner = server.getPlayerList().getPlayer(infused.owner);
            if (owner != null && server.getTickCount() % 20 == 0 && owner.level == world
                    && owner.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) < MARK_DISTANCE * MARK_DISTANCE) {
                world.sendParticles(owner, ParticleTypes.SMOKE, false, pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D,
                        6, 0.4D, 0.4D, 0.4D, 0);
                world.sendParticles(owner, ParticleTypes.WITCH, false, pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D,
                        2, 0.4D, 0.4D, 0.4D, 0);
            }
            if (world.getGameTime() >= infused.ready) {
                for (LivingEntity entity : world.getEntitiesOfClass(LivingEntity.class, new AxisAlignedBB(pos).inflate(TOUCH_DISTANCE),
                        entity -> CalamityTargets.canBeAffected(infused.owner, owner, entity))) {
                    if (cause(world, pos, state, infused, owner, entity)) {
                        break;
                    }
                }
            }
        }
    }

    /** Alguém clicou no bloco. */
    public void onTouched(ServerWorld world, BlockPos pos, LivingEntity entity) {
        Infused infused = blocks.get(GlobalPos.of(world.dimension(), pos));
        if (infused != null && world.getGameTime() >= infused.ready) {
            cause(world, pos, world.getBlockState(pos), infused, world.getServer().getPlayerList().getPlayer(infused.owner), entity);
        }
    }

    /** Quebrar o bloco causa a calamidade mesmo durante a recarga e acaba com a infusão. */
    public void onBroken(ServerWorld world, BlockPos pos, @Nullable LivingEntity entity) {
        Infused infused = blocks.get(GlobalPos.of(world.dimension(), pos));
        if (infused == null) {
            return;
        }
        // Com o próprio clique que quebrou o bloco, a calamidade já aconteceu
        if (entity != null && world.getGameTime() - infused.lastCalamity > BREAK_DELAY) {
            cause(world, pos, world.getBlockState(pos), infused, world.getServer().getPlayerList().getPlayer(infused.owner), entity);
        }
        remove(GlobalPos.of(world.dimension(), pos));
    }

    private boolean cause(ServerWorld world, BlockPos pos, BlockState state, Infused infused,
            @Nullable LivingEntity owner, LivingEntity victim) {
        if (!CalamityTargets.canBeAffected(infused.owner, owner, victim)) {
            return false;
        }
        long now = world.getGameTime();
        infused.ready = now + WouConfig.INFUSE_RECHARGE.get();
        infused.lastCalamity = now;
        return BlockCalamity.cause(world, pos, state, infused.owner, owner, victim) != null;
    }

    private void remove(GlobalPos pos) {
        blocks.remove(pos);
        setDirty();
    }

    @Override
    public void load(CompoundNBT nbt) {
        blocks.clear();
        ListNBT list = nbt.getList("Blocks", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT block = list.getCompound(i);
            ResourceLocation dimension = ResourceLocation.tryParse(block.getString("Dimension"));
            if (dimension != null && block.hasUUID("Owner")) {
                blocks.put(GlobalPos.of(RegistryKey.create(Registry.DIMENSION_REGISTRY, dimension), BlockPos.of(block.getLong("Pos"))),
                        new Infused(block.getUUID("Owner"), block.getLong("Expires")));
            }
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT nbt) {
        ListNBT list = new ListNBT();
        blocks.forEach((pos, infused) -> {
            CompoundNBT block = new CompoundNBT();
            block.putString("Dimension", pos.dimension().location().toString());
            block.putLong("Pos", pos.pos().asLong());
            block.putUUID("Owner", infused.owner);
            block.putLong("Expires", infused.expires);
            list.add(block);
        });
        nbt.put("Blocks", list);
        return nbt;
    }

    private static class Infused {
        private final UUID owner;
        private final long expires;
        private long ready;
        private long lastCalamity = Long.MIN_VALUE / 2;

        private Infused(UUID owner, long expires) {
            this.owner = owner;
            this.expires = expires;
        }
    }
}
