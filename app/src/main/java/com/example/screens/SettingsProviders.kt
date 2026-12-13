package com.example.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.L
import com.example.viewmodel.MafiaViewModel
import kotlinx.coroutines.launch

/** Провайдеры: выбор, добавление, удаление и поля одного провайдера. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvidersSection(viewModel: MafiaViewModel, langTick: String) {
    val providers by viewModel.providers.collectAsState()
    val curIdx by viewModel.curProvIdx.collectAsState()

    val current = providers.getOrNull(curIdx)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SCard(L.t("prov_list")) {
                if (current == null) {
                    Text("—", color = MUT)
                    return@SCard
                }
                var open by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = !open }) {
                    OutlinedTextField(
                        value = current.name + "  (" + L.t("prov_models_count") + (current.fetched + current.custom).distinct().size + ")",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        providers.forEachIndexed { i, p ->
                            DropdownMenuItem(text = { Text(p.name) }, onClick = { viewModel.selectProvider(i); open = false })
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                BtnRow(spacing = 8.dp) {
                    OutlinedButton(onClick = { viewModel.addProvider() }) {
                        Text(L.t("prov_add"), color = TX, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { viewModel.deleteCurrentProvider() }, enabled = providers.size > 1) {
                        Text(L.t("prov_del"), color = ROSE, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { viewModel.restoreHiddenModels() }) {
                        Text(L.t("prov_restore"), color = TX, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        if (current != null) {
            item { ProviderEditor(viewModel, langTick) }
            item { ProviderModelsCard(viewModel) }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

/** Поля выбранного провайдера. */
@Composable
fun ProviderEditor(viewModel: MafiaViewModel, langTick: String) {
    val providers by viewModel.providers.collectAsState()
    val curIdx by viewModel.curProvIdx.collectAsState()
    val current = providers.getOrNull(curIdx)

    if (current == null) return

    var name by remember(curIdx) { mutableStateOf(current.name) }
    var url by remember(curIdx) { mutableStateOf(current.url) }
    var key by remember(curIdx) { mutableStateOf(current.key) }
    var noTemp by remember(curIdx) { mutableStateOf(current.noTemp) }
    var noSys by remember(curIdx) { mutableStateOf(current.noSys) }
    var clearCache by remember(curIdx) { mutableStateOf(current.clearCache) }
    var mct by remember(curIdx) { mutableStateOf(current.mct) }

    SCard(current.name) {
        LField(L.t("prov_name"), name, { name = it; viewModel.updateCurrentProvider(name, url, key, noTemp, noSys, clearCache) })
        LField(L.t("prov_url"), url, { url = it; viewModel.updateCurrentProvider(name, url, key, noTemp, noSys, clearCache) })
        LField(L.t("prov_key"), key, { key = it; viewModel.updateCurrentProvider(name, url, key, noTemp, noSys, clearCache) }, password = true)

        FlagRow(L.t("prov_no_temp"), noTemp) { noTemp = it; viewModel.updateProviderFlags(noTemp, noSys, clearCache, mct) }
        FlagRow(L.t("prov_no_sys"), noSys) { noSys = it; viewModel.updateProviderFlags(noTemp, noSys, clearCache, mct) }
        FlagRow(L.t("prov_clear_cache"), clearCache) { clearCache = it; viewModel.updateProviderFlags(noTemp, noSys, clearCache, mct) }
        FlagRow(L.t("prov_mct"), mct) { mct = it; viewModel.updateProviderFlags(noTemp, noSys, clearCache, mct) }
    }
}

/** Загрузка списка моделей и ручное добавление. */
@Composable
fun ProviderModelsCard(viewModel: MafiaViewModel) {
    val status by viewModel.providerStatus.collectAsState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var manual by remember { mutableStateOf("") }
    SCard(L.t("set_models")) {
        Button(
            onClick = { scope.launch { viewModel.fetchModels() } },
            colors = ButtonDefaults.buttonColors(containerColor = LAV)
        ) {
            Text(L.t("prov_load"), color = Color(0xFF1a1530), fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        if (status.isNotBlank()) Text(text = status, fontSize = 13.sp, color = MINT)
        Spacer(modifier = Modifier.height(8.dp))
        LField(L.t("model_add_manual"), manual, { manual = it })
        Button(onClick = { viewModel.addCustomModel(manual.trim()); manual = "" }) {
            Text(L.t("model_add"), color = Color(0xFF1a1530))
        }
    }
}

private val scopeLine = BorderStroke(1.dp, LINE)
