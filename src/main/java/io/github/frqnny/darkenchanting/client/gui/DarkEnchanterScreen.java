package io.github.frqnny.darkenchanting.client.gui;

import io.github.frqnny.darkenchanting.DarkEnchanting;
import io.github.frqnny.darkenchanting.blockentity.RavenDarkEnchanterBlockEntity;
import io.github.frqnny.darkenchanting.config.DarkEnchantingConfig;
import io.github.frqnny.darkenchanting.menu.DarkEnchanterMenu;
import io.github.frqnny.darkenchanting.network.ApplyEnchantmentsPacket;
import io.github.frqnny.darkenchanting.network.ApplyInfusionPacket;
import io.github.frqnny.darkenchanting.network.ApplyRepairPacket;
import io.github.frqnny.darkenchanting.network.SetRavenStatsPacket;
import io.github.frqnny.darkenchanting.rules.EnchantingContext;
import io.github.frqnny.darkenchanting.rules.EnchantingRules;
import io.github.frqnny.darkenchanting.rules.Infusion;
import io.github.frqnny.darkenchanting.rules.SyncedTableStats;
import io.github.frqnny.darkenchanting.rules.VanillaRules;
import io.github.frqnny.darkenchanting.util.BookcaseUtils;
import io.github.frqnny.darkenchanting.util.CostUtils;
import io.github.frqnny.darkenchanting.util.EnchantingUtils;
import io.github.frqnny.darkenchanting.util.PlayerUtils;
import io.github.frqnny.darkenchanting.util.SearchUtils;
import io.github.frqnny.darkenchanting.util.TagUtils;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Client UI of the Dark Enchanter: an item slot, a searchable scrollable list of enchantment sliders, Enchant (E) /
 * Repair (R) / Infuse (I) buttons and a cost summary drawn as a tooltip to the left of the window.
 */
public class DarkEnchanterScreen extends AbstractContainerScreen<DarkEnchanterMenu> {
    private static final Identifier TABLE_BACKGROUND = DarkEnchanting.id("textures/gui/background_table.png");
    private static final int TABLE_BG_WIDTH = 143;
    private static final int TABLE_BG_HEIGHT = 138;
    private static final int TABLE_BG_Y = 32;
    private static final int TABLE_BG_TOP_ROWS = 98;
    private static final int TABLE_BG_SKIPPED_ROWS = 28;

    // The cost summary is drawn as a tooltip panel left of the window, with this gap to the window edge.
    private static final int COST_PANEL_GAP = 4;
    private static final int COST_PANEL_Y = 33;
    private static final int RAVEN_COST_PANEL_Y = 19;
    // Tooltips are drawn 12 px right of the given x and get a 3 px frame on each side.
    private static final int TOOLTIP_OFFSET = 12;
    private static final int TOOLTIP_FRAME = 3;
    // Room reserved for growing numbers (XP amounts) in the summary.
    private static final int COST_PANEL_SLACK = 24;

    // Search bar above the enchantment list
    private static final int SEARCH_X = 64;
    private static final int SEARCH_Y = 16;
    private static final int SEARCH_WIDTH = 151;
    private static final int SEARCH_HEIGHT = 14;

    // Layout (relative to leftPos/topPos)
    public static final int LIST_X = 65;
    public static final int LIST_Y = 33;
    public static final int LIST_WIDTH = 142;
    public static final int LIST_HEIGHT = 107;
    private static final int SCROLLBAR_X = LIST_X + LIST_WIDTH;
    private static final int SCROLLBAR_WIDTH = 8;
    private static final int SLIDER_X = LIST_X + 1;
    private static final int SLIDER_WIDTH = 140;
    private static final int SLIDER_HEIGHT = 18;
    private static final int SLIDER_SPACING = 2;
    private static final int ROW_HEIGHT = SLIDER_HEIGHT + SLIDER_SPACING;

    // Left-bottom vanilla-styled Raven Stats panel (below the top-left native tooltip; keeps main window 235x240 so JEI on the right is unaffected)
    private static final int RAVEN_PANEL_Y = 116;
    private static final int RAVEN_PANEL_PADDING = 5;
    private static final int RAVEN_CONTROL_MIN_WIDTH = 108;
    private static final int RAVEN_CONTROL_HEIGHT = 16;
    private static final int RAVEN_CONTROL_SPACING = 2;
    private static final int RAVEN_HEADER_HEIGHT = 17;
    private static final int RAVEN_PANEL_HEIGHT = RAVEN_HEADER_HEIGHT + 5 * RAVEN_CONTROL_HEIGHT + 4 * RAVEN_CONTROL_SPACING + RAVEN_PANEL_PADDING;

    private final Player player;
    private final Object2IntMap<Holder<Enchantment>> enchantmentsToApply = new Object2IntOpenHashMap<>(15);
    private final Object2IntMap<Holder<Enchantment>> enchantmentsOnStack = new Object2IntOpenHashMap<>(15);
    private final Map<Holder<Enchantment>, EnchantmentSlider> sliderCache = new HashMap<>();
    private final List<EnchantmentSlider> enchantmentSliders = new ArrayList<>();

    private EditBox searchBox;
    private String searchQuery = "";

    private Button enchantButton;
    private Button repairButton;
    private Button infuseButton;
    private boolean enchantEnabled;
    private boolean repairEnabled;
    private boolean infuseEnabled;
    private boolean enchantmentsUnchanged = true;
    private int playerTotalExperience = 0;
    @Nullable
    private Infusion infusion;
    private int infusionCost = 0;

