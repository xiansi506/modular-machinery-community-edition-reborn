package com.reborn.modularmachinery.energy;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

import javax.annotation.Nullable;

/** The two independent lightning stocks published by AE2 Lightning Tech. */
public enum LightningTier implements StringRepresentable {
    HIGH_VOLTAGE("high_voltage", 0xFFFFC44D),
    EXTREME_HIGH_VOLTAGE("extreme_high_voltage", 0xFFD98FFF);

    private final String id;
    private final int color;

    LightningTier(String id, int color) {
        this.id = id;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public int color() {
        return color;
    }

    public Component displayName() {
        return Component.translatable("modular_machinery_reborn.lightning.tier." + id);
    }

    @Nullable
    public static LightningTier byName(String name) {
        for (LightningTier tier : values()) {
            if (tier.id.equals(name)) return tier;
        }
        return null;
    }
}
