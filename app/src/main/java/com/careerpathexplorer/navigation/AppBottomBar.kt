package com.careerpathexplorer.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import com.careerpathexplorer.ui.components.TestTags

data class TopLevelTab(val route: String, val label: String, val icon: ImageVector)

val TopLevelTabs = listOf(
    TopLevelTab(Routes.HOME, "Home", Icons.Filled.Home),
    TopLevelTab(Routes.CAREERS, "Careers", Icons.Filled.Explore),
    TopLevelTab(Routes.FAVOURITES, "Favourites", Icons.Filled.Favorite),
    TopLevelTab(Routes.CHAT, "Assistant", Icons.Filled.Forum),
    TopLevelTab(Routes.PROFILE, "Profile", Icons.Filled.Person),
)

@Composable
fun AppBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        TopLevelTabs.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { onSelect(tab.route) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(tab.label) },
                modifier = Modifier.testTag(TestTags.tab(tab.route)),
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            )
        }
    }
}
