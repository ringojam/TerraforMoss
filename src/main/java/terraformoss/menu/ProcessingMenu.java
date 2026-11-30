package terraformoss.menu;

import javax.annotation.Nullable;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import terraformoss.content.blockentity.ProcessingBlockEntity;
import terraformoss.core.environment.EnvironmentSnapshot;
import terraformoss.core.processing.ProcessingState;
import terraformoss.recipe.ProcessingKind;

/**
 * Menu of single-input / single-output processing machines. Server side it works directly on the block
 * entity's inventory (so all viewers and the machine share one inventory); client side on a mirror.
 *
 * <p>Sync: vanilla data slots carry only 16 bits each, so each {@code long} is sent as four 16-bit parts.
 */
public class ProcessingMenu extends AbstractContainerMenu {
    // Data slot layout: [0..3] progress (μMoE), [4..7] required μMoE, [8] state ordinal,
    // [9] selected candidate index + 1 (0 = none; candidates are sorted by id identically on both sides),
    // [10] temperature level value (-3..3), [11] humidity level value (-2..2), [12] flags: bit 0 = complete,
    // bits 1-2 = ConditionStatus ordinal. All environment values are computed on the server.
    private static final int PROGRESS_BASE = 0;
    private static final int REQUIRED_BASE = 4;
    private static final int STATE_INDEX = 8;
    private static final int SELECTED_INDEX = 9;
    private static final int TEMPERATURE_INDEX = 10;
    private static final int HUMIDITY_INDEX = 11;
    private static final int ENVIRONMENT_FLAGS_INDEX = 12;
    public static final int DATA_COUNT = 13;

    /** Environment condition of the selected recipe, as judged by the server. */
    public enum ConditionStatus {
        /** No recipe selected, or the recipe has no environment condition. */
        NONE,
        MET,
        NOT_MET
    }

    /** {@link #clickMenuButton} id of the work button (sent by vanilla's container button packet). */
    public static final int BUTTON_WORK = 0;

    // GUI layout (shared with the screen, the JEI click area and tools/textures/generate_textures.py)
    public static final int INPUT_X = 44;
    public static final int OUTPUT_X = 116;
    public static final int SLOT_Y = 32;
    public static final int ARROW_X = 68;
    public static final int ARROW_Y = 33;
    public static final int ARROW_WIDTH = 23;
    public static final int ARROW_HEIGHT = 13;
    public static final int PLAYER_INVENTORY_Y = 154;

    private static final int MACHINE_SLOTS = 2;
    private static final int PLAYER_SLOTS = 36;

    @Nullable
    private final ProcessingBlockEntity blockEntity;
    private final ProcessingKind kind;
    private final ContainerData data;

    /** Client constructor (from the MenuType factory, which knows the machine's kind). */
    public ProcessingMenu(MenuType<?> type, int containerId, Inventory playerInventory, ProcessingKind kind) {
        this(type, containerId, playerInventory, new ItemStackHandler(MACHINE_SLOTS),
                new SimpleContainerData(DATA_COUNT), null, kind);
    }

    /** Server constructor. */
    public ProcessingMenu(MenuType<?> type, int containerId, Inventory playerInventory,
                          ProcessingBlockEntity blockEntity) {
        this(type, containerId, playerInventory, blockEntity.getInventory(), blockEntity.getContainerData(),
                blockEntity, blockEntity.kind());
    }

