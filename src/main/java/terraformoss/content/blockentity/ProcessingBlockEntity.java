package terraformoss.content.blockentity;

import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import terraformoss.api.energy.MoeReceiver;
import terraformoss.content.block.ProcessingBlock;
import terraformoss.core.energy.MoeUnits;
import terraformoss.core.environment.EnvironmentCalculator.EnvironmentBreakdown;
import terraformoss.core.environment.EnvironmentSnapshot;
import terraformoss.core.processing.ProcessingProgress;
import terraformoss.core.processing.ProcessingState;
import terraformoss.environment.EnvironmentCache;
import terraformoss.menu.ProcessingMenu;
import terraformoss.recipe.ProcessingKind;
import terraformoss.recipe.ProcessingRecipe;
import terraformoss.recipe.ProcessingRecipes;

/**
 * Shared logic of all single-input / single-output MoE-driven machines (press, grinder, forming table, ...).
 * The machine's {@link ProcessingKind} and menu come from its {@link ProcessingBlock}; there are no
 * per-machine subclasses.
 *
 * <p><b>Recipe selection.</b> The machine always runs the <em>selected</em> recipe. Candidates are all recipes of
 * the machine's kind whose ingredient accepts the input, regardless of the stack size. One candidate is selected
 * automatically; with several, the player selects one in the GUI (validated on the server, {@link #selectRecipe}).
 * The selection survives completion, stack size changes, a temporarily empty input, a full output and reloads;
 * it is cleared only when a different item that the selected recipe does not accept is inserted, or the recipe no
 * longer exists. The stack size never switches the recipe: with too few items the machine waits.
 *
 * <p>Event driven: there is no ticker. Processing only happens inside {@link #acceptMoe(long)}; an idle machine
 * costs nothing. All state changes happen on the server. In Tier 1 the accepted MoE is held only as progress,
 * which always belongs to the selected recipe.
 *
 * <p>Saved: inventory, selected recipe id and accumulated μMoE. The required MoE is never stored — it is always
 * read from the recipe in the RecipeManager.
 */
public class ProcessingBlockEntity extends BlockEntity implements MoeReceiver, MenuProvider {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    /** μMoE supplied by one press of the GUI work button (bare-handed work). Provisional. */
    public static final long MANUAL_MOE_PER_ACTION = 1;

