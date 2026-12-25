package de.drehtuer.nexttimetracker.importing

import androidx.compose.ui.graphics.Color
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.ImportData
import de.drehtuer.nexttimetracker.domain.ImportFile
import de.drehtuer.nexttimetracker.domain.ImportedLook
import de.drehtuer.nexttimetracker.theme.ActivityColour
import de.drehtuer.nexttimetracker.theme.ActivityIcon

/** The colours of SimpleTimeTracker by their number, from 0 on. */
private val PALETTE = listOf(
    ActivityColour.SLATE, // black
    ActivityColour.ORANGE, // red
    ActivityColour.PINK,
    ActivityColour.PLUM, // purple
    ActivityColour.VIOLET, // deep purple
    ActivityColour.BLUE, // indigo
    ActivityColour.BLUE,
    ActivityColour.CYAN, // light blue
    ActivityColour.CYAN,
    ActivityColour.TEAL,
    ActivityColour.GREEN,
    ActivityColour.GREEN, // light green
    ActivityColour.OLIVE, // lime
    ActivityColour.GOLD, // yellow
    ActivityColour.GOLD, // amber
    ActivityColour.ORANGE,
    ActivityColour.ORANGE, // deep orange
    ActivityColour.BROWN,
    ActivityColour.SLATE, // blue grey
)

/** The icons of SimpleTimeTracker without the "ic_" and "_24px" around them. */
private val ICONS: Map<ActivityIcon, String> = mapOf(
    ActivityIcon.WORK to "work work_outline",
    ActivityIcon.COMPUTER to "computer laptop laptop_chromebook laptop_mac laptop_windows",
    ActivityIcon.MEETING to "groups group people",
    ActivityIcon.CALL to "phone local_phone phone_in_talk",
    ActivityIcon.MAIL to "mail mail_outline email",
    ActivityIcon.STUDY to "school",
    ActivityIcon.READING to "menu_book book chrome_reader_mode",
    ActivityIcon.WRITING to "edit create mode_edit",
    ActivityIcon.PLANNING to "event_note date_range today calendar_today",
    ActivityIcon.SLEEP to "king_bed single_bed hotel local_hotel nights_stay",
    ActivityIcon.RESTAURANT to "restaurant restaurant_menu local_dining lunch_dining dinner_dining",
    ActivityIcon.COOKING to "kitchen",
    ActivityIcon.COFFEE to "local_cafe",
    ActivityIcon.HOUSEWORK to "cleaning_services",
    ActivityIcon.LAUNDRY to "local_laundry_service",
    ActivityIcon.SHOPPING to "shopping_cart shopping_bag shopping_basket local_grocery_store",
    ActivityIcon.REPAIRS to "handyman build",
    ActivityIcon.MONEY to "payment attach_money money euro_symbol",
    ActivityIcon.WALKING to "directions_walk",
    ActivityIcon.CYCLING to "directions_bike pedal_bike",
    ActivityIcon.CAR to "directions_car drive_eta",
    ActivityIcon.TRAIN to "train subway directions_railway directions_subway",
    ActivityIcon.FLIGHT to "flight flight_takeoff local_airport",
    ActivityIcon.GYM to "fitness_center",
    ActivityIcon.RUNNING to "directions_run run_circle",
    ActivityIcon.SWIMMING to "pool",
    ActivityIcon.MEDITATION to "self_improvement spa",
    ActivityIcon.MUSIC to "music_note library_music queue_music",
    ActivityIcon.PODCAST to "headset headset_mic",
    ActivityIcon.FILM to "movie local_movies theaters",
    ActivityIcon.GAMES to "sports_esports videogame_asset games",
    ActivityIcon.ART to "palette brush",
    ActivityIcon.PHOTOS to "photo_camera camera_alt",
    ActivityIcon.FAMILY to "family_restroom",
    ActivityIcon.CHILD to "child_care child_friendly",
    ActivityIcon.HEALTH to "medical_services local_hospital healing",
    ActivityIcon.SHOWER to "bathtub",
    ActivityIcon.GARDEN to "local_florist grass",
    ActivityIcon.PETS to "pets",
    ActivityIcon.NATURE to "park nature nature_people",
)

private val ICONS_BY_NAME: Map<String, ActivityIcon> =
    ICONS.flatMap { (icon, names) -> names.split(" ").map { "ic_${it}_24px" to icon } }.toMap()

/** Matches the colours and icons in [file] to those of the app. */
fun matchLooks(file: ImportFile): ImportData = ImportData(
    file,
    file.activities.map {
        Activity(it.id, it.name, colourFor(it.look).key, iconFor(it.look).key, it.archived)
    },
)

/** The default for a file without colours, and for a number that is not in the palette. */
fun colourFor(look: ImportedLook?): ActivityColour = look?.mixedColour?.let(::closestColour)
    ?: look?.colour?.let(PALETTE::getOrNull)
    ?: ActivityColour.DEFAULT

/** The default for a file without icons, and for an emoji, a text or an icon that the app does not have. */
fun iconFor(look: ImportedLook?): ActivityIcon = ICONS_BY_NAME[look?.icon] ?: ActivityIcon.DEFAULT

private fun closestColour(argb: Int): ActivityColour =
    ActivityColour.entries.minBy { squaredDistance(Color(argb), it.shade(darkTheme = false)) }

/** How far two colours are apart in red, green and blue. The opacity does not count. */
private fun squaredDistance(one: Color, other: Color): Float =
    listOf(one.red - other.red, one.green - other.green, one.blue - other.blue).map { it * it }.sum()
