package com.example.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.L
import com.example.game.Roles
import com.example.viewmodel.MafiaViewModel
import kotlinx.coroutines.launch

private val BG = Color(0xFF12101c)
private val CARD = Color(0xFF1c1830)
private val CARD2 = Color(0xFF241f3d)
private val LINE = Color(0xFF322b58)
private val TX = Color(0xFFe8e4f7)
private val MUT = Color(0xFF8f89b0)
private val LAV = Color(0xFFb9a7f5)
private val ROSE = Color(0xFFf48fb8)
private val MINT = Color(0xFF8fd3b0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MafiaViewModel) {
    val lang by viewModel.lang.collectAsState()
    var section by remember { mutableStateOf("prov") }
    // язык пересобирает заголовки
    val tick = lang

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BG)
            .padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SectionButton(L.t("set_providers"), section == "prov", Modifier.weight(1f)) { section = "prov" }
            SectionButton(L.t("set_models"), section == "models", Modifier.weight(1f)) { section = "models" }
            SectionButton(L.t("set_party"), section == "party", Modifier.weight(1f)) { section = "party" }
            SectionButton(L.t("set_net"), section == "net", Modifier.weight(1f)) { section = "net" }
        }
        when (section) {
            "prov" -> ProvidersSection(viewModel, tick)
            "models" -> ModelsSection(viewModel, tick)
            "party" -> PartySection(viewModel, tick)
            else -> NetSection(viewModel, tick)
        }
    }
}

@Composable
fun SectionButton(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (selected) LAV else CARD2)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            maxLines = 1,
            color = if (selected) Color(0xFF1a1530) else TX,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun SCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = CARD,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, LINE),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TX)
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
fun LField(label: String, value: String, onChange: (String) -> Unit, password: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    )
    Spacer(modifier = Modifier.height(8.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dropdown(label: String, value: String, options: List<Pair<String, String>>, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = !open }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, fontSize = 12.sp) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            shape = RoundedCornerShape(12.dp)
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { pair ->
                DropdownMenuItem(
                    text = { Text(pair.second) },
                    onClick = { onPick(pair.first); open = false }
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
fun FlagRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Text(text = label, fontSize = 13.sp, color = TX, modifier = Modifier.clickable { onChecked(!checked) })
    }
}

// ------------------------------------------------------------------ ПРОВАЙДЕРЫ

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvidersSection(viewModel: MafiaViewModel, langTick: String) {
    val providers by viewModel.providers.collectAsState()
    val curIdx by viewModel.curProvIdx.collectAsState()
    val status by viewModel.providerStatus.collectAsState()
    val scope = rememberCoroutineScope()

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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.addProvider() }) { Text(L.t("prov_add"), color = TX, fontSize = 12.sp) }
                    OutlinedButton(onClick = { viewModel.deleteCurrentProvider() }) { Text(L.t("prov_del"), color = ROSE, fontSize = 12.sp) }
                }
            }
        }

        if (current != null) {
            item {
                ProviderEditor(viewModel, langTick)
            }
            item {
                SCard(L.t("set_models")) {
                    Button(
                        onClick = { scope.launch { viewModel.fetchModels() } },
                        colors = ButtonDefaults.buttonColors(containerColor = LAV)
                    ) { Text(L.t("prov_load"), color = Color(0xFF1a1530), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    Spacer(modifier = Modifier.height(4.dp))
                    if (status.isNotBlank()) Text(text = status, fontSize = 13.sp, color = MINT)
                    Spacer(modifier = Modifier.height(8.dp))
                    var manual by remember { mutableStateOf("") }
                    LField(L.t("model_add_manual"), manual, { manual = it })
                    Button(onClick = { viewModel.addCustomModel(manual.trim()); manual = "" }) {
                        Text(L.t("model_add"), color = Color(0xFF1a1530))
                    }
                }
            }
        }
    }
}

