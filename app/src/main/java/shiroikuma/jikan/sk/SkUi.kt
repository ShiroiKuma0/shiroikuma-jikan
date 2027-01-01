package shiroikuma.jikan.sk

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import shiroikuma.jikan.R

/** The sections of the UI page a role, a measure or a font is set in. */
enum class SkGroup { FOUNDATION, TEXT, BUTTONS, SWITCHES, DIALOGS, MENUS, LISTS, BARS, TOASTS, TABS, WORLD, MAP, CLOCKS, WADOKEI, SKY, KOYOMI, ALARM, TOOLS, SETTIME, FILTERS, FILES, WIDGET, SECTION_ICONS }

/**
 * The role table. The two primaries and the colours that carry a meaning are written in [Sk], once,
 * and nowhere else in the app: everything the app draws reads a role.
 */
enum class SkRole(val key: String, val group: SkGroup, val default: Int, @StringRes val label: Int) {
    // Foundation
    ACCENT("accent", SkGroup.FOUNDATION, Sk.YELLOW, R.string.sk_role_accent),
    GROUND("ground", SkGroup.FOUNDATION, Sk.BLACK, R.string.sk_role_ground),
    SELECTED_GROUND("selected_ground", SkGroup.FOUNDATION, Sk.SELECTED, R.string.sk_role_selected_ground),
    SELECTED_TEXT("selected_text", SkGroup.FOUNDATION, Sk.YELLOW, R.string.sk_role_selected_text),
    WARNING("warning", SkGroup.FOUNDATION, Sk.RED, R.string.sk_role_warning),
    PROGRESS("progress", SkGroup.FOUNDATION, Sk.YELLOW, R.string.sk_role_progress),

    // Text
    TEXT_HEADING("text_heading", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_text_heading),
    TEXT_BODY("text_body", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_text_body),
    TEXT_NOTE("text_note", SkGroup.TEXT, Sk.DIM_GOLD, R.string.sk_role_text_note),
    TEXT_UNSET("text_unset", SkGroup.TEXT, Sk.RED, R.string.sk_role_text_unset),
    FIELD_FRAME("field_frame", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_field_frame),
    FIELD_TEXT("field_text", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_field_text),
    FIELD_CURSOR("field_cursor", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_field_cursor),

    // Buttons
    PILL_FRAME("pill_frame", SkGroup.BUTTONS, Sk.YELLOW, R.string.sk_role_pill_frame),
    PILL_TEXT("pill_text", SkGroup.BUTTONS, Sk.YELLOW, R.string.sk_role_pill_text),
    PILL_GROUND("pill_ground", SkGroup.BUTTONS, Sk.BLACK, R.string.sk_role_pill_ground),
    PILL_DESTRUCTIVE("pill_destructive", SkGroup.BUTTONS, Sk.RED, R.string.sk_role_pill_destructive),
    ICON_BUTTON("icon_button", SkGroup.BUTTONS, Sk.YELLOW, R.string.sk_role_icon_button),

    // Switches and selection marks
    SWITCH_ON("switch_on", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_switch_on),
    SWITCH_OFF("switch_off", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_switch_off),
    MARK_ON("mark_on", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_mark_on),
    MARK_OFF("mark_off", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_mark_off),
    CHIP_ON("chip_on", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_chip_on),
    CHIP_OFF("chip_off", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_chip_off),
    CHIP_GROUND("chip_ground", SkGroup.SWITCHES, Sk.BLACK, R.string.sk_role_chip_ground),
    SLIDER_ACTIVE("slider_active", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_slider_active),
    SLIDER_TRACK("slider_track", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_slider_track),

    // Dialogs
    DIALOG_GROUND("dialog_ground", SkGroup.DIALOGS, Sk.BLACK, R.string.sk_role_dialog_ground),
    DIALOG_FRAME("dialog_frame", SkGroup.DIALOGS, Sk.YELLOW, R.string.sk_role_dialog_frame),
    DIALOG_TITLE("dialog_title", SkGroup.DIALOGS, Sk.YELLOW, R.string.sk_role_dialog_title),
    DIALOG_TEXT("dialog_text", SkGroup.DIALOGS, Sk.YELLOW, R.string.sk_role_dialog_text),
    SHARE_GRIP("share_grip", SkGroup.DIALOGS, Sk.YELLOW, R.string.sk_role_share_grip),
    SHARE_LINE("share_line", SkGroup.DIALOGS, Sk.DARK_ACCENT, R.string.sk_role_share_line),
    SHARE_TILE("share_tile", SkGroup.DIALOGS, Sk.DARK_ACCENT, R.string.sk_role_share_tile),
    SHARE_CAUTION("share_caution", SkGroup.DIALOGS, Sk.ORANGE, R.string.sk_role_share_caution),
    COUNT_TEXT("count_text", SkGroup.DIALOGS, Sk.DIM_GOLD, R.string.sk_role_count_text),
    COUNT_GROUND("count_ground", SkGroup.DIALOGS, Sk.BLACK, R.string.sk_role_count_ground),

    // Menus
    MENU_GROUND("menu_ground", SkGroup.MENUS, Sk.BLACK, R.string.sk_role_menu_ground),
    MENU_FRAME("menu_frame", SkGroup.MENUS, Sk.YELLOW, R.string.sk_role_menu_frame),
    MENU_LABEL("menu_label", SkGroup.MENUS, Sk.YELLOW, R.string.sk_role_menu_label),
    MENU_DIVIDER("menu_divider", SkGroup.MENUS, Sk.DARK_ACCENT, R.string.sk_role_menu_divider),
    ICON_VIEW("icon_view", SkGroup.MENUS, Sk.YELLOW, R.string.sk_role_icon_view),
    ICON_CALL("icon_call", SkGroup.MENUS, Sk.GREEN, R.string.sk_role_icon_call),
    ICON_MESSAGE("icon_message", SkGroup.MENUS, Sk.HEAVY_BLUE, R.string.sk_role_icon_message),
    ICON_CONTACT("icon_contact", SkGroup.MENUS, Sk.LIGHT_BLUE, R.string.sk_role_icon_contact),
    ICON_SHARE("icon_share", SkGroup.MENUS, Sk.ORANGE, R.string.sk_role_icon_share),
    ICON_BLOCK("icon_block", SkGroup.MENUS, Sk.ROSE, R.string.sk_role_icon_block),
    ICON_DELETE("icon_delete", SkGroup.MENUS, Sk.RED, R.string.sk_role_icon_delete),

