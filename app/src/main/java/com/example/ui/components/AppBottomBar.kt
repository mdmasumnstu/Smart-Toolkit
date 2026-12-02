package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.navigation.AppScreen
import com.example.ui.theme.VibrantCyan
import com.example.ui.theme.VibrantEmerald
import com.example.ui.theme.VibrantIndigo
import com.example.ui.theme.VibrantPink
import com.example.ui.theme.VibrantRose
import com.example.ui.theme.VibrantViolet

private data class BottomNavTab(
    val screen: AppScreen,
    val title: String,
    val icon: ImageVector,
    val accentColor: Color
)

@Composable
fun AppBottomBar(
    currentScreen: AppScreen,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        BottomNavTab(AppScreen.HOME, "Home", Icons.Default.Home, VibrantIndigo),
        BottomNavTab(AppScreen.HISTORY, "History", Icons.Default.History, VibrantViolet),
        BottomNavTab(AppScreen.FAVORITES, "Favorites", Icons.Default.Favorite, VibrantRose),
        BottomNavTab(AppScreen.MY_QR, "My QR", Icons.Default.Person, VibrantEmerald)
    )

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            VibrantIndigo.copy(alpha = 0.55f),
                            VibrantViolet.copy(alpha = 0.55f),
                            VibrantPink.copy(alpha = 0.55f),
                            VibrantCyan.copy(alpha = 0.55f)
                        )
                    )
                )
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 0.dp,
            modifier = Modifier.testTag("app_bottom_bar")
        ) {
            items.forEach { tab ->
                val isSelected = currentScreen == tab.screen
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onNavigate(tab.screen) },
                    icon = { Icon(tab.icon, contentDescription = tab.title) },
                    label = {
                        Text(
                            text = tab.title,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = tab.accentColor,
                        selectedTextColor = tab.accentColor,
                        indicatorColor = tab.accentColor.copy(alpha = 0.16f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("bottom_nav_${tab.screen.name.lowercase()}")
                )
            }
        }
    }
}
