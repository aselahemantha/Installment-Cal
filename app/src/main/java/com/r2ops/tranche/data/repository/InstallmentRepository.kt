package com.r2ops.tranche.data.repository

import androidx.room.withTransaction
import com.r2ops.tranche.data.local.TrancheDatabase
import com.r2ops.tranche.data.local.toDomain
import com.r2ops.tranche.data.local.toEntity
import com.r2ops.tranche.domain.calculator.AmortizationCalculator
import com.r2ops.tranche.domain.calculator.ReminderPolicy
import com.r2ops.tranche.domain.model.CardNetwork
import com.r2ops.tranche.domain.model.CardWithSummary
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.DetectedMessage
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.InterestType
import com.r2ops.tranche.domain.model.MessageSource
import com.r2ops.tranche.domain.model.MessageType
import com.r2ops.tranche.domain.model.ParserTemplate
import com.r2ops.tranche.domain.model.PaymentFrequency
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.model.ReviewStatus
import com.r2ops.tranche.domain.parser.MessageParserEngine
import com.r2ops.tranche.domain.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

@Serializable
data class BackupSnapshot(
    val version: Int = 1,
    val exportedAtEpochMs: Long,
    val cards: List<BackupCard>,
    val plans: List<BackupPlan>,
    val installments: List<BackupInstallment>,
    val customTemplates: List<BackupTemplate>
)

@Serializable
data class BackupCard(
    val id: Long,
    val nickname: String,
    val bank: String,
    val network: String,
    val last4: String,
    val creditLimit: Long?,
    val currency: String,
    val statementDay: Int,
    val dueDay: Int,
    val colorArgb: Int,
    val archived: Boolean,
    val monthlyBudgetCap: Long? = null
)

@Serializable
data class BackupPlan(
    val id: Long,
    val cardId: Long,
    val title: String,
    val merchant: String?,
    val category: String?,
    val principal: Long,
    val monthlyAmount: Long,
    val tenureMonths: Int,
    val interestRate: Double,
    val processingFee: Long,
    val includeFeeInInstallments: Boolean = false,
    val interestType: String = InterestType.REDUCING_BALANCE.name,
    val frequency: String = PaymentFrequency.MONTHLY.name,
    val startDateEpochDay: Long,
    val status: String,
    val notes: String?,
    val warrantyExpiryEpochDay: Long? = null,
    val returnWindowEpochDay: Long? = null
)

@Serializable
data class BackupInstallment(
    val id: Long,
    val planId: Long,
    val number: Int,
    val dueDateEpochDay: Long,
    val amount: Long,
    val status: String,
    val paidDateEpochDay: Long?
)

@Serializable
data class BackupTemplate(
    val bank: String,
    val senderPattern: String,
    val type: String,
    val regex: String
)

