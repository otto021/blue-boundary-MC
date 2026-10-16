package com.otacon21.blueboundary;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Lámpara de límites: un farol (misma forma y texturas) que no da luz y que revela las líneas a su alrededor.
 * El clic derecho cambia entre tres radios. Cada lámpara se anota en los datos de la dimensión para sincronizarla
 * con los clientes y poder localizarla con /bb locate.
 */
public class LampBlock extends LanternBlock {
    /** 0 = pequeño, 1 = mediano, 2 = grande (el radio en bloques sale de la configuración). */
    public static final IntegerProperty RADIUS = IntegerProperty.create("radius", 0, 2);

    public LampBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(RADIUS, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RADIUS);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(RADIUS, Config.LAMP_DEFAULT_SIZE.get().ordinal());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!Config.PENCIL_PERMISSION.get().allows(player)) {
            player.displayClientMessage(Component.translatable("message.blue_boundary.no_permission"), true);
            return InteractionResult.CONSUME;
        }
        int next = (state.getValue(RADIUS) + 1) % 3;
        level.setBlock(pos, state.setValue(RADIUS, next), Block.UPDATE_ALL);
        player.displayClientMessage(Component.translatable("message.blue_boundary.lamp_radius", Config.lampRadius(next)), true);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel sl) {
            LineData.get(sl).setLamp(pos.asLong(), state.getValue(RADIUS));
            LineSync.flush(sl);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel sl) {
            LineData.get(sl).removeLamp(pos.asLong());
            LineSync.flush(sl);
        }
    }
}
