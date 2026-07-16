// 分 Tab 主题色：让每个页面拥有专属强调色，同时保持同一套设计结构。
// 注意：类名以字面量写在此文件，确保 weapp-tailwindcss 能扫描并生成对应样式。

export interface TabTheme {
  /** 页面根背景 */
  bg: string
  /** 主操作/胶囊 Tab 的渐变 */
  accentGradient: string
  /** 实色按钮背景 */
  accentSolid: string
  /** 浅底强调（背景+文字） */
  accentSoft: string
  /** 浅底边框 */
  accentBorder: string
}

export const TAB_THEME: Record<string, TabTheme> = {
  // 今日：品牌锚点，靛蓝紫
  home: {
    bg: 'bg-bg-blue',
    accentGradient: 'from-indigo-500 to-purple-500',
    accentSolid: 'bg-indigo-500',
    accentSoft: 'bg-indigo-50 text-indigo-600',
    accentBorder: 'border-indigo-100',
  },
  // 梦想屋：琥珀金（商店/宝藏感）
  shop: {
    bg: 'bg-gradient-to-b from-amber-50 to-orange-50',
    accentGradient: 'from-amber-400 to-orange-500',
    accentSolid: 'bg-amber-500',
    accentSoft: 'bg-amber-50 text-amber-600',
    accentBorder: 'border-amber-100',
  },
  // 记录：品红（区别于首页靛蓝）
  records: {
    bg: 'bg-gradient-to-b from-fuchsia-50 to-pink-50',
    accentGradient: 'from-fuchsia-500 to-pink-500',
    accentSolid: 'bg-fuchsia-500',
    accentSoft: 'bg-fuchsia-50 text-fuchsia-600',
    accentBorder: 'border-fuchsia-100',
  },
  // 勋章：翠绿青（沉静哲思）
  badges: {
    bg: 'bg-gradient-to-b from-emerald-50 to-teal-50',
    accentGradient: 'from-emerald-400 to-teal-500',
    accentSolid: 'bg-emerald-500',
    accentSoft: 'bg-emerald-50 text-emerald-600',
    accentBorder: 'border-emerald-100',
  },
  // 家长：青蓝（管理/信任感）
  profile: {
    bg: 'bg-bg-blue',
    accentGradient: 'from-cyan-500 to-sky-500',
    accentSolid: 'bg-cyan-500',
    accentSoft: 'bg-cyan-50 text-cyan-600',
    accentBorder: 'border-cyan-100',
  },
  // 美好时光：粉玫瑰（延续既有粉色）
  moments: {
    bg: 'bg-bg-pink',
    accentGradient: 'from-pink-500 to-rose-500',
    accentSolid: 'bg-pink-500',
    accentSoft: 'bg-pink-50 text-pink-600',
    accentBorder: 'border-pink-100',
  },
}
