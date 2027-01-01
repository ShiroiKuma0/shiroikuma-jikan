# 白い熊 時間 — changelog

## 0.1.1+012 — 2027-01-01

### 白い熊 時間

- +009: the source file and composable of the tab bar are renamed to “TabBar”; nothing visible.
- +010: Svátky shows on which Czech public holidays the law closes the shops (No. 223/2016 Sb.,
  shops over 200 m²). A crossed-out basket stands at the top right of the day in the month; on
  24 December, when the shops close at 12 o’clock, it is orange with “12” under it. The list of
  the year, the line under the chosen day and the holiday’s dialog have the basket too and say it
  in words; the dialog also names the law and the shops that may stay open. Good Friday, 1 May, 5
  and 6 July and 17 November carry no mark: the shops may open. Before October 2016, when the
  law came into force, nothing is marked. Both colours are roles in the section “Calendar”.
- +010: what the app shares (Diagnostics → Share) goes through the app’s own share dialog instead
  of Android’s sheet: the apps as pills, which are held and moved into any order, hidden, or
  edited — name, icon (a glyph, an app’s icon or a picture) and colours — and direct targets
  inside other 白い熊 apps. The colour picker has sliders for red, green and blue with a live
  preview.
- +011: the app’s own file dialog, in place of Android’s picker, for the backup directory, the
  import of a backup, the import of a font, the export of diagnostics and a picture for a share
  pill. It lists real directories in five looks, sorts them, makes new ones, goes to the storages
  and the places used last, and searches by name, by tags and by regular expression, with filters
  over what was found.
- +011: the file dialog needs “All files access”. The app asks for it at the start while it is
  missing, and “Not now” leaves it until the next start; without it Android’s picker is used as
  before. A new section “File dialog” on the UI page shows the state of the access and holds the
  tag list and the colours.
- +011: a share pill or a filter held with a still finger opens its menu or says what it does,
  instead of acting; the icons in the editor of a share pill have a spoken name.
- +012: the basket and the text beside it are light red instead of pure red, which was hard to
  read on black. The basket is as tall as the day’s number and level with it, its stroke is
  thicker and the text a little bolder.
- +012: violet is no longer among the colours offered for a share pill, and the colours have a
  spoken name.
- +012: a mail with a fixed receiver can go to a direct target too, which gets its files, or
  without files its text, and never the address.
- +012: “All files access” is also asked for when the app is reopened from the recent apps after
  it had ended.
- +012: opening a picture remembers its own look of the file dialog and begins with tiles.

## 0.1.1+008 — 2026-12-19

### 白い熊 時間

- 0.1.1+000: the version is 0.1.1 by 白い熊’s word; the counter starts again at +000.
- +000: a new tab, “Set time” (時刻合わせ, Nastavení času). It shows the phone’s own time, date and
  time zone, and sets them — made for a phone that has no mobile network to take the time from.
  - The time zone is chosen from a belt of every offset in use, each with the time there, and
    from the cities of the chosen offset; “Here” takes the zone of the nearest city, “Search”
    looks through all cities.
  - The date and the time are set on wheels, which run with the clock until one is touched.
  - A line at the top — “Cancel” in red and “Set” — is faded until something is changed and
    lights up then; the clock card says what will be set.
  - The internet clock: the app asks four internet clocks for the time (SNTP) when the tab is
    opened and on a tap, drops answers that stand apart, and shows how far the phone is off.
    “Synchronise” sets the phone’s clock to it, measures again and corrects once more.
  - The system clock and zone are set through Shizuku, with the shell’s `cmd alarm set-time` and
    `cmd alarm set-timezone`, because an app may not set them itself. Without Shizuku, or
    without its permission, the tab says so and offers the way to it.
  - The colours of the tab are roles of a new section “Set time” on the UI page.
- +000: the network is now used for two things: the Sumō calendar’s pages, and the internet
  clocks of “Set time”.
- +000: the city search of “Add a city” has the filter look: a magnifier, the number found beside
  the number of all cities, and a cross that empties the field. Roles in a new section “Filters”.
