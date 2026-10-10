# Fork readiness checklist

Goal: stand `:keitai` up as a clean standalone fork of AntennaPod that can be
branded, built, signed, released, and kept in sync with upstream `develop` with
minimal friction. The big advantage we designed for: `:keitai` is **additive** —
a new module plus one `include` line — and touches **zero** engine/`:app` code,
so merging upstream stays nearly conflict-free.

## 1. Identity & branding
- [ ] **applicationId** — currently `de.danoeh.antennapod.keitai` (`+ .debug`).
      Move to your own reverse-domain (e.g. `com.yourname.keitaicast`) so it is
      unambiguously a separate app, not impersonating AntennaPod.
- [ ] **App name** — currently inherits `"AntennaPod Debug"` from
      `common.gradle` (`resValue app_name`). Set your own (override the resValue
      in `keitai/build.gradle` buildTypes, or stop applying that part). Pick a
      name that does **not** imply it is official AntennaPod.
- [ ] **Launcher icon** — currently the Android default
      (`@android:drawable/sym_def_app_icon`, placeholder). Add a real icon set
      and drop `tools:replace="android:icon"` if no longer needed.
- [ ] **namespace** — `de.danoeh.antennapod.keitai` is fine to keep (it only
      affects the generated R/BuildConfig package) or rename to match your id.

## 2. Licensing & attribution (important)
- [ ] AntennaPod is **GPL-3.0** → the fork **must** remain GPL-3.0. Keep the
      `LICENSE` file.
- [ ] **Credit upstream** clearly (README/NOTICE: "based on AntennaPod, …").
- [ ] **Do not** use the AntennaPod name/logo as if official (trademark). The
      forks Podcini / FocusPodcast are the precedent — own name, own branding.

## 3. Build & release
- [ ] **Signing** — add a release `signingConfig` + keystore (currently debug
      signing only; release is unsigned/minify off).
- [ ] **Flavors** — currently `free`/`play` (inherited via `playFlavor.gradle`)
      because engine modules carry the `market` dimension. The app uses no
      Play-services/cast/wear, so **`free`** is the real target
      (`:keitai:installFreeDebug`). Either keep both flavors, or drop to a single
      flavor with `missingDimensionStrategy 'market', 'free'` and stop applying
      `playFlavor.gradle` (verify dependency matching still resolves).
- [ ] **versionCode / versionName** — own scheme (currently `1` / `"0.1"`).
- [ ] **Keitai Dev Kit dependency** — local development uses
      `dev.keitai:devkit-core:0.1.0-SNAPSHOT` from `mavenLocal()`. Publish a
      versioned artifact to a reproducible remote repository before CI or release builds.
- [ ] **SDK** — the keitai app overrides `minSdk` to 29 for the KYF42 and inherits
      `targetSdk 36` from `common.gradle`.

## 4. Tracking upstream AntennaPod
- [ ] Add upstream as a remote:
      `git remote add upstream https://github.com/AntennaPod/AntennaPod.git`
- [ ] Keep the fork = `upstream/develop` + the `:keitai` module. Because our
      changes are additive, periodic `git merge upstream/develop` should be
      low-conflict; the only likely conflict is the `include ':keitai'` line in
      `settings.gradle` (trivial).
- [ ] Keep the fork **additive-only**: do not edit engine/`:app` files here. Any
      generic improvements (e.g. the D-pad accessibility work on the spike
      branch) should be upstreamed to AntennaPod separately, not carried as fork
      diffs.
- [ ] After each merge: `JAVA_HOME=…openjdk@21… ./gradlew :keitai:assembleFreeDebug`
      to catch engine API drift early (e.g. the Media3 command surface).

## 5. Quality gates before a release
- [ ] `./gradlew :keitai:assembleFreeDebug` (compiles under `-Werror`).
- [ ] `./gradlew :keitai:checkstyle lint` (style/lint clean for the module).
- [ ] Manual smoke test on the KYF42: subscribe (search + URL), play, controls,
      sleep timer, settings.

## 6. Distribution
- [ ] Decide channel: GitHub Releases (sideload APK to the keitai), and/or
      **F-Droid** (the `free` flavor avoids proprietary deps, which F-Droid
      requires — good fit). F-Droid needs a metadata recipe + reproducible build.
- [ ] Document the user install path for the phone:
      `adb -s <serial> install -r keitai/build/outputs/apk/free/debug/keitai-free-debug.apk`

## Open decisions
- Final app name, icon, applicationId.
- Single-flavor vs free/play.
- Distribution channel (GitHub / F-Droid / both).
