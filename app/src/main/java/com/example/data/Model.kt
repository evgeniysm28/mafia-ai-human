package com.example.data

data class Player(
    val id: Int,
    var name: String,
    var look: String,
    var rumor: String,
    var model: String,
    var char: String,
    var style: String,
    var on: Boolean = true,
    var role: String = "citizen",
    var alive: Boolean = true,
    var dead: String = "",
    val known: MutableList<String> = mutableListOf(),
    val blocks: MutableList<GameBlock> = mutableListOf(
        GameBlock("susp", "Подозрения", ""),
        GameBlock("quotes", "Цитаты", ""),
        GameBlock("diary", "Дневник", ""),
        GameBlock("guess", "Догадки о ролях", "")
    ),
    val thoughts: MutableList<ThoughtEntry> = mutableListOf(),
    val hist: MutableList<HistEntry> = mutableListOf(),
    var lastTh: String = "",
    var lastInner: List<String> = emptyList(),
    var last: String = ""
)

data class GameBlock(
    val id: String,
    var title: String,
    var text: String
)

data class ThoughtEntry(
    val at: String,
    val t: String
)

data class HistEntry(
    val at: String,
    val prompt: String,
    val notes: String,
    val th: String
)

data class GameMessage(
    val _i: Int,
    val ph: String, // head, night, day
    val d: Int,
    val t: String,
    val pub: Boolean,
    val to: List<Int>? = null,
    val wid: Int? = null,
    val who: String? = null,
    val th: String? = null,
    val inner: List<String>? = null,
    val warn: Boolean? = null
)

data class ProviderConfig(
    val id: String,
    var name: String,
    var url: String,
    var key: String,
    var fetched: MutableList<String> = mutableListOf(),
    var custom: MutableList<String> = mutableListOf(),
    var hidden: MutableList<String> = mutableListOf(),
    var noTemp: Boolean = false,
    var noSys: Boolean = false,
    var clearCache: Boolean = false,
    var mct: Boolean = false
)

data class AiResponse(
    val speech: String?,
    val suspicions: Map<String, Any>?,
    val quotes: List<QuoteItem>?,
    val roles: Map<String, String>?,
    val notes_ops: List<NoteOp>?,
    val diary: String?,
    val target: String?,
    val say: String?,
    val vote: String?,
    val reason: String?,
    val thoughts: String?,
    val need_blocks: List<String>?
)

data class QuoteItem(
    val who: String?,
    val quote: String?,
    val issue: String?
)

data class NoteOp(
    val block: String?,
    val op: String?,
    val title: String?,
    val text: String?
)
