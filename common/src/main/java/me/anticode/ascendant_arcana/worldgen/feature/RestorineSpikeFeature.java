package me.anticode.ascendant_arcana.worldgen.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

import java.util.ArrayList;
import java.util.List;

public class RestorineSpikeFeature extends Feature<RestorineSpikeConfiguration> {
    public RestorineSpikeFeature() {
        super(RestorineSpikeConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<RestorineSpikeConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        RestorineSpikeConfiguration config = context.config();

        BlockPos origin = context.origin();

        if (!level.isEmptyBlock(origin)) {
            return false;
        }

        BlockPos.MutableBlockPos cursor = origin.mutable();

        BlockPos ceiling = null;

        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX(), origin.getZ());

        for (int y = origin.getY() + 1; y < surfaceY; y++) {
            cursor.setY(y);

            BlockState state = level.getBlockState(cursor);

            if (state.isAir()) {
                continue;
            }

            if (state.is(config.validTerrain())) {
                boolean valid = true;

                for (int i = 1; i < config.ceilingThickness(); i++) {
                    BlockPos above = cursor.above(i);

                    if (level.isOutsideBuildHeight(above) || !level.getBlockState(above).is(config.validTerrain())) {
                        valid = false;
                        break;
                    }
                }

                if (valid) {
                    ceiling = cursor.below().immutable();
                }
            }

            break;
        }

        if (ceiling == null) {
            boolean ravine = false;

            for (Direction axis : List.of(Direction.NORTH, Direction.EAST)) {
                int walls = 0;

                for (Direction direction : List.of(axis, axis.getOpposite())) {
                    cursor.set(origin).move(Direction.UP, config.ravineWallHeight());

                    if (level.isOutsideBuildHeight(cursor)) {
                        continue;
                    }

                    for (int i = 0; i < config.ravineSearchRadius(); i++) {
                        cursor.move(direction);

                        if (level.getBlockState(cursor).is(config.validTerrain()) && level.getBlockState(cursor.below(config.ravineWallHeight() / 2)).is(config.validTerrain())) {
                            walls++;
                            break;
                        }
                    }
                }

                if (walls == 2) {
                    ravine = true;
                    break;
                }
            }

            if (!ravine) {
                return false;
            }
        }

        Direction growth = Direction.UP;

        if (ceiling != null && random.nextFloat() < config.ceilingChance()) {
            origin = ceiling;
            growth = Direction.DOWN;
        }

        if (origin.getY() < config.minimumY()) {
            return false;
        }

        List<BlockPos> positions = generateShape(level, origin, growth, random, config);

        if (positions.isEmpty()) {
            return false;
        }

        for (BlockPos pos : positions) {
            setBlock(level, pos, config.stone().getState(random, pos));
        }

        generateRestorine(level, positions, random, config);

        return true;
    }

