package io.github.frqnny.darkenchanting.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntConsumer;

/**
 * Discrete 0..maxLevel slider for a single enchantment. Replaces LibGui's WLabeledSlider.
 */
public class EnchantmentSlider extends AbstractSliderButton {
    public final Enchantment enchantment;
    private int maxLevel;
    private final boolean treasure;
    private final IntConsumer onLevelChanged;
    private int level;
    private boolean conflicted;

    /**
     * @param maxLevel highest selectable level (see EnchantingUtils#getSelectableMaxLevel)
     * @param treasure whether to show the name as a treasure enchantment
     */
    public EnchantmentSlider(int x, int y, int width, int height, Enchantment enchantment, int level, int maxLevel, boolean treasure, IntConsumer onLevelChanged) {
        super(x, y, width, height, Component.empty(), toValue(level, maxLevel));
        this.enchantment = enchantment;
        this.maxLevel = maxLevel;
        this.treasure = treasure;
        this.onLevelChanged = onLevelChanged;
        this.level = level;
        this.updateMessage();
    }

    private static double toValue(int level, int maxLevel) {
        return maxLevel <= 0 ? 0.0D : Math.min(1.0D, Math.max(0.0D, (double) level / (double) maxLevel));
    }

    public static Component getLabel(Enchantment enchantment, int level, boolean treasure) {
        return getLabel(enchantment, level, treasure, false);
    }

    public static Component getLabel(Enchantment enchantment, int level, boolean treasure, boolean conflicted) {
        MutableComponent text = Component.translatable(enchantment.getDescriptionId());
        if (conflicted) {
            text.withStyle(ChatFormatting.DARK_GRAY);
        } else if (enchantment.isCurse()) {
            text.withStyle(ChatFormatting.RED);
        } else if (treasure) {
            text.withStyle(ChatFormatting.BLUE);
        } else {
            text.withStyle(ChatFormatting.GRAY);
        }

        if (level > 0) {
            // Vanilla only translates levels 1-10; higher levels (e.g. with Apotheosis) fall back to the number.
            text.append(" ").append(Component.translatableWithFallback("enchantment.level." + level, String.valueOf(level)));
        }

        return text;
    }

    /**
     * Looks up a localized description for {@code enchantment} using the standard Enchantment Descriptions
     * ({@code enchantment.<ns>.<path>.desc}) and {@code .description} language keys, returning null when absent.
     */
    @Nullable
    public static Component getDescription(Enchantment enchantment) {
        String key = findDescriptionKey(enchantment);
        return key != null ? Component.translatable(key).withStyle(ChatFormatting.GRAY) : null;
    }

    @Nullable
    private static String findDescriptionKey(Enchantment enchantment) {
        ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(enchantment);
        String primary = id != null ? Util.makeDescriptionId("enchantment", id) : null;
        String found = existingDescKey(primary);
        if (found != null) {
            return found;
        }
        String descId = enchantment.getDescriptionId();
        if (!descId.equals(primary)) {
            return existingDescKey(descId);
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

    public int getLevel() {
        return this.level;
    }

    public boolean isConflicted() {
        return this.conflicted;
    }

    /**
     * Updates the slider's conflict state and maximum selectable level.
     * When {@code lockedByConflict} is true, the slider cannot be dragged and displays in a muted style.
     * When {@code lockedByConflict} is false but {@code newMaxLevel} is capped (e.g. an already-owned enchantment
     * conflicting with another), the player can still drag within {@code 0..newMaxLevel} to lower or remove it.
     */
    public void setConflictState(boolean lockedByConflict, int newMaxLevel) {
        boolean changed = this.conflicted != lockedByConflict || this.maxLevel != newMaxLevel;
        this.conflicted = lockedByConflict;
        this.maxLevel = Math.max(0, newMaxLevel);
        if (this.level > this.maxLevel) {
            this.level = this.maxLevel;
            changed = true;
        }
        this.active = !lockedByConflict;
        this.value = toValue(this.level, this.maxLevel);
        if (changed) {
            this.updateMessage();
        }
    }

    @Override
    protected void updateMessage() {
        // enchantment is still null while the super constructor runs
        if (this.enchantment != null) {
            this.setMessage(getLabel(this.enchantment, this.level, this.treasure, this.conflicted));
        }
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        if (this.conflicted && !this.active) {
            // Draw a darkened slider track without a draggable handle so conflicted entries read as locked.
            graphics.setColor(0.65F, 0.65F, 0.65F, this.alpha);
            graphics.blitNineSliced(SLIDER_LOCATION, this.getX(), this.getY(), this.getWidth(), this.getHeight(),
                    20, 4, 200, 20, 0, 0);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            this.renderScrollingString(graphics, minecraft.font, 2, 0xFFFFFF | Mth.ceil(this.alpha * 255.0F) << 24);
            return;
        }
        // Vanilla 1.20.1 AbstractSliderButton hardcodes handle height to 20 instead of this.getHeight() (18),
        // causing the handle to protrude 2 px below the track. Render both track and handle using this.getHeight().
        graphics.setColor(1.0F, 1.0F, 1.0F, this.alpha);
        graphics.blitNineSliced(SLIDER_LOCATION, this.getX(), this.getY(), this.getWidth(), this.getHeight(),
                20, 4, 200, 20, 0, this.getTextureY());
        graphics.blitNineSliced(SLIDER_LOCATION, this.getX() + (int) (this.value * (double) (this.width - 8)), this.getY(),
                8, this.getHeight(), 20, 4, 200, 20, 0, this.getHandleTextureY());
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        int textColor = this.active ? 0xFFFFFF : 0xA0A0A0;
        this.renderScrollingString(graphics, minecraft.font, 2, textColor | Mth.ceil(this.alpha * 255.0F) << 24);
    }

    @Override
    protected void applyValue() {
        int newLevel = (int) Math.round(this.value * this.maxLevel);
        this.value = toValue(newLevel, this.maxLevel);
        if (newLevel != this.level) {
            this.level = newLevel;
            this.onLevelChanged.accept(newLevel);
        }
    }
}
