// 平台抽象层：H5 与小程序通用 API。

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
    return
  }
  // weapp 与默认
  try { Taro.vibrateShort({ type: type === 'light' ? 'light' : 'medium' }) } catch {}
}
