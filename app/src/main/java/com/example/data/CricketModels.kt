package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties

// Safe numeric coercion helpers (Firestore returns Long/Double or String)
fun Any?.asInt(default: Int = 0): Int = when (this) {
    is Number -> this.toInt()
    is String -> this.toIntOrNull() ?: this.toDoubleOrNull()?.toInt() ?: default
    else -> default
}

fun Any?.asLong(default: Long = 0L): Long = when (this) {
    is Number -> this.toLong()
    is String -> this.toLongOrNull() ?: default
    else -> default
}

fun Any?.asDouble(default: Double = 0.0): Double = when (this) {
    is Number -> this.toDouble()
    is String -> this.toDoubleOrNull() ?: default
    else -> default
}

fun Any?.asStr(default: String = ""): String = when (this) {
    null -> default
    is String -> this
    else -> this.toString()
}

@Keep
@IgnoreExtraProperties
data class BatterEntry(
    val playerId: Long = 0L,
    val name: String = "",
    val r: Int = 0,
    val b: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val status: String = "",
    val dismissalMode: String = "",
    val dismissalText: String = "",
    val dismissedBy: String = ""
) {
    val strikeRate: Double
        get() = if (b > 0) (r.toDouble() / b.toDouble()) * 100.0 else 0.0

    fun toMap(): Map<String, Any> = buildMap {
        if (playerId > 0L) put("playerId", playerId)
        put("name", name)
        put("r", r)
        put("b", b)
        put("fours", fours)
        put("sixes", sixes)
        if (status.isNotBlank()) put("status", status)
        if (dismissalMode.isNotBlank()) put("dismissalMode", dismissalMode)
        if (dismissalText.isNotBlank()) put("dismissalText", dismissalText)
        if (dismissedBy.isNotBlank()) put("dismissedBy", dismissedBy)
    }

    companion object {
        fun fromMap(map: Map<*, *>): BatterEntry = BatterEntry(
            playerId = map["playerId"].asLong(),
            name = map["name"].asStr(),
            r = map["r"].asInt(),
            b = map["b"].asInt(),
            fours = map["fours"].asInt(),
            sixes = map["sixes"].asInt(),
            status = map["status"].asStr(),
            dismissalMode = map["dismissalMode"].asStr(),
            dismissalText = map["dismissalText"].asStr(),
            dismissedBy = map["dismissedBy"].asStr()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class BowlerEntry(
    val playerId: Long = 0L,
    val name: String = "",
    val o: Double = 0.0,
    val m: Int = 0,
    val r: Int = 0,
    val w: Int = 0,
    val bowlType: String = "",
    val dismissals: List<String> = emptyList()
) {
    val economy: Double
        get() {
            val wholeOvers = o.toInt()
            val balls = ((o - wholeOvers) * 10).toInt().coerceIn(0, 5)
            val totalOvers = wholeOvers + (balls / 6.0)
            return if (totalOvers > 0.0) r.toDouble() / totalOvers else 0.0
        }

    fun toMap(): Map<String, Any> = buildMap {
        if (playerId > 0L) put("playerId", playerId)
        put("name", name)
        put("o", o)
        put("m", m)
        put("r", r)
        put("w", w)
        if (bowlType.isNotBlank()) put("bowlType", bowlType)
        put("dismissals", dismissals)
    }

    companion object {
        fun fromMap(map: Map<*, *>): BowlerEntry = BowlerEntry(
            playerId = map["playerId"].asLong(),
            name = map["name"].asStr(),
            o = map["o"].asDouble(),
            m = map["m"].asInt(),
            r = map["r"].asInt(),
            w = map["w"].asInt(),
            bowlType = map["bowlType"].asStr(),
            dismissals = (map["dismissals"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FallOfWicket(
    val label: String = "",
    val score: String = "",
    val over: String = "",
    val batter: String = ""
) {
    companion object {
        fun fromAny(item: Any?): FallOfWicket = when (item) {
            is Map<*, *> -> FallOfWicket(
                label = item["wkt"]?.let { "W$it" } ?: item["label"].asStr(),
                score = item["score"].asStr(),
                over = item["over"].asStr(),
                batter = item["batter"].asStr().ifBlank { item["player"].asStr() }
            )
            is String -> FallOfWicket(label = item)
            else -> FallOfWicket()
        }
    }
}

@Keep
@IgnoreExtraProperties
data class InningsData(
    val runs: Int = 0,
    val wkts: Int = 0,
    val overs: Double = 0.0,
    val extras: Int = 0,
    val extrasDetail: String = "",
    val pacers: Int = 0,
    val spinners: Int = 0,
    val ov6: Int? = null,
    val ov10: Int? = null,
    val ov15: Int? = null,
    val ov20: Int? = null,
    val ov6Wkt: Int? = null,
    val ov10Wkt: Int? = null,
    val ov15Wkt: Int? = null,
    val ov20Wkt: Int? = null,
    val batters: List<BatterEntry> = emptyList(),
    val bowlers: List<BowlerEntry> = emptyList(),
    val fallOfWickets: List<FallOfWicket> = emptyList(),
    val partialSessions: List<String> = emptyList(),
    val rawExtra: Map<String, Any?> = emptyMap()
) {
    val scoreDisplay: String
        get() = "$runs/$wkts (${formatOvers(overs)})"

    val hasAnyData: Boolean
        get() = runs > 0 || wkts > 0 || overs > 0.0 || batters.isNotEmpty() || bowlers.isNotEmpty()

    fun toMergeMap(): Map<String, Any?> {
        val merged = rawExtra.toMutableMap()
        merged["runs"] = runs
        merged["wkts"] = wkts
        merged["overs"] = overs
        merged["extras"] = extras
        if (extrasDetail.isNotBlank()) merged["extrasDetail"] = extrasDetail
        merged["pacers"] = pacers
        merged["spinners"] = spinners
        ov6?.let { merged["ov6"] = it }
        ov10?.let { merged["ov10"] = it }
        ov15?.let { merged["ov15"] = it }
        ov20?.let { merged["ov20"] = it }
        ov6Wkt?.let { merged["ov6Wkt"] = it }
        ov10Wkt?.let { merged["ov10Wkt"] = it }
        ov15Wkt?.let { merged["ov15Wkt"] = it }
        ov20Wkt?.let { merged["ov20Wkt"] = it }
        merged["batters"] = batters.map { it.toMap() }
        merged["bowlers"] = bowlers.map { it.toMap() }
        if (fallOfWickets.isNotEmpty() && !merged.containsKey("fallOfWickets")) {
            merged["fallOfWickets"] = fallOfWickets.map { it.label }
        }
        return merged.filterValues { it != null }
    }

    companion object {
        private val KNOWN_KEYS = setOf(
            "runs", "wkts", "overs", "extras", "extrasDetail", "pacers", "spinners",
            "ov6", "ov10", "ov15", "ov20", "ov6Wkt", "ov10Wkt", "ov15Wkt", "ov20Wkt",
            "batters", "bowlers"
        )

        fun formatOvers(overs: Double): String {
            return if (overs % 1.0 == 0.0) overs.toInt().toString() else "%.1f".format(overs)
        }

        fun fromMap(raw: Any?): InningsData? {
            val map = raw as? Map<*, *> ?: return null
            val extra = mutableMapOf<String, Any?>()
            map.forEach { (k, v) ->
                val key = k?.toString() ?: return@forEach
                if (key !in KNOWN_KEYS) extra[key] = v
            }
            return InningsData(
                runs = map["runs"].asInt(),
                wkts = map["wkts"].asInt(),
                overs = map["overs"].asDouble(),
                extras = map["extras"].asInt(),
                extrasDetail = map["extrasDetail"].asStr(),
                pacers = map["pacers"].asInt(),
                spinners = map["spinners"].asInt(),
                ov6 = map["ov6"]?.let { it.asInt() },
                ov10 = map["ov10"]?.let { it.asInt() },
                ov15 = map["ov15"]?.let { it.asInt() },
                ov20 = map["ov20"]?.let { it.asInt() },
                ov6Wkt = map["ov6Wkt"]?.let { it.asInt() },
                ov10Wkt = map["ov10Wkt"]?.let { it.asInt() },
                ov15Wkt = map["ov15Wkt"]?.let { it.asInt() },
                ov20Wkt = map["ov20Wkt"]?.let { it.asInt() },
                batters = (map["batters"] as? List<*>)
                    ?.mapNotNull { (it as? Map<*, *>)?.let(BatterEntry::fromMap) }
                    ?: emptyList(),
                bowlers = (map["bowlers"] as? List<*>)
                    ?.mapNotNull { (it as? Map<*, *>)?.let(BowlerEntry::fromMap) }
                    ?: emptyList(),
                fallOfWickets = (map["fallOfWickets"] as? List<*>)
                    ?.map(FallOfWicket::fromAny)
                    ?.filter { it.label.isNotBlank() || it.score.isNotBlank() }
                    ?: emptyList(),
                partialSessions = (map["partialSessions"] as? List<*>)
                    ?.mapNotNull { item ->
                        when (item) {
                            is String -> item
                            is Map<*, *> -> item.entries.joinToString(" · ") { "${it.key}: ${it.value}" }
                            else -> item?.toString()
                        }
                    } ?: emptyList(),
                rawExtra = extra
            )
        }
    }
}

data class MatchRecord(
    val id: String = "",
    val leagueType: String = "",
    val format: String = "T20",
    val leagueName: String = "",
    val matchNo: String = "",
    val team1: String = "",
    val team2: String = "",
    val venue: String = "",
    val pitchNo: String = "",
    val pitchTrack: String = "",
    val timeOfDay: String = "",
    val pitchCondition: String = "",
    val winner: String = "",
    val matchResultMeta: String = "",
    val matchDate: String = "",
    val season: String = "",
    val status: String = "",
    val inn1: InningsData? = null,
    val inn2: InningsData? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val displayTitle: String
        get() = "$team1 vs $team2"

    val inferredStatus: String
        get() = when {
            status.isNotBlank() -> status
            winner.isNotBlank() || matchResultMeta.isNotBlank() -> "Completed"
            inn1?.hasAnyData == true || inn2?.hasAnyData == true -> "Live"
            else -> "Upcoming"
        }

    val matchCodeLabel: String
        get() = listOfNotNull(
            leagueName.takeIf { it.isNotBlank() },
            matchNo.takeIf { it.isNotBlank() }?.let { "#$it" }
        ).joinToString(" ").ifBlank { id }

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): MatchRecord {
            val data = doc.data ?: emptyMap<String, Any>()
            return MatchRecord(
                id = doc.id,
                leagueType = data["leagueType"].asStr(),
                format = data["format"].asStr("T20").ifBlank { "T20" },
                leagueName = data["leagueName"].asStr(),
                matchNo = data["matchNo"].asStr(),
                team1 = data["team1"].asStr(),
                team2 = data["team2"].asStr(),
                venue = data["venue"].asStr(),
                pitchNo = data["pitchNo"].asStr(),
                pitchTrack = data["pitchTrack"].asStr(),
                timeOfDay = data["timeOfDay"].asStr(),
                pitchCondition = data["pitchCondition"].asStr(),
                winner = data["winner"].asStr(),
                matchResultMeta = data["matchResultMeta"].asStr(),
                matchDate = data["matchDate"].asStr(),
                season = data["season"].asStr(),
                status = data["status"].asStr(),
                inn1 = InningsData.fromMap(data["inn1"]),
                inn2 = InningsData.fromMap(data["inn2"]),
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}

data class PlayerRecord(
    val docId: String = "",
    val playerId: Long = 0L,
    val name: String = "",
    val role: String = "",
    val batStyle: String = "",
    val batPos: String = "",
    val bowlType: String = "",
    val bowlStyle: String = "",
    val team: String = "",
    val country: String = "",
    val aliases: List<String> = emptyList(),
    val updatedAt: Timestamp? = null
) {
    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): PlayerRecord {
            val data = doc.data ?: emptyMap<String, Any>()
            return PlayerRecord(
                docId = doc.id,
                playerId = data["playerId"].asLong(),
                name = data["name"].asStr(),
                role = data["role"].asStr(),
                batStyle = data["batStyle"].asStr(),
                batPos = data["batPos"].asStr(),
                bowlType = data["bowlType"].asStr(),
                bowlStyle = data["bowlStyle"].asStr(),
                team = data["team"].asStr(),
                country = data["country"].asStr(),
                aliases = (data["aliases"] as? List<*>)
                    ?.mapNotNull { it?.toString()?.takeIf { s -> s.isNotBlank() } }
                    ?: emptyList(),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}

data class PitchReport(
    val id: String = "",
    val venue: String = "",
    val pitchNo: String = "",
    val pitchTrack: String = "",
    val pitchCondition: String = "",
    val avgFirstInn: Double? = null,
    val avgSecondInn: Double? = null,
    val paceWktPct: Double? = null,
    val spinWktPct: Double? = null,
    val tossTrend: String = "",
    val notes: String = "",
    val updatedAt: Timestamp? = null
) {
    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): PitchReport {
            val data = doc.data ?: emptyMap<String, Any>()
            return PitchReport(
                id = doc.id,
                venue = data["venue"].asStr(),
                pitchNo = data["pitchNo"].asStr(),
                pitchTrack = data["pitchTrack"].asStr(),
                pitchCondition = data["pitchCondition"].asStr(),
                avgFirstInn = data["avgFirstInn"]?.let { it.asDouble() },
                avgSecondInn = data["avgSecondInn"]?.let { it.asDouble() },
                paceWktPct = data["paceWktPct"]?.let { it.asDouble() },
                spinWktPct = data["spinWktPct"]?.let { it.asDouble() },
                tossTrend = data["tossTrend"].asStr(),
                notes = data["notes"].asStr(),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}

data class MatchFilterState(
    val searchQuery: String = "",
    val leagueNames: Set<String> = emptySet(),
    val leagueType: String? = null,
    val formats: Set<String> = emptySet(),
    val team: String? = null,
    val venue: String? = null,
    val pitchNo: String? = null,
    val pitchTrack: String? = null,
    val timeOfDay: String? = null,
    val season: String? = null,
    val status: String? = null,
    val matchDate: String? = null
) {
    val activeCategoryCount: Int
        get() = listOfNotNull(
            leagueNames.takeIf { it.isNotEmpty() },
            leagueType?.takeIf { it.isNotBlank() },
            formats.takeIf { it.isNotEmpty() },
            team?.takeIf { it.isNotBlank() },
            venue?.takeIf { it.isNotBlank() },
            pitchNo?.takeIf { it.isNotBlank() },
            pitchTrack?.takeIf { it.isNotBlank() },
            timeOfDay?.takeIf { it.isNotBlank() },
            season?.takeIf { it.isNotBlank() },
            status?.takeIf { it.isNotBlank() },
            matchDate?.takeIf { it.isNotBlank() }
        ).size

    val hasActiveFilters: Boolean
        get() = activeCategoryCount > 0 || searchQuery.isNotBlank()
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun toFirestoreSlug(raw: String): String {
    val cleaned = raw.trim().lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(100)
    return cleaned.ifEmpty { "doc_${System.currentTimeMillis()}" }
}