- +001: the tab bar takes at most a share of the screen’s height — “Tab bar: at most this much of
  the screen height” on the UI page, 20 % at first. Where the tabs would need more rows than
  that, they keep their labels, the rows become wider than the screen and are moved sideways
  together; an arrow stands at each side where more tabs lie, and a tap on it moves the rows on.
  The open tab is brought into sight.
- +001: “Set time” fits itself to the height of the screen, so that the half-unfolded screen
  shows the whole page without scrolling.
- +002: the internet clock is a dashboard: a gauge with a hand — left of the middle the phone is
  behind, right of it ahead; green up to half a second, orange up to five, red beyond — then four
  framed figures (accuracy, number of servers, the last synchronisation, the difference then)
  and the round button “Synchronise”. A tap on the gauge measures again. The wheels of date and
  time have three rows.
- +003: on the half-unfolded screen the right figures are narrower, and the gauge and
  “Synchronise” larger; the card is as high as the gauge.
- +004: on the folded screen “Cancel” is never cut short; the button beside it is named “Set all”.
- +005, +006: on the folded screen the gauge has one large size with its scale written on it, and
  “Synchronise” is as wide as its dial.
- +007, +008: the hand of the gauge leaves the numbers of the scale readable: it breaks only
  where it would cross a number, close around it.

## 0.1.0+013 — 2026-12-12

### 白い熊 時間

- 0.1.0+000: the version is 0.1.0 by 白い熊’s word; the counter starts again at +000.
- 暦: the week begins on Monday. “First day of the week” on the UI page, section “Calendar”, sets
  it back to Sunday.
- 暦: a Sumō calendar. Every day of the six 本場所 is named as the old calendar of Sumō names it —
  初場所初日, 初場所二日 … 初場所中日 … 初場所千秋楽 — and with them the day the 番付 is published
  (初場所番付発表), the day the advance sale opens and the association’s other dated events. A
  square of the month shows a short word in a colour of its own (role “Sumō”); a tap on it, or on
  the row “Sumō” under the chosen day, opens a dialog with the reading and the description: the
  tournament’s full name, the day of fifteen, the venue, first and last day, 番付発表 and the
  advance sale. In Japanese, English and Czech. “Sumō calendar” on the UI page switches it off.
- +001: the Sumō calendar is now built from the rows of the 日本相撲協会’s own monthly pages
  (大相撲スケジュール, November 2026 to March 2027, as saved on 2026-12-13): 土俵祭 on the eve of
  each tournament (初場所土俵祭), every stop of the winter tour (冬巡業：静岡市) with venue, contact
  and telephone, and the other entries under the names the association gives them. Behind them
  stand the tournaments of 2027 and 2028 from its 年間日程表. An entry with a page of its own has
  a pill “Open the page” in its dialog.
- +001: “Update the Sumō calendar” on the UI page, section “Calendar”, downloads those monthly
  pages on the device — from last month on, as far as the site leads — and puts their rows in
  place of the carried ones, month by month; what was downloaded is kept in the app’s own files.
  For this the app now holds the permission to use the network (`INTERNET`); nothing else in the
  app uses it.
- +002: “Sumō” is written with a capital letter everywhere, in English and in Czech (“Sumó”).
- +003: the tab bar no longer scrolls sideways: tabs that do not fit go on to a further row, so
  that every tab is in sight. A long press still lifts a tab, now across the rows.
- +003: a tab of its own for Sumō (大相撲): a month with a short word for every entry in its day’s
  square, and under it the month’s entries in full, each opening its description; “Today” and
  “Update the Sumō calendar” above the month. 暦 keeps its Sumō line.
- +003: a new tab, the Czech „Pracovní kalendář“, in the form printed in the Czech Republic: a
  year, month by month — the weeks from Monday with their number and their working days, the
  three dekády (numbered 1 to 36 through the year), the month’s working days with the paid
  holidays beside them (“20 +1*”) and its hours at 8 and at 7.5 hours a day, without and with the
  paid holidays; after every third month the quarter; under the year its totals and the table of
  hours for one to nine days. One, two or three months side by side, as the screen allows.
  Checked against a printed calendar for 2027 (252 working days, 2016 / 1890 hours, 2088 / 1957.5
  with the paid holidays).
