package com.reborn.modularmachinery.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("modular_machinery_reborn")
@PrefixGameTestTemplate(false)
public final class FactoryRecoveryTest {
    private static BlockState block(String name) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("modular_machinery_reborn", name)).defaultBlockState();
    }

    @GameTest(template="lightning_fixture", timeoutTicks=500)
    public static void paidFactoryRecovery(GameTestHelper t) {
        recovery(t, false);
    }

    @GameTest(template="lightning_fixture", timeoutTicks=500)
    public static void paidInputRecovery(GameTestHelper t) {
        recovery(t, true);
    }

    private static void recovery(GameTestHelper t, boolean breakInput) {
        var world = t.getLevel();
        var pos = t.absolutePos(new BlockPos(1, 2, 1));
        var controller = block("factory_controller").setValue(MachineControllerBlock.FACING, Direction.NORTH);
        var output = block("item_output_hatch").setValue(MachineHatchBlock.ItemPort.SIZE, HatchTier.NORMAL);
        var inputBlock = block("item_input_hatch").setValue(MachineHatchBlock.ItemPort.SIZE, HatchTier.NORMAL);
        var broken = breakInput ? pos.west() : pos.east();
        world.setBlockAndUpdate(pos.west(), inputBlock);
        world.setBlockAndUpdate(pos.north(), block("upgrade_bus"));
        world.setBlockAndUpdate(pos.east(), output);
        world.setBlockAndUpdate(pos.below(), block("energy_input_hatch").setValue(MachineHatchBlock.EnergyPort.SIZE, HatchTier.NORMAL));
        world.setBlockAndUpdate(pos, controller);
        var be = (MachineControllerBlockEntity) world.getBlockEntity(pos);
        var input = ((MachineHatchBlockEntity) world.getBlockEntity(pos.west())).itemHandler();
        var energy = ((MachineHatchBlockEntity) world.getBlockEntity(pos.below())).energyStorage();
        for (int i=0; i<100 && energy.getEnergyStored()<2000; i++) energy.receiveEnergy(2000, false);
        int initial = energy.getEnergyStored();
        t.assertTrue(initial >= 1600 && input.getSlots() >= 2, "fixture capacity");
        input.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 4));
        input.setStackInSlot(1, new ItemStack(Items.SAND, 4));
        t.runAtTickTime(65, () -> {
            var active = be.factoryThreads().stream().filter(thread -> thread.isWorking()).toList();
            t.assertTrue(active.size()==2 && active.stream().allMatch(thread -> thread.parallelism()==4
                    && thread.progress()>0), "expected two active four-way threads: " + be.saveWithoutMetadata());
            t.assertTrue(input.getStackInSlot(0).isEmpty() && input.getStackInSlot(1).isEmpty(), "inputs not paid");
            world.removeBlock(broken, false);
        });
        t.runAtTickTime(115, () -> {
            var saved = be.saveWithoutMetadata();
            t.assertTrue("mmcer_test:recovery".equals(saved.getString("pausedFactoryMachine")),
                    "missing paused owner: " + saved);
            int paused = energy.getEnergyStored();
            var fresh = new MachineControllerBlockEntity(pos, controller);
            fresh.load(saved);
            var second = fresh.saveWithoutMetadata();
            for (String key : java.util.List.of("threadList","coreThreadList","nextOrdinaryIdentity","nextCoreIdentity")) {
                t.assertTrue(saved.contains(key) && saved.get(key).equals(second.get(key)), "lost " + key);
            }
            var damaged = second.copy();
            if (breakInput) {
                // Simulate one changed recipe. Neither paid thread may restart until both match.
                damaged.getList("threadList", 10).getCompound(0).getCompound("scriptExecution")
                        .putString("definition", "changed");
            }
            be.load(damaged);
            t.runAtTickTime(175, () -> {
                t.assertTrue(energy.getEnergyStored()==paused && be.hasPaidInputWork(), "lost work or charged while broken");
                world.setBlockAndUpdate(broken, breakInput ? inputBlock : output);
            });
            if (breakInput) t.runAtTickTime(240, () -> {
                t.assertTrue(be.isFormed() && be.hasPaidInputWork() && energy.getEnergyStored()==paused,
                        "incompatible recipe must block partial restart");
                var deferred = be.saveWithoutMetadata();
                t.assertTrue(deferred.contains("pausedFactoryMachine"), "lost paused owner");
                deferred.put("threadList", second.get("threadList").copy());
                be.load(deferred);
            });
        });
        t.runAtTickTime(420, () -> {
            var items = ((MachineHatchBlockEntity) world.getBlockEntity(pos.east())).itemHandler();
            int stone=0, glass=0;
            for (int i=0; i<items.getSlots(); i++) {
                ItemStack stack = items.getStackInSlot(i);
                if (stack.is(Items.STONE)) stone+=stack.getCount();
                if (stack.is(Items.GLASS)) glass+=stack.getCount();
            }
            t.assertTrue(stone==4 && glass==4 && !be.hasPaidInputWork(), "incorrect output: "+stone+"/"+glass);
            t.assertTrue(initial-energy.getEnergyStored()==1600, "incorrect FE: "+(initial-energy.getEnergyStored()));
            System.out.println("Factory recovery " + (breakInput ? "input" : "output")
                    + ": stone=" + stone + ", glass=" + glass + ", FE=" + (initial-energy.getEnergyStored()));
            t.succeed();
        });
    }
}
