package com.edmedprices.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppTheme { Root(model) } }
    }

    override fun onStart() {
        super.onStart()
        model.refresh()
    }
}

private val Blue = Color(0xFF1769E8)

/** Neutral greys and one blue, for buttons and what is selected only. */
private val Light = lightColorScheme(
    primary = Blue, onPrimary = Color.White, primaryContainer = Color(0xFFE3EDFC), onPrimaryContainer = Color(0xFF0C3F91),
    secondaryContainer = Color(0xFFE3EDFC), onSecondaryContainer = Color(0xFF0C3F91),
    background = Color(0xFFF5F5F5), onBackground = Color(0xFF171717), surface = Color(0xFFF5F5F5), onSurface = Color(0xFF171717),
    surfaceVariant = Color(0xFFEDEDED), onSurfaceVariant = Color(0xFF5C5C5C), surfaceTint = Color.White,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White, surfaceContainerHighest = Color(0xFFEDEDED), outline = Color(0xFFBDBDBD), outlineVariant = Color(0xFFE6E6E6),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF82B1FF), onPrimary = Color(0xFF06275A), primaryContainer = Color(0xFF17396F), onPrimaryContainer = Color(0xFFDCE8FF),
    secondaryContainer = Color(0xFF17396F), onSecondaryContainer = Color(0xFFDCE8FF),
    background = Color(0xFF111111), onBackground = Color(0xFFEDEDED), surface = Color(0xFF111111), onSurface = Color(0xFFEDEDED),
    surfaceVariant = Color(0xFF2C2C2C), onSurfaceVariant = Color(0xFFADADAD), surfaceTint = Color(0xFF1C1C1C),
    surfaceContainerLowest = Color(0xFF1C1C1C), surfaceContainerLow = Color(0xFF1C1C1C), surfaceContainer = Color(0xFF1C1C1C),
    surfaceContainerHigh = Color(0xFF242424), surfaceContainerHighest = Color(0xFF2C2C2C), outline = Color(0xFF5C5C5C), outlineVariant = Color(0xFF2E2E2E),
)

/** The system's own face, without the wide letter spacing Material gives running text. */
private val Type = Typography().run {
    copy(bodyLarge = bodyLarge.copy(letterSpacing = 0.sp), bodyMedium = bodyMedium.copy(letterSpacing = 0.sp), bodySmall = bodySmall.copy(letterSpacing = 0.sp))
}

@Composable
fun AppTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, typography = Type, content = content)

@Composable
private fun Root(model: AppModel) {
    val holder = rememberSaveableStateHolder()
    val top = model.open[model.tab].orEmpty().lastOrNull()?.let(model.prices::offer)
    BackHandler(enabled = top != null || model.tab != Tab.Compare) { if (top != null) model.back() else model.tab = Tab.Compare }
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == model.tab,
                        // The tab already open goes back to its first screen.
                        onClick = { if (tab == model.tab) model.open[tab] = emptyList() else model.tab = tab },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(tab.words) },
                        colors = NavigationBarItemDefaults.colors(selectedTextColor = MaterialTheme.colorScheme.onSurface),
                    )
                }
            }
        },
    ) { room ->
        Box(Modifier.padding(bottom = room.calculateBottomPadding())) {
            // Each screen keeps its place in its list while another is open over it.
            holder.SaveableStateProvider("${model.tab}/${top?.id}") {
                when {
                    top != null -> OfferScreen(model, top)
                    model.tab == Tab.Compare -> CompareScreen(model)
                    model.tab == Tab.Cost -> CostScreen(model)
                    model.tab == Tab.Saved -> SavedScreen(model)
                    else -> AboutScreen(model)
                }
            }
        }
    }
}
