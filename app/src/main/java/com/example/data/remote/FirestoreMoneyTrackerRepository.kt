package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.model.BackupPayload
import com.example.data.model.CustomExpenseItem
import com.example.data.model.MonthlyRecord
import com.example.data.model.PlanSettings
import com.example.data.repository.DuplicateMonthException
import com.example.data.repository.MoneyTrackerRepository
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

object FirestoreProvider {
    fun getDatabase(context: Context): FirebaseFirestore {
        val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
        return FirebaseFirestore.getInstance(databaseId)
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreMonthlyRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val month: Int = 1,
    val year: Int = 2026,
    val salary: Long = 0L,
    val rent: Long = 0L,
    val messFood: Long = 0L,
    val sentHome: Long = 0L,
    val savings: Long = 0L,
    val investment: Long = 0L,
    val leftoverToSavings: Long = 0L,
    val otherExpenses: Long = 0L,
    val note: String = "",
    val customExpenses: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestorePlanSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthlySalary: Long = 20_000L,
    val roomRent: Long = 3_000L,
    val messFood: Long = 4_000L,
    val sentHome: Long = 10_000L,
    val savings: Long = 2_000L,
    val investment: Long = 1_000L,
    val emergencyFundGoal: Long = 21_000L,
    val longTermGoal: Long = 2_000_000L,
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class FirestoreMoneyTrackerRepository(
    private val db: FirebaseFirestore,
    private val expectedUid: String
) : MoneyTrackerRepository {

    companion object {
        private const val PLAN_DOC_ID = "plan"
        private const val MAX_AMOUNT = 1_000_000_000L
        private const val MAX_EMERGENCY_GOAL = 10_000_000_000L
        private const val MAX_LONG_TERM_GOAL = 100_000_000_000L
        private const val MAX_NOTE_LEN = 500
        private const val MAX_CUSTOM_EXPENSES = 50

        fun docIdFor(month: Int, year: Int): String =
            "${year}_${month.toString().padStart(2, '0')}"

        fun numericIdFor(month: Int, year: Int): Long =
            year * 100L + month
    }

    private fun requireUserId(): String {
        val current = Firebase.auth.currentUser?.uid
        if (current.isNullOrBlank() || current != expectedUid) {
            throw IllegalStateException("অনলাইন হিসাব অ্যাক্সেস করতে Google দিয়ে সাইন ইন করা প্রয়োজন।")
        }
        return current
    }

    private fun recordsCollection(uid: String) =
        db.collection("users").document(uid).collection("records")

    private fun planDocument(uid: String) =
        db.collection("users").document(uid).collection("settings").document(PLAN_DOC_ID)

    override val monthlyRecords: Flow<List<MonthlyRecord>> =
        recordsCollection(expectedUid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreMonthlyRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDomain(doc.id)
                }.sortedByDescending { it.sortKey }
            }

    override val planSettings: Flow<PlanSettings> =
        planDocument(expectedUid)
            .snapshots()
            .map { doc ->
                if (!doc.exists()) {
                    PlanSettings()
                } else {
                    doc.toObject(
                        FirestorePlanSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDomain() ?: PlanSettings()
                }
            }

    override suspend fun ensureInitialized(): Result<Unit> {
        val path = "users/$expectedUid/settings/$PLAN_DOC_ID"
        return try {
            val uid = requireUserId()
            val planRef = planDocument(uid)
            val existingPlan = planRef.get().await()
            if (existingPlan.exists()) {
                return Result.success(Unit)
            }

            // Seed default monthly plan & initial Sep–Dec 2026 records atomically for first-time account
            val existingRecords = recordsCollection(uid).get().await()
            val batch = db.batch()
            batch.set(planRef, PlanSettings().toCreateMap(uid, seeded = true))

            if (existingRecords.isEmpty) {
                val seedRecords = listOf(
                    MonthlyRecord(
                        month = 9, year = 2026, salary = 20_000L, rent = 3_000L,
                        messFood = 4_000L, sentHome = 10_000L, savings = 2_000L,
                        investment = 0L, leftoverToSavings = 0L, otherExpenses = 0L,
                        note = "বিনিয়োগ করা হয়নি, শুধু সঞ্চয়"
                    ),
                    MonthlyRecord(
                        month = 10, year = 2026, salary = 20_000L, rent = 3_000L,
                        messFood = 4_000L, sentHome = 10_000L, savings = 2_000L,
                        investment = 1_000L, leftoverToSavings = 0L, otherExpenses = 0L,
                        note = ""
                    ),
                    MonthlyRecord(
                        month = 11, year = 2026, salary = 20_000L, rent = 3_000L,
                        messFood = 4_000L, sentHome = 10_000L, savings = 2_000L,
                        investment = 1_000L, leftoverToSavings = 0L, otherExpenses = 0L,
                        note = ""
                    ),
                    MonthlyRecord(
                        month = 12, year = 2026, salary = 20_000L, rent = 3_000L,
                        messFood = 4_000L, sentHome = 10_000L, savings = 2_000L,
                        investment = 1_000L, leftoverToSavings = 0L, otherExpenses = 0L,
                        note = ""
                    )
                )
                seedRecords.forEach { rec ->
                    val docId = docIdFor(rec.month, rec.year)
                    batch.set(recordsCollection(uid).document(docId), rec.toCreateMap(uid))
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun addMonthlyRecord(record: MonthlyRecord): Result<Long> {
        val targetDocId = docIdFor(record.month, record.year)
        val path = "users/$expectedUid/records/$targetDocId"
        return try {
            val uid = requireUserId()
            val normalized = normalizeRecord(record)
            val docRef = recordsCollection(uid).document(targetDocId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.failure(DuplicateMonthException(normalized.month, normalized.year))
            }
            docRef.set(normalized.toCreateMap(uid)).await()
            Result.success(numericIdFor(normalized.month, normalized.year))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateMonthlyRecord(record: MonthlyRecord): Result<Unit> {
        val targetDocId = docIdFor(record.month, record.year)
        val oldDocId = record.docId.ifBlank { targetDocId }
        val path = "users/$expectedUid/records/$targetDocId"
        return try {
            val uid = requireUserId()
            val normalized = normalizeRecord(record)
            val targetRef = recordsCollection(uid).document(targetDocId)

            if (oldDocId != targetDocId) {
                val conflict = targetRef.get().await()
                if (conflict.exists()) {
                    return Result.failure(DuplicateMonthException(normalized.month, normalized.year))
                }
                val batch = db.batch()
                batch.set(targetRef, normalized.toCreateMap(uid))
                batch.delete(recordsCollection(uid).document(oldDocId))
                batch.commit().await()
            } else {
                val existing = targetRef.get().await()
                if (existing.exists()) {
                    targetRef.update(normalized.toUpdateMap()).await()
                } else {
                    targetRef.set(normalized.toCreateMap(uid)).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteMonthlyRecord(record: MonthlyRecord): Result<Unit> {
        val targetDocId = record.docId.ifBlank { docIdFor(record.month, record.year) }
        val path = "users/$expectedUid/records/$targetDocId"
        return try {
            val uid = requireUserId()
            recordsCollection(uid).document(targetDocId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun savePlanSettings(settings: PlanSettings): Result<Unit> {
        val path = "users/$expectedUid/settings/$PLAN_DOC_ID"
        return try {
            val uid = requireUserId()
            val sanitized = sanitizePlan(settings)
            val planRef = planDocument(uid)
            val existing = planRef.get().await()
            if (existing.exists()) {
                planRef.update(sanitized.toUpdateMap(seeded = true)).await()
            } else {
                planRef.set(sanitized.toCreateMap(uid, seeded = true)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun exportBackupPayload(): BackupPayload {
        val uid = requireUserId()
        val planDoc = planDocument(uid).get().await()
        val settings = if (planDoc.exists()) {
            planDoc.toObject(
                FirestorePlanSettings::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.toDomain() ?: PlanSettings()
        } else {
            PlanSettings()
        }
        val recordsSnap = recordsCollection(uid).get().await()
        val records = recordsSnap.documents.mapNotNull { doc ->
            doc.toObject(
                FirestoreMonthlyRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.toDomain(doc.id)
        }.sortedByDescending { it.sortKey }
        return BackupPayload(
            version = 1,
            exportedAt = System.currentTimeMillis(),
            planSettings = settings,
            records = records
        )
    }

    override suspend fun restoreBackupPayload(payload: BackupPayload): Result<Unit> {
        val path = "users/$expectedUid/records"
        return try {
            val uid = requireUserId()
            val planRef = planDocument(uid)
            val existingPlan = planRef.get().await()
            val existingSnap = recordsCollection(uid).get().await()
            val existingDocIds = existingSnap.documents.map { it.id }.toSet()

            // Deduplicate backup records by (month, year)
            val uniqueRecords = linkedMapOf<String, MonthlyRecord>()
            for (rec in payload.records) {
                val normalized = normalizeRecord(rec)
                val docId = docIdFor(normalized.month, normalized.year)
                uniqueRecords[docId] = normalized
            }

            val batch = db.batch()
            val sanitizedPlan = sanitizePlan(payload.planSettings)
            if (existingPlan.exists()) {
                batch.update(planRef, sanitizedPlan.toUpdateMap(seeded = true))
            } else {
                batch.set(planRef, sanitizedPlan.toCreateMap(uid, seeded = true))
            }

            // Delete records not present in restored backup
            existingDocIds.forEach { oldId ->
                if (oldId !in uniqueRecords.keys) {
                    batch.delete(recordsCollection(uid).document(oldId))
                }
            }

            // Upsert restored records while respecting createdAt immutability
            uniqueRecords.forEach { (docId, rec) ->
                val ref = recordsCollection(uid).document(docId)
                if (docId in existingDocIds) {
                    batch.update(ref, rec.toUpdateMap())
                } else {
                    batch.set(ref, rec.toCreateMap(uid))
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun normalizeRecord(record: MonthlyRecord): MonthlyRecord {
        val clampedMonth = record.month.coerceIn(1, 12)
        val clampedYear = record.year.coerceIn(2000, 2100)
        val sanitizedCustom = record.customExpenses
            .take(MAX_CUSTOM_EXPENSES)
            .map { item ->
                item.copy(
                    category = item.category.trim().ifEmpty { "অন্যান্য" }.take(60),
                    amount = item.amount.coerceIn(0L, MAX_AMOUNT),
                    note = item.note.trim().take(160)
                )
            }
        val effectiveOther = if (sanitizedCustom.isNotEmpty()) {
            sanitizedCustom.sumOf { it.amount }.coerceIn(0L, MAX_AMOUNT)
        } else {
            record.otherExpenses.coerceIn(0L, MAX_AMOUNT)
        }
        return record.copy(
            month = clampedMonth,
            year = clampedYear,
            salary = record.salary.coerceIn(0L, MAX_AMOUNT),
            rent = record.rent.coerceIn(0L, MAX_AMOUNT),
            messFood = record.messFood.coerceIn(0L, MAX_AMOUNT),
            sentHome = record.sentHome.coerceIn(0L, MAX_AMOUNT),
            savings = record.savings.coerceIn(0L, MAX_AMOUNT),
            investment = record.investment.coerceIn(0L, MAX_AMOUNT),
            leftoverToSavings = record.leftoverToSavings.coerceIn(0L, MAX_AMOUNT),
            otherExpenses = effectiveOther,
            note = record.note.trim().take(MAX_NOTE_LEN),
            customExpenses = sanitizedCustom
        )
    }

    private fun sanitizePlan(settings: PlanSettings): PlanSettings = PlanSettings(
        monthlySalary = settings.monthlySalary.coerceIn(0L, MAX_AMOUNT),
        roomRent = settings.roomRent.coerceIn(0L, MAX_AMOUNT),
        messFood = settings.messFood.coerceIn(0L, MAX_AMOUNT),
        sentHome = settings.sentHome.coerceIn(0L, MAX_AMOUNT),
        savings = settings.savings.coerceIn(0L, MAX_AMOUNT),
        investment = settings.investment.coerceIn(0L, MAX_AMOUNT),
        emergencyFundGoal = settings.emergencyFundGoal.coerceIn(1L, MAX_EMERGENCY_GOAL),
        longTermGoal = settings.longTermGoal.coerceIn(1L, MAX_LONG_TERM_GOAL)
    )

    private fun MonthlyRecord.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "month" to month,
        "year" to year,
        "salary" to salary,
        "rent" to rent,
        "messFood" to messFood,
        "sentHome" to sentHome,
        "savings" to savings,
        "investment" to investment,
        "leftoverToSavings" to leftoverToSavings,
        "otherExpenses" to otherExpenses,
        "note" to note,
        "customExpenses" to customExpenses.map { exp ->
            mapOf(
                "category" to exp.category,
                "amount" to exp.amount,
                "note" to exp.note
            )
        },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun MonthlyRecord.toUpdateMap(): Map<String, Any> = mapOf(
        "month" to month,
        "year" to year,
        "salary" to salary,
        "rent" to rent,
        "messFood" to messFood,
        "sentHome" to sentHome,
        "savings" to savings,
        "investment" to investment,
        "leftoverToSavings" to leftoverToSavings,
        "otherExpenses" to otherExpenses,
        "note" to note,
        "customExpenses" to customExpenses.map { exp ->
            mapOf(
                "category" to exp.category,
                "amount" to exp.amount,
                "note" to exp.note
            )
        },
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun PlanSettings.toCreateMap(uid: String, seeded: Boolean): Map<String, Any> = mapOf(
        "userId" to uid,
        "monthlySalary" to monthlySalary,
        "roomRent" to roomRent,
        "messFood" to messFood,
        "sentHome" to sentHome,
        "savings" to savings,
        "investment" to investment,
        "emergencyFundGoal" to emergencyFundGoal,
        "longTermGoal" to longTermGoal,
        "seeded" to seeded,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun PlanSettings.toUpdateMap(seeded: Boolean): Map<String, Any> = mapOf(
        "monthlySalary" to monthlySalary,
        "roomRent" to roomRent,
        "messFood" to messFood,
        "sentHome" to sentHome,
        "savings" to savings,
        "investment" to investment,
        "emergencyFundGoal" to emergencyFundGoal,
        "longTermGoal" to longTermGoal,
        "seeded" to seeded,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun FirestoreMonthlyRecord.toDomain(documentId: String): MonthlyRecord {
        val numericId = numericIdFor(month, year)
        val parsedExpenses = customExpenses.mapIndexed { idx, raw ->
            val cat = (raw["category"] as? String).orEmpty().ifBlank { "অন্যান্য" }
            val amt = (raw["amount"] as? Number)?.toLong() ?: 0L
            val noteStr = (raw["note"] as? String).orEmpty()
            CustomExpenseItem(
                id = idx.toLong() + 1L,
                recordId = numericId,
                category = cat,
                amount = amt.coerceAtLeast(0L),
                note = noteStr
            )
        }
        return MonthlyRecord(
            id = numericId,
            docId = documentId,
            month = month.coerceIn(1, 12),
            year = year.coerceIn(2000, 2100),
            salary = salary.coerceAtLeast(0L),
            rent = rent.coerceAtLeast(0L),
            messFood = messFood.coerceAtLeast(0L),
            sentHome = sentHome.coerceAtLeast(0L),
            savings = savings.coerceAtLeast(0L),
            investment = investment.coerceAtLeast(0L),
            leftoverToSavings = leftoverToSavings.coerceAtLeast(0L),
            otherExpenses = otherExpenses.coerceAtLeast(0L),
            note = note,
            customExpenses = parsedExpenses,
            updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    private fun FirestorePlanSettings.toDomain(): PlanSettings = PlanSettings(
        monthlySalary = monthlySalary.coerceAtLeast(0L),
        roomRent = roomRent.coerceAtLeast(0L),
        messFood = messFood.coerceAtLeast(0L),
        sentHome = sentHome.coerceAtLeast(0L),
        savings = savings.coerceAtLeast(0L),
        investment = investment.coerceAtLeast(0L),
        emergencyFundGoal = emergencyFundGoal.coerceAtLeast(1L),
        longTermGoal = longTermGoal.coerceAtLeast(1L)
    )
}
