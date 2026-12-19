# MMCER introduction

**Modular Machinery: Community Edition Reborn · 0.128.3 · Minecraft 1.20.1 / Forge / Java 17 · protocol 14**

Turn your own structures into processing machines. Define machines and recipes with JSON or KubeJS, then add resource ports, parallel processing, factory threads and upgrades. The mod does not bundle machine definitions or processing recipes; optional examples are provided separately.

[Build your first machine](Quickstart.md) · [All English guides](README.md) · [中文简介](../简介.md)

## Main features

- **Character patterns** define a fixed structure with `pattern` and `mapping`. Coordinate-based `parts` are also supported.
- **Structure authoring** supports block states, NBT, alternative materials, component tags, dynamic sections and dedicated machine or factory controllers. Select world blocks and export a coordinate or character-based JSON definition, a fragment, or a KubeJS script.
- **Standalone Recipe Editor item:** right-click to open, or use on a controller to select its machine. The simple canvas supports input/output slots, localized-name search, JEI drops, amount scrolling, seconds and FE/t. Advanced forms, NBT, parallel limits, source editing and KubeJS exports remain available. [Try a sand-to-glass recipe](Visual-recipe-editor.md#simple-mode).
- **Resources and processing:** items, fluids, long energy, Mekanism gases, Botania mana, Nature’s Aura, Blood Magic 3 LP/Will, PneumaticCraft air and Embers Rekindled Ember; probabilities, output ranges, catalysts and modifiers.
- **JEI resource gauges.** Botania mana uses a short blue bar with exact rate and base batch total on hover. Nature’s Aura has its own green bar.
- **Controller recipe lock.** Set a regular or factory controller to run one recipe and save the selection with the controller. Paid batches finish as usual. Hover over the lock to see why the next batch is waiting.
- **[Environment Sensor](#environment-sensor).** Add height, time, biome, dimension, weather or moon-phase conditions to machine recipes and see them in JEI.
- **[AE2 Lightning Tech](#ae2-lightning-tech).** Add high-voltage and extreme-high-voltage inputs or outputs to machine recipes. Dedicated ME hatches move lightning between the machine and the ME network.
- **Automation and scripting:** unified ME buses, the **ME Machinery Pattern Provider** and **ME Machinery Pattern Mirror Image**, factory/core threads, upgrades, input groups, lifecycle callbacks, persistent script state and client GUI/model/animation hooks. ME gas requires AE2, Mekanism and Applied Mekanistics.
- **Energy and visuals:** eight tiers of wireless input/output hatches join Flux Networks directly, using its native network selection and permissions. Draconic Evolution OP/long interfaces, Jade energy views, JEI multiblock previews, blueprints, world ghosts and GeckoLib material effects are supported.

Install integrations and their own dependencies as needed; see the [project integration list](../../../README.md). Other recipe adapters, energy backends and magic systems were not added in this update. New wireless textures remain a design only.

## Character patterns for machine JSON

Choose `parts` or `pattern` with `mapping` for the fixed structure of a machine. This example places stone to the west of its controller and an iron block directly below it.

```json
{
  "registryname": "example:character_machine",
  "pattern": [["S", "0"], ["_", "I"]],
  "mapping": {"S": "minecraft:stone", "I": "minecraft:iron_block"}
}
```

List layers from top to bottom. Within each rectangular layer, rows run west to east and characters in a row run north to south with the controller facing north. Use `0` once for the controller origin. An underscore skips a cell and a space requires `minecraft:air`. Mapping entries accept block descriptors, variable names, arrays of alternatives, or the usual part rules such as `elements`, `selector-tag` and `nbt`.

Data packs and config-directory machine JSON use the same rules. KubeJS machine definitions can set both fields with `.field()`. Repeated dynamic sections use their own `parts` and `parts-end` fields.

To try the cobblestone processor with a character layout, replace `data/tutorial/machinery/stone_processor.json` in the installed example pack with the character version of the file. Use `/mm-syntax` to check the definition and `/reload` to apply it. [Quickstart pack](../../examples/docs-quickstart/README.md) · [Replacement JSON](../../examples/docs-quickstart/pattern/stone_processor.json) · [KubeJS example](../KJS-配方指南.md#六kubejs-方法速查和机器字段)

## Environment Sensor

Add `modular_machinery_reborn:environment_sensor` as a block part in the machine's `parts` or `mapping`. The block is available in the creative tab and has a shapeless recipe using a plain machine casing, a daylight detector and a compass. Regular and factory controllers both support it.

Add this entry to the recipe's `requirements` array to require a thunderstorm. With `selector-tag`, the sensor's structure part must carry the same tag. Without a tag the recipe can use any sensor in the structure.

```json
{
  "type": "environment",
  "io-type": "input",
  "subType": "weather",
  "weather": "thundering"
}
```

| `subType` | Fields | Check |
|---|---|---|
| `altitude` | `"begin": 100, "end": 200` | Sensor Y position, inclusive |
| `time` | `"begin": 13000, "end": 1000` | World day ticks 0–23999, with 0 at 06:00. A later start wraps around the day cycle |
| `biome` | `"biomes": ["minecraft:plains", "#minecraft:is_forest"]` | Any listed biome ID or tag at the sensor |
| `dimension` | `"dimensions": ["minecraft:overworld"]` | Any listed dimension ID. Legacy values `-1`, `0` and `1` map to the Nether, Overworld and End |
| `weather` | `"weather": "thundering"` | `sunny`, `raining`, `snowing` or `thundering`. Snow uses the biome at the sensor. A thunderstorm can also meet the world rain condition |
| `moonphase` | `"moonphases": [0, 4]` | Night only. Phase indices run from 0 to 7, with 0 for full moon and 4 for new moon |

Each condition needs a matching sensor. Multiple conditions must all pass. Checks run before startup inputs are paid and on each processing tick. A failed tick consumes no resources and follows the recipe's `cancelIfPerTickFails` setting or the machine's failure action. Hover over a condition icon in JEI to see its details.

In a typed KubeJS recipe, use `.environment({ subType: 'weather', weather: 'thundering' })`. Add `.selectorTag('outdoor')` to target a tagged sensor. The Recipe Editor can edit environment entries in its JSON source view.

## AE2 Lightning Tech

Install the Forge 1.20.1 versions of AE2, AE2 Lightning Tech and their required dependencies on both sides. Put a lightning cell in the powered ME network and give each lightning hatch a channel. An input hatch draws its voltage grade from the network. An output hatch holds produced lightning until the network can accept it.

Use the two block IDs `modular_machinery_reborn:me_lightning_input_hatch` and `modular_machinery_reborn:me_lightning_output_hatch` in machine structures. Add `[tier=high_voltage]` or `[tier=extreme_high_voltage]` when the position requires a specific grade. The extreme-voltage items have an `_extreme` suffix. Their crafting recipes use a plain machine casing, the corresponding ME import/export bus and an overload alloy. Extreme-voltage hatches also require an overload processor.

An empty-hand right-click shows the grade, buffer and network status. Sneak-right-click an input hatch with an empty hand to cycle its target through 16, 64, 256, 1024 and 4096. The default is 256. Each hatch holds up to 4096 lightning and transfers up to 128 per tick. Lowering the target sends surplus back to ME when storage is available.

Add a row such as this to the machine recipe’s `requirements` array.

```json
{ "type": "lightning", "io-type": "input", "tier": "high_voltage", "amount": 4 }
```

Use `output` for production and `extreme_high_voltage` for the other grade. `amount` is a positive integer. One-shot inputs are paid at startup and one-shot outputs are deposited at completion. Set `"perTick": true` for a per-processing-tick amount. With multiple copies running in parallel, make sure the matching buffers can hold the whole payment. FE is tracked independently. JEI shows the voltage grade and exact demand on hover.

In KubeJS, add `.lightningInput('high_voltage', 4)` or `.lightningOutput('extreme_high_voltage', 1, true)` to a typed recipe. `.selectorTag(tag)` limits the row to hatches whose structure part has that tag. For storm-powered machines, add a separate `thundering` environment condition to the recipe.

## Usage and validation

After forming the machine, click **R** below the blueprint slot. Search by recipe name, result item or ID. **R\*** indicates a saved lock. Choose **Select recipes automatically** to restore automatic dispatch. A removed recipe ID stays locked until restored or changed. Factory core threads still follow their configured recipe filters.

Creator tools require creative mode and permission level 2. They export server files; install them manually and reload. New registered controllers require a restart. Update both client and server, back up worlds and finish in-flight crafts before upgrading.

The production build and offline regressions passed. Forge GameTests cover the sensor's weather checks and the lightning hatches' transfers through real ME storage. In-client rendering, live JEI interaction and multiplayer still need testing. See the usage notes for migration from older CraftTweaker and ZenScript scripts. [Usage notes and limitations](../已知限制.md)

[Structure tool](Construct-tool.md) · [Recipe Editor](Visual-recipe-editor.md) · [Energy](Energy-and-special-rendering.md) · [Documentation](README.md) · [中文](../简介.md).
