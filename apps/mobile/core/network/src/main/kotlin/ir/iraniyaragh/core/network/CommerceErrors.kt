package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind

internal fun AppError.isUncertain(): Boolean = when (kind) {
    AppErrorKind.OFFLINE,
    AppErrorKind.TIMEOUT,
    AppErrorKind.UNKNOWN,
    AppErrorKind.API,
    -> true
    else -> false
}

internal fun AppError.isQuoteChanged(): Boolean = code in setOf(
    "QUOTE_CHANGED",
    "SHIPPING_QUOTE_CHANGED",
    "STALE_VERSION",
)

internal fun AppError.isStockConflict(): Boolean = code in setOf(
    "INSUFFICIENT_STOCK",
    "SKU_NOT_SELLABLE",
    "SKU_NOT_FOUND",
    "CART_LINE_LIMIT_EXCEEDED",
)

internal fun AppError.isCouponRejection(): Boolean = code?.startsWith("COUPON_") == true

internal fun AppError.asLabel(): String = code ?: message ?: kind.name
