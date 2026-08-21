import { computed } from 'vue'
import { useLocaleStore } from '@/stores/locale'
import { zhCN } from './zh-CN'
import { en } from './en'

/**
 * §12 多语言。字符串键遵循 §12.7 的 {页面}_{元素}_{语义} 命名，
 * 与 Android 的 strings.xml 名称完全一致，迁移时可直接对拷。
 *
 * 占位符用位置参数 %1$s / %2$s（§12.7），因为英文语序可能与中文不同。
 */

export interface Plural {
  /** 中文只有 other 形，英文有 one / other 两形 */
  one?: string
  other: string
}

export type MessageMap = Record<string, string | Plural>

const dictionaries: Record<string, MessageMap> = { 'zh-CN': zhCN, en }

function interpolate(template: string, params: (string | number)[]): string {
  return template.replace(/%(\d+)\$s/g, (_, i: string) => String(params[Number(i) - 1] ?? ''))
}

export function useI18n() {
  const store = useLocaleStore()
  const locale = computed(() => store.locale)
  const dict = computed(() => dictionaries[store.locale] ?? zhCN)
  const isEn = computed(() => store.locale === 'en')

  /** 普通字符串。缺失时回落中文，再缺失则暴露 key，便于走查时发现遗漏 */
  function t(key: string, ...params: (string | number)[]): string {
    const raw = dict.value[key] ?? zhCN[key]
    if (raw === undefined) return `⟨${key}⟩`
    const text = typeof raw === 'string' ? raw : raw.other
    return params.length ? interpolate(text, params) : text
  }

  /**
   * §12.6 带数量的文案一律走 plurals，不要用 t() 拼数字。
   * count 会自动作为 %1$s 传入。
   */
  function tp(key: string, count: number, ...params: (string | number)[]): string {
    const raw = dict.value[key] ?? zhCN[key]
    if (raw === undefined) return `⟨${key}⟩`
    if (typeof raw === 'string') return interpolate(raw, [formatCount(count, locale.value), ...params])
    const form = count === 1 && raw.one ? raw.one : raw.other
    return interpolate(form, [formatCount(count, locale.value), ...params])
  }

  return {
    t,
    tp,
    locale,
    isEn,
    formatSize: (bytes: number) => formatSize(bytes, locale.value),
    formatSizeParts: (bytes: number) => formatSizeParts(bytes, locale.value),
    formatCount: (n: number) => formatCount(n, locale.value),
    formatPercent: (ratio: number) => formatPercent(ratio, locale.value),
    formatRelativeDays: (days: number) => formatRelativeDays(days, locale.value),
    formatDate: (iso: string) => formatDate(iso, locale.value),
  }
}

/* ------------------------------------------------------------------ */
/* §12.6 格式化规则。对应 Android 的 Formatter / DateUtils / NumberFormat */
/* ------------------------------------------------------------------ */

const UNITS = ['B', 'KB', 'MB', 'GB', 'TB']

/** 对应 Formatter.formatFileSize(context, bytes) */
export function formatSize(bytes: number, locale: string): string {
  const { value, unit } = formatSizeParts(bytes, locale)
  return `${value} ${unit}`
}

/**
 * §4.2：容量数字统一「数值 + 单位」分开排版，数值走 Nunito、单位走正文字体。
 * 因此额外提供拆分版本。
 */
export function formatSizeParts(bytes: number, locale: string): { value: string; unit: string } {
  let n = Math.abs(bytes)
  let i = 0
  while (n >= 1024 && i < UNITS.length - 1) {
    n /= 1024
    i++
  }
  const digits = n >= 100 || i === 0 ? 0 : 1
  const value = new Intl.NumberFormat(locale, {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits,
  }).format(n)
  return { value, unit: UNITS[i]! }
}

/** 对应 NumberFormat.getInstance(locale)，千分位随 locale */
export function formatCount(n: number, locale: string): string {
  return new Intl.NumberFormat(locale).format(n)
}

/** 对应 NumberFormat.getPercentInstance(locale) */
export function formatPercent(ratio: number, locale: string): string {
  return new Intl.NumberFormat(locale, { style: 'percent', maximumFractionDigits: 0 }).format(ratio)
}

/** 对应 DateUtils.getRelativeTimeSpanString()，得到「3天前」/「3 days ago」 */
export function formatRelativeDays(days: number, locale: string): string {
  const rtf = new Intl.RelativeTimeFormat(locale, { numeric: 'auto' })
  if (days < 1) return rtf.format(0, 'day')
  if (days < 30) return rtf.format(-days, 'day')
  if (days < 365) return rtf.format(-Math.round(days / 30), 'month')
  return rtf.format(-Math.round(days / 365), 'year')
}

/** 对应 DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) */
export function formatDate(iso: string, locale: string): string {
  return new Intl.DateTimeFormat(locale, { dateStyle: 'medium' }).format(new Date(iso))
}