    // Lists, cards and the page's own lines
    CARD_GROUND("card_ground", SkGroup.LISTS, Sk.BLACK, R.string.sk_role_card_ground),
    CARD_FRAME("card_frame", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_card_frame),
    LIST_PRIMARY("list_primary", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_list_primary),
    LIST_SECONDARY("list_secondary", SkGroup.LISTS, Sk.DIM_GOLD, R.string.sk_role_list_secondary),
    LIST_DIVIDER("list_divider", SkGroup.LISTS, Sk.DARK_ACCENT, R.string.sk_role_list_divider),
    ROW_RULE("row_rule", SkGroup.LISTS, Sk.DIM_GOLD, R.string.sk_role_row_rule),
    CHIP_FRAME("chip_frame", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_chip_frame),
    CHIP_TEXT("chip_text", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_chip_text),

    // Bars: the system's two, and the title bar of a page
    BAR_STATUS("bar_status", SkGroup.BARS, Sk.BLACK, R.string.sk_role_bar_status),
    BAR_NAVIGATION("bar_navigation", SkGroup.BARS, Sk.BLACK, R.string.sk_role_bar_navigation),
    BAR_TOP_GROUND("bar_top_ground", SkGroup.BARS, Sk.BLACK, R.string.sk_role_bar_top_ground),
    BAR_TOP_TITLE("bar_top_title", SkGroup.BARS, Sk.YELLOW, R.string.sk_role_bar_top_title),

    // Toasts
    TOAST_GROUND("toast_ground", SkGroup.TOASTS, Sk.BLACK, R.string.sk_role_toast_ground),
    TOAST_FRAME("toast_frame", SkGroup.TOASTS, Sk.YELLOW, R.string.sk_role_toast_frame),
    TOAST_TEXT("toast_text", SkGroup.TOASTS, Sk.YELLOW, R.string.sk_role_toast_text),

    // ---- The app's own surfaces. A new surface gets its group in SkGroup, its roles here and its
    // ---- section on the UI page in the same change.

    // Tabs
    TAB_GROUND("tab_ground", SkGroup.TABS, Sk.BLACK, R.string.sk_role_tab_ground),
    TAB_INK("tab_ink", SkGroup.TABS, Sk.YELLOW, R.string.sk_role_tab_ink),
    TAB_INK_BEHIND("tab_ink_behind", SkGroup.TABS, Sk.SWITCH_OFF, R.string.sk_role_tab_ink_behind),
    TAB_FRONT_GROUND("tab_front_ground", SkGroup.TABS, Sk.BLACK, R.string.sk_role_tab_front_ground),
    TAB_ICON_WORLD("tab_icon_world", SkGroup.TABS, Sk.HEAVY_BLUE, R.string.sk_role_tab_icon_world),
    TAB_ICON_NICHIJI("tab_icon_nichiji", SkGroup.TABS, Sk.LIGHT_BLUE, R.string.sk_role_tab_icon_nichiji),
    TAB_ICON_BIG("tab_icon_big", SkGroup.TABS, Sk.YELLOW, R.string.sk_role_tab_icon_big),
    TAB_ICON_STUDIO("tab_icon_studio", SkGroup.TABS, Sk.ORANGE, R.string.sk_role_tab_icon_studio),
    TAB_ICON_ALARM("tab_icon_alarm", SkGroup.TABS, Sk.ROSE, R.string.sk_role_tab_icon_alarm),
    TAB_ICON_WADOKEI("tab_icon_wadokei", SkGroup.TABS, Sk.YELLOW, R.string.sk_role_tab_icon_wadokei),
    TAB_ICON_SUNMOON("tab_icon_sunmoon", SkGroup.TABS, Sk.LIGHT_BLUE, R.string.sk_role_tab_icon_sunmoon),
    TAB_ICON_KOYOMI("tab_icon_koyomi", SkGroup.TABS, Sk.ORANGE, R.string.sk_role_tab_icon_koyomi),
    TAB_ICON_TOOLS("tab_icon_tools", SkGroup.TABS, Sk.GREEN, R.string.sk_role_tab_icon_tools),
    TAB_ICON_STOPWATCH("tab_icon_stopwatch", SkGroup.TABS, Sk.GREEN, R.string.sk_role_tab_icon_stopwatch),
    TAB_ICON_SUMO("tab_icon_sumo", SkGroup.TABS, Sk.GREEN, R.string.sk_role_tab_icon_sumo),
    TAB_ICON_WORK("tab_icon_work", SkGroup.TABS, Sk.LIGHT_BLUE, R.string.sk_role_tab_icon_work),
    TAB_ICON_SVATKY("tab_icon_svatky", SkGroup.TABS, Sk.ROSE, R.string.sk_role_tab_icon_svatky),
    TAB_ICON_SETTIME("tab_icon_settime", SkGroup.TABS, Sk.GREEN, R.string.sk_role_tab_icon_settime),

    // Set time: the phone's own clock, the internet clock, and the three things that are set
    SETTIME_CLOCK("settime_clock", SkGroup.SETTIME, Sk.YELLOW, R.string.sk_role_settime_clock),
    SETTIME_SECONDS("settime_seconds", SkGroup.SETTIME, Sk.DARK_ACCENT, R.string.sk_role_settime_seconds),
    SETTIME_CLOCK_FRAME("settime_clock_frame", SkGroup.SETTIME, Sk.YELLOW, R.string.sk_role_settime_clock_frame),
    SETTIME_ZONE("settime_zone", SkGroup.SETTIME, Sk.HEAVY_BLUE, R.string.sk_role_settime_zone),
    SETTIME_DATE("settime_date", SkGroup.SETTIME, Sk.ORANGE, R.string.sk_role_settime_date),
    SETTIME_TIME("settime_time", SkGroup.SETTIME, Sk.GREEN, R.string.sk_role_settime_time),
    SETTIME_NET("settime_net", SkGroup.SETTIME, Sk.LIGHT_BLUE, R.string.sk_role_settime_net),
    SETTIME_SYNC("settime_sync", SkGroup.SETTIME, Sk.GREEN, R.string.sk_role_settime_sync),
    SETTIME_EXACT("settime_exact", SkGroup.SETTIME, Sk.GREEN, R.string.sk_role_settime_exact),
    SETTIME_OFF("settime_off", SkGroup.SETTIME, Sk.ORANGE, R.string.sk_role_settime_off),
    SETTIME_FAR("settime_far", SkGroup.SETTIME, Sk.RED, R.string.sk_role_settime_far),
    SETTIME_VALUE("settime_value", SkGroup.SETTIME, Sk.YELLOW, R.string.sk_role_settime_value),
    SETTIME_BESIDE("settime_beside", SkGroup.SETTIME, Sk.SWITCH_OFF, R.string.sk_role_settime_beside),
    SETTIME_CHANGED("settime_changed", SkGroup.SETTIME, Sk.WHITE, R.string.sk_role_settime_changed),