    private List<BlockPos> generateShape(WorldGenLevel level, BlockPos origin, Direction growth, RandomSource random, RestorineSpikeConfiguration config) {
        List<BlockPos> positions = new ArrayList<>();

        int width = config.width().sample(random);
        int height = config.height().sample(random);
        int baseHeight = config.baseHeight().sample(random);

        int radius = width / 2;

        Direction support = growth.getOpposite();
        Direction bias = Direction.Plane.HORIZONTAL.getRandomDirection(random);

        Direction extensionDirection = Direction.Plane.HORIZONTAL.getRandomDirection(random);

        int extensionHeight = Math.min(random.nextIntBetweenInclusive(1, 2), height - 1);

        double offsetX = width % 2 == 0 ? (random.nextBoolean() ? 0.5 : -0.5) : 0.0;

        double offsetZ = width % 2 == 0 ? (random.nextBoolean() ? 0.5 : -0.5) : 0.0;

        int minX = -radius + (offsetX > 0 ? 1 : 0);
        int maxX = radius - (offsetX < 0 ? 1 : 0);

        int minZ = -radius + (offsetZ > 0 ? 1 : 0);
        int maxZ = radius - (offsetZ < 0 ? 1 : 0);

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                double dx = x - offsetX;
                double dz = z - offsetZ;

                double distance = Math.sqrt(dx * dx + dz * dz);

                double directionalBias = (x * bias.getStepX() + z * bias.getStepZ()) * config.irregularity() * 0.25;

                double noise = (random.nextDouble() - 0.5) * config.irregularity();

                double effectiveRadius = width / 2.0 + directionalBias + noise;

                boolean center = x == 0 && z == 0;

                if (!center && distance > effectiveRadius && Math.abs(x) + Math.abs(z) > 1) {
                    continue;
                }

                BlockPos base = origin.offset(x, 0, z);

                BlockPos anchor = base.relative(support);

                int depth = 0;

                while (depth < config.foundationDepth() && !level.isOutsideBuildHeight(anchor) && level.isEmptyBlock(anchor)) {
                    if (anchor.getY() < config.minimumY()) {
                        return List.of();
                    }

                    positions.add(anchor);

                    anchor = anchor.relative(support);
                    depth++;
                }

                if (level.isOutsideBuildHeight(anchor)) {
                    return List.of();
                }

                BlockState terrain = level.getBlockState(anchor);

                if (!terrain.is(config.validTerrain()) || !terrain.isFaceSturdy(level, anchor, growth)) {
                    return List.of();
                }

                boolean extension = x == extensionDirection.getStepX() && z == extensionDirection.getStepZ();

                int columnHeight;

                if (center) {
                    columnHeight = baseHeight + height;

                } else if (extension) {
                    columnHeight = baseHeight + extensionHeight;
                } else {
                    double normalizedDistance = distance / (width / 2.0);
                    double taper = Math.max(0.0, 1.0 - normalizedDistance);
                    double variation = (random.nextDouble() - 0.5) * config.irregularity();
                    columnHeight = Mth.clamp((int) Math.round(1 + taper * (baseHeight - 1) + variation), 1, baseHeight);
                }

                for (int i = 0; i < columnHeight; i++) {
                    BlockPos pos = base.relative(growth, i);

                    if (level.isOutsideBuildHeight(pos) || pos.getY() < config.minimumY()) {
                        return List.of();
                    }

                    BlockState state = level.getBlockState(pos);

                    if ((!state.isAir() && !state.canBeReplaced()) || !state.getFluidState().isEmpty() || state.hasBlockEntity()) {
                        return List.of();
                    }

                    positions.add(pos);
                }
            }
        }

        return positions;
    }

    private void generateRestorine(WorldGenLevel level, List<BlockPos> positions, RandomSource random, RestorineSpikeConfiguration config) {
        List<BlockPos> candidates = new ArrayList<>(positions);

        int remaining = config.buddingCount().sample(random);

        while (remaining > 0 && !candidates.isEmpty()) {
            BlockPos pos = candidates.remove(random.nextInt(candidates.size()));
            List<Direction> faces = new ArrayList<>();
            for (Direction direction : Direction.values()) {
                BlockPos adjacent = pos.relative(direction);

                if (!level.isOutsideBuildHeight(adjacent) && adjacent.getY() >= config.minimumY() && level.isEmptyBlock(adjacent)) {
                    faces.add(direction);
                }
            }

            if (faces.isEmpty()) {
                continue;
            }

            BlockState original = level.getBlockState(pos);
            setBlock(level, pos, config.budding().getState(random, pos));
            boolean placed = false;

            while (!faces.isEmpty()) {
                Direction direction = faces.remove(random.nextInt(faces.size()));
                BlockPos budPos = pos.relative(direction);
                BlockState bud = config.buds().getState(random, budPos);

                if (bud.hasProperty(BlockStateProperties.FACING)) {
                    bud = bud.setValue(BlockStateProperties.FACING, direction);
                }

                if (!bud.canSurvive(level, budPos)) {
                    continue;
                }

                setBlock(level, budPos, bud);
                placed = true;

                if (random.nextFloat() >= config.additionalBudChance()) {
                    break;
                }
            }

            if (placed) {
                remaining--;
            } else {
                setBlock(level, pos, original);
            }
        }
    }
}
