/**
 * 36 张插画的登记表，与 docs/UI_DESIGN.md §8 功能与松鼠情景映射表逐行对应。
 *
 * scene 字段就是「小松在做什么」，占位块会显示它，
 * 这样即使真图没到位，Android 同学也知道这个位置该出现什么画面。
 * prop 用一个已有图标做道具提示。
 *
 * 真图放到 src/assets/illus/{name}.webp 后自动替换。
 */

export interface IllusDef {
  /** §8 表里的「小松在做什么」 */
  scene: string
  sceneEn: string
  /** 占位底色，取自品牌色或分类色，让不同功能一眼可分 */
  tint: string
  /** 道具提示，取 iconRegistry 里的图标名 */
  prop?: string
}

export const illustrations: Record<string, IllusDef> = {
  /* ---------- 功能情景插画 F-01 ~ F-21 ---------- */
  il_func_bigfile: { scene: '抱起比自己还大的巨型松果，腿在抖', sceneEn: 'Hauling a nut bigger than himself', tint: '#FFD9AE', prop: 'ic_nut' },
  il_func_image: { scene: '抱着拍立得，相纸从下方吐出', sceneEn: 'Hugging an instant camera', tint: '#F6A9A0', prop: 'ic_cat_image' },
  il_func_video: { scene: '抱爆米花桶，戴 3D 眼镜看小屏幕', sceneEn: 'Popcorn bucket and 3D glasses', tint: '#7EC2E8', prop: 'ic_cat_video' },
  il_func_audio: { scene: '戴大耳机闭眼摇头哼歌', sceneEn: 'Humming in big headphones', tint: '#B9A7E0', prop: 'ic_cat_audio' },
  il_func_doc: { scene: '戴圆框眼镜，抱着一摞书', sceneEn: 'Round glasses and a stack of books', tint: '#8FC98A', prop: 'ic_cat_doc' },
  il_func_pantry: { scene: '打开一格木抽屉探头往里看', sceneEn: 'Peeking into a wooden drawer', tint: '#EFA26A', prop: 'ic_folder' },
  il_func_search: { scene: '一手放大镜一手展开地图', sceneEn: 'Magnifier in one paw, map in the other', tint: '#7EC2E8', prop: 'ic_search' },
  il_func_delete: { scene: '拿扫帚把落叶扫进树洞口', sceneEn: 'Sweeping leaves into the hollow', tint: '#F6C453', prop: 'ic_hollow' },
  il_func_delete_v2: { scene: '拿扫帚把落叶扫进树洞口', sceneEn: 'Sweeping leaves into the hollow', tint: '#F6C453', prop: 'ic_hollow' },
  il_func_move: { scene: '推着装满松果的小推车', sceneEn: 'Pushing a cart full of nuts', tint: '#FFD9AE', prop: 'ic_move' },
  il_func_copy: { scene: '举起松果，旁边变出第二颗', sceneEn: 'One nut becomes two', tint: '#FFD9AE', prop: 'ic_copy' },
  il_func_apk: { scene: '抱着系蝴蝶结的礼物盒好奇张望', sceneEn: 'Holding a ribboned gift box', tint: '#F6C453', prop: 'ic_cat_apk' },
  il_func_hibernate: { scene: '裹着被子在树叶床上睡觉', sceneEn: 'Asleep under a leaf blanket', tint: '#B9A7E0', prop: 'ic_badge_sleep' },
  il_func_duplicate: { scene: '两手各举一颗一模一样的松果，挠头', sceneEn: 'Two identical nuts, one puzzled squirrel', tint: '#DCF0FA', prop: 'ic_copy' },
  il_func_duplicate_v2: { scene: '两手各举一颗一模一样的松果，挠头', sceneEn: 'Two identical nuts, one puzzled squirrel', tint: '#DCF0FA', prop: 'ic_copy' },
  il_func_apk_opened_v3: { scene: '探头查看已经拆开的蓝色礼物盒', sceneEn: 'Peeking into an opened blue gift box', tint: '#FFD9AE', prop: 'ic_cat_apk' },
  il_func_similar: { scene: '用放大镜对比两颗几乎一样的松果', sceneEn: 'Comparing two near-identical nuts', tint: '#F6A9A0', prop: 'ic_search' },
  il_func_empty: { scene: '摇晃空壳松果，掉出几缕灰尘', sceneEn: 'Shaking a hollow shell', tint: '#D8CBBA', prop: 'ic_nut' },
  il_func_download: { scene: '站在堆成小山的快递纸箱前叉腰', sceneEn: 'Standing before a pile of parcels', tint: '#EFA26A', prop: 'ic_cat_apk' },
  il_func_hollow: { scene: '趴在树洞口往里探头，尾巴翘在外面', sceneEn: 'Peering into the tree hollow', tint: '#B98A63', prop: 'ic_hollow' },
  il_func_suggest: { scene: '戴尖顶魔法帽，举起亮着的小灯泡', sceneEn: 'Wizard hat and a glowing bulb', tint: '#F6C453', prop: 'ic_badge_crown' },
  il_func_suggest_v2: { scene: '戴尖顶魔法帽，举起亮着的小灯泡', sceneEn: 'Wizard hat and a glowing bulb', tint: '#F6C453', prop: 'ic_badge_crown' },
  il_func_trend: { scene: '站在上升的折线图末端举小旗', sceneEn: 'Flag planted atop a rising chart', tint: '#8FC98A', prop: 'ic_sort' },
  il_func_appusage: { scene: '指着一块切开的圆形蛋糕（饼图）', sceneEn: 'Pointing at a sliced pie', tint: '#B98A63', prop: 'ic_cat_app' },
  il_func_archive: { scene: '把松果塞进束口袋并拉紧绳子', sceneEn: 'Cinching a sack full of nuts', tint: '#EFA26A', prop: 'ic_cat_archive' },

  /* ---------- 场景插画 S-01 ~ S-04 ---------- */
  il_scene_scan: { scene: '举着放大镜踮脚四处张望', sceneEn: 'Tiptoeing around with a magnifier', tint: '#DCF0FA', prop: 'ic_search' },
  il_scene_granary: { scene: '站在装满松果的粮仓前清点', sceneEn: 'Counting nuts at the granary', tint: '#FFD9AE', prop: 'ic_nut' },
  il_scene_secret: { scene: '站在挂锁树洞前，食指比在嘴前嘘', sceneEn: 'Shushing before a locked hollow', tint: '#8B5E3C', prop: 'ic_folder_lock' },
  il_scene_permission: { scene: '站在关着的门前礼貌地敲门', sceneEn: 'Politely knocking on a door', tint: '#F0E0CE', prop: 'ic_folder_lock' },

  /* ---------- 空态插画 E-01 ~ E-07 ---------- */
  il_empty_search: { scene: '举着放大镜看一张空白地图，头顶问号', sceneEn: 'A magnifier over a blank map', tint: '#DCF0FA', prop: 'ic_search' },
  il_empty_folder: { scene: '拉开一个空抽屉，里面只有一片落叶', sceneEn: 'An empty drawer with one leaf', tint: '#F6EADA', prop: 'ic_folder' },
  il_empty_all_clean: { scene: '双手叉腰站在整齐的小窝里，闪光', sceneEn: 'Hands on hips in a tidy nest', tint: '#8FC98A', prop: 'ic_badge_safe' },
  il_empty_hollow: { scene: '探头看空空的树洞，耸肩', sceneEn: 'Shrugging at an empty hollow', tint: '#B98A63', prop: 'ic_hollow' },
  il_empty_error: { scene: '摔了个屁股蹲，头顶转圈星星', sceneEn: 'Fallen over, stars spinning', tint: '#F6A9A0', prop: 'ic_refresh' },
  il_empty_nut: { scene: '摊开双手，掌心只有一颗小得可怜的松果', sceneEn: 'One tiny nut in open paws', tint: '#FFD9AE', prop: 'ic_nut' },
  il_empty_box: { scene: '坐在叠好的空纸箱里挠头', sceneEn: 'Sitting in stacked empty boxes', tint: '#EFA26A', prop: 'ic_cat_apk' },

  /* ---------- 大插画与引导 B-01 ~ B-04 ---------- */
  il_scene_celebrate: { scene: '在干净的小窝里躺着打滚，飘落叶与星星', sceneEn: 'Rolling happily in a clean nest', tint: '#FFD9AE', prop: 'ic_badge_safe' },
  il_onboard_1: { scene: '站在树屋小窝门口挥手打招呼', sceneEn: 'Waving at the treehouse door', tint: '#DCF0FA', prop: 'ic_nav_nest_filled' },
  il_onboard_2: { scene: '把不同松果分别放进有标签的抽屉', sceneEn: 'Sorting nuts into labelled drawers', tint: '#FFD9AE', prop: 'ic_nav_pantry_filled' },
  il_onboard_3: { scene: '抱着一堆分类好的松果满足地笑', sceneEn: 'Beaming with an armful of nuts', tint: '#F6A9A0', prop: 'ic_nut' },
}

export type IllusName = keyof typeof illustrations

export const illusNames = Object.keys(illustrations) as IllusName[]