    // Filters: the search field over a list
    FILTER_ICON("filter_icon", SkGroup.FILTERS, Sk.YELLOW, R.string.sk_role_filter_icon),
    FILTER_FOUND("filter_found", SkGroup.FILTERS, Sk.YELLOW, R.string.sk_role_filter_found),
    FILTER_TOTAL("filter_total", SkGroup.FILTERS, Sk.DIM_GOLD, R.string.sk_role_filter_total),
    FILTER_CLEAR("filter_clear", SkGroup.FILTERS, Sk.YELLOW, R.string.sk_role_filter_clear),
    FILTER_ON("filter_on", SkGroup.FILTERS, Sk.YELLOW, R.string.sk_role_filter_on),
    FILTER_OFF("filter_off", SkGroup.FILTERS, Sk.DARK_ACCENT, R.string.sk_role_filter_off),
    FILTER_GLOW("filter_glow", SkGroup.FILTERS, Sk.YELLOW, R.string.sk_role_filter_glow),
    FILTER_BADGE("filter_badge", SkGroup.FILTERS, Sk.YELLOW, R.string.sk_role_filter_badge),
    FILTER_COUNT("filter_count", SkGroup.FILTERS, Sk.YELLOW, R.string.sk_role_filter_count),

    // The file dialog, its search and what the search found
    FILE_SURROUND("file_surround", SkGroup.FILES, Sk.SURROUND, R.string.sk_role_file_surround),
    FILE_SAVE("file_save", SkGroup.FILES, Sk.ORANGE, R.string.sk_role_file_save),
    FILE_OPEN("file_open", SkGroup.FILES, Sk.LIGHT_BLUE, R.string.sk_role_file_open),
    FILE_DIRECTORY("file_directory", SkGroup.FILES, Sk.HEAVY_BLUE, R.string.sk_role_file_directory),
    FILE_NAME("file_name", SkGroup.FILES, Sk.LIGHT_BLUE, R.string.sk_role_file_name),
    FILE_BOX_FRAME("file_box_frame", SkGroup.FILES, Sk.DARK_ACCENT, R.string.sk_role_file_box_frame),
    FILE_MARK("file_mark", SkGroup.FILES, Sk.YELLOW, R.string.sk_role_file_mark),
    FILE_BACK("file_back", SkGroup.FILES, Sk.SWITCH_OFF, R.string.sk_role_file_back),
    FILE_TOOL("file_tool", SkGroup.FILES, Sk.YELLOW, R.string.sk_role_file_tool),
    FILE_ROW_LINE("file_row_line", SkGroup.FILES, Sk.ROW_LINE, R.string.sk_role_file_row_line),
    FILE_GRIP("file_grip", SkGroup.FILES, Sk.YELLOW, R.string.sk_role_file_grip),
    SEARCH_NAME("search_name", SkGroup.FILES, Sk.ROSE, R.string.sk_role_search_name),
    SEARCH_TAGS("search_tags", SkGroup.FILES, Sk.LIGHT_BLUE, R.string.sk_role_search_tags),
    SEARCH_REGEX("search_regex", SkGroup.FILES, Sk.ORANGE, R.string.sk_role_search_regex),
    SEARCH_HOW("search_how", SkGroup.FILES, Sk.HEAVY_BLUE, R.string.sk_role_search_how),
    FOUND_KINDS("found_kinds", SkGroup.FILES, Sk.HEAVY_BLUE, R.string.sk_role_found_kinds),
    FOUND_CODES("found_codes", SkGroup.FILES, Sk.YELLOW, R.string.sk_role_found_codes),
    FOUND_YEARS("found_years", SkGroup.FILES, Sk.ORANGE, R.string.sk_role_found_years),
    FOUND_DIRECTORIES("found_directories", SkGroup.FILES, Sk.WHITE, R.string.sk_role_found_directories),
    FOUND_PICTURES("found_pictures", SkGroup.FILES, Sk.LIGHT_BLUE, R.string.sk_role_found_pictures),
    FOUND_VIDEOS("found_videos", SkGroup.FILES, Sk.ROSE, R.string.sk_role_found_videos),
    FOUND_AUDIO("found_audio", SkGroup.FILES, Sk.ORANGE, R.string.sk_role_found_audio),
    FOUND_DOCUMENTS("found_documents", SkGroup.FILES, Sk.YELLOW, R.string.sk_role_found_documents),
    FOUND_ARCHIVES("found_archives", SkGroup.FILES, Sk.SWITCH_OFF, R.string.sk_role_found_archives),
    FOUND_APPS("found_apps", SkGroup.FILES, Sk.RED, R.string.sk_role_found_apps),
    FOUND_OTHER("found_other", SkGroup.FILES, Sk.GREY, R.string.sk_role_found_other),

    // World clock: the daylight bands, from night to high sun, and what is written on them
    BAND_NIGHT("band_night", SkGroup.WORLD, Sk.BLACK, R.string.sk_role_band_night),
    BAND_DEEP("band_deep", SkGroup.WORLD, Sk.SKY_DEEP, R.string.sk_role_band_deep),
    BAND_TWILIGHT("band_twilight", SkGroup.WORLD, Sk.SKY_TWILIGHT, R.string.sk_role_band_twilight),
    BAND_DUSK("band_dusk", SkGroup.WORLD, Sk.SKY_DUSK, R.string.sk_role_band_dusk),
    BAND_HORIZON("band_horizon", SkGroup.WORLD, Sk.ORANGE, R.string.sk_role_band_horizon),
    BAND_LOW("band_low", SkGroup.WORLD, Sk.SKY_GOLD, R.string.sk_role_band_low),
    BAND_HIGH("band_high", SkGroup.WORLD, Sk.YELLOW, R.string.sk_role_band_high),
    BAND_TEXT("band_text", SkGroup.WORLD, Sk.YELLOW, R.string.sk_role_band_text),
    BAND_OUTLINE("band_outline", SkGroup.WORLD, Sk.BLACK, R.string.sk_role_band_outline),
    BAND_PLATE("band_plate", SkGroup.WORLD, Sk.BLACK, R.string.sk_role_band_plate),
    BAND_PLATE_FRAME("band_plate_frame", SkGroup.WORLD, Sk.YELLOW, R.string.sk_role_band_plate_frame),
    BAND_MARK("band_mark", SkGroup.WORLD, Sk.YELLOW, R.string.sk_role_band_mark),
    NOW_LINE("now_line", SkGroup.WORLD, Sk.RED, R.string.sk_role_now_line),
    WORLD_HANDLE("world_handle", SkGroup.WORLD, Sk.YELLOW, R.string.sk_role_world_handle),
    DAY_YESTERDAY("day_yesterday", SkGroup.WORLD, Sk.RED, R.string.sk_role_day_yesterday),
    DAY_TOMORROW("day_tomorrow", SkGroup.WORLD, Sk.GREEN, R.string.sk_role_day_tomorrow),

