package com.r2ops.tranche.domain.parser

import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.MessageType
import com.r2ops.tranche.domain.model.ParserTemplate
import com.r2ops.tranche.domain.model.PlanStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToLong

data class ParsedMessageResult(
    val type: MessageType,
    val amountCents: Long?,
    val last4: String?,
    val merchant: String?,
    val confidence: Float,
    val matchedTemplateId: Long? = null
)

data class MatchCandidate(
    val installmentId: Long,
    val planId: Long,
    val confidence: Float,
    val isAmountMismatch: Boolean,
    val mismatchNote: String? = null
)

enum class AutoMatchOutcome {
    WOULD_AUTO_MATCH,
    PENDING_REVIEW
}

data class ParserDiagnosticReport(
    val parsed: ParsedMessageResult,
    val matchedTemplate: ParserTemplate?,
    val matchCandidate: MatchCandidate?,
    val combinedConfidence: Float?,
    val outcome: AutoMatchOutcome,
    val reasons: List<String>
)

object MessageParserEngine {

    fun builtInTemplates(): List<ParserTemplate> = listOf(
        ParserTemplate(
            bank = "Chase",
            senderPattern = "(?i)chase",
            type = MessageType.CONVERSION,
            regex = "(?i)(?:converted|new installment|easy pay|my chase plan).*?(?:\\$|USD\\s?)([0-9,]+(?:\\.[0-9]{1,2})?).*?(?:card|ending in|••••|x+)\\s?(\\d{4})",
            isBuiltIn = true
        ),
        ParserTemplate(
            bank = "Citi",
            senderPattern = "(?i)citi",
            type = MessageType.CONVERSION,
            regex = "(?i)(?:converted|new installment|flex pay setup|split into).*?(?:\\$|USD\\s?)([0-9,]+(?:\\.[0-9]{1,2})?).*?(?:card|ending|x+)\\s?(\\d{4})",
            isBuiltIn = true
        ),
        ParserTemplate(
            bank = "Chase",
            senderPattern = "(?i)chase",
            type = MessageType.STATEMENT,
            regex = "(?i)statement.*?(?:balance|ready).*?(?:\\$|USD\\s?)([0-9,]+(?:\\.[0-9]{1,2})?).*?(?:card|ending in|••••|x+)?\\s?(\\d{4})?",
            isBuiltIn = true
        ),
        ParserTemplate(
            bank = "Chase",
            senderPattern = "(?i)chase",
            type = MessageType.PAYMENT,
            regex = "(?i)payment.*?(?:received|posted|thank you).*?(?:\\$|USD\\s?)([0-9,]+(?:\\.[0-9]{1,2})?).*?(?:card|ending in|••••|x+)?\\s?(\\d{4})?",
            isBuiltIn = true
        ),
        ParserTemplate(
            bank = "Chase",
            senderPattern = "(?i)chase",
            type = MessageType.DEDUCTION,
            regex = "(?i)(?:installment|deduction|autopay|charge).*?(?:\\$|USD\\s?)([0-9,]+(?:\\.[0-9]{1,2})?).*?(?:card|ending in|••••|x+)\\s?(\\d{4})(?:.*?(?:for|at)\\s+([A-Za-z0-9 &\\-']+))?",
            isBuiltIn = true
        ),
        ParserTemplate(
            bank = "Citi",
            senderPattern = "(?i)citi",
            type = MessageType.DEDUCTION,
            regex = "(?i)(?:emi|flex pay|installment).*?(?:\\$|USD\\s?)([0-9,]+(?:\\.[0-9]{1,2})?).*?(?:card|ending|x+)\\s?(\\d{4})(?:.*?(?:at|for)\\s+([A-Za-z0-9 &\\-']+))?",
            isBuiltIn = true
        ),
        ParserTemplate(
            bank = "Amex",
            senderPattern = "(?i)amex|american express",
            type = MessageType.DEDUCTION,
            regex = "(?i)(?:plan it|installment|monthly charge).*?(?:\\$|USD\\s?)([0-9,]+(?:\\.[0-9]{1,2})?).*?(?:ending|card|x+)\\s?(\\d{4})(?:.*?(?:at|for)\\s+([A-Za-z0-9 &\\-']+))?",
            isBuiltIn = true
        ),
        ParserTemplate(
            bank = "Generic Bank",
            senderPattern = ".*",
            type = MessageType.CONVERSION,
            regex = "(?i)(?:converted|new installment|split into).*?(?:\\$|€|£|(?:USD|LKR|EUR|GBP|INR|Rs\\.?)\\s?)([0-9,]+(?:\\.[0-9]{1,2})?).*?(?:card|ending|••••|x+)\\s?(\\d{4})",
            isBuiltIn = true
        ),
        ParserTemplate(
            bank = "Generic Bank",
            senderPattern = ".*",
            type = MessageType.DEDUCTION,
            regex = "(?i)(?:installment|emi|epp|deducted|deduction|auto-?debit).*?(?:\\$|€|£|(?:USD|LKR|EUR|GBP|INR|Rs\\.?)\\s?)([0-9,]+(?:\\.[0-9]{1,2})?).*?(?:card|ending|••••|x+)\\s?(\\d{4})",
            isBuiltIn = true
        )
    )

