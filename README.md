# RetroNin 🥷🎮

Emulador de Nintendo DS per a Android, modern, personalitzable i **sense pagaments ni anuncis**.

## Què fa (v0.1)

- **Biblioteca** amb la icona i el títol reals de cada joc (llegits de la ROM), "Continua jugant", preferits (mantén premut) i cerca.
- **Emulació DS** amb melonDS (libretro) a través de LibretroDroid. No cal BIOS.
- **6 skins originals** per als controls: Neó, Sakura, Grafit, Crema, Glaç i Kitsune.
- **Editor de controls**: arrossega, redimensiona i amaga botons; distribució separada per a vertical i horitzontal.
- **Desades**: SRAM automàtica, 4 ranures d'estat i desada automàtica en sortir ("Continuar").
- Avançament ràpid (×2–×6), filtres d'imatge (Nítid, Suau, LCD, HD), pantalles apilades o costat a costat.
- Suport per a comandaments Bluetooth/USB.

## Compilar

Cada push a `main` compila l'APK amb GitHub Actions i publica `RetroNin.apk` a la release **latest** (pestanya Releases).

En local: obre el projecte amb Android Studio (JDK 17) i executa `assembleDebug`. Només arm64-v8a.

## Estructura

```
app/src/main/java/cat/kirito/retronin/
├── data/      Biblioteca, lectura de capçaleres .nds, preferències
├── emu/       Desades i configuració de melonDS
├── input/     Model de la distribució de controls
├── skins/     Definició de les skins
└── ui/        Biblioteca, joc (GLRetroView + controls), configuració
```

## Llicència

GPL-3.0. Inclou el nucli `melonds_libretro` (GPL-3.0) i usa [LibretroDroid](https://github.com/Swordfish90/LibretroDroid) (GPL-3.0).
RetroNin no inclou jocs: fes servir còpies dels teus propis cartutxos.
