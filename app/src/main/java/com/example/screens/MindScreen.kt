package com.example.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.MafiaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MindScreen(viewModel: MafiaViewModel) {
    val players by viewModel.activePlayers.collectAsState()
    val selectedMindId by viewModel.selectedMindId.collectAsState()
    val historySel by viewModel.historySel.collectAsState()

    val selectedPlayer = players.find { it.id == selectedMindId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF12101c))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Player selector dropdown
        item {
            var expanded by remember { mutableStateOf(false) }
            val currentLabel = selectedPlayer?.name ?: "Выбери игрока..."
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = currentLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Игрок для осмотра разума") },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = RoundedCornerShape(14.dp)
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    players.forEach { p ->
                        DropdownMenuItem(
                            text = { Text("${p.name} (${RoleNames[p.role] ?: p.role})") },
                            onClick = {
                                viewModel.setMindPlayer(p.id)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        if (selectedPlayer == null) {
            item {
                Text(
                    text = "Выбери игрока в списке сверху. Здесь будут его роль, слухи, заметки, мысли и полный промпт.",
                    color = Color(0xFF8f89b0),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(8.dp)
                )
            }
        } else {
            val p = selectedPlayer
            // Role & Info
            item {
                MindBox(
                    title = "${p.name} — ${RoleNames[p.role] ?: p.role}",
                    content = roleInfoDesc(p.role) + if (!p.alive) "\n✝ ${p.dead}" else ""
                )
            }
            // Character & Style
            item {
                MindBox(
                    title = "Характер и стиль (знает только он сам)",
                    content = "Характер: ${p.char.ifBlank { "—" }}\nСтиль: ${p.style.ifBlank { "—" }}"
                )
            }
            // Rumors
            item {
                val rumors = players.filter { it.rumor.isNotBlank() }.joinToString("\n") { "- ${it.name}: ${it.rumor}" }
                MindBox(
                    title = "Слухи, которые он знает",
                    content = rumors.ifBlank { "Слухов нет." }
                )
            }
            // Known
            if (p.known.isNotEmpty()) {
                item {
                    MindBox(
                        title = "Личное знание",
                        content = p.known.joinToString("\n")
                    )
                }
            }

            // History selector
            if (p.hist.isNotEmpty()) {
                item {
                    var histExpanded by remember { mutableStateOf(false) }
                    val histLabel = if (historySel < 0) "⏱ Момент: сейчас" else "Ход ${historySel + 1} · ${p.hist[historySel].at}"
                    ExposedDropdownMenuBox(
                        expanded = histExpanded,
                        onExpandedChange = { histExpanded = !histExpanded }
                    ) {
                        OutlinedTextField(
                            value = histLabel,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = histExpanded,
                            onDismissRequest = { histExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("⏱ Момент: сейчас") },
                                onClick = { viewModel.setHistorySel(-1); histExpanded = false }
                            )
                            p.hist.forEachIndexed { idx, h ->
                                DropdownMenuItem(
                                    text = { Text("Ход ${idx + 1} · ${h.at}") },
                                    onClick = { viewModel.setHistorySel(idx); histExpanded = false }
                                )
                            }
                        }
                    }
                }
            }

            val histEntry = if (historySel in p.hist.indices) p.hist[historySel] else null
            if (histEntry != null) {
                item { MindBox(title = "Заметки на тот момент", content = histEntry.notes) }
                if (histEntry.th.isNotBlank()) {
                    item { MindBox(title = "Мысли перед ответом", content = histEntry.th) }
                }
                item {
                    MindBox(
                        title = "Промпт на этот момент",
                        content = histEntry.prompt
                    )
                }
            } else {
                items(p.blocks) { b ->
                    MindBox(
                        title = "${b.title} [${b.id}] · ${b.text.length} симв.",
                        content = b.text.ifBlank { "пусто" }
                    )
                }
                if (p.thoughts.isNotEmpty()) {
                    item {
                        MindBox(
                            title = "Последние размышления",
                            content = p.thoughts.takeLast(3).joinToString("\n") { "${it.at}: ${it.t}" }
                        )
                    }
                }
                item {
                    MindBox(
                        title = "Полный промпт последнего хода",
                        content = p.last.ifBlank { "Ещё не ходил." }
                    )
                }
            }
        }
    }
}

@Composable
fun MindBox(title: String, content: String) {
    Surface(
        color = Color(0xFF1c1830),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF322b58)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFb9a7f5))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = content, fontSize = 13.sp, color = Color(0xFFe8e4f7))
        }
    }
}

fun roleInfoDesc(role: String) = when (role) {
    "don" -> "Ты босс мафии: ночью выбираешь жертву вместе с мафией и дополнительно ищет комиссара. Комиссар видит тебя как «не мафия»."
    "mafia" -> "Ночью вы с напарниками выбираете жертву. Днём притворяйся мирным и не выдай себя."
    "sheriff" -> "Каждую ночь проверяешь одного игрока и узнаёшь, мафия он или нет. Раскрывайся осторожно."
    "doctor" -> "Каждую ночь спасаешь одного игрока (можно себя, но нельзя одного и того же два раза подряд)."
    else -> "Особых способностей нет. Ищи мафию по поведению."
}