    private ItemStack lastStack = ItemStack.EMPTY;
    private EnchantingContext context = VanillaRules.INSTANCE;
    private int enchantCost = 0;
    private int repairCost = 0;
    private int bookshelfDiscount = 0;
    private String bookcaseStats1 = "";
    private String bookcaseStats2 = "";
    private String bookcaseStats3 = "";

    private double scrollAmount;
    private EnchantmentSlider draggingSlider;
    private boolean draggingScrollbar;

    private boolean hasRavenPanel;
    private int ravenPanelX;
    private int ravenPanelY;
    private int ravenPanelWidth = RAVEN_CONTROL_MIN_WIDTH + RAVEN_PANEL_PADDING * 2;
    private int lastRavenStatsHash = Integer.MIN_VALUE;
    private int lastSyncedStatsRevision = -1;
    private RavenStatSlider ravenEternaSlider;
    private RavenStatSlider ravenQuantaSlider;
    private RavenStatSlider ravenArcanaSlider;
    private Button ravenStabilityButton;
    private Button ravenTreasureButton;
    private boolean ravenStable;
    private boolean ravenTreasure;
    private RavenStatSlider draggingRavenSlider;

    public DarkEnchanterScreen(DarkEnchanterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, DarkEnchanterMenu.WIDTH, DarkEnchanterMenu.HEIGHT);
        this.player = playerInventory.player;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = DarkEnchanterMenu.INVENTORY_X - 1;
        this.inventoryLabelY = DarkEnchanterMenu.INVENTORY_LABEL_Y;
    }

    @Override
    protected void init() {
        super.init();
        RavenDarkEnchanterBlockEntity raven = this.getRavenBlockEntity();
        this.hasRavenPanel = raven != null;
        this.ravenPanelWidth = this.hasRavenPanel
                ? this.computeRavenControlWidth() + RAVEN_PANEL_PADDING * 2
                : RAVEN_CONTROL_MIN_WIDTH + RAVEN_PANEL_PADDING * 2;
        this.leftPos = this.computeLeftPos();

        this.searchBox = this.addRenderableWidget(new EditBox(
                this.font,
                this.leftPos + SEARCH_X, this.topPos + SEARCH_Y, SEARCH_WIDTH, SEARCH_HEIGHT,
                Component.translatable("gui.dark_enchanting.search")));
        this.searchBox.setHint(Component.translatable("gui.dark_enchanting.search").withStyle(ChatFormatting.DARK_GRAY));
        this.searchBox.setMaxLength(64);
        this.searchBox.setValue(this.searchQuery);
        this.searchBox.setResponder(this::onSearchChanged);

        this.enchantButton = this.addRenderableWidget(Button.builder(Component.literal("E"), b -> this.enchant())
                .bounds(this.leftPos + 35, this.topPos + 60, 20, 20)
                .build());
        this.repairButton = this.addRenderableWidget(Button.builder(Component.literal("R"), b -> this.repair())
                .bounds(this.leftPos + 35, this.topPos + 85, 20, 20)
                .build());
        // Only shown for items the active rules can infuse (Apothic Enchanting's enchanting recipes)
        this.infuseButton = this.addRenderableWidget(Button.builder(Component.literal("I"), b -> this.infuse())
                .bounds(this.leftPos + 35, this.topPos + 110, 20, 20)
                .build());

        this.initRavenPanel(raven);

        for (EnchantmentSlider slider : this.sliderCache.values()) {
            slider.setX(this.leftPos + SLIDER_X);
        }

        ItemStack current = this.menu.getEnchantStack();
        if (!ItemStack.matches(this.lastStack, current) || this.lastStack.isEmpty()) {
            this.onStackUpdate(current);
        } else {
            this.updateEnchantButton();
            this.updateRepairButton();
            this.updateInfuseButton();
        }
    }

    private void onSearchChanged(String query) {
        if (!query.equals(this.searchQuery)) {
            this.searchQuery = query;
            this.scrollAmount = 0;
            this.fillBox();
        }
    }

    @Nullable
    private RavenDarkEnchanterBlockEntity getRavenBlockEntity() {
        if (!EnchantingRules.get().supportsTableStats()) {
            return null;
        }
        return this.menu.access.evaluate((level, pos) ->
                        level.getBlockEntity(pos) instanceof RavenDarkEnchanterBlockEntity raven
                                ? Optional.of(raven)
                                : Optional.<RavenDarkEnchanterBlockEntity>empty())
                .flatMap(opt -> opt)
                .orElse(null);
    }

    private int computeRavenControlWidth() {
        int maxText = this.font.width(Component.translatable("gui.dark_enchanting.raven.title"));
        maxText = Math.max(maxText, this.font.width(Component.translatable("gui.apothic_enchanting.enchant.eterna").append(": 100")));
        maxText = Math.max(maxText, this.font.width(Component.translatable("gui.apothic_enchanting.enchant.quanta").append(": 100%")));
        maxText = Math.max(maxText, this.font.width(Component.translatable("gui.apothic_enchanting.enchant.arcana").append(": 100%")));
        maxText = Math.max(maxText, this.font.width(ravenToggleLabel("gui.apothic_enchanting.enchant.stability", ChatFormatting.YELLOW, true)));
        maxText = Math.max(maxText, this.font.width(ravenToggleLabel("gui.apothic_enchanting.enchant.stability", ChatFormatting.YELLOW, false)));
        maxText = Math.max(maxText, this.font.width(ravenToggleLabel("gui.dark_enchanting.raven.treasure", ChatFormatting.GOLD, true)));
        maxText = Math.max(maxText, this.font.width(ravenToggleLabel("gui.dark_enchanting.raven.treasure", ChatFormatting.GOLD, false)));
        return Math.max(RAVEN_CONTROL_MIN_WIDTH, maxText + 14);
    }

    private void initRavenPanel(@Nullable RavenDarkEnchanterBlockEntity raven) {
        this.ravenEternaSlider = null;
        this.ravenQuantaSlider = null;
        this.ravenArcanaSlider = null;
        this.ravenStabilityButton = null;
        this.ravenTreasureButton = null;
        this.draggingRavenSlider = null;
        if (raven == null) {
            this.lastRavenStatsHash = Integer.MIN_VALUE;
            return;
        }

        this.ravenPanelX = Math.max(2, this.leftPos - COST_PANEL_GAP - this.ravenPanelWidth);
        this.ravenPanelY = this.topPos + RAVEN_PANEL_Y;
        this.ravenStable = raven.isStable();
        this.ravenTreasure = raven.isTreasure();
        this.lastRavenStatsHash = raven.statsRevisionHash();

        int cx = this.ravenPanelX + RAVEN_PANEL_PADDING;
        int cy = this.ravenPanelY + RAVEN_HEADER_HEIGHT;
        int controlWidth = this.ravenPanelWidth - RAVEN_PANEL_PADDING * 2;
        int step = RAVEN_CONTROL_HEIGHT + RAVEN_CONTROL_SPACING;
        int maxEterna = EnchantingRules.get().maxPlayerEterna(this.player);

        this.ravenEternaSlider = this.addRenderableWidget(new RavenStatSlider(
                cx, cy, controlWidth, RAVEN_CONTROL_HEIGHT,
                "gui.apothic_enchanting.enchant.eterna", ChatFormatting.GREEN,
                Math.min(raven.getEterna(), maxEterna), maxEterna, "", v -> this.onRavenStatsChanged()));
        this.ravenQuantaSlider = this.addRenderableWidget(new RavenStatSlider(
                cx, cy + step, controlWidth, RAVEN_CONTROL_HEIGHT,
                "gui.apothic_enchanting.enchant.quanta", ChatFormatting.RED,
                raven.getQuanta(), 100, "%", v -> this.onRavenStatsChanged()));
        this.ravenArcanaSlider = this.addRenderableWidget(new RavenStatSlider(
                cx, cy + step * 2, controlWidth, RAVEN_CONTROL_HEIGHT,
                "gui.apothic_enchanting.enchant.arcana", ChatFormatting.DARK_PURPLE,
                raven.getArcana(), 100, "%", v -> this.onRavenStatsChanged()));
        this.ravenStabilityButton = this.addRenderableWidget(Button.builder(
                        ravenToggleLabel("gui.apothic_enchanting.enchant.stability", ChatFormatting.YELLOW, this.ravenStable),
                        b -> {
                            this.ravenStable = !this.ravenStable;
                            b.setMessage(ravenToggleLabel("gui.apothic_enchanting.enchant.stability", ChatFormatting.YELLOW, this.ravenStable));
                            this.onRavenStatsChanged();
                        })
                .bounds(cx, cy + step * 3, controlWidth, RAVEN_CONTROL_HEIGHT)
                .build());
        this.ravenTreasureButton = this.addRenderableWidget(Button.builder(
                        ravenToggleLabel("gui.dark_enchanting.raven.treasure", ChatFormatting.GOLD, this.ravenTreasure),
                        b -> {
                            this.ravenTreasure = !this.ravenTreasure;
                            b.setMessage(ravenToggleLabel("gui.dark_enchanting.raven.treasure", ChatFormatting.GOLD, this.ravenTreasure));
                            this.onRavenStatsChanged();
                        })
                .bounds(cx, cy + step * 4, controlWidth, RAVEN_CONTROL_HEIGHT)
                .build());
    }

    private static Component ravenToggleLabel(String statKey, ChatFormatting color, boolean enabled) {
        Component value = enabled
                ? CommonComponents.GUI_YES.copy().withStyle(ChatFormatting.GREEN)
                : CommonComponents.GUI_NO.copy().withStyle(ChatFormatting.GRAY);
        return Component.empty()
                .append(Component.translatable(statKey).withStyle(color))
                .append(": ")
                .append(value);
    }

    private void onRavenStatsChanged() {
        if (this.menu.getSyncedTableStatsRevision() != this.lastSyncedStatsRevision) {
            this.refreshForContextChange();
            return;
        }
        RavenDarkEnchanterBlockEntity raven = this.getRavenBlockEntity();
        if (raven == null || this.ravenEternaSlider == null) {
            return;
        }
        int eterna = this.ravenEternaSlider.getIntValue();
        int quanta = this.ravenQuantaSlider.getIntValue();
        int arcana = this.ravenArcanaSlider.getIntValue();
        raven.setClientStats(eterna, quanta, arcana, this.ravenStable, this.ravenTreasure);
        this.lastRavenStatsHash = raven.statsRevisionHash();
        ClientPacketDistributor.sendToServer(new SetRavenStatsPacket(eterna, quanta, arcana, this.ravenStable, this.ravenTreasure));
        this.refreshForContextChange();
    }

    private void syncRavenWidgetsFromEntity(RavenDarkEnchanterBlockEntity raven) {
        if (this.ravenEternaSlider == null) {
            return;
        }
        this.ravenEternaSlider.setIntValue(raven.getEterna());
        this.ravenQuantaSlider.setIntValue(raven.getQuanta());
        this.ravenArcanaSlider.setIntValue(raven.getArcana());
        this.ravenStable = raven.isStable();
        this.ravenTreasure = raven.isTreasure();
        this.ravenStabilityButton.setMessage(ravenToggleLabel("gui.apothic_enchanting.enchant.stability", ChatFormatting.YELLOW, this.ravenStable));
        this.ravenTreasureButton.setMessage(ravenToggleLabel("gui.dark_enchanting.raven.treasure", ChatFormatting.GOLD, this.ravenTreasure));
    }

    private EnchantingContext createContext(ItemStack stack) {
        SyncedTableStats synced = this.menu.getSyncedTableStats();
        return this.menu.access.evaluate((level, pos) -> EnchantingRules.get().createContext(level, pos, stack, this.player, synced))
                .orElseGet(() -> EnchantingRules.get().createContext(null, null, stack, this.player, synced));
    }

    private void refreshForContextChange() {
        ItemStack stack = this.menu.getEnchantStack();
        this.lastSyncedStatsRevision = this.menu.getSyncedTableStatsRevision();
        this.context = this.createContext(stack);
        this.infusion = this.context.findInfusion(stack);

        for (var entry : this.enchantmentsToApply.object2IntEntrySet()) {
            Holder<Enchantment> ench = entry.getKey();
            int owned = this.enchantmentsOnStack.getOrDefault(ench, 0);
            int maxAllowed = this.context.isOffered(ench)
                    ? EnchantingUtils.getSelectableMaxLevel(ench, this.enchantmentsOnStack, this.context)
                    : owned;
            if (entry.getIntValue() > maxAllowed) {
                entry.setValue(maxAllowed);
            }
        }

        this.sliderCache.clear();
        this.draggingSlider = null;
        this.fillBox();
        this.recalculateEnchantmentCost();
        this.recalculateRepairCost();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        ItemStack current = this.menu.getEnchantStack();
        if (!ItemStack.matches(this.lastStack, current)) {
            this.onStackUpdate(current);
            return;
        }
        if (this.menu.getSyncedTableStatsRevision() != this.lastSyncedStatsRevision) {
            this.refreshForContextChange();
            return;
        }
        RavenDarkEnchanterBlockEntity raven = this.getRavenBlockEntity();
        if (raven != null && raven.statsRevisionHash() != this.lastRavenStatsHash) {
            this.lastRavenStatsHash = raven.statsRevisionHash();
            this.syncRavenWidgetsFromEntity(raven);
            this.refreshForContextChange();
        }
    }

    private void onStackUpdate(ItemStack stack) {
        boolean switchedItem = stack.isEmpty() || !ItemStack.isSameItem(this.lastStack, stack);
        this.lastStack = stack.copy();
        this.enchantmentsOnStack.clear();
        this.enchantmentsToApply.clear();
        this.sliderCache.clear();
        this.draggingSlider = null;
        this.scrollAmount = 0;

        if (switchedItem && !this.searchQuery.isEmpty()) {
            this.searchQuery = "";
            if (this.searchBox != null) {
                this.searchBox.setValue("");
            }
        }

        Object2IntMap<Holder<Enchantment>> current = EnchantingUtils.getEnchantments(stack);
        for (var entry : current.object2IntEntrySet()) {
            this.enchantmentsToApply.putIfAbsent(entry.getKey(), entry.getIntValue());
            this.enchantmentsOnStack.put(entry.getKey(), entry.getIntValue());
        }
        // The same rules the server checks against, preferring server-synced shelf stats over client block entities.
        this.lastSyncedStatsRevision = this.menu.getSyncedTableStatsRevision();
        this.context = this.createContext(stack);
        this.infusion = this.context.findInfusion(stack);

        this.fillBox();
        this.recalculateEnchantmentCost();
        this.recalculateRepairCost();
    }

    private void fillBox() {
        this.populateList();
        this.clampScroll();
    }

    private void populateList() {
        this.enchantmentSliders.clear();
        ItemStack stack = this.menu.getEnchantStack();
        for (Holder<Enchantment> enchantment : EnchantingUtils.getDisplayEnchantments(
                this.player.registryAccess(), stack, this.enchantmentsOnStack, this.context)) {
            if (!SearchUtils.matchesEnchantment(enchantment, this.searchQuery)) {
                continue;
            }
            List<Holder<Enchantment>> conflicts = EnchantingUtils.getConflicts(
                    enchantment, this.enchantmentsToApply, this.enchantmentsOnStack);
            int owned = this.enchantmentsOnStack.getInt(enchantment);
            boolean lockedByConflict = owned <= 0 && !conflicts.isEmpty();
            int maxLevel = !conflicts.isEmpty()
                    ? owned
                    : EnchantingUtils.getSelectableMaxLevel(enchantment, this.enchantmentsOnStack, this.context);

            EnchantmentSlider slider = this.sliderCache.computeIfAbsent(enchantment, this::createSlider);
            slider.setConflictState(lockedByConflict, maxLevel);
            this.updateSliderTooltip(slider, enchantment, owned, conflicts, lockedByConflict);
            this.enchantmentSliders.add(slider);
        }
    }

    private EnchantmentSlider createSlider(Holder<Enchantment> enchantment) {
        int value = this.enchantmentsToApply.containsKey(enchantment) ? this.enchantmentsToApply.getInt(enchantment) : 0;
        int maxLevel = EnchantingUtils.getSelectableMaxLevel(enchantment, this.enchantmentsOnStack, this.context);
        return new EnchantmentSlider(this.leftPos + SLIDER_X, 0, SLIDER_WIDTH, SLIDER_HEIGHT, enchantment, Math.max(0, value),
                maxLevel, this.context.isTreasure(enchantment),
                level -> this.onSliderValueChange(enchantment, level));
    }

    private void updateSliderTooltip(EnchantmentSlider slider,
                                     Holder<Enchantment> enchantment,
                                     int owned,
                                     List<Holder<Enchantment>> conflicts,
                                     boolean lockedByConflict) {
        List<Component> lines = new ArrayList<>(3);
        if (DarkEnchantingConfig.showEnchantmentDescriptions()) {
            Component description = EnchantmentSlider.getDescription(enchantment);
            if (description != null) {
                lines.add(description);
            }
        }
        if (!conflicts.isEmpty()) {
            lines.add(Component.translatable("gui.dark_enchanting.incompatible_with", formatConflictNames(conflicts))
                    .withStyle(ChatFormatting.RED));
        }
        if (!lockedByConflict) {
            Component hint = this.context.levelHint(enchantment, owned);
            if (hint != null) {
                lines.add(hint);
            }
        }
        if (lines.isEmpty()) {
            slider.setTooltip(null);
            return;
        }
        // Always lead with the enchantment name as a dedicated title line so vanilla's title gap and tooltip
        // mods (e.g. Modern UI's title separator) fall under the name instead of splitting a wrapped description.
        ChatFormatting titleColor = TagUtils.isCurse(enchantment)
                ? ChatFormatting.RED
                : (this.context.isTreasure(enchantment) ? ChatFormatting.BLUE : ChatFormatting.WHITE);
        lines.add(0, enchantment.value().description().copy().withStyle(titleColor));
        slider.setTooltip(Tooltip.create(joinLines(lines)));
    }

    private static Component formatConflictNames(List<Holder<Enchantment>> conflicts) {
        Component separator = Component.translatable("gui.dark_enchanting.list_separator");
        MutableComponent joined = Component.empty();
        for (int i = 0; i < conflicts.size(); i++) {
            if (i > 0) {
                joined.append(separator);
            }
            joined.append(conflicts.get(i).value().description());
        }
        return joined;
    }

    private static Component joinLines(List<Component> lines) {
        MutableComponent text = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                text.append(CommonComponents.NEW_LINE);
            }
            text.append(lines.get(i));
        }
        return text;
    }

    private void onSliderValueChange(Holder<Enchantment> enchantment, int level) {
        this.enchantmentsToApply.put(enchantment, level);
        this.fillBox();
        this.recalculateEnchantmentCost();
    }

    private void recalculateEnchantmentCost() {
        this.menu.access.execute((level, pos) -> {
            int totalExperience = PlayerUtils.syncAndGetTotalExperience(this.player);
            this.playerTotalExperience = totalExperience;
            this.enchantCost = BookcaseUtils.applyDiscount(CostUtils.getExperienceCost(this.enchantmentsToApply, this.enchantmentsOnStack, this.context), level, pos);

            this.bookcaseStats1 = BookcaseUtils.getObsidianCount(level, pos) ? "☆" : "";
            this.bookcaseStats2 = BookcaseUtils.getObsidianCount2(level, pos) ? "☆" : "";
            this.bookcaseStats3 = BookcaseUtils.getConduits(level, pos) ? "☆" : "";
            this.bookshelfDiscount = (int) (BookcaseUtils.getDiscount(level, pos) * 100);
            this.infusionCost = this.infusion == null ? 0 : BookcaseUtils.applyDiscount(this.infusion.experienceCost(), level, pos);
            this.infuseEnabled = this.infusion != null && this.infusion.isAvailable()
                    && (totalExperience >= this.infusionCost || this.player.isCreative());

            boolean unchanged = true;
            for (var entry : this.enchantmentsToApply.object2IntEntrySet()) {
                Holder<Enchantment> enchantment = entry.getKey();
                if (!this.enchantmentsOnStack.containsKey(enchantment) || this.enchantmentsOnStack.getInt(enchantment) != entry.getIntValue()) {
                    unchanged = false;
                }
            }

            if (unchanged) {
                for (var entry : this.enchantmentsOnStack.object2IntEntrySet()) {
                    Holder<Enchantment> enchantment = entry.getKey();
                    if (!this.enchantmentsToApply.containsKey(enchantment) || this.enchantmentsToApply.getInt(enchantment) != entry.getIntValue()) {
                        unchanged = false;
                    }
                }
            }
            this.enchantmentsUnchanged = unchanged;

            boolean hasItem = !this.menu.getEnchantStack().isEmpty();
            this.enchantEnabled = hasItem && ((totalExperience >= this.enchantCost && !unchanged) || this.player.isCreative());
        });
        this.updateEnchantButton();
        this.updateInfuseButton();
    }

    private void recalculateRepairCost() {
        ItemStack stack = this.menu.getEnchantStack();
        this.menu.access.execute((level, pos) -> {
            this.playerTotalExperience = PlayerUtils.syncAndGetTotalExperience(this.player);
            this.repairCost = BookcaseUtils.applyDiscount(CostUtils.getRepairCost(stack), level, pos);
        });
        this.repairEnabled = !stack.isEmpty()
                && ((stack.isDamaged() && this.playerTotalExperience >= this.repairCost) || this.player.isCreative());
        this.updateRepairButton();
    }

    private void enchant() {
        ClientPacketDistributor.sendToServer(ApplyEnchantmentsPacket.fromHolders(this.enchantmentsToApply));
    }

    private void repair() {
        ClientPacketDistributor.sendToServer(new ApplyRepairPacket());
    }

    private void infuse() {
        ClientPacketDistributor.sendToServer(new ApplyInfusionPacket());
    }

    private void updateEnchantButton() {
        if (this.enchantButton == null) {
            return;
        }
        this.enchantButton.active = this.enchantEnabled;
        List<Component> lines = new ArrayList<>(2);
        lines.add(Component.translatable("gui.dark_enchanting.enchant"));
        if (!this.enchantEnabled) {
            if (this.menu.getEnchantStack().isEmpty()) {
                lines.add(Component.translatable("gui.dark_enchanting.reason.no_item").withStyle(ChatFormatting.GRAY));
            } else if (this.enchantmentsUnchanged) {
                lines.add(Component.translatable("gui.dark_enchanting.reason.no_changes").withStyle(ChatFormatting.GRAY));
            } else if (this.playerTotalExperience < this.enchantCost) {
                lines.add(Component.translatable("gui.dark_enchanting.reason.not_enough_xp", this.enchantCost - this.playerTotalExperience)
                        .withStyle(ChatFormatting.RED));
            }
        }
        this.enchantButton.setTooltip(Tooltip.create(joinLines(lines)));
    }

    private void updateRepairButton() {
        if (this.repairButton == null) {
            return;
        }
        this.repairButton.active = this.repairEnabled;
        List<Component> lines = new ArrayList<>(2);
        lines.add(Component.translatable("gui.dark_enchanting.repair"));
        if (!this.repairEnabled) {
            ItemStack stack = this.menu.getEnchantStack();
            if (stack.isEmpty()) {
                lines.add(Component.translatable("gui.dark_enchanting.reason.no_item").withStyle(ChatFormatting.GRAY));
            } else if (!stack.isDamaged()) {
                lines.add(Component.translatable("gui.dark_enchanting.reason.not_damaged").withStyle(ChatFormatting.GRAY));
            } else if (this.playerTotalExperience < this.repairCost) {
                lines.add(Component.translatable("gui.dark_enchanting.reason.not_enough_xp", this.repairCost - this.playerTotalExperience)
                        .withStyle(ChatFormatting.RED));
            }
        }
        this.repairButton.setTooltip(Tooltip.create(joinLines(lines)));
    }

    /** The tooltip lists the result and the recipe's requirements, then the price once the table meets them. */
    private void updateInfuseButton() {
        if (this.infuseButton == null) {
            return;
        }
        this.infuseButton.visible = this.infusion != null;
        this.infuseButton.active = this.infuseEnabled;
        if (this.infusion == null) {
            this.infuseButton.setTooltip(null);
            return;
        }
        List<Component> lines = new ArrayList<>(this.infusion.describe());
        if (this.infusion.isAvailable()) {
            boolean affordable = this.playerTotalExperience >= this.infusionCost || this.player.isCreative();
            MutableComponent costLine = Component.translatable("gui.dark_enchanting.pay", this.infusionCost);
            if (!affordable) {
                costLine.withStyle(ChatFormatting.RED);
            }
            lines.add(costLine);
            if (!affordable) {
                lines.add(Component.translatable("gui.dark_enchanting.reason.not_enough_xp", this.infusionCost - this.playerTotalExperience)
                        .withStyle(ChatFormatting.RED));
            }
        }
        this.infuseButton.setTooltip(Tooltip.create(joinLines(lines)));
    }

    private List<Component> getCostSummary() {
        Component enchantLine = this.enchantCost >= 0
                ? Component.translatable("gui.dark_enchanting.pay", this.enchantCost)
                : Component.translatable("gui.dark_enchanting.receive", -this.enchantCost);

        Component enchantHeader = Component.translatable("gui.dark_enchanting.enchant_cost").withStyle(ChatFormatting.DARK_GREEN);
        Component repairHeader = Component.translatable("gui.dark_enchanting.repair_cost").withStyle(ChatFormatting.BLUE);
        Component repairLine = Component.translatable("gui.dark_enchanting.pay", this.repairCost);
        Component shrineHeader = Component.translatable("gui.dark_enchanting.shrine_discount").withStyle(ChatFormatting.DARK_PURPLE);
        Component shrineLine = Component.literal(this.bookcaseStats1 + this.bookcaseStats2 + this.bookcaseStats3 + " " + this.bookshelfDiscount + " %");
        Component experienceLine = Component.translatable("gui.dark_enchanting.you_have", PlayerUtils.getTotalExperience(this.player)).withStyle(ChatFormatting.GOLD);

        // On the Raven Dark Enchanter, table stats are shown and edited directly in the Raven panel below the tooltip.
        if (this.hasRavenPanel) {
            return List.of(
                    enchantHeader, enchantLine, Component.empty(),
                    repairHeader, repairLine, Component.empty(),
                    shrineHeader, shrineLine, Component.empty(),
                    experienceLine);
        }

        List<Component> table = this.context.describeTable();
        if (table.isEmpty()) {
            return List.of(
                    enchantHeader, enchantLine, Component.empty(), Component.empty(),
                    repairHeader, repairLine, Component.empty(), Component.empty(),
                    shrineHeader, shrineLine, Component.empty(), Component.empty(),
                    experienceLine, Component.empty(), Component.empty());
        }

        List<Component> summary = new ArrayList<>(List.of(
                enchantHeader, enchantLine, Component.empty(),
                repairHeader, repairLine, Component.empty(),
                shrineHeader, shrineLine, Component.empty()));
        summary.addAll(table);
        summary.add(Component.empty());
        summary.add(experienceLine);
        return summary;
    }

    private int costPanelTextWidth(List<Component> summary) {
        int width = 0;
        for (Component line : summary) {
            width = Math.max(width, this.font.width(line));
        }
        return width;
    }

    /**
     * The window is centred as usual when the left panels fit to its left. On small screens (e.g. "Auto" GUI scale
     * at 426x240 or 384x240) the window is shifted right just enough for them, so nothing gets cut off.
     */
    private int computeLeftPos() {
        int costSpace = this.costPanelTextWidth(this.getCostSummary()) + COST_PANEL_SLACK + 2 * TOOLTIP_FRAME + COST_PANEL_GAP + 2;
        int ravenSpace = this.hasRavenPanel ? this.ravenPanelWidth + COST_PANEL_GAP + 2 : 0;
        int panelSpace = Math.max(costSpace, ravenSpace);
        int centered = (this.width - this.imageWidth) / 2;
        int maxLeft = Math.max(0, this.width - this.imageWidth);
        return Math.max(centered, Math.min(panelSpace, maxLeft));
    }

    private void extractCostPanel(GuiGraphicsExtractor graphics) {
        List<Component> summary = this.getCostSummary();
        int textWidth = this.costPanelTextWidth(summary);
        int x = this.leftPos - COST_PANEL_GAP - TOOLTIP_FRAME - textWidth - TOOLTIP_OFFSET;
        x = Math.max(x, TOOLTIP_FRAME + 1 - TOOLTIP_OFFSET);
        int y = this.topPos + (this.hasRavenPanel ? RAVEN_COST_PANEL_Y : COST_PANEL_Y);
        List<ClientTooltipComponent> components = ClientHooks.gatherTooltipComponents(
                ItemStack.EMPTY, summary, x, graphics.guiWidth(), graphics.guiHeight(), this.font);
        graphics.tooltip(this.font, components, x, y, DefaultTooltipPositioner.INSTANCE, null);
    }

    // ---------------------------------------------------------------- scrolling list

    private int contentHeight() {
        return this.enchantmentSliders.isEmpty() ? 0 : this.enchantmentSliders.size() * ROW_HEIGHT - SLIDER_SPACING + 2;
    }

    private int maxScroll() {
        return Math.max(0, this.contentHeight() - LIST_HEIGHT);
    }

    private void clampScroll() {
        this.scrollAmount = Mth.clamp(this.scrollAmount, 0, this.maxScroll());
    }

    private void layoutSliders() {
        int y = this.topPos + LIST_Y + 1 - (int) this.scrollAmount;
        for (EnchantmentSlider slider : this.enchantmentSliders) {
            slider.setX(this.leftPos + SLIDER_X);
            slider.setY(y);
            y += ROW_HEIGHT;
        }
    }

    private boolean isInList(double mouseX, double mouseY) {
        int x = this.leftPos + LIST_X;
        int y = this.topPos + LIST_Y;
        return mouseX >= x && mouseX < x + LIST_WIDTH && mouseY >= y && mouseY < y + LIST_HEIGHT;
    }

    private boolean isOnScrollbar(double mouseX, double mouseY) {
        int x = this.leftPos + SCROLLBAR_X;
        int y = this.topPos + LIST_Y;
        return this.maxScroll() > 0 && mouseX >= x && mouseX < x + SCROLLBAR_WIDTH && mouseY >= y && mouseY < y + LIST_HEIGHT;
    }

    private int scrollbarThumbHeight() {
        int content = Math.max(1, this.contentHeight());
        return Mth.clamp(LIST_HEIGHT * LIST_HEIGHT / content, 16, LIST_HEIGHT);
    }

    private void scrollToMouse(double mouseY) {
        int thumb = this.scrollbarThumbHeight();
        double track = LIST_HEIGHT - thumb;
        double relative = mouseY - (this.topPos + LIST_Y) - thumb / 2.0D;
        this.scrollAmount = track <= 0 ? 0 : relative / track * this.maxScroll();
        this.clampScroll();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.searchBox != null) {
            if (event.key() == GLFW.GLFW_KEY_F && (event.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0) {
                this.setFocused(this.searchBox);
                return true;
            }
            if (this.searchBox.isFocused()) {
                if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                    return super.keyPressed(event);
                }
                if (this.searchBox.keyPressed(event) || this.searchBox.canConsumeInput()) {
                    return true;
                }
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();

        if (this.searchBox != null) {
            if (this.searchBox.isMouseOver(mouseX, mouseY)) {
                if (button == 1) {
                    this.searchBox.setValue("");
                    this.setFocused(this.searchBox);
                    return true;
                }
            } else if (this.searchBox.isFocused()) {
                this.searchBox.setFocused(false);
                if (this.getFocused() == this.searchBox) {
                    this.setFocused(null);
                }
            }
        }

        if (button == 0 && this.hasRavenPanel) {
            for (RavenStatSlider slider : new RavenStatSlider[]{this.ravenEternaSlider, this.ravenQuantaSlider, this.ravenArcanaSlider}) {
                if (slider != null && slider.mouseClicked(event, doubleClick)) {
                    this.draggingRavenSlider = slider;
                    return true;
                }
            }
        }

        if (button == 0 && this.isOnScrollbar(mouseX, mouseY)) {
            this.draggingScrollbar = true;
            this.scrollToMouse(mouseY);
            return true;
        }

        if (this.isInList(mouseX, mouseY)) {
            this.layoutSliders();
            for (EnchantmentSlider slider : this.enchantmentSliders) {
                if (slider.mouseClicked(event, doubleClick)) {
                    this.draggingSlider = slider;
                    return true;
                }
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.draggingRavenSlider != null) {
            this.draggingRavenSlider.mouseDragged(event, dragX, dragY);
            return true;
        }

        if (this.draggingScrollbar) {
            this.scrollToMouse(event.y());
            return true;
        }

        if (this.draggingSlider != null) {
            this.draggingSlider.mouseDragged(event, dragX, dragY);
            return true;
        }

        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.draggingRavenSlider != null) {
            RavenStatSlider slider = this.draggingRavenSlider;
            this.draggingRavenSlider = null;
            slider.mouseReleased(event);
            return true;
        }

        if (this.draggingScrollbar) {
            this.draggingScrollbar = false;
            return true;
        }

        if (this.draggingSlider != null) {
            EnchantmentSlider slider = this.draggingSlider;
            this.draggingSlider = null;
            slider.mouseReleased(event);
            return true;
        }

        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.isInList(mouseX, mouseY) || this.isOnScrollbar(mouseX, mouseY)) {
            this.scrollAmount -= scrollY * ROW_HEIGHT;
            this.clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // ---------------------------------------------------------------- rendering

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        this.extractSliders(graphics, mouseX, mouseY, partialTick);
        this.extractCostPanel(graphics);
    }

    private void extractSliders(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.clampScroll();
        this.layoutSliders();

        int x = this.leftPos + LIST_X;
        int y = this.topPos + LIST_Y;
        boolean mouseInList = this.isInList(mouseX, mouseY) || this.draggingSlider != null;
        int sliderMouseX = mouseInList ? mouseX : -1000;
        int sliderMouseY = mouseInList ? mouseY : -1000;

        graphics.enableScissor(x, y, x + LIST_WIDTH, y + LIST_HEIGHT);
        if (this.enchantmentSliders.isEmpty() && !this.menu.getEnchantStack().isEmpty() && !this.searchQuery.trim().isEmpty()) {
            Component empty = Component.translatable("gui.dark_enchanting.search.no_results");
            int textX = x + Math.max(2, (LIST_WIDTH - this.font.width(empty)) / 2);
            int textY = y + (LIST_HEIGHT - this.font.lineHeight) / 2;
            graphics.text(this.font, empty, textX, textY, 0xFFAAAAAA, true);
        } else {
            for (EnchantmentSlider slider : this.enchantmentSliders) {
                if (slider.getY() + SLIDER_HEIGHT >= y && slider.getY() <= y + LIST_HEIGHT) {
                    slider.extractRenderState(graphics, sliderMouseX, sliderMouseY, partialTick);
                }
            }
        }
        graphics.disableScissor();

        int maxScroll = this.maxScroll();
        if (maxScroll > 0) {
            int barX = this.leftPos + SCROLLBAR_X;
            graphics.fill(barX, y, barX + SCROLLBAR_WIDTH, y + LIST_HEIGHT, 0xFF000000);
            int thumb = this.scrollbarThumbHeight();
            int thumbY = y + (int) (this.scrollAmount * (LIST_HEIGHT - thumb) / maxScroll);
            graphics.fill(barX, thumbY, barX + SCROLLBAR_WIDTH, thumbY + thumb, 0xFF808080);
            graphics.fill(barX, thumbY, barX + SCROLLBAR_WIDTH - 1, thumbY + thumb - 1, 0xFFC0C0C0);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        drawPanel(graphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
        for (Slot slot : this.menu.slots) {
            drawSlot(graphics, this.leftPos + slot.x - 1, this.topPos + slot.y - 1);
        }
        int bgX = this.leftPos + 64;
        int bgY = this.topPos + TABLE_BG_Y;
        int bottomRows = TABLE_BG_HEIGHT - TABLE_BG_TOP_ROWS - TABLE_BG_SKIPPED_ROWS;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TABLE_BACKGROUND, bgX, bgY, 0.0F, 0.0F, TABLE_BG_WIDTH, TABLE_BG_TOP_ROWS, 208, 160);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TABLE_BACKGROUND, bgX, bgY + TABLE_BG_TOP_ROWS, 0.0F, (float) (TABLE_BG_TOP_ROWS + TABLE_BG_SKIPPED_ROWS),
                TABLE_BG_WIDTH, bottomRows, 208, 160);
        if (this.hasRavenPanel) {
            drawPanel(graphics, this.ravenPanelX, this.ravenPanelY, this.ravenPanelWidth, RAVEN_PANEL_HEIGHT);
            graphics.text(this.font, Component.translatable("gui.dark_enchanting.raven.title"),
                    this.ravenPanelX + RAVEN_PANEL_PADDING, this.ravenPanelY + RAVEN_PANEL_PADDING, 0xFF404040, false);
        }
    }

    private static void drawPanel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int black = 0xFF000000;
        int white = 0xFFFFFFFF;
        int shadow = 0xFF555555;
        int fill = 0xFFC6C6C6;

        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        g.fill(x + 2, y, x + w - 2, y + 1, black);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, black);
        g.fill(x, y + 2, x + 1, y + h - 2, black);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, black);
        g.fill(x + 1, y + 1, x + 2, y + 2, black);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, black);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, black);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, black);
        g.fill(x + 2, y + 1, x + w - 3, y + 3, white);
        g.fill(x + 1, y + 2, x + 3, y + h - 3, white);
        g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, shadow);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, shadow);
        g.fill(x + 2, y + 2, x + 3, y + 3, white);
    }

    private static void drawSlot(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        g.fill(x, y, x + 17, y + 1, 0xFF373737);
        g.fill(x, y, x + 1, y + 17, 0xFF373737);
        g.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
    }
}
