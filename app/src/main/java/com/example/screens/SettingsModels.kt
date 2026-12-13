package com.example.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.L
import com.example.viewmodel.MafiaViewModel

/**
 * Модели: единый список всех моделей с подписью, у какого провайдера она есть.
 * ☆ — основная, ☐ — в пул для раздачи, ⇄ — перенести к другому провайдеру, ✕ — скрыть.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsSection(viewModel: MafiaViewModel, langTick: String) {
    val providers by viewModel.providers.collectAsState()
    val mainModel by viewModel.mainModel.collectAsState()
    val pool by viewModel.pool.collectAsState()
    val filter by viewModel.modelFilter.collectAsState()

    val mainLabel = providers.flatMap { p ->
        (p.fetched + p.custom).distinct().filter { !p.hidden.contains(it) }.map { p.name to "${p.id}|$it" }
    }.firstOrNull { it.second == mainModel }?.first

    PagerList(
        header = {
            SCard(L.t("menu_models")) {
                Text(
                    text = if (mainModel.isNotBlank()) L.t("model_main") + (mainLabel ?: "") else L.t("model_main_none"),
                    fontSize = 13.sp,
                    color = if (mainModel.isNotBlank()) MINT else ROSE
                )
                Spacer(modifier = Modifier.height(8.dp))
                LField(L.t("model_search"), filter, { viewModel.modelFilter.value = it })
                Text(
                    text = "☆ " + L.t("model_main") + " · ☐ " + L.t("model_pool") + " · ⇄ " + L.t("model_move") + " · ✕ " + L.t("model_hide"),
                    fontSize = 11.sp,
                    color = MUT
                )
            }
        },
        rows = providers.flatMap { p ->
            (p.fetched + p.custom).distinct()
                .filter { !p.hidden.contains(it) }
                .filter { filter.isBlank() || it.lowercase().contains(filter.lowercase()) }
                .map { Triple(p, it, "${p.id}|$it") }
        },
        rowKey = { it.third },
        rowContent = { pair ->
            val provider = pair.first
            val model = pair.second
            val ref = pair.third
            val isMain = mainModel == ref
            val inPool = pool.contains(ref)

            Surface(color = CARD2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(text = model, fontSize = 13.sp, color = TX)
                    Text(text = L.t("model_from") + ": " + provider.name, fontSize = 11.sp, color = MUT)
                    Spacer(modifier = Modifier.height(6.dp))
                    BtnRow(spacing = 6.dp) {
                        Button(
                            onClick = { viewModel.setMainModel(ref) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (isMain) LAV else CARD)
                        ) { Text(if (isMain) "★" else "☆", color = if (isMain) Color(0xFF1a1530) else TX) }

                        Button(
                            onClick = { viewModel.togglePoolModel(ref) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (inPool) MINT else CARD)
                        ) { Text(if (inPool) "☑" else "☐", color = if (inPool) Color(0xFF1a1530) else TX) }

                        Button(
                            onClick = { viewModel.hideModel(provider.id, model) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CARD)
                        ) { Text("✕", color = ROSE) }

                        if (providers.size > 1) {
                            var moveOpen by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(expanded = moveOpen, onExpandedChange = { moveOpen = !moveOpen }) {
                                OutlinedTextField(
                                    value = "⇄",
                                    onValueChange = {},
                                    readOnly = true,
                                    modifier = Modifier.width(76.dp).menuAnchor(),
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = moveOpen) },
                                    textStyle = TextStyle(fontSize = 13.sp, color = TX),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                ExposedDropdownMenu(expanded = moveOpen, onDismissRequest = { moveOpen = false }) {
                                    providers.filter { it.id != provider.id }.forEach { target ->
                                        DropdownMenuItem(
                                            text = { Text(target.name) },
                                            onClick = { viewModel.moveModelToProvider(model, target.id); moveOpen = false }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        emptyText = L.t("model_none")
    )
}