- +003: a new tab, Svátky: a month of the Czech calendar with whose name day each day is and the
  thirteen public holidays marked in a colour of their own (role “Czech holiday”); under it the
  chosen day, and the whole year as a list that folds by month. A holiday opens a description:
  its name, whether it is a state holiday or another day off, and what it marks. The name days
  are those of the Czech Wikipedia’s calendar (CC BY-SA 4.0); the holidays follow zákon
  č. 245/2000 Sb., Good Friday from 2016.
- +003: a tap on a holiday in the Pracovní kalendář opens that day in Svátky.
- +004: Svátky: the twenty významné dny of the law — working days such as Den památky Jana
  Palacha — are in, each from the day the law named it, marked apart from the holidays: a ◆ in a
  colour of its own (role “Czech significant day”) in the month, a line of their own in the list
  and under the chosen day, and a description behind a tap. The list under the month is closer
  set, and no date breaks over two lines any more; the same in the list of the Sumō tab.
- +005: the Sumō download failed on the Mate XT with “Trust anchor for certification path not
  found”: the site’s certificate leads to “GlobalSign Root R46”, which that system does not
  carry. The app now brings that root along, for `sumo.or.jp` only.
- +005: the Czech calendars go from year to year: the arrows of the Pracovní kalendář read “Year
  before” and “Year after” (they read as month arrows), and the list of Svátky has the same two
  arrows beside its year.
- +006: the Sumō download reached the site in +005 but took one month’s page for several — every
  entry of December came three times and more — and ran through thirty requests before the
  screen moved. It now reads from each page which month it is of (where its two arrows lead),
  takes no month twice, stops as soon as the site does not go on, follows the arrows with the
  session cookie and the page it came from as a reader does, and takes every entry once. The
  toast names the months it read. What +005 stored is dropped.
- +007: the Sumō download of +006 read November 2026 only: it looked for the page’s arrows in a
  form the site does not write, and so thought the first page the last. It no longer follows
  arrows at all: it asks for each month by its own address, from last month on, until the
  association has no page for one — an error, a page sent elsewhere, an empty one, another
  month’s page or one read already ends it — fourteen months at most.
- +008: the downloaded Sumō calendar travels in Export / Import, with “The app’s own state”: an
  entry “`sumo.tsv`” beside “`app.json`”. On import only lines that read as rows are taken.
- +009: the cog of the tab bar stands in the top row, not the bottom one.
- +010: Sumō entries have a name in English and Czech too — “Hatsu basho: day 1, the opening
  day”, „Hacu bašo: 1. den, zahajovací“, “Winter tour: 始良市” — in the list, the squares, the
  rows of 暦 and the dialog, which keeps the Japanese name and its reading under the translated
  one. A town or a person’s name stays as the association writes it. Japanese is unchanged.
- +011: the cog takes room in the top row of the tab bar only; the rows under it run the whole
  width.
- +012: the wording of the Sumō calendar as 白い熊 corrected it: 土俵祭 is the “dohyō blessing”,
  „posvěcení dohjó“ (“Dohyō”, „Dohjó“ in the squares), a 巡業 is a „turné“ in Czech, the halls
  stand in “Tōkyō” and “Ōsaka” („Tókjó“), the association is the “Japan Sumō Association”, and
  „Velké Sumó“ has its capital.
- +013: the same spelling in the world clock: “Tōkyō”, “Ōsaka”, “Kyōto”, “Kōbe”, “Kitakyūshū”,
  “Higashiōsaka”, “Kōchi” and “Kōfu” in English, „Tókjó“, „Ósaka“, „Kjóto“ … in Czech — in the
  city search, on the map and the globe, and in clocks already set. A search for the plain
  spelling still finds them.

## 0.0.1+002 — 2026-12-12

### 白い熊 時間

