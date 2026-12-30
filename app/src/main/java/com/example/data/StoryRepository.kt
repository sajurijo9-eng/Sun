package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StoryRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun mainSaveRef(uid: String) =
        db.collection("users").document(uid).collection("saves").document(MAIN_SAVE_ID)

    fun observeMainSave(): Flow<StorySave?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/saves/$MAIN_SAVE_ID"
        emitAll(
            mainSaveRef(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            StorySave::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialSave(): Result<StorySave> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saves/$MAIN_SAVE_ID"
        return try {
            val uid = requireUserId()
            val ref = mainSaveRef(uid)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                val save = existing.toObject(
                    StorySave::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: StorySave(userId = uid)
                Result.success(save)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "currentChapter" to 1L,
                    "highestChapterUnlocked" to 1L,
                    "shardsCollected" to 0L,
                    "harmonyScore" to 50L,
                    "ambitionScore" to 50L,
                    "relicsFound" to emptyList<String>(),
                    "choicesMade" to emptyList<String>(),
                    "endingsUnlocked" to emptyList<String>(),
                    "playTimeSeconds" to 0L,
                    "audioMuted" to false,
                    "chapterComplete" to false,
                    "lastEnding" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                Result.success(StorySave(id = MAIN_SAVE_ID, userId = uid))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProgress(save: StorySave): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saves/$MAIN_SAVE_ID"
        return try {
            val uid = requireUserId()
            val ref = mainSaveRef(uid)
            docPath = ref.path

            val safeEnding = EndingType.fromId(save.lastEnding).id
            val updateMap = mapOf(
                "currentChapter" to save.currentChapter.coerceIn(1L, 4L),
                "highestChapterUnlocked" to save.highestChapterUnlocked.coerceIn(1L, 4L),
                "shardsCollected" to save.shardsCollected.coerceIn(0L, 12L),
                "harmonyScore" to save.harmonyScore.coerceIn(0L, 100L),
                "ambitionScore" to save.ambitionScore.coerceIn(0L, 100L),
                "relicsFound" to save.relicsFound.distinct().take(12),
                "choicesMade" to save.choicesMade.distinct().take(16),
                "endingsUnlocked" to save.endingsUnlocked.distinct().take(6),
                "playTimeSeconds" to save.playTimeSeconds.coerceIn(0L, 10_000_000L),
                "audioMuted" to save.audioMuted,
                "chapterComplete" to save.chapterComplete,
                "lastEnding" to safeEnding,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val snap = ref.get().await()
            if (!snap.exists()) {
                val createPayload = updateMap.toMutableMap().apply {
                    put("userId", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                ref.set(createPayload).await()
            } else {
                ref.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetJourneyKeepEndings(
        endingsUnlocked: List<String>,
        audioMuted: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saves/$MAIN_SAVE_ID"
        return try {
            val uid = requireUserId()
            val ref = mainSaveRef(uid)
            docPath = ref.path
            val updateMap = mapOf(
                "currentChapter" to 1L,
                "highestChapterUnlocked" to 1L,
                "shardsCollected" to 0L,
                "harmonyScore" to 50L,
                "ambitionScore" to 50L,
                "relicsFound" to emptyList<String>(),
                "choicesMade" to emptyList<String>(),
                "endingsUnlocked" to endingsUnlocked.distinct().take(6),
                "playTimeSeconds" to 0L,
                "audioMuted" to audioMuted,
                "chapterComplete" to false,
                "lastEnding" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val snap = ref.get().await()
            if (!snap.exists()) {
                val createPayload = updateMap.toMutableMap().apply {
                    put("userId", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                ref.set(createPayload).await()
            } else {
                ref.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val MAIN_SAVE_ID = "main"
    }
}
