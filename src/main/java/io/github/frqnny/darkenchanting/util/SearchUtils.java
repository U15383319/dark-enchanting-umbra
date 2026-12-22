package io.github.frqnny.darkenchanting.util;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.Locale;

/**
 * Matches enchantment search queries against localized names and registry IDs.
 * <p>
 * Keeps matching on standard {@link String#contains(CharSequence)} so bytecode-transforming pinyin search mods
 * (such as Just Enough Characters / Searchables) can hook it automatically, and additionally invokes JEC's
 * {@code Match.contains} reflectively when present so pinyin queries work even when our package is not transformed.
 */
public final class SearchUtils {
    @Nullable
    private static final Method JEC_CONTAINS = findPinyinContainsMethod();

    private SearchUtils() {
    }

    public static boolean matchesEnchantment(Enchantment enchantment, String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String name = new TranslatableComponent(enchantment.getDescriptionId()).getString();
        ResourceLocation key = ForgeRegistries.ENCHANTMENTS.getKey(enchantment);
        String id = key != null ? key.toString() : "";
        return matches(name, id, query);
    }

    /**
     * Multi-term AND match (whitespace-separated). Every term must match either the localized name or registry ID.
     */
    public static boolean matches(String displayName, String registryId, String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String lowerName = displayName.toLowerCase(Locale.ROOT);
        String lowerId = registryId.toLowerCase(Locale.ROOT);
        String[] terms = query.trim().toLowerCase(Locale.ROOT).split("\\s+");
        for (String term : terms) {
            if (term.isEmpty()) {
                continue;
            }
            if (!containsText(lowerName, term) && !lowerId.contains(term)) {
                return false;
            }
        }
        return true;
    }

    private static boolean containsText(String text, String query) {
        if (text.contains(query)) {
            return true;
        }
        if (JEC_CONTAINS != null) {
            try {
                return Boolean.TRUE.equals(JEC_CONTAINS.invoke(null, text, query));
            } catch (Throwable ignored) {
                return false;
            }
        }
        return false;
    }

    @Nullable
    private static Method findPinyinContainsMethod() {
        String[] candidates = {
                "me.towdium.jecharacters.utils.Match",
                "me.towdium.pinin.PinyinMatcher"
        };
        for (String className : candidates) {
            try {
                Class<?> cls = Class.forName(className);
                Method method = cls.getMethod("contains", String.class, CharSequence.class);
                method.setAccessible(true);
                return method;
            } catch (Throwable ignored) {
                try {
                    Class<?> cls = Class.forName(className);
                    Method method = cls.getMethod("contains", String.class, String.class);
                    method.setAccessible(true);
                    return method;
                } catch (Throwable ignoredAgain) {
                    // Optional mod not installed.
                }
            }
        }
        return null;
    }
}
