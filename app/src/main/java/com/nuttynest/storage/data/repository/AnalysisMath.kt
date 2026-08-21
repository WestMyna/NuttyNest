package com.nuttynest.storage.data.repository

import kotlin.math.abs

internal fun hammingDistance(first: Long, second: Long): Int =
    java.lang.Long.bitCount(first xor second)

internal fun normalizedHistogramDistance(left: IntArray, right: IntArray): Double {
    require(left.size == right.size)
    val leftTotal = left.sum().coerceAtLeast(1).toDouble()
    val rightTotal = right.sum().coerceAtLeast(1).toDouble()
    return left.indices.sumOf { abs(left[it] / leftTotal - right[it] / rightTotal) } / 2.0
}

internal fun keepBothName(original: String, exists: (String) -> Boolean): String {
    val extension = original.substringAfterLast('.', "").takeIf { original.contains('.') && it.isNotEmpty() }
    val suffix = extension?.let { ".$it" }.orEmpty()
    val base = original.removeSuffix(suffix)
    var number = 1
    while (true) {
        val candidate = "$base ($number)$suffix"
        if (!exists(candidate)) return candidate
        number++
    }
}
