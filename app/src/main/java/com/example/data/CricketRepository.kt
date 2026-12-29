package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CricketRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireAdminUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must be signed in with Google to modify data.")
    }

    // --- REAL-TIME PUBLIC READ-ONLY STREAMS (EXACT pitch-stats COLLECTIONS) ---

    fun observeMatches(pageLimit: Long = DEFAULT_LIMIT): Flow<List<MatchRecord>> {
        return db.collection(COLLECTION_MATCHES)
            .limit(pageLimit)
            .snapshots()
            .map { snap ->
                snap.documents.map { MatchRecord.fromSnapshot(it) }
                    .sortedWith(
                        compareByDescending<MatchRecord> { it.matchDate }
                            .thenByDescending { it.updatedAt?.seconds ?: 0L }
                            .thenBy { it.matchNo }
                    )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                handleFirestoreError(fsError ?: error, OperationType.LIST, COLLECTION_MATCHES)
                throw error
            }
    }

    fun observePlayers(): Flow<List<PlayerRecord>> {
        return db.collection(COLLECTION_PLAYERS)
            .snapshots()
            .map { snap ->
                snap.documents.map { PlayerRecord.fromSnapshot(it) }
                    .sortedBy { it.playerId }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                handleFirestoreError(fsError ?: error, OperationType.LIST, COLLECTION_PLAYERS)
                throw error
            }
    }

    fun observePitchReports(): Flow<List<PitchReport>> {
        return db.collection(COLLECTION_PITCH_REPORTS)
            .snapshots()
            .map { snap ->
                snap.documents.map { PitchReport.fromSnapshot(it) }
                    .sortedWith(compareBy<PitchReport> { it.venue }.thenBy { it.pitchNo })
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                handleFirestoreError(fsError ?: error, OperationType.LIST, COLLECTION_PITCH_REPORTS)
                throw error
            }
    }

    // --- ADMIN VERIFICATION ---

    suspend fun verifyIsAdmin(uid: String, email: String?, emailVerified: Boolean): Boolean {
        if (emailVerified && email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        val path = "$COLLECTION_ADMINS/$uid"
        return try {
            db.collection(COLLECTION_ADMINS).document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    // --- MERGE-SAFE MATCH WRITES (NEVER DROPS EXISTING FIELDS OR NESTED INNINGS) ---

    suspend fun saveMatch(record: MatchRecord, isNew: Boolean): Result<String> {
        val docId = if (!isNew && record.id.isNotBlank()) {
            record.id
        } else {
            toFirestoreSlug(
                listOf(record.leagueName, record.matchNo, record.team1, record.team2)
                    .filter { it.isNotBlank() }
                    .joinToString("_")
            )
        }
        val docPath = "$COLLECTION_MATCHES/$docId"
        return try {
            requireAdminUid()
            require(record.team1.isNotBlank() && record.team2.isNotBlank()) {
                "Both Team 1 and Team 2 are required."
            }
            require(record.venue.isNotBlank()) { "Venue is required." }

            val payload = mutableMapOf<String, Any>(
                "team1" to record.team1.trim(),
                "team2" to record.team2.trim(),
                "venue" to record.venue.trim(),
                "format" to record.format.trim().ifBlank { "T20" },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) payload["createdAt"] = FieldValue.serverTimestamp()

            fun putOptional(key: String, value: String) {
                val t = value.trim()
                if (t.isNotEmpty()) payload[key] = t
            }
            putOptional("leagueType", record.leagueType)
            putOptional("leagueName", record.leagueName)
            putOptional("matchNo", record.matchNo)
            putOptional("pitchNo", record.pitchNo)
            putOptional("pitchTrack", record.pitchTrack)
            putOptional("timeOfDay", record.timeOfDay)
            putOptional("pitchCondition", record.pitchCondition)
            putOptional("winner", record.winner)
            putOptional("matchResultMeta", record.matchResultMeta)
            putOptional("matchDate", record.matchDate)
            putOptional("season", record.season)
            putOptional("status", record.status)

            record.inn1?.takeIf { it.hasAnyData }?.let {
                payload["inn1"] = it.toMergeMap()
            }
            record.inn2?.takeIf { it.hasAnyData }?.let {
                payload["inn2"] = it.toMergeMap()
            }

            // SetOptions.merge() preserves every existing field untouched!
            db.collection(COLLECTION_MATCHES)
                .document(docId)
                .set(payload, SetOptions.merge())
                .await()

            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> {
        val docPath = "$COLLECTION_MATCHES/$matchId"
        return try {
            requireAdminUid()
            db.collection(COLLECTION_MATCHES).document(matchId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- MERGE-SAFE PLAYER WRITES (PERMANENT NUMERIC playerId) ---

    suspend fun savePlayer(player: PlayerRecord, isNew: Boolean): Result<String> {
        val docId = if (!isNew && player.docId.isNotBlank()) {
            player.docId
        } else {
            "player_${player.playerId}"
        }
        val docPath = "$COLLECTION_PLAYERS/$docId"
        return try {
            requireAdminUid()
            require(player.playerId >= 1L) { "Numeric Player ID must be >= 1." }
            require(player.name.isNotBlank()) { "Player name is required." }

            val payload = mutableMapOf<String, Any>(
                "playerId" to player.playerId,
                "name" to player.name.trim(),
                "aliases" to player.aliases.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            fun putOpt(k: String, v: String) {
                val t = v.trim()
                if (t.isNotEmpty()) payload[k] = t
            }
            putOpt("role", player.role)
            putOpt("batStyle", player.batStyle)
            putOpt("batPos", player.batPos)
            putOpt("bowlType", player.bowlType)
            putOpt("bowlStyle", player.bowlStyle)
            putOpt("team", player.team)
            putOpt("country", player.country)

            db.collection(COLLECTION_PLAYERS)
                .document(docId)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePlayer(docId: String): Result<Unit> {
        val docPath = "$COLLECTION_PLAYERS/$docId"
        return try {
            requireAdminUid()
            db.collection(COLLECTION_PLAYERS).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- MERGE-SAFE PITCH REPORT WRITES ---

    suspend fun savePitchReport(report: PitchReport, isNew: Boolean): Result<String> {
        val docId = if (!isNew && report.id.isNotBlank()) {
            report.id
        } else {
            toFirestoreSlug("${report.venue}_p_${report.pitchNo}")
        }
        val docPath = "$COLLECTION_PITCH_REPORTS/$docId"
        return try {
            requireAdminUid()
            require(report.venue.isNotBlank()) { "Venue is required." }
            require(report.pitchNo.isNotBlank()) { "Pitch number is required." }

            val payload = mutableMapOf<String, Any>(
                "venue" to report.venue.trim(),
                "pitchNo" to report.pitchNo.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            fun putOpt(k: String, v: String) {
                val t = v.trim()
                if (t.isNotEmpty()) payload[k] = t
            }
            putOpt("pitchTrack", report.pitchTrack)
            putOpt("pitchCondition", report.pitchCondition)
            putOpt("tossTrend", report.tossTrend)
            putOpt("notes", report.notes)
            report.avgFirstInn?.let { payload["avgFirstInn"] = it }
            report.avgSecondInn?.let { payload["avgSecondInn"] = it }
            report.paceWktPct?.let { payload["paceWktPct"] = it }
            report.spinWktPct?.let { payload["spinWktPct"] = it }

            db.collection(COLLECTION_PITCH_REPORTS)
                .document(docId)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePitchReport(reportId: String): Result<Unit> {
        val docPath = "$COLLECTION_PITCH_REPORTS/$reportId"
        return try {
            requireAdminUid()
            db.collection(COLLECTION_PITCH_REPORTS).document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- ADMIN-ONLY ONE-TAP SAMPLE SEEDER (Uses exact pitch-stats schema) ---

    suspend fun seedSamplePitchStatsDataset(): Result<Int> {
        return try {
            requireAdminUid()
            val batch = db.batch()

            // Players
            val players = listOf(
                mapOf(
                    "playerId" to 101L, "name" to "Rohit Sharma", "role" to "Batter",
                    "batStyle" to "Right-Hand Bat", "batPos" to "Opener",
                    "bowlType" to "Spin", "bowlStyle" to "Right-Arm Offbreak",
                    "team" to "Mumbai Indians", "country" to "India",
                    "aliases" to listOf("R. Sharma", "Hitman"),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "playerId" to 102L, "name" to "Jasprit Bumrah", "role" to "Bowler",
                    "batStyle" to "Right-Hand Bat", "batPos" to "Lower Order",
                    "bowlType" to "Pace", "bowlStyle" to "Right-Arm Fast",
                    "team" to "Mumbai Indians", "country" to "India",
                    "aliases" to listOf("J. Bumrah", "Boom"),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "playerId" to 103L, "name" to "Ruturaj Gaikwad", "role" to "Batter",
                    "batStyle" to "Right-Hand Bat", "batPos" to "Opener",
                    "bowlType" to "Spin", "bowlStyle" to "Right-Arm Offbreak",
                    "team" to "Chennai Super Kings", "country" to "India",
                    "aliases" to listOf("R. Gaikwad"),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "playerId" to 104L, "name" to "Ravindra Jadeja", "role" to "All-Rounder",
                    "batStyle" to "Left-Hand Bat", "batPos" to "Middle Order",
                    "bowlType" to "Spin", "bowlStyle" to "Slow Left-Arm Orthodox",
                    "team" to "Chennai Super Kings", "country" to "India",
                    "aliases" to listOf("R. Jadeja", "Jaddu"),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "playerId" to 105L, "name" to "Virat Kohli", "role" to "Batter",
                    "batStyle" to "Right-Hand Bat", "batPos" to "Top Order",
                    "bowlType" to "Pace", "bowlStyle" to "Right-Arm Medium",
                    "team" to "Royal Challengers Bengaluru", "country" to "India",
                    "aliases" to listOf("V. Kohli"),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "playerId" to 106L, "name" to "Pat Cummins", "role" to "Bowler",
                    "batStyle" to "Right-Hand Bat", "batPos" to "Lower Order",
                    "bowlType" to "Pace", "bowlStyle" to "Right-Arm Fast",
                    "team" to "Australia", "country" to "Australia",
                    "aliases" to listOf("P. Cummins"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            players.forEach { p ->
                val id = "player_${p["playerId"]}"
                batch.set(db.collection(COLLECTION_PLAYERS).document(id), p, SetOptions.merge())
            }

            // Pitch Reports
            val reports = listOf(
                "wankhede_mumbai_p3" to mapOf(
                    "venue" to "Wankhede Stadium, Mumbai", "pitchNo" to "3",
                    "pitchTrack" to "Red Soil",
                    "pitchCondition" to "True bounce · High scoring under lights",
                    "avgFirstInn" to 184.5, "avgSecondInn" to 176.2,
                    "paceWktPct" to 69.0, "spinWktPct" to 31.0,
                    "tossTrend" to "Chasing sides won 63% of night T20s",
                    "notes" to "Early swing for new-ball pacers in overs 1-3; heavy dew assists strokeplay after over 12.",
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "chepauk_chennai_p5" to mapOf(
                    "venue" to "MA Chidambaram Stadium, Chennai", "pitchNo" to "5",
                    "pitchTrack" to "Black Soil",
                    "pitchCondition" to "Dry surface · Spin dominant in middle overs",
                    "avgFirstInn" to 161.0, "avgSecondInn" to 148.5,
                    "paceWktPct" to 38.0, "spinWktPct" to 62.0,
                    "tossTrend" to "Teams batting first won 58% defending totals",
                    "notes" to "Grip and sharp turn develop rapidly from over 7 onward. Cutters hold on the surface.",
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "mcg_melbourne_p2" to mapOf(
                    "venue" to "Melbourne Cricket Ground", "pitchNo" to "2",
                    "pitchTrack" to "Drop-in Clay",
                    "pitchCondition" to "Extra bounce · Large square boundaries",
                    "avgFirstInn" to 168.0, "avgSecondInn" to 159.0,
                    "paceWktPct" to 74.0, "spinWktPct" to 26.0,
                    "tossTrend" to "Balanced toss split across day-night fixtures",
                    "notes" to "Hard lengths and bouncers effective throughout; running between wickets crucial.",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            reports.forEach { (id, map) ->
                batch.set(db.collection(COLLECTION_PITCH_REPORTS).document(id), map, SetOptions.merge())
            }

            // Full Matches with inn1 & inn2
            val match1 = mapOf(
                "leagueType" to "Franchise",
                "format" to "T20",
                "leagueName" to "IPL",
                "matchNo" to "14",
                "team1" to "Mumbai Indians",
                "team2" to "Chennai Super Kings",
                "venue" to "Wankhede Stadium, Mumbai",
                "pitchNo" to "3",
                "pitchTrack" to "Red Soil",
                "timeOfDay" to "Night",
                "pitchCondition" to "True Bounce · Batting Friendly",
                "winner" to "Mumbai Indians",
                "matchResultMeta" to "MI won by 6 wickets (7 balls remaining)",
                "matchDate" to "2026-04-12",
                "season" to "2026",
                "status" to "Completed",
                "inn1" to mapOf(
                    "runs" to 184, "wkts" to 6, "overs" to 20.0,
                    "extras" to 9, "extrasDetail" to "w 5, lb 3, nb 1",
                    "pacers" to 4, "spinners" to 2,
                    "ov6" to 54, "ov10" to 91, "ov15" to 136, "ov20" to 184,
                    "ov6Wkt" to 1, "ov10Wkt" to 2, "ov15Wkt" to 4, "ov20Wkt" to 6,
                    "batters" to listOf(
                        mapOf("playerId" to 103L, "name" to "Ruturaj Gaikwad", "r" to 68, "b" to 44, "fours" to 7, "sixes" to 3, "status" to "out", "dismissalMode" to "caught", "dismissalText" to "c Tilak b Bumrah", "dismissedBy" to "Jasprit Bumrah"),
                        mapOf("playerId" to 104L, "name" to "Ravindra Jadeja", "r" to 42, "b" to 25, "fours" to 4, "sixes" to 2, "status" to "not out", "dismissalMode" to "", "dismissalText" to "not out", "dismissedBy" to "")
                    ),
                    "bowlers" to listOf(
                        mapOf("playerId" to 102L, "name" to "Jasprit Bumrah", "o" to 4.0, "m" to 0, "r" to 24, "w" to 3, "bowlType" to "Pace", "dismissals" to listOf("Ruturaj Gaikwad", "D. Mitchell", "MS Dhoni"))
                    ),
                    "fallOfWickets" to listOf("1-48 (4.4 ov)", "2-94 (10.3 ov)", "3-138 (15.2 ov)", "4-162 (17.5 ov)"),
                    "partialSessions" to listOf("Powerplay: 54/1 (9.0 RPO)", "Middle: 82/3", "Death: 48/2")
                ),
                "inn2" to mapOf(
                    "runs" to 187, "wkts" to 4, "overs" to 18.5,
                    "extras" to 6, "extrasDetail" to "w 4, lb 2",
                    "pacers" to 3, "spinners" to 2,
                    "ov6" to 61, "ov10" to 104, "ov15" to 152, "ov20" to 187,
                    "ov6Wkt" to 1, "ov10Wkt" to 1, "ov15Wkt" to 3, "ov20Wkt" to 4,
                    "batters" to listOf(
                        mapOf("playerId" to 101L, "name" to "Rohit Sharma", "r" to 79, "b" to 47, "fours" to 8, "sixes" to 4, "status" to "out", "dismissalMode" to "lbw", "dismissalText" to "lbw b Jadeja", "dismissedBy" to "Ravindra Jadeja")
                    ),
                    "bowlers" to listOf(
                        mapOf("playerId" to 104L, "name" to "Ravindra Jadeja", "o" to 4.0, "m" to 0, "r" to 29, "w" to 2, "bowlType" to "Spin", "dismissals" to listOf("Rohit Sharma", "I. Kishan"))
                    ),
                    "fallOfWickets" to listOf("1-61 (6.0 ov)", "2-118 (11.4 ov)"),
                    "partialSessions" to listOf("Powerplay: 61/1", "Chase completed over 18.5")
                ),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val match2 = mapOf(
                "leagueType" to "International",
                "format" to "ODI",
                "leagueName" to "Champions Series",
                "matchNo" to "2",
                "team1" to "India",
                "team2" to "Australia",
                "venue" to "Melbourne Cricket Ground",
                "pitchNo" to "2",
                "pitchTrack" to "Drop-in Clay",
                "timeOfDay" to "Day/Night",
                "pitchCondition" to "Extra Bounce · Pace Assist",
                "winner" to "",
                "matchResultMeta" to "",
                "matchDate" to "2026-12-29",
                "season" to "2026",
                "status" to "Live",
                "inn1" to mapOf(
                    "runs" to 164, "wkts" to 3, "overs" to 28.4,
                    "extras" to 11, "extrasDetail" to "w 7, lb 4",
                    "pacers" to 3, "spinners" to 1,
                    "ov6" to 34, "ov10" to 58, "ov15" to 89, "ov20" to 118,
                    "ov6Wkt" to 0, "ov10Wkt" to 1, "ov15Wkt" to 2, "ov20Wkt" to 2,
                    "batters" to listOf(
                        mapOf("playerId" to 105L, "name" to "Virat Kohli", "r" to 72, "b" to 69, "fours" to 6, "sixes" to 1, "status" to "not out", "dismissalMode" to "", "dismissalText" to "batting", "dismissedBy" to "")
                    ),
                    "bowlers" to listOf(
                        mapOf("playerId" to 106L, "name" to "Pat Cummins", "o" to 7.0, "m" to 1, "r" to 32, "w" to 2, "bowlType" to "Pace", "dismissals" to listOf("S. Gill"))
                    ),
                    "fallOfWickets" to listOf("1-49 (8.2 ov)", "2-82 (13.5 ov)"),
                    "partialSessions" to listOf("Live at 28.4 overs")
                ),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val match3 = mapOf(
                "leagueType" to "Franchise",
                "format" to "T20",
                "leagueName" to "IPL",
                "matchNo" to "21",
                "team1" to "Chennai Super Kings",
                "team2" to "Royal Challengers Bengaluru",
                "venue" to "MA Chidambaram Stadium, Chennai",
                "pitchNo" to "5",
                "pitchTrack" to "Black Soil",
                "timeOfDay" to "Night",
                "pitchCondition" to "Spin Friendly · Dry Strip",
                "winner" to "",
                "matchResultMeta" to "",
                "matchDate" to "2027-01-03",
                "season" to "2027",
                "status" to "Upcoming",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            batch.set(db.collection(COLLECTION_MATCHES).document("ipl_14_mi_csk"), match1, SetOptions.merge())
            batch.set(db.collection(COLLECTION_MATCHES).document("champ_2_ind_aus"), match2, SetOptions.merge())
            batch.set(db.collection(COLLECTION_MATCHES).document("ipl_21_csk_rcb"), match3, SetOptions.merge())
            batch.commit().await()
            Result.success(3)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_pitch_stats_dataset")
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_MATCHES = "matches"
        const val COLLECTION_PLAYERS = "players"
        const val COLLECTION_PITCH_REPORTS = "pitchReports"
        const val COLLECTION_ADMINS = "admins"
        const val DEFAULT_LIMIT = 200L
        const val BOOTSTRAP_ADMIN_EMAIL = "acquaflo45@gmail.com"
    }
}
