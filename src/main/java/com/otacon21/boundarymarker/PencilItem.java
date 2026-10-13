package com.otacon21.boundarymarker;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Funciona como el polvo de redstone: clic en la cara superior de un bloque pone un punto, que se une solo con los
 * puntos vecinos (prefiere los rectos; sin ellos, diagonales; admite desniveles de 1 bloque). Un clic sobre un punto o línea ya existente (aunque flote) lo borra.
 */
public class PencilItem extends Item {
    public PencilItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!Config.PENCIL_PERMISSION.get().allows(player)) {
            msg(player, "no_permission");
            return InteractionResult.FAIL;
        }
        ServerLevel sl = (ServerLevel) level;
        LineData data = LineData.get(sl);
        BlockPos cell = ctx.getClickedPos().above();
        long key = cell.asLong();

        // Un clic sobre un punto o línea existente (apuntado con la mirada, aunque floten) lo borra.
        double blockDist = player.getEyePosition().distanceTo(ctx.getClickLocation());
        if (tryErase(player, sl, data, blockDist + 0.001)) return InteractionResult.CONSUME;

        if (ctx.getClickedFace() != Direction.UP) {
            msg(player, "cara");
            return InteractionResult.FAIL;
        }
        // Igual que el polvo de redstone: solo sobre una cara superior completa y con el espacio libre encima.
        BlockPos support = ctx.getClickedPos();
        double top = surfaceTop(level, support, cell);
        if (top < 0) {
            msg(player, "cara");
            return InteractionResult.FAIL;
        }
        if (data.points.containsKey(key)) return InteractionResult.CONSUME;

        data.addPoint(key, new Vec3(cell.getX() + 0.5, cell.getY() - 1 + top, cell.getZ() + 0.5));
        // Se une solo a los vecinos más directos: primero los rectos (con o sin desnivel); si no hay,
        // los diagonales del mismo nivel; y si tampoco, los diagonales con desnivel.
        java.util.List<Long> straight = new java.util.ArrayList<>();
        java.util.List<Long> diagonal = new java.util.ArrayList<>();
        java.util.List<Long> diagonalStep = new java.util.ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                for (int dy = -1; dy <= 1; dy++) {
                    long other = cell.offset(dx, dy, dz).asLong();
                    if (!data.points.containsKey(other)) continue;
                    if (dx == 0 || dz == 0) straight.add(other);
                    else if (dy == 0) diagonal.add(other);
                    else diagonalStep.add(other);
                }
            }
        }
        java.util.List<Long> chosen = !straight.isEmpty() ? straight : !diagonal.isEmpty() ? diagonal : diagonalStep;
        chosen.forEach(other -> data.addSeg(key, other));
        boolean linked = !chosen.isEmpty();
        msg(player, linked ? "linea" : "punto");
        LineSync.flush(sl);
        return InteractionResult.CONSUME;
    }

    /** Altura (0..1, dentro del bloque de soporte) donde va el punto, o -1 si la superficie no es válida. */
    private static double surfaceTop(Level level, BlockPos support, BlockPos cell) {
        BlockState state = level.getBlockState(support);
        if (Config.matches(Config.BLOCKED_SURFACES.get(), state)) return -1;
        if (!level.getBlockState(cell).getCollisionShape(level, cell).isEmpty()) return -1;
        if (state.isFaceSturdy(level, support, Direction.UP)) return 1.0;
        if (Config.matches(Config.EXTRA_SURFACES.get(), state)) {
            double h = state.getCollisionShape(level, support).max(Direction.Axis.Y);
            return h > 0 && h <= 1 ? h : -1;
        }
        return -1;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.pass(stack);
        if (!Config.PENCIL_PERMISSION.get().allows(player)) return InteractionResultHolder.pass(stack);
        ServerLevel sl = (ServerLevel) level;
        if (tryErase(player, sl, LineData.get(sl), player.blockInteractionRange())) {
            return InteractionResultHolder.sidedSuccess(stack, false);
        }
        return InteractionResultHolder.pass(stack);
    }

    private static boolean tryErase(Player player, ServerLevel sl, LineData data, double maxDist) {
        LinePick.Result hit = LinePick.pick(data, player.getEyePosition(), player.getViewVector(1.0F),
                Math.min(maxDist, player.blockInteractionRange()));
        if (hit == null) return false;
        if (hit.point() != null) {
            data.removePoint(hit.point());
            msg(player, "borrado");
        } else {
            data.removeSeg(hit.seg());
            msg(player, "linea_borrada");
        }
        LineSync.flush(sl);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.boundary_marker.pencil.tooltip1").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.boundary_marker.pencil.tooltip2").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.boundary_marker.pencil.tooltip3").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.boundary_marker.pencil.tooltip4").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static void msg(Player p, String key) {
        p.displayClientMessage(Component.translatable("message.boundary_marker." + key), true);
    }
}
