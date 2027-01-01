package vn.stride

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk=[30],qualifiers="w390dp-h840dp")
class UiTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()

    @Test fun tabs() {
        compose.onNodeWithText("Tiếp tục với tư cách khách").performClick()

        compose.onNodeWithText("Chưa có buổi chạy nào").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Bắt đầu chạy").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Lịch").performClick()
        compose.onNodeWithContentDescription("Tháng trước").performClick()
        compose.onNodeWithContentDescription("Tháng sau").performClick()
        compose.onNodeWithText("Chưa có buổi chạy").assertIsDisplayed()
        compose.onNodeWithText("Hồ sơ").performClick()
        compose.onNodeWithText("Cấp 1").assertIsDisplayed()
        compose.onAllNodesWithText("Newbie")[0].assertIsDisplayed()
        compose.onNodeWithText("Eternal I").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hôm nay").performClick()
        compose.onNodeWithText("Bắt đầu chạy").performScrollTo().assertIsDisplayed()
    }

    @Test fun reminderAndPeriod() {
        compose.onNodeWithText("Tiếp tục với tư cách khách").performClick()
        compose.onNodeWithText("Tốt nhất tuần").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Tuần",useUnmergedTree=true).assertExists()
        compose.onNodeWithText("Tháng").performScrollTo().performClick()
        compose.onNodeWithText("Tốt nhất tháng").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Tốt nhất tuần").assertDoesNotExist()
        compose.onNodeWithText("Nhắc chạy").performScrollTo().performClick()
        compose.onNode(isToggleable() and hasClickAction() and
            androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.Role,androidx.compose.ui.semantics.Role.Switch)).performClick()
        compose.onNodeWithText("T3").performClick()
        compose.onNodeWithText("Lưu").performClick()
        compose.onNodeWithText("06:30").assertExists()
        compose.onNodeWithText("T2, T3, T4, T6").assertExists()
        compose.onNodeWithText("Nhắc chạy").performClick()
        compose.onNodeWithText("Hủy").performClick()
        compose.onNodeWithText("06:30").assertExists()
        compose.onNodeWithText("T2, T3, T4, T6").assertExists()
    }

    @Test fun themeChoiceSurvivesActivityRecreation() {
        compose.onNodeWithText("Tiếp tục với tư cách khách").performClick()
        compose.onNodeWithText("Chuỗi dài nhất").assertExists()
        compose.onNodeWithContentDescription("Chuyển sang chế độ tối").performClick()
        compose.onNodeWithContentDescription("Chuyển sang chế độ sáng").assertExists()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithContentDescription("Chuyển sang chế độ sáng").assertExists()
        compose.onNodeWithContentDescription("Chuyển sang chế độ sáng").performClick()
        compose.onNodeWithContentDescription("Chuyển sang chế độ tối").assertExists()
    }

    @Test fun eachRecordOpensItsOwnRun() {
        val week=Run("week",1,"2026-12-21",30000,90.0)
        val month=week.copy(id="month",meters=500.0)
        val personal=month.copy(id="personal",meters=1000.0)
        val opened=mutableListOf<Run>()
        compose.runOnUiThread {
            compose.activity.setContent {
                androidx.compose.foundation.layout.Column {
                    TrainingCards(Records(week,month,personal),{ opened.add(it) })
                }
            }
        }
        compose.onNodeWithText("Tốt nhất tuần").performClick()
        compose.onNodeWithText("Tháng").performClick()
        compose.onNodeWithText("Tốt nhất tháng").performClick()
        compose.onNodeWithText("Tuần").performClick()
        compose.onNodeWithText("Tốt nhất tuần").assertExists()
        compose.onNodeWithText("Kỷ lục cá nhân").performClick()
        compose.onNodeWithText("Thêm tiện ích vào màn hình chính").assertExists()
        Assert.assertEquals(listOf(week,month,personal),opened)
    }

    @Test fun periodSelectorKeepsTotalsAndBestRunInTheSelectedPeriod() {
        val today=java.time.LocalDate.of(2027,1,1)
        val runs=listOf(
            Run("jan",1,"2027-01-01",600000,1000.0),
            Run("dec",2,"2026-12-29",1200000,2000.0),
            Run("record",3,"2026-12-10",1800000,9000.0))
        val opened=mutableListOf<String>()
        compose.runOnUiThread {
            compose.activity.setContent {
                RunnerTheme {
                    androidx.compose.material3.Surface {
                        AchievementCard(records(runs,today),runs,today) { opened.add(it.id) }
                    }
                }
            }
        }
        compose.onNodeWithText("Tuần").assertIsSelected()
        compose.onNodeWithText("Tháng").assertIsNotSelected()
        compose.onNodeWithText("3,00").assertExists()
        compose.onNodeWithText("Tốt nhất tuần").performClick()
        compose.onNodeWithText("Tháng").performClick()
        compose.onNodeWithText("Tháng").assertIsSelected()
        compose.onNodeWithText("Tuần").assertIsNotSelected()
        compose.onNodeWithText("3,00").assertDoesNotExist()
        compose.onNodeWithText("Tốt nhất tháng").performClick()
        compose.onNodeWithText("9,00 km").assertExists()
        compose.onNodeWithText("Kỷ lục cá nhân").performClick()
        Assert.assertEquals(listOf("dec","jan","record"),opened)
    }

    @Test fun calendarStarsEverySavedDayOnce() {
        val today=java.time.LocalDate.of(2026,12,21)
        val runs=listOf(
            Run("long",1,"2026-12-20",600000,2000.0,record=true),
            Run("short",2,"2026-12-21",30000,40.0),
            Run("again",3,"2026-12-21",20000,20.0)
        )
        compose.runOnUiThread {
            compose.activity.setContent { CalendarScreen(today,runs,streak(runs.days(),today)) {} }
        }
        compose.onNodeWithText("Chuỗi 1 ngày").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("Có buổi chạy").assertCountEquals(2)
        compose.onNodeWithText("21").assertContentDescriptionEquals("Có buổi chạy")
        compose.onNodeWithContentDescription("Tháng trước").performClick()
        compose.onAllNodesWithContentDescription("Có buổi chạy").assertCountEquals(0)
    }

    @Test fun widgetReturnsToTodayWithoutStartingTracking() {
        compose.onNodeWithText("Tiếp tục với tư cách khách").performClick()
        compose.onNodeWithText("Lịch").performClick()
        compose.onNodeWithText("Lịch chạy").assertIsDisplayed()
        val activity=compose.activity
        compose.runOnIdle { activity.onNewIntent(activity.widgetIntent()) }
        compose.onNodeWithText("Bắt đầu chạy").performScrollTo().assertIsDisplayed()
        Assert.assertNull(Tracker.live.value)
    }

    @Test fun runningAndSummary() {
        compose.onNodeWithText("Tiếp tục với tư cách khách").performClick()
        try {
            val sample=Live(ms=720000,meters=2000.0)
            Tracker.live.value=sample
            compose.onNodeWithText("Tạm dừng").assertIsDisplayed()
            compose.onNodeWithText("Đang tìm tín hiệu GPS").assertIsDisplayed()
            compose.onNodeWithText("km/h ⇄").performClick()
            compose.onNodeWithText("06:00").assertIsDisplayed()
            Tracker.live.value=sample.copy(paused=true)
            compose.onNodeWithText("Tiếp tục").assertIsDisplayed()
            Tracker.live.value=sample.copy(paused=true,reviewDay="2026-12-14")
            compose.onNodeWithText("Hủy").performClick()
            compose.onNodeWithText("Có").assertIsDisplayed()
            compose.onNodeWithText("Không").performClick()
            compose.onNodeWithText("Lưu").assertIsDisplayed()
            Tracker.live.value=sample.copy(result=Run("one",1,"2026-12-14",720000,2000.0,40))
            compose.onNodeWithText("+40 XP").assertIsDisplayed()
            compose.onNodeWithText("Về trang chủ").performClick()
            compose.onNodeWithText("Bắt đầu chạy").performScrollTo().assertIsDisplayed()
        } finally {
            Tracker.live.value=null
        }
    }
}
