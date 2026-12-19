package com.reborn.modularmachinery.block;

import com.reborn.modularmachinery.api.event.*;
import com.reborn.modularmachinery.recipe.MachineRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Drive full controller ticks synchronously so temporary recipe changes never escape this test. */
@GameTestHolder("modular_machinery_reborn")
@PrefixGameTestTemplate(false)
public final class FactoryLifecycleTest {
    private static BlockState block(String name) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("modular_machinery_reborn", name)).defaultBlockState();
    }

    private static final class Rig {
        final ServerLevel world;
        final BlockPos pos;
        final MachineControllerBlockEntity be;
        final int initial;
        Rig(GameTestHelper t, boolean factory, int index) {
            world = t.getLevel();
            pos = t.absolutePos(new BlockPos(1 + (index % 4) * 4, 2 + index / 4 * 3, 1));
            world.setBlockAndUpdate(pos.north(), block("upgrade_bus"));
            world.setBlockAndUpdate(pos.west(), block("item_input_hatch").setValue(MachineHatchBlock.ItemPort.SIZE, HatchTier.NORMAL));
            world.setBlockAndUpdate(pos.east(), block("item_output_hatch").setValue(MachineHatchBlock.ItemPort.SIZE, HatchTier.NORMAL));
            world.setBlockAndUpdate(pos.below(), block("energy_input_hatch").setValue(MachineHatchBlock.EnergyPort.SIZE, HatchTier.HUGE));
            world.setBlockAndUpdate(pos, block(factory ? "factory_controller" : "machine_controller")
                    .setValue(MachineControllerBlock.FACING, Direction.NORTH));
            be = (MachineControllerBlockEntity) world.getBlockEntity(pos);
            hatch(pos.below()).energyStorage().receiveEnergy(32000, false);
            initial = energy();
        }
        MachineHatchBlockEntity hatch(BlockPos p) { return (MachineHatchBlockEntity) world.getBlockEntity(p); }
        int energy() { return hatch(pos.below()).energyStorage().getEnergyStored(); }
        void feed(int slot, Item item, int count) {
            hatch(pos.west()).itemHandler().setStackInSlot(slot, new ItemStack(item,count));
        }
        int count(BlockPos p, Item item) {
            var h = hatch(p).itemHandler();
            int total = 0;
            for (int i=0;i<h.getSlots();i++) if (h.getStackInSlot(i).is(item)) total += h.getStackInSlot(i).getCount();
            return total;
        }
        int out(Item item) { return count(pos.east(),item); }
        int working() { return (int)be.factoryThreads().stream().filter(th -> th.isWorking()).count(); }
        void run(int ticks) {
            for (int i=0;i<ticks;i++) MachineControllerBlockEntity.tick(world,pos,be.getBlockState(),be);
        }
    }

    @GameTest(template="lightning_fixture")
    public static void removedDuringProcessing(GameTestHelper t) {
        Rig factory = new Rig(t,true,0), single = new Rig(t,false,1);
        var manager = factory.world.getRecipeManager();
        List<Recipe<?>> original = new ArrayList<>(manager.getRecipes());
        List<Recipe<?>> reduced = new ArrayList<>(original);
        reduced.removeIf(recipe -> recipe.getId().equals(new ResourceLocation("mmcer_test","glass")));
        try {
            for (Rig r : List.of(factory,single)) {
                r.feed(0,Items.SAND,8);
                r.run(50);
                t.assertTrue(r.count(r.pos.west(),Items.SAND)==4,"first batch not paid");
            }
            manager.replaceRecipes(reduced);
            for (Rig r : List.of(factory,single)) {
                r.run(180);
                t.assertTrue(r.out(Items.GLASS)==4 && r.count(r.pos.west(),Items.SAND)==4
                        && r.initial-r.energy()==800,"deleted recipe restarted or lost its paid batch");
            }
        } finally {
            manager.replaceRecipes(original);
        }
        for (Rig r : List.of(factory,single)) {
            r.run(200);
            t.assertTrue(r.out(Items.GLASS)==8 && r.initial-r.energy()==1600,"recipe not restored");
        }
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void changedRecipe(GameTestHelper t) {
        Rig rig = new Rig(t,true,0), ordinary = new Rig(t,false,1);
        var manager = rig.world.getRecipeManager();
        List<Recipe<?>> original = new ArrayList<>(manager.getRecipes());
        var id = new ResourceLocation("mmcer_test","glass");
        var glass = (MachineRecipe) manager.byKey(id).orElseThrow();
        List<Recipe<?>> changed = new ArrayList<>(original);
        changed.removeIf(recipe -> recipe.getId().equals(id));
        try {
            for (Rig r : List.of(rig,ordinary)) {
                r.feed(0,Items.SAND,1);
                r.run(50);
                t.assertTrue(r.be.hasPaidInputWork() && r.energy()<r.initial,"missing paid work");
            }
            manager.replaceRecipes(changed);
            for (Rig r : List.of(rig,ordinary)) {
                int paused = r.energy();
                r.be.load(r.be.saveWithoutMetadata());
                r.run(110);
                t.assertTrue(r.be.hasPaidInputWork() && r.energy()==paused && r.out(Items.GLASS)==0,"missing recipe lost work");
            }
            changed.add(new MachineRecipe(id,"mmcer_test:recovery","glass",10,glass.requirements(),4));
            manager.replaceRecipes(changed);
            for (Rig r : List.of(rig,ordinary)) {
                int paused = r.energy();
                r.be.load(r.be.saveWithoutMetadata());
                r.run(110);
                t.assertTrue(r.be.hasPaidInputWork() && r.energy()==paused && r.out(Items.GLASS)==0,"changed recipe resumed");
            }
        } finally {
            manager.replaceRecipes(original);
        }
        for (Rig r : List.of(rig,ordinary)) {
            r.run(150);
            t.assertTrue(r.out(Items.GLASS)==1 && r.initial-r.energy()==200 && !r.be.hasPaidInputWork(),"restore once");
        }
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void completionSnapshot(GameTestHelper t) {
        Rig factory = new Rig(t,true,0), single = new Rig(t,false,1);
        List<CompoundTag> snapshots = new ArrayList<>();
        Consumer<RecipeFinishEvent> normal = event -> {
            if (event.controller()==single.be) snapshots.add(single.be.saveWithoutMetadata());
        };
        Consumer<FactoryRecipeFinishEvent> threaded = event -> {
            if (event.controller()==factory.be) snapshots.add(factory.be.saveWithoutMetadata());
        };
        var bus = MachineEvents.bus();
        bus.addListener(normal);
        bus.addListener(threaded);
        try {
            for (Rig r : List.of(single,factory)) {
                snapshots.clear();
                r.feed(0,Items.SAND,1);
                r.run(150);
                t.assertTrue(snapshots.size()==1 && r.out(Items.GLASS)==1,"expected one finish event");
                r.be.load(snapshots.get(0));
                r.run(150);
                t.assertTrue(r.out(Items.GLASS)==1 && snapshots.size()==1 && !r.be.hasPaidInputWork(),"replayed output");
                t.assertTrue(r.initial-r.energy()==200,"replayed energy");
            }
        } finally {
            bus.unregister(normal);
            bus.unregister(threaded);
        }
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void shrinkWhilePaid(GameTestHelper t) {
        Rig r = new Rig(t,true,0);
        r.be.setExtraThreadCount(1);
        r.feed(0,Items.GRAVEL,8);
        r.feed(1,Items.SAND,8);
        r.run(50);
        t.assertTrue(r.working()==2,"expected two ordinary threads");
        t.assertTrue(r.be.factoryEngine().workingOrdinaryThreadCount()==2,"expected two active ordinary jobs");
        r.be.setExtraThreadCount(0);
        r.run(90);
        t.assertTrue(r.out(Items.GLASS)==4 && r.out(Items.FLINT)==4 && r.working()==1,"shrink interrupted a batch or restarted both");
        t.assertTrue(r.be.factoryEngine().workingOrdinaryThreadCount()==1,"idle slot counted as running");
        r.run(250);
        t.assertTrue(r.out(Items.GLASS)==8 && r.out(Items.FLINT)==8 && r.initial-r.energy()==3200,"wrong shrink totals");
        t.assertTrue(r.be.factoryEngine().workingOrdinaryThreadCount()==0,"finished slots counted as running");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void swapUpgrade(GameTestHelper t) {
        Rig r = new Rig(t,true,0);
        var bus = ((UpgradeBusBlockEntity)r.world.getBlockEntity(r.pos.north())).items();
        r.feed(0,Items.SAND,12);
        r.run(45);
        bus.setStackInSlot(0,new ItemStack(Items.IRON_NUGGET));
        r.run(75);
        t.assertTrue(r.out(Items.GLASS)==4 && r.initial-r.energy()==880,"energy change affected first batch: "+(r.initial-r.energy()));
        var wrench = ForgeRegistries.ITEMS.getValue(new ResourceLocation("modular_machinery_reborn","wrench"));
        bus.setStackInSlot(0,new ItemStack(wrench));
        r.run(100);
        t.assertTrue(r.out(Items.GLASS)==8 && r.initial-r.energy()==1360,"changed paid energy rate: "+(r.initial-r.energy()));
        r.run(35);
        t.assertTrue(r.out(Items.GLASS)==12 && r.initial-r.energy()==1600,"speed change not applied to next batch");
        t.succeed();
    }

    @GameTest(template="lightning_fixture", batch="factory_load", timeoutTicks=700)
    public static void hundredFactories(GameTestHelper t) {
        List<Rig> rigs = new ArrayList<>();
        for (int i=0;i<100;i++) {
            Rig r = new Rig(t,true,i);
            r.feed(0,Items.SAND,16);
            r.feed(1,Items.COBBLESTONE,16);
            rigs.add(r);
        }
        t.runAtTickTime(60, () -> {
            long concurrent = rigs.stream().flatMap(r -> r.be.factoryThreads().stream())
                    .filter(th -> th.isWorking() && th.parallelism()==4).count();
            t.assertTrue(concurrent==200, "active four-way threads: "+concurrent);
        });
        t.runAtTickTime(530, () -> {
            for (Rig r : rigs) {
                t.assertTrue(r.out(Items.GLASS)==16 && r.out(Items.STONE)==16 && !r.be.hasPaidInputWork(),
                        "incorrect production at "+r.pos);
                t.assertTrue(r.initial-r.energy()==6400 && r.count(r.pos.west(),Items.SAND)==0
                        && r.count(r.pos.west(),Items.COBBLESTONE)==0,"input/energy mismatch at "+r.pos);
            }
            System.out.println("Factory load: 100 controllers, 200 threads x 4, 3200 outputs, 640000 FE");
            t.succeed();
        });
    }
}
