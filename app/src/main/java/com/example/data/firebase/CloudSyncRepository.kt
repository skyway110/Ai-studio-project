package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.db.SavedFortuneEntity
import com.example.data.model.CloudFavoritePoem
import com.example.data.model.CloudFortune
import com.example.data.model.OperationType
import com.example.data.model.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("برای همگام‌سازی ابری ابتدا با حساب گوگل وارد شوید.")

    fun observeFortunes(userId: String): Flow<List<CloudFortune>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/fortunes"
        emitAll(
            db.collection("users").document(userId).collection("fortunes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudFortune::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFavoritePoems(userId: String): Flow<List<CloudFavoritePoem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/favorite_poems"
        emitAll(
            db.collection("users").document(userId).collection("favorite_poems")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudFavoritePoem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertFortune(fortune: SavedFortuneEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/fortunes/${fortune.id}"
        return try {
            val uid = requireUserId()
            require(fortune.id.isNotBlank() && fortune.id.length <= 128)
            val docRef = db.collection("users").document(uid)
                .collection("fortunes").document(fortune.id)
            docPath = docRef.path

            val safeSource = when (fortune.source) {
                "daily", "manual", "random" -> fortune.source
                else -> "random"
            }

            val payload = mapOf(
                "userId" to uid,
                "poemId" to fortune.poemId.take(64),
                "intentionCategory" to fortune.intentionCategoryId.take(64),
                "interpretationSummary" to fortune.generalInterpretation.take(2000),
                "mainMessage" to fortune.mainMessage.take(1000),
                "intentionInterpretation" to fortune.intentionInterpretation.take(2000),
                "positiveSigns" to fortune.positiveSigns.take(1500),
                "warnings" to fortune.warnings.take(1500),
                "recommendation" to fortune.recommendation.take(1500),
                "note" to fortune.note.take(2000),
                "favorite" to fortune.favorite,
                "source" to safeSource,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateFortuneMeta(
        fortuneId: String,
        note: String,
        favorite: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/fortunes/$fortuneId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("fortunes").document(fortuneId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "note" to note.take(2000),
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFortune(fortuneId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/fortunes/$fortuneId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("fortunes").document(fortuneId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setFavoritePoem(poemId: String, isFavorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/favorite_poems/$poemId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("favorite_poems").document(poemId)
            docPath = docRef.path
            if (isFavorite) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "poemId" to poemId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
