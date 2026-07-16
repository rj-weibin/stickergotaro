import { View as TaroView, Text as TaroText, Image as TaroImage, Textarea as TaroTextarea, Button as TaroButton } from '@tarojs/components'
import { useState, useMemo, useCallback, useRef, useEffect } from 'react'
import { useStore, TimelinePost, TimelineCategory } from '../../store/useStore'
import { backStack } from '../../utils/backStack'
import classNames from 'classnames'
import Taro from '@tarojs/taro'
import dayjs from 'dayjs'
import { vibrate } from '../../utils/platform'
import { MascotLottie } from '../../components/MascotLottie'
import { useImageLightbox } from '../../components/lottie/ImageLightbox'
import smoothymonData from '../../assets/lottie/smoothymon_typing.json'

const View = TaroView as any
const Text = TaroText as any
const Image = TaroImage as any
const Textarea = TaroTextarea as any
const Button = TaroButton as any

const CATEGORIES: { key: TimelineCategory; label: string; emoji: string; color: string; bg: string; dot: string }[] = [
  { key: 'growth',      label: '成长进步', emoji: '🌱', color: 'text-emerald-600', bg: 'bg-emerald-50 border-emerald-200', dot: 'bg-emerald-400' },
  { key: 'emotion',     label: '情绪转化', emoji: '🌈', color: 'text-purple-600',  bg: 'bg-purple-50 border-purple-200',  dot: 'bg-purple-400' },
  { key: 'family',      label: '家庭温暖', emoji: '🏡', color: 'text-pink-600',    bg: 'bg-pink-50 border-pink-200',     dot: 'bg-pink-400' },
  { key: 'travel',      label: '探索出行', emoji: '✈️',  color: 'text-sky-600',    bg: 'bg-sky-50 border-sky-200',       dot: 'bg-sky-400' },
  { key: 'achievement', label: '特别达成', emoji: '🏅', color: 'text-amber-600',   bg: 'bg-amber-50 border-amber-200',   dot: 'bg-amber-400' },
  { key: 'moment',      label: '美好瞬间', emoji: '💫', color: 'text-rose-600',    bg: 'bg-rose-50 border-rose-200',     dot: 'bg-rose-400' },
  { key: 'wish',        label: '心愿实现', emoji: '🌠', color: 'text-indigo-600',  bg: 'bg-indigo-50 border-indigo-200', dot: 'bg-indigo-400' },
]

const SUGGESTED_TAGS = ['分享', '帮助', '勇敢', '坚持', '阅读', '运动', '创造', '旅行', '家人', '第一次']

const catMap = Object.fromEntries(CATEGORIES.map(c => [c.key, c]))

