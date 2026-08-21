import type { MessageMap } from './index'

/**
 * English (§12.1 values-en).
 *
 * §12.3 语气规则同样适用：拟物化话术不退化成通用词，第一人称是 Nutty，
 * 句子不超过 12 个词，禁用 junk / trash / boost / optimize / warning / danger，
 * 每屏最多一个感叹号，不用 emoji 代替文字。
 * 术语固定用 §12.2 的对照表。
 */
export const en: MessageMap = {
  /* ---------------- Common ---------------- */
  common_app_name: 'NuttyNest',
  common_mascot: 'Nutty',
  common_confirm: 'OK',
  common_cancel: 'Cancel',
  common_done: 'Done',
  common_select_all: 'Select all',
  row_more_detail: 'Details',
  row_more_rename: 'Rename',
  row_more_measure: 'Measure size',
  snack_into_hollow: 'Tucked into the hollow',
  snack_back_home: 'Back where it was',
  common_deselect_all: 'Clear',
  common_more: 'More',
  common_delete: 'Into the hollow',
  /* 批量栏里四个按钮共用一行，长词条会被截断（§12.4），这里给一组短的 */
  bulk_delete: 'Hollow',
  common_delete_forever: 'Let it go',
  common_move: 'Move',
  common_copy: 'Copy',
  common_share: 'Share',
  common_rename: 'Rename',
  common_detail: 'Details',
  /* 出现在 72dp 的左滑块和行尾小胶囊里，只有一个词的位置；
     「放回原处」的语气留给 snack_back_home 那条提示 */
  common_restore: 'Restore',
  common_install: 'Install',
  common_uninstall: 'Uninstall',
  common_sort: 'Sort',
  common_filter: 'Filter',
  common_search: 'Search',
  common_back: 'Back',
  common_close: 'Close',
  common_retry: 'Try again',
  common_not_now: 'Not now',
  common_go_enable: 'Turn it on',
  common_undo: 'Undo',
  common_all: 'All',
  common_expand: 'Expand',
  common_collapse: 'Collapse',
  common_internal_storage: 'Internal storage',
  common_selected_summary: '%1$s selected · %2$s',
  common_nothing_selected: 'Nothing picked yet',
  common_size_of_count: '%1$s items · %2$s',
  common_loading: 'Nutty is looking…',
  common_items: { one: '%1$s item', other: '%1$s items' },
  common_selected_count: { one: '%1$s selected', other: '%1$s selected' },
  common_files: { one: '%1$s file', other: '%1$s files' },
  common_folders: { one: '%1$s folder', other: '%1$s folders' },
  common_photos: { one: '%1$s photo', other: '%1$s photos' },
  common_apps: { one: '%1$s app', other: '%1$s apps' },
  common_days_left: { one: '%1$s day left', other: '%1$s days left' },

  /* ---------------- Bottom navigation (§12.2) ---------------- */
  nav_nest: 'Nest',
  nav_tidy: 'Tidy',
  nav_pantry: 'Pantry',
  nav_burrow: 'Burrow',

  /* ---------------- P-01 Nest home ---------------- */
  nest_greeting_morning: 'Good morning',
  nest_greeting_afternoon: 'Good afternoon',
  nest_greeting_evening: 'Good evening',
  nest_greeting_night: 'Still up?',
  nest_greeting_sub: 'Nutty had a look around your nest',
  nest_granary_room_left: 'Room left',
  // 环心可用宽度只有 108dp，英文同样用紧凑写法，不写 Stored ... of ...
  nest_granary_stored: '%1$s / %2$s',
  nest_granary_almost_full: 'Your nest is nearly full',
  nest_scan_button: 'Take a look around',
  nest_suggest_title: "Nutty's Picks",
  nest_suggest_more: 'More',
  nest_suggest_apk_title: 'Eight gift boxes are already opened',
  nest_suggest_apk_desc: 'Letting them go frees 1.2 GB',
  nest_suggest_accept: 'Go ahead',
  nest_suggest_review: "I'll look first",
  nest_entry_title: 'What shall we tidy',
  nest_entry_all: 'See all',

  /* ---------------- P-02 Looking around ---------------- */
  scan_title: 'Nutty is walking the nest',
  scan_path: 'Peeking into %1$s',
  scan_stop: 'Hold on',
  scan_stop_confirm_title: 'Stop looking?',
  scan_stop_confirm_desc: "Nutty is halfway through. Stopping means starting over.",
  scan_stop_confirm_ok: 'Stop',
  scan_stop_confirm_cancel: 'Keep going',

  /* ---------------- P-03 Result ---------------- */
  result_can_tidy: 'Nutty can tidy up',
  result_encourage: 'Your nest will feel much airier',
  result_action: 'Into the hollow · %1$s',
  result_empty_title: 'Your nest is already tidy',
  result_empty_desc: 'Nutty has nothing to do',

  /* ---------------- P-04 Granary ---------------- */
  storage_title: 'Granary',
  storage_stored_of: 'Stored %1$s of %2$s',
  storage_estimate: 'Nutty reckons %1$s can go',
  storage_estimate_action: 'Have a look',
  storage_unreachable: "Out of Nutty's reach",
  storage_unreachable_desc:
    'The system and each app keep these tucked away. Nutty cannot open them, and it is best to leave them be.',

  /* ---------------- Categories ---------------- */
  cat_image: 'Photos',
  cat_video: 'Videos',
  cat_audio: 'Audio',
  cat_doc: 'Docs',
  cat_apk: 'Packages',
  cat_archive: 'Nut Sacks',
  cat_app: 'Apps',
  cat_other: 'Other',

  /* ---------------- P-05 Big Nuts ---------------- */
  tidy_bigfile_title: 'Big Nuts',
  tidy_bigfile_summary: '%1$s big nuts, %2$s in all',
  tidy_bigfile_count: { one: '%1$s big nut', other: '%1$s big nuts' },
  tidy_bigfile_biggest: 'The biggest one is %1$s',
  tidy_bigfile_empty_title: 'No oversized nuts',
  tidy_bigfile_empty_desc: 'Everything here is small and neat',

  /* ---------------- P-06 Category list ---------------- */
  pantry_group_today: 'Today',
  pantry_group_week: 'This week',
  pantry_group_month: 'This month',
  pantry_group_earlier: 'Earlier',
  pantry_group_last_year: 'Last year',
  pantry_sub_camera: 'Camera',
  pantry_sub_screenshot: 'Screenshots',
  pantry_sub_download: 'Downloads',
  pantry_sub_wechat: 'WeChat',
  // Shared by P-06 and P-07: an empty category and an empty folder say the same thing
  pantry_empty_title: 'This drawer is empty',
  pantry_empty_desc: 'Try another drawer?',

  /* ---------------- P-07 Browse ---------------- */
  pantry_browse_title: 'Pantry',
  pantry_shortcut_download: 'Downloads',
  pantry_shortcut_album: 'Photos',
  pantry_shortcut_doc: 'Docs',
  pantry_shortcut_wechat: 'WeChat',
  pantry_folder_items: { one: '%1$s item', other: '%1$s items' },
  pantry_locked_folder: 'Nutty cannot open this drawer',
  pantry_new_folder: 'New folder',

  /* ---------------- P-08 Search ---------------- */
  pantry_search_hint: 'Look for something…',
  pantry_search_cancel: 'Cancel',
  pantry_search_recent: 'Looked for lately',
  pantry_search_clear: 'Clear',
  pantry_search_found: { one: 'Found %1$s nut', other: 'Found %1$s nuts' },
  pantry_search_filter_size: 'Size',
  pantry_search_filter_time: 'Time',
  pantry_search_empty_title: 'That nut is nowhere here',
  pantry_search_empty_desc: 'Try another word?',

  /* ---------------- P-09 Move / copy target ---------------- */
  pantry_move_title: 'Where shall these %1$s go',
  pantry_move_space: '%1$s free · %2$s needed',
  pantry_move_space_short: 'Not quite enough room, %1$s short',
  pantry_move_confirm: 'Put them here',
  pantry_move_empty_title: 'No drawers in here yet',
  pantry_move_empty_desc: 'Leaving them on this level works too',
  pantry_conflict_title: 'Something here has the same name',
  pantry_conflict_skip: 'Skip',
  pantry_conflict_replace: 'Replace',
  pantry_conflict_keep_both: 'Keep both',
  pantry_conflict_remember: 'Do this every time',

  /* ---------------- P-10 Gift Boxes ---------------- */
  tidy_apk_title: 'Gift Boxes',
  tidy_apk_summary: '%1$s gift boxes taking %2$s',
  tidy_apk_summary_sub: '%1$s of them are already opened',
  tidy_apk_group_safe: 'Safe to let go',
  tidy_apk_group_review: 'Your call',
  tidy_apk_group_broken: 'Broken',
  /* 状态标签与文件名同处一行，写全「Same version installed」会把文件名挤没（§12.4）*/
  tidy_apk_tag_same: 'Same version',
  tidy_apk_tag_newer: 'Newer installed',
  tidy_apk_tag_not_installed: 'Not installed',
  tidy_apk_tag_broken: 'Will not open',
  tidy_apk_action: 'Let the safe ones go · %1$s',
  tidy_apk_empty_title: 'No gift boxes waiting',
  tidy_apk_empty_desc: 'Every one has been opened',

  /* ---------------- P-11 Hibernating Friends ---------------- */
  tidy_hibernate_title: 'Hibernating Friends',
  tidy_hibernate_summary: '%1$s friends are hibernating',
  tidy_hibernate_summary_sub: 'They take %1$s together',
  tidy_hibernate_group_deep: 'Fast asleep · over 90 days',
  tidy_hibernate_group_light: 'Dozing · 30 to 89 days',
  // 卸载按钮占掉尾部宽度，副标题只剩 156dp，写成后置更短
  tidy_hibernate_slept: '%1$s days asleep',
  tidy_hibernate_perm_title: 'Nutty needs a peek at usage history',
  tidy_hibernate_perm_desc: 'That is how Nutty spots the sleepy ones',

  /* ---------------- P-12 Twin Nuts ---------------- */
  tidy_dup_title: 'Twin Nuts',
  tidy_dup_smart_select: 'Pick for me',
  tidy_dup_summary: 'I found %1$s sets of twins, %2$s to save',
  tidy_dup_group_head: '%1$s the same · %2$s each',
  tidy_dup_keep_one: 'Keep at least one, yes?',
  tidy_dup_badge_keep: 'Keep this one',
  tidy_dup_tab_image: 'Photos',
  tidy_dup_tab_video: 'Videos',
  tidy_dup_tab_file: 'Files',
  tidy_dup_empty_title: 'No twins in here',
  tidy_dup_empty_desc: 'Everything is one of a kind',

  /* ---------------- P-13 Look-alikes ---------------- */
  tidy_similar_title: 'Look-alikes',
  tidy_similar_auto_select: 'Use my picks',
  tidy_similar_level: 'How alike',
  tidy_similar_strict: 'Strict',
  tidy_similar_normal: 'Normal',
  tidy_similar_loose: 'Loose',
  tidy_similar_summary: { one: '%1$s set of look-alikes', other: '%1$s sets of look-alikes' },
  tidy_similar_group_burst: 'Burst of %1$s · %2$s',
  tidy_similar_reason_sharp: 'Sharpest',
  tidy_similar_reason_res: 'Highest resolution',
  tidy_similar_reason_smile: 'Someone is smiling',
  tidy_similar_compare: 'Compare them',
  tidy_similar_empty_title: 'No look-alikes',
  tidy_similar_empty_desc: 'Every shot is one of a kind',

  /* ---------------- P-14 Empty Shells / Drawers ---------------- */
  tidy_empty_title: 'Empty Shells',
  tidy_empty_tab_file: 'Empty Shells',
  tidy_empty_tab_dir: 'Empty Drawers',
  tidy_empty_summary: '%1$s of these are hollow inside',
  tidy_empty_dir_summary: '%1$s drawers hold nothing at all',
  tidy_empty_zero_byte: '0 bytes',
  tidy_empty_nested: '%1$s more empty drawers inside',
  tidy_empty_none_title: 'No empty shells',
  tidy_empty_none_desc: 'Every nut here is full',

  /* ---------------- P-15 Delivery Boxes ---------------- */
  tidy_download_title: 'Delivery Boxes',
  tidy_download_summary: '%1$s boxes by the door taking %2$s',
  tidy_download_group_old: 'Sitting a while · over 30 days',
  tidy_download_group_installed: 'Opened and forgotten',
  tidy_download_group_recent: 'Just arrived',
  tidy_download_from: 'From %1$s',
  tidy_download_kept_days: 'Here for %1$s days',
  tidy_download_empty_title: 'The doorstep is clear',
  tidy_download_empty_desc: 'No parcels piling up',

  /* ---------------- P-16 Tree Hollow ---------------- */
  burrow_hollow_title: 'Tree Hollow',
  burrow_hollow_empty_all: 'Empty it',
  burrow_hollow_summary: '%1$s things in the hollow, %2$s',
  burrow_hollow_auto_clear: 'They drift away after 30 days',
  burrow_hollow_deleted_at: 'Dropped in %1$s',
  burrow_hollow_origin: 'Came from %1$s',
  burrow_hollow_expire_days: { one: '%1$s day left', other: '%1$s days left' },
  burrow_hollow_empty_title: 'The hollow is empty',
  burrow_hollow_empty_desc: 'Whatever you let go lands here first',
  burrow_hollow_purge_title: 'Empty the whole hollow?',
  burrow_hollow_purge_desc: 'These will be gone for good. Still want to?',

  /* ---------------- P-17 Nutty's Picks ---------------- */
  nest_picks_title: "Nutty's Picks",
  nest_picks_summary: 'I picked %1$s things, %2$s to save',
  nest_picks_reason: 'Why I picked this',
  nest_picks_safe: 'Safe to let go',
  nest_picks_review: 'Have a look first',
  nest_picks_do_all: 'Do it all · %1$s',
  nest_picks_ignore: 'Stop suggesting this',
  nest_picks_empty_title: 'No tips right now',
  nest_picks_empty_desc: 'The nest looks tidy, Nutty is off for a nap',
  pick_reason_apk: 'Already installed, the box can go',
  pick_reason_dup: 'One copy of each is plenty',
  pick_reason_download: 'Sat by the door for three months',
  pick_reason_hibernate: 'Long unopened, but your things may be inside',
  pick_reason_bigfile: 'Big, though you might still want them',

  /* ---------------- P-18 Trend ---------------- */
  burrow_trend_title: 'How your nest grew',
  burrow_trend_range_week: 'Last 7 days',
  burrow_trend_range_month: 'Last 30 days',
  burrow_trend_range_quarter: 'Last 90 days',
  burrow_trend_delta_up: '%1$s more than last week',
  burrow_trend_delta_down: '%1$s less than last week',
  burrow_trend_forecast: 'At this pace your nest fills in %1$s days',
  burrow_trend_grower: 'Growing fastest',
  burrow_trend_empty_title: 'Nutty just started keeping track',
  burrow_trend_empty_desc: 'Give it about 3 days and real changes will show up here',

  /* ---------------- P-19 App usage ---------------- */
  tidy_appusage_title: 'Who takes the most',
  tidy_appusage_summary: '%1$s apps take %2$s together',
  tidy_appusage_app: 'The app itself',
  tidy_appusage_data: 'Things it saved',
  tidy_appusage_cache: 'Crumbs',
  tidy_appusage_clear_cache: 'Sweep the crumbs',
  tidy_appusage_open_settings: 'Open in settings',
  tidy_appusage_empty_title: 'Nothing counted yet',
  tidy_appusage_empty_desc: 'Nutty found no apps to measure',

  /* ---------------- P-20 Nut Sacks ---------------- */
  pantry_archive_title: 'Nut Sacks',
  pantry_archive_summary: '%1$s sacks, %2$s in all',
  pantry_archive_extract: 'Open it up',
  pantry_archive_extract_here: 'Open right here',
  pantry_archive_extract_new: 'Open into a new drawer',
  pantry_archive_create: 'Pack a sack',
  pantry_archive_encrypted: 'Locked',
  pantry_archive_password_hint: 'Enter password',
  pantry_archive_entries: { one: '%1$s thing inside', other: '%1$s things inside' },
  pantry_archive_empty_title: 'No nut sacks yet',
  pantry_archive_empty_desc: 'Anything you pack up shows up here',

  /* ---------------- P-21 Secret Hollow ---------------- */
  burrow_secret_title: 'Secret Hollow',
  burrow_secret_hint: 'Enter your 6 digits',
  burrow_secret_wrong: 'Not quite, try again',
  burrow_secret_fingerprint: 'Use fingerprint',
  burrow_secret_move_in: 'Move in',
  burrow_secret_empty_title: 'The secret hollow is empty',
  burrow_secret_empty_desc: 'Only you can see this place',

  /* ---------------- P-22 Permission ---------------- */
  perm_title: 'Nutty would like to see your nest',
  perm_desc: 'To tidy up, Nutty needs to know what is inside',
  perm_promise_1: 'Everything stays on your phone',
  perm_promise_2: 'Only sizes and names, never contents',
  perm_promise_3: 'You can turn this off any time',
  perm_why: 'Why is this needed?',
  perm_why_detail:
    'Nutty reads each file size, type and date to work out what can go. All of it happens on your phone.',
  perm_partial: 'Pick a few folders instead',
  perm_saf_title: 'Choose a folder for Nutty',
  perm_saf_desc: 'Nutty will only look inside the folder you pick',

  /* ---------------- P-23 Onboarding ---------------- */
  onboard_1_title: 'Hello, I am Nutty',
  onboard_1_desc: 'I look after the little nest inside your phone',
  onboard_2_title: 'Photos, videos, files',
  onboard_2_desc: 'I tuck them all into the right drawers',
  onboard_3_title: 'Twins and forgotten things',
  onboard_3_desc: 'I show them to you. Letting go is your call',
  onboard_next: 'Next',
  onboard_start: "Let's begin",
  onboard_skip: 'Skip',

  /* ---------------- P-24 Tidy home (tab root) ---------------- */
  tidy_home_summary: 'There is %1$s to tidy up',
  tidy_home_summary_sub: {
    one: 'Nutty found something in %1$s spot',
    other: 'Nutty found something in %1$s spots',
  },
  tidy_home_sec_main: 'Start here',
  tidy_home_sec_more: 'While you are here',

  /* ---------------- P-25 Pantry home (tab root) ---------------- */
  pantry_home_sec_type: 'By type',
  pantry_home_sec_other: 'Other ways to look',
  pantry_home_browse: 'Drawer by drawer',
  // cat_archive 与 pantry_archive_title 英文都是 Nut Sacks，同屏出现两次会看不出差别
  pantry_home_archive: 'Manage Nut Sacks',

  /* ---------------- P-26 Burrow home (tab root) ---------------- */
  burrow_home_sec_keep: 'Nutty keeps these',
  burrow_home_sec_settings: 'Nest settings',
  burrow_home_sec_about: 'About',
  burrow_home_secret_locked: 'Locked',
  // 行尾要放增量，「How your nest grew」在 56dp 行里会被挤掉，这里用短名
  burrow_home_trend: 'Nest changes',
  burrow_home_trend_delta: '+%1$s this week',
  burrow_home_font: 'Text size',
  burrow_home_font_small: 'Small',
  burrow_home_font_standard: 'Standard',
  burrow_home_font_large: 'Large',
  burrow_home_theme: 'Look',
  burrow_home_theme_system: 'Follow system',
  burrow_home_theme_light: 'Light',
  burrow_home_theme_dark: 'Dark',
  burrow_home_language: 'Language',
  burrow_home_language_zh: '简体中文',
  burrow_home_language_en: 'English',
  burrow_home_language_system: 'Follow system',
  burrow_home_replay_guide: 'Replay the intro',
  burrow_home_permission: 'What Nutty can see',
  burrow_home_about: 'About Nutty',

  /* ---------------- Dialogs / Snackbar ---------------- */
  dialog_delete_title: 'Into the hollow?',
  dialog_delete_desc: '%1$s things rest in the hollow. You have 30 days to fetch them back',
  dialog_delete_forever_title: 'Let it go?',
  dialog_delete_forever_desc: 'These will be gone for good. Still want to?',
  snack_deleted: '%1$s things landed in the hollow',
  snack_restored: '%1$s things are back',
  snack_moved: 'All moved',
  snack_copied: 'All copied',
  snack_cache_cleared: 'Crumbs swept away',

  /* ---------------- Empty states ---------------- */
  empty_error_title: 'Something went sideways',
  empty_error_desc: 'Nutty tripped over its own tail',
  empty_error_action: 'Try again',

  /* ---------------- Accessibility ---------------- */
  a11y_nav_nest: 'Nest, tab 1 of 4',
  a11y_nav_tidy: 'Tidy, tab 2 of 4',
  a11y_nav_pantry: 'Pantry, tab 3 of 4',
  a11y_nav_burrow: 'Burrow, tab 4 of 4',
  a11y_back: 'Go back',
  a11y_back_to_top: 'Back to top',
  a11y_more_actions: 'More actions',
  a11y_checkbox_checked: 'Selected',
  a11y_checkbox_unchecked: 'Not selected',
  a11y_granary: '%1$s used of %2$s',
  a11y_mascot: 'Nutty',
}
