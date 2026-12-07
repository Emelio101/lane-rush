package com.lanerush.data.leaderboard

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.lanerush.domain.model.LeaderboardCategory
import com.lanerush.domain.model.Score
import com.lanerush.domain.model.User
import com.lanerush.domain.repository.LeaderboardRepository
import kotlinx.coroutines.tasks.await

class LeaderboardRepositoryImpl(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : LeaderboardRepository {

    private val usersCollection  = firestore.collection("users")
    private val scoresCollection = firestore.collection("scores")

    override suspend fun submitScore(score: Score): Result<Unit> = runCatching {
        val scoreRef = scoresCollection.document(score.uid)
        val userRef  = usersCollection.document(score.uid)

        firestore.runTransaction { transaction ->
            val existingScore = transaction.get(scoreRef).toObject(Score::class.java)
            val currentUser   = transaction.get(userRef).toObject(User::class.java)

            if (existingScore == null) {
                transaction.set(scoreRef, score)
            } else {
                val updates = mutableMapOf<String, Any>()
                if (score.score              > existingScore.score)              updates["score"]              = score.score
                if (score.topSpeedReached    > existingScore.topSpeedReached)    updates["topSpeedReached"]    = score.topSpeedReached
                if (score.avgSpeedDuringRace > existingScore.avgSpeedDuringRace) updates["avgSpeedDuringRace"] = score.avgSpeedDuringRace

                updates["timestamp"]   = maxOf(score.timestamp, existingScore.timestamp)
                updates["displayName"] = score.displayName
                updates["photoUrl"]    = score.photoUrl

                transaction.update(scoreRef, updates)
            }

            if (currentUser != null) {
                val userUpdates = mutableMapOf<String, Any>()
                if (score.score              > currentUser.highScore) userUpdates["highScore"] = score.score
                if (score.topSpeedReached    > currentUser.topSpeed)  userUpdates["topSpeed"]  = score.topSpeedReached
                if (score.avgSpeedDuringRace > currentUser.avgSpeed)  userUpdates["avgSpeed"]  = score.avgSpeedDuringRace

                userUpdates["totalDistance"] = currentUser.totalDistance + score.score
                userUpdates["updatedAt"]     = System.currentTimeMillis()

                transaction.update(userRef, userUpdates)
            }
        }.await()
    }

    override suspend fun getTopScores(limit: Int): Result<List<Score>> = runCatching {
        scoresCollection
            .orderBy("score", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .get()
            .await()
            .toObjects(Score::class.java)
    }

    // FIX: now implements the interface method — LeaderboardViewModel no longer needs to downcast
    override suspend fun getTopScoresByCategory(
        category: LeaderboardCategory,
        limit: Int
    ): Result<List<Score>> = runCatching {
        val field = when (category) {
            LeaderboardCategory.DISTANCE  -> "score"
            LeaderboardCategory.TOP_SPEED -> "topSpeedReached"
            LeaderboardCategory.AVG_SPEED -> "avgSpeedDuringRace"
        }
        scoresCollection
            .orderBy(field, Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .get()
            .await()
            .toObjects(Score::class.java)
    }

    override suspend fun getUserData(uid: String): Result<User?> = runCatching {
        usersCollection.document(uid).get().await().toObject(User::class.java)
    }

    override suspend fun createOrUpdateUser(user: User): Result<Unit> = runCatching {
        val userRef = usersCollection.document(user.uid)
        firestore.runTransaction { transaction ->
            val existing = transaction.get(userRef).toObject(User::class.java)
            if (existing == null) {
                transaction.set(userRef, user)
            } else {
                transaction.update(
                    userRef,
                    mapOf(
                        "displayName" to user.displayName,
                        "photoUrl"    to user.photoUrl,
                        "updatedAt"   to System.currentTimeMillis()
                    )
                )
            }
        }.await()
    }
}