- +000: world clock, list: a long press on a row that is let go where it was lifted opens a menu with
  one item, “Remove clock”. A long press followed by a drag still moves the row among the others.
  (First built as 0.0.0+032.)
- +001: the globe of the launcher icon is larger — 66 dp across instead of 57.5, the whole safe
  zone of an adaptive icon.
- +002: adding a city: the search no longer runs in the UI on every letter. It runs beside it, a
  new letter drops the search before it, and the names are prepared for comparing only once —
  typing stays fast.

## 0.0.0+031 — 2026-12-12

### 白い熊 時間

The first release. Everything below is new.

- The project is set up: Kotlin, Jetpack Compose, one module, signed release builds through `buildFork`.

#### Stage 6 — 道具 (0.0.0+021)

- New tab 道具 with three tools.
- Time converter: a date and a time at one place of the world clock, shown at every other.
- Date calculator: the days, the weeks and days, and the years, months and days between two
  dates; and the date a number of days from the first.
- Countdowns: named days or moments, soonest first, with the days left — the hours, minutes and
  seconds within a day of it — and the days since once passed. They travel in the export.
- Values for widgets: `countdown_count`, `countdown_<n>_name`, `countdown_<n>_days`,
  `countdown_<n>_millis`.

- +022: adding a place to the world clock crashed, in every build since the list of cities came
  in: the packager unpacks an asset whose name ends in `.gz` and drops the ending, so the file
  was not found. It is now `geo/cities.bin`.

- +023: the UI page's sections “Map”, “Japanese clock”, “Sun and moon”, “Calendar”, “Alarm” and
  “Tools” open with a sample drawn from their own roles; each countdown has an icon.
  The frames of the day marks, the chosen sound, the answer blocks and today's square follow the
  settable pill widths.

- +024: the month's old name (師走 …) stands large in the title of 暦, with its reading. A tap on
  it, on the 旧暦, 六曜, 干支, 節気 and 十二直 rows, and in 和時計 on the bell and on the zodiac
  hour opens a list nearly as tall as the screen: every word with furigana and a line on what
  it means, the present one framed. On the dial, the words at dawn and dusk are no longer
  painted over.

- +025: in 和時計 the zodiac hour with its quarter is the name of the moment and the bell stands
  under it; the list is that of the twelve hours, each with its bell in the note. No furigana on
  the pages, only in the lists. A tap on the dial opens the list at the hour tapped. A long
  touch copies a Japanese word, a row's value or a line of a list. A word on the dial that lies
  across dawn or dusk is drawn whole.

