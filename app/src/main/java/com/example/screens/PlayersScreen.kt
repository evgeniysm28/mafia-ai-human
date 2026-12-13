package com.example.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.MafiaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayersScreen(viewModel: MafiaViewModel) {
    val roster by viewModel.roster.collectAsState()
    val activePlayers by viewModel.activePlayers.collectAsState()
    val pool by viewModel.pool.collectAsState()
    val providers by viewModel.providers.collectAsState()

    var editIndex by remember { mutableStateOf(-1) }
    var nameInput by remember { mutableStateOf("") }
    var lookInput by remember { mutableStateOf("") }
    var rumorInput by remember { mutableStateOf("") }
    var charInput by remember { mutableStateOf("") }
    var styleInput by remember { mutableStateOf("") }
    var modelInput by remember { mutableStateOf("") }
    var formMsg by remember { mutableStateOf("") }

    val activeCount = roster.count { it.on }

    fun resetForm() {
        editIndex = -1
        nameInput = ""
        lookInput = ""
        rumorInput = ""
        charInput = ""
        styleInput = ""
        modelInput = ""
        formMsg = ""
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF12101c))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Add / Edit Form Card
        item {
            Surface(
                color = Color(0xFF1c1830),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF322b58))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (editIndex >= 0) "Редактирование игрока" else "Анкета нового игрока",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFe8e4f7)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Имя") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = lookInput,
                        onValueChange = { lookInput = it },
                        label = { Text("Внешность") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = rumorInput,
                        onValueChange = { rumorInput = it },
                        label = { Text("Слух о нём (необязательно)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = charInput,
                        onValueChange = { charInput = it },
                        label = { Text("Характер (знает только он сам)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = styleInput,
                        onValueChange = { styleInput = it },
                        label = { Text("Стиль общения (знает только он сам)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Model dropdown or text
                    val allRefs = providers.flatMap { p -> (p.fetched + p.custom).map { "${p.id}|$it" } }
                    var modelExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = modelExpanded,
                        onExpandedChange = { modelExpanded = !modelExpanded }
                    ) {
                        OutlinedTextField(
                            value = if (modelInput.isBlank()) "Основная модель" else modelInput,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Модель этого игрока") },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = modelExpanded,
                            onDismissRequest = { modelExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Основная модель") },
                                onClick = { modelInput = ""; modelExpanded = false }
                            )
                            allRefs.forEach { ref ->
                                DropdownMenuItem(
                                    text = { Text(ref) },
                                    onClick = { modelInput = ref; modelExpanded = false }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    BtnRow(spacing = 8.dp) {
                        Button(
                            onClick = {
                                val trimmed = nameInput.trim()
                                if (trimmed.isBlank()) {
                                    formMsg = "Впиши имя игрока."
                                    return@Button
                                }
                                viewModel.addOrUpdatePlayer(editIndex, trimmed, lookInput.trim(), rumorInput.trim(), modelInput, charInput.trim(), styleInput.trim())
                                resetForm()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFb9a7f5))
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (editIndex >= 0) "Сохранить" else "Добавить игрока", color = Color(0xFF1a1530))
                        }
                        if (editIndex >= 0) {
                            OutlinedButton(onClick = { resetForm() }) {
                                Text("Отмена", color = Color(0xFFe8e4f7))
                            }
                        }
                    }
                    if (formMsg.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = formMsg, color = Color(0xFFf48fb8), fontSize = 13.sp)
                    }
                }
            }
        }

        // Roster Management Card
        item {
            Surface(
                color = Color(0xFF1c1830),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF322b58))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Анкеты · в партии $activeCount из ${roster.size} (нужно 5–16)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFe8e4f7)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    BtnRow(spacing = 8.dp) {
                        OutlinedButton(onClick = { viewModel.spreadModels() }) {
                            Text("🎲 Раздать модели по кругу", color = Color(0xFFe8e4f7), maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = { viewModel.clearPlayerModels() }) {
                            Text("Сбросить модели", color = Color(0xFFe8e4f7), maxLines = 1, softWrap = false)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    roster.forEachIndexed { i, p ->
                        Surface(
                            color = Color(0xFF241f3d),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF322b58)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .alpha(if (p.on) 1f else 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(AvatarColors[i % AvatarColors.size]),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = p.name.take(1), fontWeight = FontWeight.Bold, color = Color(0xFF1a1530))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.name,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFe8e4f7),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = p.look.ifBlank { "без описания" },
                                        fontSize = 12.sp,
                                        color = Color(0xFF8f89b0),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (p.rumor.isNotBlank()) {
                                        Text(
                                            text = "💬 ${p.rumor}",
                                            fontSize = 11.sp,
                                            color = Color(0xFFb9a7f5),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (p.model.isNotBlank()) {
                                        Text(
                                            text = "🤖 ${p.model}",
                                            fontSize = 11.sp,
                                            color = Color(0xFF8ec5f2),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                    IconButton(onClick = { viewModel.togglePlayerOn(i) }, modifier = Modifier.size(34.dp)) {
                                        Icon(
                                            if (p.on) Icons.Default.Check else Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = if (p.on) Color(0xFF8fd3b0) else Color(0xFF8f89b0)
                                        )
                                    }
                                    IconButton(onClick = {
                                        editIndex = i
                                        nameInput = p.name
                                        lookInput = p.look
                                        rumorInput = p.rumor
                                        charInput = p.char
                                        styleInput = p.style
                                        modelInput = p.model
                                    }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFFb9a7f5))
                                    }
                                    IconButton(onClick = { viewModel.deletePlayer(i) }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFFf48fb8))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active participants in game
        item {
            Surface(
                color = Color(0xFF1c1830),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF322b58))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Участники в партии",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFe8e4f7)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (activePlayers.isEmpty()) {
                        Text(text = "Появятся после старта.", fontSize = 13.sp, color = Color(0xFF8f89b0))
                    } else {
                        activePlayers.forEach { p ->
                            Surface(
                                color = Color(0xFF241f3d),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        viewModel.setMindPlayer(p.id)
                                        viewModel.setTab("mind")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(AvatarColors[p.id % AvatarColors.size]),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = p.name.take(1), fontWeight = FontWeight.Bold, color = Color(0xFF1a1530), fontSize = 12.sp)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = p.name,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFe8e4f7),
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = p.look + if (p.alive) "" else " ✝",
                                            fontSize = 11.sp,
                                            color = Color(0xFF8f89b0),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
