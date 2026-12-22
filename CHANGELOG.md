# Changelog

## 1.2.0 - 2026-12-22 (1.20.1 Forge)

- Added a search bar above the Dark Enchanter's enchantment list:
  - Filters enchantments by localized name and registry ID with multi-term matching (space-separated AND terms), `Ctrl+F` shortcut to focus, right-click to clear, and safe keyboard focus handling so typing `E` does not close the screen.
  - Compatible with pinyin search mods (standard `String#contains` matching plus automatic support for Just Enough Characters when installed).
- Changed conflicting enchantments in the Dark Enchanter list to stay in place and display in a disabled/muted state instead of disappearing or jumping order:
  - Hovering a conflicted enchantment explains which active enchantments it is incompatible with.
  - If an item already has a conflicting enchantment, its slider remains draggable within `0..owned` so it can still be lowered or removed.
- Prepended the enchantment name as a dedicated title line on slider tooltips so vanilla title spacing and tooltip mods (such as Modern UI's title separator) fall under the name instead of splitting wrapped descriptions.
- Added disabled-reason tooltips to the Enchant (`E`), Repair (`R`), and Infuse (`I`) buttons (missing item, no changes, item not damaged, or exact missing XP), and fixed the Repair button staying active when the player lacked enough XP.
- Added Treasure shelf availability and Filtering Shelf count indicators to the left Apotheosis table stats panel.
- Synced server-gathered surrounding shelf stats to the open Dark Enchanter client menu (protocol version bumped to `3`), keeping client previews and Filtering Shelf blacklists authoritative with the server.
- Fixed enchantment slider handles protruding 2 px below the 18 px slider track (working around vanilla 1.20.1 `AbstractSliderButton` hardcoding handle height to 20 px).

## 1.1.1 - 2026-12-06 (1.20.1 Forge)

- Added optional enchantment description tooltips when hovering sliders in the Dark Enchanter: automatically reads standard `enchantment.<ns>.<path>.desc` / `.description` translation keys (compatible with Enchantment Descriptions, Apotheosis, and resource packs; toggleable via client config `showEnchantmentDescriptions`).

## 1.1.0 - 2026-11-30 (1.20.1 only)

- Optional Apotheosis integration (with its enchantment module enabled):
  - Apotheosis' shelves around the Dark Enchanter (2 blocks away, bottom two layers, like its own table) decide which levels can be added. By default only the levels above an enchantment's normal max need Eterna; Quanta adds to it in proportion to Rectification. See `levelGating` in the `[apotheosis]` section of the server config.
  - Arcana makes rarer enchantments cheaper (at most `maxArcanaDiscount`, 50% by default). Refunds for removing them are priced at that best discount, so they never exceed what buying cost.
  - Filtering Shelves hide enchantments, treasure enchantments need a Treasure Shelf, and enchantments Apotheosis marks as not discoverable are not offered.
  - Levels above the normal max cost more per level (`overLevelCostFactor`).
  - Apotheosis' shelves count as bookshelves for the shrine discount.
  - The cost panel shows the table's Eterna, Quanta, Arcana and Rectification. Hovering a slider that stops below the enchantment's max level says why: the Eterna the next level needs, a missing Treasure Shelf, or a Filtering Shelf.
  - Infusion: items used in Apotheosis' enchanting recipes (e.g. a Hellshelf) go into the Dark Enchanter, and an Infuse button turns them into the result once the table's Eterna, Quanta and Arcana meet the recipe. Its tooltip lists the requirements. It costs the XP of the three levels below the recipe's Eterna level, like at Apotheosis' table, with the shrine discount and no lapis (`infusionCostFactor`).
  - The network protocol version changed: 1.1.0 clients and servers only connect to 1.1.0.
- Config options now have translation keys and tooltips in English, Simplified Chinese and Russian (for in-game config screen mods).
- Levels above X are shown as numbers when no translation exists.
- Fixed: enchantment levels above the normal max (e.g. from loot or other mods) were silently removed when other enchantments on the item were changed. They are now kept and can be lowered.
- Fixed: the server applied enchant requests for enchantments the screen does not offer (not applicable, incompatible or deactivated in the config). Such requests are now ignored.

## 1.0.0 - 2026-11-09

First release of Dark Enchanting Umbra, a Forge port of Dark Enchanting 1.0.4 (Fabric 1.20.1) by Frqnny, for Minecraft 1.20.1, 1.19.2, 1.18.2 and 1.16.5.

Changes compared to the original:

- Ported from Fabric to Forge; mod id `dark_enchanting`.
- Enchanting screen rebuilt with vanilla widgets; fits the smallest "Auto" GUI scale (320x240).
- The screen stays open after enchanting or repairing, and refreshes for the updated item.
- Forge config files (client particles; server costs synced to players) replace OmegaConfig.
- Screen text is translatable (English, Simplified Chinese, Russian).
- Fixed: the above-max-level check was inverted and allowed levels above the maximum.
- Fixed: the `disabled` enchantment tag never matched.
- Fixed: the server trusted the client's block position, did not check reach, and could modify an empty stack.
- Fixed: the enchanting sound always played in the Overworld.
- Fixed: the enchanting slot accepted whole stacks; it now holds one item.
- Ships the GPL-3.0 text (COPYING) next to the LGPL-3.0 license.
