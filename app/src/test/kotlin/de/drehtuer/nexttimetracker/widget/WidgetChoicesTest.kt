package de.drehtuer.nexttimetracker.widget

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.nexttimetracker.widget.OverviewView.ENTRIES
import de.drehtuer.nexttimetracker.widget.OverviewView.TOTALS
import kotlin.test.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The fake and the real one have to behave in the same way. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class WidgetChoicesTest {
    private val stored = ApplicationProvider.getApplicationContext<Context>()
        .getSharedPreferences("test", Context.MODE_PRIVATE)

    private fun check(test: WidgetChoices.() -> Unit) =
        listOf(StoredWidgetChoices(stored), FakeWidgetChoices()).forEach(test)

    @Test
    fun `nothing is chosen for an unknown widget`() = check {
        assertEquals(emptySet(), activities(1))
        assertEquals(ENTRIES, view(1))
        remove(listOf(1))
    }

    @Test
    fun `every widget has its own choice`() = check {
        chooseActivities(1, setOf(3, 4))
        chooseActivities(2, setOf(5))
        chooseView(3, TOTALS)
        assertEquals(listOf(setOf(3L, 4L), setOf(5L)), listOf(activities(1), activities(2)))
        assertEquals(listOf(TOTALS, ENTRIES), listOf(view(3), view(4)))
        chooseActivities(1, setOf(4))
        chooseView(3, ENTRIES)
        assertEquals(setOf(4L), activities(1))
        assertEquals(ENTRIES, view(3))
    }

    @Test
    fun `a removed widget leaves nothing behind`() {
        check {
            chooseActivities(1, setOf(3))
            chooseView(2, TOTALS)
            remove(listOf(1, 2))
            assertEquals(emptySet(), activities(1))
            assertEquals(ENTRIES, view(2))
        }
        assertEquals(emptyMap(), stored.all)
    }

    @Test
    fun `choices move to the new widgets, also if an ID is used again`() = check {
        chooseActivities(1, setOf(3))
        chooseActivities(2, setOf(4))
        moveActivities(listOf(1 to 2, 2 to 3))
        assertEquals(listOf(emptySet(), setOf(3L), setOf(4L)), listOf(activities(1), activities(2), activities(3)))
        chooseView(5, TOTALS)
        moveViews(listOf(4 to 5, 5 to 6))
        assertEquals(listOf(ENTRIES, ENTRIES, TOTALS), listOf(view(4), view(5), view(6)))
    }

    @Test
    fun `moving one kind of choice leaves the other`() = check {
        chooseActivities(1, setOf(3))
        chooseView(2, TOTALS)
        moveActivities(listOf(1 to 2))
        assertEquals(setOf(3L) to TOTALS, activities(2) to view(2))
        moveViews(listOf(2 to 1))
        assertEquals(setOf(3L) to TOTALS, activities(2) to view(1))
    }

    @Test
    fun `choices are read again after a restart, without what is unknown`() {
        StoredWidgetChoices(stored).run {
            chooseActivities(1, setOf(3))
            chooseView(1, TOTALS)
        }
        StoredWidgetChoices(stored).run {
            assertEquals(setOf(3L), activities(1))
            assertEquals(TOTALS, view(1))
        }
        stored.edit().putStringSet("activities 1", setOf("3", "x")).putString("view 1", "MONTH").commit()
        StoredWidgetChoices(stored).run {
            assertEquals(setOf(3L), activities(1))
            assertEquals(ENTRIES, view(1))
        }
    }
}
