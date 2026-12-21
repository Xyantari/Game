package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class ReefRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlayerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRuns(userId: String): Flow<List<RunRecord>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/runs"
        emitAll(
            db.collection("users").document(userId).collection("runs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RunRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(userId: String, rawDisplayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = (rawDisplayName?.trim()?.take(48)?.ifBlank { null }) ?: "Командир Рифа"
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "pearls" to 15L,
                    "totalPearlsEarned" to 15L,
                    "totalKills" to 0L,
                    "totalRuns" to 0L,
                    "bestWaveCanyon" to 0L,
                    "bestWaveTwin" to 0L,
                    "bestWaveRift" to 0L,
                    "bestScore" to 0L,
                    "unlockedMaps" to listOf("canyon"),
                    "lvlStartEssence" to 0L,
                    "lvlCoreHp" to 0L,
                    "lvlTowerDamage" to 0L,
                    "lvlPearlYield" to 0L,
                    "lvlUpgradeDiscount" to 0L,
                    "lvlAbilityPower" to 0L,
                    "lvlInterestRate" to 0L,
                    "lvlRelicMastery" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseUpgrade(
        profile: PlayerProfile,
        upgrade: ReefUpgradeType
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            check(currentUid == profile.userId) { "Profile owner mismatch" }
            val currentLevel = profile.levelOf(upgrade)
            require(currentLevel < upgrade.maxLevel) { "Улучшение уже на максимальном уровне" }
            val cost = upgrade.costForNextLevel(currentLevel)
            require(profile.pearls >= cost) { "Недостаточно Абиссального Жемчуга" }

            val newPearls = (profile.pearls - cost).coerceAtLeast(0L)
            val newLevel = (currentLevel + 1).toLong().coerceIn(0L, 10L)

            db.collection("users").document(currentUid)
                .update(
                    mapOf(
                        "pearls" to newPearls,
                        upgrade.firestoreField to newLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlockMap(
        profile: PlayerProfile,
        map: ReefMapId
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            check(currentUid == profile.userId) { "Profile owner mismatch" }
            require(!profile.isMapUnlocked(map)) { "Карта уже открыта" }
            require(profile.pearls >= map.unlockCost) { "Недостаточно Жемчуга для открытия карты" }

            val updatedMaps = (profile.unlockedMaps + map.id).distinct().take(10)
            val newPearls = (profile.pearls - map.unlockCost).coerceAtLeast(0L)

            db.collection("users").document(currentUid)
                .update(
                    mapOf(
                        "pearls" to newPearls,
                        "unlockedMaps" to updatedMaps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordRunResult(
        profile: PlayerProfile,
        map: ReefMapId,
        difficulty: DifficultyTier,
        waveReached: Int,
        victory: Boolean,
        pearlsEarned: Int,
        monstersKilled: Int,
        score: Int,
        relicCount: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val basePath = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val safeWave = waveReached.toLong().coerceIn(0L, 500L)
            val safePearls = pearlsEarned.toLong().coerceIn(0L, 1_000_000L)
            val safeKills = monstersKilled.toLong().coerceIn(0L, 1_000_000L)
            val safeScore = score.toLong().coerceIn(0L, 100_000_000L)
            val safeRelics = relicCount.toLong().coerceIn(0L, 50L)

            // 1. Add immutable run log (NO 'id' field in payload, matching @DocumentId)
            val runDocRef = db.collection("users").document(currentUid).collection("runs").document()
            val runPayload = mapOf(
                "userId" to currentUid,
                "mapId" to map.id,
                "difficulty" to difficulty.name,
                "waveReached" to safeWave,
                "victory" to victory,
                "pearlsEarned" to safePearls,
                "monstersKilled" to safeKills,
                "score" to safeScore,
                "relicCount" to safeRelics,
                "createdAt" to FieldValue.serverTimestamp()
            )
            runDocRef.set(runPayload).await()

            // 2. Update profile totals & high scores (Action 1 allowlisted keys)
            val newPearls = (profile.pearls + safePearls).coerceIn(0L, 10_000_000L)
            val newTotalPearls = (profile.totalPearlsEarned + safePearls).coerceIn(0L, 100_000_000L)
            val newTotalKills = (profile.totalKills + safeKills).coerceIn(0L, 100_000_000L)
            val newTotalRuns = (profile.totalRuns + 1L).coerceIn(0L, 100_000L)
            val newBestScore = max(profile.bestScore, safeScore).coerceIn(0L, 100_000_000L)

            val newBestCanyon = if (map == ReefMapId.CANYON) max(profile.bestWaveCanyon, safeWave) else profile.bestWaveCanyon
            val newBestTwin = if (map == ReefMapId.TWIN) max(profile.bestWaveTwin, safeWave) else profile.bestWaveTwin
            val newBestRift = if (map == ReefMapId.RIFT) max(profile.bestWaveRift, safeWave) else profile.bestWaveRift

            val unlockedMaps = profile.unlockedMaps.toMutableList()
            if (victory && map == ReefMapId.CANYON && !unlockedMaps.contains(ReefMapId.TWIN.id)) {
                unlockedMaps.add(ReefMapId.TWIN.id)
            } else if (victory && map == ReefMapId.TWIN && !unlockedMaps.contains(ReefMapId.RIFT.id)) {
                unlockedMaps.add(ReefMapId.RIFT.id)
            }

            db.collection("users").document(currentUid)
                .update(
                    mapOf(
                        "pearls" to newPearls,
                        "totalPearlsEarned" to newTotalPearls,
                        "totalKills" to newTotalKills,
                        "totalRuns" to newTotalRuns,
                        "bestWaveCanyon" to newBestCanyon,
                        "bestWaveTwin" to newBestTwin,
                        "bestWaveRift" to newBestRift,
                        "bestScore" to newBestScore,
                        "unlockedMaps" to unlockedMaps.distinct().take(10),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$basePath/runs")
            Result.failure(e)
        }
    }
}
