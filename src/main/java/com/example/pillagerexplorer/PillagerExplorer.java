package com.example.pillagerexplorer;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Heightmap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.Illager;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;

import java.util.List;

public class PillagerExplorer implements ModInitializer {
    private static final float CAMP_CHANCE = 0.07F;
    private static final float VILLAGE_CAMP_CHANCE = 0.18F;
    private static final float VINDICATOR_SPECIAL_WEAPON_CHANCE = 0.25F;

    @Override
    public void onInitialize() {
        // Only newly generated chunks are considered, so camps do not appear
        // merely because an already-explored chunk is loaded again.
        ServerChunkEvents.CHUNK_GENERATE.register(PillagerExplorer::tryGenerateCamp);
        ServerEntityEvents.ENTITY_LOAD.register(PillagerExplorer::onEntityLoad);
    }

    private static void tryGenerateCamp(ServerLevel world, LevelChunk chunk) {
        if (world.dimension() != ServerLevel.OVERWORLD) return;

        ChunkPos chunkPos = chunk.getPos();
        long seed = world.getSeed()
                ^ (long) chunkPos.x * 341873128712L
                ^ (long) chunkPos.z * 132897987541L;
        RandomSource random = RandomSource.create(seed);

        float campChance = isNearVillage(world, chunkPos)
                ? VILLAGE_CAMP_CHANCE
                : CAMP_CHANCE;
        if (random.nextFloat() >= campChance) return;

        int x = chunkPos.getMinBlockX() + 8;
        int z = chunkPos.getMinBlockZ() + 8;
        int surfaceY = world.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        BlockPos ground = new BlockPos(x, surfaceY - 1, z);

        // Avoid water, leaves, and steep/unsuitable spots.
        BlockState groundState = world.getBlockState(ground);
        if (!groundState.isSolid() || !world.getFluidState(ground.above()).isEmpty()) return;

        buildCamp(world, ground.above(), random);
    }


    // A chunk is treated as near a village when the game reports village POIs
    // in the surrounding area. Sampling a 9x9 grid keeps the check bounded.
    private static boolean isNearVillage(ServerLevel world, ChunkPos chunkPos) {
        int centerX = chunkPos.getMinBlockX() + 8;
        int centerZ = chunkPos.getMinBlockZ() + 8;
        for (int dx = -64; dx <= 64; dx += 16) {
            for (int dz = -64; dz <= 64; dz += 16) {
                int x = centerX + dx;
                int z = centerZ + dz;
                int y = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                if (world.isVillage(new BlockPos(x, y, z))) return true;
            }
        }
        return false;
    }

    private static void onEntityLoad(Entity entity, ServerLevel world) {
        if (entity instanceof Zombie zombie) {
            // Zombies will actively select Illagers as targets.
            zombie.targetSelector.addGoal(3,
                    new NearestAttackableTargetGoal<>(zombie, Illager.class, true));
        }

        if (entity instanceof Vindicator vindicator
                && vindicator.getMainHandItem().isEmpty()
                && world.getRandom().nextFloat() < VINDICATOR_SPECIAL_WEAPON_CHANCE) {
            ItemStack weapon = world.getRandom().nextBoolean()
                    ? new ItemStack(Items.IRON_SWORD)
                    : new ItemStack(Items.DIAMOND_AXE);
            vindicator.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, weapon);
            vindicator.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.085F);
        }
    }

    private static void buildCamp(ServerLevel world, BlockPos origin, RandomSource random) {
        int x = origin.getX();
        int y = origin.getY();
        int z = origin.getZ();

        // Small 5x5 dark-oak platform.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                world.setBlock(new BlockPos(x + dx, y, z + dz),
                        Blocks.DARK_OAK_PLANKS.defaultBlockState(), 3);
            }
        }

        // Four corner supports and a simple canopy.
        for (int dx : new int[]{-2, 2}) {
            for (int dz : new int[]{-2, 2}) {
                for (int dy = 1; dy <= 2; dy++) {
                    world.setBlock(new BlockPos(x + dx, y + dy, z + dz),
                            Blocks.DARK_OAK_LOG.defaultBlockState(), 3);
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                world.setBlock(new BlockPos(x + dx, y + 3, z + dz),
                        Blocks.DARK_OAK_PLANKS.defaultBlockState(), 3);
            }
        }

        // Decorative camp details.
        world.setBlock(new BlockPos(x, y + 1, z - 2),
                Blocks.BARREL.defaultBlockState(), 3);
        world.setBlock(new BlockPos(x + 1, y + 1, z + 1),
                Blocks.LANTERN.defaultBlockState(), 3);

        BlockPos chestPos = new BlockPos(x, y + 1, z + 1);
        world.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 3);
        BlockEntity blockEntity = world.getBlockEntity(chestPos);
        if (blockEntity instanceof ChestBlockEntity chest) {
            fillChest(chest, random);
            chest.setChanged();
        }
    }

    private record LootEntry(Item item, float chance, int min, int max) {}

    private static final List<LootEntry> LOOT = List.of(
            new LootEntry(Items.CARROT, 0.75F, 1, 5),
            new LootEntry(Items.APPLE, 0.65F, 1, 4),
            new LootEntry(Items.BREAD, 0.60F, 1, 3),
            new LootEntry(Items.DARK_OAK_PLANKS, 0.70F, 4, 16),
            new LootEntry(Items.COOKED_BEEF, 0.45F, 1, 4),
            new LootEntry(Items.PUMPKIN, 0.30F, 1, 3),
            new LootEntry(Items.STRING, 0.25F, 1, 5),
            new LootEntry(Items.TORCH, 0.50F, 2, 8),
            new LootEntry(Items.LEATHER, 0.20F, 1, 3)
    );

    private static void fillChest(ChestBlockEntity chest, RandomSource random) {
        for (LootEntry entry : LOOT) {
            if (random.nextFloat() >= entry.chance()) continue;

            int count = entry.min() + random.nextInt(entry.max() - entry.min() + 1);
            int slot = random.nextInt(chest.getContainerSize());

            // Find an empty slot so separate loot rolls do not overwrite each other.
            int attempts = 0;
            while (!chest.getItem(slot).isEmpty() && attempts < chest.getContainerSize()) {
                slot = (slot + 1) % chest.getContainerSize();
                attempts++;
            }
            if (attempts < chest.getContainerSize()) {
                chest.setItem(slot, new ItemStack(entry.item(), count));
            }
        }
    }
}
