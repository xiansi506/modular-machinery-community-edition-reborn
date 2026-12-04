package com.reborn.modularmachinery.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.reborn.modularmachinery.machine.HatchCollection;
import com.reborn.modularmachinery.util.JsonNumbers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.RandomSource;

import javax.annotation.Nullable;

/** A sensor check at admission and during processing. It has no resource settlement or parallel multiplier. */
public final class EnvironmentRequirement extends MachineRequirement {
    private static final String MISSING_SENSOR = "craftcheck.failure.environment.missing";

    private final EnvironmentCondition condition;
    private final String mismatchKey;

    private EnvironmentRequirement(EnvironmentCondition condition) {
        super(IOType.INPUT, true);
        this.condition = condition;
        this.mismatchKey = "craftcheck.failure.environment." + condition.kind().id();
    }

    public EnvironmentCondition condition() {
        return condition;
    }

    EnvironmentRequirement definitionCopy() {
        return new EnvironmentRequirement(condition);
    }

    @Override
    public RequirementType type() {
        return RequirementTypes.ENVIRONMENT;
    }

    @Override
    public RecipeModifier.Target modifierTarget() {
        return RecipeModifier.Target.ITEM;
    }

    @Override
    public boolean checksAtStart() {
        return true;
    }

    @Override
    public boolean canSatisfy(HatchCollection ports) {
        return startFailure(ports) == null;
    }

    @Nullable
    @Override
    public String startFailure(HatchCollection ports) {
        boolean found = false;
        for (var sensor : ports.environmentSensors()) {
            if (!sensor.isPresent()) continue;
            found = true;
            if (condition.matches(sensor.level(), sensor.pos())) return null;
        }
        return found ? mismatchKey : MISSING_SENSOR;
    }

    @Override
    public boolean tick(HatchCollection ports, RandomSource random) {
        return canSatisfy(ports);
    }

    @Override
    public String describe() {
        return "environment " + condition.kind().id();
    }

    static final class Type implements RequirementType.Handler {
        @Override
        public MachineRequirement read(JsonObject json, IOType ioType, Object where) {
            if (ioType != IOType.INPUT) {
                throw new JsonParseException("Environment conditions require 'io-type': 'input'");
            }
            if (json.has("perTick") && !JsonNumbers.bool(json.get("perTick"), "perTick")) {
                throw new JsonParseException("Environment conditions run every tick. Remove 'perTick' or set it to true");
            }
            return new EnvironmentRequirement(EnvironmentCondition.read(json, where));
        }

        @Override
        public void write(FriendlyByteBuf buf, MachineRequirement requirement) {
            buf.writeUtf(requirement.ioType().name());
            buf.writeUtf(((EnvironmentRequirement) requirement).condition.wireJson());
        }

        @Override
        public MachineRequirement readBody(FriendlyByteBuf buf, IOType ioType) {
            return read(JsonParser.parseString(buf.readUtf()).getAsJsonObject(), ioType, "network environment condition");
        }

        @Override
        public RecipeModifier.Target modifierTarget() {
            return RecipeModifier.Target.ITEM;
        }
    }
}