    private static final String TAG_INVENTORY = "inventory";
    private static final String TAG_PROGRESS = "moe";
    private static final String TAG_SELECTED = "selected";
    /** Phase 2/3 save keys: "recipe" (recipe of the pending progress) and "work" (WU). Read only. */
    private static final String TAG_LEGACY_RECIPE = "recipe";
    private static final String TAG_LEGACY_WORK = "work";

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            onInventoryChanged(slot);
        }

        /** Nothing may be inserted into the output slot (menus, future capabilities). Internal code uses setStackInSlot. */
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == INPUT_SLOT;
        }
    };

    private final ProcessingProgress progress = new ProcessingProgress();
    /** Selected recipe; the progress always belongs to it. Null = nothing selected (and no progress). */
    @Nullable
    private ResourceLocation selectedRecipeId;
    /** Copy of the input after the last change, to detect when a different item is put in. */
    private ItemStack inputSnapshot = ItemStack.EMPTY;
    /** True while this class itself edits the inventory (completion), so it is not treated as a player change. */
    private boolean internalChange;

    /** This machine's environment, reused for EnvironmentCache.TTL_TICKS. Not saved. */
    private final EnvironmentCache environmentCache = new EnvironmentCache();

    // Values shown in an open GUI. Refreshed by the menu (server side, only while a GUI is open).
    private ProcessingState displayState = ProcessingState.NO_INPUT;
    private long displayRequiredMoe;
    private int displaySelectedIndex = -1;
    private EnvironmentSnapshot displayEnvironment = EnvironmentSnapshot.NORMAL;
    private boolean displayEnvironmentComplete;
    private ProcessingMenu.ConditionStatus displayCondition = ProcessingMenu.ConditionStatus.NONE;

    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            return ProcessingMenu.encode(index, progress.value(), displayRequiredMoe, displayState, displaySelectedIndex,
                    displayEnvironment, displayEnvironmentComplete, displayCondition);
        }

        @Override
        public void set(int index, int value) {
            // Server-authoritative: the client never writes these values.
        }

        @Override
        public int getCount() {
            return ProcessingMenu.DATA_COUNT;
        }
    };

    public ProcessingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private ProcessingBlock machine() {
        return (ProcessingBlock) getBlockState().getBlock();
    }

    public ProcessingKind kind() {
        return machine().kind();
    }

    // ---- Recipe selection ---------------------------------------------------------------------------

    /** Candidates for the current input (any stack size), sorted by id. Empty input → empty. */
    public List<RecipeHolder<ProcessingRecipe>> candidates() {
        return level == null ? List.of() : ProcessingRecipes.candidates(level.getRecipeManager(), kind(), getInput());
    }

    @Nullable
    public ResourceLocation getSelectedRecipeId() {
        return selectedRecipeId;
    }

    /**
     * Server side selection request (from the GUI via {@code SelectRecipePayload}). Accepted only if the recipe
     * exists, is of this machine's kind and accepts the current input (any stack size). Selecting another recipe
     * resets the progress; no input is consumed. Re-selecting the current one changes nothing.
     *
     * @return whether {@code id} is the selected recipe afterwards
     */
    public boolean selectRecipe(ResourceLocation id) {
        if (level == null || level.isClientSide) {
            return false;
        }
        ItemStack input = getInput();
        Optional<RecipeHolder<ProcessingRecipe>> recipe = ProcessingRecipes.byId(level.getRecipeManager(), kind(), id);
        if (recipe.isEmpty() || input.isEmpty() || !recipe.get().value().ingredient().test(input)) {
            return false;
        }
        if (!id.equals(selectedRecipeId)) {
            selectedRecipeId = id;
            progress.reset();
            setChanged();
        }
        return true;
    }

    /**
     * Server side: drops a selection that became invalid (recipe gone after a datapack reload, or a different item
     * that the recipe does not accept), then auto-selects when exactly one candidate exists.
     *
     * @return the selected recipe, if any
     */
    private Optional<RecipeHolder<ProcessingRecipe>> resolveSelection() {
        if (level == null || level.isClientSide) {
            return Optional.empty();
        }
        ItemStack input = getInput();
        Optional<RecipeHolder<ProcessingRecipe>> selected = Optional.empty();
        if (selectedRecipeId != null) {
            selected = ProcessingRecipes.byId(level.getRecipeManager(), kind(), selectedRecipeId);
            boolean incompatible = !input.isEmpty() && selected.isPresent()
                    && !selected.get().value().ingredient().test(input);
            if (selected.isEmpty() || incompatible) {
                clearSelection();
                selected = Optional.empty();
            }
        }
        if (selectedRecipeId == null && !input.isEmpty()) {
            List<RecipeHolder<ProcessingRecipe>> candidates = candidates();
            if (candidates.size() == 1) {
                selectedRecipeId = candidates.getFirst().id();
                selected = Optional.of(candidates.getFirst());
                setChanged();
            }
        }
        return selected;
    }

    private void clearSelection() {
        if (selectedRecipeId != null || progress.value() != 0) {
            selectedRecipeId = null;
            progress.reset();
            setChanged();
        }
    }

    // ---- Energy -------------------------------------------------------------------------------------

    @Override
    public long acceptMoe(long microMoe) {
        if (microMoe <= 0 || level == null || level.isClientSide) {
            return 0;
        }
        Optional<RecipeHolder<ProcessingRecipe>> selected = resolveSelection();
        ItemStack input = getInput();
        if (selected.isEmpty() || input.isEmpty()) {
            return 0; // nothing selected (none / several candidates) or no input
        }
        ProcessingRecipe recipe = selected.get().value();
        if (input.getCount() < recipe.inputCount()) {
            return 0; // too few items: wait for more, never switch to another recipe
        }
        ItemStack result = recipe.assemble(new SingleRecipeInput(input), level.registryAccess());
        if (!canOutput(result)) {
            return 0; // keep progress; nothing is consumed
        }
        if (!environmentAllows(recipe)) {
            return 0; // paused: progress kept, nothing consumed, no MoE taken (so e.g. no crank hunger either)
        }
        long accepted = progress.accept(microMoe, recipe.requiredMoe());
        if (progress.isComplete(recipe.requiredMoe())) {
            complete(recipe, result);
        }
        setChanged();
        return accepted;
    }

    // ---- Environment --------------------------------------------------------------------------------

    /** This machine's environment (cached for EnvironmentCache.TTL_TICKS). Server side. */
    public EnvironmentBreakdown environment() {
        return environmentCache.get(level, worldPosition);
    }

    /** Forces the next request to sample again (tests / tooling). */
    public void invalidateEnvironmentCache() {
        environmentCache.invalidate();
    }

    /** Recipes without a condition never sample; with one, the environment must be complete and satisfy it. */
    private boolean environmentAllows(ProcessingRecipe recipe) {
        if (!recipe.environment().isRestricted()) {
            return true;
        }
        EnvironmentBreakdown environment = environment();
        return environment.complete() && recipe.environment().test(environment.result());
    }

    /** Bare-handed work from a player (GUI work button). Plays a short sound when MoE was accepted. Server side. */
    public long applyManualWork() {
        long accepted = acceptMoe(MANUAL_MOE_PER_ACTION);
        if (accepted > 0 && level != null) {
            level.playSound(null, worldPosition, SoundEvents.MOSS_HIT, SoundSource.BLOCKS, 0.6F, 0.8F);
        }
        return accepted;
    }

    /** Consumes the input and inserts the result in one step (all checks were done before). Keeps the selection. */
    private void complete(ProcessingRecipe recipe, ItemStack result) {
        internalChange = true;
        try {
            inventory.extractItem(INPUT_SLOT, recipe.inputCount(), false);
            ItemStack output = inventory.getStackInSlot(OUTPUT_SLOT);
            inventory.setStackInSlot(OUTPUT_SLOT, output.isEmpty()
                    ? result.copy() : output.copyWithCount(output.getCount() + result.getCount()));
        } finally {
            internalChange = false;
        }
        inputSnapshot = getInput().copy();
        progress.reset();
        if (level != null) {
            level.playSound(null, worldPosition, machine().completionSound(), SoundSource.BLOCKS, 0.5F, 1.2F);
        }
    }

    private boolean canOutput(ItemStack result) {
        if (result.isEmpty()) {
            return false;
        }
        ItemStack output = inventory.getStackInSlot(OUTPUT_SLOT);
        int limit = Math.min(inventory.getSlotLimit(OUTPUT_SLOT), result.getMaxStackSize());
        if (output.isEmpty()) {
            return result.getCount() <= limit;
        }
        return ItemStack.isSameItemSameComponents(output, result) && output.getCount() + result.getCount() <= limit;
    }

    private void onInventoryChanged(int slot) {
        if (slot == INPUT_SLOT && !internalChange) {
            ItemStack input = getInput();
            // A different item (or none) invalidates the pending progress: removing the input never pays out.
            // The selection itself survives an empty input; a different item is checked by resolveSelection.
            if (input.isEmpty() || !ItemStack.isSameItemSameComponents(input, inputSnapshot)) {
                progress.reset();
            }
            inputSnapshot = input.copy();
            if (!input.isEmpty()) {
                resolveSelection();
            }
        }
        setChanged();
    }

    // ---- GUI ----------------------------------------------------------------------------------------

    /** Server side, called by an open menu before syncing. Computes what the GUI shows. */
    public void refreshDisplay() {
        Optional<RecipeHolder<ProcessingRecipe>> selected = resolveSelection();
        ItemStack input = getInput();
        List<RecipeHolder<ProcessingRecipe>> candidates = candidates();
        displaySelectedIndex = selected.map(candidates::indexOf).orElse(-1);
        displayRequiredMoe = selected.map(holder -> holder.value().requiredMoe()).orElse(0L);
        // Current environment is shown for every recipe (cached, so an open GUI does not resample each tick).
        EnvironmentBreakdown environment = level != null ? environment() : null;
        displayEnvironment = environment != null ? environment.result() : EnvironmentSnapshot.NORMAL;
        displayEnvironmentComplete = environment != null && environment.complete();
        boolean restricted = selected.isPresent() && selected.get().value().environment().isRestricted();
        boolean environmentOk = !restricted || environmentAllows(selected.get().value());
        displayCondition = !restricted ? ProcessingMenu.ConditionStatus.NONE
                : environmentOk ? ProcessingMenu.ConditionStatus.MET : ProcessingMenu.ConditionStatus.NOT_MET;
        if (input.isEmpty()) {
            displayState = ProcessingState.NO_INPUT;
        } else if (candidates.isEmpty()) {
            displayState = ProcessingState.NO_RECIPE;
        } else if (selected.isEmpty()) {
            displayState = ProcessingState.NO_SELECTION;
        } else if (input.getCount() < selected.get().value().inputCount()) {
            displayState = ProcessingState.INSUFFICIENT_INPUT;
        } else if (level == null || !canOutput(selected.get().value().assemble(new SingleRecipeInput(input),
                level.registryAccess()))) {
            displayState = ProcessingState.OUTPUT_FULL;
        } else if (!environmentOk) {
            displayState = ProcessingState.ENVIRONMENT_UNSATISFIED;
        } else {
            displayState = progress.value() > 0 ? ProcessingState.PROCESSING : ProcessingState.READY;
        }
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ProcessingMenu(machine().menuType(), containerId, playerInventory, this);
    }

    /** Whether the GUI work button supplies MoE for this machine (false e.g. for the jump-driven grinder). */
    public boolean acceptsManualButton() {
        return machine().hasWorkButton();
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public ContainerData getContainerData() {
        return containerData;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    public ItemStack getInput() {
        return inventory.getStackInSlot(INPUT_SLOT);
    }

    /** Accumulated μMoE (for tests / tooling). */
    public long getProgress() {
        return progress.value();
    }

    /** Drops the contents once; called when the block is removed (the block entity disappears right after). */
    public void dropContents() {
        if (level == null) {
            return;
        }
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    // ---- Save / load --------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(TAG_INVENTORY, inventory.serializeNBT(registries));
        if (selectedRecipeId != null) {
            tag.putString(TAG_SELECTED, selectedRecipeId.toString());
            if (progress.value() > 0) {
                tag.putLong(TAG_PROGRESS, progress.value());
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound(TAG_INVENTORY));
        inputSnapshot = getInput().copy();
        String selectedKey = tag.contains(TAG_SELECTED) ? TAG_SELECTED : TAG_LEGACY_RECIPE;
        selectedRecipeId = tag.contains(selectedKey) ? ResourceLocation.tryParse(tag.getString(selectedKey)) : null;
        if (selectedRecipeId != null) {
            progress.set(tag.contains(TAG_PROGRESS) ? tag.getLong(TAG_PROGRESS)
                    : tag.getLong(TAG_LEGACY_WORK) * MoeUnits.MICRO_PER_LEGACY_WU);
        } else {
            progress.reset();
        }
        // The recipe itself is re-validated on the next acceptMoe / refreshDisplay (it may no longer exist).
    }
}
