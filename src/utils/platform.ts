// 平台抽象层：H5（Capacitor Android）与小程序通用 API。
// 后续如需接入 Capacitor 原生能力（Haptics / Preferences），在此集中切换即可。

import Taro from '@tarojs/taro'

export const isH5 = process.env.TARO_ENV === 'h5'
export const isWeapp = process.env.TARO_ENV === 'weapp'

/** 轻量震动反馈 */
export function vibrate(type: 'light' | 'medium' | 'heavy' = 'light') {
  if (isH5) {
    if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
      const ms = type === 'heavy' ? 30 : type === 'medium' ? 20 : 10
      try { navigator.vibrate(ms) } catch {}
    }
    // 后续可改为 @capacitor/haptics:
    // import { Haptics, ImpactStyle } from '@capacitor/haptics'
    // Haptics.impact({ style: ImpactStyle.Light/Medium/Heavy })
    return
  }
  // weapp 与默认
  try { Taro.vibrateShort({ type: type === 'light' ? 'light' : 'medium' }) } catch {}
}
