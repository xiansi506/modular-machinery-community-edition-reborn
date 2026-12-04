package com.reborn.modularmachinery.compat.ae2;

import com.reborn.modularmachinery.ModularMachineryReborn;
import com.reborn.modularmachinery.block.ModBlocks;
import com.reborn.modularmachinery.energy.LightningTier;
import com.reborn.modularmachinery.item.PropertyBlockItem;
import com.reborn.modularmachinery.recipe.IOType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/** Registered before Forge closes the block registries, when AE2 and Lightning Tech are present. */
public final class LightningHatches {
    private static final List<RegistryObject<Item>> ITEMS = new ArrayList<>();
    static RegistryObject<BlockEntityType<MeLightningHatchBlockEntity>> ENTITY;

    private LightningHatches() {}

    public static void register() {
        var input = registerBlock("me_lightning_input_hatch", IOType.INPUT);
        var output = registerBlock("me_lightning_output_hatch", IOType.OUTPUT);
        ENTITY = ModBlocks.BLOCK_ENTITIES.register("me_lightning_hatch", () -> BlockEntityType.Builder
                .of(MeLightningHatchBlockEntity::new, input.get(), output.get()).build(null));
    }

    private static RegistryObject<LightningHatchBlock> registerBlock(String name, IOType io) {
        var block = ModBlocks.BLOCKS.register(name, () -> new LightningHatchBlock(io,
                BlockBehaviour.Properties.of().strength(3.5f).requiresCorrectToolForDrops()));
        for (LightningTier tier : LightningTier.values()) {
            String itemName = tier == LightningTier.HIGH_VOLTAGE ? name : name + "_extreme";
            ITEMS.add(ModBlocks.ITEMS.register(itemName, () -> new PropertyBlockItem(block.get(), LightningHatchBlock.TIER,
                    tier, "block." + ModularMachineryReborn.MOD_ID + "." + itemName, new Item.Properties())));
        }
        return block;
    }

    public static void creative(CreativeModeTab.Output output) {
        ITEMS.forEach(item -> output.accept(item.get()));
    }
}
