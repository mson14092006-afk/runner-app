package vn.stride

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
        println(compose.onRoot().printToString())
        compose.onNodeWithText("Chưa có buổi chạy nào").assertIsDisplayed()
        compose.onNodeWithText("Bắt đầu chạy").assertIsDisplayed()
        compose.onNodeWithText("Lịch").performClick()
        compose.onNodeWithContentDescription("Tháng trước").performClick()
        compose.onNodeWithContentDescription("Tháng sau").performClick()
        compose.onNodeWithText("Chưa có buổi chạy").assertIsDisplayed()
        compose.onNodeWithText("Hồ sơ").performClick()
        compose.onNodeWithText("Cấp 1 · Newbie").assertIsDisplayed()
        compose.onNodeWithText("Eternal I").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hôm nay").performClick()
        compose.onNodeWithText("Bắt đầu chạy").assertIsDisplayed()
    }

    @Test fun runningAndSummary() {
        compose.onNodeWithText("Tiếp tục với tư cách khách").performClick()
        try {
            val sample=Live(ms=720000,meters=2000.0)
            Tracker.live.value=sample
            compose.onNodeWithText("Tạm dừng").assertIsDisplayed()
            compose.onNodeWithText("GPS yếu · Đang tìm tín hiệu").assertIsDisplayed()
            compose.onNodeWithText("km/h ⇄").performClick()
            compose.onNodeWithText("06:00").assertIsDisplayed()
            Tracker.live.value=sample.copy(paused=true)
            compose.onNodeWithText("Tiếp tục").assertIsDisplayed()
            Tracker.live.value=sample.copy(result=Run("one",1,"2026-12-14",720000,2000.0,40))
            compose.onNodeWithText("+40 XP").assertIsDisplayed()
            compose.onNodeWithText("Xong").performClick()
            compose.onNodeWithText("Bắt đầu chạy").assertIsDisplayed()
        } finally {
            Tracker.live.value=null
        }
    }
}
