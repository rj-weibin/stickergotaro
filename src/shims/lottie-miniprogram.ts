// H5/Android shim for lottie-miniprogram (微信小程序专属)
// 在非小程序环境下提供 no-op 实现，避免打包失败。
// RewardAnimation 在 useFallback=true 时使用纯 CSS 动画，故该 shim 不会被实际调用。

const lottie = {
  loadAnimation(_options: any, callback?: (anim: any) => void) {
    const fake = {
      destroy() {},
      addEventListener(_evt: string, _cb: () => void) {},
      play() {},
      stop() {},
      pause() {}
    }
    callback?.(fake)
    return fake
  }
}

export default lottie