    fun parseMessage(
        sender: String,
        body: String,
        templates: List<ParserTemplate> = builtInTemplates()
    ): ParsedMessageResult {
        val normalizedBody = body.trim()
        val orderedTemplates = templates.sortedWith(
            compareBy<ParserTemplate> { if (it.isBuiltIn) 1 else 0 }
                .thenBy { typePriority(it.type) }
        )

        for (template in orderedTemplates) {
            val senderMatches = runCatching {
                Regex(template.senderPattern).containsMatchIn(sender) ||
                    Regex(template.senderPattern).containsMatchIn(normalizedBody)
            }.getOrDefault(false)

            if (!senderMatches) continue

            val match = runCatching { Regex(template.regex).find(normalizedBody) }.getOrNull()
            if (match != null) {
                val amountStr = match.groupValues.getOrNull(1)
                val last4Str = match.groupValues.getOrNull(2)?.takeIf { it.length == 4 }
                val merchantStr = match.groupValues.getOrNull(3)?.trim()?.takeIf { it.isNotBlank() }

                val amountCents = parseAmountToCents(amountStr)
                val confidence = computeParseConfidence(
                    hasTemplate = true,
                    amountCents = amountCents,
                    last4 = last4Str,
                    merchant = merchantStr
                )
                return ParsedMessageResult(
                    type = template.type,
                    amountCents = amountCents,
                    last4 = last4Str,
                    merchant = merchantStr ?: extractFallbackMerchant(normalizedBody),
                    confidence = confidence,
                    matchedTemplateId = template.id.takeIf { it > 0L }
                )
            }
        }

        // Heuristic fallback parser
        val fallbackAmount = extractFallbackAmount(normalizedBody)
        val fallbackLast4 = extractFallbackLast4(normalizedBody)
        val fallbackMerchant = extractFallbackMerchant(normalizedBody)
        val fallbackType = classifyTypeHeuristically(normalizedBody)

        val confidence = computeParseConfidence(
            hasTemplate = false,
            amountCents = fallbackAmount,
            last4 = fallbackLast4,
            merchant = fallbackMerchant
        )

        return ParsedMessageResult(
            type = fallbackType,
            amountCents = fallbackAmount,
            last4 = fallbackLast4,
            merchant = fallbackMerchant,
            confidence = confidence
        )
    }

    fun findBestMatch(
        parsed: ParsedMessageResult,
        receivedDate: LocalDate,
        cards: List<CreditCard>,
        plans: List<InstallmentPlan>,
        installments: List<Installment>
    ): MatchCandidate? {
        if (parsed.type != MessageType.DEDUCTION && parsed.type != MessageType.UNKNOWN) {
            return null
        }

        val matchingCardIds = if (parsed.last4 != null) {
            cards.filter { it.last4 == parsed.last4 && !it.archived }.map { it.id }.toSet()
        } else {
            cards.filter { !it.archived }.map { it.id }.toSet()
        }
        if (matchingCardIds.isEmpty()) return null

        val matchingPlanIds = plans
            .filter { it.status == PlanStatus.ACTIVE && it.cardId in matchingCardIds }
            .associateBy { it.id }

        val candidateInstallments = installments.filter { inst ->
            inst.planId in matchingPlanIds &&
                (inst.status == InstallmentStatus.UPCOMING || inst.status == InstallmentStatus.MISSED)
        }
        if (candidateInstallments.isEmpty()) return null

        val scored = candidateInstallments.mapNotNull { inst ->
            val daysDelta = abs(ChronoUnit.DAYS.between(inst.dueDate, receivedDate))
            if (daysDelta > 18) return@mapNotNull null

            val plan = matchingPlanIds[inst.planId] ?: return@mapNotNull null
            var score = 0.25f
            if (parsed.last4 != null && cards.any { it.id == plan.cardId && it.last4 == parsed.last4 }) {
                score += 0.30f
            }

            // Date proximity score
            score += when {
                daysDelta <= 3 -> 0.20f
                daysDelta <= 7 -> 0.12f
                else -> 0.05f
            }

            var isMismatch = false
            var mismatchNote: String? = null
            val parsedAmount = parsed.amountCents
            if (parsedAmount != null && inst.amount > 0L) {
                val pctDiff = abs(parsedAmount - inst.amount).toDouble() / inst.amount.toDouble()
                if (pctDiff <= 0.02) {
                    score += 0.25f
                } else {
                    isMismatch = true
                    mismatchNote = "Expected ${inst.amount / 100.0}, got ${parsedAmount / 100.0}"
                    score -= 0.15f
                }
            }

            if (!parsed.merchant.isNullOrBlank()) {
                val m = parsed.merchant.lowercase()
                val matchesMerchant = (plan.merchant?.lowercase()?.contains(m) == true) ||
                    plan.title.lowercase().contains(m)
                if (matchesMerchant) score += 0.10f
            }

            MatchCandidate(
                installmentId = inst.id,
                planId = inst.planId,
                confidence = score.coerceIn(0f, 1f),
                isAmountMismatch = isMismatch,
                mismatchNote = mismatchNote
            )
        }

        return scored.maxByOrNull { it.confidence }
    }