@Composable
fun ProviderEditor(viewModel: MafiaViewModel, langTick: String) {
    val providers by viewModel.providers.collectAsState()
    val curIdx by viewModel.curProvIdx.collectAsState()
    val current = providers.getOrNull(curIdx)

    if (current == null) return

    var name by remember(curIdx, providers.size == 0) { mutableStateOf(current.name) }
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

// ------------------------------------------------------------------ МОДЕЛИ

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsSection(viewModel: MafiaViewModel, langTick: String) {
    val providers by viewModel.providers.collectAsState()
    val curIdx by viewModel.curProvIdx.collectAsState()
    val mainModel by viewModel.mainModel.collectAsState()
    val pool by viewModel.pool.collectAsState()
    val filter by viewModel.modelFilter.collectAsState()

    val mainLabel = providers.flatMap { p ->
        (p.fetched + p.custom).distinct().filter { !p.hidden.contains(it) }.map { p.name to "${p.id}|$it" }
    }.firstOrNull { it.second == mainModel }?.first

    PagerList(
        header = {
            SCard(L.t("set_models")) {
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
            val p = pair.first
            val model = pair.second
            val ref = pair.third
            val isMain = mainModel == ref
            val inPool = pool.contains(ref)

            Surface(color = CARD2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(text = model, fontSize = 13.sp, color = TX)
                    Text(text = L.t("model_from") + ": " + pair.first.name, fontSize = 11.sp, color = MUT)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                            onClick = { viewModel.hideModel(p.id, model) },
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
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = TX),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                ExposedDropdownMenu(expanded = moveOpen, onDismissRequest = { moveOpen = false }) {
                                    providers.filter { it.id != p.id }.forEach { target ->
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

/** Список с заголовком: используется для длинных разделов. */
@Composable
fun <T> PagerList(
    header: @Composable () -> Unit,
    rows: List<T>,
    rowKey: (T) -> String,
    rowContent: @Composable (T) -> Unit,
    emptyText: String
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
        item { header() }
        if (rows.isEmpty()) {
            item { Text(text = emptyText, color = MUT, fontSize = 13.sp, modifier = Modifier.padding(8.dp)) }
        } else {
            items(rows.size) { index ->
                key(rowKey(rows[index])) { rowContent(rows[index]) }
            }
        }
    }
}

// ------------------------------------------------------------------ ПАРТИЯ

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
    val lang by viewModel.lang.collectAsState()
    val dist by viewModel.dist.collectAsState()
    val picked by viewModel.pickedRoles.collectAsState()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SCard(L.t("set_lang")) {
                Dropdown(
                    label = L.t("set_lang"),
                    value = L.langLabel(lang),
                    options = L.languages.map { it to L.langLabel(it) },
                    onPick = { viewModel.setLang(it) }
                )
            }
        }

        item {
            SCard(L.t("party_dist") + " · " + Roles.all.size + " " + L.t("tab_roles").lowercase()) {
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
                    onClick = { viewModel.setTab("roles") },
                    colors = ButtonDefaults.buttonColors(containerColor = LAV)
                ) { Text(L.t("party_roles_pick"), color = Color(0xFF1a1530), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            }
        }

        item {
            SCard(L.t("set_party")) {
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
                            listOf("now" to "Сразу", "step" to "По ходам")) { viewModel.mode.value = it; viewModel.saveSettings() }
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

// ------------------------------------------------------------------ СЕТЬ И ЛЮДИ

@Composable
fun NetSection(viewModel: MafiaViewModel, langTick: String) {
    val on by viewModel.serverOn.collectAsState()
    val url by viewModel.serverUrl.collectAsState()
    val msg by viewModel.serverMsg.collectAsState()
    val port by viewModel.serverPort.collectAsState()
    val humans by viewModel.humans.collectAsState()
    val humansPlay by viewModel.humansPlay.collectAsState()
    val lobby by viewModel.lobby.collectAsState()
    val diag by viewModel.diagLogs.collectAsState()
    val ctx = LocalContext.current
    var chat by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SCard(L.t("srv_title")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { LField(L.t("srv_port"), port, { viewModel.serverPort.value = it; viewModel.saveSettings() }) }
                    Text(text = if (on) "🟢 " + L.t("srv_running") else "⚪ " + L.t("srv_stopped"), fontSize = 12.sp, color = if (on) MINT else MUT)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.startServer() },
                        enabled = !on,
                        colors = ButtonDefaults.buttonColors(containerColor = MINT)
                    ) { Text(L.t("srv_start"), color = Color(0xFF1a1530), fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = { viewModel.stopServer() }, enabled = on) {
                        Text(L.t("srv_stop"), color = ROSE, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (msg.isNotBlank()) Text(text = msg, fontSize = 12.sp, color = MUT)

                if (on && url.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = L.t("srv_room") + ": " + viewModel.room, fontSize = 13.sp, color = LAV, fontWeight = FontWeight.Bold)
                    Text(text = L.t("srv_link") + ":", fontSize = 12.sp, color = MUT)
                    Text(text = url, fontSize = 13.sp, color = TX)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("link", url))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LAV)
                        ) { Text(L.t("srv_copy"), color = Color(0xFF1a1530), fontSize = 12.sp) }
                        OutlinedButton(onClick = {
                            val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_TEXT, url)
                            }
                            try { ctx.startActivity(android.content.Intent.createChooser(send, L.t("srv_share"))) } catch (e: Exception) { }
                        }) { Text(L.t("srv_share"), color = TX, fontSize = 12.sp) }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlagRow(if (humansPlay == "1") L.t("srv_humans_play") else L.t("srv_humans_play"), humansPlay == "1") {
                    viewModel.humansPlay.value = if (it) "1" else "0"
                    viewModel.saveSettings()
                }
            }
        }

        item {
            SCard(L.t("srv_humans") + ": " + humans.size) {
                if (humans.isEmpty()) {
                    Text(text = L.t("srv_nohumans"), fontSize = 12.sp, color = MUT)
                } else {
                    humans.forEach { h ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🧑 " + h.name, fontSize = 13.sp, color = TX, modifier = Modifier.weight(1f))
                            Text(
                                text = if (h.seat >= 0) "место " + (h.seat + 1) + " · " + viewModel.roleLabel(h.roleId) else "зритель",
                                fontSize = 11.sp,
                                color = MUT
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = L.t("srv_lobby_chat"), fontSize = 13.sp, color = LAV, fontWeight = FontWeight.Bold)
                if (lobby.isEmpty()) {
                    Text(text = L.t("lobby_empty"), fontSize = 12.sp, color = MUT)
                } else {
                    lobby.takeLast(8).forEach { line ->
                        Text(
                            text = (if (line.who.isBlank()) "" else line.who + ": ") + line.text,
                            fontSize = 12.sp,
                            color = if (line.mine) MINT else TX
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LField(L.t("lobby_placeholder"), chat, { chat = it })
                Button(
                    onClick = { viewModel.sendLobby(chat.trim()); chat = "" },
                    colors = ButtonDefaults.buttonColors(containerColor = LAV)
                ) { Text(L.t("lobby_send"), color = Color(0xFF1a1530), fontSize = 12.sp) }
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = L.t("srv_voice") + ": " + L.t("on") + " (🎙 на странице у людей)", fontSize = 11.sp, color = MUT)
            }
        }

        item {
            SCard(L.t("diag_title")) {
                if (diag.isEmpty()) {
                    Text(text = L.t("diag_empty"), fontSize = 12.sp, color = MUT)
                } else {
                    val totalIn = diag.sumOf { it.pt ?: 0 }
                    val totalOut = diag.sumOf { it.ct ?: 0 }
                    Text(text = "Запросов: ${diag.size} · вход $totalIn · выход $totalOut", fontSize = 12.sp, color = MUT)
                    diag.takeLast(12).reversed().forEach { d ->
                        val line = d.time + " " + (d.who ?: "") + " " +
                                (if (d.err != null) "❌ " + d.err else "✓ " + (d.ms ?: 0) + " мс · " + (d.pt ?: 0) + "/" + (d.ct ?: 0) + (if (d.fr != null && d.fr != "stop") " · " + d.fr else ""))
                        Text(text = line, fontSize = 11.sp, color = if (d.err != null) ROSE else TX)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = { viewModel.clearDiag() }) { Text(L.t("diag_clear"), color = TX, fontSize = 12.sp) }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
