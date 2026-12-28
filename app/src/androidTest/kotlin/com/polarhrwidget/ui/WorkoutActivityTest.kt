package com.polarhrwidget.ui

import android.view.WindowInsets
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.polarhrwidget.HrApplication
import com.polarhrwidget.R
import com.polarhrwidget.data.HrState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WorkoutActivityTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<HrApplication>()
    private val settings = MainViewModel(app)
    private val initialWorkout = settings.workoutSelected
    private val initialKeepOn = settings.keepScreenOn

    @After
    fun reset() {
        settings.selectWorkout(initialWorkout)
        settings.changeKeepScreenOn(initialKeepOn)
        app.repository.emit(HrState.Stopped)
    }

    @Test
    fun readingFitsAndClearsOnLostContact() {
        app.repository.emit(HrState.Connected(88))
        ActivityScenario.launch(WorkoutActivity::class.java).use {
            assertReadingFits("88")
            app.repository.emit(HrState.Connected(188))
            assertReadingFits("188")
            app.repository.emit(HrState.NoSignal)
            compose.onNodeWithText("188").assertDoesNotExist()
            compose.onNodeWithText(app.getString(R.string.no_signal)).assertIsDisplayed()
            compose.onNodeWithText(app.getString(R.string.bpm_placeholder)).assertIsDisplayed()
            app.repository.emit(HrState.Connected(99))
            assertReadingFits("99")
        }
    }

    @Test
    fun exitButtonClearsNavigationBarEvenWhenHidden() {
        app.repository.emit(HrState.Connected(88))
        ActivityScenario.launch(WorkoutActivity::class.java).use { scenario ->
            val bounds = compose.onNodeWithText(app.getString(R.string.exit_workout))
                .assertIsDisplayed().fetchSemanticsNode().boundsInWindow
            scenario.onActivity {
                val window = it.window.decorView
                val bars = window.rootWindowInsets
                    .getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars())
                assertTrue(bounds.bottom <= window.height - bars.bottom)
                assertTrue(bounds.left >= bars.left && bounds.right <= window.width - bars.right)
            }
        }
    }

    @Test
    fun exitKeepsMonitoringAndStopClosesTheDisplay() {
        app.repository.emit(HrState.Connecting)
        ActivityScenario.launch(WorkoutActivity::class.java).use { scenario ->
            compose.onNodeWithText(app.getString(R.string.exit_workout)).performClick()
            compose.waitUntil { scenario.state == Lifecycle.State.DESTROYED }
            assertEquals(HrState.Connecting, app.repository.hrState.value)
        }
        ActivityScenario.launch(WorkoutActivity::class.java).use { scenario ->
            app.repository.emit(HrState.Stopped)
            compose.waitUntil { scenario.state == Lifecycle.State.DESTROYED }
        }
    }

    @Test
    fun displayPreferencesSurviveReopening() {
        app.repository.emit(HrState.Connecting)
        settings.selectWorkout(true)
        for (keepOn in listOf(false, true)) {
            settings.changeKeepScreenOn(keepOn)
            ActivityScenario.launch(WorkoutActivity::class.java).use { scenario ->
                scenario.onActivity {
                    val flags = it.window.attributes.flags
                    assertEquals(keepOn, flags and FLAG_KEEP_SCREEN_ON != 0)
                }
            }
            assertTrue(MainViewModel(app).workoutSelected)
        }
        settings.selectWorkout(false)
        assertFalse(MainViewModel(app).workoutSelected)
    }

    private fun assertReadingFits(reading: String) {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(reading).assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val layout = results.single()
        assertFalse(layout.hasVisualOverflow)
        assertEquals(reading.length, layout.getLineEnd(0))
    }
}
