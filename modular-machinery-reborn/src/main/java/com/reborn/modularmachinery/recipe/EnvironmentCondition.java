package com.reborn.modularmachinery.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.reborn.modularmachinery.util.JsonNumbers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** A recipe's immutable, serializable condition. World values are read at the sensor on every check. */
public final class EnvironmentCondition {
    public enum Kind {
        ALTITUDE, TIME, BIOME, DIMENSION, WEATHER, MOONPHASE;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        String tooltipKey() {
            return "jei.modular_machinery_reborn.environment." + id();
        }
    }

    private static final int DAY_LENGTH = 24_000;
    private static final int MAX_TOOLTIP_VALUES = 10;

    private final Kind kind;
    private final String wireJson;
    private final BiPredicate<Level, BlockPos> predicate;
    private final List<Component> tooltip;

    private EnvironmentCondition(Kind kind, JsonObject fields, BiPredicate<Level, BlockPos> predicate,
                                 List<Component> tooltip, Object where) {
        this.kind = kind;
        fields.addProperty("subType", kind.id());
        this.wireJson = fields.toString();
        MachineRequirementParser.validateText(wireJson, "environment condition", where);
        this.predicate = predicate;
        this.tooltip = List.copyOf(tooltip);
    }

    public Kind kind() {
        return kind;
    }

    String wireJson() {
        return wireJson;
    }

    public List<Component> tooltip() {
        return tooltip;
    }

    boolean matches(Level level, BlockPos pos) {
        return predicate.test(level, pos);
    }

    static EnvironmentCondition read(JsonObject json, Object where) {
        Kind kind = enumValue(Kind.class, json.get("subType"), "subType");
        return switch (kind) {
            case ALTITUDE, TIME -> range(kind, json, where);
            case BIOME -> biomes(json, where);
            case DIMENSION -> dimensions(json, where);
            case WEATHER -> weather(json, where);
            case MOONPHASE -> moonPhases(json, where);
        };
    }

    private static EnvironmentCondition range(Kind kind, JsonObject json, Object where) {
        boolean time = kind == Kind.TIME;
        int min = time ? 0 : Integer.MIN_VALUE;
        int max = time ? DAY_LENGTH - 1 : Integer.MAX_VALUE;
        int begin = JsonNumbers.integer(json.get("begin"), min, max, "begin");
        int end = JsonNumbers.integer(json.get("end"), min, max, "end");
        if (!time && begin > end) {
            throw new JsonParseException("Altitude 'begin' must be less than or equal to 'end'");
        }
        JsonObject fields = new JsonObject();
        fields.addProperty("begin", begin);
        fields.addProperty("end", end);
        if (time) {
            return new EnvironmentCondition(kind, fields, (level, pos) -> {
                int tick = (int) Math.floorMod(level.getDayTime(), (long) DAY_LENGTH);
                return begin <= end ? tick >= begin && tick <= end : tick >= begin || tick <= end;
            }, List.of(Component.translatable(kind.tooltipKey(), clockTime(begin), clockTime(end))), where);
        }
        return new EnvironmentCondition(kind, fields, (level, pos) -> pos.getY() >= begin && pos.getY() <= end,
                List.of(Component.translatable(kind.tooltipKey(), begin, end)), where);
    }

    private static EnvironmentCondition biomes(JsonObject json, Object where) {
        if (json.has("biomeType")) {
            throw new JsonParseException("Use 'biomes' with biome IDs or #namespace:tag entries in Minecraft 1.20.1");
        }
        JsonArray ids = new JsonArray();
        List<Predicate<Holder<Biome>>> filters = new ArrayList<>();
        List<Component> details = new ArrayList<>();
        for (JsonElement value : values(json, "biomes")) {
            String name = string(value, "biomes entry");
            boolean tag = name.startsWith("#");
            ResourceLocation id = resourceId(tag ? name.substring(1) : name, "biomes entry");
            if (tag) {
                TagKey<Biome> key = TagKey.create(Registries.BIOME, id);
                filters.add(biome -> biome.is(key));
            } else {
                filters.add(biome -> biome.is(id));
            }
            String display = (tag ? "#" : "") + id;
            ids.add(display);
            details.add(Component.literal(display));
        }
        JsonObject fields = new JsonObject();
        fields.add("biomes", ids);
        return new EnvironmentCondition(Kind.BIOME, fields, (level, pos) -> {
            Holder<Biome> biome = level.getBiome(pos);
            for (Predicate<Holder<Biome>> filter : filters) {
                if (filter.test(biome)) return true;
            }
            return false;
        }, listTooltip(Kind.BIOME, details), where);
    }