    // Map and globe
    MAP_SEA_DAY("map_sea_day", SkGroup.MAP, Sk.HEAVY_BLUE, R.string.sk_role_map_sea_day),
    MAP_SEA_NIGHT("map_sea_night", SkGroup.MAP, Sk.SEA_NIGHT, R.string.sk_role_map_sea_night),
    MAP_LAND_DAY("map_land_day", SkGroup.MAP, Sk.YELLOW, R.string.sk_role_map_land_day),
    MAP_LAND_NIGHT("map_land_night", SkGroup.MAP, Sk.BLACK, R.string.sk_role_map_land_night),
    MAP_COAST_DAY("map_coast_day", SkGroup.MAP, Sk.BLACK, R.string.sk_role_map_coast_day),
    MAP_COAST_NIGHT("map_coast_night", SkGroup.MAP, Sk.YELLOW, R.string.sk_role_map_coast_night),
    MAP_ZONE_BORDER("map_zone_border", SkGroup.MAP, Sk.LIGHT_BLUE, R.string.sk_role_map_zone_border),
    MAP_OWN_SEA_DAY("map_own_sea_day", SkGroup.MAP, Sk.LIGHT_BLUE, R.string.sk_role_map_own_sea_day),
    MAP_OWN_SEA_NIGHT("map_own_sea_night", SkGroup.MAP, Sk.OWN_SEA_NIGHT, R.string.sk_role_map_own_sea_night),
    MAP_OWN_LAND_NIGHT("map_own_land_night", SkGroup.MAP, Sk.OWN_LAND_NIGHT, R.string.sk_role_map_own_land_night),
    MAP_RIM("map_rim", SkGroup.MAP, Sk.LIGHT_BLUE, R.string.sk_role_map_rim),
    MAP_MERIDIAN("map_meridian", SkGroup.MAP, Sk.YELLOW, R.string.sk_role_map_meridian),
    MAP_LABEL("map_label", SkGroup.MAP, Sk.YELLOW, R.string.sk_role_map_label),
    MAP_LABEL_OUTLINE("map_label_outline", SkGroup.MAP, Sk.BLACK, R.string.sk_role_map_label_outline),
    MAP_CITY("map_city", SkGroup.MAP, Sk.YELLOW, R.string.sk_role_map_city),

    // Clocks: the big clock, the studio clock, bedside mode and the screensaver
    CLOCK_GROUND("clock_ground", SkGroup.CLOCKS, Sk.BLACK, R.string.sk_role_clock_ground),
    CLOCK_DIGITS("clock_digits", SkGroup.CLOCKS, Sk.YELLOW, R.string.sk_role_clock_digits),
    CLOCK_SECONDS("clock_seconds", SkGroup.CLOCKS, Sk.YELLOW, R.string.sk_role_clock_seconds),
    CLOCK_DATE("clock_date", SkGroup.CLOCKS, Sk.DIM_GOLD, R.string.sk_role_clock_date),
    CLOCK_AWAKE_ON("clock_awake_on", SkGroup.CLOCKS, Sk.YELLOW, R.string.sk_role_clock_awake_on),
    CLOCK_AWAKE_OFF("clock_awake_off", SkGroup.CLOCKS, Sk.SWITCH_OFF, R.string.sk_role_clock_awake_off),

    // 和時計: the dial's two halves, its lines, what is written on it and under it, and its hand
    WADOKEI_DAY("wadokei_day", SkGroup.WADOKEI, Sk.YELLOW, R.string.sk_role_wadokei_day),
    WADOKEI_NIGHT("wadokei_night", SkGroup.WADOKEI, Sk.BLACK, R.string.sk_role_wadokei_night),
    WADOKEI_LINE("wadokei_line", SkGroup.WADOKEI, Sk.YELLOW, R.string.sk_role_wadokei_line),
    WADOKEI_NOW("wadokei_now", SkGroup.WADOKEI, Sk.DIM_GOLD, R.string.sk_role_wadokei_now),
    WADOKEI_HAND("wadokei_hand", SkGroup.WADOKEI, Sk.RED, R.string.sk_role_wadokei_hand),
    WADOKEI_TEXT("wadokei_text", SkGroup.WADOKEI, Sk.YELLOW, R.string.sk_role_wadokei_text),
    WADOKEI_SUB("wadokei_sub", SkGroup.WADOKEI, Sk.DIM_GOLD, R.string.sk_role_wadokei_sub),

    // Sun and moon: the drawn moon
    MOON_LIT("moon_lit", SkGroup.SKY, Sk.YELLOW, R.string.sk_role_moon_lit),
    MOON_DARK("moon_dark", SkGroup.SKY, Sk.SELECTED, R.string.sk_role_moon_dark),
    MOON_RIM("moon_rim", SkGroup.SKY, Sk.YELLOW, R.string.sk_role_moon_rim),

    // 道具: what a tool works out, and the countdowns
    TOOLS_RESULT("tools_result", SkGroup.TOOLS, Sk.YELLOW, R.string.sk_role_tools_result),
    TOOLS_COUNTDOWN("tools_countdown", SkGroup.TOOLS, Sk.YELLOW, R.string.sk_role_tools_countdown),
    TOOLS_PAST("tools_past", SkGroup.TOOLS, Sk.SWITCH_OFF, R.string.sk_role_tools_past),
    WIDGET_GROUND("widget_ground", SkGroup.WIDGET, Sk.BLACK, R.string.sk_role_widget_ground),
    WIDGET_FRAME("widget_frame", SkGroup.WIDGET, Sk.YELLOW, R.string.sk_role_widget_frame),
    WIDGET_DATE("widget_date", SkGroup.WIDGET, Sk.YELLOW, R.string.sk_role_widget_date),
    WIDGET_MAIN("widget_main", SkGroup.WIDGET, Sk.YELLOW, R.string.sk_role_widget_main),
    WIDGET_SUB("widget_sub", SkGroup.WIDGET, Sk.DIM_GOLD, R.string.sk_role_widget_sub),
    WIDGET_HOLIDAY("widget_holiday", SkGroup.WIDGET, Sk.RED, R.string.sk_role_widget_holiday),

