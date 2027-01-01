<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.png" width="120" alt="白い熊 時間 icon" />

# 白い熊 時間

**Everything about date and time in one place, in black and yellow.**

An Android app of its own, not a fork: a world clock with daylight bands, a map and a globe; clocks to look at; an alarm and a stopwatch; the Japanese calendars — 和暦, 旧暦, 六曜, 干支, 二十四節気, 七十二候 and the unequal hours of 不定時法; a Sumō calendar; the Czech working calendar and name days; and a page that sets the phone’s clock from internet clocks.

App id `shiroikuma.jikan`. English, 日本語 and Čeština, all complete.

**📥 Latest release: [`0.1.1+012`](https://github.com/ShiroiKuma0/shiroikuma-jikan/releases/latest)** — [all releases »](https://github.com/ShiroiKuma0/shiroikuma-jikan/releases)

</div>

---

## 🌍 世界時間 — the world clock
Your places as bands of daylight, dusk and night side by side, so that the hour at which everyone is awake is seen at a glance. The same places on a map and on a globe with the line of night, both of which can be turned and scrubbed through time.

## 🕰 Clocks to look at
日時 writes this moment every way there is: in Japanese words, in digits, as ISO dates, as counts, and in fourteen calendars of the world, each with a short description and a link to Wikipedia. 大時計 fills the screen with the time; スタジオ時計 draws the minute as a ring. Both have a bedside mode and serve as a screensaver.

## ⏰ Alarm and stopwatch
Alarms that ring before the phone is first unlocked, in your own colours, with large blocks to stop or snooze. A stopwatch with laps. An hourly time signal.

## 🎌 The Japanese calendars
暦 shows a month with 旧暦, 六曜, 干支, 二十四節気, 七十二候, 十二直, the lucky and unlucky days and the public holidays since 1948 — every word with its reading and an explanation, a tap away. 和時計 is the clock of old Japan: six hours from dawn to dusk and six from dusk to dawn, which stretch and shrink with the season. 太陽と月 gives rise and set, twilight and the phase of the moon.

The calendar arithmetic is checked against published tables — 国立天文台’s among them — in unit tests; what could not be checked is left out.

## 🏯 大相撲 — the Sumō calendar
Every day of the six tournaments under the name the old calendar of Sumō gives it — 初場所初日, 初場所二日 … 初場所中日 … 初場所千秋楽 — with 土俵祭, 番付発表, the advance sale, every stop of the tours and the 日本相撲協会’s other events. Each entry opens a description, in Japanese, English and Czech. The app carries the schedule known when it was built and fetches the association’s monthly pages when you ask it to.

## 🇨🇿 Pracovní kalendář and Svátky
The Czech working calendar in the form it is printed in: weeks, dekády, working days and hours by month, quarter and year, for any year. Beside it the Czech name days, the public holidays and the významné dny, as a month and as a list of the whole year that folds by month. A crossed-out basket marks the holidays on which the law closes the larger shops, and 24 December, when they close at noon.

## 🎯 時刻合わせ — set the time
For a phone without a mobile network to take the time from. The page shows the phone’s time, date and zone and sets all three: the zone from a belt of offsets and their cities, the date and time on wheels. A gauge shows how far the phone is off against four internet clocks, to the millisecond, and one button puts it right. The system clock is set through [Shizuku](https://github.com/RikkaApps/Shizuku), since an app may not set it itself.

## 🧰 Tools
A time converter between your places, a date calculator, and countdowns that announce themselves.

## 📂 Its own file and share dialogs
Backups, fonts and exports are chosen in the app’s own file dialog, with five looks, sorting, and a search by name, tags or regular expression. It needs “All files access”; without it the app uses Android’s picker. What is shared goes through the app’s own share dialog, whose targets can be ordered, renamed, recoloured and hidden.

## 🎨 Black and yellow, all of it settable
Every colour, size and font is a role on the app’s own UI page, with a preview of each surface; the whole set travels in one export file. The tabs stand in rows and can be dragged into any order; where they would take too much of the screen, the rows are moved sideways. A 暦 widget for the home screen, and the app’s values offered read-only to other apps.

---

## Built with
- [Astronomy Engine](https://github.com/cosinekitty/astronomy) (MIT) for sun, moon and seasons.
- The alarm logic is ported from [Fossify Clock](https://github.com/FossifyOrg/Clock) (GPL-3.0).
- The system clock is set through the [Shizuku](https://github.com/RikkaApps/Shizuku) API (Apache-2.0).
- The clock typeface is [Unbounded](https://github.com/googlefonts/unbounded) (OFL).
- Data sources are named in [`licenses/DATA.txt`](licenses/DATA.txt).

The code is under GPL-3.0-or-later.

## Building
```
git clone https://github.com/ShiroiKuma0/shiroikuma-jikan
cd shiroikuma-jikan
./gradlew assembleDebug
```
JDK 21 and the Android SDK 37.2 are needed. A signed release (`./gradlew buildFork`) reads a `keystore.properties` of your own.

The full list of changes is in [`CHANGELOG-shiroikuma.md`](CHANGELOG-shiroikuma.md).
