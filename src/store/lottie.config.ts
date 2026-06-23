/**
 * 任务完成动画映射配置
 * 为每个约定场景配置专属的 Lottie 动画
 */

import tapBurstData from '../assets/lottie/tap_burst.json'
import gamingConsoleData from '../assets/lottie/gaming_console.json'

export interface LottieAnimationConfig {
  url?: string; // 远程 URL（可选）
  animationData?: any; // 本地 JSON 数据（可选）
  text: string;
  duration?: number; // 动画持续时间(ms)
  useFallback?: boolean; // 是否使用备用 CSS 动画
}

export const LOTTIE_ANIMATIONS: Record<string, LottieAnimationConfig> = {
  // 默认动画（获得磁贴）— 使用 tap_burst Lottie 星星爆裂
  'default': {
    animationData: tapBurstData,
    text: '太棒了！',
    duration: 1500
  },

  // 全垒打动画（第5个任务完成）
  'homeRun': {
    useFallback: true,
    text: '🎉 全垒打！五项全能达成！',
    duration: 4000
  },

  // 兑换成功动画 — 使用 gaming_console Lottie 游戏机
  'redeem': {
    animationData: gamingConsoleData,
    text: '🎁 兑换成功！梦想成真！',
    duration: 3500
  }
};

/**
 * 获取任务对应的动画配置
 */
export function getTaskAnimation(taskId: string): LottieAnimationConfig {
  return LOTTIE_ANIMATIONS['default'];
}

/**
 * 获取全垒打动画配置
 */
export function getHomeRunAnimation(): LottieAnimationConfig {
  return LOTTIE_ANIMATIONS['homeRun'];
}

/**
 * 获取兑换成功动画配置
 */
export function getRedeemAnimation(): LottieAnimationConfig {
  return LOTTIE_ANIMATIONS['redeem'];
}
