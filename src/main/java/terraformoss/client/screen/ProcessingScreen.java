package terraformoss.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import terraformoss.Terraformoss;
import terraformoss.TranslationKeys;
import terraformoss.content.blockentity.ProcessingBlockEntity;
import terraformoss.core.energy.MoeUnits;
import terraformoss.core.processing.ProcessingProgress;
import terraformoss.core.processing.ProcessingState;
import terraformoss.menu.ProcessingMenu;
import terraformoss.network.SelectRecipePayload;
import terraformoss.recipe.ProcessingRecipe;
import terraformoss.recipe.ProcessingRecipes;

/**
 * GUI of all processing machines: input → output, state line, "Progress: 12 / 32 μMoE (37.5%)", progress bar,
 * either a work button or an operation hint, and — when several recipes accept the input — a recipe selection
 * panel on the right. Buttons and selections only send requests; the server decides everything.
 */
public class ProcessingScreen extends AbstractContainerScreen<ProcessingMenu> {
    private static final ResourceLocation TEXTURE = Terraformoss.id("textures/gui/processing.png");
    // Progress bar: frame is part of the background; the fill sprite sits below the background in the texture.
    private static final int BAR_X = 29;
    private static final int BAR_Y = 73;
    private static final int BAR_WIDTH = 118;
    private static final int BAR_HEIGHT = 6;
    private static final int BAR_SPRITE_V = 210;
    private static final int BUTTON_WIDTH = 100;
    private static final int BUTTON_HEIGHT = 18;
    private static final int BOTTOM_AREA_Y = 86;
    private static final int HINT_WIDTH = 160;
    private static final int TEXT_COLOR = 0x404040;

    // Recipe selection panel (right of the main window)
    private static final int PANEL_GAP = 4;
    private static final int PANEL_WIDTH = 112;
    private static final int PANEL_HEADER = 15;
    private static final int ROW_HEIGHT = 20;
    private static final int MAX_ROWS = 5;
    private static final int COLOR_BORDER = 0xFF555555;
    private static final int COLOR_PANEL = 0xFFC6C6C6;
    private static final int COLOR_ROW = 0xFFB0B0B0;
    private static final int COLOR_ROW_HOVER = 0xFFD8D8D8;
    private static final int COLOR_ROW_SELECTED = 0xFF7FB25A;
    private static final int COLOR_INSUFFICIENT = 0xAA0000;

    /** Hint shown instead of the work button, or null to show the button. */
    @Nullable
    private final Component operationHint;
    @Nullable
    private Button workButton;
    /** Same list (same order) as the server computes, from the synced input slot and recipes. */
    private List<RecipeHolder<ProcessingRecipe>> candidates = List.of();
    private int scroll;

    /** Screen with the work button (bare-handed work). */
    public ProcessingScreen(ProcessingMenu menu, Inventory playerInventory, Component title) {
        this(menu, playerInventory, title, null);
    }

    /** Screen without a work button, showing {@code operationHint} instead. */
    public ProcessingScreen(ProcessingMenu menu, Inventory playerInventory, Component title,
                            @Nullable Component operationHint) {
        super(menu, playerInventory, title);
        this.operationHint = operationHint;
        imageWidth = 176;
        imageHeight = 206;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
        if (operationHint == null) {
            workButton = addRenderableWidget(Button.builder(Component.translatable(TranslationKeys.GUI_WORK_BUTTON,
                                    "+" + MoeUnits.format(ProcessingBlockEntity.MANUAL_MOE_PER_ACTION)),
                            button -> pressWork())
                    .bounds(leftPos + (imageWidth - BUTTON_WIDTH) / 2, topPos + BOTTOM_AREA_Y, BUTTON_WIDTH, BUTTON_HEIGHT)
                    .build());
        }
        refreshCandidates();
        updateButton();
    }

