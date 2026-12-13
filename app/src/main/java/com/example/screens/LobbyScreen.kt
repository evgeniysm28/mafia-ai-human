package com.example.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.L
import com.example.viewmodel.MafiaViewModel

/** Лобби: люди в комнате, ссылка и не игровой чат, чтобы не скучать, пока думают ИИ. */
@Composable
fun LobbyScreen(viewModel: MafiaViewModel) {
    val on by viewModel.serverOn.collectAsState()
    val url by viewModel.serverUrl.collectAsState()
    val msg by viewModel.serverMsg.collectAsState()
    val humans by viewModel.humans.collectAsState()
    val lobby by viewModel.lobby.collectAsState()
    val ctx = LocalContext.current
    var chat by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF12101c))
            .padding(horizontal = 12.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            color = Color(0xFF1c1830),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF322b58)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = L.t("srv_title") + " · " + if (on) L.t("srv_running") else L.t("srv_stopped"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFe8e4f7),
                        modifier = Modifier.weight(1f)
                    )
                    Text(text = "🧑 " + humans.size, fontSize = 13.sp, color = Color(0xFF8fd3b0))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.startServer() },
                        enabled = !on,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8fd3b0))
                    ) { Text(L.t("srv_start"), color = Color(0xFF1a1530), fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = { viewModel.stopServer() }, enabled = on) {
                        Text(L.t("srv_stop"), color = Color(0xFFf48fb8), fontSize = 12.sp)
                    }
                }
                if (msg.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = msg, fontSize = 12.sp, color = Color(0xFF8f89b0))
                }
                if (on && url.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = L.t("srv_room") + ": " + viewModel.room, fontSize = 13.sp, color = Color(0xFFb9a7f5), fontWeight = FontWeight.Bold)
                    Text(text = url, fontSize = 13.sp, color = Color(0xFFe8e4f7))
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("link", url))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFb9a7f5))
                        ) { Text(L.t("srv_copy"), color = Color(0xFF1a1530), fontSize = 12.sp) }
                        OutlinedButton(onClick = {
                            val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_TEXT, url)
                            }
                            try { ctx.startActivity(android.content.Intent.createChooser(send, L.t("srv_share"))) } catch (e: Exception) { }
                        }) { Text(L.t("srv_share"), color = Color(0xFFe8e4f7), fontSize = 12.sp) }
                    }
                }
                if (humans.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = humans.joinToString(", ") { h ->
                            h.name + if (h.seat >= 0) " (" + viewModel.roleLabel(h.roleId) + ")" else ""
                        },
                        fontSize = 12.sp,
                        color = Color(0xFF8ec5f2)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            if (lobby.isEmpty()) {
                item { Text(text = L.t("lobby_empty"), fontSize = 13.sp, color = Color(0xFF8f89b0)) }
            } else {
                items(lobby) { line ->
                    val mine = line.mine
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (mine) Color(0xFF2a2350) else Color(0xFF241f3d),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFF322b58))
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = (if (line.who.isBlank()) "" else line.who + " · ") + line.at,
                                    fontSize = 10.sp,
                                    color = if (mine) Color(0xFF8fd3b0) else Color(0xFF8f89b0)
                                )
                                Text(text = line.text, fontSize = 13.sp, color = Color(0xFFe8e4f7))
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
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFb9a7f5))
            ) { Text("➤", color = Color(0xFF1a1530), fontWeight = FontWeight.Bold) }
        }
    }
}
