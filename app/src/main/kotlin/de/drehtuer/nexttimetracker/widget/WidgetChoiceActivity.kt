package de.drehtuer.nexttimetracker.widget

import android.appwidget.AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
import android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID
import android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import de.drehtuer.nexttimetracker.MainActivity
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import de.drehtuer.nexttimetracker.ui.ScreenServices
import javax.inject.Inject

/**
 * Chooses the activities of one widget. The launcher opens it for a new widget and to change one, and an empty widget
 * does so too. The launcher only places a new widget if the result is "OK".
 */
@AndroidEntryPoint
class WidgetChoiceActivity : ComponentActivity() {
    @Inject
    lateinit var services: ScreenServices

    @Inject
    lateinit var choices: WidgetChoices

    @Inject
    lateinit var updater: WidgetUpdater

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(EXTRA_APPWIDGET_ID, INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(EXTRA_APPWIDGET_ID, widgetId)
        setResult(RESULT_CANCELED, result)
        if (widgetId == INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val end = WidgetChoiceEnd(
            back = ::finish,
            save = { chosen ->
                choices.chooseActivities(widgetId, chosen)
                // Android sends no update for a new widget that is configured first.
                services.launch { updater.update() }
                setResult(RESULT_OK, result)
                finish()
            },
            openApp = {
                startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                finish()
            },
        )
        enableEdgeToEdge()
        setContent { NextTimeTrackerTheme { WidgetChoiceScreen(services, choices.activities(widgetId), end) } }
    }

    companion object {
        /** Opens the choice for a widget as the launcher would. */
        fun intent(context: Context, widgetId: Int): Intent = Intent(ACTION_APPWIDGET_CONFIGURE)
            .setClass(context, WidgetChoiceActivity::class.java)
            .putExtra(EXTRA_APPWIDGET_ID, widgetId)
            // Android ignores extras when it compares intents, and would mix up the widgets.
            .setIdentifier(widgetId.toString())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
