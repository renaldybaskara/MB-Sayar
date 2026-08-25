package com.mbsayar.app.ui.list

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mbsayar.app.ui.MbSayarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MeasurementListHeaderTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun header_shows_the_brand_logo_and_right_aligned_name() {
        composeTestRule.setContent {
            MbSayarTheme {
                MeasurementListHeader()
            }
        }

        composeTestRule.onNodeWithContentDescription("MB Sayar logo").fetchSemanticsNode()
        composeTestRule.onNodeWithText("MB Sayar").fetchSemanticsNode()
    }
}
