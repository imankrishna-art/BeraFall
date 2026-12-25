# Offline Fonts & Assets Checklist

BeraFall does **not** load fonts from Google Fonts CDN at runtime. Place the following open-source TTF files inside `app/src/main/res/font/` before compiling the Compose theme with custom fonts:

| Target filename (`res/font/`) | Font Family | License |
|---|---|---|
| `alata_regular.ttf` | Alata (400) | SIL OFL 1.1 |
| `instrument_sans_regular.ttf` | Instrument Sans (400) | SIL OFL 1.1 |
| `instrument_sans_medium.ttf` | Instrument Sans (500) | SIL OFL 1.1 |
| `instrument_sans_semibold.ttf` | Instrument Sans (600) | SIL OFL 1.1 |
| `spline_sans_mono_medium.ttf` | Spline Sans Mono (500) | SIL OFL 1.1 |
| `noto_sans_bengali_regular.ttf` | Noto Sans Bengali (400) | SIL OFL 1.1 |
| `noto_sans_bengali_medium.ttf` | Noto Sans Bengali (500) | SIL OFL 1.1 |
| `noto_sans_bengali_semibold.ttf` | Noto Sans Bengali (600) | SIL OFL 1.1 |

Also place open-source font license texts in `app/src/main/assets/licenses/` when shipping release APKs.

> Until the TTF files are added, `ui/theme/Type.kt` cleanly uses `FontFamily.SansSerif` / `FontFamily.Monospace` placeholders with exact commented drop-in lines so the project stays compilable immediately.
