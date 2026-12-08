package at.cip.arcaneclock

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class ClockUiTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val compose = createAndroidComposeRule<MainActivity>()
    private val clean = object : TestWatcher() {
        override fun starting(description: Description) {
            assertTrue(context.getSharedPreferences("clock", Context.MODE_PRIVATE).edit().clear().commit())
        }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(clean).around(compose)

    private fun add(name: String) {
        compose.onNodeWithText("＋ Person hinzufügen").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextInput(name)
        compose.onNodeWithText("Speichern").performClick()
        compose.onNodeWithText(name).assertExists()
    }

    private fun screenshot(name: String): Bitmap {
        compose.waitForIdle()
        val bitmap = compose.onNodeWithTag("clock-dial").captureToImage().asAndroidBitmap()
        context.openFileOutput(name, Context.MODE_PRIVATE).use {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        return bitmap
    }

    private fun difference(a: Bitmap, b: Bitmap): Double {
        assertEquals(a.width, b.width)
        assertEquals(a.height, b.height)
        var total = 0L
        for (y in 0 until a.height) for (x in 0 until a.width) {
            val p = a.getPixel(x, y); val q = b.getPixel(x, y)
            total += abs((p and 255) - (q and 255))
            total += abs(((p shr 8) and 255) - ((q shr 8) and 255))
            total += abs(((p shr 16) and 255) - ((q shr 16) and 255))
        }
        return total.toDouble() / (a.width.toLong() * a.height * 3)
    }

    @Test fun clockVisualStateAndRealPersistence() {
        val empty = screenshot("clock-empty.png")
        assertTrue(empty.width > 200 && abs(empty.width - empty.height) <= 1)
        val c = empty.getPixel(empty.width / 2, empty.height / 4)
        val corner = empty.getPixel(0, 0)
        assertTrue("Parchment must be lighter than surrounding wood", android.graphics.Color.red(c) > android.graphics.Color.red(corner) + 60)
        add("Ada")
        compose.onNodeWithText("?  Unbekannt").performScrollTo().performClick()
        compose.onNodeWithText("⌂  Zuhause").performClick()
        add("Ben")
        compose.onNodeWithText("⌂  Zuhause").assertExists()
        compose.onNodeWithText("?  Unbekannt").assertExists()
        compose.onNodeWithTag("clock-dial").performScrollTo()
        val populated = screenshot("clock-populated.png")
        assertTrue("Hands must visibly change the dial", difference(empty, populated) > .2)
        val restored = ClockSession(PreferenceClockStore(context)).state
        assertEquals(listOf("Ada", "Ben"), restored.people.map { it.name })
        assertEquals(listOf(Place.HOME, Place.UNKNOWN), restored.people.map { it.place })
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("clock-dial").performScrollTo()
        val recreated = screenshot("clock-recreated.png")
        assertTrue("Same state after Activity recreation must render consistently", difference(populated, recreated) < 2.0)
        compose.onNodeWithText("Info").performScrollTo().performClick()
        compose.onNodeWithText("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", substring = true).assertExists()
        compose.onNodeWithText("Schließen").performClick()
        // Retain sample state for the CI APK upgrade test.
    }
}
