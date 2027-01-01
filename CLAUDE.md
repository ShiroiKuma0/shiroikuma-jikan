# 白い熊 時間 — shiroikuma-jikan

## What this is

An own Android app, not a fork: everything about date and time in one place, in the black-yellow
look — a world clock with daylight bands, map and globe; clocks to look at; an alarm and a
stopwatch; the Japanese calendars (和暦, 旧暦, 六曜, 不定時法).

- Label `白い熊 時間`, UI page `白い熊 時間 UI`, app ID and namespace `shiroikuma.jikan`.
- Kotlin, Jetpack Compose, one `:app` module, `minSdk 26`. No Fossify commons.
- Licence GPL-3.0-or-later (the alarm logic is ported from Fossify Clock).
- English, Japanese and Czech, all complete in every build: every string added or reworded gets
  its Japanese and its Czech in the same change, and the key sets of `values`, `values-ja` and
  `values-cs` are compared before a build is called done. Czech: vykání in messages, the
  infinitive on buttons, „…“ quotation marks, „adresář“ and never „složka“.

The plan, with every decision 白い熊 took, is `~/.claude/plans/jikan-plan.md`. Read it before
starting a stage. It is delivered in six stages; `CHANGELOG-shiroikuma.md` says which are in.

## Repository

- Own project: branch `main` only, no upstream, no mirror branch.
- Sync, commit and release are the global skills “up”, “c”, “p”, with the sheet
  `~/.claude/skills/up/repos/shiroikuma-jikan.md`. “up” has nothing to do here.
- Never commit or push unless 白い熊 says so.

## Version and build

- `gradle.properties` holds `APP_VERSION` (ours; it changes only when 白い熊 authorises it,
  never with a stage of the plan — it is `0.1.1` since 2026-12-19, after `0.1.0` on 2026-12-12 and `0.0.1` earlier that day; the first release was `0.0.0+031`), `BUILD_NUMBER` (the `+NNN`, back to 0 whenever
  `APP_VERSION` rises) and `FORK_VERSION_CODE` (a plain number, one higher per build, never reset).
- Build, sign, copy to `~/tmp` and raise the counters:
  `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew buildFork < /dev/null`
- `assembleRelease` alone compiles and signs without copying or counting — use it for checks.
- Unit tests: `./gradlew testDebugUnitTest`.
- Signing reads the gitignored `keystore.properties`, which names the keystore and a password
  file outside the tree. No password is ever written here, in a commit or in a chat.
- The compile SDK is 37.2 (`release(37) { minorApiLevel = 2 }`); Compose requires 37.1 or later.

## Where things live

`app/src/main/java/shiroikuma/jikan/`:

| package | holds |
| --- | --- |
| `sk` | the theme: colour roles, sizes, fonts, pills, switches, dialogs, menus, rows, pickers, the UI page, Export / Import, app language |
| `astro` | Astronomy Engine (vendored, MIT) and a thin façade |
| `koyomi` | the Japanese calendars and 不定時法 — pure Kotlin, unit-tested |
| `jtext` | the Japanese text formats for time, duration and date — pure Kotlin, unit-tested |
| `geo` | cities, coastlines, zone shapes, projections |
| `ui` | the tab bar and one screen per tab |
| `alarm`, `chime`, `widget`, `dream`, `diag` | alarm path, the hourly time signal, widgets, screensaver, diagnostics |
| `timeset` | the internet clock (SNTP, unit-tested) and the setter of the system clock and zone through Shizuku; its screen is `ui/timeset` |

Packages appear with the stage that needs them.

## Rules of this app

- **No colour outside the role table.** Every colour is a role in `sk`, set on the UI page. The
  only colour in XML is the window background in `themes.xml`, which the platform draws before
  any code runs.
- **Calendar arithmetic is not trusted until checked** against published tables (国立天文台);
  each formula has unit tests with values taken from them. A 暦注 that cannot be checked is left
  out.
- **Widgets that tick are drawn by 白い熊 自由作業盤**; 時間 offers its values read-only. Anything
  that must change in 自由作業盤 is sent to its own chat, never edited from here.
- State that must survive closing the app — the open tab, each tab's view, clocks, tab order —
  lives in the preferences file `shiroikuma_jikan`; the theme's in `shiroikuma_ui`. Both travel
  in Export / Import.
- No file written on the phone ends in `.log`.
- **The network is used for two things only.** The Sumō calendar downloads the 日本相撲協会's
  monthly pages (`sumo.or.jp/IrohaEventSchedule/index/YYYY-MM`) when 白い熊 asks for it on the UI
  page (`ui/koyomi/SumoStore.kt`). The rows the app carries are `koyomi/SumoRows.kt`, generated
  from saved pages by `.scratch/sumo/rows.py`; the site turns away requests from the PC, so new
  pages come as files 白い熊 saves in a browser. And the tab “Set time” asks internet clocks for
  the time (SNTP, `timeset/Ntp.kt`): once when the tab is opened, and when 白い熊 taps the
  difference or “Synchronise”.
- **The system clock and zone are set through Shizuku** (`timeset/SystemClock.kt`): the shell's
  `cmd alarm set-time` and `cmd alarm set-timezone`, which the Master has (Android 12, checked
  2026-12-19). An app may not set them itself. Nothing is set before 白い熊 presses “Set” or
  “Synchronise”.
- **A search field over a list has the filter look** of the black-yellow-theme skill
  (`SkSearchField`): magnifier, found / all, a cross that empties it. Share bar, filter row and
  fold-under (`SkFilters.kt`) stand only in the search of the file dialog; no other list of the
  app has states, filters or sort orders to narrow it by.
- **Files and directories are asked for through `SkFileChoice.kt` only**: the app's own dialog
  with "All files access", else Android's picker. What is shared goes through `SkShare.open`.
