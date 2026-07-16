import { View as TaroView, Text as TaroText } from '@tarojs/components'
import { useMemo, useState } from 'react'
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
  const [selectedBadge, setSelectedBadge] = useState<BadgeDef | null>(null)

  useDidShow(() => {
    checkAndUnlockBadges()
  })

  const unlockedSet = useMemo(() => new Set(user.unlockedBadges || []), [user.unlockedBadges])

  const unlocked = BADGE_DEFINITIONS.filter(b => unlockedSet.has(b.id))
  const locked   = BADGE_DEFINITIONS.filter(b => !unlockedSet.has(b.id))

  return (
    <View className="min-h-screen bg-gradient-to-b from-emerald-50 to-teal-50 font-sans pb-32">
      {/* Header */}
      <View className="px-5 pt-6 pb-4">
        <Text className="text-2xl font-black text-slate-800 block">🏅 勋章殿堂</Text>
        <Text className="text-sm text-slate-500 mt-1 block">
          已获得 <Text className="font-bold text-indigo-600">{unlocked.length}</Text> / {BADGE_DEFINITIONS.length} 枚勋章
        </Text>

        {/* Progress bar */}
        <View className="w-full bg-slate-200 h-2 rounded-full mt-3 overflow-hidden">
          <View
            className="h-full bg-gradient-to-r from-emerald-400 to-teal-500 rounded-full transition-all duration-700"
            style={{ width: `${(unlocked.length / BADGE_DEFINITIONS.length) * 100}%` }}
          />
        </View>
      </View>

      {/* Unlocked section */}
      {unlocked.length > 0 && (
        <View className="px-5 mb-6">
          <Text className="text-xs font-bold text-slate-400 uppercase tracking-widest mb-3 block">✨ 已获得</Text>
          <View className="grid grid-cols-3 gap-3">
            {unlocked.map((badge, i) => (
              <BadgeCard key={badge.id} def={badge} unlocked store={store} onSelect={setSelectedBadge} index={i} />
            ))}
          </View>
        </View>
      )}

      {/* Locked section */}
      {locked.length > 0 && (
        <View className="px-5">
          <Text className="text-xs font-bold text-slate-400 uppercase tracking-widest mb-3 block">🔒 努力中…</Text>
          <View className="grid grid-cols-3 gap-3">
            {locked.map((badge, i) => (
              <BadgeCard key={badge.id} def={badge} unlocked={false} store={store} onSelect={setSelectedBadge} index={i} />
            ))}
          </View>
        </View>
      )}

      {/* Badge detail dialog */}
      {selectedBadge && (
        <BadgeDetailDialog
          def={selectedBadge}
          unlocked={unlockedSet.has(selectedBadge.id)}
          progress={useBadgeProgress(selectedBadge, store)}
          onClose={() => setSelectedBadge(null)}
        />
      )}
    </View>
  )
}

