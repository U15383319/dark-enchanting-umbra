package io.github.frqnny.darkenchanting.screenshots;

import io.github.frqnny.darkenchanting.DarkEnchanting;
import io.github.frqnny.darkenchanting.client.gui.DarkEnchanterScreen;
import io.github.frqnny.darkenchanting.client.gui.EnchantmentSlider;
import io.github.frqnny.darkenchanting.init.ModBlocks;
import io.github.frqnny.darkenchanting.menu.DarkEnchanterMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHelper;
import net.minecraft.client.gui.screen.BiomeGeneratorTypeScreens;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.datafix.codec.DatapackCodec;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.NetworkHooks;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Dev-only client UI verification (`./gradlew runClient -Pscreenshots`).
 * Opens the Dark Enchanter in Survival mode and captures screenshots of:
 * 1) Conflicted greyed-out slider + hover conflict tooltip with title line
 * 2) Disabled Repair button hover tooltip
 * 3) Search bar filtering
 */
@Mod.EventBusSubscriber(modid = DarkEnchanting.MODID, value = Dist.CLIENT)
public final class ScreenshotDirector {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("dark_enchanting.screenshots");

    private enum Step {
        CREATE_WORLD, WAIT_FOR_WORLD, OPEN_SCREEN,
        HOVER_CONFLICT, CAPTURE_CONFLICT,
        HOVER_REPAIR, CAPTURE_REPAIR,
        SEARCH_FILTER, CAPTURE_SEARCH,
        QUIT, DONE
    }

    private static Step step = Step.CREATE_WORLD;
    private static int waitTicks;

