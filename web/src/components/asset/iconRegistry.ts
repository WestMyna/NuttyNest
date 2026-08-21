/**
 * 40 个图标的登记表，名称与 docs/ASSET_SPEC.md §6.1 / §6.2 / §6.3 完全一致。
 *
 * 重要：这里的内联 SVG 只是 Web 侧的临时替身，用来让原型的导航与顶栏不残缺。
 * Android 端一律使用 res/drawable-xxhdpi 下的 {name}.webp 栅格位图，
 * ASSET_SPEC §4 已明确禁用 Vector Drawable，不要把这些 SVG 搬过去。
 *
 * 真图落在 public/assets/icon/{name}.webp 后，NutIcon 会优先渲染真图。
 *
 * 描边风格对齐 ASSET_SPEC §2.1：圆头圆角、粗描边（24dp 下等效 2.2dp）。
 */

export interface IconDef {
  /** 内联 SVG 的内部标记，viewBox 统一 0 0 24 24 */
  body: string
  /** 固定色图标（分类色、徽标）在此声明，未声明则用 currentColor */
  color?: string
  /** 选中态填充图标，深色模式下不做额外处理（§10.1） */
  filled?: boolean
}

const S = 'stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" fill="none"'
const SF = 'stroke-width="2" stroke-linecap="round" stroke-linejoin="round"'

