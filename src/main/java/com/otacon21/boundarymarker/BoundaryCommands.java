package com.otacon21.boundarymarker;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /bm pen | erase <radius|all> | info   (alias: /boundarymarker) */
@EventBusSubscriber(modid = BoundaryMarker.MODID)
public class BoundaryCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("bm")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("pen").executes(c -> {
                    ServerPlayer player = c.getSource().getPlayerOrException();
                    player.getInventory().add(new ItemStack(BoundaryMarker.PENCIL.get()));
                    c.getSource().sendSuccess(() -> Component.translatable("message.boundary_marker.gave_pen"), false);
                    return 1;
                }))
                .then(Commands.literal("info").executes(c -> {
                    LineData d = LineData.get(c.getSource().getLevel());
                    c.getSource().sendSuccess(() -> Component.translatable("message.boundary_marker.info", d.points.size(), d.segs.size()), false);
                    return d.points.size();
                }))
                .then(Commands.literal("erase")
                        .then(Commands.literal("all").executes(c -> {
                            ServerLevel level = c.getSource().getLevel();
                            return done(c.getSource(), level, LineData.get(level).removeAll());
                        }))
                        .then(Commands.argument("radius", DoubleArgumentType.doubleArg(0.5)).executes(c -> {
                            ServerLevel level = c.getSource().getLevel();
                            double r = DoubleArgumentType.getDouble(c, "radius");
                            return done(c.getSource(), level, LineData.get(level).removeWithin(c.getSource().getPosition(), r));
                        })));
        LiteralCommandNode<CommandSourceStack> node = e.getDispatcher().register(root);
        e.getDispatcher().register(Commands.literal("boundarymarker").requires(s -> s.hasPermission(2)).redirect(node));
    }

    private static int done(CommandSourceStack src, ServerLevel level, int n) {
        LineSync.flush(level);
        src.sendSuccess(() -> Component.translatable(n > 0 ? "message.boundary_marker.erased" : "message.boundary_marker.nothing", n), true);
        return n;
    }
}
