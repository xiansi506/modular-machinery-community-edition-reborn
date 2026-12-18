package com.reborn.modularmachinery.client.jei;

import com.reborn.modularmachinery.ModularMachineryReborn;
import com.reborn.modularmachinery.block.ModBlocks;
import com.reborn.modularmachinery.client.preview.PreviewJeiActions;
import com.reborn.modularmachinery.item.BlueprintItem;
import com.reborn.modularmachinery.item.ModItems;
import com.reborn.modularmachinery.machine.MachineDefinition;
import com.reborn.modularmachinery.machine.MachineRegistry;
import com.reborn.modularmachinery.recipe.MachineRecipe;
import com.reborn.modularmachinery.recipe.ModRecipeTypes;
import com.reborn.modularmachinery.recipe.RecipeOrder;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JEI registration for this mod, reproducing the original's {@code ModIntegrationJEI} shape: <b>one recipe
 * category per machine</b>, titled with that machine's localized name, each with its own recipe type and its own
 * catalysts.
 *
 * <p>The original did exactly this. {@code ModIntegrationJEI#registerCategories} looped over
 * {@code MachineRegistry.getRegistry()} and added a {@code CategoryDynamicRecipe} per machine;
 * {@code #register} gave each machine its recipes under
 * {@code "modularmachinery.recipes." + machine.getRegistryName().getPath()}; and each machine's own controller
 * block, plus a blueprint bound to it, became that category's catalysts.
 *
 * <p><b>Why this is possible in JEI 15.49, contrary to what 0.16.2 assumed.</b> A category's identity is fixed
 * when the plugin's {@code registerCategories} runs, but that does not happen at mod-construction or plugin
 * discovery time. {@code mezz.jei.forge.startup.StartEventObserver} holds a {@code LISTENING} state and only
 * transitions to {@code JEI_STARTED} -- which runs {@code startRunnable}, i.e. {@code JeiStarter#start()} then
 * {@code PluginLoader.createRecipeCategories} then this method -- from a
 * {@code ClientPlayerNetworkEvent.LoggingIn}, and when {@code shouldWaitForRecipes()} is true, only once the
 * matching {@code RecipesUpdatedEvent} has also arrived. Both come far later than the resource reload that fills
 * {@link MachineRegistry} through {@code MachineLoader}. A game log confirms the ordering in practice: this mod
 * logged {@code Loaded 1 machine definition(s)} at 00:18:54 and JEI's plugin loading ran at 00:19:01.
 */
@JeiPlugin
public final class ModularMachineryJeiPlugin implements IModPlugin {

    /**
     * One recipe type per machine, keyed by the machine's registry name.
     *
     * <p>Cached rather than created per call because JEI re-runs the whole plugin pipeline on every recipe update
     * (the {@code restart()} path in {@code StartEventObserver}), and the {@link RecipeType} is what ties a
     * category to its recipes and to its catalysts; handing JEI a fresh equal-but-distinct object each time would
     * be needless churn.
     */
    private static final Map<ResourceLocation, RecipeType<MachineRecipe>> RECIPE_TYPES = new ConcurrentHashMap<>();

    /** The recipe type of one machine; also the id JEI records for that category in its own config files. */
    static RecipeType<MachineRecipe> typeFor(ResourceLocation machineId) {
        return RECIPE_TYPES.computeIfAbsent(machineId, id -> new RecipeType<>(id, MachineRecipe.class));
    }

    /**
     * The machines this JEI start is registering, fixed by {@link #registerCategories}.
     *
     * <p>Held in a field rather than recomputed per callback so that the three callbacks cannot disagree. JEI
     * refuses a recipe whose type has no registered category ({@code RecipeTypeDataMap}: "A recipe category must
     * be registered in order to use this recipe type"), which a client whose machine recipes arrived between two
     * of the calls could otherwise trigger.
     */
    private List<MachineGroup> groups;

    /** One machine, its definition when the client has one, and every recipe of it JEI should be given. */
    private record MachineGroup(ResourceLocation id, MachineDefinition machine, List<MachineRecipe> recipes) {
    }

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(ModularMachineryReborn.MOD_ID, "jei_plugin");
    }

    /**
     * E2（0.101.0）：把运行时交给预览材料格查询桥——蓝图预览屏的材料格用它做左键/右键与 R/U
     * （旧版 {@code SlotItemVirtualJEI} 的对应物；桥在 {@code client/preview/PreviewJeiActions}，
     * 只在 JEI 在场时被类加载）。插件类本身只被 JEI 加载，这里引用 JEI 类型是安全的。
     */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        PreviewJeiActions.onRuntimeAvailable(runtime);
    }

    /**
     * JEI 关闭/重启时清空预览材料格的查询桥（{@code onRuntimeUnavailable} 的默认实现不会替本模组清理），
     * 否则桥会继续把 R/U 与鼠标查询发往已经失效的旧运行时。再次 available 会覆盖回有效引用。
     */
    @Override
    public void onRuntimeUnavailable() {
        PreviewJeiActions.onRuntimeUnavailable();
    }

    /**
     * A blueprint is machine-specific: the original registered a subtype interpreter returning the machine's
     * registry name ({@code ModIntegrationJEI#registerItemSubtypes}), which is what makes "click this machine's
     * blueprint to see its recipes" work.
     *
     * <p>P10-20（0.121.34）: that interpreter returns <b>only the bound machine id</b>, like the original —
     * the previous {@code useNbtForSubtypes} made the whole tag part of the identity, so renaming the same
     * machine's blueprint (or any unrelated tag) silently dropped it from its own processing category. Blank
     * blueprints, missing machine keys and malformed ids share one "no subtype" bucket; a well-formed but
     * unregistered id forms its own bucket and never lands on a valid machine. The interpreter only reads the
     * stack; the real item NBT is never modified.
     */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ModItems.BLUEPRINT.get(),
                (mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter<ItemStack>) (stack, context) -> {
                    ResourceLocation machineId = BlueprintItem.machineOf(stack);
                    return machineId == null
                            ? mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter.NONE
                            : machineId.toString();
                });
    }

    @Override
    public void registerGuiHandlers(mezz.jei.api.registration.IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(com.reborn.modularmachinery.client.RecipeEditorScreen.class,new RecipeEditorGhostHandler());
        registration.addGuiScreenHandler(com.reborn.modularmachinery.client.RecipeEditorScreen.class,screen -> {
            screen.prepareJeiLayout();
            // JEI may cache this before Screen.init assigns width and height.
            int width=screen.width>0?screen.width:net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledWidth();
            int height=screen.height>0?screen.height:net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledHeight();
            var area=com.reborn.modularmachinery.client.RecipeEditorScreen.editorArea(width,height,true);
            return new mezz.jei.api.gui.handlers.IGuiProperties() {
            public Class<? extends net.minecraft.client.gui.screens.Screen> getScreenClass(){return screen.getClass();}
            public int getGuiLeft(){return area.getX();}
            public int getGuiTop(){return 0;}
            public int getGuiXSize(){return area.getWidth();}
            public int getGuiYSize(){return area.getHeight();}
            public int getScreenWidth(){return width;}
            public int getScreenHeight(){return height;}
            };
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new StructurePreviewCategory(helper));

        // Recomputed on every JEI start and never reused: JEI runs the whole plugin pipeline again after a recipe
        // update, and by then the machine registry the previous list was built from may have been replaced. This
        // callback is always the first of the three, which is what fixes the list the other two consume.
        this.groups = collectGroups();

        // One category per machine, titled with the machine's localized name -- the original's loop.
        for (MachineGroup group : this.groups) {
            registration.addRecipeCategories(
                    new MachineRecipeCategory(helper, group.id(), group.machine(), group.recipes()));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level == null) {
            return;
        }

        // One structure preview per loaded machine. The registry is filled from the server's reload, so on a
        // dedicated-server client it is empty and this category simply has nothing to show.
        List<MachineDefinition> machines = List.copyOf(MachineRegistry.clientAll());
        if (!machines.isEmpty()) {
            registration.addRecipes(StructurePreviewCategory.TYPE, machines);
        }

        // The per-machine categories come from registerCategories, which JEI always runs first. If it somehow
        // did not, adding a recipe for a type JEI has no category for is a hard error, so nothing is added.
        if (this.groups == null) {
            return;
        }
        for (MachineGroup group : this.groups) {
            if (!group.recipes().isEmpty()) {
                registration.addRecipes(typeFor(group.id()), group.recipes());
            }
        }
    }

    /**
     * Catalysts, per machine, as the original had them: that machine's own controller, and a blueprint bound to
     * it. The original's generic controller was a catalyst for the <b>structure preview</b> category only, and
     * that is kept here.
     *
     * <p>One honest difference: a machine declared by a data pack alone has no controller block of its own, and
     * the generic controller really can form it, so the generic controller stands in as that machine's catalyst
     * rather than leaving its recipes with no way in.
     */
    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (RegistryObject<Item> controller : ModBlocks.controllerItems()) {
            registration.addRecipeCatalyst(new ItemStack(controller.get()), StructurePreviewCategory.TYPE);
        }
        registration.addRecipeCatalyst(new ItemStack(ModItems.BLUEPRINT.get()), StructurePreviewCategory.TYPE);

        if (this.groups == null) {
            return;
        }
        for (MachineGroup group : this.groups) {
            RecipeType<MachineRecipe> type = typeFor(group.id());
            registration.addRecipeCatalyst(new ItemStack(ModBlocks.controllerItemFor(group.id())), type);
            // A blueprint bound to this machine, as the original registered one per machine
            // (ItemBlueprint.setAssociatedMachine(stack, machine)); registerItemSubtypes keeps them distinct.
            registration.addRecipeCatalyst(BlueprintItem.forMachine(ModItems.BLUEPRINT.get(), group.id()), type);
        }
    }

    /**
     * The machines JEI gets a category for, in registry order, each with its own recipes.
     *
     * <p>Two sources, because a client may have only one of them: {@link MachineRegistry}, which
     * {@code MachineLoader} fills from the config directory and the data pack, and the machine names carried by
     * the recipes the server synced. A dedicated-server client has no machine definitions at all, so without the
     * second source it would get no machine recipe pages whatsoever.
     */
    private static List<MachineGroup> collectGroups() {
        Map<ResourceLocation, MachineDefinition> definitions = new LinkedHashMap<>();
        for (MachineDefinition machine : MachineRegistry.clientAll()) {
            definitions.put(machine.id(), machine);
        }

        Map<ResourceLocation, List<MachineRecipe>> byMachine = new LinkedHashMap<>();
        for (MachineRecipe recipe : machineRecipes()) {
            // A recipe may belong to several machines; each owner gets its own JEI category entry.
            for (ResourceLocation machineId : recipe.machineIds()) {
                byMachine.computeIfAbsent(machineId, id -> new ArrayList<>()).add(recipe);
            }
        }

        List<MachineGroup> groups = new ArrayList<>(definitions.size() + byMachine.size());
        for (Map.Entry<ResourceLocation, MachineDefinition> entry : definitions.entrySet()) {
            groups.add(new MachineGroup(entry.getKey(), entry.getValue(),
                    List.copyOf(byMachine.getOrDefault(entry.getKey(), List.of()))));
        }
        for (Map.Entry<ResourceLocation, List<MachineRecipe>> entry : byMachine.entrySet()) {
            if (!definitions.containsKey(entry.getKey())) {
                groups.add(new MachineGroup(entry.getKey(), null, List.copyOf(entry.getValue())));
            }
        }
        return groups;
    }

    private static List<MachineRecipe> machineRecipes() {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return List.of();
        }
        // JEI 是玩家判断"为什么选了那条配方"的窗口：显示顺序必须等于控制器实际尝试的顺序。
        return RecipeOrder.sorted(level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.MACHINE.get()));
    }
}
