package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Portrait
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.navigation.AppScreen
import com.example.ui.theme.BluePrimary
import com.example.ui.theme.VibrantAmber
import com.example.ui.theme.VibrantCyan
import com.example.ui.theme.VibrantEmerald
import com.example.ui.theme.VibrantIndigo
import com.example.ui.theme.VibrantPink
import com.example.ui.theme.VibrantRose
import com.example.ui.theme.VibrantTeal
import com.example.ui.theme.VibrantViolet

private data class DrawerNavItem(
    val screen: AppScreen,
    val title: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun AppDrawer(
    currentScreen: AppScreen,
    onNavigate: (AppScreen) -> Unit,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.width(304.dp),
        drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            // Colorful Gradient Drawer Header Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(BluePrimary, VibrantViolet, VibrantPink)
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.22f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = "Smart Toolkit",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "QR, PDF & Offline Studio",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val items = listOf(
                DrawerNavItem(AppScreen.HOME, "Home", Icons.Default.Home, VibrantIndigo),
                DrawerNavItem(AppScreen.HISTORY, "History", Icons.Default.History, VibrantViolet),
                DrawerNavItem(AppScreen.FAVORITES, "Favorites", Icons.Default.Favorite, VibrantRose),
                DrawerNavItem(AppScreen.CREATE_QR, "Create QR & Barcode", Icons.Default.AutoAwesome, VibrantPink),
                DrawerNavItem(AppScreen.PDF_STUDIO, "PDF & Document Studio", Icons.Default.PictureAsPdf, Color(0xFFDC2626)),
                DrawerNavItem(AppScreen.OFFLINE_TOOLS, "Offline Toolkit", Icons.Default.OfflineBolt, VibrantCyan),
                DrawerNavItem(AppScreen.ID_PHOTO_MAKER, "ID Photo Maker", Icons.Default.Portrait, VibrantAmber),
                DrawerNavItem(AppScreen.MY_QR, "My QR", Icons.Default.Person, VibrantEmerald),
                DrawerNavItem(AppScreen.SETTINGS, "Settings", Icons.Default.Settings, VibrantTeal)
            )

            items.forEach { item ->
                val isSelected = currentScreen == item.screen
                NavigationDrawerItem(
                    label = { Text(item.title, fontWeight = FontWeight.SemiBold) },
                    icon = {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    item.accent.copy(alpha = if (isSelected) 0.22f else 0.14f),
                                    RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = item.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    selected = isSelected,
                    onClick = {
                        onCloseDrawer()
                        onNavigate(item.screen)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = item.accent.copy(alpha = 0.14f),
                        selectedIconColor = item.accent,
                        selectedTextColor = item.accent
                    ),
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .testTag("drawer_item_${item.screen.name.lowercase()}")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Spacer(modifier = Modifier.weight(1f, fill = false))

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            Text(
                text = "Version 1.0.0 • Offline Studio",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
            )
        }
    }
}
