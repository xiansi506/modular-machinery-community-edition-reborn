package com.reborn.modularmachinery.selection;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Writes a character layout from the tool's north-oriented parts, including the controller origin. */
final class ConstructPatternExport {
    private static final String ASCII_SYMBOLS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz123456789";
    private static final Comparator<BlockPos> PATTERN_ORDER = Comparator.<BlockPos>comparingInt(BlockPos::getY).reversed()
            .thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ);

    private record Part(BlockPos offset, JsonObject rule) {}

    private ConstructPatternExport() {}

    static void addLayout(JsonObject definition, JsonArray parts) {
        int minX = 0, minY = 0, minZ = 0;
        int maxX = 0, maxY = 0, maxZ = 0;
        List<Part> captured = new ArrayList<>(parts.size());
        for (JsonElement element : parts) {
            JsonObject source = element.getAsJsonObject();
            int x = source.get("x").getAsInt();
            int y = source.get("y").getAsInt();
            int z = source.get("z").getAsInt();
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            maxZ = Math.max(maxZ, z);
            JsonObject rule = new JsonObject();
            for (var entry : source.entrySet()) {
                switch (entry.getKey()) {
                    case "x", "y", "z" -> { }
                    default -> rule.add(entry.getKey(), entry.getValue());
                }
            }
            captured.add(new Part(new BlockPos(x, y, z), rule));
        }

        long layerCount = (long) maxY - minY + 1;
        long rowsPerLayer = (long) maxX - minX + 1;
        long rowWidth = (long) maxZ - minZ + 1;
        int limit = ConstructExport.MAX_EXPORT_LENGTH;
        // Include quotes, indentation and line breaks before making the dense grid.
        if (layerCount > limit || rowsPerLayer > limit || rowWidth > limit
                || layerCount * rowsPerLayer > limit / (rowWidth + 10)
                || layerCount * (rowsPerLayer * (rowWidth + 10) + 12) > limit) {
            throw new IllegalArgumentException("Character grid exceeds the export size limit. Choose a coordinate format.");
        }
        int rows = (int) rowsPerLayer;
        int columns = (int) rowWidth;
        int layerSize = rows * columns;
        char[] cells = new char[(int) layerCount * layerSize];
        Arrays.fill(cells, '_');
        cells[maxY * layerSize - minX * columns - minZ] = '0';

        JsonObject mapping = new JsonObject();
        Map<JsonObject, Character> symbols = new HashMap<>();
        captured.sort(Comparator.comparing(Part::offset, PATTERN_ORDER));
        int nextExtended = 0x0100;
        for (Part part : captured) {
            Character symbol = symbols.get(part.rule());
            if (symbol == null) {
                if (symbols.size() < ASCII_SYMBOLS.length()) {
                    symbol = ASCII_SYMBOLS.charAt(symbols.size());
                } else {
                    while (nextExtended <= Character.MAX_VALUE && !Character.isLetterOrDigit((char) nextExtended)) {
                        nextExtended++;
                    }
                    if (nextExtended > Character.MAX_VALUE) {
                        throw new IllegalArgumentException("Too many distinct part rules. Choose a coordinate format.");
                    }
                    symbol = (char) nextExtended++;
                }
                symbols.put(part.rule(), symbol);
                JsonElement value = part.rule().size() == 1 ? part.rule().get("elements") : part.rule();
                mapping.add(symbol.toString(), value);
            }
            BlockPos pos = part.offset();
            int index = (maxY - pos.getY()) * layerSize + (pos.getX() - minX) * columns + pos.getZ() - minZ;
            if (cells[index] != '_') {
                throw new IllegalArgumentException("Duplicate character grid position " + pos.toShortString());
            }
            cells[index] = symbol;
        }

        JsonArray pattern = new JsonArray();
        for (int offset = 0; offset < cells.length; offset += layerSize) {
            JsonArray layer = new JsonArray();
            for (int row = 0; row < rows; row++) {
                layer.add(new String(cells, offset + row * columns, columns));
            }
            pattern.add(layer);
        }
        definition.add("pattern", pattern);
        definition.add("mapping", mapping);
    }
}