class InstallmentRepository(
    private val db: TrancheDatabase,
    private val onDataChanged: () -> Unit = {},
    private val onRemindersInvalidated: (planIds: Set<Long>, cardIds: Set<Long>) -> Unit = { _, _ -> },
    private val onReceiptCleanup: (fileName: String?) -> Unit = {},
    private val onClearAllReceipts: () -> Unit = {}
) {

    private val cardDao = db.cardDao()
    private val planDao = db.planDao()
    private val installmentDao = db.installmentDao()
    private val messageDao = db.detectedMessageDao()
    private val templateDao = db.parserTemplateDao()

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    val cardsFlow: Flow<List<CreditCard>> = cardDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val plansFlow: Flow<List<InstallmentPlan>> = planDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val installmentsFlow: Flow<List<Installment>> = installmentDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val detectedMessagesFlow: Flow<List<DetectedMessage>> = messageDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val parserTemplatesFlow: Flow<List<ParserTemplate>> = templateDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val plansWithDetailsFlow: Flow<List<PlanWithDetails>> = combine(
        cardsFlow,
        plansFlow,
        installmentsFlow
    ) { cards, plans, installments ->
        val cardMap = cards.associateBy { it.id }
        val instByPlan = installments.groupBy { it.planId }
        plans.map { plan ->
            PlanWithDetails(
                plan = plan,
                card = cardMap[plan.cardId],
                installments = (instByPlan[plan.id] ?: emptyList()).sortedBy { it.number }
            )
        }
    }

    val cardsWithSummaryFlow: Flow<List<CardWithSummary>> = combine(
        cardsFlow,
        plansWithDetailsFlow
    ) { cards, plansWithDetails ->
        val plansByCard = plansWithDetails.groupBy { it.plan.cardId }
        cards.map { card ->
            val cardPlans = plansByCard[card.id] ?: emptyList()
            val active = cardPlans.filter { it.plan.status == PlanStatus.ACTIVE }
            val completed = cardPlans.filter { it.plan.status != PlanStatus.ACTIVE }
            CardWithSummary(
                card = card,
                activePlans = active,
                completedPlans = completed,
                monthlyCommitmentCents = active.sumOf { it.plan.monthlyEquivalentCents },
                lockedAmountCents = active.sumOf { it.remainingAmountCents }
            )
        }
    }

    suspend fun getCard(id: Long): CreditCard? = cardDao.getById(id)?.toDomain()

    suspend fun getPlan(id: Long): InstallmentPlan? = planDao.getById(id)?.toDomain()

    suspend fun getInstallmentsForPlan(planId: Long): List<Installment> =
        installmentDao.getByPlanId(planId).map { it.toDomain() }

    suspend fun getMessage(id: Long): DetectedMessage? = messageDao.getById(id)?.toDomain()

    suspend fun upsertCard(card: CreditCard): Long {
        val sanitizedLast4 = Formatters.sanitizeLast4Input(card.last4)
        require(sanitizedLast4.length == 4) { "Only the last 4 card digits are allowed." }
        val safeCard = card.copy(
            last4 = sanitizedLast4,
            statementDay = card.statementDay.coerceIn(1, 31),
            dueDay = card.dueDay.coerceIn(1, 31)
        )
        val savedId = if (safeCard.id == 0L) {
            cardDao.insert(safeCard.toEntity())
        } else {
            cardDao.update(safeCard.toEntity())
            safeCard.id
        }
        onDataChanged()
        return savedId
    }

    suspend fun setCardArchived(cardId: Long, archived: Boolean) {
        val existing = cardDao.getById(cardId) ?: return
        cardDao.update(existing.copy(archived = archived))
        onDataChanged()
    }

    suspend fun deleteCard(cardId: Long) {
        cardDao.deleteById(cardId)
        onDataChanged()
    }

    suspend fun savePlanAndGenerateSchedule(plan: InstallmentPlan): Long {
        val savedPlanId = db.withTransaction {
            val isNew = plan.id == 0L
            val existingPlan = if (isNew) null else planDao.getById(plan.id)?.toDomain()
            val planId = if (isNew) {
                planDao.insert(plan.toEntity())
            } else {
                planDao.update(plan.toEntity())
                plan.id
            }

            val freshSchedule = AmortizationCalculator.generateSchedule(plan.copy(id = planId))
            if (isNew) {
                installmentDao.insertAll(freshSchedule.map { it.toEntity() })
            } else {
                val existing = installmentDao.getByPlanId(planId).map { it.toDomain() }
                val scheduleInputsChanged = existingPlan == null ||
                    existing.size != freshSchedule.size ||
                    existingPlan.principal != plan.principal ||
                    existingPlan.monthlyAmount != plan.monthlyAmount ||
                    existingPlan.tenureMonths != plan.tenureMonths ||
                    existingPlan.interestRate != plan.interestRate ||
                    existingPlan.interestType != plan.interestType ||
                    existingPlan.frequency != plan.frequency ||
                    existingPlan.processingFee != plan.processingFee ||
                    existingPlan.includeFeeInInstallments != plan.includeFeeInInstallments ||
                    existingPlan.startDate != plan.startDate

                if (scheduleInputsChanged) {
                    val paidByNumber = existing.filter { it.status == InstallmentStatus.PAID }
                        .associateBy { it.number }
                    installmentDao.deleteByPlanId(planId)
                    val regenerated = freshSchedule.map { inst ->
                        val oldPaid = paidByNumber[inst.number]
                        if (oldPaid != null) {
                            inst.copy(
                                amount = oldPaid.amount,
                                status = InstallmentStatus.PAID,
                                paidDate = oldPaid.paidDate,
                                matchedMessageId = oldPaid.matchedMessageId
                            )
                        } else {
                            inst
                        }
                    }
                    installmentDao.insertAll(regenerated.map { it.toEntity() })
                    if (plan.status != PlanStatus.FORECLOSED) {
                        val allPaid = regenerated.isNotEmpty() && regenerated.all { it.status == InstallmentStatus.PAID }
                        val recomputedStatus = if (allPaid) PlanStatus.COMPLETED else PlanStatus.ACTIVE
                        if (plan.status != recomputedStatus) {
                            planDao.updateStatus(planId, recomputedStatus)
                        }
                    }
                }
            }
            planId
        }
        onDataChanged()
        return savedPlanId
    }

    suspend fun markOverdueInstallments(today: LocalDate = LocalDate.now()): Int {
        val updated = installmentDao.markOverdueUpcomingAsMissed(today)
        if (updated > 0) {
            onDataChanged()
        }
        return updated
    }

    suspend fun setInstallmentPaid(installmentId: Long, paid: Boolean) {
        var mutated = false
        var touchedPlanId: Long? = null
        var touchedCardId: Long? = null
        db.withTransaction {
            val entity = installmentDao.getById(installmentId) ?: return@withTransaction
            val today = LocalDate.now()
            val updated = entity.copy(
                status = when {
                    paid -> InstallmentStatus.PAID
                    entity.dueDate.isBefore(today) -> InstallmentStatus.MISSED
                    else -> InstallmentStatus.UPCOMING
                },
                paidDate = if (paid) today else null
            )
            installmentDao.update(updated)
            mutated = true
            touchedPlanId = entity.planId

            val allForPlan = installmentDao.getByPlanId(entity.planId)
            val allPaid = allForPlan.isNotEmpty() && allForPlan.all { it.status == InstallmentStatus.PAID }
            val plan = planDao.getById(entity.planId)
            touchedCardId = plan?.cardId
            if (plan != null && plan.status != PlanStatus.FORECLOSED) {
                val newStatus = if (allPaid) PlanStatus.COMPLETED else PlanStatus.ACTIVE
                if (plan.status != newStatus) {
                    planDao.updateStatus(plan.id, newStatus)
                }
            }
        }
        if (mutated) {
            if (paid && touchedPlanId != null) {
                val settledCards = findSettledCardIds(setOfNotNull(touchedCardId))
                onRemindersInvalidated(setOf(touchedPlanId!!), settledCards)
            }
            onDataChanged()
        }
    }

    suspend fun updateInstallmentOverride(
        installmentId: Long,
        amountCents: Long,
        dueDate: LocalDate,
        status: InstallmentStatus,
        paidDate: LocalDate?
    ) {
        var mutated = false
        var touchedPlanId: Long? = null
        var touchedCardId: Long? = null
        db.withTransaction {
            val entity = installmentDao.getById(installmentId) ?: return@withTransaction
            val resolvedPaidDate = if (status == InstallmentStatus.PAID) {
                paidDate ?: LocalDate.now()
            } else {
                null
            }
            installmentDao.update(
                entity.copy(
                    amount = amountCents.coerceAtLeast(1L),
                    dueDate = dueDate,
                    status = status,
                    paidDate = resolvedPaidDate
                )
            )
            mutated = true
            touchedPlanId = entity.planId

            val allForPlan = installmentDao.getByPlanId(entity.planId)
            val allPaid = allForPlan.isNotEmpty() && allForPlan.all { it.status == InstallmentStatus.PAID }
            val plan = planDao.getById(entity.planId)
            touchedCardId = plan?.cardId
            if (plan != null && plan.status != PlanStatus.FORECLOSED) {
                val newStatus = if (allPaid) PlanStatus.COMPLETED else PlanStatus.ACTIVE
                if (plan.status != newStatus) {
                    planDao.updateStatus(plan.id, newStatus)
                }
            }
        }
        if (mutated) {
            if (status == InstallmentStatus.PAID && touchedPlanId != null) {
                val settledCards = findSettledCardIds(setOfNotNull(touchedCardId))
                onRemindersInvalidated(setOf(touchedPlanId!!), settledCards)
            }
            onDataChanged()
        }
    }

    suspend fun markInstallmentsPaid(installmentIds: List<Long>) {
        if (installmentIds.isEmpty()) return
        var mutated = false
        val touchedPlanIds = mutableSetOf<Long>()
        val touchedCardIds = mutableSetOf<Long>()
        db.withTransaction {
            val today = LocalDate.now()
            installmentIds.distinct().forEach { instId ->
                val entity = installmentDao.getById(instId) ?: return@forEach
                if (entity.status != InstallmentStatus.PAID) {
                    installmentDao.update(
                        entity.copy(
                            status = InstallmentStatus.PAID,
                            paidDate = today
                        )
                    )
                    touchedPlanIds.add(entity.planId)
                    mutated = true
                }
            }
            touchedPlanIds.forEach { planId ->
                val allForPlan = installmentDao.getByPlanId(planId)
                val allPaid = allForPlan.isNotEmpty() && allForPlan.all { it.status == InstallmentStatus.PAID }
                val plan = planDao.getById(planId)
                if (plan != null) {
                    touchedCardIds.add(plan.cardId)
                    if (allPaid && plan.status != PlanStatus.FORECLOSED && plan.status != PlanStatus.COMPLETED) {
                        planDao.updateStatus(plan.id, PlanStatus.COMPLETED)
                    }
                }
            }
        }
        if (mutated) {
            val settledCards = findSettledCardIds(touchedCardIds)
            onRemindersInvalidated(touchedPlanIds, settledCards)
            onDataChanged()
        }
    }

    suspend fun foreclosePlan(planId: Long, settlementAmountCents: Long) {
        var mutated = false
        var touchedCardId: Long? = null
        db.withTransaction {
            val plan = planDao.getById(planId) ?: return@withTransaction
            mutated = true
            touchedCardId = plan.cardId
            val currency = cardDao.getById(plan.cardId)?.currency ?: "USD"
            val noteSuffix = "Settled early for ${Formatters.formatMoney(settlementAmountCents, currency)}"
            val updatedNotes = listOfNotNull(plan.notes?.takeIf { it.isNotBlank() }, noteSuffix)
                .joinToString(" · ")
            planDao.update(
                plan.copy(
                    status = PlanStatus.FORECLOSED,
                    notes = updatedNotes
                )
            )
            val unpaid = installmentDao.getByPlanId(planId).filter { it.status != InstallmentStatus.PAID }
            unpaid.forEach { inst ->
                installmentDao.update(
                    inst.copy(
                        status = InstallmentStatus.PAID,
                        paidDate = LocalDate.now()
                    )
                )
            }
        }
        if (mutated) {
            val settledCards = findSettledCardIds(setOfNotNull(touchedCardId))
            onRemindersInvalidated(setOf(planId), settledCards)
            onDataChanged()
        }
    }

    suspend fun deletePlan(planId: Long) {
        val existing = planDao.getById(planId)
        val cardId = existing?.cardId
        val receiptFile = existing?.receiptFileName
        planDao.deleteById(planId)
        onReceiptCleanup(receiptFile)
        val settledCards = findSettledCardIds(setOfNotNull(cardId))
        onRemindersInvalidated(setOf(planId), settledCards)
        onDataChanged()
    }

    suspend fun updatePlanReceipt(
        planId: Long,
        fileName: String?,
        mimeType: String?,
        displayName: String?
    ) {
        val existing = planDao.getById(planId) ?: return
        val oldFile = existing.receiptFileName
        planDao.update(
            existing.copy(
                receiptFileName = fileName,
                receiptMimeType = mimeType,
                receiptDisplayName = displayName
            )
        )
        if (!oldFile.isNullOrBlank() && oldFile != fileName) {
            onReceiptCleanup(oldFile)
        }
        onDataChanged()
    }

    suspend fun ingestMessage(
        source: MessageSource,
        sender: String,
        body: String,
        receivedAt: Instant = Instant.now()
    ): DetectedMessage {
        val templates = templateDao.getAll().map { it.toDomain() }
        val parsed = MessageParserEngine.parseMessage(sender, body, templates)

        val cards = cardDao.getAll().map { it.toDomain() }
        val plans = planDao.getAll().map { it.toDomain() }
        val installments = installmentDao.getAll().map { it.toDomain() }
        val receivedDate = receivedAt.atZone(ZoneId.systemDefault()).toLocalDate()

        val match = MessageParserEngine.findBestMatch(
            parsed = parsed,
            receivedDate = receivedDate,
            cards = cards,
            plans = plans,
            installments = installments
        )

        val autoMatchThreshold = 0.85f
        val shouldAutoMatch = match != null && !match.isAmountMismatch &&
            (parsed.confidence + match.confidence) / 2f >= autoMatchThreshold

        val reviewStatus = if (shouldAutoMatch) {
            ReviewStatus.AUTO_MATCHED
        } else {
            ReviewStatus.PENDING
        }

        var autoMatchedPlanId: Long? = null
        var autoMatchedCardId: Long? = null
        val result = db.withTransaction {
            val insertedId = messageDao.insert(
                DetectedMessage(
                    source = source,
                    sender = sender,
                    body = body,
                    receivedAt = receivedAt,
                    type = parsed.type,
                    extractedAmount = parsed.amountCents,
                    extractedLast4 = parsed.last4,
                    extractedMerchant = parsed.merchant,
                    confidence = parsed.confidence,
                    reviewStatus = reviewStatus
                ).toEntity()
            )

            if (shouldAutoMatch) {
                val targetInst = installmentDao.getById(match!!.installmentId)
                if (targetInst != null) {
                    installmentDao.update(
                        targetInst.copy(
                            status = InstallmentStatus.PAID,
                            paidDate = receivedDate,
                            matchedMessageId = insertedId
                        )
                    )
                    autoMatchedPlanId = targetInst.planId
                    autoMatchedCardId = planDao.getById(targetInst.planId)?.cardId
                    val planInsts = installmentDao.getByPlanId(targetInst.planId)
                    if (planInsts.all { it.status == InstallmentStatus.PAID }) {
                        planDao.updateStatus(targetInst.planId, PlanStatus.COMPLETED)
                    }
                }
            } else if (match != null && match.isAmountMismatch) {
                val targetInst = installmentDao.getById(match.installmentId)
                if (targetInst != null) {
                    installmentDao.update(
                        targetInst.copy(
                            status = InstallmentStatus.MISMATCH,
                            matchedMessageId = insertedId
                        )
                    )
                }
            }

            messageDao.getById(insertedId)!!.toDomain()
        }
        if (autoMatchedPlanId != null) {
            val settledCards = findSettledCardIds(setOfNotNull(autoMatchedCardId))
            onRemindersInvalidated(setOf(autoMatchedPlanId!!), settledCards)
        }
        if (shouldAutoMatch || match?.isAmountMismatch == true) {
            onDataChanged()
        }
        return result
    }

    suspend fun confirmMessage(messageId: Long, matchInstallmentId: Long? = null) {
        var installmentUpdated = false
        var matchedPlanId: Long? = null
        var matchedCardId: Long? = null
        db.withTransaction {
            val msg = messageDao.getById(messageId) ?: return@withTransaction
            messageDao.updateReviewStatus(messageId, ReviewStatus.CONFIRMED)
            if (matchInstallmentId != null) {
                val inst = installmentDao.getById(matchInstallmentId) ?: return@withTransaction
                installmentDao.update(
                    inst.copy(
                        status = InstallmentStatus.PAID,
                        paidDate = msg.receivedAt.atZone(ZoneId.systemDefault()).toLocalDate(),
                        matchedMessageId = messageId
                    )
                )
                installmentUpdated = true
                matchedPlanId = inst.planId
                matchedCardId = planDao.getById(inst.planId)?.cardId
                val planInsts = installmentDao.getByPlanId(inst.planId)
                if (planInsts.all { it.status == InstallmentStatus.PAID }) {
                    planDao.updateStatus(inst.planId, PlanStatus.COMPLETED)
                }
            }
        }
        if (installmentUpdated) {
            if (matchedPlanId != null) {
                val settledCards = findSettledCardIds(setOfNotNull(matchedCardId))
                onRemindersInvalidated(setOf(matchedPlanId!!), settledCards)
            }
            onDataChanged()
        }
    }

    private suspend fun findSettledCardIds(cardIds: Set<Long>): Set<Long> {
        if (cardIds.isEmpty()) return emptySet()
        val (cards, plansWithDetails) = getAllAllPlansAndCardsForWorker()
        val plansByCard = plansWithDetails.groupBy { it.plan.cardId }
        val today = LocalDate.now()
        return cardIds.filter { cardId ->
            val card = cards.firstOrNull { it.id == cardId } ?: return@filter false
            ReminderPolicy.isCardUpcomingStatementSettled(
                card = card,
                plansForCard = plansByCard[cardId].orEmpty(),
                today = today
            )
        }.toSet()
    }

    suspend fun ignoreMessage(messageId: Long) {
        messageDao.updateReviewStatus(messageId, ReviewStatus.IGNORED)
    }

    suspend fun dismissAllPendingMessages() {
        val pending = messageDao.getAll().filter { it.reviewStatus == ReviewStatus.PENDING }
        pending.forEach { messageDao.updateReviewStatus(it.id, ReviewStatus.IGNORED) }
    }

    suspend fun saveCustomTemplate(template: ParserTemplate): Long =
        upsertCustomTemplate(template)

    suspend fun upsertCustomTemplate(template: ParserTemplate): Long =
        templateDao.insert(template.copy(isBuiltIn = false).toEntity())

    suspend fun deleteCustomTemplate(id: Long) {
        templateDao.deleteCustom(id)
    }

    suspend fun getAllAllPlansAndCardsForWorker(): Pair<List<CreditCard>, List<PlanWithDetails>> {
        val cards = cardDao.getAll().map { it.toDomain() }
        val plans = planDao.getAll().map { it.toDomain() }
        val instByPlan = installmentDao.getAll().map { it.toDomain() }.groupBy { it.planId }
        val cardMap = cards.associateBy { it.id }
        val detailed = plans.map { plan ->
            PlanWithDetails(
                plan = plan,
                card = cardMap[plan.cardId],
                installments = (instByPlan[plan.id] ?: emptyList()).sortedBy { it.number }
            )
        }
        return cards to detailed
    }

    suspend fun exportPlansCsv(): String {
        val cards = cardDao.getAll().associateBy { it.id }
        val plans = planDao.getAll()
        val instByPlan = installmentDao.getAll().groupBy { it.planId }

        return buildString {
            appendLine("Plan,Merchant,Category,Card,Last4,Status,Paid,Tenure,Monthly,Remaining,TotalCost,StartDate")
            plans.forEach { plan ->
                val card = cards[plan.cardId]
                val insts = instByPlan[plan.id] ?: emptyList()
                val paidCount = insts.count { it.status == InstallmentStatus.PAID }
                val remaining = if (plan.status == PlanStatus.ACTIVE) {
                    insts.filter { it.status != InstallmentStatus.PAID }.sumOf { it.amount }
                } else 0L
                val totalCost = insts.sumOf { it.amount } + plan.processingFee
                appendLine(
                    listOf(
                        csvEscape(plan.title),
                        csvEscape(plan.merchant.orEmpty()),
                        csvEscape(plan.category.orEmpty()),
                        csvEscape(card?.nickname.orEmpty()),
                        csvEscape(card?.last4.orEmpty()),
                        plan.status.name,
                        paidCount.toString(),
                        plan.tenureMonths.toString(),
                        String.format(Locale.US, "%.2f", plan.monthlyAmount / 100.0),
                        String.format(Locale.US, "%.2f", remaining / 100.0),
                        String.format(Locale.US, "%.2f", totalCost / 100.0),
                        plan.startDate.toString()
                    ).joinToString(",")
                )
            }
        }
    }

    suspend fun exportBackupJson(): String {
        val snapshot = BackupSnapshot(
            exportedAtEpochMs = System.currentTimeMillis(),
            cards = cardDao.getAll().map {
                BackupCard(
                    id = it.id,
                    nickname = it.nickname,
                    bank = it.bank,
                    network = it.network.name,
                    last4 = it.last4,
                    creditLimit = it.creditLimit,
                    currency = it.currency,
                    statementDay = it.statementDay,
                    dueDay = it.dueDay,
                    colorArgb = it.colorArgb,
                    archived = it.archived,
                    monthlyBudgetCap = it.monthlyBudgetCap
                )
            },
            plans = planDao.getAll().map {
                BackupPlan(
                    id = it.id,
                    cardId = it.cardId,
                    title = it.title,
                    merchant = it.merchant,
                    category = it.category,
                    principal = it.principal,
                    monthlyAmount = it.monthlyAmount,
                    tenureMonths = it.tenureMonths,
                    interestRate = it.interestRate,
                    processingFee = it.processingFee,
                    includeFeeInInstallments = it.includeFeeInInstallments,
                    interestType = it.interestType.name,
                    frequency = it.frequency.name,
                    startDateEpochDay = it.startDate.toEpochDay(),
                    status = it.status.name,
                    notes = it.notes,
                    warrantyExpiryEpochDay = it.warrantyExpiryDate?.toEpochDay(),
                    returnWindowEpochDay = it.returnWindowDate?.toEpochDay()
                )
            },
            installments = installmentDao.getAll().map {
                BackupInstallment(
                    id = it.id,
                    planId = it.planId,
                    number = it.number,
                    dueDateEpochDay = it.dueDate.toEpochDay(),
                    amount = it.amount,
                    status = it.status.name,
                    paidDateEpochDay = it.paidDate?.toEpochDay()
                )
            },
            customTemplates = templateDao.getAll().filter { !it.isBuiltIn }.map {
                BackupTemplate(
                    bank = it.bank,
                    senderPattern = it.senderPattern,
                    type = it.type.name,
                    regex = it.regex
                )
            }
        )
        return json.encodeToString(snapshot)
    }

    suspend fun importBackupJson(rawJson: String) {
        val snapshot = json.decodeFromString<BackupSnapshot>(rawJson)
        val customTemplateEntities = snapshot.customTemplates.map {
            ParserTemplate(
                bank = it.bank,
                senderPattern = it.senderPattern,
                type = MessageType.valueOf(it.type),
                regex = it.regex,
                isBuiltIn = false
            ).toEntity()
        }
        val preparedCards = snapshot.cards.map { old ->
            val sanitizedLast4 = Formatters.sanitizeLast4Input(old.last4)
            require(sanitizedLast4.length == 4) { "Invalid card last4 in backup" }
            old.id to CreditCard(
                nickname = old.nickname,
                bank = old.bank,
                network = CardNetwork.valueOf(old.network),
                last4 = sanitizedLast4,
                creditLimit = old.creditLimit,
                currency = old.currency,
                statementDay = old.statementDay.coerceIn(1, 31),
                dueDay = old.dueDay.coerceIn(1, 31),
                colorArgb = old.colorArgb,
                archived = old.archived,
                monthlyBudgetCap = old.monthlyBudgetCap
            ).toEntity()
        }
        val preparedPlans = snapshot.plans.map { old ->
            old.id to InstallmentPlan(
                cardId = old.cardId,
                title = old.title,
                merchant = old.merchant,
                category = old.category,
                principal = old.principal,
                monthlyAmount = old.monthlyAmount,
                tenureMonths = old.tenureMonths,
                interestRate = old.interestRate,
                processingFee = old.processingFee,
                includeFeeInInstallments = old.includeFeeInInstallments,
                interestType = runCatching { InterestType.valueOf(old.interestType) }
                    .getOrDefault(InterestType.REDUCING_BALANCE),
                frequency = runCatching { PaymentFrequency.valueOf(old.frequency) }
                    .getOrDefault(PaymentFrequency.MONTHLY),
                startDate = LocalDate.ofEpochDay(old.startDateEpochDay),
                status = PlanStatus.valueOf(old.status),
                notes = old.notes,
                warrantyExpiryDate = old.warrantyExpiryEpochDay?.let { LocalDate.ofEpochDay(it) },
                returnWindowDate = old.returnWindowEpochDay?.let { LocalDate.ofEpochDay(it) }
            )
        }
        val preparedInstallments = snapshot.installments.map { old ->
            Installment(
                planId = old.planId,
                number = old.number,
                dueDate = LocalDate.ofEpochDay(old.dueDateEpochDay),
                amount = old.amount,
                status = InstallmentStatus.valueOf(old.status),
                paidDate = old.paidDateEpochDay?.let { LocalDate.ofEpochDay(it) }
            )
        }

        db.withTransaction {
            installmentDao.deleteAll()
            planDao.deleteAll()
            cardDao.deleteAll()
            messageDao.deleteAll()
            templateDao.deleteAll()

            templateDao.insertAll(MessageParserEngine.builtInTemplates().map { it.toEntity() })
            if (customTemplateEntities.isNotEmpty()) {
                templateDao.insertAll(customTemplateEntities)
            }

            val cardIdMap = mutableMapOf<Long, Long>()
            preparedCards.forEach { (oldCardId, cardEntity) ->
                val newId = cardDao.insert(cardEntity)
                cardIdMap[oldCardId] = newId
            }

            val planIdMap = mutableMapOf<Long, Long>()
            preparedPlans.forEach { (oldPlanId, plan) ->
                val mappedCardId = cardIdMap[plan.cardId] ?: return@forEach
                val newId = planDao.insert(plan.copy(cardId = mappedCardId).toEntity())
                planIdMap[oldPlanId] = newId
            }

            val restoredInsts = preparedInstallments.mapNotNull { inst ->
                val mappedPlanId = planIdMap[inst.planId] ?: return@mapNotNull null
                inst.copy(planId = mappedPlanId).toEntity()
            }
            if (restoredInsts.isNotEmpty()) {
                installmentDao.insertAll(restoredInsts)
            }
        }
        onDataChanged()
    }

    suspend fun clearAllUserData() {
        db.withTransaction {
            installmentDao.deleteAll()
            planDao.deleteAll()
            cardDao.deleteAll()
            messageDao.deleteAll()
        }
        onClearAllReceipts()
        onDataChanged()
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
