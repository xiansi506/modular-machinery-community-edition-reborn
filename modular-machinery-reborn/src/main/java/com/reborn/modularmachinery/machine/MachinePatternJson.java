package com.reborn.modularmachinery.machine;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.reborn.modularmachinery.ModularMachineryReborn;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Expands an author-written character layout into ordinary machine parts. */
final class MachinePatternJson {
    private static final String CONTROLLER_ID = ModularMachineryReborn.MOD_ID + ":machine_controller";
    private static final String FACTORY_CONTROLLER_ID = ModularMachineryReborn.MOD_ID + ":factory_controller";

    private MachinePatternJson() {}

    static boolean isPresent(JsonObject root) {
        return root.has("pattern") || root.has("mapping");
    }

    static JsonObject normalize(JsonObject root, Object where) {
        if (!isPresent(root)) return root;
        if (root.has("parts")) {
            throw new JsonParseException(where + " must choose either 'parts' or 'pattern' with 'mapping'");
        }
        JsonArray layers = MachineSchema.asArray(root.get("pattern"), where + " 'pattern'");
        JsonObject mapping = MachineSchema.asObject(root.get("mapping"), where + " 'mapping'");
        JsonArray parts = expand(layers, readMapping(mapping, where), where);

        JsonObject normalized = new JsonObject();
        for (var entry : root.entrySet()) {
            if (!entry.getKey().equals("pattern") && !entry.getKey().equals("mapping")) {
                normalized.add(entry.getKey(), entry.getValue());
            }
        }
        normalized.add("parts", parts);
        return normalized;
    }

    private static JsonArray expand(JsonArray layers, Map<Character, JsonObject> mapping, Object where) {
        if (layers.isEmpty()) throw new JsonParseException(where + " 'pattern' needs at least one layer");
        List<List<String>> grid = new ArrayList<>();
        BlockPos origin = null;
        int width = -1;
        for (int y = 0; y < layers.size(); y++) {
            String layerName = where + " 'pattern' layer " + (y + 1);
            JsonArray rows = MachineSchema.asArray(layers.get(y), layerName);
            if (rows.isEmpty() || (!grid.isEmpty() && rows.size() != grid.get(0).size())) {
                throw new JsonParseException(layerName + " must have the same nonzero row count as the first layer");
            }
            List<String> layer = new ArrayList<>();
            for (int x = 0; x < rows.size(); x++) {
                JsonElement value = rows.get(x);
                if (!isString(value)) {
                    throw new JsonParseException(layerName + " row " + (x + 1) + " must be a string");
                }
                String row = value.getAsString();
                if (width < 0) width = row.length();
                if (row.isEmpty() || row.length() != width) {
                    throw new JsonParseException(layerName + " row " + (x + 1)
                            + " must have the same nonzero width as the first row");
                }
                int anchor = row.indexOf('0');
                if (anchor >= 0) {
                    if (origin != null || row.indexOf('0', anchor + 1) >= 0) {
                        throw new JsonParseException(layerName + " row " + (x + 1)
                                + " repeats the controller marker '0'. Use it exactly once");
                    }
                    origin = new BlockPos(x, y, anchor);
                }
                layer.add(row);
            }
            grid.add(layer);
        }
        if (origin == null) throw new JsonParseException(where + " 'pattern' needs one controller marker '0'");

        JsonArray parts = new JsonArray();
        long expandedLength = 2;
        // Layers run from top to bottom, rows west to east, and characters north to south.
        for (int y = 0; y < grid.size(); y++) {
            List<String> layer = grid.get(y);
            for (int x = 0; x < layer.size(); x++) {
                String row = layer.get(x);
                for (int z = 0; z < row.length(); z++) {
                    char symbol = row.charAt(z);
                    if (symbol == '0' || symbol == '_') continue;
                    JsonObject template = mapping.get(symbol);
                    if (template == null) {
                        throw new JsonParseException(where + " 'pattern' character '" + symbol + "' in layer "
                                + (y + 1) + ", row " + (x + 1) + ", column " + (z + 1) + " has no 'mapping' entry");
                    }
                    JsonObject part = new JsonObject();
                    part.addProperty("x", x - origin.getX());
                    part.addProperty("y", origin.getY() - y);
                    part.addProperty("z", z - origin.getZ());
                    for (var entry : template.entrySet()) part.add(entry.getKey(), entry.getValue());
                    expandedLength += part.toString().length() + 1L;
                    if (expandedLength > MachineSchema.MAX_SYNC_JSON_LENGTH) {
                        throw new JsonParseException(where + " 'pattern' expands beyond the 1MiB synchronized JSON limit");
                    }
                    parts.add(part);
                }
            }
        }
        return parts;
    }

    private static Map<Character, JsonObject> readMapping(JsonObject source, Object where) {
        Map<Character, JsonObject> mapping = new HashMap<>();
        JsonObject air = new JsonObject();
        air.addProperty("elements", "minecraft:air");
        mapping.put(' ', air);
        for (var entry : source.entrySet()) {
            String key = entry.getKey();
            String description = where + " 'mapping' key '" + key + "'";
            if (key.length() != 1 || Character.isSurrogate(key.charAt(0)) || Character.isISOControl(key.charAt(0))) {
                throw new JsonParseException(description + " must be one character");
            }
            char symbol = key.charAt(0);
            if (symbol == ' ' || symbol == '_') {
                throw new JsonParseException(description + " is reserved for air or an unchecked cell");
            }
            JsonElement value = entry.getValue();
            if (symbol == '0') {
                if (!isString(value) || !(CONTROLLER_ID.equals(value.getAsString())
                        || FACTORY_CONTROLLER_ID.equals(value.getAsString()))) {
                    throw new JsonParseException(description + " marks the controller. Omit it or use '"
                            + CONTROLLER_ID + "' or '" + FACTORY_CONTROLLER_ID + "'");
                }
                continue;
            }

            JsonObject part;
            if (value.isJsonObject()) {
                part = value.getAsJsonObject();
                if (part.has("x") || part.has("y") || part.has("z")) {
                    throw new JsonParseException(description + " gets its coordinates from 'pattern'");
                }
            } else {
                part = new JsonObject();
                part.add("elements", value);
            }
            JsonElement elements = part.get("elements");
            if (!isString(elements)) {
                if (elements == null || !elements.isJsonArray() || elements.getAsJsonArray().isEmpty()) {
                    throw new JsonParseException(description + " needs 'elements' as a string or a nonempty string array");
                }
                for (JsonElement element : elements.getAsJsonArray()) {
                    if (!isString(element)) throw new JsonParseException(description + " must use strings in 'elements'");
                }
            }
            mapping.put(symbol, part);
        }
        return mapping;
    }

    private static boolean isString(JsonElement value) {
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString();
    }
}
