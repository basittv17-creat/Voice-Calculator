@file:kotlinx.serialization.UseSerializers(DecimalSerializer::class)

package com.awasigogera.voicecalculator.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID

enum class Language(val tag: String) { URDU("ur-PK"), HINDI("hi-IN") }
enum class Digits { LATIN, NATIVE }
enum class Currency(val scale: Int) { PKR(2), INR(2), USD(2), AED(2) }
enum class PriceMode { PER_UNIT, LINE_TOTAL }
enum class BalanceDirection { DUE, EXACT, CHANGE }

enum class UnitType(val urdu: String, val hindi: String, val symbol: String) {
    KG("کلو", "किलो", "kg"), G("گرام", "ग्राम", "g"), L("لیٹر", "लीटर", "L"),
    ML("ملی لیٹر", "मिलीलीटर", "mL"), PIECE("عدد", "नग", "pc"),
    DOZEN("درجن", "दर्जन", "doz"), PACKET("پیکٹ", "पैकेट", "pkt"),
    BOX("ڈبہ", "डिब्बा", "box"), OTHER("اپنی اکائی", "अपनी इकाई", "");

    fun label(language: Language) = if (language == Language.URDU) urdu else hindi
}

@kotlinx.serialization.Serializable
data class Settings(
    val language: Language = Language.URDU,
    val currency: Currency = Currency.PKR,
    val digits: Digits = Digits.LATIN,
    val speechModel: String? = null,
    val speechStatus: SpeechModelStatus = SpeechModelStatus.UNAVAILABLE
)

enum class SpeechModelStatus { UNAVAILABLE, EVALUATION, BUNDLED, INITIALIZED, ENGINE_ERROR }

@kotlinx.serialization.Serializable
data class Item(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val quantity: BigDecimal,
    val unit: UnitType,
    val customUnit: String = "",
    val mode: PriceMode,
    val price: BigDecimal,
    val originalPhrase: String? = null,
    val rateUnit: UnitType = unit
) {
    init {
        require(unit.compatible(rateUnit))
        require(name.isNotBlank() && name.length <= 100)
        require(quantity.signum() > 0 && decimal(quantity.toPlainString(), 6) != null)
        require(price.signum() >= 0 && decimal(price.toPlainString(), 2) != null)
        require(if (unit == UnitType.OTHER) customUnit.isNotBlank() else customUnit.isEmpty())
    }

    fun lineTotal(currency: Currency) = money(
        if (mode == PriceMode.PER_UNIT) quantity.movePointRight(unit.power() - rateUnit.power()).multiply(price) else price, currency
    )

    fun unitLabel(language: Language) = if (unit == UnitType.OTHER) customUnit else unit.label(language)
}

@kotlinx.serialization.Serializable
data class Draft(
    val savedId: String? = null,
    val expectedRevision: Long? = null,
    val items: List<Item> = emptyList(),
    val currency: Currency = Currency.PKR,
    val discount: String = "",
    val received: String = "",
    val customer: String = "",
    val notes: String = "",
    val shop: String = "",
    val percent: Boolean = false
)

@kotlinx.serialization.Serializable
data class Totals(val subtotal: BigDecimal, val discount: BigDecimal, val grandTotal: BigDecimal,
                  val received: BigDecimal, val balance: BigDecimal, val direction: BalanceDirection)

@kotlinx.serialization.Serializable
data class Bill(
    val id: String,
    val number: String,
    val createdAt: Long,
    val updatedAt: Long,
    val revision: Long,
    val draft: Draft,
    val totals: Totals
)

enum class BillProblem { DISCOUNT_FORMAT, PAYMENT_FORMAT, DISCOUNT_TOO_LARGE }
class InvalidBill(val problem: BillProblem) : IllegalArgumentException(problem.name)

fun money(value: BigDecimal, currency: Currency) = value.setScale(currency.scale, RoundingMode.HALF_UP)

fun subtotal(draft: Draft): BigDecimal =
    draft.items.fold(money(BigDecimal.ZERO, draft.currency)) { sum, item ->
        sum + item.lineTotal(draft.currency)
    }

fun totals(draft: Draft): Totals {
    val subtotal = subtotal(draft)
    val input = readMoney(draft.discount, draft.currency, BillProblem.DISCOUNT_FORMAT)
    if (draft.percent && input > BigDecimal("100")) throw InvalidBill(BillProblem.DISCOUNT_TOO_LARGE)
    val discount = if (draft.percent) money(subtotal.multiply(input).movePointLeft(2), draft.currency) else input
    val received = readMoney(draft.received, draft.currency, BillProblem.PAYMENT_FORMAT)
    if (discount > subtotal) throw InvalidBill(BillProblem.DISCOUNT_TOO_LARGE)
    val grandTotal = subtotal - discount
    val difference = grandTotal - received
    val direction = when (difference.signum()) {
        1 -> BalanceDirection.DUE
        -1 -> BalanceDirection.CHANGE
        else -> BalanceDirection.EXACT
    }
    return Totals(subtotal, discount, grandTotal, received, difference.abs(), direction)
}

private fun readMoney(input: String, currency: Currency, problem: BillProblem): BigDecimal {
    if (input.isBlank()) return money(BigDecimal.ZERO, currency)
    return money(decimal(input, currency.scale) ?: throw InvalidBill(problem), currency)
}

fun normalizeDigits(input: String) = input.map { char ->
    val digit = Character.digit(char, 10)
    when {
        digit >= 0 -> '0' + digit
        char == '٫' -> '.'
        else -> char
    }
}.joinToString("")

fun decimal(input: String, maxScale: Int): BigDecimal? {
    val normalized = normalizeDigits(input.trim())
    if (!normalized.matches(Regex("(?:[0-9]{1,12}(?:\\.[0-9]*)?|\\.[0-9]+)"))) return null
    return normalized.toBigDecimalOrNull()?.takeIf { it.scale() <= maxScale }
}

fun quantitySummaries(items: List<Item>): Map<Pair<UnitType, String>, BigDecimal> =
    items.groupingBy { it.unit to it.customUnit.lowercase(Locale.ROOT) }
        .fold(BigDecimal.ZERO) { sum, item -> sum + item.quantity }

fun UnitType.compatible(other: UnitType) = this == other ||
    setOf(this, other) == setOf(UnitType.G, UnitType.KG) ||
    setOf(this, other) == setOf(UnitType.ML, UnitType.L)

private fun UnitType.power() = if (this == UnitType.KG || this == UnitType.L) 3 else 0
