package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

data class DiagLogItem(
    val time: String,
    val who: String?,
    val ms: Long?,
    val pt: Int?,
    val ct: Int?,
    val fr: String?,
    val empty: Boolean,
    val bad: String?,
    val err: String?
)

class MafiaViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("mafia_neuro_prefs", Context.MODE_PRIVATE)
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    private val client = OkHttpClient.Builder()
        .connectTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.openai.com/v1/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val api = retrofit.create(OpenAiApi::class.java)

    // --- State Flows ---
    private val _currentTab = MutableStateFlow("chat")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    private val _selectedViewer = MutableStateFlow("all")
    val selectedViewer: StateFlow<String> = _selectedViewer.asStateFlow()

    private val _selectedMindId = MutableStateFlow<Int?>(null)
    val selectedMindId: StateFlow<Int?> = _selectedMindId.asStateFlow()

    private val _historySel = MutableStateFlow(-1)
    val historySel: StateFlow<Int> = _historySel.asStateFlow()

    private val _shownCount = MutableStateFlow(0)
    val shownCount: StateFlow<Int> = _shownCount.asStateFlow()

    private val _statusText = MutableStateFlow("")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _gameRunning = MutableStateFlow(false)
    val gameRunning: StateFlow<Boolean> = _gameRunning.asStateFlow()

    private val _gamePaused = MutableStateFlow(false)
    val gamePaused: StateFlow<Boolean> = _gamePaused.asStateFlow()

    private val _gameOver = MutableStateFlow(false)
    val gameOver: StateFlow<Boolean> = _gameOver.asStateFlow()

    private val _winText = MutableStateFlow("")
    val winText: StateFlow<String> = _winText.asStateFlow()

    // Settings
    val rounds = MutableStateFlow("2")
    val temp = MutableStateFlow("0.9")
    val reveal = MutableStateFlow("1") // 1: show, 0: hide
    val mode = MutableStateFlow("now") // now, step
    val badges = MutableStateFlow("1")
    val guess = MutableStateFlow("0")
    val donSetting = MutableStateFlow("1")
    val think = MutableStateFlow("0")
    val blkCap = MutableStateFlow("1500")
    val blkInline = MutableStateFlow("700")
    val tmo = MutableStateFlow("120")
    val maxTok = MutableStateFlow("0")
    val showTh = MutableStateFlow("open") // open, fold, hide
    val sysOn = MutableStateFlow("0")
    val sysP = MutableStateFlow("")

    // Providers & Roster
    private val _providers = MutableStateFlow<List<ProviderConfig>>(emptyList())
    val providers: StateFlow<List<ProviderConfig>> = _providers.asStateFlow()

    private val _curProvIdx = MutableStateFlow(0)
    val curProvIdx: StateFlow<Int> = _curProvIdx.asStateFlow()

    private val _mainModel = MutableStateFlow("")
    val mainModel: StateFlow<String> = _mainModel.asStateFlow()

    private val _pool = MutableStateFlow<List<String>>(emptyList())
    val pool: StateFlow<List<String>> = _pool.asStateFlow()

    private val _roster = MutableStateFlow<List<Player>>(emptyList())
    val roster: StateFlow<List<Player>> = _roster.asStateFlow()

    private val _activePlayers = MutableStateFlow<List<Player>>(emptyList())
    val activePlayers: StateFlow<List<Player>> = _activePlayers.asStateFlow()

    private val _messages = MutableStateFlow<List<GameMessage>>(emptyList())
    val messages: StateFlow<List<GameMessage>> = _messages.asStateFlow()

    private val _diagLogs = MutableStateFlow<List<DiagLogItem>>(emptyList())
    val diagLogs: StateFlow<List<DiagLogItem>> = _diagLogs.asStateFlow()

    val modelFilter = MutableStateFlow("")
    val providerStatus = MutableStateFlow("")
    val cacheTestResult = MutableStateFlow("")

    // Game runtime state
    private var day = 0
    private var stopRequested = false
    private var resumeJob: CompletableDeferred<Unit>? = null
    private var lastSaveName: String? = null
    private var activeCallJob: Job? = null
    private var currentWho: String? = null

    init {
        loadSettings()
        loadProviders()
        loadRoster()
    }

    fun setTab(t: String) { _currentTab.value = t }
    fun setViewer(v: String) { _selectedViewer.value = v }
    fun setMindPlayer(id: Int?) { _selectedMindId.value = id; _historySel.value = -1 }
    fun setHistorySel(idx: Int) { _historySel.value = idx }

    // --- Persistence ---
    private fun loadSettings() {
        rounds.value = prefs.getString("rounds", "2") ?: "2"
        temp.value = prefs.getString("temp", "0.9") ?: "0.9"
        reveal.value = prefs.getString("reveal", "1") ?: "1"
        mode.value = prefs.getString("mode", "now") ?: "now"
        badges.value = prefs.getString("badges", "1") ?: "1"
        guess.value = prefs.getString("guess", "0") ?: "0"
        donSetting.value = prefs.getString("don", "1") ?: "1"
        think.value = prefs.getString("think", "0") ?: "0"
        blkCap.value = prefs.getString("blkCap", "1500") ?: "1500"
        blkInline.value = prefs.getString("blkInline", "700") ?: "700"
        tmo.value = prefs.getString("tmo", "120") ?: "120"
        maxTok.value = prefs.getString("maxTok", "0") ?: "0"
        showTh.value = prefs.getString("showTh", "open") ?: "open"
        sysOn.value = prefs.getString("sysOn", "0") ?: "0"
        sysP.value = prefs.getString("sysP", "") ?: ""
    }

    fun saveSettings() {
        prefs.edit().apply {
            putString("rounds", rounds.value)
            putString("temp", temp.value)
            putString("reveal", reveal.value)
            putString("mode", mode.value)
            putString("badges", badges.value)
            putString("guess", guess.value)
            putString("don", donSetting.value)
            putString("think", think.value)
            putString("blkCap", blkCap.value)
            putString("blkInline", blkInline.value)
            putString("tmo", tmo.value)
            putString("maxTok", maxTok.value)
            putString("showTh", showTh.value)
            putString("sysOn", sysOn.value)
            putString("sysP", sysP.value)
            apply()
        }
    }

    private fun loadProviders() {
        val provJson = prefs.getString("provs_json", null)
        _mainModel.value = prefs.getString("main_model", "") ?: ""
        val poolJson = prefs.getString("pool_json", null)
        
        if (provJson != null) {
            try {
                val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, ProviderConfig::class.java)
                val adapter = moshi.adapter<List<ProviderConfig>>(type)
                _providers.value = adapter.fromJson(provJson) ?: defaultProviders()
            } catch (e: Exception) {
                _providers.value = defaultProviders()
            }
        } else {
            _providers.value = defaultProviders()
        }

        if (poolJson != null) {
            try {
                val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, String::class.java)
                val adapter = moshi.adapter<List<String>>(type)
                _pool.value = adapter.fromJson(poolJson) ?: emptyList()
            } catch (e: Exception) {
                _pool.value = emptyList()
            }
        }
    }

    private fun defaultProviders(): List<ProviderConfig> {
        return listOf(
            ProviderConfig(
                id = "p1",
                name = "Провайдер 1",
                url = "https://api.openai.com/v1",
                key = ""
            )
        )
    }

    fun saveProvidersState() {
        val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, ProviderConfig::class.java)
        val adapter = moshi.adapter<List<ProviderConfig>>(type)
        val poolType = com.squareup.moshi.Types.newParameterizedType(List::class.java, String::class.java)
        val poolAdapter = moshi.adapter<List<String>>(poolType)

        prefs.edit().apply {
            putString("provs_json", adapter.toJson(_providers.value))
            putString("main_model", _mainModel.value)
            putString("pool_json", poolAdapter.toJson(_pool.value))
            apply()
        }
    }

    private fun loadRoster() {
        val rosterJson = prefs.getString("roster_json", null)
        if (rosterJson != null) {
            try {
                val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, Player::class.java)
                val adapter = moshi.adapter<List<Player>>(type)
                _roster.value = adapter.fromJson(rosterJson) ?: defaultRoster()
            } catch (e: Exception) {
                _roster.value = defaultRoster()
            }
        } else {
            _roster.value = defaultRoster()
        }
    }

    fun saveRosterState() {
        val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, Player::class.java)
        val adapter = moshi.adapter<List<Player>>(type)
        prefs.edit().putString("roster_json", adapter.toJson(_roster.value)).apply()
    }

    private fun defaultRoster(): List<Player> {
        return listOf(
            Player(0, "Кира", "киберпанк с розовым ирокезом", "говорят, по ночам она где-то пропадает", "", "дерзкая, импульсивная, не доверяет никому", "быстро, дерзко, сленг, много вопросов"),
            Player(1, "Макс", "сутулый вайбкодер в очках", "", "", "логичный, дотошный, любит факты", "сухо и по пунктам, технические словечки"),
            Player(2, "Лана", "элегантная дама в чёрных перчатках", "кто-то видел её с Борисом в порту", "", "хладнокровная, манипулятивная", "вежливо, красиво, с намёками"),
            Player(3, "Борис", "угрюмый дядька с бородой", "", "", "молчаливый и подозрительный", "коротко, мрачно, по делу"),
            Player(4, "Зина", "школьница с огромным рюкзаком", "", "", "наивная, эмоциональная", "детская речь, восклицания, смайлы словами"),
            Player(5, "Димон", "гопник в адидасе, золотая цепь", "ходят слухи, что он честно торговал на рынке", "", "горячий, любит давить", "по-пацански, громко, без заумностей"),
            Player(6, "Оксана", "бабуля с вязанием, хитрые глаза", "", "", "мудрая, осторожная, терпеливая", "тёплые бабушкины присказки")
        )
    }

    // --- Provider Actions ---
    fun selectProvider(idx: Int) { _curProvIdx.value = idx }
    fun updateCurrentProvider(name: String, url: String, key: String, noTemp: Boolean, noSys: Boolean, clearCache: Boolean) {
        val list = _providers.value.toMutableList()
        if (list.indices.contains(_curProvIdx.value)) {
            val p = list[_curProvIdx.value]
            p.name = name
            p.url = url
            p.key = key
            p.noTemp = noTemp
            p.noSys = noSys
            p.clearCache = clearCache
            _providers.value = list
            saveProvidersState()
        }
    }
    fun addProvider() {
        val list = _providers.value.toMutableList()
        val newP = ProviderConfig(id = "p${System.currentTimeMillis()}", name = "Провайдер ${list.size + 1}", url = "", key = "")
        list.add(newP)
        _providers.value = list
        _curProvIdx.value = list.size - 1
        saveProvidersState()
    }
    fun deleteCurrentProvider() {
        val list = _providers.value.toMutableList()
        if (list.size <= 1) {
            list[0] = ProviderConfig(id = "p${System.currentTimeMillis()}", name = "Провайдер 1", url = "", key = "")
        } else {
            list.removeAt(_curProvIdx.value)
            _curProvIdx.value = 0
        }
        _providers.value = list
        saveProvidersState()
    }
    fun setMainModel(ref: String) { _mainModel.value = ref; saveProvidersState() }
    fun togglePoolModel(ref: String) {
        val p = _pool.value.toMutableList()
        if (p.contains(ref)) p.remove(ref) else p.add(ref)
        _pool.value = p
        saveProvidersState()
    }
    fun hideModel(provId: String, model: String) {
        val list = _providers.value.toMutableList()
        list.find { it.id == provId }?.let { p ->
            p.hidden.add(model)
            p.custom.remove(model)
            p.fetched.remove(model)
        }
        _pool.value = _pool.value.filter { it != "$provId|$model" }
        if (_mainModel.value == "$provId|$model") _mainModel.value = ""
        _providers.value = list
        saveProvidersState()
    }
    fun restoreHiddenModels() {
        val list = _providers.value.toMutableList()
        list.find { it.id == _providers.value[_curProvIdx.value].id }?.hidden?.clear()
        _providers.value = list
        saveProvidersState()
    }
    fun addCustomModel(modelName: String) {
        if (modelName.isBlank()) return
        val list = _providers.value.toMutableList()
        val p = list[_curProvIdx.value]
        p.hidden.remove(modelName)
        if (!p.custom.contains(modelName)) p.custom.add(modelName)
        if (_mainModel.value.isBlank()) _mainModel.value = "${p.id}|$modelName"
        _providers.value = list
        saveProvidersState()
    }

    suspend fun fetchModels() {
        val p = _providers.value[_curProvIdx.value]
        providerStatus.value = "Загружаю список..."
        try {
            val headers = mutableMapOf<String, String>()
            if (p.key.isNotBlank()) headers["Authorization"] = "Bearer ${p.key.trim()}"
            val url = p.url.trim().removeSuffix("/") + "/models"
            val resp = api.getModels(url, headers)
            if (resp.isSuccessful && resp.body() != null) {
                val raw = resp.body()!!.string()
                val parsed = moshi.adapter(ModelsResponse::class.java).fromJson(raw)
                val ids = (parsed?.data?.mapNotNull { it.id ?: it.name } ?: emptyList()).sorted()
                val list = _providers.value.toMutableList()
                list.find { it.id == p.id }?.fetched = ids.toMutableList()
                _providers.value = list
                saveProvidersState()
                providerStatus.value = "Найдено моделей: ${ids.size}"
            } else {
                throw Exception("HTTP ${resp.code()}")
            }
        } catch (e: Exception) {
            providerStatus.value = "Список не загрузился (${e.message}). Впиши модель вручную."
        }
    }

    // --- Roster Actions ---
    fun addOrUpdatePlayer(editIdx: Int, name: String, look: String, rumor: String, model: String, char: String, style: String) {
        val list = _roster.value.toMutableList()
        if (editIdx >= 0 && editIdx < list.size) {
            val old = list[editIdx]
            old.name = name
            old.look = look
            old.rumor = rumor
            old.model = model
            old.char = char
            old.style = style
        } else {
            list.add(Player(list.size, name, look, rumor, model, char, style, true))
        }
        _roster.value = list
        saveRosterState()
    }
    fun deletePlayer(idx: Int) {
        val list = _roster.value.toMutableList()
        if (idx in list.indices) list.removeAt(idx)
        _roster.value = list
        saveRosterState()
    }
    fun togglePlayerOn(idx: Int) {
        val list = _roster.value.toMutableList()
        if (idx in list.indices) {
            list[idx].on = !list[idx].on
        }
        _roster.value = list
        saveRosterState()
    }
    fun spreadModels() {
        val pl = _pool.value
        val list = _roster.value.toMutableList()
        if (pl.size < 2) return
        list.forEachIndexed { index, player ->
            player.model = pl[index % pl.size]
        }
        _roster.value = list
        saveRosterState()
    }
    fun clearPlayerModels() {
        val list = _roster.value.toMutableList()
        list.forEach { it.model = "" }
        _roster.value = list
        saveRosterState()
    }

    // --- Game Engine ---
    fun startNewGame() {
        val lines = _roster.value.filter { it.on }
        if (lines.size !in 5..10) {
            _statusText.value = "Нужно от 5 до 10 активных игроков."
            return
        }

        val n = lines.size
        val m = if (n >= 9) 3 else if (n >= 6) 2 else 1
        val donEnabled = donSetting.value == "1" && m >= 2

        val mafiaCount = m - (if (donEnabled) 1 else 0)
        val roles = mutableListOf<String>()
        repeat(mafiaCount) { roles.add("mafia") }
        if (donEnabled) roles.add("don")
        roles.add("sheriff")
        roles.add("doctor")
        repeat(n - m - 2) { roles.add("citizen") }
        roles.shuffle()

        val newPlayers = lines.mapIndexed { index, l ->
            Player(
                id = index,
                name = l.name,
                look = l.look,
                rumor = l.rumor,
                model = l.model,
                char = l.char,
                style = l.style,
                on = true,
                role = roles[index],
                alive = true,
                dead = "",
                blocks = mutableListOf(
                    GameBlock("susp", "Подозрения", ""),
                    GameBlock("quotes", "Цитаты", ""),
                    GameBlock("diary", "Дневник", ""),
                    GameBlock("guess", "Догадки о ролях", "")
                )
            )
        }

        _activePlayers.value = newPlayers
        _messages.value = emptyList()
        day = 0
        stopRequested = false
        _gameOver.value = false
        _winText.value = ""
        _gameRunning.value = true
        _gamePaused.value = false
        _shownCount.value = 0
        lastSaveName = null

        // Give mafia knowledge
        val mafias = newPlayers.filter { it.role == "mafia" || it.role == "don" }
        mafias.forEach { p ->
            val partners = mafias.filter { it != p }.map { it.name }
            if (partners.isNotEmpty()) {
                p.known.add("Твои напарники по мафии: ${partners.joinToString(", ")}.")
            }
        }

        activeCallJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                runGameLoop(newPlayers)
            } catch (e: Exception) {
                if (!stopRequested) {
                    saySys("Сбой: ${e.message} (игра остановлена)")
                }
            } finally {
                _gameRunning.value = false
                _gamePaused.value = false
            }
        }
    }

    fun pauseGame() {
        _gamePaused.value = !_gamePaused.value
        if (!_gamePaused.value) {
            resumeJob?.complete(Unit)
        }
    }

    fun stopGame() {
        stopRequested = true
        _gamePaused.value = false
        resumeJob?.complete(Unit)
        activeCallJob?.cancel()
        _gameRunning.value = false
        _statusText.value = "Игра остановлена."
    }

    fun nextStep() {
        _shownCount.value = _messages.value.size
    }

    fun resumeAfterError() {
        resumeJob?.complete(Unit)
    }

    private suspend fun runGameLoop(players: List<Player>) {
        while (!stopRequested) {
            day++
            dayPhase(players)
            var w = checkWin(players)
            if (w != null) {
                finishGame(w)
                break
            }

            nightPhase(players)
            w = checkWin(players)
            if (w != null) {
                finishGame(w)
                break
            }
        }
    }

    private suspend fun dayPhase(players: List<Player>) {
        sayHead("☀️ День $day · обсуждение")
        val roundsCount = rounds.value.toIntOrNull() ?: 2
        val aliveP = players.filter { it.alive }

        for (r in 1..roundsCount) {
            val startIndex = (day - 1) % aliveP.size
            val order = aliveP.subList(startIndex, aliveP.size) + aliveP.subList(0, startIndex)

            for (p in order) {
                if (stopRequested) return
                checkPause()
                val res = askAi(p, speechTask(p, r, roundsCount), "speech")
                parseAndApplyNotes(p, res)
                val text = res?.speech?.trim().takeIf { !it.isNullOrBlank() } ?: "[нет ответа от модели]"
                sayMsg(p.id, p.name, text, true)
            }
        }

        sayHead("🗳 Голосование")
        val tally = mutableMapOf<String, Int>()
        for (p in aliveP) {
            if (stopRequested) return
            checkPause()
            val opts = aliveP.filter { it != p }
            val optNames = opts.joinToString(", ") { it.name }
            val res = askAi(p, "Голосование тайное: другие не узнают, за кого ты. За кого голосуешь? Варианты: $optNames.\nФормат: {\"vote\":\"Имя\",\"reason\":\"коротко почему\",\"diary\":\"заметка\"}", null)
            parseAndApplyNotes(p, res)
            val voted = findByName(res?.vote, opts) ?: opts.randomOrNull()
            if (voted != null) {
                tally[voted.name] = (tally[voted.name] ?: 0) + 1
                sayPriv(listOf(p), "твой голос: против ${voted.name}" + (res?.reason?.let { " — $it" } ?: ""), p.name, "day")
            }
        }

        val maxVotes = tally.values.maxOrNull() ?: 0
        val top = tally.filter { it.value == maxVotes }.keys
        if (top.size == 1) {
            val targetName = top.first()
            val victim = aliveP.find { it.name == targetName }
            if (victim != null) {
                victim.alive = false
                val showR = reveal.value == "1"
                victim.dead = "день $day" + if (showR) ", был: ${roleName(victim.role)}" else ""
                saySys("Город изгоняет: ${victim.name}" + if (showR) " (${roleName(victim.role)})" else "")
            }
        } else {
            saySys("Голоса разделились (${top.joinToString(", ")}), никто не выбыл.")
        }
    }

    private suspend fun nightPhase(players: List<Player>) {
        sayHead("🌙 Ночь $day")
        val aliveP = players.filter { it.alive }
        val mafias = aliveP.filter { it.role == "mafia" || it.role == "don" }
        val citizens = aliveP.filter { it.role != "mafia" && it.role != "don" }

        var victim: Player? = null
        val picks = mutableListOf<String>()

        for (m in mafias) {
            if (stopRequested) return
            checkPause()
            val opts = citizens
            val optNames = opts.joinToString(", ") { it.name }
            val res = askAi(m, "Ночь $day. Выбери жертву среди: $optNames." + if (picks.isNotEmpty()) " Напарник уже предложил: ${picks.joinToString(", ")}." else "", null)
            parseAndApplyNotes(m, res)
            val t = findByName(res?.target, opts) ?: opts.randomOrNull()
            if (t != null) {
                victim = t
                picks.add(t.name)
            }
            sayPriv(mafias, "выбирает: ${t?.name}" + (res?.say?.let { " — «$it»" } ?: ""), m.name, "night")
        }

        // Don check
        val don = aliveP.find { it.role == "don" }
        if (don != null) {
            if (stopRequested) return
            checkPause()
            val opts = citizens
            val optNames = opts.joinToString(", ") { it.name }
            val res = askAi(don, "Ночь $day. Ищи комиссара: кого проверяешь? Варианты: $optNames.", null)
            parseAndApplyNotes(don, res)
            val t = findByName(res?.target, opts) ?: opts.randomOrNull()
            if (t != null) {
                val isSheriff = t.role == "sheriff"
                val resText = if (isSheriff) "КОМИССАР" else "не комиссар"
                sayPriv(mafias, "дон проверяет: ${t.name} — $resText", don.name, "night")
                mafias.forEach { it.known.add("Дон проверил в ночь $day: ${t.name} — $resText.") }
            }
        }

        // Doctor
        val doc = aliveP.find { it.role == "doctor" }
        var saved: Player? = null
        if (doc != null) {
            if (stopRequested) return
            checkPause()
            val opts = aliveP.filter { it.name != lastSaveName }
            val optNames = opts.joinToString(", ") { it.name }
            val res = askAi(doc, "Ночь $day. Кого лечишь? Варианты: $optNames.", null)
            parseAndApplyNotes(doc, res)
            saved = findByName(res?.target, opts) ?: opts.randomOrNull()
            if (saved != null) lastSaveName = saved.name
            sayPriv(listOf(doc), "лечит: ${saved?.name}", doc.name, "night")
        }

        // Sheriff
        val sh = aliveP.find { it.role == "sheriff" }
        if (sh != null) {
            if (stopRequested) return
            checkPause()
            val opts = aliveP.filter { it != sh }
            val optNames = opts.joinToString(", ") { it.name }
            val res = askAi(sh, "Ночь $day. Кого проверяешь? Варианты: $optNames.", null)
            parseAndApplyNotes(sh, res)
            val t = findByName(res?.target, opts) ?: opts.randomOrNull()
            if (t != null) {
                val isMaf = t.role == "mafia" || t.role == "don"
                val resText = if (isMaf) "МАФИЯ" else "не мафия"
                sh.known.add("Проверка в ночь $day: ${t.name} — $resText.")
                sayPriv(listOf(sh), "проверка: ${t.name} — $resText", sh.name, "night")
            }
        }

        val showR = reveal.value == "1"
        if (victim != null && victim != saved) {
            victim.alive = false
            victim.dead = "ночь $day" + if (showR) ", был: ${roleName(victim.role)}" else ""
            saySys("Ночью убит: ${victim.name}" + if (showR) " (роль: ${roleName(victim.role)})" else "")
        } else {
            saySys("Этой ночью никто не погиб.")
        }
    }

    private fun checkWin(players: List<Player>): String? {
        val aliveP = players.filter { it.alive }
        val mafiaCount = aliveP.count { it.role == "mafia" || it.role == "don" }
        val citizenCount = aliveP.size - mafiaCount
        return if (mafiaCount == 0) {
            "🌷 Мирные победили: вся мафия выбыла"
        } else if (mafiaCount >= citizenCount) {
            "🖤 Мафия победила: мафии $mafiaCount, остальных $citizenCount"
        } else {
            null
        }
    }

    private fun finishGame(text: String) {
        _gameOver.value = true
        _winText.value = text
        saySys(text)
    }

    private suspend fun checkPause() {
        if (_gamePaused.value) {
            resumeJob = CompletableDeferred()
            _statusText.value = "Пауза..."
            resumeJob?.await()
            _statusText.value = ""
        }
    }

    // --- AI Call Wrapper ---
    private suspend fun askAi(p: Player, task: String, fallbackKey: String?): AiResponse? {
        currentWho = p.name
        _statusText.value = "⏳ ${p.name} · ${if (day > 0) "день $day" else ""}"
        
        val pModel = resolveModel(p.model) ?: return null
        val prov = pModel.first
        val modelName = pModel.second

        val sys = if (sysOn.value == "1") sysP.value.trim() else ""
        var extra = ""
        var th = ""
        val need = mutableListOf<String>()

        if (think.value == "1") {
            _statusText.value = "🧠 ${p.name} думает..."
            val thoughtPrompt = buildPrompt(p, task.split("\nФормат")[0] + "\nСначала подумай. Если нужен полный текст крупного блока заметок, перечисли его id.\nФормат: {\"thoughts\":\"что ты думаешь...\",\"need_blocks\":[\"id\"]}", "", emptyList())
            val rawTh = callChatCompletion(prov, modelName, thoughtPrompt, sys)
            val parsedTh = parseJson(rawTh)
            if (parsedTh != null) {
                th = parsedTh.thoughts?.take(700) ?: ""
                parsedTh.need_blocks?.forEach { need.add(it) }
                extra = "# ТВОИ МЫСЛИ ПЕРЕД ОТВЕТОМ\n$th"
                p.thoughts.add(ThoughtEntry("Д$day", th))
                p.lastTh = th
            }
        }

        _statusText.value = "⏳ ${p.name} отвечает..."
        val prompt = buildPrompt(p, task, extra, need)
        p.last = "Модель: ${p.model}\n\n[USER]\n$prompt"
        p.hist.add(HistEntry("Д$day", p.last, formatNotes(p, p.blocks.map { it.id }), th))
        if (p.hist.size > 40) p.hist.removeAt(0)

        var tries = 0
        while (tries < 3 && !stopRequested) {
            try {
                val raw = callChatCompletion(prov, modelName, prompt, sys)
                val parsed = parseJson(raw)
                if (parsed != null) return parsed
                if (fallbackKey != null) {
                    return AiResponse(speech = raw.take(600), null, null, null, null, null, null, null, null, null, null, null)
                }
                tries++
            } catch (e: Exception) {
                tries++
                delay(1000L * tries)
            }
        }
        return null
    }

    private suspend fun callChatCompletion(prov: ProviderConfig, model: String, prompt: String, sys: String): String {
        val headers = mutableMapOf("Content-Type" to "application/json")
        if (prov.key.isNotBlank()) headers["Authorization"] = "Bearer ${prov.key.trim()}"

        val messages = mutableListOf<ChatMessage>()
        if (sys.isNotBlank() && !prov.noSys) {
            messages.add(ChatMessage("system", sys))
        }
        val userContent = if (sys.isNotBlank() && prov.noSys) "$sys\n\n$prompt" else prompt
        messages.add(ChatMessage("user", userContent))

        val tempVal = if (!prov.noTemp) temp.value.toDoubleOrNull() ?: 0.9 else null
        val maxT = maxTok.value.toIntOrNull()?.takeIf { it > 0 }

        val request = ChatRequest(
            model = model,
            messages = messages,
            temperature = tempVal,
            max_tokens = if (!prov.mct) maxT else null,
            max_completion_tokens = if (prov.mct) maxT else null
        )

        val url = prov.url.trim().removeSuffix("/") + "/chat/completions"
        val resp = api.chatCompletions(url, headers, request)
        if (!resp.isSuccessful) {
            val errBody = resp.errorBody()?.string() ?: ""
            throw Exception("HTTP ${resp.code()} $errBody")
        }
        val body = resp.body() ?: throw Exception("Empty response body")
        val choice = body.choices?.firstOrNull() ?: throw Exception("No choices in response")
        return choice.message?.content ?: ""
    }

    private fun resolveModel(ref: String): Pair<ProviderConfig, String>? {
        val actualRef = if (ref.isBlank()) _mainModel.value else ref
        val parts = actualRef.split("|", limit = 2)
        if (parts.size != 2) return null
        val prov = _providers.value.find { it.id == parts[0] } ?: _providers.value.firstOrNull() ?: return null
        return Pair(prov, parts[1])
    }

    private fun buildPrompt(p: Player, task: String, extra: String, need: List<String>): String {
        val r = rumorsText(p)
        val activeP = _activePlayers.value
        val roleCountStr = activeP.groupingBy { it.role }.eachCount().entries.joinToString(", ") { "${roleName(it.key)} ×${it.value}" }
        val orderStr = activeP.filter { it.alive }.joinToString(" → ") { it.name }

        return (if (r.isNotBlank()) "# СЛУХИ\n$r\n\n" else "") +
                "# ТЫ\n${p.name} — ${p.look}. Роль: ${roleName(p.role)}. ${roleInfo(p.role)}" +
                (if (p.char.isNotBlank() || p.style.isNotBlank()) "\n\n# ХАРАКТЕР И СТИЛЬ (знаешь только ты)\n" + (if (p.char.isNotBlank()) "Характер: ${p.char}\n" else "") + (if (p.style.isNotBlank()) "Стиль: ${p.style}" else "") else "") +
                "\n\n# ПАРТИЯ\nРоли: $roleCountStr. Мафия побеждает, когда её не меньше остальных, мирные — когда мафии нет.\nУчастники:\n" +
                activeP.joinToString("\n") { "- ${it.name}${if (it == p) " (ты)" else ""} — ${it.look} — ${if (it.alive) "в игре" else "выбыл: ${it.dead}"}" } +
                "\nПорядок речей: $orderStr" +
                (if (p.known.isNotEmpty()) "\n\n# ТВОЁ ЛИЧНОЕ ЗНАНИЕ\n" + p.known.joinToString("\n") else "") +
                "\n\n# ХРОНИКА\n" + chronicleText(p) +
                "\n# ТВОИ ЗАМЕТКИ (блоки)\n" + formatNotes(p, need) +
                (if (extra.isNotBlank()) "\n\n$extra" else "") +
                "\n\n# ЗАДАЧА\n$task"
    }

    private fun parseJson(raw: String): AiResponse? {
        try {
            val clean = raw.replace(Regex("<think>[\\s\\S]*?</think>"), "").replace(Regex("```(?:json)?"), "").trim()
            val start = clean.indexOf("{")
            if (start < 0) return null
            var depth = 0
            var inStr = false
            var esc = false
            for (i in start until clean.length) {
                val c = clean[i]
                if (inStr) {
                    if (esc) esc = false
                    else if (c == '\\') esc = true
                    else if (c == '"') inStr = false
                } else {
                    if (c == '"') inStr = true
                    else if (c == '{') depth++
                    else if (c == '}' && --depth == 0) {
                        val jsonStr = clean.substring(start, i + 1)
                        return moshi.adapter(AiResponse::class.java).fromJson(jsonStr)
                    }
                }
            }
        } catch (e: Exception) {}
        return null
    }

    private fun parseAndApplyNotes(p: Player, r: AiResponse?) {
        if (r == null) return
        val A = mutableListOf<String>()
        try {
            r.diary?.let {
                val d = it.take(300)
                if (d.isNotBlank()) {
                    addLine(p, "diary", "[Д$day] $d")
                    A.add("📝 дневник: $d")
                }
            }
            r.suspicions?.forEach { (k, v) ->
                val target = findByName(k, _activePlayers.value)
                if (target != null && target != p) {
                    val comment = when (v) {
                        is Map<*, *> -> v["comment"]?.toString() ?: ""
                        else -> v.toString()
                    }.take(200)
                    setLine(p, "susp", target.name, "- ${target.name}: $comment")
                    A.add("🔎 ${target.name}: $comment")
                }
            }
            r.roles?.forEach { (k, v) ->
                val target = findByName(k, _activePlayers.value)
                if (target != null && target != p) {
                    setLine(p, "guess", target.name, "- ${target.name}: ${v.take(30)}")
                    A.add("🎭 догадка: ${target.name} — ${v.take(30)}")
                }
            }
            r.notes_ops?.forEach { op ->
                val blockId = op.block?.replace(Regex("[^\\w]"), "")?.take(20) ?: return@forEach
                val b = p.blocks.find { it.id == blockId }
                val opName = op.op ?: return@forEach
                val text = op.text?.take(1500) ?: ""
                var ok = false
                if (opName == "create" && b == null && p.blocks.size < 8) {
                    p.blocks.add(GameBlock(blockId, op.title?.take(40) ?: blockId, text))
                    ok = true
                } else if (b != null) {
                    when (opName) {
                        "clear" -> { b.text = ""; ok = true }
                        "rewrite" -> { b.text = text; ok = true }
                        "append" -> { b.text += if (b.text.isNotBlank()) "\n$text" else text; ok = true }
                        "delete" -> {
                            if (!listOf("susp", "quotes", "diary", "guess").contains(blockId)) {
                                p.blocks.remove(b)
                                ok = true
                            }
                        }
                    }
                }
                if (ok) A.add("🧹 блок «$blockId» $opName")
            }
        } catch (e: Exception) {}
        p.lastInner = A
    }

    private fun addLine(p: Player, blockId: String, line: String) {
        val b = p.blocks.find { it.id == blockId } ?: return
        b.text += if (b.text.isNotBlank()) "\n$line" else line
        trimBlock(b)
    }

    private fun setLine(p: Player, blockId: String, key: String, line: String) {
        val b = p.blocks.find { it.id == blockId } ?: return
        val lines = b.text.split("\n").toMutableList()
        val idx = lines.indexOfFirst { it.startsWith("- $key:") }
        if (idx >= 0) lines[idx] = line else lines.add(line)
        b.text = lines.joinToString("\n")
        trimBlock(b)
    }

    private fun trimBlock(b: GameBlock) {
        val cap = blkCap.value.toIntOrNull() ?: 1500
        val lines = b.text.split("\n").toMutableList()
        while (lines.size > 1 && lines.joinToString("\n").length > cap) {
            lines.removeAt(0)
        }
        b.text = lines.joinToString("\n").takeLast(cap)
    }

    private fun formatNotes(p: Player, fullIds: List<String>): String {
        val lim = blkInline.value.toIntOrNull() ?: 700
        return p.blocks.joinToString("\n\n") { b ->
            val h = "[${b.id}] ${b.title}"
            if (b.text.isBlank()) "$h: пусто"
            else if (b.text.length <= lim || fullIds.contains(b.id)) "$h:\n${b.text}"
            else "$h (большой блок, ${b.text.length} симв.):\n…${b.text.takeLast(lim)}"
        }
    }

    private fun chronicleText(p: Player): String {
        val vis = _messages.value.filter { it.ph != "head" && (it.pub || it.to?.contains(p.id) == true) }
        if (vis.isEmpty()) return "Игра только начинается.\n"
        var out = ""
        var cur = ""
        vis.forEach { e ->
            val k = (if (e.ph == "night") "Ночь " else "День ") + e.d
            if (k != cur) {
                cur = k
                out += "\n## $k\n"
            }
            out += "- ${if (e.who != null) "${e.who}: " else ""}${e.t}\n"
        }
        if (out.length > 9000) {
            out = out.takeLast(9000)
            out = "(самые старые события опущены)\n" + out.substringAfter("\n")
        }
        return out
    }

    private fun rumorsText(p: Player): String {
        return _roster.value.filter { it.rumor.isNotBlank() }.joinToString("\n") { "- ${it.name}${if (it == p) " (это про тебя)" else ""}: ${it.rumor}" }
    }

    private fun findByName(name: String?, list: List<Player>): Player? {
        if (name.isNullOrBlank()) return null
        val q = name.lowercase().replace(Regex("[«»\"''().,!?:;*_`\\[\\]]"), " ").trim()
        return list.find { it.name.lowercase() == q }
            ?: list.filter { " $q ".contains(" ${it.name.lowercase()} ") }.maxByOrNull { it.name.length }
            ?: list.find { it.name.lowercase().startsWith(q) }
            ?: list.find { it.name.lowercase().contains(q) }
    }

    private fun roleName(role: String) = when(role) {
        "mafia" -> "Мафия"
        "don" -> "Дон мафии"
        "sheriff" -> "Комиссар"
        "doctor" -> "Доктор"
        else -> "Мирный"
    }

    private fun roleInfo(role: String) = when(role) {
        "don" -> "Ты босс мафии: ночью выбираешь жертву вместе с мафией и дополнительно ищешь комиссара."
        "mafia" -> "Ночью вы с напарниками выбираете жертву. Днём притворяйся мирным."
        "sheriff" -> "Каждую ночь проверяешь одного игрока. Раскрывайся осторожно."
        "doctor" -> "Каждую ночь спасаешь одного игрока (нельзя одного два раза подряд)."
        else -> "Особых способностей нет. Ищи мафию по поведению."
    }

    private fun speechTask(p: Player, r: Int, R: Int): String {
        val mf = p.role == "mafia" || p.role == "don"
        val g = guess.value == "1"
        return "День $day, круг $r/$R. Твоя очередь говорить: 1–4 предложения." +
                (if (mf) " Ты за мафию: не ищи мафию среди своих. В suspicions пиши ошибки других, кто похож на комиссара или доктора." else " В suspicions оцени игроков: 0 — доверяю, 10 — точно мафия.") +
                "\nФормат: {\"speech\":\"текст\",\"suspicions\":{\"Имя\":{\"score\":0,\"comment\":\"почему\"}}," + (if (g) "\"roles\":{\"Имя\":\"Мафия|Дон|Комиссар|Доктор|Мирный\"}," else "") + "\"notes_ops\":[{\"block\":\"id\",\"op\":\"rewrite|append|clear|create|delete\",\"title\":\"для create\",\"text\":\"текст\"}],\"diary\":\"заметка\"}"
    }

    private fun saySys(t: String, pub: Boolean = true) {
        val list = _messages.value.toMutableList()
        list.add(GameMessage(_i = list.size, ph = "day", d = day, t = t, pub = pub))
        _messages.value = list
    }

    private fun sayHead(t: String) {
        val list = _messages.value.toMutableList()
        list.add(GameMessage(_i = list.size, ph = "head", d = day, t = t, pub = true))
        _messages.value = list
    }

    private fun sayMsg(wid: Int, who: String, t: String, pub: Boolean) {
        val list = _messages.value.toMutableList()
        val player = _activePlayers.value.find { it.id == wid }
        list.add(GameMessage(_i = list.size, ph = if (day == 0) "head" else "day", d = day, t = t, pub = pub, wid = wid, who = who, th = player?.lastTh, inner = player?.lastInner))
        _messages.value = list
    }

    private fun sayPriv(to: List<Player>, t: String, who: String, ph: String) {
        val list = _messages.value.toMutableList()
        val player = _activePlayers.value.find { it.name == who }
        list.add(GameMessage(_i = list.size, ph = ph, d = day, t = t, pub = false, to = to.map { it.id }, wid = player?.id, who = who, th = player?.lastTh, inner = player?.lastInner))
        _messages.value = list
    }
}
