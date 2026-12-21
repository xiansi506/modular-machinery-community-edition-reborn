package com.reborn.modularmachinery.authoring;

import com.reborn.modularmachinery.selection.ConstructOptions;
import com.reborn.modularmachinery.selection.ConstructExport;
import com.reborn.modularmachinery.selection.ConstructSession;
import com.reborn.modularmachinery.recipe.LiteralNbt;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import java.nio.file.Files;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import java.util.List;
import com.reborn.modularmachinery.client.ScreenLayout;

@GameTestHolder("modular_machinery_reborn")
@PrefixGameTestTemplate(false)
public final class AuthoringRegressionTest {
    private interface Action { void run() throws java.io.IOException; }

    private static void rejects(GameTestHelper t, Action action, String label) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        } catch (java.io.IOException error) {
            throw new java.io.UncheckedIOException(error);
        }
        t.fail("accepted " + label);
    }

    @GameTest(template="lightning_fixture")
    public static void ghostReplacement(GameTestHelper t) {
        var row = RecipeDocument.requirement("item");
        row.addProperty("io-type","output");
        row.addProperty("amount",3);
        row.addProperty("chance",0.5);
        row.addProperty("nbt-display","old");
        var stack = new ItemStack(Items.GLASS,64);
        stack.getOrCreateTag().putInt("variant",7);
        var next = RecipeQuickEdit.ghostResource(row,"item",stack);
        stack.getOrCreateTag().putInt("variant",8);
        t.assertTrue(next.get("amount").getAsInt()==3 && next.get("chance").getAsDouble()==0.5
                && next.get("io-type").getAsString().equals("output") && !next.has("nbt-display")
                && LiteralNbt.decode(next.get("nbt"),"test").getInt("variant")==7, "drop changed options or kept stale NBT");
        var plain = RecipeQuickEdit.ghostResource(next,"item",new ItemStack(Items.STONE));
        t.assertTrue(!plain.has("nbt") && row.has("nbt-display") && next.has("nbt"),"mutated original");
        var fluid = RecipeQuickEdit.ghostResource(null,"fluid",new FluidStack(Fluids.LAVA,1000));
        t.assertTrue(fluid.get("fluid").getAsString().equals("minecraft:lava"),"fluid ID");
        rejects(t,()->RecipeQuickEdit.ghostResource(row,"fluid",new FluidStack(Fluids.WATER,1)),"wrong slot");
        rejects(t,()->RecipeQuickEdit.ghostResource(row,"item",ItemStack.EMPTY),"empty item");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void editorExport(GameTestHelper t) throws java.io.IOException {
        var session = new RecipeEditorService.Session();
        var root = RecipeDocument.create("mmcer_test:recovery");
        var rows = RecipeQuickEdit.array(root);
        rows.set(0,RecipeQuickEdit.ghostResource(null,"item",new ItemStack(Items.SAND)));
        var output = RecipeQuickEdit.ghostResource(null,"item",new ItemStack(Items.GLASS));
        output.addProperty("io-type","output");
        rows.add(output);
        var source = RecipeQuickEdit.overview(root,"2","0").toString();
        var id = "pack:folder/stone";
        var format = RecipeDocument.Format.JSON;
        var dir = Files.createDirectories(java.nio.file.Path.of("s08-recipes"));
        session.validate(id,source,format);
        var packet = RecipeEditorService.state(session, "valid", "");
        var lines = packet.getAsJsonArray("localizedSummary");
        t.assertTrue(lines.size() == packet.getAsJsonArray("summary").size(), "missing summary translations");
        for (int i = 0; i < lines.size(); i++) {
            var line = net.minecraft.network.chat.Component.Serializer.fromJson(lines.get(i));
            t.assertTrue(line != null && line.getString().equals(packet.getAsJsonArray("summary").get(i).getAsString()),
                    "translation changed recipe summary values");
        }
        t.assertTrue(lines.get(0).toString().contains("review.time")
                && lines.get(lines.size()-1).toString().contains("review.json"), "untranslated review");
        rejects(t,()->session.export(id,source+" ",format,dir,"test"),"unreviewed edit");
        rejects(t,()->session.export(id,source,RecipeDocument.Format.KUBEJS,dir,"test"),"format switch");
        var file = session.export(id,source,format,dir,"test");
        var saved = RecipeDocument.read(Files.readString(file));
        t.assertTrue(saved.get("recipeTime").getAsInt()==40 && saved.get("requirements").equals(rows),"recipe round trip");
        RecipeDocument.validate(RecipeDocument.id(id),saved);
        rejects(t,()->session.export(id,source,format,dir,"test"),"duplicate save");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void structureExport(GameTestHelper t) throws java.io.IOException {
        var world = t.getLevel();
        var pos = t.absolutePos(new BlockPos(1,2,1));
        var block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("modular_machinery_reborn","machine_controller"));
        world.setBlockAndUpdate(pos,block.defaultBlockState());
        world.setBlockAndUpdate(pos.east(),Blocks.GOLD_BLOCK.defaultBlockState());
        var session = new ConstructSession();
        session.controller(pos);
        session.click(world,pos.east());
        session.draft = ConstructExport.prepare(world,session,"test");
        var preview = session.draft.content();
        t.assertTrue(ScreenLayout.previewOffset(0, 25, 12, 1) == 12
                && ScreenLayout.previewOffset(12, 25, 12, 1) == 13
                && ScreenLayout.previewOffset(13, 25, 12, 1) == 13
                && ScreenLayout.previewOffset(1, 25, 12, -1) == 0
                && ScreenLayout.previewOffset(0, 4, 12, 1) == 0, "preview page bounds");
        var dir = Files.createDirectories(java.nio.file.Path.of("s08-structures"));
        var options = session.options().json();
        options.addProperty("format","PATTERN_JSON");
        var changed = ConstructOptions.read(options);
        rejects(t,()->ConstructExport.save(world,session,dir,changed),"stale settings");
        world.setBlockAndUpdate(pos.east(),Blocks.DIAMOND_BLOCK.defaultBlockState());
        rejects(t,()->ConstructExport.save(world,session,dir,session.options()),"changed block");
        t.assertTrue(session.selection.size()==1 && session.draft!=null,"lost rejected selection");
        world.setBlockAndUpdate(pos.east(),Blocks.GOLD_BLOCK.defaultBlockState());
        var saved = ConstructExport.save(world,session,dir,session.options());
        t.assertTrue(Files.readString(saved).equals(preview) && session.selection.isEmpty(),"structure round trip");
        session.options(changed);
        session.click(world,pos.east());
        var pattern = ConstructExport.definition(world,session);
        t.assertTrue(pattern.has("pattern") && pattern.has("mapping") && !pattern.has("parts"),"character layout");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void canvasDirection(GameTestHelper t) {
        var root = RecipeDocument.create("mmcer_test:recovery");
        var item = RecipeDocument.requirement("item");
        item.addProperty("io-type","OUTPUT");
        var energy = RecipeDocument.requirement("energy");
        energy.addProperty("io-type","OuTpUt");
        energy.addProperty("energyPerTick",30);
        var rows = RecipeQuickEdit.array(root);
        rows.add(item);
        rows.add(energy);
        t.assertTrue(RecipeQuickEdit.visibleIndices(root,false).equals(List.of(1,2)), "output in input column");
        var edited = RecipeQuickEdit.overview(root,"2","10");
        var result = RecipeQuickEdit.array(edited);
        t.assertTrue(result.size()==4 && result.get(2).equals(energy)
                && result.get(3).getAsJsonObject().get("energyPerTick").getAsInt()==10, "output energy overwritten");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void recipeIdentity(GameTestHelper t) {
        rejects(t, () -> RecipeDocument.id(":stone"), "missing recipe namespace");
        t.assertTrue(RecipeDocument.id("pack:folder/stone").toString().equals("pack:folder/stone"), "nested recipe");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void constructIdentity(GameTestHelper t) {
        for (String id : List.of("", "pack:", ":stone", "pack:a//b", "pack:../test")) {
            var options = ConstructOptions.defaults().json();
            options.addProperty("machineId",id);
            rejects(t, () -> ConstructOptions.read(options), "bad machine ID "+id);
        }
        t.succeed();
    }
}
