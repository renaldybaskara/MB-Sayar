package com.mbsayar.app.ui.detail

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mbsayar.app.ui.MbSayarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MeasurementDetailContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun detail_header_exposes_a_back_action() {
        composeTestRule.setContent {
            MbSayarTheme {
                MeasurementDetailHeader(onBack = {})
            }
        }

        composeTestRule.onNodeWithContentDescription("Navigate back").fetchSemanticsNode()
    }

    @Test
    fun summary_groups_status_with_started_and_ended_times() {
        composeTestRule.setContent {
            MbSayarTheme {
                MeasurementSummaryCard(
                    start = "25 Aug 2026 · 12:05",
                    end = "25 Aug 2026 · 12:15",
                    status = "Done calculating"
                )
            }
        }

        composeTestRule.onNodeWithText("Started").fetchSemanticsNode()
        composeTestRule.onNodeWithText("Ended").fetchSemanticsNode()
        composeTestRule.onNodeWithText("Done calculating").fetchSemanticsNode()
    }

    @Test
    fun result_content_groups_network_total_with_download_and_upload() {
        composeTestRule.setContent {
            MbSayarTheme {
                UsageSummaryCard(
                    title = "Wi-Fi data",
                    total = "6.7 MB",
                    download = "6.1 MB",
                    upload = "566 kB",
                    markerColor = Color.Blue
                )
            }
        }

        composeTestRule.onNodeWithText("Wi-Fi data").fetchSemanticsNode()
        composeTestRule.onNodeWithText("6.7 MB").fetchSemanticsNode()
        composeTestRule.onNodeWithText("Download").fetchSemanticsNode()
        composeTestRule.onNodeWithText("Upload").fetchSemanticsNode()
    }
}
