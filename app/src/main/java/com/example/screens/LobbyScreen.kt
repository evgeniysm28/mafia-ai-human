package com.example.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.L
import com.example.viewmodel.MafiaViewModel

/**
 * Лобби: три вкладки вместо одной кучи —
 * «Комната» (сервер и ссылка), «ИИ-игроки» (состав и модели), «Чат людей» (болталка и голос).
 */
@Composable
fun LobbyScreen(viewModel: MafiaViewModel) {
    val on by viewModel.serverOn.collectAsState()
    val humans by viewModel.humans.collectAsState()
    var tab by remember { mutableStateOf("room") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BG)
            .padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = L.t("lobby"),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TX,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = (if (on) "🟢 " + L.t("srv_running") else "⚪ " + L.t("srv_stopped")) + " · 🧑 " + humans.size,
                fontSize = 12.sp,
                color = if (on) MINT else MUT
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            SectionButton(L.t("lobby_room_tab"), tab == "room", Modifier.weight(1f)) { tab = "room" }
            SectionButton(L.t("lobby_players_tab"), tab == "pl", Modifier.weight(1f)) { tab = "pl" }
            SectionButton(L.t("lobby_chat_tab"), tab == "chat", Modifier.weight(1f)) { tab = "chat" }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                "room" -> LobbyRoomTab(viewModel)
                "pl" -> PlayersScreen(viewModel)
                else -> LobbyChatTab(viewModel)
            }
        }
    }
}

/** Комната: сервер, случайная ссылка, подключение людей и запуск партии. */
@Composable
fun LobbyRoomTab(viewModel: MafiaViewModel) {
    val on by viewModel.serverOn.collectAsState()
    val url by viewModel.serverUrl.collectAsState()
    val msg by viewModel.serverMsg.collectAsState()
    val port by viewModel.serverPort.collectAsState()
    val humans by viewModel.humans.collectAsState()
    val humansPlay by viewModel.humansPlay.collectAsState()
    val roster by viewModel.roster.collectAsState()
    val running by viewModel.gameRunning.collectAsState()

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SCard(L.t("srv_title")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        LField(L.t("srv_port"), port, { viewModel.serverPort.value = it; viewModel.saveSettings() })
                    }
                    Text(
                        text = if (on) "🟢 " + L.t("srv_running") else "⚪ " + L.t("srv_stopped"),
                        fontSize = 12.sp,
                        color = if (on) MINT else MUT
                    )
                }
                Text(text = "👤 " + L.t("me_nick") + ": " + viewModel.nick, fontSize = 12.sp, color = LAV)
                BtnRow(spacing = 8.dp) {
                    Button(
                        onClick = { viewModel.startServer() },
                        enabled = !on,
                        colors = ButtonDefaults.buttonColors(containerColor = MINT)
                    ) {
                        Text(L.t("srv_start"), color = Color(0xFF1a1530), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { viewModel.stopServer() }, enabled = on) {
                        Text(L.t("srv_stop"), color = ROSE, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { viewModel.newRoomLink() }) {
                        Text(L.t("srv_new_link"), color = TX, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
                if (msg.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = msg, fontSize = 12.sp, color = MUT)
                }
            }
        }

        item {
            SCard(L.t("srv_link")) {
                if (on && url.isNotBlank()) {
                    Text(
                        text = L.t("srv_room") + ": " + viewModel.room,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = LAV
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = url, fontSize = 13.sp, color = TX)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = L.t("srv_link_hint"), fontSize = 11.sp, color = MUT)
                    Spacer(modifier = Modifier.height(8.dp))
                    CopyShareRow(url)
                } else {
                    Text(text = L.t("srv_need_wifi"), fontSize = 12.sp, color = MUT)
                }
            }
        }

        item {
            SCard(L.t("lobby_start")) {
                Text(
                    text = L.t("lobby_ai_count") + roster.count { it.on },
                    fontSize = 13.sp,
                    color = TX
                )
                Text(text = L.t("lobby_start_sub"), fontSize = 11.sp, color = MUT)
                if (humans.isEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = L.t("lobby_room_hint"), fontSize = 11.sp, color = ROSE)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.startNewGame() },
                    enabled = !running,
                    colors = ButtonDefaults.buttonColors(containerColor = MINT)
                ) {
                    Text(L.t("lobby_start"), color = Color(0xFF1a1530), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false)
                }
            }
        }

        item {
            SCard(L.t("srv_humans") + ": " + humans.size) {
                if (humans.isEmpty()) {
                    Text(text = L.t("srv_nohumans"), fontSize = 12.sp, color = MUT)
                } else {
                    humans.forEach { h ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "🧑 " + h.name, fontSize = 13.sp, color = TX, modifier = Modifier.weight(1f))
                            Text(
                                text = if (h.seat >= 0) L.t("srv_seat") + (h.seat + 1) + " · " + viewModel.roleLabel(h.roleId) else L.t("srv_spectator"),
                                fontSize = 11.sp,
                                color = MUT
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                FlagRow(L.t("srv_humans_play"), humansPlay == "1") {
                    viewModel.humansPlay.value = if (it) "1" else "0"
                    viewModel.saveSettings()
                }
            }
        }
    }
}

/** Не игровой чат людей: чтобы не скучать, пока ИИ думают. Плюс подсказка про голос. */
@Composable
fun LobbyChatTab(viewModel: MafiaViewModel) {
    val lobby by viewModel.lobby.collectAsState()
    var chat by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = CARD,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, LINE),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = L.t("lobby_voice"),
                fontSize = 11.sp,
                color = MINT,
                modifier = Modifier.padding(12.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            if (lobby.isEmpty()) {
                item { Text(text = L.t("lobby_empty"), fontSize = 13.sp, color = MUT) }
            } else {
                items(lobby) { line ->
                    val mine = line.mine
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (mine) Color(0xFF2a2350) else CARD2,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, LINE)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = (if (line.who.isBlank()) "" else line.who + " · ") + line.at,
                                    fontSize = 10.sp,
                                    color = if (mine) MINT else MUT
                                )
                                Text(text = line.text, fontSize = 13.sp, color = TX)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = chat,
                    onValueChange = { chat = it },
                    placeholder = { Text(L.t("lobby_placeholder"), fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            Button(
                onClick = { viewModel.sendLobby(chat.trim()); chat = "" },
                colors = ButtonDefaults.buttonColors(containerColor = LAV)
            ) { Text("➤", color = Color(0xFF1a1530), fontWeight = FontWeight.Bold) }
        }
    }
}