    private ScreenshotDirector() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END || step == Step.DONE) {
            return;
        }
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        IntegratedServer server = mc.getSingleplayerServer();
        switch (step) {
            case CREATE_WORLD:
                if (mc.getOverlay() == null && mc.level == null && mc.screen != null) {
                    mc.options.guiScale = 4;
                    mc.resizeDisplay();
                    createWorld(mc);
                    step = Step.WAIT_FOR_WORLD;
                }
                break;
            case WAIT_FOR_WORLD:
                if (server != null && mc.player != null && mc.level != null && mc.screen == null) {
                    server.execute(() -> openEnchanter(server));
                    waitTicks = 30;
                    step = Step.OPEN_SCREEN;
                }
                break;
            case OPEN_SCREEN:
                if (mc.screen instanceof DarkEnchanterScreen) {
                    waitTicks = 10;
                    step = Step.HOVER_CONFLICT;
                }
                break;
            case HOVER_CONFLICT:
                hoverConflictedSlider(mc, (DarkEnchanterScreen) mc.screen);
                waitTicks = 10;
                step = Step.CAPTURE_CONFLICT;
                break;
            case CAPTURE_CONFLICT:
                grab(mc, "1-conflict-tooltip.png");
                waitTicks = 5;
                step = Step.HOVER_REPAIR;
                break;
            case HOVER_REPAIR:
                hoverRepairButton(mc, (DarkEnchanterScreen) mc.screen);
                waitTicks = 10;
                step = Step.CAPTURE_REPAIR;
                break;
            case CAPTURE_REPAIR:
                grab(mc, "2-disabled-repair-tooltip.png");
                waitTicks = 5;
                step = Step.SEARCH_FILTER;
                break;
            case SEARCH_FILTER:
                setSearchQuery(mc, (DarkEnchanterScreen) mc.screen, "smite");
                waitTicks = 10;
                step = Step.CAPTURE_SEARCH;
                break;
            case CAPTURE_SEARCH:
                grab(mc, "3-search-filtered.png");
                waitTicks = 15;
                step = Step.QUIT;
                break;
            case QUIT:
                LOGGER.info("[screenshots] done, quitting");
                step = Step.DONE;
                mc.stop();
                break;
            case DONE:
                break;
        }
    }

    private static void createWorld(Minecraft mc) {
        LOGGER.info("[screenshots] creating verification world");
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        WorldSettings settings = new WorldSettings("dark_enchanting_verify", GameType.SURVIVAL, false, Difficulty.PEACEFUL,
                true, rules, DatapackCodec.DEFAULT);
        DynamicRegistries.Impl registries = DynamicRegistries.builtin();
        mc.createLevel("dark_enchanting_verify", settings, registries,
                BiomeGeneratorTypeScreens.NORMAL.create(registries, 0L, false, false));
    }

    private static void openEnchanter(IntegratedServer server) {
        ServerWorld level = server.overworld();
        ServerPlayerEntity player = server.getPlayerList().getPlayers().get(0);
        int y = level.getHeight(Heightmap.Type.MOTION_BLOCKING, 0, 0);
        BlockPos pos = new BlockPos(0, y, 0);
        level.setBlock(pos, ModBlocks.DARK_ENCHANTER.get().defaultBlockState(), 3);

        player.setGameMode(GameType.SURVIVAL);
        player.setExperienceLevels(100);
        player.teleportTo(level, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 2.0D, 180.0F, 0.0F);

        TileEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof INamedContainerProvider)) {
            LOGGER.error("[screenshots] no Dark Enchanter at {}", pos);
            return;
        }
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchantments.SHARPNESS, 4);
        sword.enchant(Enchantments.UNBREAKING, 3);

        NetworkHooks.openGui(player, (INamedContainerProvider) blockEntity, pos);
        if (player.containerMenu instanceof DarkEnchanterMenu) {
            ((DarkEnchanterMenu) player.containerMenu).getSlot(0).set(sword);
        }
    }

    @SuppressWarnings("unchecked")
    private static void hoverConflictedSlider(Minecraft mc, DarkEnchanterScreen screen) {
        try {
            Field slidersField = DarkEnchanterScreen.class.getDeclaredField("enchantmentSliders");
            slidersField.setAccessible(true);
            List<EnchantmentSlider> sliders = (List<EnchantmentSlider>) slidersField.get(screen);
            int listTop = intField(screen, "topPos") + DarkEnchanterScreen.LIST_Y;
            int listBottom = listTop + DarkEnchanterScreen.LIST_HEIGHT;
            for (EnchantmentSlider slider : sliders) {
                boolean visible = slider.y >= listTop && slider.y + slider.getHeight() <= listBottom;
                if (visible && slider.isConflicted()) {
                    hover(mc, slider.x + slider.getWidth() / 2.0D, slider.y + slider.getHeight() / 2.0D);
                    LOGGER.info("[screenshots] hovering conflicted slider {}", slider.enchantment.getDescriptionId());
                    return;
                }
            }
            LOGGER.warn("[screenshots] no visible conflicted slider found");
        } catch (ReflectiveOperationException e) {
            LOGGER.error("[screenshots] failed hovering conflicted slider", e);
        }
    }

    private static void hoverRepairButton(Minecraft mc, DarkEnchanterScreen screen) {
        try {
            Field field = DarkEnchanterScreen.class.getDeclaredField("repairButton");
            field.setAccessible(true);
            Button button = (Button) field.get(screen);
            hover(mc, button.x + button.getWidth() / 2.0D, button.y + button.getHeight() / 2.0D);
            LOGGER.info("[screenshots] hovering repair button (active={})", button.active);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("[screenshots] failed hovering repair button", e);
        }
    }

    private static void setSearchQuery(Minecraft mc, DarkEnchanterScreen screen, String query) {
        try {
            Field field = DarkEnchanterScreen.class.getDeclaredField("searchBox");
            field.setAccessible(true);
            TextFieldWidget box = (TextFieldWidget) field.get(screen);
            box.setValue(query);
            hover(mc, 4, 4);
            LOGGER.info("[screenshots] set search query '{}'", query);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("[screenshots] failed setting search query", e);
        }
    }

    private static void hover(Minecraft mc, double guiX, double guiY) {
        double x = guiX * mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth();
        double y = guiY * mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight();
        GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), x, y);
        try {
            Field xpos = MouseHelper.class.getDeclaredField("xpos");
            Field ypos = MouseHelper.class.getDeclaredField("ypos");
            xpos.setAccessible(true);
            ypos.setAccessible(true);
            xpos.setDouble(mc.mouseHandler, x);
            ypos.setDouble(mc.mouseHandler, y);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("[screenshots] could not move mouse", e);
        }
    }

    private static int intField(Object screen, String name) {
        try {
            Field field = ContainerScreen.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(screen);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void grab(Minecraft mc, String name) {
        ScreenShotHelper.grab(mc.gameDirectory, name, mc.getWindow().getWidth(), mc.getWindow().getHeight(),
                mc.getMainRenderTarget(), message -> LOGGER.info("[screenshots] {}", message.getString()));
    }
}
