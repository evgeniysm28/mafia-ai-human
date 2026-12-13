package com.example.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameMessage
import com.example.data.Player
import com.example.viewmodel.MafiaViewModel
import kotlinx.coroutines.launch

val AvatarColors = listOf(
    Color(0xFFb9a7f5), Color(0xFFf48fb8), Color(0xFF8fd3b0),
    Color(0xFFf5c28b), Color(0xFF8ec5f2), Color(0xFFe9a0e0),
    Color(0xFFa5d6a7), Color(0xFFf0a79b), Color(0xFF9fb4f7), Color(0xFFd6c36a)
)

val RoleNames = mapOf(
    "mafia" to "Мафия",
    "don" to "Дон мафии",
    "sheriff" to "Комиссар",
    "doctor" to "Доктор",
    "citizen" to "Мирный"
)

@Composable
fun ChatScreen(viewModel: MafiaViewModel) {
    val players by viewModel.activePlayers.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val viewer by viewModel.selectedViewer.collectAsState()
    val mode by viewModel.mode.collectAsState()
    val shownCount by viewModel.shownCount.collectAsState()
    val badges by viewModel.badges.collectAsState()
    val showTh by viewModel.showTh.collectAsState()
    val winText by viewModel.winText.collectAsState()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val visibleMessages = messages.filter { msg ->
        val vMatch = when (viewer) {
            "all" -> true
            "pub" -> msg.pub
            else -> {
                val id = viewer.toIntOrNull()
                id != null && (msg.pub || msg.to?.contains(id) == true)
            }
        }
        val sMatch = mode != "step" || msg._i < (if (shownCount == 0 && messages.isNotEmpty() && mode == "step") 0 else maxOf(shownCount, 0))
        // Wait, if mode is step, we show msg._i < shownCount
        val stepMatch = mode != "step" || msg._i < shownCount
        vMatch && stepMatch
    }

    val leftCount = if (mode == "step") {
        messages.count { msg ->
            val vMatch = when (viewer) {
                "all" -> true
                "pub" -> msg.pub
                else -> {
                    val id = viewer.toIntOrNull()
                    id != null && (msg.pub || msg.to?.contains(id) == true)
                }
            }
            vMatch && msg._i >= shownCount
        }
    } else 0

    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF12101c))
            .padding(horizontal = 12.dp)
    ) {
        // Player Strip
        if (players.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                items(players) { p ->
                    val showRole = badges == "1" || !p.alive
                    Surface(
                        color = Color(0xFF241f3d),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF322b58)),
                        modifier = Modifier.alpha(if (p.alive) 1f else 0.5f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (showRole) {
                                Text(
                                    text = "(${RoleNames[p.role] ?: p.role})",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = roleColor(p.role)
                                )
                            }
                            Text(
                                text = p.name,
                                fontSize = 12.sp,
                                color = Color(0xFFe8e4f7),
                                style = if (p.alive) LocalTextStyle.current else LocalTextStyle.current.copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough)
                            )
                        }
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visibleMessages) { msg ->
                MessageItem(msg, players, badges, showTh, viewer)
            }
            if (winText.isNotBlank()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = winText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8fd3b0)
                        )
                    }
                }
            }
        }

        // Next Bar for step mode
        if (mode == "step" && leftCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.nextStep() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFb9a7f5)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Далее ($leftCount)", color = Color(0xFF1a1530), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = { viewModel.nextStep() }, // will reveal all in a loop or set shownCount = messages.size
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF241f3d)),
                    border = BorderStroke(1.dp, Color(0xFF322b58)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Всё", color = Color(0xFFe8e4f7), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
fun MessageItem(msg: GameMessage, players: List<Player>, badges: String, showTh: String, viewer: String) {
    when {
        msg.ph == "head" -> {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color(0xFF2a2350),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = msg.t,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFb9a7f5),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }
            }
        }
        msg.wid != null -> {
            val p = players.find { it.id == msg.wid }
            val avatarColor = AvatarColors[msg.wid % AvatarColors.size]
            val isPriv = !msg.pub

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = p?.name?.take(1) ?: "?",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1a1530),
                        fontSize = 15.sp
                    )
                }

                Surface(
                    color = if (isPriv) Color(0xFF1f1a38) else Color(0xFF241f3d),
                    shape = RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp),
                    border = BorderStroke(1.dp, Color(0xFF322b58)),
                    modifier = Modifier.fillMaxWidth(0.86f)
                ) {
                    Column(modifier = Modifier.padding(10.dp, 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (badges == "1" && p != null) {
                                Text(
                                    text = "(${RoleNames[p.role] ?: p.role}) ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = roleColor(p.role)
                                )
                            }
                            Text(
                                text = (p?.name ?: msg.who ?: "Игрок") + if (msg.pub) "" else " · тайно",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8f89b0)
                            )
                        }

                        if (showTh != "hide" && (viewer == "all" || viewer == msg.wid.toString()) && (!msg.th.isNullOrBlank() || !msg.inner.isNullOrEmpty())) {
                            var expanded by remember { mutableStateOf(showTh == "open") }
                            Surface(
                                color = Color(0xFF161227),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { expanded = !expanded }
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = "🧠 мысли и заметки",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFb9a7f5)
                                    )
                                    if (expanded) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        if (!msg.th.isNullOrBlank()) {
                                            Text(text = "💭 ${msg.th}", fontSize = 11.sp, color = Color(0xFFe8e4f7))
                                        }
                                        msg.inner?.forEach { ins ->
                                            Text(text = ins, fontSize = 11.sp, color = Color(0xFF8f89b0))
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = msg.t,
                            fontSize = 14.sp,
                            color = Color(0xFFe8e4f7)
                        )
                    }
                }
            }
        }
        else -> {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = if (msg.warn == true) Color(0xFF3a2140) else Color(0xFF241f3d),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF322b58))
                ) {
                    Text(
                        text = (if (msg.pub || msg.warn == true) "" else "🔒 ") + msg.t,
                        fontSize = 13.sp,
                        color = if (msg.warn == true) Color(0xFFf7b0cc) else Color(0xFFe8e4f7),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun roleColor(role: String): Color = when (role) {
    "mafia", "don" -> Color(0xFFf48fb8)
    "sheriff" -> Color(0xFF8ec5f2)
    "doctor" -> Color(0xFF8fd3b0)
    else -> Color(0xFF8f89b0)
}

fun Modifier.alpha(alpha: Float): Modifier = this.then(Modifier.graphicsLayer(alpha = alpha))