    fun validateRegex(pattern: String): String? {
        if (pattern.isBlank()) return "Pattern cannot be empty"
        return try {
            Regex(pattern)
            null
        } catch (err: Exception) {
            err.message ?: "Invalid regex pattern"
        }
    }

    fun diagnoseMessage(
        sender: String,
        body: String,
        receivedDate: LocalDate = LocalDate.now(),
        templates: List<ParserTemplate> = builtInTemplates(),
        cards: List<CreditCard> = emptyList(),
        plans: List<InstallmentPlan> = emptyList(),
        installments: List<Installment> = emptyList()
    ): ParserDiagnosticReport {
        val parsed = parseMessage(sender, body, templates)
        val matchedTemplate = parsed.matchedTemplateId?.let { id ->
            templates.firstOrNull { it.id == id }
        }
        val reasons = mutableListOf<String>()

        if (matchedTemplate != null) {
            val scope = if (matchedTemplate.isBuiltIn) "built-in" else "custom"
            reasons.add("Matched $scope template for ${matchedTemplate.bank} (${matchedTemplate.type.displayName}).")
        } else {
            reasons.add("No template regex matched; fell back to heuristic parser.")
        }

        if (parsed.amountCents == null || parsed.amountCents <= 0L) {
            reasons.add("Could not extract a transaction amount.")
        }
        if (parsed.last4 == null) {
            reasons.add("Could not extract the card's last 4 digits.")
        } else if (cards.isNotEmpty() && cards.none { !it.archived && it.last4 == parsed.last4 }) {
            reasons.add("Card ending in •••• ${parsed.last4} does not match any active card.")
        }

        val candidate = findBestMatch(parsed, receivedDate, cards, plans, installments)
        val combined = candidate?.let { (parsed.confidence + it.confidence) / 2f }
        val threshold = 0.85f

        val outcome = when {
            parsed.type != MessageType.DEDUCTION && parsed.type != MessageType.UNKNOWN -> {
                reasons.add("Message type '${parsed.type.displayName}' does not auto-mark installments paid.")
                AutoMatchOutcome.PENDING_REVIEW
            }
            candidate == null -> {
                if (cards.isEmpty() || plans.isEmpty()) {
                    reasons.add("No active installment plans available to match against.")
                } else {
                    reasons.add("No unpaid installment due within ±18 days of ${receivedDate}.")
                }
                AutoMatchOutcome.PENDING_REVIEW
            }
            candidate.isAmountMismatch -> {
                reasons.add("Amount mismatch detected (${candidate.mismatchNote ?: "differs by >2%"}). Flagged for review.")
                AutoMatchOutcome.PENDING_REVIEW
            }
            combined != null && combined >= threshold -> {
                reasons.add("Combined confidence ${(combined * 100).toInt()}% meets the 85% auto-match threshold.")
                AutoMatchOutcome.WOULD_AUTO_MATCH
            }
            else -> {
                val pct = ((combined ?: 0f) * 100).toInt()
                reasons.add("Combined confidence $pct% is below the 85% auto-match threshold.")
                AutoMatchOutcome.PENDING_REVIEW
            }
        }

        return ParserDiagnosticReport(
            parsed = parsed,
            matchedTemplate = matchedTemplate,
            matchCandidate = candidate,
            combinedConfidence = combined,
            outcome = outcome,
            reasons = reasons
        )
    }

