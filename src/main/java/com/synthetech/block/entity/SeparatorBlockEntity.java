package com.synthetech.block.entity;

import com.synthetech.capability.ModCapabilities;
import com.synthetech.recipe.ResonanceRecipe;
import com.synthetech.recipe.ResonanceRecipeInput;
import com.synthetech.registry.ModBlockEntities;
import com.synthetech.registry.ModRecipes;
import com.synthetech.signal.WaveSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public final class SeparatorBlockEntity extends BlockEntity {
    public static final int INPUT_SLOT = 0;
    public static final int MAIN_OUTPUT_SLOT = 1;
    public static final int SECONDARY_OUTPUT_SLOT = 2;

    public static final int ENERGY_CAPACITY = 40_000;
    public static final int MAX_RECEIVE = 400;
    public static final int ENERGY_PER_TICK = 40;
    public static final int PROCESSING_TICKS = 100;

    private static final String INVENTORY_TAG = "inventory";
    private static final String ENERGY_TAG = "energy";
    private static final String PROGRESS_TAG = "progress";
    private static final String ACTIVE_RECIPE_TAG = "active_recipe";

    private final ItemStackHandler inventory = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(final int slot, final ItemStack stack) {
            return slot == INPUT_SLOT;
        }

        @Override
        protected void onContentsChanged(final int slot) {
            setChanged();
        }
    };
    private final MachineEnergyStorage energy = new MachineEnergyStorage();

    private @Nullable ResourceLocation activeRecipeId;
    private @Nullable WaveSignal receivedSignal;
    private int progress;

    public SeparatorBlockEntity(final BlockPos pos, final BlockState state) {
        super(ModBlockEntities.SEPARATOR.get(), pos, state);
    }

    public static void serverTick(
            final Level level,
            final BlockPos pos,
            final BlockState state,
            final SeparatorBlockEntity separator
    ) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        separator.receivedSignal = findAdjacentSignal(serverLevel, pos);
        final var input = new ResonanceRecipeInput(
                separator.inventory.getStackInSlot(INPUT_SLOT),
                separator.receivedSignal
        );
        final var recipe = serverLevel.getRecipeManager()
                .getRecipeFor(ModRecipes.RESONANCE_TYPE.get(), input, serverLevel)
                .orElse(null);

        if (recipe == null) {
            separator.resetProgress();
            return;
        }

        if (!recipe.id().equals(separator.activeRecipeId)) {
            separator.activeRecipeId = recipe.id();
            separator.progress = 0;
            separator.setChanged();
        }

        if (!separator.canFitOutputs(recipe.value()) || !separator.energy.consume(ENERGY_PER_TICK)) {
            return;
        }

        separator.progress++;
        separator.setChanged();

        if (separator.progress >= PROCESSING_TICKS) {
            separator.completeRecipe(recipe.value());
            separator.resetProgress();
        }
    }

    private static @Nullable WaveSignal findAdjacentSignal(final ServerLevel level, final BlockPos pos) {
        for (final var direction : Direction.values()) {
            final var handler = level.getCapability(
                    ModCapabilities.WAVE,
                    pos.relative(direction),
                    direction.getOpposite()
            );
            if (handler != null) {
                final var signal = handler.signal();
                if (signal.isPresent()) {
                    return signal.get();
                }
            }
        }
        return null;
    }

    private boolean canFitOutputs(final ResonanceRecipe recipe) {
        return canFit(MAIN_OUTPUT_SLOT, recipe.mainOutput())
                && canFit(SECONDARY_OUTPUT_SLOT, recipe.secondaryOutput());
    }

    private boolean canFit(final int slot, final ItemStack output) {
        if (output.isEmpty()) {
            return true;
        }

        final var existing = inventory.getStackInSlot(slot);
        if (existing.isEmpty()) {
            return output.getCount() <= Math.min(inventory.getSlotLimit(slot), output.getMaxStackSize());
        }

        return ItemStack.isSameItemSameComponents(existing, output)
                && existing.getCount() + output.getCount()
                <= Math.min(inventory.getSlotLimit(slot), existing.getMaxStackSize());
    }

    private void completeRecipe(final ResonanceRecipe recipe) {
        inventory.extractItem(INPUT_SLOT, 1, false);
        appendOutput(MAIN_OUTPUT_SLOT, recipe.mainOutput());
        appendOutput(SECONDARY_OUTPUT_SLOT, recipe.secondaryOutput());
    }

    private void appendOutput(final int slot, final ItemStack output) {
        if (output.isEmpty()) {
            return;
        }

        final var existing = inventory.getStackInSlot(slot);
        if (existing.isEmpty()) {
            inventory.setStackInSlot(slot, output.copy());
            return;
        }

        final var merged = existing.copy();
        merged.grow(output.getCount());
        inventory.setStackInSlot(slot, merged);
    }

    private void resetProgress() {
        if (progress != 0 || activeRecipeId != null) {
            progress = 0;
            activeRecipeId = null;
            setChanged();
        }
    }

    public IItemHandler itemHandler() {
        return inventory;
    }

    public IEnergyStorage energyStorage() {
        return energy;
    }

    public @Nullable WaveSignal receivedSignal() {
        return receivedSignal;
    }

    public int progress() {
        return progress;
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(INVENTORY_TAG, inventory.serializeNBT(registries));
        tag.putInt(ENERGY_TAG, energy.getEnergyStored());
        tag.putInt(PROGRESS_TAG, progress);
        if (activeRecipeId != null) {
            tag.putString(ACTIVE_RECIPE_TAG, activeRecipeId.toString());
        }
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(INVENTORY_TAG)) {
            inventory.deserializeNBT(registries, tag.getCompound(INVENTORY_TAG));
        }
        energy.setStoredEnergy(tag.getInt(ENERGY_TAG));
        progress = Math.clamp(tag.getInt(PROGRESS_TAG), 0, PROCESSING_TICKS - 1);
        activeRecipeId = tag.contains(ACTIVE_RECIPE_TAG)
                ? ResourceLocation.tryParse(tag.getString(ACTIVE_RECIPE_TAG))
                : null;
        receivedSignal = null;
    }

    private final class MachineEnergyStorage extends EnergyStorage {
        private MachineEnergyStorage() {
            super(ENERGY_CAPACITY, MAX_RECEIVE, 0);
        }

        @Override
        public int receiveEnergy(final int amount, final boolean simulate) {
            final var received = super.receiveEnergy(amount, simulate);
            if (received > 0 && !simulate) {
                setChanged();
            }
            return received;
        }

        private boolean consume(final int amount) {
            if (energy < amount) {
                return false;
            }
            energy -= amount;
            setChanged();
            return true;
        }

        private void setStoredEnergy(final int energy) {
            this.energy = Math.clamp(energy, 0, capacity);
        }
    }
}
