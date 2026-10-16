package com.otacon21.blueboundary;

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

/** /bb pen | erase <radius|all> | info | view [on|off] | locate [list]   (aliases: /BB, /blueboundary) */
@EventBusSubscriber(modid = BlueBoundary.MODID)
public class BoundaryCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("bb")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("pen").executes(c -> {
                    ServerPlayer player = c.getSource().getPlayerOrException();
                    player.getInventory().add(new ItemStack(BlueBoundary.PENCIL.get()));
                    c.getSource().sendSuccess(() -> Component.translatable("message.blue_boundary.gave_pen"), false);
                    return 1;
                }))
                .then(Commands.literal("info").executes(c -> {
                    LineData d = LineData.get(c.getSource().getLevel());
                    c.getSource().sendSuccess(() -> Component.translatable("message.blue_boundary.info",
                            d.points.size(), d.segs.size(), d.lamps.size()), false);
                    return d.points.size();
                }))
                .then(view())
                .then(Commands.literal("locate")
                        .executes(c -> locate(c.getSource(), 1))
                        .then(Commands.literal("list").executes(c -> locate(c.getSource(), 10))))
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
        for (String alias : new String[] {"BB", "blueboundary"}) {
            e.getDispatcher().register(Commands.literal(alias).requires(s -> s.hasPermission(2)).redirect(node));
        }
    }

    /** Jugadores con la vista de líneas activada (solo en memoria; el cliente también la apaga al salir). */
    private static final java.util.Set<java.util.UUID> VIEWING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** /bb view [on|off|true|false]: sin argumento alterna. */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> view() {
        var node = Commands.literal("view").executes(c -> setView(c.getSource(), null));
        for (String on : new String[] {"on", "true"}) node.then(Commands.literal(on).executes(c -> setView(c.getSource(), true)));
        for (String off : new String[] {"off", "false"}) node.then(Commands.literal(off).executes(c -> setView(c.getSource(), false)));
        return node;
    }

    private static int setView(CommandSourceStack src, Boolean wanted) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        boolean enable = wanted != null ? wanted : !VIEWING.contains(player.getUUID());
        if (enable) VIEWING.add(player.getUUID());
        else VIEWING.remove(player.getUUID());
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new ViewPayload(enable));
        src.sendSuccess(() -> Component.translatable(enable ? "message.blue_boundary.view_on" : "message.blue_boundary.view_off"), false);
        return enable ? 1 : 0;
    }

    @SubscribeEvent
    public static void forget(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) {
        VIEWING.remove(e.getEntity().getUUID());
    }

    /** Como /locate: la lámpara más cercana con coordenadas clicables; "list" enseña las 10 más cercanas. */
    private static int locate(CommandSourceStack src, int limit) {
        LineData d = LineData.get(src.getLevel());
        java.util.List<LineData.LampInfo> lamps = d.nearestLamps(src.getPosition(), limit);
        if (lamps.isEmpty()) {
            src.sendFailure(Component.translatable("message.blue_boundary.no_lamps"));
            return 0;
        }
        if (limit == 1) {
            LineData.LampInfo l = lamps.get(0);
            src.sendSuccess(() -> Component.translatable("message.blue_boundary.locate", coords(l.pos()),
                    Math.round(l.distance()), Config.lampRadius(l.level())), false);
        } else {
            src.sendSuccess(() -> Component.translatable("message.blue_boundary.locate_list", lamps.size()), false);
            for (LineData.LampInfo l : lamps) {
                src.sendSuccess(() -> Component.translatable("message.blue_boundary.locate_entry", coords(l.pos()),
                        Math.round(l.distance()), Config.lampRadius(l.level())), false);
            }
        }
        return lamps.size();
    }

    /** [x, y, z] verde; al hacer clic escribe el /tp en el chat, igual que /locate. */
    private static Component coords(long pos) {
        net.minecraft.core.BlockPos p = net.minecraft.core.BlockPos.of(pos);
        return net.minecraft.network.chat.ComponentUtils.wrapInSquareBrackets(
                Component.translatable("chat.coordinates", p.getX(), p.getY(), p.getZ())).withStyle(style -> style
                        .withColor(net.minecraft.ChatFormatting.GREEN)
                        .withClickEvent(new net.minecraft.network.chat.ClickEvent(
                                net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND,
                                "/tp @s " + p.getX() + " " + p.getY() + " " + p.getZ()))
                        .withHoverEvent(new net.minecraft.network.chat.HoverEvent(
                                net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                                Component.translatable("chat.coordinates.tooltip"))));
    }

    private static int done(CommandSourceStack src, ServerLevel level, int n) {
        LineSync.flush(level);
        src.sendSuccess(() -> Component.translatable(n > 0 ? "message.blue_boundary.erased" : "message.blue_boundary.nothing", n), true);
        return n;
    }
}
