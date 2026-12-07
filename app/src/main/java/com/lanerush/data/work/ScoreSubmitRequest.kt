package com.lanerush.data.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.lanerush.domain.model.Score
import java.util.concurrent.TimeUnit

/**
 * Enqueues a [SubmitScoreWorker] request with:
 * - CONNECTED network constraint  — work only runs when online
 * - EXPONENTIAL back-off starting at 15 s — survives temporary outages
 * - Unique work tag per UID so duplicate race results don't stack up
 */
object ScoreSubmitRequest {

    fun enqueue(context: Context, score: Score) {
        val data = workDataOf(
            SubmitScoreWorker.Keys.UID               to score.uid,
            SubmitScoreWorker.Keys.DISPLAY_NAME      to score.displayName,
            SubmitScoreWorker.Keys.PHOTO_URL         to score.photoUrl,
            SubmitScoreWorker.Keys.SCORE             to score.score,
            SubmitScoreWorker.Keys.TOP_SPEED_REACHED to score.topSpeedReached.toDouble(),
            SubmitScoreWorker.Keys.AVG_SPEED_RACE    to score.avgSpeedDuringRace.toDouble(),
            SubmitScoreWorker.Keys.TIMESTAMP         to score.timestamp
        )

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<SubmitScoreWorker>()
            .setInputData(data)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .addTag("score_submit_${score.uid}")
            .build()

        // APPEND_OR_REPLACE: queue submissions for the same user sequentially so
        // offline races don't race each other or overwrite higher records.
        WorkManager.getInstance(context).enqueueUniqueWork(
            "score_submit_${score.uid}",
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request
        )
    }
}