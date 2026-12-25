package com.r2ops.tranche.domain.calculator

import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.CurrencyAmount
import com.r2ops.tranche.domain.util.Formatters

/**
 * Aggregates monetary totals strictly per currency code so multi-currency cardholders
 * never see distorted cross-currency sums.
 */
object MultiCurrencyAggregator {

    fun normalizeCurrency(code: String?, defaultCurrency: String): String =
        code?.trim()?.uppercase()?.ifBlank { null }
            ?: defaultCurrency.trim().uppercase().ifBlank { "USD" }

    fun distinctCurrencies(cards: List<CreditCard>, defaultCurrency: String): List<String> {
        val normalizedDefault = normalizeCurrency(defaultCurrency, "USD")
        val codes = cards.map { normalizeCurrency(it.currency, normalizedDefault) }.distinct()
        if (codes.isEmpty()) return listOf(normalizedDefault)
        return codes.sortedWith(
            compareBy<String>({ if (it == normalizedDefault) 0 else 1 }, { it })
        )
    }

    fun groupByCurrency(
        entries: List<Pair<String?, Long>>,
        defaultCurrency: String
    ): List<CurrencyAmount> {
        val normalizedDefault = normalizeCurrency(defaultCurrency, "USD")
        val totals = linkedMapOf<String, Long>()
        entries.forEach { (rawCode, amount) ->
            val code = normalizeCurrency(rawCode, normalizedDefault)
            totals[code] = (totals[code] ?: 0L) + amount
        }
        val nonZero = totals.filterValues { it != 0L }
        val source = if (nonZero.isNotEmpty()) nonZero else totals
        return source.entries
            .map { (code, sum) -> CurrencyAmount(currencyCode = code, amountCents = sum) }
            .sortedWith(
                compareBy<CurrencyAmount>(
                    { if (it.currencyCode == normalizedDefault) 0 else 1 },
                    { -it.amountCents },
                    { it.currencyCode }
                )
            )
    }

    fun primaryAmount(
        totals: List<CurrencyAmount>,
        defaultCurrency: String
    ): CurrencyAmount {
        val normalizedDefault = normalizeCurrency(defaultCurrency, "USD")
        return totals.firstOrNull { it.currencyCode == normalizedDefault }
            ?: totals.firstOrNull()
            ?: CurrencyAmount(currencyCode = normalizedDefault, amountCents = 0L)
    }

    fun secondaryAmounts(
        totals: List<CurrencyAmount>,
        primaryCurrency: String
    ): List<CurrencyAmount> {
        val normalizedPrimary = normalizeCurrency(primaryCurrency, "USD")
        return totals.filter {
            it.currencyCode != normalizedPrimary && it.amountCents > 0L
        }
    }

    fun formatSecondarySummary(secondaries: List<CurrencyAmount>): String? {
        if (secondaries.isEmpty()) return null
        return secondaries.joinToString(" · ") { item ->
            Formatters.formatCompactMoney(item.amountCents, item.currencyCode)
        }
    }
}