- +026: the backlog after the six stages.
  - A widget of 時間's own, “Today in the old calendar”: the date, the 旧暦 day under its month's
    old name, 六曜, the day's 干支 and the 節気 or 候, and a holiday or 暦注. One picture painted
    from six colour roles of its own (section “Widget” of the UI page, with a sample); drawn anew
    at midnight, after a restart, when the clock is set and when the app is left. A tap opens 暦.
  - The values offered to other apps gain 和時計 (hour, quarter, bell, next bell, dawn, dusk) and
    the sky (sunrise, sunset, moonrise, moonset, the moon's phase angle, lit part and age).
  - The look and the language are copied to device-protected storage, so that an alarm before
    the first unlock is drawn in the chosen colours and language.
  - A time can be typed (730, 0730, 7:30) under every pair of wheels; a date is picked from the
    grid of its month or typed as eight digits.
  - A notification when a countdown reaches its moment, with a switch in 道具.
  - The moon is drawn mirrored for a place south of the equator.
  - On the map and the globe a long touch and a drag sideways moves the shared moment.
  - Holidays from 1955 (Cabinet Office's list); the lists gain 七十二候 with readings and
    meanings, and 十二直 its meanings.
  - The map's sample on the UI page no longer takes the touch, so the page scrolls over it.
  - Checked against fetched tables: 六曜 and the lucky and unlucky days of every day of 2026;
    sunrise and sunset in Tokyo against 暦要項 2026; the holiday dates of 1970–2027 against the
    Cabinet Office.

- +027: what +026 left open.
  - Places, clocks and countdowns are copied to device-protected storage too, so that they can
    be read before the first unlock; a countdown reached then is announced.
  - Holidays from the first day of the law, 20 July 1948: 1948–1954 by the law as it then was.
  - The bells are named as 国立天文台 names them: 朝四つ (was 昼四つ), 夜五つ (was 宵五つ),
    暁九つ and 暁八つ (were 夜九つ and 夜八つ).
  - 七十二候: the readings are 国立天文台's (eight changed), the English lines the English
    Wikipedia's. 十二直: 危 is read あやふ.
  - The widget is drawn in the font of the headings.
  - Checked against fetched sources: 三隣亡 of 2026 (33 days); the equinox days of 1955–1989
    against the holiday table; all 24 節気 readings; the names of all 72 候 against 国立天文台.

- +028: the bells bear their common names again — 昼四つ, 宵五つ, 夜九つ, 夜八つ — because all
  twelve of those have a published reading; 国立天文台's wording of the four (朝四つ, 夜五つ,
  暁九つ, 暁八つ) stands beside them in the list of the hours.

- +029: a long touch on a tab, let go without a move, opens its menu: hide the tab, show all
  tabs, the UI page (a long touch and a drag still moves the tab). “Show all tabs” also heads
  the “Tabs” section of the UI page. 日時 gains “Calendars of the world”: the day in the
  Chinese, Korean, Minguo, Buddhist, Indian, Hebrew, Islamic (two), Persian, Coptic, Ethiopian
  (two) and Julian calendars and in 皇紀.

- +030: every calendar of the world in 日時 unfolds (› at its right) to say what it is, with a
  pill that opens its Wikipedia article in the browser — the Japanese, Czech or English one by
  the app's language, the English one where the Czech Wikipedia has none.

- +031: places, clocks and countdowns are no longer copied to device-protected storage; the
  copy of +026 to +030 is deleted at the next start. Colours and language stay there for the
  alarm. A countdown reached before the first unlock is announced after it.

#### Stage 5 — 暦 (0.0.0+019)

- New tab 暦: a month of the Western calendar, weeks from Sunday; each day with its day of 旧暦
  (the month where one begins), its 六曜, and the 節気 that begins on it; holidays and Sundays in
  red, Saturdays in blue, today framed.
- Under it, the chosen day: holiday, 和暦, 旧暦 with its 和風月名, 六曜, 干支 of the year and of
  the day, the 節気 and the next one with its minute, 七十二候, 暦注 (天赦日, 不成就日) and the
  length of the month of 旧暦.
- 旧暦 from 朔 and 中気 at Japan's time with the 天保暦's rules; 2033 has 閏11月.
- Holidays 1970–2050 from holiday-jp/holiday_jp (MIT); after 2050 by today's law.
- Tests against 国立天文台's 暦要項: all 24 節気 and all 朔 of 2026 to the minute, 立春 and 冬至
  of 2025; the first day of 旧暦 2020–2030, the leap months 2000–2040, whole months 1900–2050,
  and the law's holidays against the table for 2022–2050.
- Values for widgets: `kyureki`, `kyureki_ja`, `kyureki_month_name`, `rokuyo`, `kanshi_year`,
  `kanshi_day`, `sekki`, `ko`.
- +020: 十二直, 一粒万倍日 and 三隣亡 by 節月, after the tables of 国立天文台's 暦Wiki and of the
  Japanese Wikipedia; the list of all 248 年号 from 大化 to 令和, by period, with reading and
  years (from the Japanese Wikipedia's list, CC BY-SA).

#### Stage 4 — 和時計, 太陽と月, 時報 (0.0.0+017)

- New tab 和時計: the unequal hours of the Edo period at a chosen place. Dawn and dusk are the
  sun 7°21′40″ below the horizon; the day and the night have six parts each. A dial of 24 hours
  shows the twelve parts as long as they are today, with their bells and zodiac hours, and one
  hand. Below it: the bell that rang last, the zodiac hour and its quarter, the next bell, dawn,
  dusk and the length of a part by day and by night.
- The bell rings in the middle of its zodiac hour; “A zodiac hour begins at its bell” on the UI
  page turns that round.
- Where the sun does not reach that depth, the dial shows six to six by the clock and says so.
- New tab 太陽と月: altitude and azimuth of sun and moon, rising, noon and setting, the length
  of the day, the three twilights, the next equinoxes and solstices, the moon drawn in its
  phase with its lit part and age, and the next four quarters.
- The place is one of the world clock's rows, chosen on either tab.
- 時報: a time signal on the hour — three pips and a long tone — switched on the UI page under
  “Alarm”, with a first and a last hour and a test.
- Unit tests for the unequal hours, and the full moon of 2026-03-03 and the December solstice of
  2026 against 国立天文台's published times.

- +018: the words on “Stop” and “Snooze” are measured exactly as they are drawn, so that no
  word is broken.

#### Stage 3 — アラーム, ストップウォッチ, values for widgets (0.0.0+007)

- アラーム tab: alarms with a time, days of the week, a name, a sound and vibration; what rings
  next and in how long; snooze and stop from the notification and from a screen over the lock
  screen; an alarm nobody answers snoozes itself. The scheduling logic follows Fossify Clock.
- Alarms are kept in device-protected storage and handed to the system as an alarm clock; they
  are handed over again after a restart (also before the first unlock), an update, and a change
  of the clock or the time zone.
- What the phone must allow, as rows under the alarms: notifications, no battery saving,
  Huawei's auto-launch, and on later Android versions exact alarms and the full-screen intent.
- “Alarm” section on the UI page: its seven colour roles, the length of a snooze, and the time
  after which an alarm snoozes itself.
- Diagnostics: the alarm trace, behind a switch that is off by default, with the recording
  notification (Mark, Turn all off).
- A read-only content provider, `shiroikuma.jikan.values`, offers the time, the Japanese text
  time and date, the next alarm and the world-clock rows to 白い熊 自由作業盤, which draws the
  widgets that tick. 時間 has no widget of its own yet: today's 暦 comes with stage 5.
- The stopwatch of this stage was built in +004.
- +016: “Stop” and “Snooze” are black blocks with a yellow frame, their bold words as large as
  the block allows; an alarm starts quietly and reaches the full volume after half a minute,
  which can be switched off on the UI page.
- +015: “Stop” and “Snooze” are large filled red blocks with rounded corners (白い熊's wish,
  against the theme's unfilled pills); with the screen on its side the clock fills the height
  between them.
- +014: “Stop” and “Snooze” on the ringing screen are as wide as the screen, one under the
  other, in a large size that is a measure on the UI page.
- +013: the alarm's time is set on two wheels; an “Every day” pill leads the days; the app has
  its own sound picker — the phone's alarm sounds, ringtones and notification sounds, and a
  sound file from a directory browser — and the chosen sound's name is kept and shown.
- +012: only what the phone does not allow yet is listed under the alarms; with everything set
  the block is gone. The confirmation of the launch manager can be taken back on the UI page.
- +011: each row of what the phone must allow has its state above it, as a mark and a word:
  allowed, not allowed, or not confirmed; the launch-manager setting, which the phone does not
  let an app read, is confirmed with a switch.
- +010: “Start by itself” asks 白い熊 自由作業盤 to open the phone's launch manager at 時間, the
  way 白い熊 応用管理 does; no ordinary app may open that page itself.
- +009: “Start by itself” opens the phone's launch-management list by its action, the way
  白い熊 自由作業盤 opens it.
- +008: a long press on the cog of the tab bar opens the UI page, as a tap does.

#### Stage 2 — 世界時間 (0.0.0+001)

- A new first tab, 世界時間, with three views that share one moment: the list, the flat map and
  the globe. Dragging a band sideways moves the moment up to twelve hours either way; a pill
  brings it back to now.
- The list: one band per city, coloured through its 24 hours by where the sun stands there, with
  hour ticks of the city's own clock, the shared line, the difference to this device's time and a
  mark for yesterday or tomorrow. A tap opens the city: local time, zone, UTC offset, daylight
  saving and its next change, sunrise, sunset, length of day, coordinates and the version of the
  time zone data. A long press drags a row; the menu sorts by time, name or longitude.
- Adding: a search over 34 274 cities in English, Japanese and Czech, this device's location
  (network first, then GPS), or coordinates typed in.
- Map and globe: day and night sides, the belt of sunrise and sunset, coastlines in three
  finenesses chosen by zoom, the time zones with their borders, the device's own zone lifted,
  UTC offsets on the top edge of the map and along the globe's equator, and the Greenwich
  meridian dashed. Dragged, pinched, tapped twice to see the whole. Lines and labels keep their
  size on the screen.
- The sun: Astronomy Engine (MIT), vendored, for rise and set; a quick solar position for the
  bands and the shading, tested against it and against 国立天文台's Tokyo table.
- Data: GeoNames (CC BY 4.0), timezone-boundary-builder 2026f (ODbL, © OpenStreetMap
  contributors), Natural Earth. Credited in “About this app” and in `licenses/DATA.txt`.
- UI page: sections “World clock” and “Map and globe” with every colour and measure of the
  above as a role; a field to write in (`SkField`) joins the theme.
- Big clock and studio clock: a stay-on switch each — a lamp in the clock's corner, and a row on
  the UI page — that keeps the screen awake while that clock is the open tab .
- +002: the names and times on the bands are light blue with a true black outline (outline and
  letters were drawn in two different fonts), the line of the shared moment is red, the bands are
  taller; the globe no longer swaps land and sea when a continent lies opposite the middle of the
  view; a globe can be pulled up from a handle under the list and resized by dragging the handle.
- +003: the seconds of the big clock and of the studio clock are larger (about two thirds and
  three quarters of the time's height); a new tab, the stopwatch, written as the big clock writes
  the time, with the hundredths where the seconds are, start, stop, lap and reset, running on
  while the app is closed; the launcher icon is drawn again from the zone shapes of the map.
- +004: the bands as 白い熊 chose them — name and time in plain yellow on black plates with a thin
  frame, a sun on a line at each city's noon and a crescent at its midnight, larger outlined hour
  numbers every three hours; the seconds of the big clock and the studio clock larger again,
  nearly as tall as the time.
- +005: the bands are taller, so that the plates stand above the hour numbers; each hour number
  has a small black plate of its own instead of an outline; the studio clock's time and seconds
  fill the circle inside the marks.
- +006: a pinch on the list makes the bands taller or lower; a swipe sideways opens the tab
  beside the open one, wherever the tab itself does not use the swipe (on a band it moves the
  shared moment, on the map and the globe it moves them).
- Location permissions (coarse and fine), asked only when the device's location is chosen.

#### Stage 1 — the shell (0.0.0+000)

- The app itself: 白い熊 時間, `shiroikuma.jikan`, Kotlin and Jetpack Compose, signed with its own key.
- The launcher icon: the globe in black and yellow, the zone of Japan filled, the other zones and
  the coasts outlined.
- The black-yellow look as a theme layer of its own (`sk`): every colour, measure and font is a
  role set on the page “白い熊 時間 UI” — a folding page with a draggable chip index, the block
  about the app, App language first, Export / Import, Diagnostics and Maintenance.
- English, Japanese and Czech, all complete.
- The tab bar: paper tabs at the top, each with its coloured icon, scrolling sideways; a tap
  opens a tab, a long press drags it to a new place; tabs can be hidden on the UI page. The open
  tab and the order are remembered.
- 日時: this moment in Japanese words, in digits, as dates and as counts; a tap copies a line.
- 大時計: the time as large as the screen allows, in Unbounded Black, with seconds and date as
  wished; 24-hour digits, 12-hour digits or Japanese words.
- スタジオ時計: one smooth ring that fills as the minute passes, around the time.
- Bedside mode: a tap gives a clock the whole screen, dimmed, kept on, wandering against burn-in.
- A screensaver showing either clock.
- The Japanese text formats for time, duration and date (`jtext`), with unit tests.
