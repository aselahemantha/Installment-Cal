package com.r2ops.tranche.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.r2ops.tranche.domain.model.CardNetwork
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
import com.r2ops.tranche.domain.model.ReviewStatus
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nickname: String,
    val bank: String,
    val network: CardNetwork,
    val last4: String,
    val creditLimit: Long?,
    val currency: String,
    val statementDay: Int,
    val dueDay: Int,
    val colorArgb: Int,
    val archived: Boolean = false,
    val monthlyBudgetCap: Long? = null
)

@Entity(
    tableName = "plans",
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cardId")]
)
data class PlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    val interestType: InterestType = InterestType.REDUCING_BALANCE,
    val frequency: PaymentFrequency = PaymentFrequency.MONTHLY,
    val startDate: LocalDate,
    val status: PlanStatus,
    val notes: String?,
    val warrantyExpiryDate: LocalDate? = null,
    val returnWindowDate: LocalDate? = null,
    val receiptFileName: String? = null,
    val receiptMimeType: String? = null,
    val receiptDisplayName: String? = null
)

@Entity(
    tableName = "installments",
    foreignKeys = [
        ForeignKey(
            entity = PlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("planId"), Index("dueDate")]
)
data class InstallmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    val number: Int,
    val dueDate: LocalDate,
    val amount: Long,
    val status: InstallmentStatus,
    val paidDate: LocalDate?,
    val matchedMessageId: Long?
)

@Entity(tableName = "detected_messages")
data class DetectedMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val source: MessageSource,
    val sender: String,
    val body: String,
    val receivedAt: Instant,
    val type: MessageType,
    val extractedAmount: Long?,
    val extractedLast4: String?,
    val extractedMerchant: String?,
    val confidence: Float,
    val reviewStatus: ReviewStatus
)

@Entity(tableName = "parser_templates")
data class ParserTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bank: String,
    val senderPattern: String,
    val type: MessageType,
    val regex: String,
    val isBuiltIn: Boolean
)

fun CardEntity.toDomain() = CreditCard(
    id = id,
    nickname = nickname,
    bank = bank,
    network = network,
    last4 = last4,
    creditLimit = creditLimit,
    currency = currency,
    statementDay = statementDay,
    dueDay = dueDay,
    colorArgb = colorArgb,
    archived = archived,
    monthlyBudgetCap = monthlyBudgetCap
)

fun CreditCard.toEntity() = CardEntity(
    id = id,
    nickname = nickname,
    bank = bank,
    network = network,
    last4 = last4,
    creditLimit = creditLimit,
    currency = currency,
    statementDay = statementDay,
    dueDay = dueDay,
    colorArgb = colorArgb,
    archived = archived,
    monthlyBudgetCap = monthlyBudgetCap
)

fun PlanEntity.toDomain() = InstallmentPlan(
    id = id,
    cardId = cardId,
    title = title,
    merchant = merchant,
    category = category,
    principal = principal,
    monthlyAmount = monthlyAmount,
    tenureMonths = tenureMonths,
    interestRate = interestRate,
    processingFee = processingFee,
    includeFeeInInstallments = includeFeeInInstallments,
    interestType = interestType,
    frequency = frequency,
    startDate = startDate,
    status = status,
    notes = notes,
    warrantyExpiryDate = warrantyExpiryDate,
    returnWindowDate = returnWindowDate,
    receiptFileName = receiptFileName,
    receiptMimeType = receiptMimeType,
    receiptDisplayName = receiptDisplayName
)

fun InstallmentPlan.toEntity() = PlanEntity(
    id = id,
    cardId = cardId,
    title = title,
    merchant = merchant,
    category = category,
    principal = principal,
    monthlyAmount = monthlyAmount,
    tenureMonths = tenureMonths,
    interestRate = interestRate,
    processingFee = processingFee,
    includeFeeInInstallments = includeFeeInInstallments,
    interestType = interestType,
    frequency = frequency,
    startDate = startDate,
    status = status,
    notes = notes,
    warrantyExpiryDate = warrantyExpiryDate,
    returnWindowDate = returnWindowDate,
    receiptFileName = receiptFileName,
    receiptMimeType = receiptMimeType,
    receiptDisplayName = receiptDisplayName
)

fun InstallmentEntity.toDomain() = Installment(
    id = id,
    planId = planId,
    number = number,
    dueDate = dueDate,
    amount = amount,
    status = status,
    paidDate = paidDate,
    matchedMessageId = matchedMessageId
)

fun Installment.toEntity() = InstallmentEntity(
    id = id,
    planId = planId,
    number = number,
    dueDate = dueDate,
    amount = amount,
    status = status,
    paidDate = paidDate,
    matchedMessageId = matchedMessageId
)

fun DetectedMessageEntity.toDomain() = DetectedMessage(
    id = id,
    source = source,
    sender = sender,
    body = body,
    receivedAt = receivedAt,
    type = type,
    extractedAmount = extractedAmount,
    extractedLast4 = extractedLast4,
    extractedMerchant = extractedMerchant,
    confidence = confidence,
    reviewStatus = reviewStatus
)

fun DetectedMessage.toEntity() = DetectedMessageEntity(
    id = id,
    source = source,
    sender = sender,
    body = body,
    receivedAt = receivedAt,
    type = type,
    extractedAmount = extractedAmount,
    extractedLast4 = extractedLast4,
    extractedMerchant = extractedMerchant,
    confidence = confidence,
    reviewStatus = reviewStatus
)

fun ParserTemplateEntity.toDomain() = ParserTemplate(
    id = id,
    bank = bank,
    senderPattern = senderPattern,
    type = type,
    regex = regex,
    isBuiltIn = isBuiltIn
)

fun ParserTemplate.toEntity() = ParserTemplateEntity(
    id = id,
    bank = bank,
    senderPattern = senderPattern,
    type = type,
    regex = regex,
    isBuiltIn = isBuiltIn
)
