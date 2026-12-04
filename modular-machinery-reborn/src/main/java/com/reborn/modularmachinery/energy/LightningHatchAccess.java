package com.reborn.modularmachinery.energy;

import com.reborn.modularmachinery.recipe.IOType;
import net.minecraftforge.energy.IEnergyStorage;

/** Internal access for machine recipes. The buffer is separate from the Forge Energy capability. */
public interface LightningHatchAccess {
    LightningTier lightningTier();

    IOType lightningDirection();

    IEnergyStorage lightningBuffer();

    boolean lightningAvailable();
}
