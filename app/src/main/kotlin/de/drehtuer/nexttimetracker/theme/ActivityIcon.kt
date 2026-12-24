package de.drehtuer.nexttimetracker.theme

import androidx.annotation.DrawableRes
import de.drehtuer.nexttimetracker.R

/**
 * The icons of activities, in the order in which they are offered. The [key] is stored with the activity, so it must
 * never change.
 */
enum class ActivityIcon(val key: String, @param:DrawableRes val drawable: Int) {
    LABEL("label", R.drawable.ic_activity_label),
    WORK("work", R.drawable.ic_activity_work),
    COMPUTER("computer", R.drawable.ic_activity_computer),
    MEETING("meeting", R.drawable.ic_activity_meeting),
    CALL("call", R.drawable.ic_activity_call),
    MAIL("mail", R.drawable.ic_activity_mail),
    STUDY("study", R.drawable.ic_activity_study),
    READING("reading", R.drawable.ic_activity_reading),
    WRITING("writing", R.drawable.ic_activity_writing),
    PLANNING("planning", R.drawable.ic_activity_planning),
    SLEEP("sleep", R.drawable.ic_activity_sleep),
    RESTAURANT("restaurant", R.drawable.ic_activity_restaurant),
    COOKING("cooking", R.drawable.ic_activity_cooking),
    COFFEE("coffee", R.drawable.ic_activity_coffee),
    HOUSEWORK("housework", R.drawable.ic_activity_housework),
    LAUNDRY("laundry", R.drawable.ic_activity_laundry),
    SHOPPING("shopping", R.drawable.ic_activity_shopping),
    REPAIRS("repairs", R.drawable.ic_activity_repairs),
    MONEY("money", R.drawable.ic_activity_money),
    WALKING("walking", R.drawable.ic_activity_walking),
    CYCLING("cycling", R.drawable.ic_activity_cycling),
    CAR("car", R.drawable.ic_activity_car),
    TRAIN("train", R.drawable.ic_activity_train),
    FLIGHT("flight", R.drawable.ic_activity_flight),
    GYM("gym", R.drawable.ic_activity_gym),
    RUNNING("running", R.drawable.ic_activity_running),
    SWIMMING("swimming", R.drawable.ic_activity_swimming),
    MEDITATION("meditation", R.drawable.ic_activity_meditation),
    MUSIC("music", R.drawable.ic_activity_music),
    PODCAST("podcast", R.drawable.ic_activity_podcast),
    FILM("film", R.drawable.ic_activity_film),
    GAMES("games", R.drawable.ic_activity_games),
    ART("art", R.drawable.ic_activity_art),
    PHOTOS("photos", R.drawable.ic_activity_photos),
    FAMILY("family", R.drawable.ic_activity_family),
    CHILD("child", R.drawable.ic_activity_child),
    FRIENDS("friends", R.drawable.ic_activity_friends),
    HEALTH("health", R.drawable.ic_activity_health),
    SHOWER("shower", R.drawable.ic_activity_shower),
    GARDEN("garden", R.drawable.ic_activity_garden),
    PETS("pets", R.drawable.ic_activity_pets),
    NATURE("nature", R.drawable.ic_activity_nature),
    ;

    companion object {
        /** What a new activity starts with. */
        val DEFAULT = LABEL

        /** The default for a key that this version does not know. */
        fun of(key: String): ActivityIcon = entries.find { it.key == key } ?: DEFAULT
    }
}