    // 暦: the month's squares and what is written in them
    KOYOMI_TITLE("koyomi_title", SkGroup.KOYOMI, Sk.YELLOW, R.string.sk_role_koyomi_title),
    KOYOMI_GROUND("koyomi_ground", SkGroup.KOYOMI, Sk.BLACK, R.string.sk_role_koyomi_ground),
    KOYOMI_CHOSEN("koyomi_chosen", SkGroup.KOYOMI, Sk.SELECTED, R.string.sk_role_koyomi_chosen),
    KOYOMI_LINE("koyomi_line", SkGroup.KOYOMI, Sk.SWITCH_OFF, R.string.sk_role_koyomi_line),
    KOYOMI_TODAY("koyomi_today", SkGroup.KOYOMI, Sk.YELLOW, R.string.sk_role_koyomi_today),
    KOYOMI_DAY("koyomi_day", SkGroup.KOYOMI, Sk.YELLOW, R.string.sk_role_koyomi_day),
    KOYOMI_SATURDAY("koyomi_saturday", SkGroup.KOYOMI, Sk.LIGHT_BLUE, R.string.sk_role_koyomi_saturday),
    KOYOMI_SUNDAY("koyomi_sunday", SkGroup.KOYOMI, Sk.RED, R.string.sk_role_koyomi_sunday),
    KOYOMI_OTHER("koyomi_other", SkGroup.KOYOMI, Sk.SWITCH_OFF, R.string.sk_role_koyomi_other),
    KOYOMI_SMALL("koyomi_small", SkGroup.KOYOMI, Sk.DIM_GOLD, R.string.sk_role_koyomi_small),
    KOYOMI_READING("koyomi_reading", SkGroup.KOYOMI, Sk.DIM_GOLD, R.string.sk_role_koyomi_reading),
    KOYOMI_SEKKI("koyomi_sekki", SkGroup.KOYOMI, Sk.ORANGE, R.string.sk_role_koyomi_sekki),
    KOYOMI_SUMO("koyomi_sumo", SkGroup.KOYOMI, Sk.GREEN, R.string.sk_role_koyomi_sumo),
    KOYOMI_CZ_HOLIDAY("koyomi_cz_holiday", SkGroup.KOYOMI, Sk.ROSE, R.string.sk_role_koyomi_cz_holiday),
    KOYOMI_CZ_SIGNIFICANT("koyomi_cz_significant", SkGroup.KOYOMI, Sk.GREEN, R.string.sk_role_koyomi_cz_significant),
    KOYOMI_CZ_SHOPS("koyomi_cz_shops", SkGroup.KOYOMI, Sk.LIGHT_RED, R.string.sk_role_koyomi_cz_shops),
    KOYOMI_CZ_SHOPS_NOON("koyomi_cz_shops_noon", SkGroup.KOYOMI, Sk.ORANGE, R.string.sk_role_koyomi_cz_shops_noon),

    // The alarm: its list, the days of its dialog, and the screen of a ringing alarm
    ALARM_NEXT("alarm_next", SkGroup.ALARM, Sk.YELLOW, R.string.sk_role_alarm_next),
    ALARM_TIME("alarm_time", SkGroup.ALARM, Sk.YELLOW, R.string.sk_role_alarm_time),
    ALARM_TIME_OFF("alarm_time_off", SkGroup.ALARM, Sk.SWITCH_OFF, R.string.sk_role_alarm_time_off),
    ALARM_DAY_ON("alarm_day_on", SkGroup.ALARM, Sk.YELLOW, R.string.sk_role_alarm_day_on),
    ALARM_DAY_OFF("alarm_day_off", SkGroup.ALARM, Sk.SWITCH_OFF, R.string.sk_role_alarm_day_off),
    ALARM_STATE_OK("alarm_state_ok", SkGroup.ALARM, Sk.GREEN, R.string.sk_role_alarm_state_ok),
    ALARM_STATE_NEEDED("alarm_state_needed", SkGroup.ALARM, Sk.RED, R.string.sk_role_alarm_state_needed),
    ALARM_STATE_UNKNOWN("alarm_state_unknown", SkGroup.ALARM, Sk.ORANGE, R.string.sk_role_alarm_state_unknown),
    ALARM_GROUND("alarm_ground", SkGroup.ALARM, Sk.BLACK, R.string.sk_role_alarm_ground),
    ALARM_BUTTON_GROUND("alarm_button_ground", SkGroup.ALARM, Sk.BLACK, R.string.sk_role_alarm_button_ground),
    ALARM_BUTTON_TEXT("alarm_button_text", SkGroup.ALARM, Sk.YELLOW, R.string.sk_role_alarm_button_text),
    ALARM_BUTTON_FRAME("alarm_button_frame", SkGroup.ALARM, Sk.YELLOW, R.string.sk_role_alarm_button_frame),
    ALARM_LABEL("alarm_label", SkGroup.ALARM, Sk.YELLOW, R.string.sk_role_alarm_label),
    STUDIO_RING("studio_ring", SkGroup.CLOCKS, Sk.YELLOW, R.string.sk_role_studio_ring),
    STUDIO_TRACK("studio_track", SkGroup.CLOCKS, Sk.SELECTED, R.string.sk_role_studio_track),
    STUDIO_MARKS("studio_marks", SkGroup.CLOCKS, Sk.DIM_GOLD, R.string.sk_role_studio_marks),

    // Section icons: what kind of thing a section of the page is
    SEC_BASE("sec_base", SkGroup.SECTION_ICONS, Sk.YELLOW, R.string.sk_role_sec_base),
    SEC_CONTROLS("sec_controls", SkGroup.SECTION_ICONS, Sk.GREEN, R.string.sk_role_sec_controls),
    SEC_WORDS("sec_words", SkGroup.SECTION_ICONS, Sk.LIGHT_BLUE, R.string.sk_role_sec_words),
    SEC_FRAME("sec_frame", SkGroup.SECTION_ICONS, Sk.HEAVY_BLUE, R.string.sk_role_sec_frame),
    SEC_REACH("sec_reach", SkGroup.SECTION_ICONS, Sk.ORANGE, R.string.sk_role_sec_reach),
    SEC_WARN("sec_warn", SkGroup.SECTION_ICONS, Sk.RED, R.string.sk_role_sec_warn),
    SEC_FLASH("sec_flash", SkGroup.SECTION_ICONS, Sk.ROSE, R.string.sk_role_sec_flash),
}

/** How a measure is counted and shown. */
enum class SkUnit { DP_HUNDREDTHS, DP, SP, PERCENT, WEIGHT }

