import { View as TaroView, Text as TaroText, Textarea as TaroTextarea, Button as TaroButton } from '@tarojs/components'
import { useState, useMemo, useEffect, useCallback } from 'react'
import { useStore, Task, Log } from '../../store/useStore'
import classNames from 'classnames'
import Taro from '@tarojs/taro'
import dayjs from 'dayjs'
import { soundService } from '../../utils/sound'
import RewardAnimation from '../../components/RewardAnimation'
import { FeedbackService } from '../../store/feedback.service'
import { vibrate } from '../../utils/platform'
import { TaskSprite } from '../../components/lottie/TaskSprite'
import { GachaMachine, rollGacha, GachaReward } from '../../components/lottie/GachaMachine'
import { LottiePlayer } from '../../components/lottie/LottiePlayer'
import moodTransformData from '../../assets/lottie/mood_transform.json'

const View = TaroView as any
const Text = TaroText as any
const Textarea = TaroTextarea as any
const Button = TaroButton as any

const GACHA_DATE_KEY = 'last-gacha-date'

export default function Home() {
  const { user, tasks, toggleTask, toggleTaskActive, toggleMonthlyTask, addMagnets } = useStore()

  const [activeTab, setActiveTab] = useState<'daily' | 'monthly'>('daily')
  const [showTaskDraft, setShowTaskDraft] = useState(false)
  const [reflectionTask, setReflectionTask] = useState<{ id: string, title: string, isMonthly: boolean } | null>(null)
  const [reflectionEmotion, setReflectionEmotion] = useState<Log['emotion']>(undefined)
  const [reflectionDone, setReflectionDone] = useState(false)
  const [pendingReward, setPendingReward] = useState(0)

  const [showMood, setShowMood] = useState(false)
  const [moodPhase, setMoodPhase] = useState<'select' | 'transforming' | 'done'>('select')
  const [moodType, setMoodType] = useState<string>('')
  const [moodTransformTrigger, setMoodTransformTrigger] = useState(0)
  const [showMoment, setShowMoment] = useState(false)
  const [momentDesc, setMomentDesc] = useState('')
  const [momentAmount, setMomentAmount] = useState(1)

  // ── Gacha state ──
  const [gachaAvailable, setGachaAvailable] = useState(false)
  const [celebrateMap, setCelebrateMap] = useState<Record<string, number>>({})

  useEffect(() => {
    const lastDate = Taro.getStorageSync(GACHA_DATE_KEY) || ''
    const today = dayjs().format('YYYY-MM-DD')
    setGachaAvailable(lastDate !== today)
  }, [])

  const handleGachaReward = useCallback((reward: GachaReward) => {
    addMagnets(reward.amount, `每日扭蛋: ${reward.label}`, 'earn')
    Taro.setStorageSync(GACHA_DATE_KEY, dayjs().format('YYYY-MM-DD'))
    setGachaAvailable(false)
    soundService.playFanfare()
    FeedbackService.showTaskComplete('gacha', false)
  }, [addMagnets])

  // ── Task filtering ──
  const allDailyTasks = useMemo(() => tasks.filter(t => t.type === 'daily'), [tasks])
  const activeDailyTasks = useMemo(() => allDailyTasks.filter(t => t.isActive), [allDailyTasks])
  const dailyTasks = activeDailyTasks
  const monthlyTasks = useMemo(() => tasks.filter(t => t.type === 'monthly'), [tasks])

  const todaysProgress = useMemo(() => {
    const completed = activeDailyTasks.reduce((sum, t) => sum + (t.completedCount || 0), 0)
    const total = activeDailyTasks.reduce((sum, t) => sum + (t.dailyLimit || 1), 0)
    return { completed, total }
  }, [activeDailyTasks])

  // ── Handlers ──
  const handleTaskClick = (taskId: string, taskTitle: string, isMonthly: boolean = false) => {
    vibrate('light')
    setReflectionTask({ id: taskId, title: taskTitle, isMonthly })
    setReflectionEmotion(undefined)
  }

  const submitTaskReflection = (emotion: Log['emotion']) => {
    if (!reflectionTask) return
    if (reflectionTask.isMonthly) {
      toggleMonthlyTask(reflectionTask.id, emotion)
    } else {
      toggleTask(reflectionTask.id, emotion)
    }
    // Trigger sprite celebration
    setCelebrateMap(prev => ({ ...prev, [reflectionTask.id]: (prev[reflectionTask.id] || 0) + 1 }))
    FeedbackService.showTaskComplete(reflectionTask.id)
  }

  const handleReflectAndReward = (emotion: Log['emotion']) => {
    if (!reflectionTask) return
    const task = tasks.find(t => t.id === reflectionTask.id)
    const reward = task?.magnetReward || 1
    vibrate('medium')
    submitTaskReflection(emotion)
    setReflectionEmotion(emotion)
    setReflectionDone(true)
    setPendingReward(reward)
    setTimeout(() => {
      setReflectionTask(null)
      setReflectionDone(false)
      setPendingReward(0)
      setReflectionEmotion(undefined)
    }, 2000)
  }

  // ── Mood converter with Lottie ──
  const handleMoodStart = (mood: string) => {
    vibrate('medium')
    setMoodType(mood)
    setMoodPhase('transforming')
    setMoodTransformTrigger(prev => prev + 1)
    soundService.playChime()
  }

  const handleMoodTransformComplete = () => {
    addMagnets(2, `心情转换: 处理了 ${moodType}`, 'mood')
    setMoodPhase('done')
    setTimeout(() => {
      setShowMood(false)
      setMoodPhase('select')
      setMoodType('')
    }, 2000)
  }

  const submitMoment = () => {
    if (!momentDesc) return
    addMagnets(momentAmount, `磁贴时刻: ${momentDesc}`, 'magnet-moment')
    setShowMoment(false)
    setMomentDesc('')
    setMomentAmount(1)
    Taro.showToast({ title: '记录成功', icon: 'success' })
  }

  return (
    <View className="min-h-screen bg-bg-blue font-sans pb-24">
      <RewardAnimation />

      <View className="px-5 pt-12 pb-4">
        {/* Balance Bar + Gacha */}
        <View className="bg-card backdrop-blur-md rounded-3xl px-4 py-3 flex justify-between items-center shadow-glass border border-white/20">
          <View className="flex items-center gap-2">
            <View className="bg-white rounded-xl px-3 py-1.5 flex items-center gap-1 shadow-sm">
              <Text className="text-sm">🧲</Text>
              <Text className="font-bold text-slate-800 text-base">{user.magnets}</Text>
            </View>
            <View className="bg-white rounded-xl px-3 py-1.5 flex items-center gap-1 shadow-sm">
              <Text className="text-sm">⭐</Text>
              <Text className="font-bold text-slate-800 text-base">{user.starTokens || 0}</Text>
            </View>
            {(user.streak || 0) > 0 && (
              <View className="bg-white rounded-xl px-3 py-1.5 flex items-center gap-1 shadow-sm">
                <Text className="text-sm">🔥</Text>
                <Text className="font-bold text-slate-800 text-sm">{user.streak}天</Text>
              </View>
            )}
          </View>

          {/* Gacha machine */}
          <View className="flex-shrink-0 -my-8 -mr-2">
            <GachaMachine
              available={gachaAvailable}
              onReward={handleGachaReward}
            />
          </View>
        </View>

        {/* Mood Converter Card */}
        <View
          onClick={() => { vibrate('light'); setMoodPhase('select'); setShowMood(true) }}
          className="mt-3 bg-card backdrop-blur-md rounded-2xl p-4 flex items-center shadow-glass border border-white/20 active:scale-95 transition-all">
          <Text className="text-2xl mr-3">🌈</Text>
          <View className="flex-1">
            <Text className="text-base font-bold text-slate-800 block">心情转换器</Text>
            <Text className="text-xs text-slate-500">把坏心情变成好心情，赢取磁贴</Text>
          </View>
          <Text className="text-xs font-bold text-indigo-500">去转换 &gt;</Text>
        </View>

        {/* Tab Switcher */}
        <View className="flex gap-2 mt-4 mb-4 bg-white/60 backdrop-blur-md rounded-2xl p-1">
          <View
            onClick={() => setActiveTab('daily')}
            className={classNames('flex-1 rounded-xl py-2.5 text-center text-sm font-bold transition-all active:scale-95',
              activeTab === 'daily' ? 'bg-gradient-to-r from-indigo-500 to-purple-500 text-white shadow-md shadow-indigo-200' : 'text-slate-500')}>
            <Text>⚡ 今日挑战</Text>
          </View>
          <View
            onClick={() => setActiveTab('monthly')}
            className={classNames('flex-1 rounded-xl py-2.5 text-center text-sm font-bold transition-all active:scale-95',
              activeTab === 'monthly' ? 'bg-gradient-to-r from-indigo-500 to-purple-500 text-white shadow-md shadow-indigo-200' : 'text-slate-500')}>
            <Text>🏆 恒心榜单</Text>
          </View>
        </View>

        {/* Task Grid / Monthly List */}
        {activeTab === 'daily' ? (
          <View className="grid grid-cols-2 gap-3">
            {dailyTasks.map((task, i) => {
              const dailyLimit = task.dailyLimit || 1
              const completedCount = task.completedCount || 0
              const isCompleted = completedCount >= dailyLimit
              return (
                <View
                  key={task.id}
                  onClick={() => !isCompleted && handleTaskClick(task.id, task.title)}
                  className={classNames(
                    "rounded-3xl p-4 flex flex-col items-center text-center border transition-all active:scale-95 relative animate-card-enter",
                    `stagger-${(i % 6) + 1}`,
                    isCompleted
                      ? "bg-gradient-to-br from-slate-100 to-slate-50 border-slate-100"
                      : "bg-card backdrop-blur-md border-white/20 shadow-glass"
                  )}>
                  {isCompleted && (
                    <View
                      onClick={(e) => { e.stopPropagation(); toggleTask(task.id, undefined); vibrate('light') }}
                      className="absolute top-2 right-2 w-7 h-7 flex items-center justify-center z-10">
                      <Text className="text-slate-400 text-sm">↩</Text>
                    </View>
                  )}
                  {/* Lottie monster sprite replaces static emoji */}
                  <View className="mb-1">
                    <TaskSprite
                      taskId={task.id}
                      size={52}
                      completed={isCompleted}
                      celebrateTrigger={celebrateMap[task.id] || 0}
                      onCelebrateEnd={() => {
                        // Remove celebration from map after it completes
                        setCelebrateMap(prev => {
                          const next = { ...prev }
                          delete next[task.id]
                          return next
                        })
                      }}
                    />
                  </View>
                  <Text className={classNames("text-sm font-medium text-center", isCompleted ? "text-slate-400" : "text-slate-800")}>{task.title}</Text>
                  <View className="flex items-center mt-1">
                    <Text className="text-xs font-medium text-amber-600">+{task.magnetReward} 🧲</Text>
                    {dailyLimit > 1 && (
                      <Text className="text-xs text-slate-400 ml-1">({completedCount}/{dailyLimit})</Text>
                    )}
                  </View>
                </View>
              )
            })}
            {dailyTasks.length === 0 && (
              <View className="col-span-2 flex flex-col items-center py-12">
                <Text className="text-5xl mb-3">🥳</Text>
                <Text className="text-slate-800 font-bold">今日任务已清空</Text>
              </View>
            )}
          </View>
        ) : (
          <View className="flex flex-col gap-3">
            {monthlyTasks.map((task, i) => {
              const progress = task.monthlyProgress || 0
              const target = task.targetDays || 20
              const pct = Math.min(100, (progress / target) * 100)
              const isAchieved = progress >= target
              return (
                <View
                  key={task.id}
                  onClick={() => !isAchieved && handleTaskClick(task.id, task.title, true)}
                  className={classNames(
                    "rounded-3xl p-4 shadow-glass border transition-all active:scale-95 animate-card-enter",
                    `stagger-${(i % 6) + 1}`,
                    isAchieved ? "bg-emerald-50 border-emerald-200" : "bg-card backdrop-blur-md border-white/20"
                  )}>
                  <View className="flex items-center">
                    <View className="mr-3">
                      <TaskSprite
                        taskId={task.id}
                        size={44}
                        completed={isAchieved}
                        celebrateTrigger={celebrateMap[task.id] || 0}
                      />
                    </View>
                    <View className="flex-1">
                      <Text className="font-bold text-slate-800 block">{task.title}</Text>
                      <Text className="text-xs text-slate-500">{progress}/{target}天</Text>
                    </View>
                    <Text className="text-sm font-medium text-amber-600">+{task.magnetReward} 🧲</Text>
                  </View>
                  <View className="w-full bg-slate-100 rounded-full mt-3" style={{ height: '6px' }}>
                    <View
                      className={classNames("h-full rounded-full transition-all", isAchieved ? "bg-emerald-500" : "bg-indigo-500")}
                      style={{ width: `${pct}%` }} />
                  </View>
                </View>
              )
            })}
            {monthlyTasks.length === 0 && (
              <View className="flex flex-col items-center py-12">
                <Text className="text-5xl mb-3">🏆</Text>
                <Text className="text-slate-800 font-bold">暂无月度任务</Text>
              </View>
            )}
          </View>
        )}
      </View>

      {/* ── Mood Modal with Lottie transform ── */}
      {showMood && (
        <View className="fixed inset-0 z-50 flex items-center justify-center animate-fade-in p-6" onClick={() => { setShowMood(false); setMoodPhase('select') }}>
          <View className="absolute inset-0 bg-slate-900/60" />

          {moodPhase === 'select' && (
            <View className="relative bg-white w-full max-w-sm rounded-3xl p-6 shadow-2xl animate-scale-in" onClick={(e) => e.stopPropagation()}>
              <Text className="text-lg font-bold text-center block mb-2">🌈 心情转换器</Text>
              <Text className="text-center text-slate-400 text-xs block mb-6">把小情绪变成正能量！</Text>
              <View className="grid grid-cols-3 gap-3 mb-6">
                {[
                  { icon: '😤', label: '怒气怪兽', mood: '怒气' },
                  { icon: '😢', label: '忧郁怪兽', mood: '忧郁' },
                  { icon: '😨', label: '害怕怪兽', mood: '害怕' },
                ].map(m => (
                  <View key={m.label}
                    onClick={() => handleMoodStart(m.mood)}
                    className="flex flex-col items-center justify-center p-4 rounded-2xl bg-slate-50 active:scale-95 transition-all">
                    <Text className="text-4xl mb-2">{m.icon}</Text>
                    <Text className="text-xs font-bold text-slate-600">{m.label}</Text>
                  </View>
                ))}
              </View>
              <Button onClick={() => setShowMood(false)} className="w-full bg-slate-100 text-slate-600 text-sm py-3 rounded-xl font-bold">取消</Button>
            </View>
          )}

          {moodPhase === 'transforming' && (
            <View className="relative flex flex-col items-center justify-center" onClick={(e) => e.stopPropagation()}>
              {/* Lottie mood transform animation */}
              <View className="w-56 h-56 mb-4">
                <LottiePlayer
                  animationData={moodTransformData}
                  width={224}
                  height={224}
                  loop={false}
                  autoplay={true}
                  speed={1}
                  playTrigger={moodTransformTrigger}
                  onComplete={handleMoodTransformComplete}
                  fallbackEmoji="🌈"
                />
              </View>
              <Text className="text-white text-lg font-bold mb-1">正在转化情绪能量...</Text>
              <Text className="text-white/70 text-sm">深呼吸，坏情绪正在被净化 ✨</Text>
            </View>
          )}

          {moodPhase === 'done' && (
            <View className="relative bg-white w-full max-w-sm rounded-3xl p-6 shadow-2xl animate-scale-in flex flex-col items-center" onClick={(e) => e.stopPropagation()}>
              <Text className="text-6xl mb-4">🌟</Text>
              <Text className="text-xl font-bold text-emerald-500 mb-2">情绪转化成功！</Text>
              <Text className="text-slate-500 text-sm text-center mb-6">不好的情绪已经被魔法净化啦！现在的你充满了平静与力量 ✨</Text>
              <View className="bg-yellow-100 px-4 py-2 rounded-full mb-6">
                <Text className="text-yellow-800 font-bold text-sm">+2 磁贴 🧲</Text>
              </View>
              <Button onClick={() => { setShowMood(false); setMoodPhase('select') }}
                className="w-full bg-emerald-500 text-white rounded-xl font-bold py-3 shadow-lg press-spring">太棒了</Button>
            </View>
          )}
        </View>
      )}

      {/* Moment Modal */}
      {showMoment && (
        <View className="fixed inset-0 z-50 flex items-center justify-center animate-fade-in p-6" onClick={() => setShowMoment(false)}>
          <View className="absolute inset-0 bg-slate-900/60" />
          <View className="relative bg-white w-full max-w-sm rounded-3xl p-6 shadow-2xl animate-scale-in" onClick={(e) => e.stopPropagation()}>
            <Text className="text-lg font-bold mb-4 block">📸 磁贴时刻</Text>
            <Text className="text-xs font-bold text-slate-500 mb-2 block">发生了什么美好的事情？</Text>
            <Textarea
              value={momentDesc}
              onInput={(e) => setMomentDesc(e.detail.value)}
              className="w-full bg-slate-50 rounded-xl p-3 text-sm h-24 mb-4 border border-slate-100"
              placeholder="例如：主动帮妈妈扫地..."
            />
            <Text className="text-xs font-bold text-slate-500 mb-2 block">奖励磁贴数量</Text>
            <View className="flex justify-between gap-2 mb-6">
              {[1,2,3,4,5].map(n => (
                <View
                  key={n}
                  onClick={() => setMomentAmount(n)}
                  className={classNames(
                    "w-10 h-10 rounded-full flex items-center justify-center border-2 font-bold text-sm transition-all",
                    momentAmount === n ? "bg-pink-500 border-pink-500 text-white scale-110" : "bg-white border-slate-100 text-slate-400"
                  )}>
                  <Text>{n}</Text>
                </View>
              ))}
            </View>
            <Button onClick={submitMoment} className="bg-pink-500 text-white rounded-xl font-bold py-3">记录并获得奖励</Button>
          </View>
        </View>
      )}

      {/* Task Completion Reflection Modal */}
      {reflectionTask && (
        <View className="fixed inset-0 z-[100] flex items-center justify-center p-4 animate-fade-in">
          <View className="absolute inset-0 bg-slate-900/70 backdrop-blur-sm" onClick={() => !reflectionDone && setReflectionTask(null)} />

          {!reflectionDone ? (
            <View className="relative bg-white w-full max-w-xs rounded-3xl p-6 shadow-2xl animate-scale-in overflow-hidden">
              <Text className="text-xl font-black text-center text-slate-800 block mb-1">✅ 任务完成！</Text>
              <Text className="text-center text-indigo-500 font-bold text-sm block mb-5">{reflectionTask.title}</Text>
              <Text className="text-center text-xs text-slate-400 font-bold mb-3 block">做完之后，感觉怎么样？</Text>
              <View className="flex gap-3 mb-5">
                <View onClick={() => handleReflectAndReward('sad')}
                  className="flex-1 bg-gradient-to-b from-blue-50 to-indigo-100 border-2 border-indigo-200 rounded-2xl p-4 flex flex-col items-center active:scale-95 transition-all">
                  <Text className="text-4xl mb-2">💪</Text>
                  <Text className="text-xs font-bold text-indigo-600 text-center">这很难</Text>
                  <Text className="text-xs font-bold text-indigo-600 text-center">但我做到了！</Text>
                </View>
                <View onClick={() => handleReflectAndReward('happy')}
                  className="flex-1 bg-gradient-to-b from-amber-50 to-orange-100 border-2 border-amber-300 rounded-2xl p-4 flex flex-col items-center active:scale-95 transition-all">
                  <Text className="text-4xl mb-2">🤩</Text>
                  <Text className="text-xs font-bold text-amber-600 text-center">超级爽</Text>
                  <Text className="text-xs font-bold text-amber-600 text-center">喜欢这个！</Text>
                </View>
              </View>
              <View onClick={() => setReflectionTask(null)} className="text-center py-1">
                <Text className="text-xs text-slate-400">稍后再说</Text>
              </View>
            </View>
          ) : (
            <View className="relative flex flex-col items-center">
              <Text className="animate-confetti-ul" style={{ position: 'absolute', top: 0, left: 'calc(50% - 11px)', fontSize: '22px' }}>⭐</Text>
              <Text className="animate-confetti-ur" style={{ position: 'absolute', top: 0, left: 'calc(50% - 11px)', fontSize: '22px' }}>🌟</Text>
              <Text className="animate-confetti-l" style={{ position: 'absolute', top: '20px', left: 'calc(50% - 9px)', fontSize: '18px' }}>✨</Text>
              <Text className="animate-confetti-r" style={{ position: 'absolute', top: '20px', left: 'calc(50% - 9px)', fontSize: '18px' }}>🎉</Text>
              <Text className="animate-confetti-u" style={{ position: 'absolute', top: 0, left: 'calc(50% - 11px)', fontSize: '22px' }}>🧲</Text>
              <View className="bg-white rounded-3xl px-10 py-8 flex flex-col items-center shadow-2xl animate-bounce-in">
                <Text className="text-6xl mb-3">{reflectionEmotion === 'happy' ? '🤩' : '💪'}</Text>
                <Text className="text-2xl font-black text-slate-800 mb-3">太棒了！</Text>
                <View className="bg-gradient-to-r from-indigo-500 to-purple-600 px-8 py-3 rounded-full shadow-lg shadow-indigo-200">
                  <Text className="text-white font-black text-2xl">+{pendingReward} 🧲</Text>
                </View>
              </View>
            </View>
          )}
        </View>
      )}
    </View>
  )
}
