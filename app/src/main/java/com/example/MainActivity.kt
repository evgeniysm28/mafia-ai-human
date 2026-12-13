package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.L
import com.example.screens.BtnRow
import com.example.screens.ChatScreen
import com.example.screens.LobbyScreen
import com.example.screens.MindScreen
import com.example.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MafiaViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MafiaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MafiaAppRoot(viewModel)
            }
        }
    }
}

private const val TAB_CHAT = "chat"
private const val TAB_LOBBY = "lobby"
private const val TAB_MIND = "mind"
private const val TAB_SETTINGS = "api"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MafiaAppRoot(viewModel: MafiaViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val gameRunning by viewModel.gameRunning.collectAsState()
    val gamePaused by viewModel.gamePaused.collectAsState()
    val statusText by viewModel.statusText.collectAsState()
    val players by viewModel.activePlayers.collectAsState()
    val viewer by viewModel.selectedViewer.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column(modifier = Modifier.background(Color(0xFF12101c))) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp)
                        .statusBarsPadding(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L.t("app"),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFe8e4f7),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                BtnRow(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    spacing = 6.dp
                ) {
                    Button(
                        onClick = {
                            if (gamePaused) viewModel.resumeAfterError() else viewModel.startNewGame()
                        },
                        enabled = !gameRunning,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8fd3b0)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(L.t("btn_start"), color = Color(0xFF1a1530), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = { viewModel.pauseGame() },
                        enabled = gameRunning && !gamePaused,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF241f3d)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(L.t("btn_pause"), color = Color(0xFFe8e4f7), maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = { viewModel.resumeAfterError() },
                        enabled = gameRunning && gamePaused,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2a2350)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("▶", color = Color(0xFF8fd3b0), maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = { viewModel.stopGame() },
                        enabled = gameRunning,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFf48fb8)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("■", color = Color(0xFF1a1530), fontWeight = FontWeight.Bold)
                    }
                }

                if (currentTab == TAB_CHAT) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        var viewerExp by remember { mutableStateOf(false) }
                        val label = when (viewer) {
                            "all" -> L.t("viewer_all")
                            "pub" -> L.t("viewer_pub")
                            else -> {
                                val id = viewer.toIntOrNull()
                                val p = players.find { it.id == id }
                                if (p != null) L.t("viewer_as") + p.name else L.t("viewer_all")
                            }
                        }
                        ExposedDropdownMenuBox(
                            expanded = viewerExp,
                            onExpandedChange = { viewerExp = !viewerExp },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = label,
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.fillMaxWidth().menuAnchor(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(expanded = viewerExp, onDismissRequest = { viewerExp = false }) {
                                DropdownMenuItem(text = { Text(L.t("viewer_all")) }, onClick = { viewModel.setViewer("all"); viewerExp = false })
                                DropdownMenuItem(text = { Text(L.t("viewer_pub")) }, onClick = { viewModel.setViewer("pub"); viewerExp = false })
                                players.forEach { p ->
                                    DropdownMenuItem(text = { Text(L.t("viewer_as") + p.name) }, onClick = { viewModel.setViewer(p.id.toString()); viewerExp = false })
                                }
                            }
                        }
                    }
                }

                if (statusText.isNotBlank()) {
                    Text(
                        text = statusText,
                        fontSize = 13.sp,
                        color = Color(0xFFb9a7f5),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF181428),
                modifier = Modifier.navigationBarsPadding()
            ) {
                NavItem(currentTab == TAB_CHAT, "💬", L.t("tab_chat")) { viewModel.setTab(TAB_CHAT) }
                NavItem(currentTab == TAB_LOBBY, "🌐", L.t("lobby")) { viewModel.setTab(TAB_LOBBY) }
                NavItem(currentTab == TAB_MIND, "🧠", L.t("tab_mind")) { viewModel.setTab(TAB_MIND) }
                NavItem(currentTab == TAB_SETTINGS, "⚙️", L.t("tab_settings")) { viewModel.setTab(TAB_SETTINGS) }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (currentTab) {
                TAB_CHAT -> ChatScreen(viewModel)
                TAB_LOBBY -> LobbyScreen(viewModel)
                TAB_MIND -> MindScreen(viewModel)
                TAB_SETTINGS -> SettingsScreen(viewModel)
                else -> ChatScreen(viewModel)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavItem(
    selected: Boolean,
    icon: String,
    label: String,
    onClick: () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Text(icon, fontSize = 19.sp) },
        label = { Text(label, fontSize = 10.sp, maxLines = 1, softWrap = false) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Color(0xFFb9a7f5),
            selectedTextColor = Color(0xFFb9a7f5),
            unselectedIconColor = Color(0xFF8f89b0),
            unselectedTextColor = Color(0xFF8f89b0),
            indicatorColor = Color(0xFF2a2350)
        )
    )
}