/** Every measure the page sets with a slider. Frame widths go down to 0. */
enum class SkSize(val key: String, val group: SkGroup, val default: Int, val min: Int, val max: Int, val step: Int, val unit: SkUnit, @StringRes val label: Int) {
    TEXT_SCALE("text_scale", SkGroup.TEXT, 100, 70, 160, 5, SkUnit.PERCENT, R.string.sk_size_text_scale),
    TEXT_WEIGHT("text_weight", SkGroup.TEXT, 400, 100, 900, 100, SkUnit.WEIGHT, R.string.sk_size_text_weight),
    HEADING_SIZE("heading_size", SkGroup.TEXT, 20, 12, 36, 1, SkUnit.SP, R.string.sk_size_heading_size),
    HEADING_WEIGHT("heading_weight", SkGroup.TEXT, 700, 100, 900, 100, SkUnit.WEIGHT, R.string.sk_size_heading_weight),
    LABEL_SIZE("label_size", SkGroup.TEXT, 16, 10, 28, 1, SkUnit.SP, R.string.sk_size_label_size),
    NOTE_SIZE("note_size", SkGroup.TEXT, 13, 8, 24, 1, SkUnit.SP, R.string.sk_size_note_size),

    PILL_MAIN("pill_main", SkGroup.BUTTONS, 300, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_pill_main),
    PILL_REGULAR("pill_regular", SkGroup.BUTTONS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_pill_regular),
    PILL_ROUNDNESS("pill_roundness", SkGroup.BUTTONS, 100, 0, 100, 5, SkUnit.PERCENT, R.string.sk_size_pill_roundness),

    SWITCH_OUTLINE("switch_outline", SkGroup.SWITCHES, 200, 0, 600, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_switch_outline),

    DIALOG_FRAME("dialog_frame_width", SkGroup.DIALOGS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_dialog_frame),
    DIALOG_RADIUS("dialog_radius", SkGroup.DIALOGS, 20, 0, 40, 1, SkUnit.DP, R.string.sk_size_dialog_radius),

    MENU_FRAME("menu_frame_width", SkGroup.MENUS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_menu_frame),

    CARD_FRAME("card_frame_width", SkGroup.LISTS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_card_frame),
    CARD_RADIUS("card_radius", SkGroup.LISTS, 20, 0, 40, 1, SkUnit.DP, R.string.sk_size_card_radius),
    DIVIDER("divider_width", SkGroup.LISTS, 100, 0, 400, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_divider),
    INDENT("indent", SkGroup.LISTS, 28, 8, 56, 2, SkUnit.DP, R.string.sk_size_indent),
    ROW_PADDING("row_padding", SkGroup.LISTS, 2, 0, 16, 1, SkUnit.DP, R.string.sk_size_row_padding),
    GROUP_SPACING("group_spacing", SkGroup.LISTS, 14, 0, 40, 1, SkUnit.DP, R.string.sk_size_group_spacing),

    TOAST_FRAME("toast_frame_width", SkGroup.TOASTS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_toast_frame),

    TAB_FRAME("tab_frame_width", SkGroup.TABS, 200, 0, 600, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_tab_frame),
    TAB_LABEL("tab_label_size", SkGroup.TABS, 15, 10, 28, 1, SkUnit.SP, R.string.sk_size_tab_label),
    TAB_SHARE("tab_share", SkGroup.TABS, 20, 5, 60, 5, SkUnit.PERCENT, R.string.sk_size_tab_share),

    BAND_HEIGHT("band_height", SkGroup.WORLD, 96, 40, 160, 2, SkUnit.DP, R.string.sk_size_band_height),

    MAP_COAST("map_coast_width", SkGroup.MAP, 125, 0, 500, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_map_coast),
    MAP_ZONE("map_zone_width", SkGroup.MAP, 100, 0, 500, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_map_zone),
    MAP_LABEL("map_label_size", SkGroup.MAP, 13, 8, 24, 1, SkUnit.SP, R.string.sk_size_map_label),

    STUDIO_RING("studio_ring_width", SkGroup.CLOCKS, 5, 1, 12, 1, SkUnit.PERCENT, R.string.sk_size_studio_ring),
    BEDSIDE_LIGHT("bedside_light", SkGroup.CLOCKS, 35, 5, 100, 5, SkUnit.PERCENT, R.string.sk_size_bedside_light),

    FILTER_ON_FRAME("filter_on_frame", SkGroup.FILTERS, 300, 50, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_filter_on_frame),
    FILTER_OFF_FRAME("filter_off_frame", SkGroup.FILTERS, 125, 50, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_filter_off_frame),
    FILTER_GLOW("filter_glow", SkGroup.FILTERS, 100, 0, 200, 10, SkUnit.PERCENT, R.string.sk_size_filter_glow),
    FILTER_BAR("filter_bar", SkGroup.FILTERS, 6, 2, 24, 1, SkUnit.DP, R.string.sk_size_filter_bar),
    FILTER_BAR_CHOSEN("filter_bar_chosen", SkGroup.FILTERS, 10, 2, 24, 1, SkUnit.DP, R.string.sk_size_filter_bar_chosen),
    FILTER_DIM("filter_dim", SkGroup.FILTERS, 38, 10, 100, 2, SkUnit.PERCENT, R.string.sk_size_filter_dim),
    FILTER_BADGE("filter_badge", SkGroup.FILTERS, 18, 12, 32, 1, SkUnit.DP, R.string.sk_size_filter_badge),
    FILTER_CHIP("filter_chip", SkGroup.FILTERS, 34, 24, 56, 1, SkUnit.DP, R.string.sk_size_filter_chip),
}

/** The settable fonts. A value is an id of [SkFonts]. */
enum class SkFont(val key: String, @StringRes val label: Int, val default: String = SkFonts.SYSTEM) {
    TEXT("text", R.string.sk_font_text),
    HEADING("heading", R.string.sk_font_heading),
    CLOCK("clock", R.string.sk_font_clock, SkFonts.UNBOUNDED),
}

/** The values written once: the two primaries, and the colours that carry a meaning. */
object Sk {
    const val YELLOW = 0xFFFFFF00.toInt()
    const val BLACK = 0xFF000000.toInt()
    const val DIM_GOLD = 0xFFC8C800.toInt()
    const val DARK_ACCENT = 0xFFB3B300.toInt()
    const val SWITCH_OFF = 0xFF8C8C00.toInt()
    const val SELECTED = 0xFF333300.toInt()
    const val RED = 0xFFFF0000.toInt()
    const val LIGHT_RED = 0xFFFF7070.toInt()
    const val GREEN = 0xFF00A550.toInt()
    const val LIGHT_BLUE = 0xFF00B0FF.toInt()
    const val HEAVY_BLUE = 0xFF0066FF.toInt()
    const val ORANGE = 0xFFFF8000.toInt()
    const val ROSE = 0xFFFF3D7F.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val ROW_LINE = 0xFF4D4D00.toInt()
    const val SURROUND = 0xB3000000.toInt()
    const val GREY = 0xFF9E9E9E.toInt()

