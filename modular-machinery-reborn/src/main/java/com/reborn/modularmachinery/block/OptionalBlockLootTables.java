package com.reborn.modularmachinery.block;

import com.reborn.modularmachinery.energy.LightningTier;
import net.minecraft.resources.ResourceLocation;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/** Optional block item references must only enter data loading when their registry exists. */
public final class OptionalBlockLootTables {
    private OptionalBlockLootTables() {}
    public static Map<ResourceLocation,byte[]> generate(Predicate<String> loaded) {
        Map<ResourceLocation,byte[]> tables = new LinkedHashMap<>();
        if (loaded.test("ae2")) for (String name : new String[]{"me_item_input_bus", "me_item_output_bus", "me_pattern_provider", "me_pattern_mirror"}) {
            String json = "{\"type\":\"minecraft:block\",\"pools\":[{\"rolls\":1,\"entries\":[{\"type\":\"minecraft:item\",\"name\":\"modular_machinery_reborn:"+name+"\"}],\"conditions\":[{\"condition\":\"minecraft:survives_explosion\"}]}]}";
            tables.put(new ResourceLocation("modular_machinery_reborn", "loot_tables/blocks/"+name+".json"), json.getBytes(StandardCharsets.UTF_8));
        }
        if (loaded.test("ae2") && loaded.test("ae2lt")) {
            addLightningTable(tables, "me_lightning_input_hatch");
            addLightningTable(tables, "me_lightning_output_hatch");
        }
        if (loaded.test("fluxnetworks")) {
            for (HatchKind kind : new HatchKind[]{HatchKind.WIRELESS_ENERGY_INPUT, HatchKind.WIRELESS_ENERGY_OUTPUT}) {
                java.util.List<String> pools = new java.util.ArrayList<>();
                for (HatchTier tier : kind.ladder()) {
                    pools.add("{\"rolls\":1,\"entries\":[{\"type\":\"minecraft:item\",\"name\":\"modular_machinery_reborn:"
                            + kind.itemId(tier) + "\"}],\"conditions\":[{\"condition\":\"minecraft:survives_explosion\"},"
                            + "{\"condition\":\"minecraft:block_state_property\",\"block\":\"modular_machinery_reborn:"
                            + kind.id() + "\",\"properties\":{\"size\":\"" + tier.getSerializedName() + "\"}}]}");
                }
                String json = "{\"type\":\"minecraft:block\",\"pools\":[" + String.join(",", pools) + "]}";
                tables.put(new ResourceLocation("modular_machinery_reborn", "loot_tables/blocks/" + kind.id() + ".json"),
                        json.getBytes(StandardCharsets.UTF_8));
            }
        }
        return tables;
    }

    private static void addLightningTable(Map<ResourceLocation, byte[]> tables, String name) {
        String blockId = "modular_machinery_reborn:" + name;
        java.util.List<String> choices = new java.util.ArrayList<>();
        for (LightningTier tier : LightningTier.values()) {
            String itemId = tier == LightningTier.HIGH_VOLTAGE ? blockId : blockId + "_extreme";
            choices.add("""
                    {
                      "type": "minecraft:item",
                      "name": "%s",
                      "conditions": [{
                        "condition": "minecraft:block_state_property", "block": "%s",
                        "properties": { "tier": "%s" }
                      }]
                    }
                    """.formatted(itemId, blockId, tier.getSerializedName()));
        }
        String json = """
                {
                  "type": "minecraft:block",
                  "pools": [{
                    "rolls": 1,
                    "conditions": [{ "condition": "minecraft:survives_explosion" }],
                    "entries": [{ "type": "minecraft:alternatives", "children": [%s] }],
                    "functions": [{
                      "function": "minecraft:copy_nbt", "source": "block_entity",
                      "ops": [
                        { "source": "lightningTier", "target": "BlockEntityTag.lightningTier", "op": "replace" },
                        { "source": "lightningAmount", "target": "BlockEntityTag.lightningAmount", "op": "replace" },
                        { "source": "lightningTarget", "target": "BlockEntityTag.lightningTarget", "op": "replace" }
                      ]
                    }]
                  }]
                }
                """.formatted(String.join(",", choices));
        tables.put(new ResourceLocation("modular_machinery_reborn", "loot_tables/blocks/" + name + ".json"),
                json.getBytes(StandardCharsets.UTF_8));
    }
}
