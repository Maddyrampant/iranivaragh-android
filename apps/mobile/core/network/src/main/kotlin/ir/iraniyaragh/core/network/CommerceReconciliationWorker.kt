package ir.iraniyaragh.core.network

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.PendingOperationReconciler
import ir.iraniyaragh.core.model.ReconciliationScheduler
import java.util.concurrent.TimeUnit
import javax.inject.Inject

private const val RECONCILIATION_WORK = "commerce-reconciliation"
private const val MAX_ATTEMPTS = 12

@HiltWorker
class CommerceReconciliationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val store: IdempotencyStore,
    private val reconciler: PendingOperationReconciler,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (runAttemptCount >= MAX_ATTEMPTS) return Result.failure()
        // User-triggered cart/referral actions may only be retried explicitly with their original keys.
        val foregroundOnly = setOf(CART_REORDER_KIND, LOYALTY_INVITE_KIND, LOYALTY_REFERRAL_KIND, PROJECT_SAVE_KIND, PROJECT_CART_KIND, PROJECT_COPY_KIND, PROJECT_EDIT_KIND, PROJECT_REMOVE_KIND, CUSTOMER_TRADE_APPLY_KIND, TRADE_QUICK_ADD_KIND, COMMERCE_ALERT_SETTING_KIND)
        val operations = store.recoverable().filterNot { it.kind in foregroundOnly }
        if (operations.isEmpty()) return Result.success()
        var shouldRetry = false
        operations.forEach { operation ->
            store.recordAttempt(operation.key)
            when (val result = reconciler.reconcile(operation)) {
                is AppResult.Success -> store.markSucceeded(operation.key)
                is AppResult.Failure -> {
                    if (result.error.isUncertain()) {
                        shouldRetry = true
                    } else {
                        store.markFailed(operation.key, result.error.asLabel())
                    }
                }
            }
        }
        return if (shouldRetry) Result.retry() else Result.success()
    }
}

class WorkManagerReconciliationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReconciliationScheduler {
    override fun enqueue() {
        val request = OneTimeWorkRequestBuilder<CommerceReconciliationWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(RECONCILIATION_WORK, ExistingWorkPolicy.KEEP, request)
    }
}
