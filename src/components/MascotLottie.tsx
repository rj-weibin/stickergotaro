import { useEffect, useRef, useState } from 'react'
import Taro from '@tarojs/taro'
import { View as TaroView, Text as TaroText, Canvas as TaroCanvas } from '@tarojs/components'

// lottie-miniprogram is WeChat-only; in H5/Capacitor it may crash on import
let lottie: any = null
try { lottie = require('lottie-miniprogram') } catch { /* H5 mode — use CSS fallback */ }

const View = TaroView as any
const Text = TaroText as any
const Canvas = TaroCanvas as any

interface MascotLottieProps {
  animationData: any
  size?: number  // px
  loop?: boolean
  fallbackEmoji?: string
  fallbackText?: string
}

/**
 * Inline Lottie mascot animation with emoji fallback for H5.
 */
export function MascotLottie({
  animationData,
  size = 120,
  loop = true,
  fallbackEmoji = '🌱',
  fallbackText
}: MascotLottieProps) {
  const canvasId = useRef(`mascot-canvas-${Math.random().toString(36).slice(2)}`)
  const animationRef = useRef<any>(null)
  const [loadError, setLoadError] = useState(!lottie) // H5 has no lottie → fallback

  useEffect(() => {
    if (loadError || !animationData) return
    // delay one frame for Canvas render
    const t = setTimeout(() => initAnim(), 100)
    return () => {
      clearTimeout(t)
      if (animationRef.current) {
        try { animationRef.current.destroy() } catch {}
        animationRef.current = null
      }
    }
  }, [animationData, loadError])

  const initAnim = () => {
    if (!lottie) { setLoadError(true); return }
    const query = Taro.createSelectorQuery()
    query
      .select(`#${canvasId.current}`)
      .fields({ node: true, size: true })
      .exec((res) => {
        if (!res[0]) { setLoadError(true); return }
        const canvas = res[0].node
        const ctx = canvas.getContext('2d')
        const dpr = Taro.getSystemInfoSync().pixelRatio
        canvas.width = res[0].width * dpr
        canvas.height = res[0].height * dpr
        ctx.scale(dpr, dpr)

        try {
          const anim = lottie.loadAnimation({
            canvas,
            autoplay: true,
            loop,
            rendererSettings: { context: ctx },
            animationData
          }, (a: any) => {
            animationRef.current = a
          })
          if (anim) animationRef.current = anim
        } catch (e) {
          setLoadError(true)
        }
      })
  }

  if (loadError) {
    return (
      <View className="flex flex-col items-center justify-center" style={{ width: `${size}px`, height: `${size}px` }}>
        <Text style={{ fontSize: `${size * 0.6}px`, lineHeight: 1 }}>{fallbackEmoji}</Text>
        {fallbackText && <Text className="text-slate-400 text-xs mt-2">{fallbackText}</Text>}
      </View>
    )
  }

  return (
    <Canvas
      id={canvasId.current}
      type="2d"
      style={{ width: `${size}px`, height: `${size}px` }}
    />
  )
}
