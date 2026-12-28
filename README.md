# Prisma Glass

A liquid glass browser for Android. Real refraction glass, colorful themes
that recolor the whole app, and a clean home screen — in Spanish and English.

**⬇️ Download:** https://prisma-glass.alehost.xyz/

<p align="center">
  <img src="docs/screenshots/theme-rosa.jpg" width="18%" alt="Rosa theme">
  <img src="docs/screenshots/theme-azul.jpg" width="18%" alt="Azul theme">
  <img src="docs/screenshots/theme-verde.jpg" width="18%" alt="Verde theme">
  <img src="docs/screenshots/theme-plata.jpg" width="18%" alt="Plata theme">
  <img src="docs/screenshots/theme-grafito.jpg" width="18%" alt="Grafito theme">
</p>

## Features

- **Liquid glass UI** — the bottom bar uses
  [QWEA0/Liquid-Glass-Android](https://github.com/QWEA0/Liquid-Glass-Android)
  for real SDF refraction and dispersion; menus, sheets and cards use a
  custom AGSL glass shader with G2 (continuous) corners.
- **Themes** — Aurora, Rosa, Azul, Verde, Plata and Grafito. Picking a theme
  changes the wallpaper and recolors the entire interface.
- **Spanish & English** — full ES/EN interface, switchable in Settings,
  with a first-run welcome screen.
- **Tabs** — pin, duplicate, close others, private tabs, tab previews.
- **Home screen** — live search suggestions, real site icons, weather by
  location, news sections and a gradient editor.
- **Ad blocker**, download manager, reading mode, desktop mode and
  find-in-page.
- **Chrome extensions (partial)** — import `.zip`/`.crx` content scripts.
- **Dark web pages** in dark mode, so white sites don't blind you.
- **Prisma Runner** — a small offline mini-game.
- Presents itself to websites as Chrome for Android, so fewer sites block it.

## Build

No Gradle. You need JDK 17 and the Android SDK (platform 34,
build-tools 34.0.0):

```bash
export ANDROID_SDK_ROOT=/path/to/android-sdk   # or ANDROID_TOOLCHAIN with jdk/ + sdk/
./build.sh            # produces ./PrismaGlass.apk
./build.sh out.apk    # or choose the output path
```

The script compiles resources with `aapt2`, Java with `javac`, dexes with
`d8`, aligns and signs with a locally generated debug keystore
(`signing/debug.keystore`, created on first build — never committed).

- Package: `com.prismaglass.browser`
- Min SDK 26 · Target SDK 34

## Project layout

```
src/                  Java sources (com.prismaglass.browser)
res/                  Android resources, theme wallpapers, launcher icons
libs/liquidglass/     QWEA0 Liquid-Glass-Android (MIT), see its LICENSE
libs/kotlin-stdlib.jar
docs/screenshots/     Theme screenshots
build.sh              Build script (no Gradle)
```

## Credits

- Liquid glass bottom bar: [QWEA0/Liquid-Glass-Android](https://github.com/QWEA0/Liquid-Glass-Android) (MIT)
- Weather data: MET Norway

## License

MIT — see [LICENSE](LICENSE). The bundled liquid glass library keeps its
own MIT license in `libs/liquidglass/LICENSE`.
