package io.github.frqnny.darkenchanting.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.frqnny.darkenchanting.util.TagUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntConsumer;

/**
 * Discrete 0..maxLevel slider for a single enchantment. Can be greyed out in place when incompatible with another
 * active enchantment so the list never jumps while dragging.
 */
public class EnchantmentSlider extends AbstractSliderButton {
    public final Holder<Enchantment> enchantment;
    private final boolean treasure;
    private final IntConsumer onLevelChanged;
    private int maxLevel;
    private int level;
    private boolean conflicted;

    /**
     * @param maxLevel highest selectable level (see EnchantingUtils#getSelectableMaxLevel)
     * @param treasure whether to show the name as a treasure enchantment
     */
    public EnchantmentSlider(int x, int y, int width, int height, Holder<Enchantment> enchantment, int level, int maxLevel, boolean treasure, IntConsumer onLevelChanged) {
        super(x, y, width, height, Component.empty(), toValue(level, maxLevel));
        this.enchantment = enchantment;
        this.maxLevel = Math.max(0, maxLevel);
        this.treasure = treasure;
        this.onLevelChanged = onLevelChanged;
        this.level = level;
        this.updateMessage();
    }

    private static double toValue(int level, int maxLevel) {
        return maxLevel <= 0 ? 0.0D : Math.min(1.0D, Math.max(0.0D, (double) level / (double) maxLevel));
    }

    public static Component getLabel(Holder<Enchantment> enchantment, int level, boolean treasure) {
        return getLabel(enchantment, level, treasure, false);
    }

    public static Component getLabel(Holder<Enchantment> enchantment, int level, boolean treasure, boolean conflicted) {
        MutableComponent text = enchantment.value().description().copy();
        if (conflicted) {
            return text.withStyle(ChatFormatting.DARK_GRAY);
        }

        if (TagUtils.isCurse(enchantment)) {
            text.withStyle(ChatFormatting.RED);
        } else if (treasure) {
            text.withStyle(ChatFormatting.BLUE);
        } else {
            text.withStyle(ChatFormatting.GRAY);
        }

        if (level > 0) {
            // Vanilla only translates levels 1-10; higher levels (e.g. with Apothic Enchanting) fall back to the number.
            text.append(" ").append(Component.translatableWithFallback("enchantment.level." + level, String.valueOf(level)));
        }

        return text;
    }

    /**
     * Looks up a localized description for {@code enchantment} using the standard Enchantment Descriptions
     * ({@code enchantment.<ns>.<path>.desc}) and {@code .description} language keys, returning null when absent.
     */
    @Nullable
    public static Component getDescription(Holder<Enchantment> enchantment) {
        String key = findDescriptionKey(enchantment);
        return key != null ? Component.translatable(key).withStyle(ChatFormatting.GRAY) : null;
    }

    @Nullable
    private static String findDescriptionKey(Holder<Enchantment> enchantment) {
        String primary = enchantment.unwrapKey()
                .map(k -> Util.makeDescriptionId("enchantment", k.location()))
                .orElse(null);
        String found = existingDescKey(primary);
        if (found != null) {
            return found;
        }
        if (enchantment.value().description().getContents() instanceof TranslatableContents tc
                && !tc.getKey().equals(primary)) {
            return existingDescKey(tc.getKey());
        }
        return null;
    }

    @Nullable
    private static String existingDescKey(@Nullable String baseKey) {
        if (baseKey == null) {
            return null;
        }
        if (I18n.exists(baseKey + ".desc")) {
            return baseKey + ".desc";
        }
        if (I18n.exists(baseKey + ".description")) {
            return baseKey + ".description";
        }
        return null;
    }

    /**
     * Updates whether this slider is locked by an enchantment conflict and adjusts its selectable upper bound.
     */
    public void setConflictState(boolean lockedByConflict, int newMaxLevel) {
        int clampedMax = Math.max(0, newMaxLevel);
        boolean changed = this.conflicted != lockedByConflict || this.maxLevel != clampedMax;
        this.conflicted = lockedByConflict;
        this.active = !lockedByConflict;
        this.maxLevel = clampedMax;
        if (this.level > this.maxLevel) {
            this.level = this.maxLevel;
            changed = true;
        }
        this.value = toValue(this.level, this.maxLevel);
        if (changed) {
            this.updateMessage();
        }
    }

    public boolean isConflicted() {
        return this.conflicted;
    }

    public int getLevel() {
        return this.level;
    }

    @Override
    protected void updateMessage() {
        // enchantment is still null while the super constructor runs
        if (this.enchantment != null) {
            this.setMessage(getLabel(this.enchantment, this.level, this.treasure, this.conflicted));
        }
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (!this.conflicted) {
            super.renderWidget(guiGraphics, mouseX, mouseY, partialTick);
            return;
        }
        // Darkened track without a draggable handle makes conflicted rows unmistakable from normal grey labels.
        Minecraft minecraft = Minecraft.getInstance();
        guiGraphics.setColor(0.65F, 0.65F, 0.65F, this.alpha);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        guiGraphics.blitSprite(this.getSprite(), this.getX(), this.getY(), this.getWidth(), this.getHeight());
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        this.renderScrollingString(guiGraphics, minecraft.font, 2, 0xFFFFFF | Mth.ceil(this.alpha * 255.0F) << 24);
    }

    @Override
    protected void applyValue() {
        if (this.conflicted) {
            this.value = 0.0D;
            return;
        }
        int newLevel = (int) Math.round(this.value * this.maxLevel);
        this.value = toValue(newLevel, this.maxLevel);
        if (newLevel != this.level) {
            this.level = newLevel;
            this.onLevelChanged.accept(newLevel);
        }
    }
}
