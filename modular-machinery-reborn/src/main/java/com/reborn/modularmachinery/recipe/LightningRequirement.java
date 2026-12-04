package com.reborn.modularmachinery.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.reborn.modularmachinery.ModularMachineryReborn;
import com.reborn.modularmachinery.compat.CompatModule;
import com.reborn.modularmachinery.compat.CompatRegistry;
import com.reborn.modularmachinery.energy.EnergyAccess;
import com.reborn.modularmachinery.energy.LightningTier;
import com.reborn.modularmachinery.machine.HatchCollection;
import com.reborn.modularmachinery.util.JsonNumbers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.List;
import java.util.Objects;

/** A long-valued, grade-specific lightning input or output. Transactions settle against local hatch buffers. */
public final class LightningRequirement extends MachineRequirement {
    private static final ResourceLocation ID = new ResourceLocation(ModularMachineryReborn.MOD_ID, "lightning");
    private static final RequirementType TYPE = RequirementType.of(ID, new Handler(), "ae2lt");

    private final LightningTier tier;
    private final long amount;

    public LightningRequirement(IOType io, LightningTier tier, long amount, boolean perTick) {
        super(io, perTick);
        this.tier = Objects.requireNonNull(tier);
        if (amount <= 0) throw new IllegalArgumentException("Lightning amount must be positive");
        this.amount = amount;
    }

    public LightningTier tier() {
        return tier;
    }

    public long amount() {
        return amount;
    }

    @Override
    public RequirementType type() {
        return TYPE;
    }

    @Override
    public RecipeModifier.Target modifierTarget() {
        return RecipeModifier.Target.LIGHTNING;
    }

    private long perCopy(RecipeModifiers modifiers) {
        return EnergyMath.modified(amount, modifiers, ioType(), modifierTarget());
    }

    private boolean input() {
        return ioType() == IOType.INPUT;
    }

    private long available(List<IEnergyStorage> buffers, long limit) {
        long remaining = limit;
        for (IEnergyStorage buffer : buffers) {
            if (remaining == 0) break;
            remaining -= input() ? EnergyAccess.extract(buffer, remaining, true)
                    : EnergyAccess.receive(buffer, remaining, true);
        }
        return limit - remaining;
    }

    @Override
    public int parallelLimit(HatchCollection ports, RecipeModifiers modifiers, int ceiling) {
        if (isParallelizeUnaffected()) return 1;
        long perCopy = perCopy(modifiers);
        if (perCopy == 0) return ceiling;
        return (int) Math.min(ceiling, available(ports.lightningStorage(ioType(), tier), Long.MAX_VALUE) / perCopy);
    }

    @Override
    public boolean canSatisfy(HatchCollection ports) {
        return canSatisfy(ports, RecipeModifiers.EMPTY);
    }

    @Override
    public boolean canSatisfy(HatchCollection ports, RecipeModifiers modifiers) {
        long needed = Math.multiplyExact(perCopy(modifiers), parallelism());
        return available(ports.lightningStorage(ioType(), tier), needed) == needed;
    }

    private boolean settle(HatchCollection ports, RecipeModifiers modifiers) {
        long needed = Math.multiplyExact(perCopy(modifiers), parallelism());
        List<IEnergyStorage> buffers = ports.lightningStorage(ioType(), tier);
        return input() ? IngredientIo.extractEnergy(buffers, needed)
                : IngredientIo.canInsertEnergy(buffers, needed) && IngredientIo.insertEnergy(buffers, needed);
    }

    @Override
    public boolean reserve(HatchCollection ports, RecipeModifiers modifiers) {
        return settle(ports, modifiers);
    }

    @Override
    public boolean apply(HatchCollection ports, RandomSource random) {
        return settle(ports, RecipeModifiers.EMPTY);
    }

    @Override
    public boolean apply(HatchCollection ports, RandomSource random, RecipeModifiers modifiers) {
        return settle(ports, modifiers);
    }

    @Override
    public boolean tick(HatchCollection ports, RandomSource random) {
        return settle(ports, RecipeModifiers.EMPTY);
    }

    @Override
    public boolean tick(HatchCollection ports, RandomSource random, RecipeModifiers modifiers) {
        return settle(ports, modifiers);
    }

    @Override
    public String startFailure(HatchCollection ports) {
        return "craftcheck.failure.lightning." + (input() ? "input." : "output.") + tier.getSerializedName();
    }

    public Component display() {
        return Component.translatable("jei.modular_machinery_reborn.lightning." + (perTick() ? "rate" : "amount"),
                tier.displayName(), Long.toString(amount));
    }

    @Override
    public String describe() {
        return display().getString();
    }

    @Override
    public TankKind tankKind() {
        return TankKind.MAGIC;
    }

    @Override
    public int tankTint() {
        return tier.color();
    }

    public static final class Module implements CompatModule {
        @Override public ResourceLocation id() { return ID; }
        @Override public String requiresModid() { return "ae2lt"; }
        @Override public void register(CompatRegistry registry) { CompatRegistry.requirement(TYPE); }
    }

    private static final class Handler implements RequirementType.Handler {
        @Override
        public MachineRequirement read(JsonObject json, IOType io, Object where) {
            var value = json.get("tier");
            LightningTier tier = value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                    ? LightningTier.byName(value.getAsString()) : null;
            if (tier == null) throw new JsonParseException("'tier' must be high_voltage or extreme_high_voltage");
            long amount = JsonNumbers.integral(json.get("amount"), 1, Long.MAX_VALUE, "'amount'");
            boolean perTick = json.has("perTick") && JsonNumbers.bool(json.get("perTick"), "'perTick'");
            return new LightningRequirement(io, tier, amount, perTick);
        }

        @Override
        public void write(FriendlyByteBuf buf, MachineRequirement requirement) {
            var lightning = (LightningRequirement) requirement;
            buf.writeUtf(lightning.ioType().name());
            buf.writeEnum(lightning.tier);
            buf.writeVarLong(lightning.amount);
            buf.writeBoolean(lightning.perTick());
        }

        @Override
        public MachineRequirement readBody(FriendlyByteBuf buf, IOType io) {
            return new LightningRequirement(io, buf.readEnum(LightningTier.class), buf.readVarLong(), buf.readBoolean());
        }

        @Override
        public RecipeModifier.Target modifierTarget() {
            return RecipeModifier.Target.LIGHTNING;
        }
    }
}
