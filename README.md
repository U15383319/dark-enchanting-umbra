# Dark Enchanting Umbra

An unofficial NeoForge/Forge port of [Dark Enchanting](https://github.com/frqnny/dark-enchanting) by **Frqnny** (originally Fabric), maintained by **Gvxwsur** and not affiliated with the original author.

## Supported versions

| Minecraft | Loader   | Java | Branch            |
|-----------|----------|------|-------------------|
| 26.1.2    | NeoForge | 25   | `main`            |
| 1.21.1    | NeoForge | 21   | `1.21.1-neoforge` |
| 1.20.1    | Forge    | 17   | `1.20.1-forge`    |
| 1.19.2    | Forge    | 17   | `1.19.2-forge`    |
| 1.18.2    | Forge    | 17   | `1.18.2-forge`    |
| 1.16.5    | Forge    | 11+  | `1.16.5-forge`    |

Install on both client and server. No required library dependencies (no Architectury API, LibGui, or OmegaConfig); the 1.16.5 build requires Java 11+.

## Highlights

- **Direct enchanting & XP repair**: pick enchantments with per-enchantment sliders, remove/refund levels, and repair gear with XP, with a built-in search bar (supporting pinyin search mods like [Just Enough Characters](https://www.curseforge.com/minecraft/mc-mods/just-enough-characters)), in-place conflict disabling with red tooltips, and disabled button reason tooltips.
- **Shrine discount & Table Upgrade**: build the Dark Enchanter shrine for up to 50% XP discount (configurable), or shift-right-click a vanilla enchanting table with a Table Upgrade to convert it in place.
- **Modded & tooltip compatibility**: works with modded/data-driven enchantments, preserves above-max levels, and displays localized description tooltips whenever `.desc` / `.description` keys are loaded (compatible with [Enchantment Descriptions](https://www.curseforge.com/minecraft/mc-mods/enchantment-descriptions) and ModernUI).
- **Optional [Apothic Enchanting](https://www.curseforge.com/minecraft/mc-mods/apothic-enchanting) (26.1.2 / 1.21.1) / [Apotheosis](https://www.curseforge.com/minecraft/mc-mods/apotheosis) (1.20.1) integration**: supports modded shelves, Filtering & Treasure Shelves, enchanting infusions, table stats display, and the **Dark Enchanter of the Raven** (26.1.2 / 1.21.1).

See [CHANGELOG.md](CHANGELOG.md) for release history and [publish/description.md](publish/description.md) for the full store description.

## Building & testing

```bash
./gradlew build
./gradlew runGameTestServer              # standalone GameTests
./gradlew runGameTestServer -Papotheosis # with Apothic Enchanting
```

Built jars are written to `build/libs/`.

## License

Licensed under [LGPL-3.0](LICENSE) (see [COPYING](COPYING) for GPL-3.0), based on [Dark Enchanting](https://github.com/frqnny/dark-enchanting) by Frqnny.
