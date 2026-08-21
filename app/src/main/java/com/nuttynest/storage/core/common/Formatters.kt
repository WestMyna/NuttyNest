package com.nuttynest.storage.core.common

import android.content.Context
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.text.NumberFormat
import java.util.Locale

/**
 * §12.6 格式化规则。容量、日期、数字、百分比一律交给系统，
 * 绝对不能手工拼字符串 —— 中英文的小数点、千分位、日期顺序都不一样。
 *
 * java.time 在 minSdk 24 上靠 core library desugaring 提供，
 * 见 app/build.gradle.kts 的 isCoreLibraryDesugaringEnabled。
 */
object Formatters {

    /** 容量。系统会按 locale 给出 "1.2 GB" 或 "1,2 Go" */
    fun size(context: Context, bytes: Long): String =
        Formatter.formatFileSize(context, bytes)

    /** 中等长度日期，如「2026年8月13日」/「Aug 13, 2026」 */
    fun date(millis: Long, locale: Locale, zone: ZoneId = ZoneId.systemDefault()): String =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(locale)
            .format(Instant.ofEpochMilli(millis).atZone(zone))

    /** 相对时间，如「3 个月前」/「3 months ago」 */
    fun relativeTime(millis: Long, now: Long = System.currentTimeMillis()): CharSequence =
        DateUtils.getRelativeTimeSpanString(millis, now, DateUtils.MINUTE_IN_MILLIS)

    fun number(value: Long, locale: Locale): String =
        NumberFormat.getInstance(locale).format(value)

    fun percent(fraction: Float, locale: Locale): String =
        NumberFormat.getPercentInstance(locale).format(fraction)
}

/**
 * §4.2 要求容量值一律「数值 + 单位」分开排版：数值走 D1/D2 的 Nunito，
 * 单位走 T1，两者基线对齐。所以这里把系统格式化的结果再拆一次。
 */
data class SizeParts(val value: String, val unit: String)

fun formatSizeParts(context: Context, bytes: Long): SizeParts {
    val formatted = Formatter.formatFileSize(context, bytes)
    // 系统给的是 "1.2 GB" 这种，最后一个空格之后是单位；没有空格时整串当数值
    val split = formatted.lastIndexOf(' ')
    return if (split > 0) {
        SizeParts(formatted.substring(0, split), formatted.substring(split + 1))
    } else {
        SizeParts(formatted, "")
    }
}

/** 当前生效的 locale，语言切换后会随 Activity 重建刷新 */
@Composable
fun currentLocale(): Locale {
    val configuration = LocalConfiguration.current
    return remember(configuration) { configuration.locales[0] }
}

/**
 * 「12,483 项」。复数资源里的数量占位符都是 %1$s 而不是 %1$d，
 * 就是为了在这里塞进带千分位的数字 —— 直接把 Int 交给 %d 会丢掉分隔符。
 */
@Composable
fun pluralCount(@PluralsRes id: Int, count: Int): String =
    pluralStringResource(id, count, Formatters.number(count.toLong(), currentLocale()))

@Composable
fun rememberSizeFormatter(): (Long) -> String {
    val context = LocalContext.current
    return remember(context) { { bytes: Long -> Formatters.size(context, bytes) } }
}
