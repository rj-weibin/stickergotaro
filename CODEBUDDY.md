# CODEBUDDY.md

This file provides guidance to CodeBuddy Code when working with code in this repository.

## Project Overview

"磁贴成长纪" (Sticker Growth Chronicle) is a children's habit-building and emotion-management WeChat Mini Program, built with **Taro 3.6 + React 18 + Zustand + Tailwind CSS**. It targets both WeChat Mini Program (weapp) and H5 (Capacitor/Android) platforms from a single codebase.

The core mechanic is a **dual-track incentive system**: kids earn "磁贴" (magnets) for daily tasks and "许愿星" (star tokens) as weekly milestone rewards for bigger dreams.

## Common Commands

```bash
# Development (WeChat Mini Program)
npm run dev:weapp       # Build with watch mode, open dist/ in WeChat DevTools

# Production build (WeChat Mini Program)
npm run build:weapp

# H5 development / Capacitor Android
npm run dev:h5           # Build H5 with watch
npm run android:sync     # Copy H5 build to Capacitor Android
npm run android:run      # Sync + launch on Android device/emulator
```

There is **no linter or test runner** configured in `package.json`. The project has no `types/` directory despite `tsconfig.json` referencing it — types are defined inline in `src/store/useStore.ts`.

## Architecture

### Single Zustand Store (`src/store/useStore.ts`)

All application state lives in one Zustand store created with the `persist` middleware, backed by `Taro.getStorageSync` / `Taro.setStorageSync`. The store key is `'magnet-storage'`.

Key state slices:
- **`user`** — magnets, starTokens, streak, homeRuns, unlockedBadges, claimedMilestones
- **`tasks`** — dual-type tasks (`'daily'` | `'monthly'`), each with rewards, limits, progress tracking
- **`rewards`** — redeemable rewards with `currencyType` (`'magnet'` | `'starToken'`)
- **`logs`** — transaction history (earn/spend/bonus/mood/penalty/magnet-moment)
- **`wishItems`** — wish card items with photo support and redeem flow
- **`timelinePosts`** — growth records with category/tags/photo

Every mutation uses `set(state => ({ ...state, ... }))` path updates. Never replace the whole state object.

### Page Structure (Tab Bar)

Pages are registered in `src/app.config.ts` with a 5-tab bar:

| Tab | Path | Purpose |
|-----|------|---------|
| 今日 | `pages/home/index` | Task dashboard, daily/monthly task toggle, mood converter, moments |
| 梦想屋 | `pages/shop/index` | Reward shop + wish management |
| 记录 | `pages/records/index` | Growth timeline/records |
| 勋章 | `pages/badges/index` | Badge gallery |
| 家长 | `pages/profile/index` | Admin: task/reward CRUD, weekly milestones, profile editing |

### Feedback System (Animation + Sound + Vibration)

Three layers work together:

1. **`src/store/feedback.service.ts`** — `useFeedbackStore` (separate Zustand store) controls global reward animation visibility. `FeedbackService` static class triggers multi-modal feedback (vibration, sound, animation).
2. **`src/components/RewardAnimation.tsx`** — Renders on `useFeedbackStore.isVisible`. Tries Lottie Canvas first (WeChat-only), falls back to CSS emoji animations. Three modes: task complete, home run, redeem.
3. **`src/utils/sound.ts`** — `SoundService` singleton using `Taro.createWebAudioContext()` for synthesized sounds (earn: coin sweep, spend: dual-tone, fanfare: C-E-G-C arpeggio, chime: slow sine rise).

Platform abstraction in `src/utils/platform.ts` provides `vibrate('light'|'medium'|'heavy')` that works on both H5 (navigator.vibrate) and WeChat (Taro.vibrateShort).

### Component Patterns

**All components must use Taro wrappers**, not raw HTML. The established pattern:

```tsx
import { View as TaroView, Text as TaroText, Image as TaroImage } from '@tarojs/components'
const View = TaroView as any
const Text = TaroText as any
```

**Math Gate** (`src/components/ui/math-gate.component.tsx`) — Parent verification dialog that generates random addition problems (sum <= 9). Used before sensitive operations (admin pages, reward redemption).

**Badge System** (`src/config/badges.config.ts`) — Defines 10 badges with philosophical themes (courage, wisdom, autonomy, justice, vitality, streak, monthly, dreamer, recorder, homerun). Auto-unlocked via `checkAndUnlockBadges()` in the main store.

### Reset Logic (Critical)

- **Daily Reset**: `checkDailyReset()` in `app.tsx` `useDidShow` resets daily task `completed`/`completedCount`. Also auto-migrates old tasks missing the `type` field.
- **Monthly Reset**: `checkMonthlyReset()` called inside `checkDailyReset()`. Resets monthly task `monthlyProgress`/`history` when the month changes.

### Weekly Milestone System

`src/hooks/useWeeklyMilestone.ts` calculates weekly earned magnets from logs (Monday-based week) and maps them to 4 milestone tiers (20/40/60/80 magnets → 1/1/1/2 star tokens). Claim IDs include the week start date to prevent duplicate claims.

## Tailwind CSS Configuration

**Critical for WeChat Mini Program**: Tailwind `preflight` is **disabled** in the config because it breaks mini program rendering. `space`, `divideColor`, `divideWidth`, `divideOpacity` core plugins are also disabled.

The design uses custom theme extensions:
- Colors: `brand-{primary,secondary,accent}` (indigo/purple/pink), `bg-{main,card,blue,pink,yellow,green}`, `text-{main,sub}`
- Border radius: `3xl` = `40rpx`, `2xl` = `32rpx` (rpx is the design unit based on 750px artboard)
- Custom animations: `magnet-bounce`, `pop-in`, `float`, `burst-out`, `spin-slow`, `suck-in`, `gift-open`, `fade-in`, `progress`

**Use `rpx` units**, not `px`. The design width is 750rpx. Tailwind classes handle the conversion via `weapp-tailwindcss` webpack plugin with `rem2rpx: true`.

CSS utility classes are defined in `src/app.css` for modal animations (`fade-in`, `slide-up`, `scale-in`, `bounce-in`) and interaction effects (`press-spring`, `card-interactive`, `btn-press`).

## Important Constraints

- **No native WXSS** — all styles via Tailwind utility classes in JSX
- **No HTML tags** — use Taro components only (`View`, `Text`, `Image`, `Button`, `Canvas`, `Textarea`)
- **No `px` units** — use Tailwind classes or `rpx`
- **No main-package Lottie assets over 200KB** — load animations via remote URL or use CSS fallback
- **No production `console.log`**
- **All clickable elements** must include `active:scale-95 transition-all duration-200`
- **Bottom pages** must add `pb-[env(safe-area-inset-bottom)]`
- **Child-friendly copy** — use playful language (e.g., "约定已生效!" not "任务已保存")
- **Double-confirmation** for deduct operations via `Taro.showModal`
- **Math Gate** required before task/reward admin pages, magnet manual adjustment, and reward reset

## Dual-Platform Details

- `lottie-miniprogram` is WeChat-only. In H5 builds, `config/index.js` aliases it to `src/shims/lottie-miniprogram.ts`. `RewardAnimation.tsx` uses a try/catch require pattern and falls back to CSS animations.
- H5 uses hash routing and relative `publicPath: './'` for Capacitor Android compatibility.
- Taro build cache is **disabled** (`cache: { enable: false }`) to ensure Tailwind class name changes are picked up.
