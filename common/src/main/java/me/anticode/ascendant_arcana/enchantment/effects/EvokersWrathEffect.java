package me.anticode.ascendant_arcana.enchantment.effects;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public record EvokersWrathEffect() implements EnchantmentEntityEffect {
    public static final MapCodec<EvokersWrathEffect> CODEC = MapCodec.unit(new EvokersWrathEffect());

    @Override
    public void apply(ServerLevel serverLevel, int level, EnchantedItemInUse enchantedItemInUse, Entity entity, Vec3 pos) {
        if (level >= 1) {
            List<BlockPos> blockPositions = new ArrayList<>();
            BlockPos source = BlockPos.containing(pos);
            blockPositions.add(source);
            if (level >= 2) {
                blockPositions.add(source.relative(Direction.NORTH));
                blockPositions.add(source.relative(Direction.EAST));
                blockPositions.add(source.relative(Direction.SOUTH));
                blockPositions.add(source.relative(Direction.WEST));
            }
            if (level >= 3) {
                blockPositions.add(source.relative(Direction.NORTH, 2));
                blockPositions.add(source.relative(Direction.EAST, 2));
                blockPositions.add(source.relative(Direction.SOUTH, 2));
                blockPositions.add(source.relative(Direction.WEST, 2));
                blockPositions.add(source.relative(Direction.NORTH).relative(Direction.EAST));
                blockPositions.add(source.relative(Direction.NORTH).relative(Direction.WEST));
                blockPositions.add(source.relative(Direction.SOUTH).relative(Direction.EAST));
                blockPositions.add(source.relative(Direction.SOUTH).relative(Direction.WEST));
            }
            for (BlockPos blockPos : blockPositions) {
                boolean bl = false;
                double d = 0.0D;

                do {
                    BlockPos blockPos2 = blockPos.below();
                    BlockState blockState = serverLevel.getBlockState(blockPos2);
                    if (blockState.isFaceSturdy(serverLevel, blockPos2, Direction.UP)) {
                        if (!serverLevel.isEmptyBlock(blockPos)) {
                            BlockState blockState2 = serverLevel.getBlockState(blockPos);
                            VoxelShape voxelShape = blockState2.getCollisionShape(serverLevel, blockPos);
                            if (!voxelShape.isEmpty()) {
                                d = voxelShape.max(Direction.Axis.Y);
                            }
                        }

                        bl = true;
                        break;
                    }

                    blockPos = blockPos.below();
                } while(blockPos.getY() >= serverLevel.getMinBuildHeight());

                if (bl) {
                    Vec3 Vec3 = blockPos.getCenter();
                    serverLevel.addFreshEntity(new EvokerFangs(serverLevel, Vec3.x(), blockPos.getY() + d, Vec3.z(), 0, 0, enchantedItemInUse.owner()));
                }
            }
        }
    }

    @Override
    public @NotNull MapCodec<? extends EnchantmentEntityEffect> codec() {
        return CODEC;
    }
}
