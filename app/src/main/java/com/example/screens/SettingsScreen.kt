package com.example.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.game.L
import com.example.game.Roles
import com.example.viewmodel.MafiaViewModel

/**
 * Меню настроек: список разделов, каждый открывается отдельным экраном.
 * Так провайдеры, модели, партия, язык и сеть не свалены в одну «корзину».
 */
@Composable
fun SettingsScreen(viewModel: MafiaViewModel) {
    val lang by viewModel.lang.collectAsState()
    val screen by viewModel.settingsScreen.collectAsState()
    val tick = lang
    val back: () -> Unit = { viewModel.setSettingsScreen("menu") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BG)
            .padding(horizontal = 12.dp)
    ) {
        when (screen) {
            "prov" -> SubScreen(L.t("menu_providers"), back) { ProvidersSection(viewModel, tick) }
            "models" -> SubScreen(L.t("menu_models"), back) { ModelsSection(viewModel, tick) }
            "party" -> SubScreen(L.t("menu_party"), back) { PartySection(viewModel, tick) }
            "lang" -> SubScreen(L.t("menu_lang"), back) { LangSection(viewModel, tick) }
            "me" -> SubScreen(L.t("me_title"), back) { NickSection(viewModel, tick) }
            "roles" -> SubScreen(L.t("menu_roles"), back) { RolesScreen(viewModel) }
            "net" -> SubScreen(L.t("menu_net"), back) { NetSection(viewModel, tick) }
            "diag" -> SubScreen(L.t("menu_diag"), back) { DiagSection(viewModel, tick) }
            else -> SettingsMenu(viewModel, tick)
        }
    }
}

/** Подэкран настроек: шапка с «Назад» + содержимое на всю высоту. */
@Composable
fun SubScreen(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    ScreenHeader(title, onBack)
    Box(modifier = Modifier.fillMaxSize()) { content() }
}

@Composable
fun SettingsMenu(viewModel: MafiaViewModel, tick: String) {
    val providers by viewModel.providers.collectAsState()
    val mainModel by viewModel.mainModel.collectAsState()
    val lang by viewModel.lang.collectAsState()
    val dist by viewModel.dist.collectAsState()
    val on by viewModel.serverOn.collectAsState()
    val humans by viewModel.humans.collectAsState()
    val diag by viewModel.diagLogs.collectAsState()
    val roster by viewModel.roster.collectAsState()

    val mainLabel = providers.flatMap { p ->
        (p.fetched + p.custom).distinct().map { "${p.id}|$it" to p.name }
    }.firstOrNull { it.first == mainModel }?.second

    val distLabel = when (dist) {
        "madness" -> L.t("dist_madness")
        "manual" -> L.t("dist_manual")
        else -> L.t("dist_balanced")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            MenuRow(
                icon = "👤",
                title = L.t("menu_me"),
                subtitle = viewModel.nick + " · " + L.t("menu_me_sub")
            ) { viewModel.setSettingsScreen("me") }
        }
        item {
            MenuRow(
                icon = "🔌",
                title = L.t("menu_providers"),
                subtitle = providers.size.toString() + " · " + L.t("menu_providers_sub")
            ) { viewModel.setSettingsScreen("prov") }
        }
        item {
            MenuRow(
                icon = "🤖",
                title = L.t("menu_models"),
                subtitle = (if (mainModel.isNotBlank()) L.t("model_main") + (mainLabel ?: "") + " · " else "") + L.t("menu_models_sub")
            ) { viewModel.setSettingsScreen("models") }
        }
        item {
            MenuRow(
                icon = "⚙️",
                title = L.t("menu_party"),
                subtitle = distLabel + " · " + L.t("menu_party_sub")
            ) { viewModel.setSettingsScreen("party") }
        }
        item {
            MenuRow(
                icon = "🎭",
                title = L.t("menu_roles"),
                subtitle = Roles.all.size.toString() + " · " + L.t("menu_roles_sub")
            ) { viewModel.setSettingsScreen("roles") }
        }
        item {
            MenuRow(
                icon = "🌍",
                title = L.t("menu_lang"),
                subtitle = L.langLabel(lang) + " · " + L.t("menu_lang_sub")
            ) { viewModel.setSettingsScreen("lang") }
        }
        item {
            MenuRow(
                icon = "🌐",
                title = L.t("menu_net"),
                subtitle = (if (on) "🟢 " + L.t("srv_running") else "⚪ " + L.t("srv_stopped")) + " · " + L.t("srv_humans") + ": " + humans.size
            ) { viewModel.setSettingsScreen("net") }
        }
        item {
            MenuRow(
                icon = "🩺",
                title = L.t("menu_diag"),
                subtitle = diag.size.toString() + " · " + L.t("menu_diag_sub")
            ) { viewModel.setSettingsScreen("diag") }
        }
        item {
            MenuRow(
                icon = "🎮",
                title = L.t("lobby_start"),
                subtitle = L.t("lobby_ai_count") + roster.count { it.on }
            ) { viewModel.setTab("lobby") }
        }
    }
}