    /**
     * Generates a reusable custom [ParserTemplate] from user-selected tokens in Teach Mode.
     */
    fun createCustomTemplate(
        bank: String,
        senderPattern: String,
        type: MessageType,
        sampleText: String,
        amountToken: String,
        last4Token: String,
        merchantToken: String?
    ): ParserTemplate {
        val cleanAmount = amountToken.trim().trimStart('$', '€', '£')
        val cleanLast4 = last4Token.trim().takeLast(4)
        val currencyPrefixRegex = "(?:\\$|€|£|(?:USD|LKR|EUR|GBP|INR|Rs\\.?)\\s?)"
        val anchorToken = if (cleanAmount.isNotBlank() && sampleText.contains(cleanAmount)) {
            cleanAmount
        } else {
            amountToken.trim()
        }
        val beforeAmount = if (anchorToken.isNotBlank()) {
            sampleText.substringBefore(anchorToken).trimEnd()
        } else {
            ""
        }
        val tokenBeforeAmount = beforeAmount.split(Regex("\\s+")).lastOrNull().orEmpty()
        val hasCurrencyBefore = amountToken.trim().firstOrNull() in setOf('$', '€', '£') ||
            Regex("(?i)(?:\\$|€|£|USD|LKR|EUR|GBP|INR|Rs\\.?)$").containsMatchIn(beforeAmount)

        val amountCapture = when {
            hasCurrencyBefore -> "$currencyPrefixRegex([0-9,]+(?:\\.[0-9]{1,2})?)"
            tokenBeforeAmount.isNotBlank() ->
                "${Regex.escape(tokenBeforeAmount)}\\s+$currencyPrefixRegex?([0-9,]+(?:\\.[0-9]{1,2})?)"
            else -> "$currencyPrefixRegex([0-9,]+(?:\\.[0-9]{1,2})?)"
        }

        val regex = buildString {
            append("(?i)")
            append(amountCapture)
            if (cleanLast4.length == 4) {
                append(".*?(?:card|ending|••••|x+)?\\s?(\\d{4})")
            } else {
                append(".*?(?:card|ending|••••|x+)\\s?(\\d{4})")
            }
            if (!merchantToken.isNullOrBlank()) {
                val prefix = sampleText.substringBefore(merchantToken).trimEnd().split(" ").lastOrNull().orEmpty()
                if (prefix.isNotBlank()) {
                    append(".*?")
                    append(Regex.escape(prefix))
                    append("\\s+([A-Za-z0-9 &\\-']+)")
                }
            }
        }
        return ParserTemplate(
            bank = bank.ifBlank { "Custom Bank" },
            senderPattern = senderPattern.ifBlank { Regex.escape(bank.ifBlank { ".*" }) },
            type = type,
            regex = regex,
            isBuiltIn = false
        )
    }

    private fun parseAmountToCents(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.replace(",", "").replace(Regex("[^0-9.]"), "")
        val doubleVal = cleaned.toDoubleOrNull() ?: return null
        return (doubleVal * 100.0).roundToLong()
    }

    private fun extractFallbackAmount(text: String): Long? {
        val regex = Regex("(?i)(?:\\$|€|£|(?:USD|LKR|EUR|GBP|INR|Rs\\.?)\\s?)([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)")
        val match = regex.find(text) ?: return null
        return parseAmountToCents(match.groupValues[1])
    }

    private fun extractFallbackLast4(text: String): String? {
        val regex = Regex("(?i)(?:card|ending in|ending|••••|x{2,4})\\s*[-:]?\\s*(\\d{4})\\b")
        return regex.find(text)?.groupValues?.getOrNull(1)
    }

    private fun extractFallbackMerchant(text: String): String? {
        val regex = Regex("(?i)(?:for|at|merchant[:\\s])\\s+([A-Z][A-Za-z0-9 &\\-']{2,24})")
        return regex.find(text)?.groupValues?.getOrNull(1)?.trim()
    }

    private fun classifyTypeHeuristically(text: String): MessageType {
        val lower = text.lowercase()
        return when {
            listOf("converted", "easy pay", "new plan", "split into").any { it in lower } -> MessageType.CONVERSION
            listOf("statement", "bill ready", "closing balance").any { it in lower } -> MessageType.STATEMENT
            listOf("payment received", "thank you payment", "credited").any { it in lower } -> MessageType.PAYMENT
            listOf("installment", "deduction", "emi", "epp", "autopay", "auto-debit").any { it in lower } -> MessageType.DEDUCTION
            else -> MessageType.UNKNOWN
        }
    }

    private fun typePriority(type: MessageType): Int = when (type) {
        MessageType.CONVERSION -> 0
        MessageType.STATEMENT -> 1
        MessageType.PAYMENT -> 2
        MessageType.DEDUCTION -> 3
        MessageType.UNKNOWN -> 4
    }

    private fun computeParseConfidence(
        hasTemplate: Boolean,
        amountCents: Long?,
        last4: String?,
        merchant: String?
    ): Float {
        var score = if (hasTemplate) 0.45f else 0.25f
        if (amountCents != null && amountCents > 0L) score += 0.25f
        if (last4 != null) score += 0.20f
        if (!merchant.isNullOrBlank()) score += 0.10f
        return score.coerceIn(0f, 1f)
    }
}