    private ProcessingMenu(MenuType<?> type, int containerId, Inventory playerInventory, IItemHandler machine,
                           ContainerData data, @Nullable ProcessingBlockEntity blockEntity, ProcessingKind kind) {
        super(type, containerId);
        checkContainerDataCount(data, DATA_COUNT);
        this.blockEntity = blockEntity;
        this.kind = kind;
        this.data = data;

        addSlot(new SlotItemHandler(machine, ProcessingBlockEntity.INPUT_SLOT, INPUT_X, SLOT_Y));
        addSlot(new SlotItemHandler(machine, ProcessingBlockEntity.OUTPUT_SLOT, OUTPUT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false; // output only
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, PLAYER_INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, PLAYER_INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    // ---- Sync ---------------------------------------------------------------------------------------

    @Override
    public void broadcastChanges() {
        if (blockEntity != null) {
            blockEntity.refreshDisplay(); // only while a GUI is open; idle machines do nothing
        }
        super.broadcastChanges();
    }

    /** Server side encoding of the data slot {@code index}. */
    public static int encode(int index, long progress, long requiredMoe, ProcessingState state, int selectedIndex,
                             EnvironmentSnapshot environment, boolean environmentComplete, ConditionStatus condition) {
        switch (index) {
            case STATE_INDEX:
                return state.ordinal();
            case SELECTED_INDEX:
                return selectedIndex + 1;
            case TEMPERATURE_INDEX:
                return environment.temperature().value();
            case HUMIDITY_INDEX:
                return environment.humidity().value();
            case ENVIRONMENT_FLAGS_INDEX:
                return (environmentComplete ? 1 : 0) | condition.ordinal() << 1;
            default:
                break;
        }
        long value = index < REQUIRED_BASE ? progress : requiredMoe;
        int part = index < REQUIRED_BASE ? index - PROGRESS_BASE : index - REQUIRED_BASE;
        return (int) ((value >>> (16 * part)) & 0xFFFF);
    }

    private long decodeLong(int base) {
        long value = 0;
        for (int part = 0; part < 4; part++) {
            value |= (long) (data.get(base + part) & 0xFFFF) << (16 * part); // packets carry signed shorts
        }
        return value;
    }

    /** Accumulated μMoE. */
    public long getProgress() {
        return decodeLong(PROGRESS_BASE);
    }

    /** Required μMoE of the current recipe (0 when none). */
    public long getRequiredMoe() {
        return decodeLong(REQUIRED_BASE);
    }

    public ProcessingState getState() {
        return ProcessingState.byOrdinal(data.get(STATE_INDEX));
    }

    /** Index of the selected recipe in {@code ProcessingRecipes.candidates(...)} for the current input, or -1. */
    public int getSelectedIndex() {
        return data.get(SELECTED_INDEX) - 1;
    }

    public ProcessingKind getKind() {
        return kind;
    }

    /** Environment at the machine (server computed; cached up to EnvironmentCache.TTL_TICKS). */
    public EnvironmentSnapshot getEnvironment() {
        return EnvironmentSnapshot.of((short) data.get(TEMPERATURE_INDEX), (short) data.get(HUMIDITY_INDEX));
    }

    /** False when part of the sampled range was not loaded (values are then unreliable). */
    public boolean isEnvironmentComplete() {
        return (data.get(ENVIRONMENT_FLAGS_INDEX) & 1) != 0;
    }

    public ConditionStatus getConditionStatus() {
        int ordinal = (data.get(ENVIRONMENT_FLAGS_INDEX) >> 1) & 3;
        return ordinal < ConditionStatus.values().length ? ConditionStatus.values()[ordinal] : ConditionStatus.NONE;
    }

    /** Input slot content as seen by this side (synced to the client like any slot). */
    public ItemStack getInput() {
        return slots.get(ProcessingBlockEntity.INPUT_SLOT).getItem();
    }

    /** Server side machine behind this menu (null on the client). */
    @Nullable
    public ProcessingBlockEntity getBlockEntity() {
        return blockEntity;
    }

    /**
     * Server side. Vanilla's packet handler has already checked the container id, spectator mode and
     * {@link #stillValid}. One button press = {@code ProcessingBlockEntity.MANUAL_MOE_PER_ACTION} μMoE.
     * Machines without a work button (the jump-driven grinder) reject it here, whatever the client sends.
     */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_WORK || blockEntity == null || !blockEntity.acceptsManualButton()) {
            return false;
        }
        blockEntity.applyManualWork();
        return true;
    }

    // ---- Inventory ----------------------------------------------------------------------------------

    @Override
    public boolean stillValid(Player player) {
        return blockEntity == null || Container.stillValidBlockEntity(blockEntity, player);
    }

    /** Shift-click: machine slots → player inventory; player inventory → input slot (else main ↔ hotbar). */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int playerStart = MACHINE_SLOTS;
        int hotbarStart = MACHINE_SLOTS + 27;
        int end = MACHINE_SLOTS + PLAYER_SLOTS;
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, playerStart, end, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, ProcessingBlockEntity.INPUT_SLOT, ProcessingBlockEntity.INPUT_SLOT + 1, false)) {
            boolean fromMain = index < hotbarStart;
            if (!moveItemStackTo(stack, fromMain ? hotbarStart : playerStart, fromMain ? end : hotbarStart, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        // moveItemStackTo may grow/shrink machine stacks in place, which SlotItemHandler does not report.
        // The item type cannot change that way, so only the save flag is needed.
        if (blockEntity != null) {
            blockEntity.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }
}
