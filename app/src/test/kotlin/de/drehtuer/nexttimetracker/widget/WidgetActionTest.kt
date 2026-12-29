package de.drehtuer.nexttimetracker.widget

import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class WidgetActionTest {
    @Test
    fun `every action can be read back, and has a text of its own`() {
        val actions = listOf(
            WidgetAction.Select(1),
            WidgetAction.Select(Long.MAX_VALUE),
            WidgetAction.Undo,
            WidgetAction.Show(1, OverviewView.ENTRIES),
            WidgetAction.Show(1, OverviewView.TOTALS),
            WidgetAction.Show(2, OverviewView.TOTALS),
        )
        assertEquals(actions, actions.map { widgetActionOf(it.toText()) })
        assertEquals(actions.size, actions.map { it.toText() }.toSet().size)
    }

    @Test
    fun `anything else is no action`() {
        val texts = listOf(
            null, "", "select", "select x", "select 1 2", "undo 1", "show", "show 1", "show x TOTALS", "show 1 x",
            "android.intent.action.MAIN",
        )
        for (text in texts) assertNull(widgetActionOf(text), "$text")
    }
}
