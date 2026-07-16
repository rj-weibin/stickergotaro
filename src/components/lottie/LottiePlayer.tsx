import { useEffect, useRef, useCallback, useState } from 'react'
import { View as TaroView, Text as TaroText } from '@tarojs/components'

const View = TaroView as any
const Text = TaroText as any

export type AnimationSegment = [number, number]

export interface LottiePlayerProps {
  /** Lottie animation data JSON */
  animationData: any
  /** Width in px */
  width?: number
  /** Height in px */
  height?: number
  /** Loop the animation */
  loop?: boolean
  /** Auto-play on mount */
  autoplay?: boolean
  /** Play a specific segment [startFrame, endFrame] */
  segment?: AnimationSegment
  /** Speed multiplier (1 = normal) */
  speed?: number
  /** CSS class for container */
  className?: string
  /** Fallback emoji if Lottie fails to load */
  fallbackEmoji?: string
  /** Callback when animation completes (non-looping only) */
  onComplete?: () => void
  /** Play the animation (triggers re-play when changed) */
  playTrigger?: number
}

/**
 * Universal Lottie player for H5/Android using lottie-web.
 * Renders into a plain div — no Canvas required on web.
 */
export function LottiePlayer({
  animationData,
  width = 100,
  height = 100,
  loop = true,
  autoplay = true,
  segment,
  speed = 1,
  className = '',
  fallbackEmoji = '🌟',
  onComplete,
  playTrigger,
}: LottiePlayerProps) {
  const containerRef = useRef<HTMLDivElement>(null)
  const animRef = useRef<any>(null)
  const [error, setError] = useState(false)
  const [ready, setReady] = useState(false)
  const lottieRef = useRef<any>(null)

  // Lazy-load lottie-web to avoid blocking
  useEffect(() => {
    let cancelled = false
    import('lottie-web').then(mod => {
      if (!cancelled) {
        lottieRef.current = mod.default || mod
        setReady(true)
      }
    }).catch(() => {
      if (!cancelled) setError(true)
    })
    return () => { cancelled = true }
  }, [])

  // Create animation when ready
  useEffect(() => {
    if (!ready || !containerRef.current || !animationData || !lottieRef.current) return

    const lottie = lottieRef.current

    try {
      const anim = lottie.loadAnimation({
        container: containerRef.current,
        renderer: 'svg',
        loop,
        autoplay,
        animationData,
        rendererSettings: {
          preserveAspectRatio: 'xMidYMid meet',
          progressiveLoad: true,
        },
      })

      if (segment) {
        anim.playSegments(segment, true)
      }

      anim.setSpeed(speed)

      if (onComplete) {
        anim.addEventListener('complete', () => {
          onComplete()
        })
      }

      animRef.current = anim
    } catch (e) {
      console.warn('LottiePlayer: load failed', e)
      setError(true)
    }

    return () => {
      if (animRef.current) {
        try { animRef.current.destroy() } catch {}
        animRef.current = null
      }
    }
  }, [ready, animationData, loop, autoplay, segment, speed, onComplete])

  // Re-play on trigger change
  useEffect(() => {
    if (playTrigger !== undefined && playTrigger > 0 && animRef.current) {
      if (segment) {
        animRef.current.playSegments(segment, true)
      } else {
        animRef.current.goToAndPlay(0)
      }
    }
  }, [playTrigger, segment])

  if (error) {
    return (
      <View
        className={`flex items-center justify-center ${className}`}
        style={{ width: `${width}px`, height: `${height}px` }}
      >
        <Text style={{ fontSize: `${width * 0.5}px`, lineHeight: 1 }}>{fallbackEmoji}</Text>
      </View>
    )
  }

  if (!ready) {
    return (
      <View
        className={`flex items-center justify-center ${className}`}
        style={{ width: `${width}px`, height: `${height}px` }}
      >
        <View className="w-full h-full rounded-full bg-slate-100 animate-pulse" />
      </View>
    )
  }

  return (
    <View
      ref={containerRef}
      className={className}
      style={{ width: `${width}px`, height: `${height}px`, overflow: 'hidden' }}
    />
  )
}
