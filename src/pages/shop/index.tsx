import { View as TaroView, Text as TaroText, Button as TaroButton, Input as TaroInput, Image as TaroImage } from '@tarojs/components'
import { useState, useRef, useEffect } from 'react'
import { useStore, Reward, WishItem } from '../../store/useStore'
import classNames from 'classnames'
import Taro from '@tarojs/taro'
import { FeedbackService } from '../../store/feedback.service'
import RewardAnimation from '../../components/RewardAnimation'
import { MathGate } from '../../components/ui/math-gate.component'
import { vibrate } from '../../utils/platform'
import { backStack } from '../../utils/backStack'
import { useImageLightbox } from '../../components/lottie/ImageLightbox'

const View = TaroView as any
const Text = TaroText as any
const Button = TaroButton as any
const Input = TaroInput as any
const Image = TaroImage as any

export default function Shop() {
  const { user, rewards, wishItems, addWishItem, deleteWishItem, redeemWishItem, spendMagnets } = useStore()

  // --- tab: 0=wishes, 1=rewards ---
  const [activeTab, setActiveTab] = useState<0 | 1>(0)

  // --- wish add modal ---
  const [showAddWish, setShowAddWish] = useState(false)
  const [addWishKey, setAddWishKey] = useState(0) // force remount to reset native inputs
  const [wishPhoto, setWishPhoto] = useState<string | null>(null)
  const [wishCurrency, setWishCurrency] = useState<'magnet' | 'starToken'>('magnet')
  const [pickingPhoto, setPickingPhoto] = useState(false)

  // Refs for uncontrolled inputs — read at save time, immune to Android state loss
  const wishTitleRef = useRef<HTMLInputElement>(null)
  const wishDescRef  = useRef<HTMLInputElement>(null)
  const wishCostRef  = useRef<HTMLInputElement>(null)
  const fileInputRef = useRef<HTMLInputElement>(null) // persistent file input

  // --- redeem ---
  const [selectedReward, setSelectedReward] = useState<Reward | null>(null)
  const [selectedWish, setSelectedWish] = useState<WishItem | null>(null)
  const [showMath, setShowMath] = useState(false)
  const [redeemTarget, setRedeemTarget] = useState<'reward' | 'wish'>('reward')

  // --- wish detail ---
  const [detailWish, setDetailWish] = useState<WishItem | null>(null)

  // Image lightbox
  const { open: openLightbox, LightboxOverlay } = useImageLightbox()

  // Direct file-input handler — bypasses Taro.chooseImage which loses its listener
  // when the Android gallery intent suspends the WebView
  const handlePickWishPhoto = () => { vibrate('light'); fileInputRef.current?.click() }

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
      setWishPhoto(b64)
      vibrate('medium')
      setTimeout(() => Taro.showToast({ title: '📷 照片已添加！', icon: 'none', duration: 2000 }), 100)
    } catch {
      Taro.showToast({ title: '照片处理失败', icon: 'none' })
    } finally {
      setPickingPhoto(false)
      if (fileInputRef.current) fileInputRef.current.value = '' // allow re-select same file
    }
  }

  const resetWishDraft = () => {
    setWishPhoto(null)
    setWishCurrency('magnet')
  }

  const openAddWish = () => {
    resetWishDraft()
    setAddWishKey(k => k + 1) // remount modal to clear native inputs
    setShowAddWish(true)
  }

  const saveWish = () => {
    // Read directly from DOM refs — immune to Android state loss during photo pick
    const title = (wishTitleRef.current?.value ?? '').trim()
    const desc  = (wishDescRef.current?.value ?? '').trim()
    const cost  = parseInt(wishCostRef.current?.value ?? '')
    if (!title) { vibrate('heavy'); Taro.showToast({ title: '请填写心愿名称', icon: 'none' }); return }
    if (!cost || cost < 1) { vibrate('heavy'); Taro.showToast({ title: '请设置兑换数量', icon: 'none' }); return }
    addWishItem({ title, description: desc || undefined, photo: wishPhoto || undefined, costAmount: cost, currencyType: wishCurrency })
    vibrate('medium')
    Taro.showToast({ title: '✨ 心愿已加入！', icon: 'none', duration: 2000 })
    setShowAddWish(false); resetWishDraft()
  }

  const initiateRewardRedeem = (reward: Reward) => { vibrate('light'); setSelectedReward(reward); setRedeemTarget('reward'); setShowMath(false) }
  const initiateWishRedeem = (wish: WishItem) => { vibrate('light'); setSelectedWish(wish); setDetailWish(null); setRedeemTarget('wish'); setShowMath(false) }

  // Back-gesture: close modals in reverse-open order
  useEffect(() => {
    if (!showAddWish) return
    return backStack.push(() => { setShowAddWish(false); resetWishDraft() })
  }, [showAddWish])
  useEffect(() => {
    if (!detailWish) return
    return backStack.push(() => setDetailWish(null))
  }, [detailWish])
  useEffect(() => {
    if (!selectedReward) return
    return backStack.push(() => { setSelectedReward(null); setShowMath(false) })
  }, [selectedReward])
  useEffect(() => {
    if (!selectedWish) return
    return backStack.push(() => { setSelectedWish(null); setShowMath(false) })
  }, [selectedWish])

  const handleMathSuccess = () => {
    if (redeemTarget === 'reward' && selectedReward) {
      const ok = spendMagnets(selectedReward.cost, `兑换: ${selectedReward.title}`)
      if (ok) { setSelectedReward(null); setShowMath(false); FeedbackService.showRedeemSuccess() }
      else Taro.showToast({ title: '磁贴不足', icon: 'error' })
    } else if (redeemTarget === 'wish' && selectedWish) {
      const ok = redeemWishItem(selectedWish.id)
      if (ok) { setSelectedWish(null); setShowMath(false); FeedbackService.showRedeemSuccess() }
      else Taro.showToast({ title: '余额不足', icon: 'error' })
    }
  }

  const handleDeleteWish = (wish: WishItem) => {
    Taro.showModal({
      title: '删除心愿', content: `确定删除「${wish.title}」吗？`,
      confirmText: '删除', confirmColor: '#ef4444', cancelText: '取消',
      success: (res) => { if (res.confirm) { deleteWishItem(wish.id); setDetailWish(null) } }
    })
  }

  const activeWishes = wishItems.filter(w => w.status === 'active')
  const redeemedWishes = wishItems.filter(w => w.status === 'redeemed')

  return (
    <View className="min-h-screen bg-gradient-to-b from-amber-50 to-orange-50 font-sans pb-32">
      <RewardAnimation />

      {/* Balance bar */}
      <View className="sticky top-0 z-20 px-4 pt-4 pb-3 bg-amber-50/90 backdrop-blur-sm">
        <View className="flex gap-2">
          <View className="flex-1 bg-gradient-to-r from-indigo-400 to-purple-500 rounded-2xl px-4 py-3 flex items-center justify-between shadow-md shadow-indigo-200 text-white">
            <Text className="text-xs font-bold">🧲 磁贴</Text>
            <Text className="text-xl font-black">{user.magnets}</Text>
          </View>
          <View className="flex-1 bg-gradient-to-r from-amber-400 to-orange-400 rounded-2xl px-4 py-3 flex items-center justify-between shadow-md shadow-amber-200 text-white active:scale-98 transition-all"
            onClick={() => { Taro.setStorageSync('pendingProfileMode', 'stars'); Taro.switchTab({ url: '/pages/profile/index' }) }}>
            <Text className="text-xs font-bold">⭐ 许愿星</Text>
            <Text className="text-xl font-black">{user.starTokens || 0}</Text>
          </View>
        </View>
      </View>

      <View className="px-4 pt-4">
        {/* Tab switcher */}
        <View className="flex gap-2 mb-4 bg-white/60 backdrop-blur-md rounded-2xl p-1">
          <View
            onClick={() => { vibrate('light'); setActiveTab(0) }}
            className={classNames('flex-1 rounded-xl py-2.5 text-center text-sm font-bold transition-all active:scale-95',
              activeTab === 0 ? 'bg-gradient-to-r from-amber-400 to-orange-500 text-white shadow-md shadow-amber-200' : 'text-slate-500')}>
            <Text>⭐ 心愿卡</Text>
          </View>
          <View
            onClick={() => { vibrate('light'); setActiveTab(1) }}
            className={classNames('flex-1 rounded-xl py-2.5 text-center text-sm font-bold transition-all active:scale-95',
              activeTab === 1 ? 'bg-gradient-to-r from-amber-400 to-orange-500 text-white shadow-md shadow-amber-200' : 'text-slate-500')}>
            <Text>🎁 奖励商店</Text>
          </View>
        </View>

        {activeTab === 0 ? (
          <>
            {/* ---- 心愿卡片区 ---- */}
            {activeWishes.length === 0 ? (
              <View onClick={() => { vibrate('light'); openAddWish() }}
                className="w-full bg-white border-2 border-dashed border-indigo-200 rounded-3xl flex flex-col items-center justify-center py-8 mb-5 press-spring">
                <Text className="text-5xl mb-3">✨</Text>
                <Text className="text-slate-500 text-sm font-bold">拍下孩子的心愿</Text>
                <Text className="text-slate-400 text-xs mt-1">照片 + 兑换条件 → 加入梦想屋</Text>
              </View>
            ) : (
              <View className="grid grid-cols-2 gap-3 mb-5">
                {activeWishes.map((wish, i) => {
                  const balance = wish.currencyType === 'magnet' ? user.magnets : (user.starTokens || 0)
                  const canAfford = balance >= wish.costAmount
                  const pct = Math.min(100, Math.round((balance / wish.costAmount) * 100))
                  return (
                    <View key={wish.id} onClick={() => { vibrate('light'); setDetailWish(wish) }}
                      className={`bg-card backdrop-blur-md rounded-3xl shadow-glass border border-white/20 overflow-hidden card-interactive animate-card-enter stagger-${(i % 6) + 1}`}>
                      {wish.photo ? (
                        <Image src={wish.photo} mode="aspectFill" className="w-full" style={{ height: '120px', display: 'block' }} />
                      ) : (
                        <View className="w-full flex items-center justify-center bg-gradient-to-br from-purple-100 to-indigo-100" style={{ height: '120px' }}>
                          <Text className="text-5xl">💭</Text>
                        </View>
                      )}
                      <View className="p-3">
                        <Text className="font-bold text-slate-800 text-sm block mb-1 truncate">{wish.title}</Text>
                        <View className="flex items-center justify-between mb-2">
                          <Text className="text-xs text-slate-500">{wish.currencyType === 'magnet' ? '🧲' : '⭐'} {wish.costAmount}</Text>
                          <Text className="text-xs text-indigo-500 font-bold">{pct}%</Text>
                        </View>
                        <View className="w-full bg-slate-100 h-1.5 rounded-full overflow-hidden mb-2">
                          <View className={classNames('h-full rounded-full transition-all', canAfford ? 'bg-emerald-400' : 'bg-indigo-400')} style={{ width: `${pct}%` }} />
                        </View>
                        <Button onClick={(e: any) => { e.stopPropagation(); if (canAfford) initiateWishRedeem(wish) }}
                          disabled={!canAfford}
                          className={classNames('w-full py-1.5 rounded-xl font-bold text-xs m-0',
                            canAfford ? 'bg-indigo-500 text-white shadow-sm shadow-indigo-200' : 'bg-slate-100 text-slate-400')}>
                          <Text>{canAfford ? '🎉 立即实现' : `差 ${wish.costAmount - balance}`}</Text>
                        </Button>
                      </View>
                    </View>
                  )
                })}
              </View>
            )}

            {/* Redeemed archive */}
            {redeemedWishes.length > 0 && (
              <View className="mb-5">
                <Text className="text-xs font-bold text-slate-400 uppercase tracking-widest mb-2 block">✅ 已实现心愿</Text>
                <View className="grid grid-cols-3 gap-2">
                  {redeemedWishes.map(wish => (
                    <View key={wish.id} onClick={() => setDetailWish(wish)} className="relative rounded-2xl overflow-hidden active:scale-95 transition-all">
                      {wish.photo ? (
                        <Image src={wish.photo} mode="aspectFill" className="w-full rounded-2xl" style={{ height: '80px' }} />
                      ) : (
                        <View className="w-full rounded-2xl bg-gradient-to-br from-emerald-100 to-teal-100 flex items-center justify-center" style={{ height: '80px' }}>
                          <Text className="text-3xl">⭐</Text>
                        </View>
                      )}
                      <View className="absolute inset-0 bg-emerald-900/30 rounded-2xl flex items-end p-1.5">
                        <Text className="text-[10px] font-bold text-white leading-tight">{wish.title}</Text>
                      </View>
                      <View className="absolute top-1 right-1 bg-emerald-400 rounded-full w-5 h-5 flex items-center justify-center">
                        <Text className="text-[10px] text-white font-bold">✓</Text>
                      </View>
                    </View>
                  ))}
                </View>
              </View>
            )}
          </>
        ) : (
          <>
            {/* ---- 即时奖励 ---- */}
            <View className="grid grid-cols-2 gap-3">
              {rewards.length === 0 ? (
                <View onClick={() => { vibrate('light'); Taro.switchTab({ url: '/pages/profile/index' }) }}
                  className="col-span-2 w-full bg-white border-2 border-dashed border-amber-200 rounded-3xl flex flex-col items-center justify-center py-8 press-spring">
                  <Text className="text-5xl mb-3">🎁</Text>
                  <Text className="text-slate-500 text-sm font-bold">还没有奖励</Text>
                  <Text className="text-slate-400 text-xs mt-1">去家长中心上新奖励吧</Text>
                </View>
              ) : rewards.map((reward, i) => {
                const canAfford = user.magnets >= reward.cost
                return (
                  <View key={reward.id} className={`bg-card backdrop-blur-md p-4 rounded-3xl shadow-glass border border-white/20 flex flex-col items-center text-center relative overflow-hidden animate-card-enter stagger-${(i % 6) + 1}`}>
                    <View className="absolute top-3 right-3 px-2 py-0.5 rounded-lg text-xs font-bold bg-blue-50 text-blue-600 border border-blue-100">{reward.cost} 🧲</View>
                    <View className="absolute bottom-0 left-0 right-0 h-1 bg-slate-100">
                      <View className="h-full bg-gradient-to-r from-blue-400 to-indigo-500" style={{ width: `${Math.min(100, (user.magnets / reward.cost) * 100)}%` }} />
                    </View>
                    <View className="w-14 h-14 bg-slate-50 rounded-full flex items-center justify-center text-4xl mb-3 mt-3 shadow-inner"><Text>{reward.icon}</Text></View>
                    <Text className="font-bold text-slate-800 text-sm mb-1 block">{reward.title}</Text>
                    <Text className="text-xs text-slate-400 mb-3 block">{reward.description}</Text>
                    <Button onClick={() => initiateRewardRedeem(reward)} disabled={!canAfford}
                      className={classNames('w-full py-2 rounded-xl font-bold text-xs m-0',
                        canAfford ? 'bg-indigo-500 text-white shadow-md shadow-indigo-200' : 'bg-slate-100 text-slate-400')}>
                      <Text>{canAfford ? '立即兑换' : `差 ${reward.cost - user.magnets}`}</Text>
                    </Button>
                  </View>
                )
              })}
              {/* Star magic card */}
              <View className="bg-gradient-to-br from-amber-300 to-orange-400 p-4 rounded-3xl shadow-sm border border-yellow-200 flex flex-col items-center text-center relative overflow-hidden">
                <View className="absolute top-0 right-0 w-20 h-20 bg-white/20 rounded-full blur-xl" />
                <View className="w-14 h-14 bg-white/30 rounded-full flex items-center justify-center text-4xl mb-3 mt-2 animate-bounce"><Text>⭐</Text></View>
                <Text className="font-bold text-white text-sm mb-1 block">许愿星魔法</Text>
                <Text className="text-yellow-50 text-xs mb-3 block">立刻满足一个心愿！</Text>
                <Button onClick={() => { Taro.setStorageSync('pendingProfileMode', 'stars'); Taro.switchTab({ url: '/pages/profile/index' }) }}
                  className="w-full bg-white text-orange-500 py-2 rounded-xl font-bold text-xs m-0 shadow-sm">
                  <Text>使用 1 ⭐</Text>
                </Button>
              </View>
            </View>
          </>
        )}
      </View>

      {/* FAB: add wish (only in wishes tab) */}
      {activeTab === 0 && (
        <View
          onClick={() => { vibrate('light'); openAddWish() }}
          className="fixed right-5 bottom-24 w-14 h-14 rounded-full bg-gradient-to-br from-amber-400 to-orange-500 flex items-center justify-center shadow-lg shadow-amber-300 active:scale-90 transition-all z-30">
          <Text className="text-white text-3xl font-light" style={{ lineHeight: '32px' }}>+</Text>
        </View>
      )}

      {/* Persistent file input outside modal — survives WebView suspend/resume cycle */}
      <input
        ref={fileInputRef}
        type="file"
        accept="image/*"
        style={{ display: 'none', position: 'fixed' }}
        onChange={handleFileSelect}
      />

      {/* Add Wish Modal */}
      {showAddWish && (
        <View key={addWishKey} className="fixed inset-0 z-50 flex items-end justify-center animate-fade-in" onClick={() => setShowAddWish(false)}>
          <View className="absolute inset-0 bg-slate-900/50" />
          <View className="relative bg-white w-full rounded-t-3xl shadow-2xl animate-slide-up flex flex-col" style={{ maxHeight: '88vh' }} onClick={(e: any) => e.stopPropagation()}>
            <View className="overflow-y-auto px-6 pt-6 pb-2 flex-1">
              <View className="w-10 h-1 bg-slate-200 rounded-full mx-auto mb-5" />
              <Text className="text-lg font-bold text-slate-800 block mb-4">💭 加入心愿</Text>
              <View onClick={handlePickWishPhoto}
                className={classNames('relative w-full rounded-2xl border-2 border-dashed flex flex-col items-center justify-center mb-4 press-spring overflow-hidden',
                  wishPhoto ? 'border-transparent shadow-md' : 'border-indigo-300 bg-gradient-to-br from-indigo-50/50 to-purple-50/50')}
                style={{ height: '160px' }}>
                {wishPhoto ? (
                  <>
                    <Image src={wishPhoto} mode="aspectFill" className="w-full rounded-2xl" style={{ height: '160px', display: 'block' }} />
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
                    <Text className="text-slate-600 text-sm font-bold">{pickingPhoto ? '正在选择…' : '点击添加心愿照片'}</Text>
                    <Text className="text-slate-400 text-xs mt-1">拍下心仪的玩具、地点、体验</Text>
                  </>
                )}
              </View>
              {wishPhoto && (
                <View className="mb-4 text-center">
                  <View className="inline-block text-xs text-red-400 bg-red-50 px-3 py-1.5 rounded-full border border-red-100 press-spring" onClick={(e: any) => { e.stopPropagation(); setWishPhoto(null) }}>
                    <Text>✕ 删除照片</Text>
                  </View>
                </View>
              )}
              <Text className="text-xs font-bold text-slate-500 mb-1.5 block">心愿名称 *</Text>
              <input
                ref={wishTitleRef}
                type="text"
                className="w-full bg-slate-50 rounded-2xl px-4 py-3 text-sm text-slate-800 border border-slate-200 mb-3 block"
                style={{ outline: 'none', boxSizing: 'border-box', WebkitAppearance: 'none' }}
                placeholder="心愿叫什么名字？"
                maxLength={30}
              />
              <Text className="text-xs font-bold text-slate-500 mb-1.5 block">备注（可选）</Text>
              <input
                ref={wishDescRef}
                type="text"
                className="w-full bg-slate-50 rounded-2xl px-4 py-3 text-sm text-slate-800 border border-slate-200 mb-4 block"
                style={{ outline: 'none', boxSizing: 'border-box', WebkitAppearance: 'none' }}
                placeholder="如店名、尺寸、颜色…"
                maxLength={50}
              />
              <Text className="text-xs font-bold text-slate-500 mb-2 block">兑换方式</Text>
              <View className="flex gap-2 mb-4">
                {(['magnet', 'starToken'] as const).map(type => (
                  <View key={type} onClick={() => setWishCurrency(type)}
                    className={classNames('flex-1 rounded-2xl border font-bold text-sm text-center transition-all active:scale-95 flex items-center justify-center',
                      wishCurrency === type ? 'bg-indigo-500 text-white border-indigo-500 shadow-sm' : 'bg-white text-slate-600 border-slate-200')}
                    style={{ height: '44px' }}>
                    <Text>{type === 'magnet' ? '🧲 磁贴' : '⭐ 许愿星'}</Text>
                  </View>
                ))}
              </View>
              <Text className="text-xs font-bold text-slate-500 mb-1.5 block">需要多少{wishCurrency === 'magnet' ? '磁贴' : '许愿星'}？ *</Text>
              <input
                ref={wishCostRef}
                type="number"
                inputMode="numeric"
                className="w-full bg-slate-50 rounded-2xl px-4 py-3 text-sm text-slate-800 border border-slate-200 mb-2 block"
                style={{ outline: 'none', boxSizing: 'border-box', WebkitAppearance: 'none' }}
                placeholder={wishCurrency === 'magnet' ? '如：50' : '如：2'}
              />
            </View>
            {/* Sticky footer — 80px bottom padding clears Samsung software nav bar */}
            <View className="px-6 pt-4 bg-white border-t border-slate-100 flex gap-3" style={{ paddingBottom: '80px' }}>
              <View onClick={() => { setShowAddWish(false); resetWishDraft() }}
                className="flex-1 bg-slate-100 text-slate-600 font-bold rounded-2xl flex items-center justify-center press-spring"
                style={{ height: '48px' }}>
                <Text>取消</Text>
              </View>
              <View onClick={saveWish}
                className="flex-[2] bg-gradient-to-r from-indigo-500 to-purple-500 text-white font-bold rounded-2xl flex items-center justify-center press-spring shadow-md shadow-indigo-200"
                style={{ height: '48px' }}>
                <Text>✨ 加入梦想屋</Text>
              </View>
            </View>
          </View>
        </View>
      )}

      {/* Reward confirm */}
      {selectedReward && !showMath && redeemTarget === 'reward' && (
        <View className="fixed inset-0 z-50 flex items-center justify-center animate-fade-in p-6" onClick={() => setSelectedReward(null)}>
          <View className="absolute inset-0 bg-slate-900/60" />
          <View className="relative bg-white w-full max-w-sm rounded-3xl p-6 shadow-2xl text-center animate-scale-in" onClick={(e: any) => e.stopPropagation()}>
            <View className="text-6xl mb-4 w-20 h-20 bg-indigo-50 rounded-full flex items-center justify-center mx-auto"><Text>{selectedReward.icon}</Text></View>
            <Text className="text-lg font-bold text-slate-800 mb-2 block">确认兑换 {selectedReward.title}？</Text>
            <Text className="text-slate-500 text-sm mb-6 block">消耗 <Text className="font-bold text-indigo-600">{selectedReward.cost} 磁贴</Text></Text>
            <View className="flex gap-3 mb-3">
              <View onClick={() => setSelectedReward(null)} className="flex-1 bg-slate-100 text-slate-600 font-bold rounded-2xl flex items-center justify-center press-spring" style={{ height: '48px' }}><Text>再想想</Text></View>
              <View onClick={() => setShowMath(true)} className="flex-1 bg-indigo-500 text-white font-bold rounded-2xl flex items-center justify-center press-spring shadow-lg shadow-indigo-200" style={{ height: '48px' }}><Text>确认兑换</Text></View>
            </View>
            <Text className="text-xs text-orange-400 bg-orange-50 inline-block px-4 py-1.5 rounded-full border border-orange-100">🔒 需家长验证</Text>
          </View>
        </View>
      )}

      {/* Wish confirm */}
      {selectedWish && !showMath && redeemTarget === 'wish' && (
        <View className="fixed inset-0 z-50 flex items-center justify-center animate-fade-in p-6" onClick={() => setSelectedWish(null)}>
          <View className="absolute inset-0 bg-slate-900/60" />
          <View className="relative bg-white w-full max-w-sm rounded-3xl p-6 shadow-2xl text-center animate-scale-in" onClick={(e: any) => e.stopPropagation()}>
            {selectedWish.photo ? (
              <Image src={selectedWish.photo} mode="aspectFill" className="w-24 h-24 rounded-2xl mx-auto mb-4" />
            ) : <View className="w-20 h-20 bg-purple-50 rounded-full flex items-center justify-center mx-auto mb-4"><Text className="text-4xl">💭</Text></View>}
            <Text className="text-lg font-bold text-slate-800 mb-2 block">🎉 实现「{selectedWish.title}」？</Text>
            <Text className="text-slate-500 text-sm mb-6 block">消耗 <Text className="font-bold text-indigo-600">{selectedWish.costAmount} {selectedWish.currencyType === 'magnet' ? '磁贴 🧲' : '许愿星 ⭐'}</Text></Text>
            <View className="flex gap-3 mb-3">
              <View onClick={() => setSelectedWish(null)} className="flex-1 bg-slate-100 text-slate-600 font-bold rounded-2xl flex items-center justify-center press-spring" style={{ height: '48px' }}><Text>再等等</Text></View>
              <View onClick={() => setShowMath(true)} className="flex-1 bg-indigo-500 text-white font-bold rounded-2xl flex items-center justify-center press-spring shadow-lg shadow-indigo-200" style={{ height: '48px' }}><Text>心愿成真！</Text></View>
            </View>
            <Text className="text-xs text-orange-400 bg-orange-50 inline-block px-4 py-1.5 rounded-full border border-orange-100">🔒 需家长验证</Text>
          </View>
        </View>
      )}

      {/* Wish detail */}
      {detailWish && !selectedWish && (
        <View className="fixed inset-0 z-50 flex items-end justify-center animate-fade-in" onClick={() => setDetailWish(null)}>
          <View className="absolute inset-0 bg-slate-900/50" />
          <View className="relative bg-white w-full rounded-t-3xl pt-6 px-6 animate-slide-up" style={{ paddingBottom: '80px' }} onClick={(e: any) => e.stopPropagation()}>
            <View className="w-10 h-1 bg-slate-200 rounded-full mx-auto mb-4" />
            {detailWish.photo && (
              <View
                onClick={(e: any) => { e.stopPropagation(); openLightbox(detailWish.photo!, e) }}
                className="w-full rounded-2xl mb-4 shadow-sm overflow-hidden active:scale-[0.98] transition-transform duration-200"
                style={{ height: '180px' }}
              >
                <Image src={detailWish.photo} mode="aspectFill" className="w-full" style={{ height: '180px', display: 'block' }} />
              </View>
            )}
            <Text className="text-lg font-bold text-slate-800 block mb-1">{detailWish.title}</Text>
            {detailWish.description && <Text className="text-slate-500 text-sm block mb-2">{detailWish.description}</Text>}
            <Text className="text-sm text-indigo-600 font-bold block mb-5">
              目标：{detailWish.costAmount} {detailWish.currencyType === 'magnet' ? '磁贴 🧲' : '许愿星 ⭐'}
              {detailWish.status === 'redeemed' && '  ✅ 已实现！'}
            </Text>
            <View className="flex gap-3">
              <View onClick={() => setDetailWish(null)}
                className="flex-1 bg-slate-100 text-slate-600 font-bold rounded-2xl flex items-center justify-center press-spring"
                style={{ height: '48px' }}>
                <Text>关闭</Text>
              </View>
              {detailWish.status === 'active' && (() => {
                const bal = detailWish.currencyType === 'magnet' ? user.magnets : (user.starTokens || 0)
                return bal >= detailWish.costAmount
                  ? <View onClick={() => initiateWishRedeem(detailWish)}
                      className="flex-1 bg-indigo-500 text-white font-bold rounded-2xl flex items-center justify-center press-spring shadow-md shadow-indigo-200"
                      style={{ height: '48px' }}>
                      <Text>🎉 实现心愿</Text>
                    </View>
                  : <View onClick={() => handleDeleteWish(detailWish)}
                      className="flex-1 bg-red-50 text-red-500 font-bold rounded-2xl flex items-center justify-center press-spring border border-red-100"
                      style={{ height: '48px' }}>
                      <Text>删除心愿</Text>
                    </View>
              })()}
              {detailWish.status === 'redeemed' && (
                <View onClick={() => handleDeleteWish(detailWish)}
                  className="flex-1 bg-red-50 text-red-500 font-bold rounded-2xl flex items-center justify-center press-spring border border-red-100"
                  style={{ height: '48px' }}>
                  <Text>删除</Text>
                </View>
              )}
            </View>
          </View>
        </View>
      )}

      <MathGate isOpen={showMath} onClose={() => { setShowMath(false); setSelectedReward(null); setSelectedWish(null) }} onSuccess={handleMathSuccess} />
      {LightboxOverlay}
    </View>
  )
}


