package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.game.L
import com.example.screens.ChatScreen
import com.example.screens.LobbyScreen
import com.example.screens.MindScreen
import com.example.screens.PlayersScreen
import com.example.screens.RolesScreen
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
                // Header Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .statusBarsPadding(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = L.t("app"),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFe8e4f7),
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        onClick = {
                            if (gamePaused) {
                                viewModel.resumeAfterError()
                            } else {
                                viewModel.startNewGame()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8fd3b0)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(if (gamePaused) L.t("btn_resume") else L.t("btn_start"), color = Color(0xFF1a1530), fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { viewModel.pauseGame() },
                        enabled = gameRunning,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF241f3d)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(if (gamePaused) "▶" else L.t("btn_pause"), color = Color(0xFFe8e4f7))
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

                // View Selector Bar
                if (currentTab == "chat") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        var viewerExp by remember { mutableStateOf(false) }
                        val label = when (viewer) {
                            "all" -> "👁 Зритель (вижу всё)"
                            "pub" -> "🏙 Только публичное"
                            else -> {
                                val id = viewer.toIntOrNull()
                                val p = players.find { it.id == id }
                                if (p != null) "🧠 Глазами: ${p.name}" else "👁 Зритель"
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
                            ExposedDropdownMenu(
                                expanded = viewerExp,
                                onDismissRequest = { viewerExp = false }
                            ) {
                                DropdownMenuItem(text = { Text("👁 Зритель (вижу всё)") }, onClick = { viewModel.setViewer("all"); viewerExp = false })
                                DropdownMenuItem(text = { Text("🏙 Только публичное") }, onClick = { viewModel.setViewer("pub"); viewerExp = false })
                                players.forEach { p ->
                                    DropdownMenuItem(text = { Text("🧠 Глазами: ${p.name}") }, onClick = { viewModel.setViewer(p.id.toString()); viewerExp = false })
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
                NavigationBarItem(
                    selected = currentTab == "chat",
                    onClick = { viewModel.setTab("chat") },
                    icon = { Text("💬", fontSize = 19.sp) },
                    label = { Text("Чат") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFb9a7f5),
                        selectedTextColor = Color(0xFFb9a7f5),
                        unselectedIconColor = Color(0xFF8f89b0),
                        unselectedTextColor = Color(0xFF8f89b0),
                        indicatorColor = Color(0xFF2a2350)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == "pl",
                    onClick = { viewModel.setTab("pl") },
                    icon = { Text("🎭", fontSize = 19.sp) },
                    label = { Text("Игроки") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFb9a7f5),
                        selectedTextColor = Color(0xFFb9a7f5),
                        unselectedIconColor = Color(0xFF8f89b0),
                        unselectedTextColor = Color(0xFF8f89b0),
                        indicatorColor = Color(0xFF2a2350)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == "mind",
                    onClick = { viewModel.setTab("mind") },
                    icon = { Text("🧠", fontSize = 19.sp) },
                    label = { Text("Разум") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFb9a7f5),
                        selectedTextColor = Color(0xFFb9a7f5),
                        unselectedIconColor = Color(0xFF8f89b0),
                        unselectedTextColor = Color(0xFF8f89b0),
                        indicatorColor = Color(0xFF2a2350)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == "roles",
                    onClick = { viewModel.setTab("roles") },
                    icon = { Text("🎭", fontSize = 19.sp) },
                    label = { Text(L.t("tab_roles"), fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFb9a7f5),
                        selectedTextColor = Color(0xFFb9a7f5),
                        unselectedIconColor = Color(0xFF8f89b0),
                        unselectedTextColor = Color(0xFF8f89b0),
                        indicatorColor = Color(0xFF2a2350)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == "lobby",
                    onClick = { viewModel.setTab("lobby") },
                    icon = { Text("🌐", fontSize = 19.sp) },
                    label = { Text(L.t("lobby"), fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFb9a7f5),
                        selectedTextColor = Color(0xFFb9a7f5),
                        unselectedIconColor = Color(0xFF8f89b0),
                        unselectedTextColor = Color(0xFF8f89b0),
                        indicatorColor = Color(0xFF2a2350)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == "api",
                    onClick = { viewModel.setTab("api") },
                    icon = { Text("⚙️", fontSize = 19.sp) },
                    label = { Text(L.t("tab_settings"), fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFFb9a7f5),
                        selectedTextColor = Color(0xFFb9a7f5),
                        unselectedIconColor = Color(0xFF8f89b0),
                        unselectedTextColor = Color(0xFF8f89b0),
                        indicatorColor = Color(0xFF2a2350)
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (currentTab) {
                "chat" -> ChatScreen(viewModel)
                "pl" -> PlayersScreen(viewModel)
                "mind" -> MindScreen(viewModel)
                "roles" -> RolesScreen(viewModel)
                "lobby" -> LobbyScreen(viewModel)
                "api" -> SettingsScreen(viewModel)
            }
        }
    }
}