    // The sky of a daylight band below the horizon and just above it, and the map at night.
    const val SKY_DEEP = 0xFF001650.toInt()
    const val SKY_TWILIGHT = 0xFF003CAA.toInt()
    const val SKY_DUSK = 0xFF963C14.toInt()
    const val SKY_GOLD = 0xFFFFC400.toInt()
    const val SEA_NIGHT = 0xFF001638.toInt()
    const val OWN_SEA_NIGHT = 0xFF0046A5.toInt()
    const val OWN_LAND_NIGHT = 0xFF464600.toInt()
}

/**
 * The store behind the UI page: every role, measure and font, the page's own arrangement and the
 * app's language, in one preferences file ("shiroikuma_ui"), mirrored into Compose state so that
 * a change is drawn at once.
 */
object SkUi {
    const val PREFS = "shiroikuma_ui"

    /** The app's own state — the open tab, each tab's view, clocks — lives in a file of its own. */
    const val APP_PREFS = "shiroikuma_jikan"

    private const val RECENT = "recent_colors"
    private const val ORDER = "section_order"
    private const val OPEN = "sections_open"
    const val LANGUAGE = "app_language"
    private const val EXPORT_DIR = "export_dir"
    private const val DIAG_KEEP_DAYS = "diag_keep_days"
    private const val FILTERS = "filter_layout"
    private const val FILES_REFUSED = "files_refused"
    private const val RECENT_MAX = 12

    // The share dialog: the order of its pills, the hidden apps, the direct targets and what was changed on a pill.
    const val SHARE_ORDER = "share_order"
    const val SHARE_HIDDEN = "share_hidden"
    const val SHARE_LINKS = "share_links"
    const val SHARE_EDITS = "share_edits"
    private val TEXTS = setOf(SHARE_ORDER, SHARE_HIDDEN, SHARE_LINKS, SHARE_EDITS)

    /** The longest the diagnostics are kept for when a limit is set; 0 keeps everything. */
    const val DIAG_KEEP_MAX = 90

    private var prefs: SharedPreferences? = null
    private val colors = mutableStateMapOf<SkRole, Int>()
    private val sizes = mutableStateMapOf<SkSize, Int>()
    private val fonts = mutableStateMapOf<SkFont, String>()

    /** Bumped by every change: what a theme built from the roles is remembered against. */
    var revision by mutableIntStateOf(0)
        private set

    /** Bumped when a font file is imported or removed. */
    var fontRevision by mutableIntStateOf(0)
        private set

    var recentColors by mutableStateOf<List<Int>>(emptyList())
        private set
    var sectionOrder by mutableStateOf<List<String>>(emptyList())
        private set
    var openSections by mutableStateOf<Set<String>>(emptySet())
        private set

    /** The backup directory, as the tree address the system's directory picker gave; empty while none is set. */
    var exportDir by mutableStateOf("")
        private set

    /** For how many days recorded diagnostics are kept; 0 keeps everything. */
    var diagKeepDays by mutableIntStateOf(0)
        private set

    /** Per screen with filters: their order, the pinned ones, and how the fold-under stands ([FilterLayout]). */
    var filterLayout by mutableStateOf("")
        private set

    fun storeFilterLayout(encoded: String) {
        filterLayout = encoded
        prefs?.edit()?.putString(FILTERS, encoded)?.apply()
    }

    fun resetFilterLayout() {
        filterLayout = ""
        prefs?.edit()?.remove(FILTERS)?.apply()
    }

    /** Whether the access to all files was refused: Android's picker then comes without a question. A thing of this install, never in a backup. */
    var filesRefused by mutableStateOf(false)
        private set

    fun storeFilesRefused(refused: Boolean) {
        filesRefused = refused
        prefs?.edit()?.putBoolean(FILES_REFUSED, refused)?.apply()
    }

    private val texts = mutableStateMapOf<String, String>()

    /** One of the [TEXTS]; empty while it is not set. */
    fun text(key: String): String = texts[key].orEmpty()

    fun storeText(key: String, value: String) = storeTexts(mapOf(key to value))

    /** Several that belong together, in one write. */
    fun storeTexts(all: Map<String, String>) {
        texts.putAll(all)
        prefs?.edit()?.also { e -> all.forEach { (k, v) -> e.putString(k, v) } }?.apply()
    }

    fun storeExportDir(tree: String) {
        exportDir = tree
        prefs?.edit()?.putString(EXPORT_DIR, tree)?.apply()
    }

    fun storeDiagKeepDays(days: Int) {
        val v = days.coerceIn(0, DIAG_KEEP_MAX)
        diagKeepDays = v
        prefs?.edit()?.putInt(DIAG_KEEP_DAYS, v)?.apply()
    }

    /** Safe to call from anywhere, any number of times; the roles answer with their defaults before it. */
    /** False between a restart and the first unlock: this app's own storage cannot be read then, and every role answers with its default. */
    fun unlocked(context: Context): Boolean = context.getSystemService(android.os.UserManager::class.java)?.isUserUnlocked != false