export default function Records() {
  const { timelinePosts, addTimelinePost, updateTimelinePost, deleteTimelinePost, user } = useStore()

  // --- filter ---
  const [activeFilter, setActiveFilter] = useState<TimelineCategory | 'all'>('all')

  // --- add modal ---
  const [showAdd, setShowAdd] = useState(false)
  const [addKey, setAddKey] = useState(0)
  const [draftPhoto, setDraftPhoto] = useState<string | null>(null)
  const [draftCategory, setDraftCategory] = useState<TimelineCategory>('moment')
  const [draftTags, setDraftTags] = useState<string[]>([])
  const [draftMagnets, setDraftMagnets] = useState(0)
  const [pickingPhoto, setPickingPhoto] = useState(false)

  // Refs — immune to Android WebView state loss
  const draftTextRef = useRef<HTMLTextAreaElement>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)
  const editFileInputRef = useRef<HTMLInputElement>(null) // for replacing photo on existing records
  const [editPickingPhoto, setEditPickingPhoto] = useState(false)

  // --- detail view ---
  const [detailPost, setDetailPost] = useState<TimelinePost | null>(null)
  // Keep a ref so the edit file handler can see the latest detailPost without stale closure
  const detailPostRef = useRef<TimelinePost | null>(null)
  useEffect(() => { detailPostRef.current = detailPost }, [detailPost])

  // Image lightbox
  const { open: openLightbox, LightboxOverlay } = useImageLightbox()

  const resetDraft = useCallback(() => {
    setDraftPhoto(null)
    setDraftCategory('moment')
    setDraftTags([])
    setDraftMagnets(0)
  }, [])

  const handlePickPhoto = () => { vibrate('light'); fileInputRef.current?.click() }

  const handleFileSelect = async (e: any) => {
    const file = e.target?.files?.[0]
    if (!file) return
    setPickingPhoto(true)
    try {
      const b64 = await new Promise<string>((resolve) => {
        const img = new window.Image()
        const url = URL.createObjectURL(file)
        img.onload = () => {
          // 1:1 center crop
          const side = Math.min(img.naturalWidth, img.naturalHeight)
          const sx = (img.naturalWidth - side) / 2
          const sy = (img.naturalHeight - side) / 2
          const MAX = 800
          const out = Math.min(side, MAX)
          const canvas = document.createElement('canvas')
          canvas.width = out; canvas.height = out
          canvas.getContext('2d')!.drawImage(img, sx, sy, side, side, 0, 0, out, out)
          URL.revokeObjectURL(url)
          resolve(canvas.toDataURL('image/jpeg', 0.72))
        }
        img.onerror = () => { resolve(url) }
        img.src = url
      })
      setDraftPhoto(b64)
      vibrate('medium')
      setTimeout(() => Taro.showToast({ title: '📷 照片已添加！', icon: 'none', duration: 2000 }), 100)
    } catch {
      Taro.showToast({ title: '照片处理失败', icon: 'none' })
    } finally {
      setPickingPhoto(false)
      if (fileInputRef.current) fileInputRef.current.value = ''
    }
  }

  const toggleTag = (tag: string) => {
    setDraftTags(prev => prev.includes(tag) ? prev.filter(t => t !== tag) : [...prev, tag])
  }

  const handleSave = () => {
    const text = (draftTextRef.current?.value ?? '').trim()
    if (!text) {
      vibrate('heavy')
      Taro.showToast({ title: '请写点什么吧', icon: 'none' })
      return
    }
    addTimelinePost({
      text,
      photo: draftPhoto || undefined,
      category: draftCategory,
      tags: draftTags,
      magnetAwarded: draftMagnets > 0 ? draftMagnets : undefined
    })
    vibrate('medium')
    Taro.showToast({ title: '✨ 记录成功！', icon: 'none', duration: 2000 })
    setShowAdd(false)
    resetDraft()
  }

  // Back-gesture: close modals in reverse-open order
  useEffect(() => {
    if (!showAdd) return
    return backStack.push(() => { setShowAdd(false); resetDraft() })
  }, [showAdd])

  useEffect(() => {
    if (!detailPost) return
    return backStack.push(() => setDetailPost(null))
  }, [detailPost])

  const handlePickEditPhoto = () => { vibrate('light'); editFileInputRef.current?.click() }

  const handleEditFileSelect = async (e: any) => {
    const file = e.target?.files?.[0]
    const post = detailPostRef.current
    if (!file || !post) return
    setEditPickingPhoto(true)
    try {
      const b64 = await new Promise<string>((resolve) => {
        const img = new window.Image()
        const url = URL.createObjectURL(file)
        img.onload = () => {
          const side = Math.min(img.naturalWidth, img.naturalHeight)
          const sx = (img.naturalWidth - side) / 2
          const sy = (img.naturalHeight - side) / 2
          const MAX = 800
          const out = Math.min(side, MAX)
          const canvas = document.createElement('canvas')
          canvas.width = out; canvas.height = out
          canvas.getContext('2d')!.drawImage(img, sx, sy, side, side, 0, 0, out, out)
          URL.revokeObjectURL(url)
          resolve(canvas.toDataURL('image/jpeg', 0.72))
        }
        img.onerror = () => { resolve(url) }
        img.src = url
      })
      updateTimelinePost(post.id, { photo: b64 })
      // Also update detailPost so the modal reflects the new photo immediately
      setDetailPost(prev => prev ? { ...prev, photo: b64 } : prev)
      vibrate('medium')
      setTimeout(() => Taro.showToast({ title: '📷 照片已更新！', icon: 'none', duration: 2000 }), 100)
    } catch {
      Taro.showToast({ title: '照片处理失败', icon: 'none' })
    } finally {
      setEditPickingPhoto(false)
      if (editFileInputRef.current) editFileInputRef.current.value = ''
    }
  }

  const handleDelete = (post: TimelinePost) => {
    Taro.showModal({
      title: '删除记录',
      content: '确定删除这条成长记录吗？',
      confirmText: '删除',
      confirmColor: '#ef4444',
      cancelText: '取消',
      success: (res) => {
        if (res.confirm) {
          deleteTimelinePost(post.id)
          setDetailPost(null)
          Taro.showToast({ title: '已删除', icon: 'success' })
        }
      }
    })
  }

  // Group posts by date
  const grouped = useMemo(() => {
    const filtered = activeFilter === 'all'
      ? timelinePosts
      : timelinePosts.filter(p => p.category === activeFilter)
    const sorted = [...filtered].sort((a, b) => b.createdAt - a.createdAt)

    const groups: { date: string; display: string; items: TimelinePost[] }[] = []
    sorted.forEach(post => {
      const d = dayjs(post.createdAt)
      const key = d.format('YYYY-MM-DD')
      let g = groups.find(x => x.date === key)
      if (!g) {
        let display = d.format('MM月DD日 dddd')
        if (d.isSame(dayjs(), 'day')) display = '今天'
        else if (d.isSame(dayjs().subtract(1, 'day'), 'day')) display = '昨天'
        g = { date: key, display, items: [] }
        groups.push(g)
      }
      g.items.push(post)
    })
    return groups
  }, [timelinePosts, activeFilter])

  return (
    <View className="min-h-screen bg-gradient-to-b from-fuchsia-50 to-pink-50 font-sans pb-32">
      {/* Header */}
      <View className="sticky top-0 z-20 bg-fuchsia-50/90 backdrop-blur-sm px-5 pt-5 pb-3 border-b border-fuchsia-100">
        <View className="flex items-center justify-between mb-3">
          <Text className="text-xl font-black text-slate-800">📖 成长记录</Text>
          <View className="bg-fuchsia-500 text-white px-4 py-1.5 rounded-full text-sm font-bold shadow-md shadow-fuchsia-200 active:scale-95 transition-all"
            onClick={() => { resetDraft(); setAddKey(k => k + 1); setShowAdd(true) }}>
            <Text>+ 记录</Text>
          </View>
        </View>

        {/* Category filter */}
        <View className="flex gap-2 overflow-x-auto pb-1">
          <View
            onClick={() => setActiveFilter('all')}
            className={classNames(
              'px-3 py-1.5 rounded-full text-xs font-bold whitespace-nowrap border transition-all',
              activeFilter === 'all'
                ? 'bg-indigo-500 text-white border-indigo-500 shadow-sm'
                : 'bg-white text-slate-500 border-slate-200'
            )}
          >
            <Text>全部 {timelinePosts.length}</Text>
          </View>
            {CATEGORIES.map(cat => (
              <View
                key={cat.key}
                onClick={() => setActiveFilter(cat.key)}
                className={classNames(
                  'px-3 py-1.5 rounded-full text-xs font-bold whitespace-nowrap border transition-all',
                  activeFilter === cat.key
                    ? `${cat.bg} ${cat.color} border-current shadow-sm`
                    : 'bg-white text-slate-500 border-slate-200'
                )}
              >
              <Text>{cat.emoji} {cat.label}</Text>
            </View>
          ))}
        </View>
      </View>

      {/* Timeline */}
      <View className="px-5 pt-4 relative">
        {/* Vertical line */}
        <View className="absolute left-[42px] top-4 bottom-0 w-0.5 bg-gradient-to-b from-purple-300 via-fuchsia-200 to-transparent rounded-full" />

        {grouped.length === 0 ? (
          <View className="flex flex-col items-center justify-center py-20">
            <MascotLottie animationData={smoothymonData} size={140} fallbackEmoji="🌱" fallbackText="小怪兽等待你的故事" />
            <Text className="text-slate-700 font-bold text-lg mb-2 mt-2">还没有成长记录</Text>
            <Text className="text-slate-400 text-sm text-center">点击右上角「+ 记录」{'\n'}开始记录孩子的每一个精彩瞬间</Text>
          </View>
        ) : grouped.map(group => (
          <View key={group.date} className="mb-8">
            {/* Date header */}
            <View className="flex items-center mb-4 relative z-10">
              <View className="w-8 h-8 rounded-full bg-gradient-to-br from-purple-200 to-fuchsia-300 border-2 border-white shadow-md flex items-center justify-center text-sm ml-4 mr-3">
                <Text>📅</Text>
              </View>
              <Text className="text-xs font-bold text-slate-500 bg-white px-3 py-1 rounded-full shadow-sm border border-slate-100">{group.display}</Text>
            </View>

            <View className="pl-14">
              {group.items.map((post, i) => {
                const cat = catMap[post.category]
                return (
                  <View
                    key={post.id}
                    className={`mb-4 relative animate-card-enter stagger-${(i % 6) + 1}`}
                    onClick={() => { vibrate('light'); setDetailPost(post) }}
                  >
                    {/* Timeline dot */}
                    <View className={classNames('absolute left-[-26px] top-4 w-3 h-3 rounded-full border-2 border-white shadow-sm z-10', cat.dot)} />

                    {/* Card */}
                    <View className="bg-card backdrop-blur-md rounded-2xl shadow-glass border border-white/20 overflow-hidden card-interactive">
                      {/* Photo */}
                      {post.photo && (
                        <Image
                          src={post.photo}
                          mode="aspectFill"
                          className="w-full"
                          style={{ height: '160px', display: 'block' }}
                        />
                      )}
                      <View className="p-4">
                        {/* Category badge */}
                        <View className={classNames('inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-xs font-bold border mb-2', cat.bg, cat.color)}>
                          <Text>{cat.emoji} {cat.label}</Text>
                        </View>
                        <Text className="text-slate-800 text-sm leading-relaxed block mb-2">{post.text}</Text>
                        {/* Tags */}
                        {post.tags.length > 0 && (
                          <View className="flex flex-wrap gap-1 mb-2">
                            {post.tags.map(tag => (
                              <View key={tag} className="bg-slate-50 border border-slate-200 px-2 py-0.5 rounded-full">
                                <Text className="text-xs text-slate-500">#{tag}</Text>
                              </View>
                            ))}
                          </View>
                        )}
                        <View className="flex items-center justify-between">
                          <Text className="text-xs text-slate-400">{dayjs(post.createdAt).format('HH:mm')}</Text>
                          {post.magnetAwarded && post.magnetAwarded > 0 && (
                            <View className="bg-indigo-50 border border-indigo-100 px-2 py-0.5 rounded-full">
                              <Text className="text-xs text-indigo-600 font-bold">+{post.magnetAwarded} 磁贴</Text>
                            </View>
                          )}
                        </View>
                      </View>
                    </View>
                  </View>
                )
              })}
            </View>
          </View>
        ))}
      </View>

      {/* Persistent file inputs — survive WebView suspend/resume */}
      <input
        ref={fileInputRef}
        type="file"
        accept="image/*"
        style={{ display: 'none', position: 'fixed' }}
        onChange={handleFileSelect}
      />
      <input
        ref={editFileInputRef}
        type="file"
        accept="image/*"
        style={{ display: 'none', position: 'fixed' }}
        onChange={handleEditFileSelect}
      />

      {/* Add Modal */}
      {showAdd && (
        <View key={addKey} className="fixed inset-0 z-50 flex items-end justify-center animate-fade-in" onClick={() => setShowAdd(false)}>
          <View className="absolute inset-0 bg-slate-900/50" />
          <View
            className="relative bg-white w-full rounded-t-3xl shadow-2xl animate-slide-up flex flex-col"
            style={{ maxHeight: '88vh' }}
            onClick={(e: any) => e.stopPropagation()}
          >
            <View className="overflow-y-auto px-6 pt-6 pb-2 flex-1">
              <View className="w-10 h-1 bg-slate-200 rounded-full mx-auto mb-5" />
              <Text className="text-lg font-bold text-slate-800 block mb-4">✏️ 新建成长记录</Text>

              {/* Photo picker */}
              <View
                onClick={handlePickPhoto}
                className={classNames(
                  'relative w-full rounded-2xl border-2 border-dashed flex flex-col items-center justify-center mb-4 press-spring overflow-hidden',
                  draftPhoto ? 'border-transparent shadow-md' : 'border-indigo-300 bg-gradient-to-br from-indigo-50/50 to-purple-50/50'
                )}
                style={{ height: '160px' }}
              >
                {draftPhoto ? (
                  <>
                    <Image src={draftPhoto} mode="aspectFill" className="w-full rounded-2xl" style={{ height: '160px', display: 'block' }} />
                    <View className="photo-success-badge"><Text>✓</Text></View>
                    <View className="absolute bottom-2 left-0 right-0 flex justify-center">
                      <View className="bg-black/50 px-3 py-1 rounded-full">
                        <Text className="text-white text-xs font-bold">📷 已添加 · 点击更换</Text>
                      </View>
                    </View>
                  </>
                ) : (
                  <>
                    <View className={classNames('w-14 h-14 rounded-full flex items-center justify-center text-2xl mb-2',
                      pickingPhoto ? 'bg-amber-100 animate-pulse' : 'bg-indigo-100')}>
                      <Text>{pickingPhoto ? '⏳' : '📷'}</Text>
                    </View>
                    <Text className="text-slate-600 text-sm font-bold">{pickingPhoto ? '正在选择…' : '点击添加照片（可选）'}</Text>
                  </>
                )}
              </View>
              {draftPhoto && (
                <View className="mb-4 text-center">
                  <View className="inline-block text-xs text-red-400 bg-red-50 px-3 py-1.5 rounded-full border border-red-100 press-spring"
                    onClick={(e: any) => { e.stopPropagation(); setDraftPhoto(null) }}>
                    <Text>✕ 删除照片</Text>
                  </View>
                </View>
              )}

              {/* Text input — ref-based, immune to Android state loss */}
              <textarea
                ref={draftTextRef}
                className="w-full bg-slate-50 rounded-2xl p-4 text-sm text-slate-800 border border-slate-200 mb-4 block"
                style={{ minHeight: '80px', outline: 'none', boxSizing: 'border-box', resize: 'none', fontFamily: 'inherit', WebkitAppearance: 'none' } as any}
                placeholder="写下这个美好瞬间…"
                maxLength={200}
              />

              {/* Category */}
              <Text className="text-xs font-bold text-slate-500 mb-2 block">选择类型</Text>
              <View className="grid grid-cols-3 gap-2 mb-4">
                {CATEGORIES.map(cat => (
                  <View
                    key={cat.key}
                    onClick={() => setDraftCategory(cat.key)}
                    className={classNames(
                      'py-2 px-1 rounded-xl border text-center transition-all active:scale-95',
                      draftCategory === cat.key
                        ? 'border-indigo-400 bg-indigo-50 shadow-sm'
                        : 'border-slate-200 bg-white'
                    )}
                  >
                    <Text className="text-xl block">{cat.emoji}</Text>
                    <Text className={classNames('text-xs font-bold', draftCategory === cat.key ? 'text-indigo-600' : 'text-slate-500')}>{cat.label}</Text>
                  </View>
                ))}
              </View>

              {/* Tags */}
              <Text className="text-xs font-bold text-slate-500 mb-2 block">添加标签</Text>
              <View className="flex flex-wrap gap-2 mb-4">
                {SUGGESTED_TAGS.map(tag => (
                  <View
                    key={tag}
                    onClick={() => toggleTag(tag)}
                    className={classNames(
                      'px-3 py-1 rounded-full border text-xs font-medium transition-all active:scale-95',
                      draftTags.includes(tag)
                        ? 'bg-indigo-500 text-white border-indigo-500'
                        : 'bg-white text-slate-500 border-slate-200'
                    )}
                  >
                    <Text>#{tag}</Text>
                  </View>
                ))}
              </View>

              {/* Optional magnet reward */}
              <Text className="text-xs font-bold text-slate-500 mb-2 block">顺便奖励磁贴（可选）</Text>
              <View className="flex items-center gap-3 mb-4 bg-slate-50 rounded-2xl p-4 border border-slate-200">
                <Text className="text-2xl">🧲</Text>
                <View className="flex items-center gap-2 flex-1">
                  {[0, 1, 2, 3, 5].map(n => (
                    <View
                      key={n}
                      onClick={() => setDraftMagnets(n)}
                      className={classNames(
                        'w-9 h-9 rounded-full border font-bold text-sm flex items-center justify-center transition-all active:scale-95',
                        draftMagnets === n
                          ? 'bg-indigo-500 text-white border-indigo-500 shadow-sm'
                          : 'bg-white text-slate-600 border-slate-300'
                      )}
                    >
                      <Text>{n === 0 ? '无' : `+${n}`}</Text>
                    </View>
                  ))}
                </View>
              </View>
            </View>

            {/* Sticky footer — 80px bottom padding clears Samsung nav bar */}
            <View className="px-6 pt-4 bg-white border-t border-slate-100 flex gap-3" style={{ paddingBottom: '80px' }}>
              <View onClick={() => { setShowAdd(false); resetDraft() }}
                className="flex-1 bg-slate-100 text-slate-600 font-bold rounded-2xl flex items-center justify-center press-spring"
                style={{ height: '48px' }}>
                <Text>取消</Text>
              </View>
              <View onClick={handleSave}
                className="flex-[2] bg-gradient-to-r from-indigo-500 to-purple-500 text-white font-bold rounded-2xl flex items-center justify-center press-spring shadow-md shadow-indigo-200"
                style={{ height: '48px' }}>
                <Text>✨ 保存记录</Text>
              </View>
            </View>
          </View>
        </View>
      )}

      {/* Detail / Edit modal */}
      {detailPost && (
        <View className="fixed inset-0 z-50 flex items-end justify-center animate-fade-in" onClick={() => setDetailPost(null)}>
          <View className="absolute inset-0 bg-slate-900/50" />
          <View
            className="relative bg-white w-full rounded-t-3xl pt-6 px-6 animate-slide-up"
            style={{ paddingBottom: '80px' }}
            onClick={(e: any) => e.stopPropagation()}
          >
            <View className="w-10 h-1 bg-slate-200 rounded-full mx-auto mb-4" />
            {/* Photo area — click to expand */}
            <View
              onClick={(e: any) => { e.stopPropagation(); if (detailPost.photo) openLightbox(detailPost.photo, e) }}
              className="relative w-full rounded-2xl overflow-hidden mb-4 press-spring"
              style={{ height: '200px' }}
            >
              {detailPost.photo ? (
                <>
                  <Image src={detailPost.photo} mode="aspectFill" className="w-full" style={{ height: '200px', display: 'block' }} />
                  <View className="absolute bottom-2 left-0 right-0 flex justify-center pointer-events-none">
                    <View className="bg-black/50 px-3 py-1 rounded-full">
                      <Text className="text-white text-xs font-bold">{editPickingPhoto ? '⏳ 更换中…' : '👆 点击放大'}</Text>
                    </View>
                  </View>
                </>
              ) : (
                <View className="w-full h-full bg-gradient-to-br from-slate-100 to-slate-200 rounded-2xl flex flex-col items-center justify-center"
                  onClick={(e: any) => { e.stopPropagation(); handlePickEditPhoto() }}>
                  <Text className="text-3xl mb-1">{editPickingPhoto ? '⏳' : '📷'}</Text>
                  <Text className="text-slate-500 text-xs font-bold">{editPickingPhoto ? '正在选择…' : '点击添加照片'}</Text>
                </View>
              )}
            </View>
            <Text className="text-base font-bold text-slate-800 block mb-3 leading-relaxed">{detailPost.text}</Text>
            <Text className="text-xs text-slate-400 block mb-6">{dayjs(detailPost.createdAt).format('YYYY年MM月DD日 HH:mm')}</Text>
            <View className="flex gap-3">
              <View onClick={() => setDetailPost(null)}
                className="flex-1 bg-slate-100 text-slate-600 font-bold rounded-2xl flex items-center justify-center press-spring"
                style={{ height: '48px' }}>
                <Text>关闭</Text>
              </View>
              <View onClick={() => handleDelete(detailPost)}
                className="flex-1 bg-red-50 text-red-500 font-bold rounded-2xl flex items-center justify-center press-spring border border-red-100"
                style={{ height: '48px' }}>
                <Text>删除记录</Text>
              </View>
            </View>
          </View>
        </View>
      )}

      {LightboxOverlay}
    </View>
  )
}