function BadgeCard({ def, unlocked, store, onSelect, index = 0 }: { def: BadgeDef; unlocked: boolean; store: ReturnType<typeof useStore.getState>; onSelect: (def: BadgeDef) => void; index?: number }) {
  const progress = useBadgeProgress(def, store)
  const pct = Math.round(progress * 100)

  const showDetail = () => {
    vibrate('light')
    onSelect(def)
  }

  return (
    <View
      onClick={showDetail}
      className={classNames(
        'rounded-2xl p-2 active:scale-95 transition-all flex flex-col items-center animate-card-enter',
        `stagger-${(index % 6) + 1}`,
        unlocked ? 'bg-card backdrop-blur-md shadow-glass border border-white/20' : 'bg-white/60 border border-white/30'
      )}
    >
      {/* Icon circle */}
      <View
        className={classNames(
          'flex items-center justify-center rounded-full mb-1',
          unlocked ? 'shadow-sm' : ''
        )}
        style={{
          width: '56px', height: '56px',
          background: unlocked
            ? 'linear-gradient(135deg, rgba(255,255,255,0.9), rgba(255,255,255,0.5))'
            : '#f1f5f9',
          boxShadow: unlocked ? '0 2px 8px rgba(0,0,0,0.08)' : undefined,
          border: unlocked ? '2px solid rgba(255,255,255,0.9)' : '2px solid #e2e8f0',
        }}
      >
        <Text style={{ fontSize: '26px', lineHeight: 1 }} className={unlocked ? '' : 'opacity-35'}>{def.icon}</Text>
      </View>

      {/* Title */}
      <Text className={classNames(
        'font-bold text-xs block text-center mb-1',
        unlocked ? def.color : 'text-slate-400'
      )}>
        {def.title}
      </Text>

      {/* Unlocked badge or progress */}
      {unlocked ? (
        <Text className="text-[10px] font-bold text-emerald-600">✓ 已获得</Text>
      ) : (
        <>
          <View className="w-full bg-slate-100 rounded-full overflow-hidden mb-0.5" style={{ height: '4px' }}>
            <View
              className="h-full bg-gradient-to-r from-emerald-400 to-teal-400 rounded-full transition-all duration-500"
              style={{ width: `${pct}%` }}
            />
          </View>
          <Text className="text-[10px] text-slate-400 text-center block">{pct}%</Text>
        </>
      )}
    </View>
  )
}

function BadgeDetailDialog({ def, unlocked, progress, onClose }: {
  def: BadgeDef
  unlocked: boolean
  progress: number
  onClose: () => void
}) {
  const pct = Math.round(progress * 100)
  return (
    <View className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 p-6 animate-fade-in" onClick={onClose}>
      <View
        className="bg-white w-full max-w-sm rounded-3xl p-8 shadow-2xl text-center animate-scale-in relative overflow-hidden"
        onClick={(e: any) => e.stopPropagation()}>
        <View
          className="mx-auto mb-4 flex items-center justify-center rounded-full"
          style={{
            width: '96px', height: '96px',
            background: unlocked
              ? 'linear-gradient(135deg, rgba(255,255,255,0.9), rgba(255,255,255,0.5))'
              : '#f1f5f9',
            boxShadow: unlocked ? '0 4px 16px rgba(0,0,0,0.12), inset 0 1px 0 rgba(255,255,255,0.8)' : undefined,
            border: unlocked ? '2px solid rgba(255,255,255,0.9)' : '2px solid #e2e8f0'
          }}>
          <Text style={{ fontSize: '44px', lineHeight: 1 }} className={unlocked ? '' : 'opacity-40'}>{def.icon}</Text>
        </View>
        <Text className="text-xl font-black text-slate-800 block mb-2">{def.title}</Text>
        <Text className={classNames('text-sm block mb-3', def.color)}>{def.philosophyDesc}</Text>
        <Text className="text-xs text-slate-500 block mb-4">{def.condition}</Text>

        {unlocked ? (
          <View className="inline-block px-4 py-1.5 rounded-full bg-emerald-50 border border-emerald-200">
            <Text className="text-sm font-bold text-emerald-600">✓ 已解锁</Text>
          </View>
        ) : (
          <View className="w-full">
            <View className="w-full bg-slate-100 rounded-full overflow-hidden mb-1" style={{ height: '8px' }}>
              <View
                className="h-full bg-gradient-to-r from-emerald-400 to-teal-400 rounded-full transition-all duration-500"
                style={{ width: `${pct}%` }}
              />
            </View>
            <Text className="text-xs text-slate-400">{pct}%</Text>
          </View>
        )}

        <View
          onClick={onClose}
          className="mt-6 w-full bg-slate-100 text-slate-600 font-bold rounded-2xl flex items-center justify-center press-spring"
          style={{ height: '44px' }}>
          <Text>知道啦</Text>
        </View>
      </View>
    </View>
  )
}
