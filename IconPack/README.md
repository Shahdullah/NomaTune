# NomaTune Icon Pack

Launcher-icon changer, ported from [ArchiveTune](https://github.com/rukamori/ArchiveTune)'s
icon pack pipeline (GPL-3.0). Settings ▸ Appearance ▸ **App icon** lets the user pick a
launcher icon at runtime.

## How it works

1. `IconPack/metadata.json` lists every icon (id, name, author, source SVG, colors).
2. `IconPack/svg/*.svg` holds the artwork — full-bleed 1024×1024 SVGs.
3. At build time `buildSrc/GenerateIconPackTask.kt` (wired in `app/build.gradle.kts`)
   rasterizes each SVG with Apache Batik and generates:
   - `res/drawable-nodpi/icon_pack_<hash>.png` (preview + foreground art)
   - `res/drawable/icon_pack_<hash>_background.xml` / `_foreground.xml` (adaptive layers)
   - `res/mipmap-anydpi-v26/icon_pack_<hash>.xml` (+ `_round`)
   - `assets/icon_pack/catalog.json`
   - manifest `activity-alias` entries (one per icon, plus `DefaultIconAlias`)
4. At runtime `appicon/AppIconRepository` enables exactly one alias via
   `PackageManager.setComponentEnabledSetting` — the launcher then shows that icon.

## Adding a new icon

1. Drop `myicon.svg` into `IconPack/svg/` (1024×1024, full-bleed background,
   the NomaTune glyph within the centre ~55% so the launcher mask never clips it).
   Batik is SVG 1.1 — use gradients/shapes/`<use>`, avoid filters and `<text>`.
2. Add an entry to `IconPack/metadata.json`:

```json
{
  "Id": "myicon",
  "Name": "My Icon",
  "Author": "your-github",
  "Source": "myicon.svg",
  "Link": "https://github.com/Shahdullah/NomaTune",
  "GitHubAuthorUrl": "https://github.com/your-github",
  "BackgroundMode": "integrated",
  "BackgroundColor": "#RRGGBB"
}
```

3. Build. The task regenerates resources, catalog and aliases automatically.

`BackgroundMode` is `integrated` (SVG paints its own background) or `transparent`
(background comes from `BackgroundColor` only).

## Included icons

| Id | Art |
|----|-----|
| (default) | Built-in NomaTune icon (`@mipmap/ic_launcher`) |
| `vice` | Sunset synthwave (GTA-Vice-City vibes) with palms and grid |
| `neon` | Dark neon grid with cyan/magenta glow glyph |
| `sakura` | Pink cherry-blossom gradient |
| `frost` | Ice-blue mountains and snowflakes |
| `pixel` | Blocky pixel-art landscape |
| `midnight` | Black + gold ring premium glyph |

The `tv` flavor skips icon-pack generation (launcher aliases make no sense on TV).
