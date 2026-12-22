package io.github.frqnny.darkenchanting.client.gui;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.widget.AbstractSlider;
import net.minecraft.client.resources.I18n;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.function.IntConsumer;

/**
 * Discrete 0..maxLevel slider for a single enchantment. Replaces LibGui's WLabeledSlider.
 */
public class EnchantmentSlider extends AbstractSlider {
    public final Enchantment enchantment;
    private int maxLevel;
    private final IntConsumer onLevelChanged;
    private int level;
    private boolean conflicted;

    public EnchantmentSlider(int x, int y, int width, int height, Enchantment enchantment, int level, int maxLevel, IntConsumer onLevelChanged) {
        super(x, y, width, height, StringTextComponent.EMPTY, toValue(level, maxLevel));
        this.enchantment = enchantment;
        this.maxLevel = maxLevel;
        this.onLevelChanged = onLevelChanged;
        this.level = level;
        this.updateMessage();
    }

    private static double toValue(int level, int maxLevel) {
        return maxLevel <= 0 ? 0.0D : Math.min(1.0D, Math.max(0.0D, (double) level / (double) maxLevel));
    }

    public static ITextComponent getLabel(Enchantment enchantment, int level) {
        return getLabel(enchantment, level, false);
    }

    public static ITextComponent getLabel(Enchantment enchantment, int level, boolean conflicted) {
        IFormattableTextComponent text = new TranslationTextComponent(enchantment.getDescriptionId());
        if (conflicted) {
            text.withStyle(TextFormatting.DARK_GRAY);
        } else if (enchantment.isCurse()) {
            text.withStyle(TextFormatting.RED);
        } else if (enchantment.isTreasureOnly()) {
            text.withStyle(TextFormatting.BLUE);
        } else {
            text.withStyle(TextFormatting.GRAY);
        }

        if (level > 0) {
            String key = "enchantment.level." + level;
            ITextComponent levelText = I18n.exists(key)
                    ? new TranslationTextComponent(key)
                    : new StringTextComponent(Integer.toString(level));
            text.append(" ").append(levelText);
        }

        return text;
    }

    /**
     * Looks up a localized enchantment description using the community convention
     * ({@code enchantment.<namespace>.<path>.desc}, falling back to {@code .description}),
     * matching mods such as Enchantment Descriptions without requiring a hard dependency.
     */
    @Nullable
    public static ITextComponent getDescription(Enchantment enchantment) {
        ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(enchantment);
        String key = findDescriptionKey(id != null ? Util.makeDescriptionId("enchantment", id) : null);
        if (key == null) {
            key = findDescriptionKey(enchantment.getDescriptionId());
        }
        return key != null ? new TranslationTextComponent(key).withStyle(TextFormatting.GRAY) : null;
    }

    @Nullable
    private static String findDescriptionKey(@Nullable String baseKey) {
        if (baseKey == null || baseKey.isEmpty()) {
            return null;
        }
        String descKey = baseKey + ".desc";
        if (I18n.exists(descKey)) {
            return descKey;
        }
        String descriptionKey = baseKey + ".description";
        if (I18n.exists(descriptionKey)) {
            return descriptionKey;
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
            this.setMessage(getLabel(this.enchantment, this.level, this.conflicted));
        }
    }

    @Override
    public void renderButton(MatrixStack poseStack, int mouseX, int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        FontRenderer font = minecraft.font;
        minecraft.getTextureManager().bind(WIDGETS_LOCATION);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();

        int topH = this.height / 2;
        int botH = this.height - topH;
        int leftW = this.width / 2;
        int rightW = this.width - leftW;

        if (this.conflicted && !this.active) {
            // Darkened track without a draggable handle so conflicted entries read as locked.
            RenderSystem.color4f(0.65F, 0.65F, 0.65F, this.alpha);
            this.blitSplitVertical(poseStack, this.x, this.y, 0, 46, leftW, topH, botH);
            this.blitSplitVertical(poseStack, this.x + leftW, this.y, 200 - rightW, 46, rightW, topH, botH);
            RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            drawCenteredString(poseStack, font, this.getMessage(), this.x + this.width / 2, this.y + (this.height - 8) / 2,
                    0xFFFFFF | MathHelper.ceil(this.alpha * 255.0F) << 24);
            return;
        }

        // Render both the 18 px track and 18 px handle with crisp top/bottom borders (vanilla hardcodes handle height to 20).
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, this.alpha);
        this.blitSplitVertical(poseStack, this.x, this.y, 0, 46, leftW, topH, botH);
        this.blitSplitVertical(poseStack, this.x + leftW, this.y, 200 - rightW, 46, rightW, topH, botH);

        int handleV = 46 + (this.isHovered() ? 2 : 1) * 20;
        int handleX = this.x + (int) (this.value * (double) (this.width - 8));
        this.blitSplitVertical(poseStack, handleX, this.y, 0, handleV, 4, topH, botH);
        this.blitSplitVertical(poseStack, handleX + 4, this.y, 196, handleV, 4, topH, botH);

        int textColor = this.getFGColor();
        drawCenteredString(poseStack, font, this.getMessage(), this.x + this.width / 2, this.y + (this.height - 8) / 2,
                textColor | MathHelper.ceil(this.alpha * 255.0F) << 24);
    }

    private void blitSplitVertical(MatrixStack poseStack, int x, int y, int u, int v, int w, int topH, int botH) {
        this.blit(poseStack, x, y, u, v, w, topH);
        this.blit(poseStack, x, y + topH, u, v + 20 - botH, w, botH);
    }

    @Override
    protected void applyValue() {
        if (this.conflicted && !this.active) {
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
