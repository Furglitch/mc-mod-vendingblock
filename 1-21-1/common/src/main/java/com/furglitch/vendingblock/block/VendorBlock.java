package com.furglitch.vendingblock.block;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.furglitch.vendingblock.blockentity.VendorBE;
import com.furglitch.vendingblock.blockentity.transaction.VendorBETransaction;
import com.furglitch.vendingblock.menu.VendorMenu;
import com.mojang.serialization.MapCodec;

import dev.architectury.event.EventResult;
import dev.architectury.utils.value.IntValue;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VendorBlock extends BaseEntityBlock {

    @Override
    protected @NotNull MapCodec<VendorBlock> codec() { return simpleCodec(VendorBlock::new); }
    public static final BooleanProperty FACADE = BooleanProperty.create("facade");

    public VendorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACADE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACADE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.or(
            Block.box(1, 0, 1, 15, 15, 15),
            Block.box(0, 0, 0, 16, 2, 16)
        );
    }

    @Override
    public @NotNull RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof VendorBE vendorBE) {
                if (vendorBE.isOwner(player) || VendorMenu.isAdmin(player)) {
                    player.openMenu(vendorBE);
                } else {
                    VendorBETransaction.purchase(level, player, vendorBE);
                }
            }
        }
        return level.isClientSide() ? InteractionResult.PASS : InteractionResult.SUCCESS;
    }

    // Break protection
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof VendorBE vendorBE && !vendorBE.canBreak(player)) return 0;
        return super.getDestroyProgress(state, player, level, pos);
    }

    public static EventResult onBreak(Level level, BlockPos pos, BlockState state, ServerPlayer player, IntValue xp) {
        if (level.getBlockEntity(pos) instanceof VendorBE vendorBE && !vendorBE.canBreak(player)) {
            player.displayClientMessage(Component.translatable("msg.vendingblock.break"), true);
            return EventResult.interruptFalse();
        }
        return EventResult.pass();
    }

    // Drop stock (slots 0-8) on break. Price, product and facade are ghost items.
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide() && !state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof VendorBE vendorBE) {
            for (int i = 0; i < 9; i++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), vendorBE.getItem(i));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VendorBE(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof VendorBE vendorBE) {
            vendorBE.setOwner(player);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker( Level level, BlockState state, BlockEntityType<T> blockEntityType ) {
        return (BlockEntityTicker<T>) new VendorBE.Ticker<>();
    }

}
