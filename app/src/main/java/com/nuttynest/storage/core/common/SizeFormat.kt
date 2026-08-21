package com.nuttynest.storage.core.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.text.NumberFormat
import java.util.Locale

/**
 * 容量格式化。
 *
 * §12.6 的原则是「交给系统」，但这里刻意没有用 [android.text.format.Formatter.formatFileSize]，
 * 原因是它在 API 26 以上走 SI 进制（1 GB = 1000 MB），同一份字节数会比 web 原型多出约 7%，
 * 逐像素比对会全部对不上。原型定的是 1024 进制 + GB 标签，先以原型为准。
 *
 * 真实数据接进来时这里要重新决策：系统设置里的容量是 SI 的，长期跟设置对不上更糟。
 * 届时改这一个函数即可，同时要把 web 的 i18n/index.ts 一起改掉。
 */
private val Units = arrayOf("B", "KB", "MB", "GB", "TB")

data class SizeText(val value: String, val unit: String) {
    override fun toString(): String = "$value $unit"
}

fun formatSizeParts(bytes: Double, locale: Locale): SizeText {
    var n = kotlin.math.abs(bytes)
    var i = 0
    while (n >= 1024 && i < Units.lastIndex) {
        n /= 1024
        i++
    }
    // 三位数以上不留小数，B 也不留 —— 与 web 的 digits 判断逐条一致
    val digits = if (n >= 100 || i == 0) 0 else 1
    val text = NumberFormat.getInstance(locale).apply {
        minimumFractionDigits = digits
        maximumFractionDigits = digits
    }.format(n)
    return SizeText(text, Units[i])
}

fun formatSizeParts(bytes: Long, locale: Locale): SizeText = formatSizeParts(bytes.toDouble(), locale)

fun formatSize(bytes: Long, locale: Locale): String = formatSizeParts(bytes, locale).toString()

@Composable
fun rememberSizeText(): (Long) -> String {
    val locale = currentLocale()
    return remember(locale) { { bytes -> formatSize(bytes, locale) } }
}

@Composable
fun rememberSizeParts(): (Long) -> SizeText {
    val locale = currentLocale()
    return remember(locale) { { bytes -> formatSizeParts(bytes, locale) } }
}

const val KB: Long = 1024
const val MB: Long = 1024 * KB
const val GB: Long = 1024 * MB
