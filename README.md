# Snowboard Rush: Mountain Adventure

![feature graphic](metadata/en-GB/images/featureGraphic.png)

**Snowboard Rush** is an endless downhill-snowboarding game for Android. Carve
down a living, procedurally generated mountain, jump over rocks and canyons,
land flips and chase your best distance — all with one finger.

Everything in the game is earned by playing: there are **no in-app purchases**
and nothing to buy with real money. The game can be played fully offline.

## Built on Lato

Snowboard Rush is a derivative of **Lato**, a downhill-snowboarding game by
**Andreas Redmer** and contributors (available on F-Droid). All original
authorship and copyright are preserved in the source files. Our changes include
a Box2D-based ground-contact model, new UI, missions and store presentation.

Huge thanks to Andreas Redmer for creating and open-sourcing the original game.

## License

This program is free software, licensed under the **GNU General Public License,
version 3 or later (GPL-3.0-or-later)**.

> Copyright (C) 2020-2023 Andreas Redmer and contributors
> Copyright (C) 2026 Khalid Mustafa Tech
>
> This program is free software: you can redistribute it and/or modify it under
> the terms of the GNU General Public License as published by the Free Software
> Foundation, either version 3 of the License, or (at your option) any later
> version.
>
> This program is distributed in the hope that it will be useful, but WITHOUT
> ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
> FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
>
> You should have received a copy of the GNU General Public License along with
> this program. If not, see <https://www.gnu.org/licenses/>.

The full license text is in [LICENCE](LICENCE).

## Project layout

| Path | Contents |
|------|----------|
| `p/core`      | Shared game code (libGDX) |
| `p/desktop`   | Desktop launcher (for development) |
| `p/android`   | Android launcher and resources |
| `p/assets`    | Game assets (graphics, sound, fonts) |
| `metadata/`   | F-Droid-style store listing and changelogs |
| `logic-test/` | Headless game-logic regression tests |
| `phys-test/`  | Headless Box2D ground-contact probe |

## Building

Requires JDK 17 and the Android SDK.

```bash
cd p

# Run on desktop (development)
./gradlew :desktop:run

# Debug APK
./gradlew :android:assembleDebug

# Release bundle (needs your own signing keystore — see below)
./gradlew :android:bundleRelease
```

### Signing and Firebase (not included in this repository)

For your own safety, build-time secrets are **not** committed. To make a signed
release build you need to provide your own:

* **`p/keystore.properties`** — pointing at your keystore (`storeFile`,
  `storePassword`, `keyAlias`, `keyPassword`). Debug builds work without it.
* **`p/android/google-services.json`** — your own Firebase config. A template is
  provided at [`p/android/google-services.json.example`](p/android/google-services.json.example);
  copy it to `google-services.json` and fill in your project's values.
* **`p/local.properties`** — `sdk.dir=/path/to/your/Android/sdk`.

These paths are listed in `.gitignore` and must never be committed.

## Credits

* Original game **Lato** by **Andreas Redmer** and contributors — GPL-3.0.
* This fork maintained by **Khalid Mustafa Tech**.