    fun init(context: Context) {
        if (prefs != null) return
        if (!unlocked(context)) {
            // Before the first unlock the look is read from its copy in the storage that is open by then.
            if (!earlyRead) { earlyRead = true; runCatching { load(early(context)) } }
            return
        }
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        load()
        runCatching {
            val copy = early(context)
            fun whole() { val e = copy.edit().clear(); p.all.forEach { (k, v) -> if (v is Int) e.putInt(k, v) else if (v is String) e.putString(k, v) }; e.apply() }
            whole()
            // Kept in a field: the preferences hold their listeners weakly.
            mirror = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                when (val v = key?.let { p.all[it] }) { is Int -> copy.edit().putInt(key, v).apply(); is String -> copy.edit().putString(key, v).apply(); else -> whole() }
            }.also { p.registerOnSharedPreferenceChangeListener(it) }
        }
    }

    private const val EARLY_PREFS = "shiroikuma_ui_early"
    private var earlyRead = false
    private var mirror: SharedPreferences.OnSharedPreferenceChangeListener? = null

    /** The copy of the look in device-protected storage, which can be read before the first unlock: what rings or shows then is drawn from it. */
    private fun early(context: Context): SharedPreferences =
        context.applicationContext.createDeviceProtectedStorageContext().getSharedPreferences(EARLY_PREFS, Context.MODE_PRIVATE)

    /** A text of the look as that copy has it, for the time before the first unlock. */
    fun earlyString(context: Context, key: String): String = runCatching { early(context).getString(key, "") }.getOrNull().orEmpty()

    private fun load(from: SharedPreferences? = prefs) {
        val p = from ?: return
        colors.clear(); sizes.clear(); fonts.clear()
        SkRole.entries.forEach { r -> if (p.contains("c_${r.key}")) colors[r] = p.getInt("c_${r.key}", r.default) }
        SkSize.entries.forEach { s -> if (p.contains("s_${s.key}")) sizes[s] = p.getInt("s_${s.key}", s.default).coerceIn(s.min, s.max) }
        SkFont.entries.forEach { f -> p.getString("f_${f.key}", null)?.let { fonts[f] = it } }
        recentColors = csv(p.getString(RECENT, "")).mapNotNull { it.toLongOrNull(16)?.toInt() }
        sectionOrder = csv(p.getString(ORDER, ""))
        openSections = csv(p.getString(OPEN, "")).toSet()
        exportDir = p.getString(EXPORT_DIR, "").orEmpty()
        diagKeepDays = p.getInt(DIAG_KEEP_DAYS, 0).coerceIn(0, DIAG_KEEP_MAX)
        filterLayout = p.getString(FILTERS, "").orEmpty()
        filesRefused = p.getBoolean(FILES_REFUSED, false)
        texts.clear()
        TEXTS.forEach { k -> p.getString(k, null)?.let { texts[k] = it } }
        revision++
    }

    private fun csv(s: String?): List<String> = s.orEmpty().split(',').filter { it.isNotBlank() }

    fun argb(role: SkRole): Int = colors[role] ?: role.default
    fun color(role: SkRole): Color = Color(argb(role))
    fun isSet(role: SkRole): Boolean = role in colors

    fun setColor(role: SkRole, argb: Int) {
        colors[role] = argb
        prefs?.edit()?.putInt("c_${role.key}", argb)?.apply()
        revision++
    }

    fun resetColor(role: SkRole) {
        colors.remove(role)
        prefs?.edit()?.remove("c_${role.key}")?.apply()
        revision++
    }

    fun resetAllColors() {
        val e = prefs?.edit()
        SkRole.entries.forEach { e?.remove("c_${it.key}") }
        e?.apply()
        colors.clear()
        revision++
    }

    fun size(size: SkSize): Int = sizes[size] ?: size.default

    /** [size] in dp, for the measures counted in dp or hundredths of one. */
    fun dp(size: SkSize): Dp = if (size.unit == SkUnit.DP_HUNDREDTHS) (size(size) / 100f).dp else size(size).dp

    fun setSize(size: SkSize, value: Int) {
        val v = value.coerceIn(size.min, size.max)
        sizes[size] = v
        prefs?.edit()?.putInt("s_${size.key}", v)?.apply()
        revision++
    }

    fun resetSize(size: SkSize) {
        sizes.remove(size)
        prefs?.edit()?.remove("s_${size.key}")?.apply()
        revision++
    }

    fun font(font: SkFont): String = fonts[font] ?: font.default

    fun setFont(font: SkFont, id: String) {
        fonts[font] = id
        prefs?.edit()?.putString("f_${font.key}", id)?.apply()
        revision++
    }

    fun fontsChanged() { fontRevision++; revision++ }

    /** Remembers [argb] as the colour chosen last: the one-tap boxes above the sliders. */
    fun rememberColor(argb: Int) {
        val next = (listOf(argb) + recentColors.filter { it != argb }).take(RECENT_MAX)
        recentColors = next
        prefs?.edit()?.putString(RECENT, next.joinToString(",") { Integer.toHexString(it) })?.apply()
    }

    fun storeSectionOrder(order: List<String>) {
        sectionOrder = order
        prefs?.edit()?.putString(ORDER, order.joinToString(","))?.apply()
    }

    fun resetSectionOrder() {
        sectionOrder = emptyList()
        prefs?.edit()?.remove(ORDER)?.apply()
    }

    fun setSectionOpen(key: String, open: Boolean) {
        val next = if (open) openSections + key else openSections - key
        openSections = next
        prefs?.edit()?.putString(OPEN, next.joinToString(","))?.apply()
    }

    var language: String
        get() = prefs?.getString(LANGUAGE, "").orEmpty()
        set(v) { prefs?.edit()?.putString(LANGUAGE, v)?.commit() }

    /** Everything back to what a new install shows; the app's language stays. */
    fun resetEverything() {
        val p = prefs ?: return
        val language = language
        // The backup directory stays too: it is a grant of this install, not a look.
        p.edit().clear().putString(LANGUAGE, language).putString(EXPORT_DIR, exportDir).commit()
        load()
    }

    /** The whole page as JSON, for the export. */
    fun toJson(): JSONObject = JSONObject().apply {
        val p = prefs ?: return@apply
        // The backup directory is a grant of this install and means nothing on another.
        p.all.forEach { (k, v) -> if (k != EXPORT_DIR && (v is Int || v is String)) put(k, v) }
    }

    /**
     * Takes a page exported by [toJson]. A file is not trusted: only the keys this build knows are
     * read, each with the type it is stored with.
     */
    fun fromJson(json: JSONObject) {
        val p = prefs ?: return
        val e = p.edit()
        SkRole.entries.forEach { r -> "c_${r.key}".let { k -> if (json.has(k)) (json.opt(k) as? Number)?.let { e.putInt(k, it.toInt()) } else e.remove(k) } }
        SkSize.entries.forEach { s -> "s_${s.key}".let { k -> if (json.has(k)) (json.opt(k) as? Number)?.let { e.putInt(k, it.toInt().coerceIn(s.min, s.max)) } else e.remove(k) } }
        SkFont.entries.forEach { f -> "f_${f.key}".let { k -> (json.opt(k) as? String)?.let { e.putString(k, it) } ?: e.remove(k) } }
        DIAG_KEEP_DAYS.let { k -> (json.opt(k) as? Number)?.let { e.putInt(k, it.toInt().coerceIn(0, DIAG_KEEP_MAX)) } ?: e.remove(k) }
        listOf(RECENT, ORDER, OPEN, LANGUAGE, FILTERS).forEach { k -> (json.opt(k) as? String)?.let { e.putString(k, it) } }
        TEXTS.forEach { k -> (json.opt(k) as? String)?.let { e.putString(k, it) } ?: e.remove(k) }
        e.commit()
        load()
    }
}
