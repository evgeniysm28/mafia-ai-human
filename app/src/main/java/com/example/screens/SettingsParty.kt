package com.example.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.L
import com.example.game.Roles
import com.example.viewmodel.MafiaViewModel

/** Ник игрока: как его видят люди в лобби и комнате. */
@Composable
fun NickSection(viewModel: MafiaViewModel, langTick: String) {
    val nick by viewModel.myNick.collectAsState()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SCard(L.t("me_title")) {
                LField(L.t("me_nick"), nick, { viewModel.setMyNick(it) })
                Text(text = L.t("me_hint"), fontSize = 11.sp, color = MUT)
                Text(
                    text = L.t("me_saved") + viewModel.nick,
                    fontSize = 12.sp,
                    color = MINT,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/** Язык интерфейса и партии. */
@Composable
fun LangSection(viewModel: MafiaViewModel, langTick: String) {
    val lang by viewModel.lang.collectAsState()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SCard(L.t("menu_lang")) {
                Dropdown(
                    label = L.t("menu_lang"),
                    value = L.langLabel(lang),
                    options = L.languages.map { it to L.langLabel(it) },
                    onPick = { viewModel.setLang(it) }
                )
                Text(
                    text = "🇷🇺 Русский · 🇺🇦 Українська · 🇬🇧 English",
                    fontSize = 11.sp,
                    color = MUT
                )
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/** Настройки партии: количество кругов, таймаут, раздача ролей, системный промпт. */
@Composable
fun PartySection(viewModel: MafiaViewModel, langTick: String) {
    val rounds by viewModel.rounds.collectAsState()
    val temp by viewModel.temp.collectAsState()
    val reveal by viewModel.reveal.collectAsState()
    val mode by viewModel.mode.collectAsState()
    val badges by viewModel.badges.collectAsState()
    val guess by viewModel.guess.collectAsState()
    val don by viewModel.donSetting.collectAsState()
    val think by viewModel.think.collectAsState()
    val blkCap by viewModel.blkCap.collectAsState()
    val blkInline by viewModel.blkInline.collectAsState()
    val tmo by viewModel.tmo.collectAsState()
    val maxTok by viewModel.maxTok.collectAsState()
    val showTh by viewModel.showTh.collectAsState()
    val sysOn by viewModel.sysOn.collectAsState()
    val sysP by viewModel.sysP.collectAsState()
    val dist by viewModel.dist.collectAsState()
    val picked by viewModel.pickedRoles.collectAsState()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SCard(L.t("party_dist") + " · " + Roles.all.size + " " + L.t("menu_roles").lowercase()) {
                Dropdown(
                    label = L.t("party_dist"),
                    value = when (dist) {
                        "madness" -> L.t("dist_madness")
                        "manual" -> L.t("dist_manual")
                        else -> L.t("dist_balanced")
                    },
                    options = listOf(
                        "balanced" to L.t("dist_balanced"),
                        "madness" to L.t("dist_madness"),
                        "manual" to L.t("dist_manual")
                    ),
                    onPick = { viewModel.setDist(it) }
                )
                if (dist == "madness") {
                    Text(text = L.t("party_madness_hint"), fontSize = 12.sp, color = ROSE)
                }
                if (dist == "manual") {
                    Text(text = L.t("party_roles_picked") + picked.size, fontSize = 12.sp, color = MINT)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.setSettingsScreen("roles") },
                    colors = ButtonDefaults.buttonColors(containerColor = LAV)
                ) {
                    Text(L.t("party_roles_pick"), color = Color(0xFF1a1530), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        item {
            SCard(L.t("menu_party")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { LField(L.t("party_rounds"), rounds, { viewModel.rounds.value = it; viewModel.saveSettings() }) }
                    Box(Modifier.weight(1f)) { LField(L.t("party_temp"), temp, { viewModel.temp.value = it; viewModel.saveSettings() }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        Dropdown(L.t("party_reveal"), if (reveal == "1") L.t("on") else L.t("off"),
                            listOf("1" to L.t("on"), "0" to L.t("off"))) { viewModel.reveal.value = it; viewModel.saveSettings() }
                    }
                    Box(Modifier.weight(1f)) {
                        Dropdown(L.t("party_mode"), if (mode == "now") L.t("on") else L.t("off"),
                            listOf("now" to L.t("on"), "step" to L.t("off"))) { viewModel.mode.value = it; viewModel.saveSettings() }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        Dropdown(L.t("party_badges"), if (badges == "1") L.t("on") else L.t("off"),
                            listOf("1" to L.t("on"), "0" to L.t("off"))) { viewModel.badges.value = it; viewModel.saveSettings() }
                    }
                    Box(Modifier.weight(1f)) {
                        Dropdown(L.t("party_guess"), if (guess == "1") L.t("on") else L.t("off"),
                            listOf("1" to L.t("on"), "0" to L.t("off"))) { viewModel.guess.value = it; viewModel.saveSettings() }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        Dropdown(L.t("party_don"), if (don == "1") L.t("on") else L.t("off"),
                            listOf("1" to L.t("on"), "0" to L.t("off"))) { viewModel.donSetting.value = it; viewModel.saveSettings() }
                    }
                    Box(Modifier.weight(1f)) {
                        Dropdown(L.t("party_think"), if (think == "1") L.t("on") else L.t("off"),
                            listOf("1" to L.t("on"), "0" to L.t("off"))) { viewModel.think.value = it; viewModel.saveSettings() }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { LField(L.t("party_blkcap"), blkCap, { viewModel.blkCap.value = it; viewModel.saveSettings() }) }
                    Box(Modifier.weight(1f)) { LField(L.t("party_blkinline"), blkInline, { viewModel.blkInline.value = it; viewModel.saveSettings() }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { LField(L.t("party_timeout"), tmo, { viewModel.tmo.value = it; viewModel.saveSettings() }) }
                    Box(Modifier.weight(1f)) { LField(L.t("party_maxtok"), maxTok, { viewModel.maxTok.value = it; viewModel.saveSettings() }) }
                }
                Dropdown(
                    label = L.t("party_showth"),
                    value = when (showTh) {
                        "fold" -> "fold"
                        "hide" -> L.t("off")
                        else -> L.t("on")
                    },
                    options = listOf("open" to L.t("on"), "fold" to "fold", "hide" to L.t("off")),
                    onPick = { viewModel.showTh.value = it; viewModel.saveSettings() }
                )
            }
        }

        item {
            SCard(L.t("party_sys")) {
                Dropdown(
                    label = L.t("party_sys_on"),
                    value = if (sysOn == "1") L.t("on") else L.t("off"),
                    options = listOf("1" to L.t("on"), "0" to L.t("off")),
                    onPick = { viewModel.sysOn.value = it; viewModel.saveSettings() }
                )
                OutlinedTextField(
                    value = sysP,
                    onValueChange = { viewModel.sysP.value = it; viewModel.saveSettings() },
                    placeholder = { Text("Например: отвечай только на русском", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