export const icons: Record<string, IconDef> = {
  /* ---------- §6.1 底部导航，未选中 outline / 选中 filled 严格同形 ---------- */
  // N-01 树洞造型的小屋，屋顶两侧有松鼠耳朵轮廓
  ic_nav_nest: {
    body: `<path d="M3.4 11.2 12 4.2l8.6 7" ${S}/>
      <path d="M5.4 10.2V19a1.4 1.4 0 0 0 1.4 1.4h10.4A1.4 1.4 0 0 0 18.6 19v-8.8" ${S}/>
      <path d="M12 20.4v-4.1a2.1 2.1 0 1 1 4.2 0v4.1" ${S}/>
      <path d="M6.2 7.4c-.9-1.5-.6-2.9.5-3.2 1-.3 2 .5 2.3 1.9" ${S}/>
      <path d="M17.8 7.4c.9-1.5.6-2.9-.5-3.2-1-.3-2 .5-2.3 1.9" ${S}/>`,
  },
  ic_nav_nest_filled: {
    filled: true,
    body: `<path d="M6.2 7.4c-.9-1.5-.6-2.9.5-3.2 1-.3 2 .5 2.3 1.9" fill="#FFD9AE" stroke="#5B3B26" ${SF}/>
      <path d="M17.8 7.4c.9-1.5.6-2.9-.5-3.2-1-.3-2 .5-2.3 1.9" fill="#FFD9AE" stroke="#5B3B26" ${SF}/>
      <path d="M5.4 10.6 12 4.2l6.6 6.4V19a1.4 1.4 0 0 1-1.4 1.4H6.8A1.4 1.4 0 0 1 5.4 19Z" fill="#FFF1DD" stroke="#5B3B26" ${SF}/>
      <path d="M3.4 11.2 12 4.2l8.6 7" stroke="#5B3B26" ${SF} fill="none"/>
      <path d="M12 20.4v-4.1a2.1 2.1 0 1 1 4.2 0v4.1Z" fill="#F0913F" stroke="#5B3B26" ${SF}/>`,
  },
  // N-02 一把小扫帚 + 一片落叶
  ic_nav_tidy: {
    body: `<path d="M14.6 3.6 9.2 9" ${S}/>
      <path d="m11.6 6.6-6 6a3 3 0 0 0-.7 3l.5 1.7 6.7-6.7Z" ${S}/>
      <path d="m5.4 17.3 5.6-2.4" ${S}/>
      <path d="M15.4 15.6c2 0 3.6 1.6 3.6 3.6-2 0-3.6-1.6-3.6-3.6Z" ${S}/>
      <path d="M19 19.2c-1.6 1-3.4 1.2-5.2.6" ${S}/>`,
  },
  ic_nav_tidy_filled: {
    filled: true,
    body: `<path d="M14.6 3.6 9.2 9" stroke="#8B5E3C" ${SF}/>
      <path d="m11.6 6.6-6 6a3 3 0 0 0-.7 3l.5 1.7 6.7-6.7Z" fill="#F6C453" stroke="#5B3B26" ${SF}/>
      <path d="m5.4 17.3 5.6-2.4" stroke="#5B3B26" ${SF} fill="none"/>
      <path d="M15.4 15.6c2 0 3.6 1.6 3.6 3.6-2 0-3.6-1.6-3.6-3.6Z" fill="#F0913F" stroke="#5B3B26" ${SF}/>
      <path d="M19 19.2c-1.6 1-3.4 1.2-5.2.6" stroke="#5B3B26" ${SF} fill="none"/>`,
  },
  // N-03 三格储物柜，中间一格微微拉开
  ic_nav_pantry: {
    body: `<rect x="3.6" y="3.6" width="16.8" height="16.8" rx="3" ${S}/>
      <path d="M3.6 9h16.8M3.6 15h16.8" ${S}/>
      <path d="M10 6.3h4M10 17.7h4" ${S}/>
      <path d="M9.4 12h5.2" ${S}/>`,
  },
  ic_nav_pantry_filled: {
    filled: true,
    body: `<rect x="3.6" y="3.6" width="16.8" height="16.8" rx="3" fill="#FFF1DD" stroke="#5B3B26" ${SF}/>
      <path d="M3.6 9.2h16.8v5.6H3.6Z" fill="#F0913F" stroke="none"/>
      <path d="M3.6 9h16.8M3.6 15h16.8" stroke="#5B3B26" ${SF} fill="none"/>
      <path d="M10 6.3h4M10 17.7h4" stroke="#5B3B26" ${SF} fill="none"/>
      <path d="M9.4 12h5.2" stroke="#5B3B26" ${SF} fill="none"/>`,
  },
  // N-04 松鼠头部正面剪影（带簇毛耳）
  ic_nav_burrow: {
    body: `<path d="M7.6 7.4C6.4 5.6 6.7 3.7 8 3.3c1.2-.4 2.4.7 2.8 2.3" ${S}/>
      <path d="M16.4 7.4c1.2-1.8.9-3.7-.4-4.1-1.2-.4-2.4.7-2.8 2.3" ${S}/>
      <path d="M12 20.4c-3.9 0-6.6-2.7-6.6-6.6S8.1 5.6 12 5.6s6.6 2.3 6.6 8.2-2.7 6.6-6.6 6.6Z" ${S}/>
      <path d="M9.8 12.4h.01M14.2 12.4h.01" ${S}/>
      <path d="M12 15.4c-.7 0-1.2.4-1.2.9s.5.9 1.2.9 1.2-.4 1.2-.9-.5-.9-1.2-.9Z" ${S}/>`,
  },
  ic_nav_burrow_filled: {
    filled: true,
    body: `<path d="M7.6 7.4C6.4 5.6 6.7 3.7 8 3.3c1.2-.4 2.4.7 2.8 2.3" fill="#FFF1DD" stroke="#5B3B26" ${SF}/>
      <path d="M16.4 7.4c1.2-1.8.9-3.7-.4-4.1-1.2-.4-2.4.7-2.8 2.3" fill="#FFF1DD" stroke="#5B3B26" ${SF}/>
      <path d="M12 20.4c-3.9 0-6.6-2.7-6.6-6.6S8.1 5.6 12 5.6s6.6 2.3 6.6 8.2-2.7 6.6-6.6 6.6Z" fill="#F0913F" stroke="#5B3B26" ${SF}/>
      <circle cx="9.8" cy="12.4" r="1.05" fill="#5B3B26"/>
      <circle cx="14.2" cy="12.4" r="1.05" fill="#5B3B26"/>
      <path d="M12 15.2c-.8 0-1.4.5-1.4 1.1s.6 1.1 1.4 1.1 1.4-.5 1.4-1.1-.6-1.1-1.4-1.1Z" fill="#5B3B26"/>`,
  },

  /* ---------- §6.2 通用 UI 图标 U-01 ~ U-20 ---------- */
  ic_back: { body: `<path d="M15 4.5 7.5 12l7.5 7.5" ${S}/>` },
  ic_close: { body: `<path d="M6 6l12 12M18 6 6 18" ${S}/>` },
  // U-03 放大镜，木柄感：柄比常规粗且带一点弧
  ic_search: {
    body: `<circle cx="10.6" cy="10.6" r="6" ${S}/>
      <path d="m15.2 15.4 4.2 4.2" stroke="currentColor" stroke-width="3" stroke-linecap="round" fill="none"/>`,
  },
  ic_sort: { body: `<path d="M7 4.6v14M7 4.6 4.2 7.6M7 4.6l2.8 3M17 19.4v-14M17 19.4l2.8-3M17 19.4l-2.8-3" ${S}/>` },
  ic_filter: { body: `<path d="M3.8 5.4h16.4l-6.4 7.3v6l-3.6 1.9v-7.9Z" ${S}/>` },
  // U-06 三个点直径必须够大，ASSET_SPEC §4.2 特别提示这个最容易糊
  ic_more_vert: {
    body: `<circle cx="12" cy="5.2" r="1.9" fill="currentColor"/>
      <circle cx="12" cy="12" r="1.9" fill="currentColor"/>
      <circle cx="12" cy="18.8" r="1.9" fill="currentColor"/>`,
  },
  ic_grid: {
    body: `<rect x="3.8" y="3.8" width="7" height="7" rx="2" ${S}/>
      <rect x="13.2" y="3.8" width="7" height="7" rx="2" ${S}/>
      <rect x="3.8" y="13.2" width="7" height="7" rx="2" ${S}/>
      <rect x="13.2" y="13.2" width="7" height="7" rx="2" ${S}/>`,
  },
  ic_list: {
    body: `<path d="M8.6 6h11.6M8.6 12h11.6M8.6 18h11.6" ${S}/>
      <circle cx="4.4" cy="6" r="1.5" fill="currentColor"/>
      <circle cx="4.4" cy="12" r="1.5" fill="currentColor"/>
      <circle cx="4.4" cy="18" r="1.5" fill="currentColor"/>`,
  },
  ic_check: { body: `<path d="m4.8 12.6 4.8 4.8 9.6-10.8" stroke="currentColor" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round" fill="none"/>` },
  ic_chevron_right: { body: `<path d="m9 4.8 7.2 7.2L9 19.2" ${S}/>` },
  ic_expand: { body: `<path d="m4.8 9 7.2 7.2L19.2 9" ${S}/>` },
  // U-12 木质抽屉感，非标准文件夹
  ic_folder: {
    body: `<path d="M3.6 7.4a2 2 0 0 1 2-2h3.3l2 2.4h7.5a2 2 0 0 1 2 2v8.8a2 2 0 0 1-2 2H5.6a2 2 0 0 1-2-2Z" ${S}/>
      <path d="M9.6 14.6h4.8" ${S}/>`,
  },
  ic_folder_add: {
    body: `<path d="M3.6 7.4a2 2 0 0 1 2-2h3.3l2 2.4h7.5a2 2 0 0 1 2 2v8.8a2 2 0 0 1-2 2H5.6a2 2 0 0 1-2-2Z" ${S}/>
      <path d="M12 10.8v5.6M9.2 13.6h5.6" ${S}/>`,
  },
  ic_folder_lock: {
    body: `<path d="M3.6 7.4a2 2 0 0 1 2-2h3.3l2 2.4h7.5a2 2 0 0 1 2 2v8.8a2 2 0 0 1-2 2H5.6a2 2 0 0 1-2-2Z" ${S}/>
      <rect x="9.4" y="13.4" width="5.2" height="4.2" rx="1.2" ${S}/>
      <path d="M10.6 13.4v-1.2a1.4 1.4 0 0 1 2.8 0v1.2" ${S}/>`,
  },
  // U-15 树洞口造型，全局不出现垃圾桶
  ic_hollow: {
    body: `<path d="M4.4 19.6c0-6.6 3.4-11.4 7.6-11.4s7.6 4.8 7.6 11.4Z" ${S}/>
      <ellipse cx="12" cy="16.4" rx="3.2" ry="3.2" ${S}/>
      <path d="M12 8.2V4.4" ${S}/>
      <path d="M12 6.4c1.6-1.6 3.4-1.8 4.4-1.2-.4 1.4-1.8 2.6-4.4 2.6" ${S}/>`,
  },
  // U-16 小推车
  ic_move: {
    body: `<path d="M3.4 4.6h2.4l2.6 9.6h8.8" ${S}/>
      <path d="M6.9 7.4h12.7l-1.6 5.2" ${S}/>
      <circle cx="9.6" cy="18.4" r="1.8" ${S}/>
      <circle cx="16.6" cy="18.4" r="1.8" ${S}/>`,
  },
  // U-17 两颗重叠松果，不用纸张，强化品牌
  ic_copy: {
    body: `<path d="M9.4 3.6c2.2 0 3.6 2.2 3.6 5.2s-1.4 5.2-3.6 5.2-3.6-2.2-3.6-5.2S7.2 3.6 9.4 3.6Z" ${S}/>
      <path d="M6.6 7.4h5.6M6 10.4h6.8" ${S}/>
      <path d="M14.6 9.8c2.2 0 3.6 2.2 3.6 5.2s-1.4 5.2-3.6 5.2S11 18 11 15s1.4-5.2 3.6-5.2Z" ${S}/>
      <path d="M11.8 13.6h5.6M11.2 16.6H18" ${S}/>`,
  },
  ic_share: {
    body: `<circle cx="17.6" cy="5.8" r="2.6" ${S}/>
      <circle cx="6.4" cy="12" r="2.6" ${S}/>
      <circle cx="17.6" cy="18.2" r="2.6" ${S}/>
      <path d="m8.8 10.7 6.4-3.6M8.8 13.3l6.4 3.6" ${S}/>`,
  },
  ic_info: {
    body: `<circle cx="12" cy="12" r="8.4" ${S}/>
      <path d="M12 11v5.2" ${S}/>
      <circle cx="12" cy="7.9" r="1.3" fill="currentColor"/>`,
  },
  ic_refresh: {
    body: `<path d="M19.4 12a7.4 7.4 0 1 1-2.4-5.5" ${S}/>
      <path d="M19.6 4.4v4.4h-4.4" ${S}/>`,
  },
  // U-21 字体大小：一大一小两个 A，读作「文字尺寸」
  ic_font_size: {
    body: `<path d="M3.4 19 7.6 6.2 11.8 19" ${S}/>
      <path d="M4.9 14.8h5.4" ${S}/>
      <path d="M14.4 19 17 11.4 19.6 19" ${S}/>
      <path d="M15.3 16.7h3.4" ${S}/>`,
  },
  // U-22 外观：半明半暗的圆，表示浅色/深色主题
  ic_appearance: {
    body: `<circle cx="12" cy="12" r="8.4" ${S}/>
      <path d="M12 3.6a8.4 8.4 0 0 0 0 16.8Z" fill="currentColor" stroke="none"/>`,
  },
  // U-23 语言：地球经纬
  ic_language: {
    body: `<circle cx="12" cy="12" r="8.4" ${S}/>
      <path d="M3.6 12h16.8" ${S}/>
      <path d="M12 3.6c2.4 2.3 3.8 5.3 3.8 8.4s-1.4 6.1-3.8 8.4c-2.4-2.3-3.8-5.3-3.8-8.4s1.4-6.1 3.8-8.4Z" ${S}/>`,
  },
  // U-24 权限：盾牌 + 勾，用于权限说明
  ic_shield: {
    body: `<path d="M12 3.4 5 6v5.4c0 4 2.9 7.2 7 9.2 4.1-2 7-5.2 7-9.2V6Z" ${S}/>
      <path d="m9 12 2.2 2.2L15 10" ${S}/>`,
  },

  /* ---------- §6.3 分类与徽标图标 C-01 ~ C-12，各带固定色 ---------- */
  ic_cat_image: {
    color: '#F6A9A0',
    body: `<rect x="3.4" y="4.8" width="17.2" height="14.4" rx="3.2" stroke="currentColor" stroke-width="2.2" fill="none"/>
      <circle cx="8.6" cy="9.8" r="1.8" fill="currentColor"/>
      <path d="M4.4 17.4 9.6 12l4 4 2.8-2.6 3.4 3.4" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" fill="none"/>`,
  },
  ic_cat_video: {
    color: '#7EC2E8',
    body: `<rect x="3.4" y="4.8" width="17.2" height="14.4" rx="3.6" stroke="currentColor" stroke-width="2.2" fill="none"/>
      <path d="M10.2 9.4 15 12l-4.8 2.6Z" fill="currentColor" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/>`,
  },
  ic_cat_audio: {
    color: '#B9A7E0',
    body: `<path d="M9.4 16.6V6.2l8-1.6v10.2" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" fill="none"/>
      <ellipse cx="7.2" cy="17" rx="2.8" ry="2.4" fill="currentColor"/>
      <ellipse cx="15.2" cy="15.2" rx="2.6" ry="2.2" fill="currentColor"/>`,
  },
  ic_cat_doc: {
    color: '#8FC98A',
    body: `<path d="M5.8 4.6a1.8 1.8 0 0 1 1.8-1.8h5.8l4.8 4.8v11.8a1.8 1.8 0 0 1-1.8 1.8H7.6a1.8 1.8 0 0 1-1.8-1.8Z" stroke="currentColor" stroke-width="2.2" stroke-linejoin="round" fill="none"/>
      <path d="M13 2.8v5h5" stroke="currentColor" stroke-width="2.2" stroke-linejoin="round" fill="none"/>
      <path d="M9 13h6M9 16.4h4" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" fill="none"/>`,
  },
  ic_cat_apk: {
    color: '#F6C453',
    body: `<rect x="3.6" y="8.6" width="16.8" height="11.4" rx="2.4" stroke="currentColor" stroke-width="2.2" fill="none"/>
      <path d="M3.6 13.4h16.8M12 8.6V20" stroke="currentColor" stroke-width="2.2" fill="none"/>
      <path d="M12 8.6C10.4 6 8.8 4.4 7.4 5.2S7.8 8.6 12 8.6Zm0 0c1.6-2.6 3.2-4.2 4.6-3.4S16.2 8.6 12 8.6Z" stroke="currentColor" stroke-width="2.2" stroke-linejoin="round" fill="none"/>`,
  },
  ic_cat_archive: {
    color: '#EFA26A',
    body: `<path d="M7 8.4h10l2 6.4a5.6 5.6 0 0 1-5.4 6.2h-3.2A5.6 5.6 0 0 1 5 14.8Z" stroke="currentColor" stroke-width="2.2" stroke-linejoin="round" fill="none"/>
      <path d="M5.8 8.4c2-1.6 10.4-1.6 12.4 0" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" fill="none"/>
      <path d="M9 5.6c1.6 1.4 4.4 1.4 6 0" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" fill="none"/>`,
  },
  ic_cat_app: {
    color: '#B98A63',
    body: `<rect x="4" y="4" width="16" height="16" rx="4.6" stroke="currentColor" stroke-width="2.2" fill="none"/>
      <circle cx="9.4" cy="10" r="1.5" fill="currentColor"/>
      <circle cx="14.6" cy="10" r="1.5" fill="currentColor"/>
      <path d="M9.6 14.6c1.4 1.2 3.4 1.2 4.8 0" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" fill="none"/>`,
  },
  ic_cat_other: {
    color: '#D8CBBA',
    body: `<circle cx="12" cy="12" r="8.4" stroke="currentColor" stroke-width="2.2" fill="none"/>
      <path d="M9.6 9.6a2.5 2.5 0 1 1 3.4 2.3c-.7.3-1 .9-1 1.7" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" fill="none"/>
      <circle cx="12" cy="16.6" r="1.3" fill="currentColor"/>`,
  },
  ic_badge_crown: {
    color: '#F6C453',
    body: `<path d="M3.6 17.4 5 6.6l4.4 4L12 4.4l2.6 6.2 4.4-4 1.4 10.8Z" fill="currentColor" stroke="#5B3B26" stroke-width="1.6" stroke-linejoin="round"/>
      <path d="M3.6 17.4h16.8" stroke="#5B3B26" stroke-width="1.8" stroke-linecap="round"/>`,
  },
  ic_badge_sleep: {
    color: '#B9A7E0',
    body: `<path d="M4.4 19.6c0-4.6 3.4-8.2 7.6-8.2s7.6 3.6 7.6 8.2Z" fill="currentColor" stroke="#5B3B26" stroke-width="1.6" stroke-linejoin="round"/>
      <path d="M12 11.4c1.4-3.4 4-5.4 6.2-4.8" stroke="#5B3B26" stroke-width="1.8" stroke-linecap="round" fill="none"/>
      <circle cx="18.8" cy="6.2" r="1.6" fill="currentColor" stroke="#5B3B26" stroke-width="1.4"/>`,
  },
  ic_badge_safe: {
    color: '#8FC98A',
    body: `<circle cx="12" cy="12" r="9" fill="currentColor"/>
      <path d="m7.6 12.4 3 3 5.8-6.6" stroke="#fff" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" fill="none"/>`,
  },
  // C-12 松果，通用品牌符号，用于按钮前缀与进度条末端
  ic_nut: {
    color: '#8B5E3C',
    body: `<path d="M12 2.8c3.4 0 5.6 3.8 5.6 9.2S15.4 21.2 12 21.2 6.4 17.4 6.4 12 8.6 2.8 12 2.8Z" fill="#D9A05B" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/>
      <path d="M7 8.6h10M6.5 12h11M7 15.4h10M12 3v18" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" fill="none"/>`,
  },
}

export type IconName = keyof typeof icons

export const iconNames = Object.keys(icons) as IconName[]
