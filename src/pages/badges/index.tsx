import { View as TaroView, Text as TaroText } from '@tarojs/components'
import { useMemo } from 'react'
import { useStore } from '../../store/useStore'
import classNames from 'classnames'
import { BADGE_DEFINITIONS, BadgeDef } from '../../config/badges.config'
import Taro, { useDidShow } from '@tarojs/taro'
import { vibrate } from '../../utils/platform'

const View = TaroView as any
const Text = TaroText as any

// Progress toward each badge (0-1 scale)
function useBadgeProgress(def: BadgeDef, state: ReturnType<typeof useStore.getState>) {
  const { user, tasks, timelinePosts, wishItems, logs } = state

  switch (def.id) {
    case 'badge-streak':
      return Math.min(1, (user.streak || 0) / 7)
    case 'badge-monthly': {
      const best = Math.max(0, ...tasks.filter(t => t.type === 'monthly').map(t =>
        (t.monthlyProgress || 0) / (t.targetDays || 20)
      ))
      return Math.min(1, best)
    }
    case 'badge-dreamer':
      return wishItems.some(w => w.status === 'redeemed') ? 1 : 0
    case 'badge-recorder':
      return Math.min(1, timelinePosts.length / 10)
    case 'badge-homerun':
      return Math.min(1, (user.homeRuns || 0) / 3)
    case 'badge-courage':
      return Math.min(1, logs.filter(l => l.type === 'mood').length / 5)
    case 'badge-wisdom':
      return Math.min(1, timelinePosts.filter(p =>
        p.category === 'growth' || p.tags.some(t => ['阅读', '学习', '读书'].includes(t))
      ).length / 5)
    case 'badge-autonomy':
      return Math.min(1, (user.totalTasksCompleted || 0) / 30)
    case 'badge-justice':
      return Math.min(1, timelinePosts.filter(p =>
        p.category === 'family' || p.tags.some(t => ['分享', '帮助', '关心'].includes(t))
      ).length / 3)
    case 'badge-vitality':
      return (user.homeRuns || 0) >= 1 ? 1 : 0
    default:
      return 0
  }
}

export default function Badges() {
  const store = useStore()
  const { user, checkAndUnlockBadges } = store

  useDidShow(() => {
    checkAndUnlockBadges()
  })

  const unlockedSet = useMemo(() => new Set(user.unlockedBadges || []), [user.unlockedBadges])

  const unlocked = BADGE_DEFINITIONS.filter(b => unlockedSet.has(b.id))
  const locked   = BADGE_DEFINITIONS.filter(b => !unlockedSet.has(b.id))

  return (
    <View className="min-h-screen bg-gradient-to-b from-indigo-50 to-purple-50 font-sans pb-32">
      {/* Header */}
      <View className="px-5 pt-6 pb-4">
        <Text className="text-2xl font-black text-slate-800 block">🏅 勋章殿堂</Text>
        <Text className="text-sm text-slate-500 mt-1 block">
          已获得 <Text className="font-bold text-indigo-600">{unlocked.length}</Text> / {BADGE_DEFINITIONS.length} 枚勋章
        </Text>

        {/* Progress bar */}
        <View className="w-full bg-slate-200 h-2 rounded-full mt-3 overflow-hidden">
          <View
            className="h-full bg-gradient-to-r from-indigo-400 to-purple-500 rounded-full transition-all duration-700"
            style={{ width: `${(unlocked.length / BADGE_DEFINITIONS.length) * 100}%` }}
          />
        </View>
      </View>

      {/* Unlocked section */}
      {unlocked.length > 0 && (
        <View className="px-5 mb-6">
          <Text className="text-xs font-bold text-slate-400 uppercase tracking-widest mb-3 block">✨ 已获得</Text>
          <View className="grid grid-cols-2 gap-3">
            {unlocked.map(badge => (
              <BadgeCard key={badge.id} def={badge} unlocked store={store} />
            ))}
          </View>
        </View>
      )}

      {/* Locked section */}
      {locked.length > 0 && (
        <View className="px-5">
          <Text className="text-xs font-bold text-slate-400 uppercase tracking-widest mb-3 block">🔒 努力中…</Text>
          <View className="grid grid-cols-2 gap-3">
            {locked.map(badge => (
              <BadgeCard key={badge.id} def={badge} unlocked={false} store={store} />
            ))}
          </View>
        </View>
      )}
    </View>
  )
}

function BadgeCard({ def, unlocked, store }: { def: BadgeDef; unlocked: boolean; store: ReturnType<typeof useStore.getState> }) {
  const progress = useBadgeProgress(def, store)
  const pct = Math.round(progress * 100)

  const showDetail = () => {
    vibrate('light')
    Taro.showModal({
      title: `${def.icon} ${def.title}`,
      content: unlocked
        ? `🎉 已获得！\n\n${def.philosophyDesc}`
        : `🎯 获得条件：${def.condition}\n进度：${pct}%\n\n${def.philosophyDesc}`,
      showCancel: false,
      confirmText: '知道啦'
    })
  }

  return (
    <View
      onClick={showDetail}
      className={classNames(
        'rounded-3xl p-4 border card-interactive animate-card-enter',
        unlocked
          ? `bg-gradient-to-br ${def.bgGradient} border-white shadow-md`
          : 'bg-white border-slate-100 shadow-sm'
      )}
    >
      {/* Icon */}
      <View className={classNames(
        'w-14 h-14 rounded-2xl flex items-center justify-center text-3xl mb-3 mx-auto',
        unlocked ? 'bg-white/60 shadow-sm' : 'bg-slate-100'
      )}>
        <Text className={unlocked ? '' : 'opacity-40'}>{def.icon}</Text>
      </View>

      {/* Title */}
      <Text className={classNames(
        'font-bold text-sm block text-center mb-1',
        unlocked ? def.color : 'text-slate-400'
      )}>
        {def.title}
      </Text>

      {/* Unlocked badge or progress */}
      {unlocked ? (
        <View className="flex justify-center">
          <View className="bg-white/70 px-2 py-0.5 rounded-full">
            <Text className="text-xs font-bold text-emerald-600">✓ 已获得</Text>
          </View>
        </View>
      ) : (
        <>
          <View className="w-full bg-slate-200 h-1.5 rounded-full overflow-hidden mb-1">
            <View
              className="h-full bg-gradient-to-r from-indigo-400 to-purple-400 rounded-full transition-all duration-500"
              style={{ width: `${pct}%` }}
            />
          </View>
          <Text className="text-xs text-slate-400 text-center block">{pct}%</Text>
        </>
      )}
    </View>
  )
}
