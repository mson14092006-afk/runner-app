package vn.stride

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat

private val DayColors=lightColorScheme(
    primary=Color(0xff165c3b),onPrimary=Color.White,
    primaryContainer=Color(0xffd8eed9),onPrimaryContainer=Color(0xff12452b),
    tertiaryContainer=Color(0xffffedd2),onTertiaryContainer=Color(0xff944612),
    background=Color(0xfff7f8f2),onBackground=Color(0xff182a21),
    surface=Color(0xffffffff),onSurface=Color(0xff182a21),
    surfaceVariant=Color(0xffe7efe4),onSurfaceVariant=Color(0xff4a5e50),
    secondary=Color(0xff71609b),tertiary=Color(0xffb84c13),
    outline=Color(0xff748477),outlineVariant=Color(0xffd8e2d5))
private val NightColors=darkColorScheme(
    primary=Color(0xffa8e6b8),onPrimary=Color(0xff103923),
    primaryContainer=Color(0xff264c36),onPrimaryContainer=Color(0xffd6f5dd),
    tertiaryContainer=Color(0xff473323),onTertiaryContainer=Color(0xffffca91),
    background=Color(0xff101b16),onBackground=Color(0xffe5efe7),
    surface=Color(0xff192820),onSurface=Color(0xffe5efe7),
    surfaceVariant=Color(0xff25392d),onSurfaceVariant=Color(0xffbacdbd),
    secondary=Color(0xffcfb9ff),tertiary=Color(0xffffb580),
    outline=Color(0xff8da291),outlineVariant=Color(0xff354a3b))

private val LocalNight=compositionLocalOf { false }
private val LocalToggle=compositionLocalOf<()->Unit> { {} }

@Composable fun RunnerTheme(content:@Composable ()->Unit) {
    val context=LocalContext.current
    val systemNight=isSystemInDarkTheme()
    val prefs=remember { context.getSharedPreferences("appearance",Context.MODE_PRIVATE) }
    var night by remember { mutableStateOf(prefs.getBoolean("night",systemNight)) }
    SideEffect {
        (context as? Activity)?.let { activity ->
            WindowCompat.getInsetsController(activity.window,activity.window.decorView).apply {
                isAppearanceLightStatusBars=!night
                isAppearanceLightNavigationBars=!night
            }
        }
    }
    CompositionLocalProvider(LocalNight provides night,LocalToggle provides {
        night=!night
        prefs.edit().putBoolean("night",night).apply()
    }) {
        MaterialTheme(colorScheme=if(night) NightColors else DayColors,content=content)
    }
}

@Composable fun ThemeToggle() {
    val night=LocalNight.current
    val toggle=LocalToggle.current
    FilledTonalIconButton(onClick=toggle) {
        Icon(if(night) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
            if(night) "Chuyển sang chế độ sáng" else "Chuyển sang chế độ tối")
    }
}
