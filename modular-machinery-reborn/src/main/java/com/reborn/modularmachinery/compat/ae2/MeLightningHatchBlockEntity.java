package com.reborn.modularmachinery.compat.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyTypes;
import appeng.api.util.AECableType;
import com.reborn.modularmachinery.energy.LightningHatchAccess;
import com.reborn.modularmachinery.energy.LightningTier;
import com.reborn.modularmachinery.energy.LongEnergyStorage;
import com.reborn.modularmachinery.recipe.IOType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.EnumSet;

public final class MeLightningHatchBlockEntity extends BlockEntity
        implements LightningHatchAccess, IInWorldGridNodeHost, IActionHost {
    private static final String TIER_TAG = "lightningTier";
    private static final String AMOUNT_TAG = "lightningAmount";
    private static final String TARGET_TAG = "lightningTarget";
    private static final ResourceLocation KEY_TYPE = new ResourceLocation("ae2lt", "lightning");
    private static final int BUFFER_CAPACITY = 4_096;
    private static final int GRID_RATE = 128;
    private static final int[] TARGETS = {16, 64, 256, 1_024, BUFFER_CAPACITY};
    private static final int DEFAULT_TARGET = 2;

    private final IOType direction;
    private final LightningTier tier;
    private final LongEnergyStorage buffer = new LongEnergyStorage(BUFFER_CAPACITY, BUFFER_CAPACITY,
            BUFFER_CAPACITY, this::setChanged);
    private final IManagedGridNode mainNode;
    private final IActionSource actionSource;
    private int targetIndex = DEFAULT_TARGET;
    @Nullable private AEKey networkKey;

    MeLightningHatchBlockEntity(BlockPos pos, BlockState state) {
        super(LightningHatches.ENTITY.get(), pos, state);
        this.direction = ((LightningHatchBlock) state.getBlock()).direction();
        this.tier = state.getValue(LightningHatchBlock.TIER);
        this.mainNode = GridHelper.createManagedNode(this, new IGridNodeListener<MeLightningHatchBlockEntity>() {
                    @Override
                    public void onSaveChanges(MeLightningHatchBlockEntity owner, IGridNode node) {
                        owner.setChanged();
                    }
                })
                .setFlags(GridFlags.REQUIRE_CHANNEL)
                .setIdlePowerUsage(1.0)
                .setInWorldNode(true)
                .setTagName("ae_node")
                .setExposedOnSides(EnumSet.allOf(Direction.class))
                .setVisualRepresentation(state.getBlock());
        this.actionSource = IActionSource.ofMachine(this);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) mainNode.create(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        mainNode.destroy();
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        mainNode.destroy();
        super.onChunkUnloaded();
    }

    @Nullable
    @Override
    public IGridNode getGridNode(Direction side) {
        return mainNode.getNode();
    }

    @Nullable
    @Override
    public IGridNode getActionableNode() {
        return mainNode.getNode();
    }

    @Override
    public AECableType getCableConnectionType(Direction side) {
        return AECableType.SMART;
    }

    @Override
    public LightningTier lightningTier() {
        return tier;
    }

    @Override
    public IOType lightningDirection() {
        return direction;
    }

    @Override
    public LongEnergyStorage lightningBuffer() {
        return buffer;
    }

    @Override
    public boolean lightningAvailable() {
        return !isRemoved() && level != null && !level.isClientSide && level.hasChunkAt(worldPosition)
                && getBlockState().getOptionalValue(LightningHatchBlock.TIER).orElse(null) == tier;
    }

    private boolean online() {
        return mainNode.isActive() && mainNode.isOnline();
    }

    @Nullable
    private AEKey key() {
        if (networkKey == null) {
            // Decode through the registered 1.20.1 LightningKeyType rather than linking AE2LT implementation classes.
            var type = AEKeyTypes.get(KEY_TYPE);
            if (type == null) return null;
            CompoundTag tag = new CompoundTag();
            tag.putString("tier", tier.getSerializedName());
            AEKey decoded = type.loadKeyFromTag(tag);
            var expectedId = new ResourceLocation("ae2lt", tier.getSerializedName() + "_lightning");
            // An addon version that silently falls back to HV must never drain or produce the wrong key.
            if (decoded != null && expectedId.equals(decoded.getId())) networkKey = decoded;
        }
        return networkKey;
    }

    void serverTick() {
        if (!lightningAvailable() || !online()) return;
        long current = buffer.getEnergyStoredL();
        long difference = direction == IOType.INPUT ? TARGETS[targetIndex] - current : -current;
        if (difference == 0) return;
        var grid = mainNode.getGrid();
        var key = key();
        if (grid == null || key == null) return;
        long request = Math.min(GRID_RATE, Math.abs(difference));
        var inventory = grid.getStorageService().getInventory();
        // Same direct lightning transfer as AE2LT machines. The hatch draws AE idle power from its node.
        if (difference > 0) {
            long moved = inventory.extract(key, request, Actionable.MODULATE, actionSource);
            buffer.receiveEnergyL(Math.max(0, Math.min(request, moved)), false);
        } else {
            long moved = inventory.insert(key, request, Actionable.MODULATE, actionSource);
            buffer.extractEnergyL(Math.max(0, Math.min(request, moved)), false);
        }
    }

    void advanceTarget() {
        if (direction != IOType.INPUT) return;
        targetIndex = (targetIndex + 1) % TARGETS.length;
        setChanged();
    }

    Component status() {
        Component network = Component.translatable("modular_machinery_reborn.lightning."
                + (online() && key() != null ? "online" : "offline"));
        return direction == IOType.INPUT
                ? Component.translatable("modular_machinery_reborn.lightning.input_status",
                        tier.displayName(), buffer.getEnergyStoredL(), TARGETS[targetIndex], network)
                : Component.translatable("modular_machinery_reborn.lightning.output_status",
                        tier.displayName(), buffer.getEnergyStoredL(), BUFFER_CAPACITY, network);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString(TIER_TAG, tier.getSerializedName());
        tag.putLong(AMOUNT_TAG, buffer.getEnergyStoredL());
        if (direction == IOType.INPUT) tag.putInt(TARGET_TAG, targetIndex);
        mainNode.saveToNBT(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        boolean sameTier = tier.getSerializedName().equals(tag.getString(TIER_TAG));
        buffer.setStored(sameTier ? tag.getLong(AMOUNT_TAG) : 0L);
        int storedTarget = tag.contains(TARGET_TAG, Tag.TAG_INT) ? tag.getInt(TARGET_TAG) : DEFAULT_TARGET;
        this.targetIndex = storedTarget >= 0 && storedTarget < TARGETS.length ? storedTarget : DEFAULT_TARGET;
        if ((level == null || !level.isClientSide) && !mainNode.isReady()) mainNode.loadFromNBT(tag);
    }
}
