# Visual recipe editor

For **MMCER 1.0.0 / Minecraft 1.20.1 / Forge / Java 17**, protocol **14**. Update both peers. In-game input, drag and drop, layout, and multiplayer acceptance are pending.

## Simple mode

Try adding **1 sand → 1 glass** to the [stone processor](Quickstart.md). Use a creative player with permission level 2.

1. Get the **Recipe Editor** from the MMCER creative tab or run `/give @s modular_machinery_reborn:recipe_editor`. Use it on the controller to select the machine, or right-click to open it and select a loaded machine.
2. Click an empty input slot and search for sand by name or ID. Choose glass on the output side. JEI users can drag in items, fluids or gases. Scroll to adjust by one, Shift-scroll by ten, right-click to remove and left-click for details. Use More for other resources.
3. Enter **2 seconds** (40 ticks). Leave energy blank for the starter pack. On the powered machine, 20 FE/t would use 800 FE. Check the preview, note the generated recipe ID and save.
4. [Install the exported file](#install-the-export), run `/reload` and test with sand. Saving alone leaves the active recipes unchanged. Copy any unfinished draft before closing.

## Advanced mode

Use Advanced for explicit IDs, parallel limits, NBT, editable source or KubeJS. Duration here uses **ticks**. Both modes leave room for JEI on the right. Check JEI’s global overlay toggle if the list is hidden. If a quick drag does nothing, hold the item briefly before dragging it to a slot.

Open `/mm-recipe_editor` as a creative player with permission level 2, or `/mm-recipe_editor "namespace:machine"`. The console cannot open a player screen; holding the structure tool is unnecessary.

1. Enter a complete recipe ID, choose a loaded machine, duration in ticks (20 ticks = 1 second), and an optional parallel ceiling. Blank parallelism uses the machine limit. An array of machine ID strings is accepted in the machine field. The server list contains at most 512 machines; additional IDs can be entered directly.
2. Add input/output requirements. Previous/Next selects the requirement; Options switches between resource/count, common options and item NBT. Choosing a different type replaces that requirement with defaults.
3. Choose JSON or KubeJS, validate and review the preview, then confirm export. Any draft edit requires validation again.

## Resources and units

JEI allows item, fluid and Mekanism gas drops onto the corresponding ID field. Item drops and the main-hand button retain typed NBT; they do not copy stack counts. Fluid/gas drops choose the resource, leaving the quantity under form control. Without JEI, use complete IDs or the item/tag/fluid/aura/will search list. Gas also accepts direct IDs. Input tags use `#forge:...`; select concrete outputs.

Since 0.128.1 the form has supported [AE2 Lightning](Introduction.md#ae2-lightning-tech). Choose `high_voltage` or `extreme_high_voltage` in Search, enter a positive integer and select per-tick mode if needed. The 0.128.0 build requires Source for lightning.

The forms cover item, fluid, gas, energy, Mana, Aura, LP, Will, compressed air and Ember. Energy is always FE/t and supports nonnegative long values; fluid/gas use integer mB, air uses integer mL plus a separate bar condition, Will/Ember accept finite decimals, and other magic resources use integer raw units. Tick mode selects `gas_pertick` and `compressed_air_pertick` where required. Dependencies and runtime resource rules remain those in the [recipe guide](../KJS-配方指南.md), [magic guide](Magic-resources.md), and [PneumaticCraft/Embers guide](PneumaticCraft-and-Embers.md). An asterisk marks an absent dependency; server validation rejects it.

Chance is 0–1 for items/fluids/gas. Output item ranges use minAmount/maxAmount; inputs use fixed quantities. Selector tags and fixed parallel costs retain their existing semantics. Item NBT accepts legacy JSON match templates or a lossless `["mmr:literal_nbt_v1", "<SNBT compound>"]` envelope, including for display NBT. Display NBT needs a match template; use `{}` when no extra condition is needed.

## Source and preview

Source is editable JSON. Form patches preserve unrepresented commands, scripting, triggers, modifiers and other advanced fields. Unsupported form types remain editable in Source. Preserving unknown fields does not mean the engine recognizes them. Invalid text stays available for correction. Draft limits are 64 requirements, 16000 Java characters / 24000 UTF-8 bytes, nesting depth 64, and 65536 characters in formatted output.

The preview lists directions, resources, units, tick/craft quantities, chance, selector and pressure, with one visible row of item icons. Base totals apply to **one unmodified craft**. Scripts, modifiers, probability, triggers, output ranges and actual parallelism can change the result. Port hints only inspect the base structure and cannot prove formation, dynamic/custom ports or actual supply.

## Install the export

Exports are written on the **server** to `config/modular_machinery_reborn/exports/recipes/`, using timestamp names and numbered collision suffixes. Existing files are preserved. The client cannot choose arbitrary paths. A reload removing a machine invalidates saving that old preview; disk errors retain the reviewed draft. Closing, dimension changes, respawn, logout and server stop end the session. Copy Source before closing; persistent draft libraries and editing undo are outside this first version.

- JSON: install under `data/<namespace>/recipes/<path>.json` in a data pack, with `pack.mcmeta` using format 15. The installed path determines the recipe ID, so rename the timestamp file appropriately. The export folder itself is not a data pack. The configuration recipe folder can only represent IDs in the `modular_machinery_reborn` namespace.
- KubeJS: install the generated `.js` in `kubejs/server_scripts/`, keeping `.id(...)`. Java Gson parses the JSON string so long energy values beyond 2^53 retain their precision. KubeJS and its dependencies are required. The native custom-recipe schema initialization was also corrected for this path.

Install only one equivalent definition. Let ongoing crafts finish. Run `/reload` followed by `/mm-syntax`. Test a real craft, then check per-tick costs and parallel runs. No recipe is automatically activated by the editor.

With default JEI settings, hold the item briefly before dragging. If the slot only highlights, check the drag delay. For a smoke test, install one recipe for 1 sand to 1 glass in 40 ticks with no power cost. Lock it, reopen the world and verify one output. [Chinese guide](../可视化配方编辑器.md)
