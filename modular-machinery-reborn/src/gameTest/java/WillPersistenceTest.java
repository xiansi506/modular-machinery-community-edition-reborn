package com.reborn.modularmachinery.compat.magic;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("modular_machinery_reborn")
@PrefixGameTestTemplate(false)
public final class WillPersistenceTest {
    @GameTest(template="lightning_fixture")
    public static void willSnapshotMerge(GameTestHelper t) {
        for (double amount : new double[]{0, 0.1, 1.0}) {
            CompoundTag current = new CompoundTag(), fallback = new CompoundTag(), disk = new CompoundTag();
            current.putDouble("DEFAULT", amount);
            current.putDouble("CORROSIVE", 2);
            fallback.put("current", current);
            fallback.putShort("base", (short) 7);
            WillChunkPersistence.merge(disk, null);
            t.assertTrue(!disk.contains("BloodMagic"), "untouched chunk modified");
            WillChunkPersistence.merge(disk, fallback);
            t.assertTrue(disk.getCompound("BloodMagic").equals(fallback), "incomplete fallback");
            current.putDouble("DEFAULT", 10);
            WillChunkPersistence.merge(disk, fallback);
            t.assertTrue(disk.getCompound("BloodMagic").getCompound("current").getDouble("DEFAULT")==amount,
                    "native data overwritten or aliased");
        }
        t.succeed();
    }
}