    private static EnvironmentCondition dimensions(JsonObject json, Object where) {
        JsonArray ids = new JsonArray();
        List<ResourceLocation> dimensions = new ArrayList<>();
        List<Component> details = new ArrayList<>();
        for (JsonElement value : values(json, "dimensions")) {
            ResourceLocation id;
            if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
                id = switch (JsonNumbers.integer(value, -1, 1, "Legacy dimension ID; use namespace:path for other dimensions")) {
                    case -1 -> Level.NETHER.location();
                    case 0 -> Level.OVERWORLD.location();
                    default -> Level.END.location();
                };
            } else {
                id = resourceId(string(value, "dimensions entry"), "dimensions entry");
            }
            dimensions.add(id);
            ids.add(id.toString());
            details.add(Component.literal(id.toString()));
        }
        JsonObject fields = new JsonObject();
        fields.add("dimensions", ids);
        return new EnvironmentCondition(Kind.DIMENSION, fields,
                (level, pos) -> dimensions.contains(level.dimension().location()),
                listTooltip(Kind.DIMENSION, details), where);
    }

    private enum Weather { SUNNY, RAINING, SNOWING, THUNDERING }

    private static EnvironmentCondition weather(JsonObject json, Object where) {
        Weather weather = enumValue(Weather.class, json.get("weather"), "weather");
        String name = weather.name().toLowerCase(Locale.ROOT);
        JsonObject fields = new JsonObject();
        fields.addProperty("weather", name);
        return new EnvironmentCondition(Kind.WEATHER, fields, (level, pos) -> {
            boolean raining = level.getLevelData().isRaining();
            boolean thundering = level.getLevelData().isThundering();
            return switch (weather) {
                case SUNNY -> !raining && !thundering;
                case RAINING -> raining;
                case SNOWING -> (raining || thundering)
                        && level.getBiome(pos).value().getPrecipitationAt(pos) == Biome.Precipitation.SNOW;
                case THUNDERING -> thundering;
            };
        }, List.of(Component.translatable(Kind.WEATHER.tooltipKey() + "." + name)), where);
    }

    private static EnvironmentCondition moonPhases(JsonObject json, Object where) {
        int mask = 0;
        for (JsonElement value : values(json, "moonphases")) {
            mask |= 1 << JsonNumbers.integer(value, 0, 7, "moonphases entry");
        }
        int allowed = mask;
        JsonArray phases = new JsonArray();
        List<Component> details = new ArrayList<>();
        for (int phase = 0; phase < 8; phase++) {
            if ((allowed & (1 << phase)) != 0) {
                phases.add(phase);
                details.add(Component.translatable(Kind.MOONPHASE.tooltipKey() + "." + phase));
            }
        }
        JsonObject fields = new JsonObject();
        fields.add("moonphases", phases);
        return new EnvironmentCondition(Kind.MOONPHASE, fields,
                (level, pos) -> level.isNight() && (allowed & (1 << level.getMoonPhase())) != 0,
                listTooltip(Kind.MOONPHASE, details), where);
    }

    private static JsonArray values(JsonObject json, String field) {
        if (!(json.get(field) instanceof JsonArray array) || array.isEmpty()) {
            throw new JsonParseException("'" + field + "' must be a nonempty array");
        }
        return array;
    }

    private static String string(JsonElement value, String field) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()
                || value.getAsString().isBlank()) {
            throw new JsonParseException("'" + field + "' must be a nonempty string");
        }
        return value.getAsString();
    }

    private static ResourceLocation resourceId(String raw, String field) {
        ResourceLocation id = ResourceLocation.tryParse(raw);
        if (id == null || id.getPath().isEmpty()) {
            throw new JsonParseException("Invalid resource ID in '" + field + "': " + raw);
        }
        return id;
    }

    private static <T extends Enum<T>> T enumValue(Class<T> type, JsonElement value, String field) {
        String name = string(value, field);
        try {
            return Enum.valueOf(type, name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException invalid) {
            throw new JsonParseException("Unknown '" + field + "': " + name, invalid);
        }
    }

    private static List<Component> listTooltip(Kind kind, List<Component> details) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(kind.tooltipKey()));
        lines.addAll(details.subList(0, Math.min(details.size(), MAX_TOOLTIP_VALUES)));
        if (details.size() > MAX_TOOLTIP_VALUES) {
            lines.add(Component.translatable("jei.modular_machinery_reborn.environment.more",
                    details.size() - MAX_TOOLTIP_VALUES));
        }
        return lines;
    }

    private static String clockTime(int tick) {
        return String.format(Locale.ROOT, "%02d:%02d", (tick / 1000 + 6) % 24, tick % 1000 * 60 / 1000);
    }
}
