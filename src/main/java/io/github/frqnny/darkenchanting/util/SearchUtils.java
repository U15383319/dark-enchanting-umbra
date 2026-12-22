package io.github.frqnny.darkenchanting.util;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Locale;

/**
 * Text matching helper for the Dark Enchanter search bar.
 *
 * <p>Uses standard {@link String#contains(CharSequence)} (which bytecode-patching pinyin mods can hook) and also
 * reflects into Just Enough Characters (JEC) when installed, so Chinese pinyin search works out of the box without
 * any hard dependency or manual JEC config changes.
 */
public final class SearchUtils {
    private static final String[] JEC_MATCH_CLASSES = {
            "me.towdium.jecharacters.utils.Match",
            "me.towdium.jecharacters.match.PinyinMatcher"
    };

    private static volatile boolean jecResolved;
    private static MethodHandle jecContains;

    private SearchUtils() {
    }

    /**
     * Returns whether {@code enchantment} matches {@code query} by localized display name or registry ID.
     * Whitespace-separated terms are all required (AND semantics).
     */
    public static boolean matchesEnchantment(Holder<Enchantment> enchantment, String query) {
        String displayName = enchantment.value().description().getString();
        String id = enchantment.unwrapKey()
                .map(ResourceKey::identifier)
                .map(Object::toString)
                .orElse("");
        return matches(displayName, id, query);
    }

    /**
     * Matches {@code query} against a display text and an optional secondary identifier string.
     */
    public static boolean matches(String displayText, String secondaryId, String query) {
        if (query == null) {
            return true;
        }
        String trimmed = query.trim();
        if (trimmed.isEmpty()) {
            return true;
        }
        String lowerDisplay = displayText.toLowerCase(Locale.ROOT);
        String lowerId = secondaryId == null ? "" : secondaryId.toLowerCase(Locale.ROOT);
        String[] terms = trimmed.toLowerCase(Locale.ROOT).split("\\s+");
        for (String term : terms) {
            if (term.isEmpty()) {
                continue;
            }
            if (!containsText(displayText, lowerDisplay, term) && !lowerId.contains(term)) {
                return false;
            }
        }
        return true;
    }

    private static boolean containsText(String rawText, String lowerText, String lowerTerm) {
        if (lowerText.contains(lowerTerm)) {
            return true;
        }
        MethodHandle matcher = getJecContains();
        if (matcher != null) {
            try {
                if ((boolean) matcher.invoke(rawText, lowerTerm)) {
                    return true;
                }
            } catch (Throwable ignored) {
                // Disable JEC reflection if the runtime signature behaves unexpectedly.
                jecContains = null;
            }
        }
        return false;
    }

    private static MethodHandle getJecContains() {
        if (!jecResolved) {
            jecContains = resolveJecContains();
            jecResolved = true;
        }
        return jecContains;
    }

    private static MethodHandle resolveJecContains() {
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        MethodType[] signatures = {
                MethodType.methodType(boolean.class, String.class, CharSequence.class),
                MethodType.methodType(boolean.class, CharSequence.class, CharSequence.class),
                MethodType.methodType(boolean.class, String.class, String.class)
        };
        for (String className : JEC_MATCH_CLASSES) {
            try {
                Class<?> cls = Class.forName(className, false, SearchUtils.class.getClassLoader());
                for (MethodType sig : signatures) {
                    try {
                        MethodHandle mh = lookup.findStatic(cls, "contains", sig);
                        return mh.asType(MethodType.methodType(boolean.class, String.class, String.class));
                    } catch (NoSuchMethodException | IllegalAccessException ignored) {
                    }
                }
            } catch (ClassNotFoundException | LinkageError ignored) {
            }
        }
        return null;
    }
}
