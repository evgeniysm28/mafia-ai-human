package com.example.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.L
import com.example.game.Roles
import com.example.game.Team
import com.example.viewmodel.MafiaViewModel

@Composable
fun RolesScreen(viewModel: MafiaViewModel) {
    val picked by viewModel.pickedRoles.collectAsState()
    val dist by viewModel.dist.collectAsState()
    val lang by viewModel.lang.collectAsState()
    var filter by remember { mutableStateOf("all") }

    val shown = Roles.all.filter { def ->
        when (filter) {
            "mafia" -> def.team == Team.MAFIA
            "city" -> def.team == Team.CITY
            "neutral" -> def.team == Team.NEUTRAL
            else -> true
        }
    }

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
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF322b58)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = L.t("roles_title") + " · " + Roles.all.size,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFe8e4f7)
                )
                Text(text = L.t("roles_hint"), fontSize = 12.sp, color = Color(0xFF8f89b0))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = L.t("party_roles_picked") + picked.size + " · " + L.t("party_dist") + ": " + when (dist) {
                        "madness" -> L.t("dist_madness")
                        "manual" -> L.t("dist_manual")
                        else -> L.t("dist_balanced")
                    },
                    fontSize = 12.sp,
                    color = Color(0xFF8fd3b0)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { viewModel.clearPickedRoles() }) {
                        Text(L.t("roles_clear"), color = Color(0xFFf48fb8), fontSize = 12.sp)
                    }
                    Button(
                        onClick = { viewModel.setDist("manual") },
                        colors = ButtonDefaults.buttonColors(containerColor = if (dist == "manual") Color(0xFFb9a7f5) else Color(0xFF241f3d))
                    ) { Text(L.t("dist_manual"), color = if (dist == "manual") Color(0xFF1a1530) else Color(0xFFe8e4f7), fontSize = 12.sp) }
                    Button(
                        onClick = { viewModel.setDist("balanced") },
                        colors = ButtonDefaults.buttonColors(containerColor = if (dist == "balanced") Color(0xFFb9a7f5) else Color(0xFF241f3d))
                    ) { Text(L.t("dist_balanced"), color = if (dist == "balanced") Color(0xFF1a1530) else Color(0xFFe8e4f7), fontSize = 12.sp) }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip2(L.t("roles_all"), filter == "all") { filter = "all" }
                    FilterChip2(L.t("roles_mafia"), filter == "mafia") { filter = "mafia" }
                    FilterChip2(L.t("roles_city"), filter == "city") { filter = "city" }
                    FilterChip2(L.t("roles_neutral"), filter == "neutral") { filter = "neutral" }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(shown) { def ->
                val isPicked = picked.contains(def.id)
                Surface(
                    color = if (isPicked) Color(0xFF241f3d) else Color(0xFF1c1830),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isPicked) Color(0xFFb9a7f5) else Color(0xFF322b58)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.togglePickedRole(def.id) }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Roles.title(def.id, lang),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = teamColor(def.team)
                            )
                            Text(text = Roles.teamTitle(def.team, lang), fontSize = 11.sp, color = Color(0xFF8f89b0))
                            Text(text = Roles.desc(def.id, lang), fontSize = 12.sp, color = Color(0xFFe8e4f7))
                        }
                        Text(text = if (isPicked) "☑" else "☐", fontSize = 18.sp, color = Color(0xFFb9a7f5))
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun FilterChip2(text: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (selected) Color(0xFFb9a7f5) else Color(0xFF241f3d))
    ) {
        Text(text = text, fontSize = 11.sp, color = if (selected) Color(0xFF1a1530) else Color(0xFFe8e4f7))
    }
}

fun teamColor(team: Team): Color = when (team) {
    Team.MAFIA -> Color(0xFFf48fb8)
    Team.CITY -> Color(0xFF8ec5f2)
    Team.NEUTRAL -> Color(0xFF8fd3b0)
}
