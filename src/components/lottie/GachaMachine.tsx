import { useState, useCallback, useRef } from 'react'
import { View as TaroView, Text as TaroText, Button as TaroButton } from '@tarojs/components'
import { LottiePlayer } from './LottiePlayer'

const View = TaroView as any
const Text = TaroText as any
const Button = TaroButton as any

import gachaIdle from '../../assets/lottie/gacha_machine_idle.json'
import gachaDrop from '../../assets/lottie/gacha_drop.json'

export interface GachaReward {
  amount: number
  label: string
  rarity: 'common' | 'silver' | 'gold' | 'rainbow'
}

/** Weighted random reward */
export function rollGacha(): GachaReward {
  const r = Math.random()
  if (r < 0.05) return { amount: 5, label: '🌈 彩虹蛋！超级幸运！', rarity: 'rainbow' }
  if (r < 0.15) return { amount: 3, label: '🥚 金色蛋！太厉害了！', rarity: 'gold' }
  if (r < 0.40) return { amount: 2, label: '🥈 银色蛋！还不错哦！', rarity: 'silver' }
  return { amount: 1, label: '🥚 普通蛋！积少成多！', rarity: 'common' }
}

const RARITY_COLORS: Record<string, string> = {
  common: 'from-slate-200 to-slate-300 border-slate-300',
  silver: 'from-slate-300 to-blue-300 border-blue-300',
  gold: 'from-yellow-300 to-amber-400 border-amber-400',
  rainbow: 'from-pink-300 via-purple-300 to-blue-300 border-pink-300',
}

interface GachaMachineProps {
  /** Called when gacha completes with the reward */
  onReward: (reward: GachaReward) => void
  /** Whether gacha is available today */
  available: boolean
}

/**
 * A cute gacha (capsule toy) machine that children can tap once per day.
 *
 * States:
 * - idle: gentle glow pulse, egg visible inside dome
 * - dropping: tap triggers egg-drop Lottie (2s)
 * - result: reward card appears after drop animation
 */
export function GachaMachine({ onReward, available }: GachaMachineProps) {
  const [phase, setPhase] = useState<'ready' | 'dropping' | 'result'>('ready')
  const [reward, setReward] = useState<GachaReward | null>(null)
  const dropTrigger = useRef(0)

  const handleTap = useCallback(() => {
    if (!available || phase !== 'ready') return

    const r = rollGacha()
    setReward(r)
    setPhase('dropping')
    dropTrigger.current++
  }, [available, phase])

  const handleDropComplete = useCallback(() => {
    // Brief delay then show result
    setTimeout(() => {
      setPhase('result')
    }, 400)
  }, [])

  const handleClaim = useCallback(() => {
    if (reward) {
      onReward(reward)
      setPhase('ready')
      setReward(null)
    }
  }, [reward, onReward])

  const canTap = available && phase === 'ready'

  return (
    <View className="relative flex flex-col items-center">
      {/* Machine body */}
      <View
        className={`relative ${canTap ? 'active:scale-95 press-spring' : ''}`}
        style={{ width: '120px', height: '140px' }}
        onClick={handleTap}
      >
        {phase === 'dropping' ? (
          <LottiePlayer
            animationData={gachaDrop}
            width={120}
            height={140}
            loop={false}
            autoplay={true}
            speed={1}
            playTrigger={dropTrigger.current}
            onComplete={handleDropComplete}
            fallbackEmoji="🥚"
          />
        ) : (
          <LottiePlayer
            animationData={gachaIdle}
            width={120}
            height={140}
            loop={true}
            autoplay={true}
            speed={1}
            fallbackEmoji="🎰"
          />
        )}

        {/* "Available" indicator */}
        {canTap && (
          <View className="absolute -top-2 -right-2 z-10">
            <View className="bg-red-500 text-white text-xs font-bold px-2 py-0.5 rounded-full shadow-md animate-bounce">
              <Text>!</Text>
            </View>
          </View>
        )}

        {/* Already used indicator */}
        {!available && phase === 'ready' && (
          <View className="absolute inset-0 flex items-center justify-center bg-white/40 rounded-2xl">
            <Text className="text-xs font-bold text-slate-400">明天再来</Text>
          </View>
        )}
      </View>

      {/* Label */}
      <Text className="text-xs font-bold text-slate-500 mt-1">
        {available ? '🎰 每日扭蛋' : '⏰ 明日重置'}
      </Text>

      {/* Result modal */}
      {phase === 'result' && reward && (
        <View
          className="fixed inset-0 z-50 flex items-center justify-center animate-fade-in"
          onClick={handleClaim}
        >
          <View className="absolute inset-0 bg-slate-900/50" />
          <View
            className={`relative bg-gradient-to-b ${RARITY_COLORS[reward.rarity]} rounded-3xl p-6 shadow-2xl animate-scale-in text-center mx-6 max-w-xs w-full border-2`}
            onClick={(e: any) => e.stopPropagation()}
          >
            <Text className="text-5xl block mb-3">
              {reward.rarity === 'rainbow' ? '🌈' :
               reward.rarity === 'gold' ? '🥇' :
               reward.rarity === 'silver' ? '🥈' : '🥚'}
            </Text>
            <Text className="text-xl font-black text-slate-800 block mb-1">
              {reward.label}
            </Text>
            <Text className="text-3xl font-black text-slate-800 block mb-2">
              +{reward.amount} 🧲
            </Text>
            <Text className="text-xs text-slate-500 mb-4">已加入你的磁贴宝箱！</Text>
            <View
              className="bg-white text-slate-700 font-bold rounded-2xl py-3 px-6 press-spring shadow-sm"
              onClick={handleClaim}
            >
              <Text>收下啦！</Text>
            </View>
          </View>
        </View>
      )}
    </View>
  )
}
