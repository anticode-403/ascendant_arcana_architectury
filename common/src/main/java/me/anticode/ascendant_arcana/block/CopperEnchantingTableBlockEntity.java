package me.anticode.ascendant_arcana.block;


import me.anticode.ascendant_arcana.init.AArcanaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class CopperEnchantingTableBlockEntity extends EnchantingTableBlockEntity {

    public CopperEnchantingTableBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public @NotNull BlockEntityType<?> getType() {
        return AArcanaBlocks.COPPER_ENCHANTING_TABLE_BLOCK_ENTITY.get();
    }

    @Override
    public boolean isValidBlockState(BlockState blockState) {
        // This is almost certainly going to cause issues in the future but for some reason
        // on Fabric using the normal isValidBlockState question was causing crashes.
        // So for now this is necessary.
        return true;
    }
}