    private void pressWork() {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ProcessingMenu.BUTTON_WORK);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshCandidates();
        updateButton();
    }

    /** Enabled only when MoE can actually be applied (the server checks again anyway). */
    private void updateButton() {
        if (workButton != null) {
            ProcessingState state = menu.getState();
            workButton.active = state == ProcessingState.READY || state == ProcessingState.PROCESSING;
        }
    }

    // ---- Recipe selection panel ---------------------------------------------------------------------

    private void refreshCandidates() {
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        List<RecipeHolder<ProcessingRecipe>> current =
                ProcessingRecipes.candidates(minecraft.level.getRecipeManager(), menu.getKind(), menu.getInput());
        if (!current.equals(candidates)) {
            candidates = current;
            scroll = Mth.clamp(scroll, 0, maxScroll());
        }
    }

    /** The panel is only needed when the player has to choose (one candidate is selected automatically). */
    private boolean panelVisible() {
        return candidates.size() >= 2;
    }

    private int visibleRows() {
        return Math.min(MAX_ROWS, candidates.size());
    }

    private int maxScroll() {
        return Math.max(0, candidates.size() - MAX_ROWS);
    }

    private int panelX() {
        return leftPos + imageWidth + PANEL_GAP;
    }

    private int panelY() {
        return topPos;
    }

    private int panelHeight() {
        return PANEL_HEADER + visibleRows() * ROW_HEIGHT + 4;
    }

    /** Screen area of the selection panel, so JEI keeps its overlay clear of it. */
    public List<Rect2i> getExtraAreas() {
        return panelVisible() ? List.of(new Rect2i(panelX(), panelY(), PANEL_WIDTH, panelHeight())) : List.of();
    }

    /** Candidate index under the mouse, or -1. */
    private int rowAt(double mouseX, double mouseY) {
        if (!panelVisible()) {
            return -1;
        }
        int x = panelX() + 3;
        int top = panelY() + PANEL_HEADER;
        if (mouseX < x || mouseX >= panelX() + PANEL_WIDTH - 3 || mouseY < top) {
            return -1;
        }
        int row = (int) ((mouseY - top) / ROW_HEIGHT);
        return row < visibleRows() ? scroll + row : -1;
    }

    private boolean isOverPanel(double mouseX, double mouseY) {
        return panelVisible() && mouseX >= panelX() && mouseX < panelX() + PANEL_WIDTH
                && mouseY >= panelY() && mouseY < panelY() + panelHeight();
    }

    private boolean insufficient(ProcessingRecipe recipe) {
        return menu.getInput().getCount() < recipe.inputCount();
    }

    private void renderPanel(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = panelX();
        int y = panelY();
        int height = panelHeight();
        graphics.fill(x, y, x + PANEL_WIDTH, y + height, COLOR_BORDER);
        graphics.fill(x + 1, y + 1, x + PANEL_WIDTH - 1, y + height - 1, COLOR_PANEL);
        graphics.drawString(font, Component.translatable(TranslationKeys.GUI_RECIPE_SELECT_TITLE), x + 5, y + 4,
                TEXT_COLOR, false);
        if (scroll > 0) {
            graphics.drawString(font, "▲", x + PANEL_WIDTH - 10, y + 4, TEXT_COLOR, false);
        }
        if (scroll < maxScroll()) {
            graphics.drawString(font, "▼", x + PANEL_WIDTH - 18, y + 4, TEXT_COLOR, false);
        }
        int selected = menu.getSelectedIndex();
        int hovered = rowAt(mouseX, mouseY);
        for (int row = 0; row < visibleRows(); row++) {
            int index = scroll + row;
            ProcessingRecipe recipe = candidates.get(index).value();
            int top = y + PANEL_HEADER + row * ROW_HEIGHT;
            int color = index == selected ? COLOR_ROW_SELECTED : index == hovered ? COLOR_ROW_HOVER : COLOR_ROW;
            graphics.fill(x + 3, top, x + PANEL_WIDTH - 3, top + ROW_HEIGHT - 1, color);
            graphics.renderItem(recipe.result(), x + 5, top + 1);
            graphics.renderItemDecorations(font, recipe.result(), x + 5, top + 1);
            Component counts = Component.translatable(TranslationKeys.GUI_RECIPE_SELECT_COUNTS,
                    recipe.inputCount(), recipe.result().getCount());
            graphics.drawString(font, counts, x + 24, top + 1, insufficient(recipe) ? COLOR_INSUFFICIENT : TEXT_COLOR, false);
            graphics.drawString(font, MoeUnits.format(recipe.requiredMoe()), x + 24, top + 10, TEXT_COLOR, false);
        }
        if (hovered >= 0) {
            graphics.renderComponentTooltip(font, tooltip(candidates.get(hovered).value(), hovered == selected),
                    mouseX, mouseY);
        }
    }

    private List<Component> tooltip(ProcessingRecipe recipe, boolean selected) {
        List<Component> lines = new ArrayList<>();
        ItemStack result = recipe.result();
        lines.add(Component.translatable(TranslationKeys.GUI_RECIPE_SELECT_OUTPUT, result.getHoverName(), result.getCount()));
        lines.add(Component.translatable(TranslationKeys.GUI_RECIPE_SELECT_INPUT, menu.getInput().getHoverName(),
                recipe.inputCount()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(TranslationKeys.GUI_RECIPE_SELECT_MOE, MoeUnits.format(recipe.requiredMoe()))
                .withStyle(ChatFormatting.GRAY));
        if (insufficient(recipe)) {
            lines.add(Component.translatable(TranslationKeys.GUI_RECIPE_SELECT_INSUFFICIENT).withStyle(ChatFormatting.RED));
        }
        if (selected) {
            lines.add(Component.translatable(TranslationKeys.GUI_RECIPE_SELECT_SELECTED).withStyle(ChatFormatting.GREEN));
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = rowAt(mouseX, mouseY);
        if (index >= 0 && button == 0) {
            PacketDistributor.sendToServer(new SelectRecipePayload(menu.containerId, candidates.get(index).id()));
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            }
            return true;
        }
        if (isOverPanel(mouseX, mouseY)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isOverPanel(mouseX, mouseY)) {
            scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** Clicking the panel while carrying an item must not drop the item. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        return !isOverPanel(mouseX, mouseY) && super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseButton);
    }

    // ---- Rendering ----------------------------------------------------------------------------------

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (panelVisible()) {
            renderPanel(graphics, mouseX, mouseY);
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        long required = menu.getRequiredMoe();
        int filled = (int) Math.round(ProcessingProgress.ratio(menu.getProgress(), required) * BAR_WIDTH);
        if (filled > 0) {
            graphics.blit(TEXTURE, leftPos + BAR_X, topPos + BAR_Y, 0, BAR_SPRITE_V, filled, BAR_HEIGHT);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        ProcessingState state = menu.getState();
        drawCentered(graphics, Component.translatable(TranslationKeys.processingState(state)).getVisualOrderText(), 47);
        long required = menu.getRequiredMoe();
        if (required > 0) {
            long progress = menu.getProgress();
            String percent = String.format(Locale.ROOT, "%.1f", ProcessingProgress.ratio(progress, required) * 100);
            drawCentered(graphics, Component.translatable(TranslationKeys.GUI_PROCESSING_PROGRESS,
                    MoeUnits.formatProgress(progress, required), percent).getVisualOrderText(), 59);
        }
        if (operationHint != null) {
            int y = BOTTOM_AREA_Y;
            for (FormattedCharSequence line : font.split(operationHint, HINT_WIDTH)) {
                drawCentered(graphics, line, y);
                y += font.lineHeight + 1;
            }
        }
    }

    private void drawCentered(GuiGraphics graphics, FormattedCharSequence text, int y) {
        graphics.drawString(font, text, (imageWidth - font.width(text)) / 2, y, TEXT_COLOR, false);
    }
}
