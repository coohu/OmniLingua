package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.localization.LocaleStrings
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: MainViewModel = viewModel()
                val currentScreen by viewModel.currentScreen.collectAsState()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.systemBars, // edge-to-edge safe area
                    bottomBar = {
                        BottomNavBar(
                            currentScreen = currentScreen,
                            viewModel = viewModel,
                            onTabSelected = { viewModel.navigateTo(it) }
                        )
                    }
                ) { innerPadding ->
                    BoxWithPadding(
                        currentScreen = currentScreen,
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun BoxWithPadding(
    currentScreen: AppScreen,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxSize()) {
        when (currentScreen) {
            AppScreen.CHAT -> ChatScreen(viewModel = viewModel)
            AppScreen.FLASHCARDS -> FlashcardsScreen(viewModel = viewModel)
            AppScreen.REPORTS -> ReportsScreen(viewModel = viewModel)
            AppScreen.SETTINGS -> SettingsScreen(viewModel = viewModel)
            AppScreen.SESSION_HISTORY -> HistoryScreen(viewModel = viewModel)
        }
    }
}

@Composable
fun BottomNavBar(
    currentScreen: AppScreen,
    viewModel: MainViewModel,
    onTabSelected: (AppScreen) -> Unit
) {
    val uiLanguage by viewModel.uiLanguage.collectAsState()
    val strings = LocaleStrings.get(uiLanguage)

    NavigationBar(
        containerColor = Color(0xFF0F172A), // Slate 900
        contentColor = Color(0xFF94A3B8)
    ) {
        val items = listOf(
            NavigationItem(AppScreen.CHAT, Icons.Filled.Forum, Icons.Outlined.Forum, strings.tabChat, "nav_chat"),
            NavigationItem(AppScreen.FLASHCARDS, Icons.Filled.Book, Icons.Outlined.Book, strings.tabVocab, "nav_vocab"),
            NavigationItem(AppScreen.REPORTS, Icons.Filled.Assessment, Icons.Outlined.Assessment, strings.tabReports, "nav_reports"),
            NavigationItem(AppScreen.SESSION_HISTORY, Icons.Filled.History, Icons.Outlined.History, strings.tabSessions, "nav_sessions"),
            NavigationItem(AppScreen.SETTINGS, Icons.Filled.Settings, Icons.Outlined.Settings, strings.tabSettings, "nav_settings")
        )

        items.forEach { item ->
            val isSelected = currentScreen == item.screen
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(item.screen) },
                icon = {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label
                    )
                },
                label = { Text(item.label, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = Color.White,
                    unselectedIconColor = Color(0xFF64748B),
                    unselectedTextColor = Color(0xFF64748B),
                    indicatorColor = Color(0xFF1E293B) // beautiful M3 pill selector background
                ),
                modifier = Modifier.testTag(item.testTag)
            )
        }
    }
}

data class NavigationItem(
    val screen: AppScreen,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
    val testTag: String
)
