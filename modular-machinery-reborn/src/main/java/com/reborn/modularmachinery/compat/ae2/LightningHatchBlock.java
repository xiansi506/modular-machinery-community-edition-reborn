package com.reborn.modularmachinery.compat.ae2;

import com.reborn.modularmachinery.energy.LightningTier;
import com.reborn.modularmachinery.item.PropertyBlockItem;
import com.reborn.modularmachinery.recipe.IOType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

final class LightningHatchBlock extends BaseEntityBlock {
    static final EnumProperty<LightningTier> TIER = EnumProperty.create("tier", LightningTier.class);
    private final IOType direction;

    LightningHatchBlock(IOType direction, Properties properties) {
        super(properties);
        this.direction = direction;
        registerDefaultState(defaultBlockState().setValue(TIER, LightningTier.HIGH_VOLTAGE));
    }

    IOType direction() {
        return direction;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIER);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MeLightningHatchBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, LightningHatches.ENTITY.get(),
                (world, pos, current, hatch) -> hatch.serverTick());
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return PropertyBlockItem.stackForState(state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (!player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MeLightningHatchBlockEntity hatch) {
            if (player.isShiftKeyDown()) hatch.advanceTarget();
            player.displayClientMessage(hatch.status(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
