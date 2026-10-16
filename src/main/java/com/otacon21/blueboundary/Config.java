package com.otacon21.blueboundary;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue HEIGHT_ABOVE = BUILDER
            .comment("How many blocks ABOVE the line's floor it keeps blocking (a villager jumps ~1).",
                    "Higher than this, the villager passes freely (e.g. an upper floor).")
            .defineInRange("heightAbove", 2.5, 0.0, 64.0);

    public static final ModConfigSpec.DoubleValue DEPTH_BELOW = BUILDER
            .comment("How many blocks BELOW the line's floor it keeps blocking.",
                    "Deeper than this, the villager passes freely underneath (e.g. a basement).")
            .defineInRange("depthBelow", 1.5, 0.0, 64.0);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> EXTRA_SURFACES = BUILDER
            .comment("Whitelist: blocks (or #tags) where lines can be placed even though their top is not a full face.",
                    "The point is placed at the block's real top height (dirt_path and farmland are 1/16 lower).",
                    "Full blocks always work unless they are in 'blockedSurfaces'. Example entries: \"minecraft:dirt_path\", \"#minecraft:slabs\".")
            .defineListAllowEmpty("extraSurfaces", List.of("minecraft:dirt_path", "minecraft:farmland"), () -> "minecraft:stone", Config::validId);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> BLOCKED_SURFACES = BUILDER
            .comment("Blacklist: blocks (or #tags) where lines can NEVER be placed, even full blocks.")
            .defineListAllowEmpty("blockedSurfaces", List.of(), () -> "minecraft:glass", Config::validId);

    private static boolean validId(Object o) {
        return o instanceof String s && ResourceLocation.tryParse(s.startsWith("#") ? s.substring(1) : s) != null;
    }

    public static boolean matches(List<? extends String> entries, BlockState state) {
        for (String e : entries) {
            if (e.startsWith("#")) {
                ResourceLocation id = ResourceLocation.tryParse(e.substring(1));
                if (id != null && state.is(TagKey.create(Registries.BLOCK, id))) return true;
            } else {
                ResourceLocation id = ResourceLocation.tryParse(e);
                if (id != null && BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(id)) return true;
            }
        }
        return false;
    }

    public static final ModConfigSpec.EnumValue<UsePermission> PENCIL_PERMISSION = BUILDER
            .comment("Who may place and erase points with the pencil.",
                    "EVERYONE: any player holding it. CREATIVE_OR_OP: players in creative mode or with operator level 2 (default).",
                    "OP: only operators (level 2).")
            .defineEnum("pencilPermission", UsePermission.CREATIVE_OR_OP);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> AFFECTED_ENTITIES = BUILDER
            .comment("Whitelist: extra entities (ids or #tags) that are also stopped by the lines. Villagers and wandering traders are always affected",
                    "unless they appear in 'unaffectedEntities'. Example entries: \"minecraft:iron_golem\", \"#minecraft:raiders\".")
            .defineListAllowEmpty("affectedEntities", List.of(), () -> "minecraft:iron_golem", Config::validId);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> UNAFFECTED_ENTITIES = BUILDER
            .comment("Blacklist: entities (ids or #tags) that ignore the lines, even villagers. Example: \"minecraft:wandering_trader\".")
            .defineListAllowEmpty("unaffectedEntities", List.of(), () -> "minecraft:wandering_trader", Config::validId);

    public static final ModConfigSpec.IntValue LAMP_RADIUS_SMALL = BUILDER
            .comment("Boundary Lamp: radius (in blocks) of the SMALL setting.")
            .defineInRange("lampRadiusSmall", 8, 1, 128);

    public static final ModConfigSpec.IntValue LAMP_RADIUS_MEDIUM = BUILDER
            .comment("Boundary Lamp: radius (in blocks) of the MEDIUM setting.")
            .defineInRange("lampRadiusMedium", 16, 1, 128);

    public static final ModConfigSpec.IntValue LAMP_RADIUS_LARGE = BUILDER
            .comment("Boundary Lamp: radius (in blocks) of the LARGE setting.")
            .defineInRange("lampRadiusLarge", 32, 1, 128);

    public static final ModConfigSpec.EnumValue<LampSize> LAMP_DEFAULT_SIZE = BUILDER
            .comment("Boundary Lamp: setting a newly placed lamp starts with. Right-clicking a placed lamp cycles SMALL, MEDIUM and LARGE.")
            .defineEnum("lampDefaultSize", LampSize.MEDIUM);

    public enum LampSize {
        SMALL, MEDIUM, LARGE
    }

    /** Radio en bloques de un nivel de lámpara (0 = pequeño, 1 = mediano, 2 = grande). */
    public static int lampRadius(int level) {
        return switch (level) {
            case 0 -> LAMP_RADIUS_SMALL.get();
            case 2 -> LAMP_RADIUS_LARGE.get();
            default -> LAMP_RADIUS_MEDIUM.get();
        };
    }

    public enum UsePermission {
        EVERYONE, CREATIVE_OR_OP, OP;

        public boolean allows(Player player) {
            return switch (this) {
                case EVERYONE -> true;
                case CREATIVE_OR_OP -> player.isCreative() || player.hasPermissions(2);
                case OP -> player.hasPermissions(2);
            };
        }
    }

    private static final Map<EntityType<?>, Integer> LISTED = new ConcurrentHashMap<>();

    /** ¿Debe frenarlo una línea? Aldeanos por defecto; el resto según las listas. */
    public static boolean affects(Mob mob) {
        int listed = LISTED.computeIfAbsent(mob.getType(), t -> matchesType(UNAFFECTED_ENTITIES.get(), t) ? 1
                : matchesType(AFFECTED_ENTITIES.get(), t) ? 2 : 0);
        return listed != 1 && (listed == 2 || mob instanceof AbstractVillager);
    }

    private static boolean matchesType(List<? extends String> entries, EntityType<?> type) {
        for (String e : entries) {
            boolean tag = e.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(tag ? e.substring(1) : e);
            if (id == null) continue;
            if (tag ? type.is(TagKey.create(Registries.ENTITY_TYPE, id)) : BuiltInRegistries.ENTITY_TYPE.getKey(type).equals(id)) return true;
        }
        return false;
    }

    public static void onConfigChanged(ModConfigEvent event) {
        LISTED.clear();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();
}
