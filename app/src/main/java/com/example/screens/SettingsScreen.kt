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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.MafiaViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MafiaViewModel) {
    val providers by viewModel.providers.collectAsState()
    val curIdx by viewModel.curProvIdx.collectAsState()
    val mainModel by viewModel.mainModel.collectAsState()
    val pool by viewModel.pool.collectAsState()
    val filter by viewModel.modelFilter.collectAsState()
    val provStatus by viewModel.providerStatus.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    val currentProv = providers.getOrNull(curIdx) ?: return

    var nameInput by remember(curIdx, providers) { mutableStateOf(currentProv.name) }
    var urlInput by remember(curIdx, providers) { mutableStateOf(currentProv.url) }
    var keyInput by remember(curIdx, providers) { mutableStateOf(currentProv.key) }
    var noTemp by remember(curIdx, providers) { mutableStateOf(currentProv.noTemp) }
    var noSys by remember(curIdx, providers) { mutableStateOf(currentProv.noSys) }
    var clearCache by remember(curIdx, providers) { mutableStateOf(currentProv.clearCache) }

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

    var manualModel by remember { mutableStateOf("") }

    fun updateProv() {
        viewModel.updateCurrentProvider(nameInput, urlInput, keyInput, noTemp, noSys, clearCache)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF12101c))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Game Settings Card
        item {
            Surface(
                color = Color(0xFF1c1830),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF322b58))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = "⚙️ Партия", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFe8e4f7))
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Кругов беседы", fontSize = 12.sp, color = Color(0xFF8f89b0))
                            OutlinedTextField(value = rounds, onValueChange = { viewModel.rounds.value = it; viewModel.saveSettings() }, singleLine = true, shape = RoundedCornerShape(12.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Температура", fontSize = 12.sp, color = Color(0xFF8f89b0))
                            OutlinedTextField(value = temp, onValueChange = { viewModel.temp.value = it; viewModel.saveSettings() }, singleLine = true, shape = RoundedCornerShape(12.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Роль погибших", fontSize = 12.sp, color = Color(0xFF8f89b0))
                            var exp by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = !exp }) {
                                OutlinedTextField(value = if (reveal == "1") "Показывать" else "Скрывать", onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor(), shape = RoundedCornerShape(12.dp))
                                ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                                    DropdownMenuItem(text = { Text("Показывать") }, onClick = { viewModel.reveal.value = "1"; viewModel.saveSettings(); exp = false })
                                    DropdownMenuItem(text = { Text("Скрывать") }, onClick = { viewModel.reveal.value = "0"; viewModel.saveSettings(); exp = false })
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Показ сообщений", fontSize = 12.sp, color = Color(0xFF8f89b0))
                            var exp by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = !exp }) {
                                OutlinedTextField(value = if (mode == "now") "Сразу" else "По ходам", onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor(), shape = RoundedCornerShape(12.dp))
                                ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                                    DropdownMenuItem(text = { Text("Сразу") }, onClick = { viewModel.mode.value = "now"; viewModel.saveSettings(); exp = false })
                                    DropdownMenuItem(text = { Text("По ходам") }, onClick = { viewModel.mode.value = "step"; viewModel.saveSettings(); exp = false })
                                }
                            }
                        }
                    }
                }
            }
        }

        // System Prompt Card
        item {
            Surface(
                color = Color(0xFF1c1830),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF322b58))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = "🧾 Системный промпт", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFe8e4f7))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = sysP,
                        onValueChange = { viewModel.sysP.value = it; viewModel.saveSettings() },
                        placeholder = { Text("Например: отвечай только на русском") },
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }

        // Providers Card
        item {
            Surface(
                color = Color(0xFF1c1830),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF322b58))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = "🔌 Провайдеры (OpenAI-совместимые)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFe8e4f7))
                    Spacer(modifier = Modifier.height(8.dp))

                    var provExp by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = provExp, onExpandedChange = { provExp = !provExp }) {
                        OutlinedTextField(value = currentProv.name, onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth().menuAnchor(), shape = RoundedCornerShape(12.dp))
                        ExposedDropdownMenu(expanded = provExp, onDismissRequest = { provExp = false }) {
                            providers.forEachIndexed { i, p ->
                                DropdownMenuItem(text = { Text(p.name) }, onClick = { viewModel.selectProvider(i); provExp = false })
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.addProvider() }) { Text("＋ Новый", color = Color(0xFFe8e4f7)) }
                        OutlinedButton(onClick = { viewModel.deleteCurrentProvider() }) { Text("🗑 Удалить", color = Color(0xFFf48fb8)) }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it; updateProv() }, label = { Text("Название") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = urlInput, onValueChange = { urlInput = it; updateProv() }, label = { Text("Base URL (например https://api.openai.com/v1)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = keyInput, onValueChange = { keyInput = it; updateProv() }, label = { Text("API-ключ") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { coroutineScope.launch { viewModel.fetchModels() } }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFb9a7f5))) {
                        Text("Загрузить модели", color = Color(0xFF1a1530), fontWeight = FontWeight.Bold)
                    }
                    if (provStatus.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = provStatus, fontSize = 13.sp, color = Color(0xFF8fd3b0))
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "Добавить модель вручную", fontSize = 13.sp, color = Color(0xFF8f89b0))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = manualModel, onValueChange = { manualModel = it }, placeholder = { Text("название модели") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        Button(onClick = { viewModel.addCustomModel(manualModel.trim()); manualModel = "" }) { Text("Добавить") }
                    }
                }
            }
        }

        // Models List Card
        item {
            Surface(
                color = Color(0xFF1c1830),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF322b58))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = "🤖 Модели провайдера", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFe8e4f7))
                    Text(text = "☆ основная · ☐ в пул · ✕ убрать", fontSize = 12.sp, color = Color(0xFF8f89b0))
                    Spacer(modifier = Modifier.height(8.dp))

                    val allMod = (currentProv.fetched + currentProv.custom).filter { !currentProv.hidden.contains(it) }
                    if (allMod.isEmpty()) {
                        Text(text = "Моделей нет. Загрузи список или добавь вручную.", fontSize = 13.sp, color = Color(0xFF8f89b0))
                    } else {
                        allMod.forEach { m ->
                            val ref = "${currentProv.id}|$m"
                            val isMain = mainModel == ref
                            val inPool = pool.contains(ref)

                            Surface(
                                color = Color(0xFF241f3d),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = m, modifier = Modifier.weight(1f), color = Color(0xFFe8e4f7), fontSize = 13.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Button(onClick = { viewModel.setMainModel(ref) }, colors = ButtonDefaults.buttonColors(containerColor = if (isMain) Color(0xFFb9a7f5) else Color(0xFF161227))) {
                                            Text(if (isMain) "★" else "☆", color = if (isMain) Color(0xFF1a1530) else Color(0xFFe8e4f7))
                                        }
                                        Button(onClick = { viewModel.togglePoolModel(ref) }, colors = ButtonDefaults.buttonColors(containerColor = if (inPool) Color(0xFF8fd3b0) else Color(0xFF161227))) {
                                            Text(if (inPool) "☑" else "☐", color = if (inPool) Color(0xFF1a1530) else Color(0xFFe8e4f7))
                                        }
                                        Button(onClick = { viewModel.hideModel(currentProv.id, m) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3a2140))) {
                                            Text("✕", color = Color(0xFFf48fb8))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
