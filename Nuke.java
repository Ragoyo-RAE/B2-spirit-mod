package com.b2;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Crater and damage, spread over many ticks so the game does not freeze. */
final class Nuke {
    private static final int CRATER = 30, DEPTH = 12, SCORCH = 60;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final class Job {
        ServerLevel level;
        BlockPos centre;
        ArrayDeque<int[]> columns;
    }

    private static final List<Job> JOBS = new ArrayList<>();

    static void clear() { JOBS.clear(); }

    static void detonate(ServerLevel level, Vec3 at) {
        Job job = new Job();
        job.level = level;
        job.centre = BlockPos.containing(at);
        List<int[]> cols = new ArrayList<>();
        for (int x = -SCORCH; x <= SCORCH; x++) {
            for (int z = -SCORCH; z <= SCORCH; z++) {
                if (x * x + z * z <= SCORCH * SCORCH) cols.add(new int[]{x, z});
            }
        }
        cols.sort(Comparator.comparingInt(c -> c[0] * c[0] + c[1] * c[1]));   // spreads outwards
        job.columns = new ArrayDeque<>(cols);
        JOBS.add(job);

        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.WEATHER, 20f, 0.5f);
        for (ServerPlayer p : level.players()) ServerPlayNetworking.send(p, new Net.Blast(at.x, at.y, at.z));

        AABB box = new AABB(job.centre).inflate(SCORCH);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            double d = e.position().distanceTo(at);
            if (d > SCORCH) continue;
            float force = (float) (1 - d / SCORCH);
            e.hurt(level.damageSources().explosion(null, null), 80 * force);
            Vec3 push = e.position().subtract(at).normalize().scale(3 * force);
            e.setDeltaMovement(e.getDeltaMovement().add(push.x, 0.8 * force, push.z));
            e.hurtMarked = true;
        }
    }

    static void tick(ServerLevel level) {
        JOBS.removeIf(job -> {
            if (job.level != level) return false;
            for (int i = 0; i < 250 && !job.columns.isEmpty(); i++) column(job, job.columns.poll());
            return job.columns.isEmpty();
        });
    }

    private static void column(Job job, int[] c) {
        ServerLevel level = job.level;
        int x = job.centre.getX() + c[0], z = job.centre.getZ() + c[1];
        if (!level.hasChunk(x >> 4, z >> 4)) return;
        double r = Math.sqrt(c[0] * c[0] + c[1] * c[1]);
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        if (r <= CRATER) {
            int bottom = job.centre.getY() - (int) (DEPTH * (1 - (r / CRATER) * (r / CRATER)));
            for (int y = top; y >= bottom; y--) {
                pos.set(x, y, z);
                BlockState s = level.getBlockState(pos);
                if (!s.isAir() && s.getDestroySpeed(level, pos) >= 0) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
                }
            }
            pos.set(x, bottom - 1, z);
            BlockState floor = level.getBlockState(pos);
            if (!floor.isAir() && floor.getDestroySpeed(level, pos) >= 0) {
                level.setBlock(pos, (level.random.nextInt(12) == 0 ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE)
                        .defaultBlockState(), FLAGS);
            }
        } else {
            for (int y = top; y >= top - 24; y--) {
                pos.set(x, y, z);
                BlockState s = level.getBlockState(pos);
                if (s.is(Blocks.GRASS_BLOCK)) {
                    level.setBlock(pos, Blocks.COARSE_DIRT.defaultBlockState(), FLAGS);
                } else if (s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS)
                        || s.is(BlockTags.WOODEN_STAIRS) || s.is(BlockTags.WOODEN_SLABS)
                        || (!s.isAir() && s.canBeReplaced() && s.getFluidState().isEmpty())) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
                }
            }
        }
    }
}
