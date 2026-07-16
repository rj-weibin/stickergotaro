import { useState, useCallback, useRef } from 'react'
import { View as TaroView, Text as TaroText } from '@tarojs/components'
import { LottiePlayer } from './LottiePlayer'
import type { AnimationSegment } from './LottiePlayer'

const View = TaroView as any
const Text = TaroText as any

// ── Lottie JSON imports ──
import mealIdle from '../../assets/lottie/monster_meal_idle.json'
import bathIdle from '../../assets/lottie/monster_bath_idle.json'
import tidyIdle from '../../assets/lottie/monster_tidy_idle.json'
import schoolIdle from '../../assets/lottie/monster_school_idle.json'
import sleepIdle from '../../assets/lottie/monster_sleep_idle.json'
import celebrateBurst from '../../assets/lottie/celebrate_burst.json'

/** Mapping from task-id prefix to its monster idle Lottie */
const MONSTER_MAP: Record<string, any> = {
  '1': mealIdle,       // 吃饭香香
  '2': bathIdle,       // 洗刷刷达人
  '3': tidyIdle,       // 玩具回新家
  '4': schoolIdle,     // 上学不迟到
  '5': sleepIdle,      // 准时梦游记
  '6': mealIdle,       // 每日阅读 → reuse meal
  '7': schoolIdle,     // 运动小健将 → reuse school
  'm1': bathIdle,      // 阅读小达人 → reuse bath
  'm2': schoolIdle,    // 运动小健将 → reuse school
}

/** Emoji fallback per task id */
const FALLBACK_MAP: Record<string, string> = {
  '1': '🍚', '2': '🛁', '3': '🧸', '4': '🎒', '5': '🌙',
  '6': '📚', '7': '🏃', 'm1': '📖', 'm2': '🏀',
}

interface TaskSpriteProps {
  taskId: string
  size?: number
  /** Whether the task is completed (shows sleeping/庆祝 state) */
  completed?: boolean
  /** Trigger celebration animation (increment to replay) */
  celebrateTrigger?: number
  /** Called when celebration completes */
  onCelebrateEnd?: () => void
}

/**
 * Animated Q-monster sprite for a task card.
 *
 * States:
 * - idle: gentle breathing loop (default)
 * - celebrating: burst animation triggered by celebrateTrigger
 * - completed: slightly faded idle (task done for today)
 */
export function TaskSprite({
  taskId,
  size = 48,
  completed = false,
  celebrateTrigger = 0,
  onCelebrateEnd,
}: TaskSpriteProps) {
  const [showBurst, setShowBurst] = useState(false)
  const idleData = MONSTER_MAP[taskId] || mealIdle
  const fallback = FALLBACK_MAP[taskId] || '⭐'
  const burstPlayRef = useRef(0)

  const handleBurstComplete = useCallback(() => {
    setShowBurst(false)
    onCelebrateEnd?.()
  }, [onCelebrateEnd])

  // When celebrateTrigger increments, show burst
  const lastTrigger = useRef(0)
  if (celebrateTrigger > lastTrigger.current) {
    lastTrigger.current = celebrateTrigger
    if (!showBurst) {
      // Use setTimeout to avoid state update during render
      setTimeout(() => {
        setShowBurst(true)
        burstPlayRef.current++
      }, 0)
    }
  }

  return (
    <View
      className="relative flex items-center justify-center"
      style={{
        width: `${size}px`,
        height: `${size}px`,
        opacity: completed ? 0.5 : 1,
        transition: 'opacity 400ms ease',
      }}
    >
      {/* Burst overlay */}
      {showBurst && (
        <View className="absolute inset-0 z-10" style={{ transform: 'scale(2.5)' }}>
          <LottiePlayer
            animationData={celebrateBurst}
            width={size}
            height={size}
            loop={false}
            autoplay={true}
            speed={1.5}
            playTrigger={burstPlayRef.current}
            onComplete={handleBurstComplete}
          />
        </View>
      )}

      {/* Idle monster (hidden during burst) */}
      <View
        style={{
          opacity: showBurst ? 0 : 1,
          transition: 'opacity 150ms ease',
        }}
      >
        <LottiePlayer
          animationData={idleData}
          width={size}
          height={size}
          loop={true}
          autoplay={true}
          speed={0.8}
          fallbackEmoji={fallback}
        />
      </View>
    </View>
  )
}
