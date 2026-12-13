package com.example.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.L
import com.example.viewmodel.MafiaViewModel

/** Сеть: порт, запуск сервера, ссылка для людей, флаг «люди играют». */
@Composable
fun NetSection(viewModel: MafiaViewModel, langTick: String) {
    val on by viewModel.serverOn.collectAsState()
    val url by viewModel.serverUrl.collectAsState()
    val msg by viewModel.serverMsg.collectAsState()
    val port by viewModel.serverPort.collectAsState()
    val humans by viewModel.humans.collectAsState()
    val humansPlay by viewModel.humansPlay.collectAsState()
    val publicUrl by viewModel.publicUrl.collectAsState()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SCard(L.t("srv_title")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { LField(L.t("srv_port"), port, { viewModel.serverPort.value = it; viewModel.saveSettings() }) }
                    Text(
                        text = if (on) "🟢 " + L.t("srv_running") else "⚪ " + L.t("srv_stopped"),
                        fontSize = 12.sp,
                        color = if (on) MINT else MUT
                    )
                }
                BtnRow(spacing = 8.dp) {
                    Button(
                        onClick = { viewModel.startServer() },
                        enabled = !on,
                        colors = ButtonDefaults.buttonColors(containerColor = MINT)
                    ) { Text(L.t("srv_start"), color = Color(0xFF1a1530), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                    OutlinedButton(onClick = { viewModel.stopServer() }, enabled = on) {
                        Text(L.t("srv_stop"), color = ROSE, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { viewModel.newRoomLink() }, enabled = on) {
                        Text(L.t("srv_new_link"), color = TX, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
                if (msg.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = msg, fontSize = 12.sp, color = MUT)
                }
                if (on && url.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = L.t("srv_room") + ": " + viewModel.room, fontSize = 13.sp, color = LAV, fontWeight = FontWeight.Bold)
                    Text(text = url, fontSize = 13.sp, color = TX)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = L.t("srv_link_hint"), fontSize = 11.sp, color = MUT)
                    Spacer(modifier = Modifier.height(8.dp))
                    CopyShareRow(url)
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlagRow(L.t("srv_humans_play"), humansPlay == "1") {
                    viewModel.humansPlay.value = if (it) "1" else "0"
                    viewModel.saveSettings()
                }
            }
        }

        item {
            SCard(L.t("pub_title")) {
                LField(L.t("pub_field"), publicUrl, { viewModel.setPublicUrl(it) })
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = L.t("pub_hint"), fontSize = 11.sp, color = MUT)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = L.t("pub_note"), fontSize = 11.sp, color = MUT)
                if (publicUrl.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "🌍 " + publicUrl + "/room/" + viewModel.room,
                        fontSize = 12.sp,
                        color = MINT
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CopyShareRow(publicUrl + "/room/" + viewModel.room)
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = { viewModel.setPublicUrl("") }) {
                    Text(L.t("pub_clear"), color = ROSE, fontSize = 12.sp, maxLines = 1, softWrap = false)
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
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/** Журнал запросов: скорость ответа, токены и ошибки провайдера. */
@Composable
fun DiagSection(viewModel: MafiaViewModel, langTick: String) {
    val diag by viewModel.diagLogs.collectAsState()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SCard(L.t("diag_title")) {
                if (diag.isEmpty()) {
                    Text(text = L.t("diag_empty"), fontSize = 12.sp, color = MUT)
                } else {
                    val totalIn = diag.sumOf { it.pt ?: 0 }
                    val totalOut = diag.sumOf { it.ct ?: 0 }
                    Text(
                        text = L.t("diag_title") + ": " + diag.size + " · " + totalIn + " / " + totalOut,
                        fontSize = 12.sp,
                        color = MUT
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    diag.takeLast(14).reversed().forEach { d ->
                        val line = d.time + " " + (d.who ?: "") + " " +
                                (if (d.err != null) "❌ " + d.err
                                else "✓ " + (d.ms ?: 0) + " ms · " + (d.pt ?: 0) + "/" + (d.ct ?: 0) +
                                        (if (!d.fr.isNullOrBlank() && d.fr != "stop") " · " + d.fr else ""))
                        Text(text = line, fontSize = 11.sp, color = if (d.err != null) ROSE else TX)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = { viewModel.clearDiag() }) {
                    Text(L.t("diag_clear"), color = TX, fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
