# Third-party notices

Cham bundles the following data and assets. Their licences apply to those parts
only; the application code is MIT (see `LICENSE`).

| Component | Version | Licence | Use |
| --- | --- | --- | --- |
| [circle-flags](https://github.com/HatScripts/circle-flags) | 2024 | MIT | circular flag PNGs (`app/src/main/assets/flags/circle`) |
| [flag-icons](https://github.com/lipis/flag-icons) | 7.2.3 | MIT | 4:3 flag PNGs (`app/src/main/assets/flags/rect`) |
| [IANA tzdata](https://www.iana.org/time-zones) | 2026f | public domain | time-zone identifiers, aliases and Windows zone mapping |
| [Unicode CLDR](https://cldr.unicode.org/) | 47 | Unicode License v3 | localized country and language names |
| [Shizuku](https://github.com/RikkaApps/Shizuku) | 13.1.5 | Apache-2.0 | privileged shell without root |
| [libsu](https://github.com/topjohnwu/libsu) | 5.2.2 | Apache-2.0 | root fallback |
| [AndroidX / Jetpack Compose](https://developer.android.com/jetpack) | BOM 2024.12.01 | Apache-2.0 | UI toolkit |
| [Kotlin](https://kotlinlang.org/) | 2.0.21 | Apache-2.0 | language and coroutines |
| [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) | 1.7.3 | Apache-2.0 | JSON parsing |
| [Coil](https://github.com/coil-kt/coil) | 2.7.0 | Apache-2.0 | flag image loading |

Country and language data is derived from CLDR and tzdata and is redistributed
under the licences above. The pinyin transliterations were generated at build
time with [pypinyin](https://github.com/mozillazg/python-pinyin) (MIT).
