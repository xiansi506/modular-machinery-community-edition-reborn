package com.reborn.modularmachinery.block;

import com.reborn.modularmachinery.api.event.*;
import com.reborn.modularmachinery.recipe.MachineRecipe;
import com.reborn.modularmachinery.recipe.FluidRequirement;
import com.reborn.modularmachinery.recipe.IOType;
import com.reborn.modularmachinery.recipe.RecipeModifiers;
import com.reborn.modularmachinery.machine.HatchCollection;
import com.reborn.modularmachinery.recipe.ResourceTransaction;
import com.reborn.modularmachinery.magic.StoredBalance;
import net.minecraftforge.items.ItemStackHandler;
import com.reborn.modularmachinery.energy.LongEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraft.world.level.material.Fluids;
import com.reborn.modularmachinery.compat.ModCompat;
import com.reborn.modularmachinery.compat.mekanism.MekanismModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.commands.CommandSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.phys.Vec3;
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

    @GameTest(template="lightning_fixture")
    public static void fullBeforePayment(GameTestHelper t) {
        for (boolean factory : new boolean[]{false,true}) {
            Rig r = new Rig(t, factory, factory ? 1 : 0);
            var out = r.hatch(r.pos.east()).itemHandler();
            for (int i=0; i<out.getSlots(); i++) out.setStackInSlot(i,new ItemStack(Items.DIRT,64));
            r.feed(0,Items.SAND,1);
            r.run(160);
            t.assertTrue(!r.be.hasPaidInputWork() && r.energy()==r.initial
                    && r.count(r.pos.west(),Items.SAND)==1, "preblocked item paid, factory="+factory);
            out.setStackInSlot(0,ItemStack.EMPTY);
            r.run(180);
            t.assertTrue(r.out(Items.GLASS)==1 && r.initial-r.energy()==200, "item recovery, factory="+factory);
        }
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void fluidAdmission(GameTestHelper t) {
        var tank = new net.minecraftforge.fluids.capability.templates.FluidTank(2000);
        tank.fill(new FluidStack(Fluids.WATER,1500), FluidAction.EXECUTE);
        var ports = HatchCollection.builder().addFluidHandler(tank,false).build();
        var id = new ResourceLocation("tutorial","admission");
        var water = new FluidStack(Fluids.WATER,500);
        var a = new FluidRequirement(IOType.OUTPUT,water,500,1F,false);
        var b = new FluidRequirement(IOType.OUTPUT,water,500,1F,false);
        var recipe = new MachineRecipe(id,"tutorial:base_normal","admission",100,List.of(a,b));
        t.assertTrue(!recipe.canStart(ports) && !recipe.prepareStart(ports,RecipeModifiers.EMPTY).feasible()
                && !recipe.start(ports,t.getLevel().random)
                && FluidRequirement.FAILURE_FLUID_OUTPUT_SPACE.equals(recipe.startFailure(ports,RecipeModifiers.EMPTY))
                && tank.getFluidAmount()==1500,"combined fluid outputs overbooked");
        var options = new com.google.gson.JsonObject();
        options.addProperty("ignore-output-check",true);
        b.setScriptOptions(options);
        t.assertTrue(recipe.canStart(ports),"ignored output blocked admission");
        b.setScriptOptions(new com.google.gson.JsonObject());
        tank.drain(500,FluidAction.EXECUTE);
        t.assertTrue(recipe.canStart(ports) && tank.getFluidAmount()==1000,"exact fit changed tank");
        recipe.setParallelism(2);
        t.assertTrue(!recipe.canStart(ports),"parallel outputs overbooked");
        var chance = new FluidRequirement(IOType.OUTPUT,water,2000,0.5F,false);
        t.assertTrue(new MachineRecipe(id,"tutorial:base_normal","chance",100,List.of(chance)).canStart(ports),
                "chance output changed start behavior");
        t.succeed();
    }
    @GameTest(template="lightning_fixture")
    public static void deferredLockOwnership(GameTestHelper t) {
        for (boolean factory : new boolean[]{false,true}) {
            var state = block(factory ? "factory_controller" : "machine_controller");
            var fresh = new MachineControllerBlockEntity(BlockPos.ZERO,state);
            var restored = new MachineControllerBlockEntity(BlockPos.ZERO,state);
            restored.load(fresh.saveWithoutMetadata());
            t.assertTrue(!restored.hasPaidInputWork(), "idle load retained provider lock");
            var rig = new Rig(t,factory,factory ? 1 : 0);
            rig.feed(0, Items.SAND, 1);
            rig.run(45);
            restored.load(rig.be.saveWithoutMetadata());
            t.assertTrue(restored.hasPaidInputWork(), "paid job lost provider lock");
        }
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void reducedEnergyCapacity(GameTestHelper t) {
        var rig = new Rig(t,false,0);
        var hatch = rig.hatch(rig.pos.below());
        var buffer = (LongEnergyStorage)hatch.energyStorage();
        long capacity = buffer.getMaxEnergyStoredL();
        var saved = hatch.saveWithoutMetadata();
        saved.putLong("energy", capacity + 50);
        hatch.load(saved);
        t.assertTrue(buffer.getEnergyStoredL()==capacity+50, "reload truncated energy");
        t.assertTrue(buffer.receiveEnergyL(1,true)==0 && buffer.modify(10)==0, "overfull accepted FE");
        var tx = new ResourceTransaction();
        t.assertTrue(tx.energy(buffer).extractEnergy(25,false)==25, "overfull failed to extract");
        tx.record(() -> false);
        t.assertTrue(!tx.commit() && buffer.getEnergyStoredL()==capacity+50, "refund truncated FE");
        buffer.extractEnergyL(51,false);
        t.assertTrue(buffer.receiveEnergyL(5,false)==1 && buffer.getEnergyStoredL()==capacity, "capacity not enforced");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void meFluidPersistence(GameTestHelper t) {
        int[] changes = {0};
        var tanks = new MeFluidTanks(() -> changes[0]++);
        var fill = new ResourceTransaction();
        var water = new FluidStack(Fluids.WATER, 9000);
        t.assertTrue(fill.fluids(tanks).fill(water,FluidAction.EXECUTE)==9000
                && changes[0]==0 && tanks.getFluidInTank(0).isEmpty(), "planning mutated real tanks");
        t.assertTrue(fill.commit() && changes[0]>0, "recipe did not mark fluid output for saving");
        var before = tanks.serializeNBT();
        var failed = new ResourceTransaction();
        failed.fluids(tanks).drain(8500,FluidAction.EXECUTE);
        failed.record(() -> false);
        t.assertTrue(!failed.commit() && before.equals(tanks.serializeNBT()), "rollback changed tank distribution");
        changes[0]=0;
        var drain = new ResourceTransaction();
        t.assertTrue(drain.fluids(tanks).drain(8500,FluidAction.EXECUTE).getAmount()==8500
                && changes[0]==0 && drain.commit() && changes[0]>0, "input drain not saved");
        var restored = new MeFluidTanks();
        restored.deserializeNBT(tanks.serializeNBT());
        t.assertTrue(restored.drain(9000,FluidAction.EXECUTE).getAmount()==500
                && restored.drain(9000,FluidAction.EXECUTE).isEmpty(), "reload lost or repeated fluid");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void reducedMagicCapacity(GameTestHelper t) {
        double old = StoredBalance.saved(150.25);
        t.assertTrue(old==150.25 && StoredBalance.transfer(old,180,100)==old, "overfull magic insertion");
        t.assertTrue(StoredBalance.transfer(old,140,100)==140, "partial drain discarded overflow");
        t.assertTrue(StoredBalance.transfer(90,120,100)==100 && StoredBalance.transfer(5,3,0)==3,
                "reduced capacity was ignored");
        t.assertTrue(StoredBalance.saved(-1)==0 && StoredBalance.saved(Double.NaN)==0
                && StoredBalance.saved(Double.POSITIVE_INFINITY)==0, "invalid stored value");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void itemTransferLimits(GameTestHelper t) {
        var allowed = new ItemStackHandler(2) {
            @Override public int getSlotLimit(int slot) { return 3; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return slot==1; }
        };
        var source = new ItemStackHandler(1);
        source.setStackInSlot(0, new ItemStack(Items.STONE, 8));
        t.assertTrue(!HatchAutoIo.pull(source,source) && !HatchAutoIo.push(source,source)
                && source.getStackInSlot(0).getCount()==8, "self transfer mutated a stack");
        t.assertTrue(HatchAutoIo.pull(source,allowed) && allowed.getStackInSlot(0).isEmpty()
                && allowed.getStackInSlot(1).getCount()==3 && source.getStackInSlot(0).getCount()==5,
                "pull ignored filter or slot limit");
        t.assertTrue(!HatchAutoIo.pull(source,allowed) && HatchAutoIo.push(allowed,source)
                && source.getStackInSlot(0).getCount()==8 && allowed.getStackInSlot(1).isEmpty(), "round trip lost items");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void failedMultiResourceCommit(GameTestHelper t) {
        var items = new ResourceTransaction.NativeItems(2);
        items.setStackInSlot(0,new ItemStack(Items.SAND,4));
        var energy = new LongEnergyStorage(100,100,100,()->{});
        energy.setStored(100);
        var tanks = new MeFluidTanks();
        for (boolean throwing : new boolean[]{false,true}) {
            var tx = new ResourceTransaction();
            tx.items(items).extractItem(0,2,false);
            tx.energy(energy).extractEnergy(25,false);
            tx.fluids(tanks).fill(new FluidStack(Fluids.WATER,500),FluidAction.EXECUTE);
            tx.items(items).insertItem(1,new ItemStack(Items.GLASS,2),false);
            var failure = new IllegalStateException("test interruption");
            tx.record(() -> { if (throwing) throw failure; return false; });
            try {
                boolean committed = tx.commit();
                t.assertTrue(!throwing && !committed, "failed operation accepted");
            } catch (IllegalStateException ex) {
                if (!throwing || ex!=failure) throw ex;
            }
            t.assertTrue(items.getStackInSlot(0).getCount()==4 && items.getStackInSlot(1).isEmpty()
                    && energy.getEnergyStoredL()==100 && tanks.getFluidInTank(0).isEmpty(), "partial commit leaked");
        }
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void nestedDropCallback(GameTestHelper t) {
        var inventory = new ItemStackHandler(2);
        inventory.setStackInSlot(0,new ItemStack(Items.STONE,3));
        inventory.setStackInSlot(1,new ItemStack(Items.SAND,2));
        var drops = new ArrayList<ItemStack>();
        ItemStackDrops.clearInto(inventory, stack -> {
            drops.add(stack);
            if (drops.size()==1) {
                t.assertTrue(inventory.getStackInSlot(0).isEmpty(), "drop still available for extraction");
                ItemStackDrops.clearInto(inventory,drops::add);
            }
        });
        t.assertTrue(drops.size()==2 && drops.get(0).is(Items.STONE) && drops.get(0).getCount()==3
                && drops.get(1).is(Items.SAND) && drops.get(1).getCount()==2
                && ItemStackDrops.clearInto(inventory,drops::add)==0, "duplicate spill on nested removal");
        t.succeed();
    }

    private static final class Rig {
        final ServerLevel world;
        final BlockPos pos;
        final MachineControllerBlockEntity be;
        final int initial;
        Rig(GameTestHelper t, boolean factory, int index) {
            this(t, factory, index, 32000);
        }
        Rig(GameTestHelper t, boolean factory, int index, int supply) {
            world = t.getLevel();
            pos = t.absolutePos(new BlockPos(1 + (index % 4) * 4, 2 + index / 4 * 3, 1));
            world.setBlockAndUpdate(pos.north(), block("upgrade_bus"));
            world.setBlockAndUpdate(pos.west(), block("item_input_hatch").setValue(MachineHatchBlock.ItemPort.SIZE, HatchTier.NORMAL));
            world.setBlockAndUpdate(pos.east(), block("item_output_hatch").setValue(MachineHatchBlock.ItemPort.SIZE, HatchTier.NORMAL));
            world.setBlockAndUpdate(pos.below(), block("energy_input_hatch").setValue(MachineHatchBlock.EnergyPort.SIZE, HatchTier.HUGE));
            world.setBlockAndUpdate(pos, block(factory ? "factory_controller" : "machine_controller")
                    .setValue(MachineControllerBlock.FACING, Direction.NORTH));
            be = (MachineControllerBlockEntity) world.getBlockEntity(pos);
            hatch(pos.below()).energyStorage().receiveEnergy(supply, false);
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
    public static void diagnoseWithoutOptionalMods(GameTestHelper t) {
        Rig r = new Rig(t,true,0);
        r.run(30);
        var lines = diagnose(t,r);
        String section = MekanismModule.installed() ? "gas_restore" : "gas_skipped";
        t.assertTrue(lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents tr
                && tr.getKey().endsWith(".diagnose."+section)), "wrong optional gas diagnostic");
        t.assertTrue(lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents tr
                && tr.getKey().endsWith(".diagnose.recipe_summary")), "diagnosis stopped before recipe summary");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void optionalModuleBoundaries(GameTestHelper t) {
        for (var module : ModCompat.knownModules()) {
            String dependency = module.requiresModid();
            if (dependency != null && !net.minecraftforge.fml.ModList.get().isLoaded(dependency)) {
                t.assertTrue(!ModCompat.registered().containsKey(module.id()),"registered without "+dependency);
            }
        }
        if (!MekanismModule.installed()) {
            Rig rig = new Rig(t,false,0);
            var hatch = rig.hatch(rig.pos.west());
            t.assertTrue(!MekanismModule.gasPortReady() && MekanismModule.gasRestoreCounters().isEmpty()
                    && MekanismModule.describeGasPort(hatch)==null && MekanismModule.describeGasInserts(hatch)==null
                    && MekanismModule.menuGas(hatch)==null && MekanismModule.gasTooltip(hatch)==null
                    && MekanismModule.gasDisplayName("mekanism:oxygen")==null
                    && MekanismModule.gasTint("mekanism:oxygen")==0x9E9E9E,"absent Mekanism fallback");
        }
        if (!net.minecraftforge.fml.ModList.get().isLoaded("jade")) {
            Rig ordinary = new Rig(t,false,1);
            ordinary.run(30);
            var messages = diagnose(t,ordinary);
            t.assertTrue(messages.stream().noneMatch(line -> line.getContents() instanceof TranslatableContents tr
                    && tr.getKey().endsWith(".diagnose.no_tagged_positions")), "false alarm on static structure");
            t.assertTrue(messages.stream().noneMatch(line -> line.getContents() instanceof TranslatableContents tr
                    && tr.getKey().endsWith(".diagnose.jade_replacer")), "Jade tooltip loaded without Jade");
            t.assertTrue(messages.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents tr
                    && tr.getKey().endsWith(".diagnose.section_fluid")), "Forge fluid checks skipped");
        }
        t.succeed();
    }

    private static List<Component> diagnose(GameTestHelper t, Rig r) {
        List<Component> lines = new ArrayList<>();
        CommandSource sink = new CommandSource() {
            public void sendSystemMessage(Component message) { lines.add(message); }
            public boolean acceptsSuccess() { return true; }
            public boolean acceptsFailure() { return true; }
            public boolean shouldInformAdmins() { return false; }
        };
        var server = r.world.getServer();
        var source = server.createCommandSourceStack().withSource(sink).withLevel(r.world)
                .withPosition(Vec3.atCenterOf(r.pos));
        int result = server.getCommands().performPrefixedCommand(source,"mm-diagnose");
        t.assertTrue(result==1, "diagnosis failed: "+lines);
        return lines;
    }

    @GameTest(template="lightning_fixture")
    public static void idleLockReload(GameTestHelper t) {
        Rig r = new Rig(t,false,0);
        r.run(30);
        var lock = new ResourceLocation("mmcer_test","glass");
        t.assertTrue(r.be.setLockedRecipe(lock),"lock rejected");
        r.feed(0,Items.COBBLESTONE,4);
        for (int i=0;i<2;i++) {
            r.be.load(r.be.saveWithoutMetadata());
            r.run(130);
            t.assertTrue(lock.equals(r.be.lockedRecipe()) && r.energy()==r.initial
                    && r.count(r.pos.west(),Items.COBBLESTONE)==4,"idle lock lost on load");
        }
        t.assertTrue(r.be.setLockedRecipe(null),"unlock failed");
        r.run(180);
        t.assertTrue(r.out(Items.STONE)==4 && r.initial-r.energy()==800,"unlock totals");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void legacyWithoutDefinition(GameTestHelper t) {
        for (Rig r : List.of(new Rig(t,false,0),new Rig(t,true,1))) {
            r.feed(0,Items.SAND,1);
            r.run(50);
            int paused = r.energy();
            CompoundTag original = r.be.saveWithoutMetadata();
            CompoundTag legacy = original.copy();
            CompoundTag entry = legacy.contains("activeRecipe") ? legacy
                    : legacy.getList("threadList",CompoundTag.TAG_COMPOUND).getCompound(0);
            t.assertTrue(entry.getCompound("scriptExecution").contains("definition"),"missing test fingerprint");
            entry.getCompound("scriptExecution").remove("definition");
            r.be.load(legacy);
            for (int i=0;i<2;i++) {
                r.run(150);
                var update = r.be.getUpdateTag();
                t.assertTrue(r.be.pausedReason()!=null && update.getBoolean("resumeLegacy")
                        && "mmcer_test:glass".equals(update.getString("resumeRecipe"))
                        && r.be.hasPaidInputWork() && r.energy()==paused && r.out(Items.GLASS)==0,
                        "unverifiable paid job resumed or missing warning");
                var data = new CompoundTag();
                r.be.writeJadeProgress(data);
                if (legacy.contains("activeRecipe"))
                    t.assertTrue(!data.contains("heldJobs") && data.getInt("progress")>0, "ordinary pause "+data);
                r.be.load(r.be.saveWithoutMetadata());
            }
            r.be.load(original);
            r.run(150);
            t.assertTrue(r.out(Items.GLASS)==1 && r.initial-r.energy()==200 && r.be.pausedReason()==null,
                    "verified backup failed to resume");
        }
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void mixedFactoryRestore(GameTestHelper t) {
        Rig r = new Rig(t,true,0);
        r.feed(0,Items.SAND,1);
        r.feed(1,Items.COBBLESTONE,1);
        r.run(50);
        t.assertTrue(r.working()==2,"need both core and ordinary jobs");
        var mirror = new MachineControllerBlockEntity(r.pos, r.be.getBlockState());
        int paused = r.energy();
        var manager = r.world.getRecipeManager();
        var original = new ArrayList<Recipe<?>>(manager.getRecipes());
        try {
            CompoundTag snapshot = r.be.saveWithoutMetadata();
            for (String name : List.of("glass","stone")) {
                var id = new ResourceLocation("mmcer_test",name);
                var reduced = new ArrayList<>(original);
                reduced.removeIf(recipe -> recipe.getId().equals(id));
                manager.replaceRecipes(reduced);
                r.be.load(snapshot);
                r.run(160);
                var update = r.be.getUpdateTag();
                t.assertTrue(update.getBoolean("resumeMissing") && id.toString().equals(update.getString("resumeRecipe"))
                        && r.be.pausedReason()!=null && r.be.pausedReason().getString().contains(id.toString()),
                        "wrong missing recipe in diagnostic: "+r.be.pausedReason());
                var details = new CompoundTag();
                r.be.writePauseDetails(details);
                t.assertTrue(details.getInt("heldJobs")==2 && id.toString().equals(details.getString("pausedId"))
                        && details.getInt("progress")>0 && details.getInt("maxProgress")==100
                        && details.getString("pausedReason").equals("missing"), "Jade paused details "+details);
                mirror.load(update);
                var report = diagnose(t,r);
                t.assertTrue(report.get(report.size()-1).equals(r.be.pausedReason()),
                        "diagnosis omitted the paused recipe");
                t.assertTrue(mirror.pausedReason()!=null && mirror.pausedReason().getString().contains(id.toString()),
                        "block update lost the first blocked recipe ID");
                t.assertTrue(r.energy()==paused && r.out(Items.GLASS)==0 && r.out(Items.STONE)==0,
                        "partially restored a paid snapshot");
                snapshot = r.be.saveWithoutMetadata();
                t.assertTrue(!snapshot.contains("resumeRecipe"),"transient message persisted");
            }
        } finally {
            manager.replaceRecipes(original);
        }
        r.run(200);
        t.assertTrue(r.out(Items.GLASS)==1 && r.out(Items.STONE)==1 && r.initial-r.energy()==400
                && r.be.pausedReason()==null && !r.be.getUpdateTag().contains("resumeRecipe"),
                "mixed restore duplicated, lost, or left a stale diagnostic");
        mirror.load(r.be.getUpdateTag());
        t.assertTrue(mirror.pausedReason()==null,"stale paused message on block update");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void ordinaryPowerWait(GameTestHelper t) {
        Rig r = new Rig(t,false,0,100);
        r.feed(0,Items.SAND,1);
        r.run(150);
        var data = new CompoundTag();
        r.be.writeJadeProgress(data);
        t.assertTrue(MachineControllerBlockEntity.POWER_WAIT.equals(r.be.startFailureKey())
                && data.getInt("progress")==50 && data.getInt("maxProgress")==100
                && r.energy()==0 && r.out(Items.GLASS)==0, "missing power pause "+data);
        t.assertTrue(diagnose(t,r).stream().anyMatch(c -> c.getContents() instanceof
                net.minecraft.network.chat.contents.TranslatableContents tr
                && MachineControllerBlockEntity.POWER_WAIT.equals(tr.getKey())), "missing power diagnostic");
        r.hatch(r.pos.below()).energyStorage().receiveEnergy(100,false);
        r.run(150);
        t.assertTrue(r.out(Items.GLASS)==1 && r.energy()==0
                && !MachineControllerBlockEntity.POWER_WAIT.equals(r.be.startFailureKey()), "power recovery");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void ordinaryOutputWait(GameTestHelper t) {
        Rig r = new Rig(t,false,0);
        r.feed(0,Items.SAND,1);
        r.run(45);
        var handler = r.hatch(r.pos.east()).itemHandler();
        for (int i=0;i<handler.getSlots();i++) handler.setStackInSlot(i,new ItemStack(Items.DIRT,64));
        r.run(120);
        int paused = r.energy();
        r.run(60);
        t.assertTrue(r.be.progress()==99 && paused==r.energy()
                && MachineControllerBlockEntity.FINISH_BLOCKED.equals(r.be.startFailureKey()), "ordinary wait");
        handler.setStackInSlot(0,ItemStack.EMPTY);
        r.run(80);
        t.assertTrue(r.out(Items.GLASS)==1 && r.initial-r.energy()==200
                && !MachineControllerBlockEntity.FINISH_BLOCKED.equals(r.be.startFailureKey()), "ordinary unblock");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void blockedOutputRepair(GameTestHelper t) {
        Rig r = new Rig(t,true,0);
        r.feed(0,Items.SAND,4);
        r.run(45);
        var state = r.world.getBlockState(r.pos.east());
        var output = r.hatch(r.pos.east()).itemHandler();
        for (int i=0;i<output.getSlots();i++) output.setStackInSlot(i,new ItemStack(Items.DIRT,64));
        r.run(120);
        t.assertTrue(r.be.hasPaidInputWork() && r.out(Items.GLASS)==0,"expected blocked paid job");
        int paused = r.energy();
        t.assertTrue(MachineControllerBlockEntity.THREAD_BLOCKED.equals(r.be.startFailureKey()),"missing factory blockage");
        r.run(60);
        var data = new CompoundTag();
        r.be.writeJadeProgress(data);
        t.assertTrue(data.getInt("progress")==99 && data.getInt("maxProgress")==100
                && r.be.energySnapshot(r.world)[0]==0, "incorrect stalled factory display "+data);
        t.assertTrue(r.energy()==paused,"blocked job kept consuming energy");
        t.assertTrue(diagnose(t,r).stream().anyMatch(line -> line.getContents() instanceof TranslatableContents tr
                && MachineControllerBlockEntity.THREAD_BLOCKED.equals(tr.getKey())), "missing blocked diagnostic");
        r.world.removeBlock(r.pos.east(),false);
        r.run(40);
        r.be.load(r.be.saveWithoutMetadata());
        r.run(40);
        r.world.setBlockAndUpdate(r.pos.east(),state);
        r.run(180);
        t.assertTrue(r.out(Items.GLASS)==4 && r.initial-r.energy()==800 && !r.be.hasPaidInputWork(),
                "blocked output recovery lost or repeated the final tick");
        t.assertTrue(!MachineControllerBlockEntity.THREAD_BLOCKED.equals(r.be.startFailureKey()), "stale blocked status");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void repeatedDamage(GameTestHelper t) {
        Rig r = new Rig(t,true,0);
        r.feed(0,Items.COBBLESTONE,4);
        r.feed(1,Items.SAND,4);
        r.run(45);
        for (BlockPos port : List.of(r.pos.west(), r.pos.east())) {
            t.assertTrue(r.working()==2 && r.count(r.pos.west(),Items.SAND)==0
                    && r.count(r.pos.west(),Items.COBBLESTONE)==0,"both jobs must be paid before damage");
            var state = r.world.getBlockState(port);
            r.world.removeBlock(port,false);
            r.run(30);
            int paused = r.energy();
            for (int i=0;i<2;i++) {
                r.be.load(r.be.saveWithoutMetadata());
                r.run(60);
                t.assertTrue(r.energy()==paused && r.be.hasPaidInputWork(),"lost job or charged while broken");
            }
            r.world.setBlockAndUpdate(port,state);
            r.run(25);
        }
        r.run(200);
        t.assertTrue(r.out(Items.STONE)==4 && r.out(Items.GLASS)==4 && r.initial-r.energy()==1600
                && !r.be.hasPaidInputWork(),"wrong core/ordinary totals after two repairs");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void outputChangedOnLoad(GameTestHelper t) {
        Rig r = new Rig(t,false,0);
        var manager = r.world.getRecipeManager();
        var original = new ArrayList<Recipe<?>>(manager.getRecipes());
        var id = new ResourceLocation("mmcer_test","glass");
        var glass = (MachineRecipe)manager.byKey(id).orElseThrow();
        var flint = (MachineRecipe)manager.byKey(new ResourceLocation("mmcer_test","flint")).orElseThrow();
        var requirements = new ArrayList<>(glass.requirements());
        requirements.set(2,flint.requirements().get(2));
        var changed = new ArrayList<>(original);
        changed.removeIf(recipe -> recipe.getId().equals(id));
        changed.add(new MachineRecipe(id,"mmcer_test:recovery","glass",100,requirements,4));
        r.feed(0,Items.SAND,1);
        r.run(50);
        int paused = r.energy();
        t.assertTrue(paused<r.initial && r.be.hasPaidInputWork(),"missing paid batch");
        try {
            manager.replaceRecipes(changed);
            r.be.load(r.be.saveWithoutMetadata());
            r.run(160);
            t.assertTrue(r.energy()==paused && r.be.hasPaidInputWork() && r.out(Items.FLINT)==0
                    && r.out(Items.GLASS)==0,"changed output accepted");
            var update = r.be.getUpdateTag();
            t.assertTrue(id.toString().equals(update.getString("resumeRecipe"))
                    && !update.getBoolean("resumeMissing") && !update.getBoolean("resumeLegacy"),
                    "changed output diagnostic");
        } finally {
            manager.replaceRecipes(original);
        }
        r.run(180);
        t.assertTrue(r.out(Items.GLASS)==1 && r.out(Items.FLINT)==0 && r.initial-r.energy()==200,"wrong restored output");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void parallelPowerLoss(GameTestHelper t) {
        Rig r = new Rig(t,true,0);
        var battery = (com.reborn.modularmachinery.energy.LongEnergyStorage)r.hatch(r.pos.below()).energyStorage();
        battery.setStored(800);
        r.feed(0,Items.COBBLESTONE,8);
        r.feed(1,Items.SAND,8);
        r.run(110);
        t.assertTrue(r.energy()==0 && r.working()==2 && r.be.factoryThreads().stream()
                .filter(th -> th.isWorking()).allMatch(th -> th.parallelism()==4 && th.progress()==50),
                "expected both four-way jobs paused halfway");
        r.be.load(r.be.saveWithoutMetadata());
        r.run(100);
        t.assertTrue(r.count(r.pos.west(),Items.COBBLESTONE)==4 && r.count(r.pos.west(),Items.SAND)==4
                && r.out(Items.STONE)==0 && r.out(Items.GLASS)==0,"powerless job changed inventory");
        battery.setStored(2500);
        r.run(300);
        t.assertTrue(r.out(Items.STONE)==8 && r.out(Items.GLASS)==8 && r.energy()==100
                && !r.be.hasPaidInputWork(),"parallel charge or output mismatch");
        t.succeed();
    }

    @GameTest(template="lightning_fixture")
    public static void removeUpgradeWhileRunning(GameTestHelper t) {
        checkRemoval(t,Items.IRON_NUGGET,0);
        checkRemoval(t,ForgeRegistries.ITEMS.getValue(new ResourceLocation("modular_machinery_reborn","wrench")),1);
        t.succeed();
    }

    private static void checkRemoval(GameTestHelper t, Item upgrade, int index) {
        Rig r = new Rig(t,true,index);
        var bus = ((UpgradeBusBlockEntity)r.world.getBlockEntity(r.pos.north())).items();
        r.feed(0,Items.SAND,12);
        r.run(45);
        bus.setStackInSlot(0,new ItemStack(upgrade));
        r.run(80);
        t.assertTrue(r.out(Items.GLASS)==4 && r.working()==1,"second batch missing");
        bus.setStackInSlot(0,ItemStack.EMPTY);
        r.run(250);
        t.assertTrue(r.out(Items.GLASS)==12 && r.initial-r.energy()==2000,"upgrade removal changed paid rate");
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
                        "incorrect production at "+r.pos+" glass="+r.out(Items.GLASS)
                                +" stone="+r.out(Items.STONE)+" energy="+r.energy()+" working="+r.working());
                t.assertTrue(r.initial-r.energy()==6400 && r.count(r.pos.west(),Items.SAND)==0
                        && r.count(r.pos.west(),Items.COBBLESTONE)==0,"input/energy mismatch at "+r.pos);
            }
            System.out.println("Factory load: 100 controllers, 200 threads x 4, 3200 outputs, 640000 FE");
            t.succeed();
        });
    }
}
