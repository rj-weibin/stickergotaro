import { useState, useEffect, useRef, useCallback } from 'react'
import { View as TaroView, Text as TaroText, Image as TaroImage } from '@tarojs/components'

const View = TaroView as any
const Text = TaroText as any
const Image = TaroImage as any

interface LightboxState {
  src: string
  originRect: { left: number; top: number; width: number; height: number }
  phase: 'opening' | 'open' | 'closing'
}

/**
 * Click-to-expand image lightbox with smooth scale-from-origin transition.
 *
 * Usage in pages:
 *   const { open, LightboxOverlay } = useImageLightbox()
 *   // On image click:
 *   onClick={(e) => open(imgSrc, e.currentTarget)}
 *   // At end of return:
 *   {LightboxOverlay}
 */
export function useImageLightbox() {
  const [lightbox, setLightbox] = useState<LightboxState | null>(null)
  const [animStyle, setAnimStyle] = useState<Record<string, string>>({})
  const timerRef = useRef<ReturnType<typeof setTimeout>>()

  const getTargetRect = useCallback((maxW: number, maxH: number) => {
    const vw = window.innerWidth
    const vh = window.innerHeight
    return {
      left: (vw - maxW) / 2,
      top: (vh - maxH) / 2 - 20,
      width: maxW,
      height: maxH,
    }
  }, [])

  const open = useCallback((src: string, originEl: HTMLElement | any) => {
    const vw = window.innerWidth
    const vh = window.innerHeight
    const maxW = Math.min(vw - 32, 500)
    const maxH = Math.min(vh - 120, 500)

    let rect: { left: number; top: number; width: number; height: number }

    try {
      // Taro H5: originEl might be a taro-view-core custom element or native div
      const el = originEl?.currentTarget || originEl
      if (el && typeof el.getBoundingClientRect === 'function') {
        const domRect = el.getBoundingClientRect()
        rect = { left: domRect.left, top: domRect.top, width: domRect.width, height: domRect.height }
      } else {
        // Fallback: start from center
        const size = Math.min(maxW, maxH, 300)
        rect = { left: (vw - size) / 2, top: (vh - size) / 2, width: size, height: size }
      }
    } catch {
      const size = Math.min(maxW, maxH, 300)
      rect = { left: (vw - size) / 2, top: (vh - size) / 2, width: size, height: size }
    }

    const target = getTargetRect(maxW, maxH)

    // Start at origin
    setAnimStyle({
      position: 'fixed',
      left: `${rect.left}px`,
      top: `${rect.top}px`,
      width: `${rect.width}px`,
      height: `${rect.height}px`,
      zIndex: '101',
      transition: 'none',
      borderRadius: '16px',
      overflow: 'hidden',
    })

    setLightbox({ src, originRect: rect, phase: 'opening' })

    // Animate to target on next frame
    requestAnimationFrame(() => {
      requestAnimationFrame(() => {
        setAnimStyle({
          position: 'fixed',
          left: `${target.left}px`,
          top: `${target.top}px`,
          width: `${target.width}px`,
          height: `${target.height}px`,
          zIndex: '101',
          transition: 'all 320ms cubic-bezier(0.4, 0, 0.2, 1)',
          borderRadius: '24px',
          overflow: 'hidden',
        })
        setLightbox(prev => prev ? { ...prev, phase: 'open' } : null)
      })
    })
  }, [getTargetRect])

  const close = useCallback(() => {
    if (!lightbox || lightbox.phase !== 'open') return

    const origin = lightbox.originRect
    setAnimStyle({
      position: 'fixed',
      left: `${origin.left}px`,
      top: `${origin.top}px`,
      width: `${origin.width}px`,
      height: `${origin.height}px`,
      zIndex: '101',
      transition: 'all 280ms cubic-bezier(0.4, 0, 0.2, 1)',
      borderRadius: '16px',
      overflow: 'hidden',
    })
    setLightbox(prev => prev ? { ...prev, phase: 'closing' } : null)

    timerRef.current = setTimeout(() => {
      setLightbox(null)
    }, 320)
  }, [lightbox])

  // Cleanup timer
  useEffect(() => {
    return () => { if (timerRef.current) clearTimeout(timerRef.current) }
  }, [])

  const LightboxOverlay = lightbox ? (
    <View
      className="fixed inset-0 z-[100]"
      style={{
        backgroundColor: lightbox.phase === 'closing' ? 'rgba(0,0,0,0)' : 'rgba(0,0,0,0.75)',
        backdropFilter: 'blur(8px)',
        WebkitBackdropFilter: 'blur(8px)',
        transition: 'background-color 300ms ease',
        opacity: lightbox.phase === 'closing' ? 0 : 1,
      }}
      onClick={close}
    >
      {/* The animating image clone */}
      <View style={animStyle as any}>
        <Image
          src={lightbox.src}
          mode="aspectFit"
          style={{ width: '100%', height: '100%', display: 'block' }}
        />
      </View>

      {/* Close hint */}
      {lightbox.phase === 'open' && (
        <View className="absolute bottom-12 left-0 right-0 flex justify-center">
          <View className="bg-white/20 backdrop-blur-md px-4 py-2 rounded-full border border-white/30 animate-fade-in">
            <Text className="text-white text-xs font-bold">轻触任意处关闭</Text>
          </View>
        </View>
      )}
    </View>
  ) : null

  return { open, close, lightbox, LightboxOverlay }
}
