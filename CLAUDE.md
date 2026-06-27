# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

"星愿成长纪" (Sticker Growth Chronicle) is a children's habit-building and emotion-management WeChat Mini Program, built with **Taro 3.6.35 + React 18 + Zustand + Tailwind CSS**. It targets both WeChat Mini Program (weapp) and H5 (Capacitor Android WebView) from a single codebase.

The core mechanic is a **dual-track incentive system**: kids earn "磁贴" (magnets) for daily tasks and "许愿星" (star tokens) as weekly milestone rewards for bigger dreams.

## Common Commands

```bash
# Development (WeChat Mini Program) — build with watch, open dist/ in WeChat DevTools
npm run dev:weapp

# Production build (WeChat Mini Program)
npm run build:weapp

# H5 development for Capacitor Android
npm run dev:h5           # Build H5 with watch
npm run build:h5         # One-shot H5 production build

# Android Capacitor workflow
npm run android:sync     # Build H5 + copy to Capacitor Android
npm run android:run      # Sync + launch on Android device/emulator
```

There is **no linter or test runner** configured. The project has no `types/` directory despite `tsconfig.json` referencing it — types are defined inline in `src/store/useStore.ts`.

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

The persist middleware auto-syncs to `Taro.Storage`. When reading state across pages, prefer the Zustand hook `useStore()` — it re-renders subscribers on changes.

### Page Structure (Tab Bar)

Pages are registered in `src/app.config.ts` with a 5-tab bar:

| Tab | Path | Purpose |
|-----|------|---------|
| 今日 | `pages/home/index` | Task dashboard, daily/monthly toggle, mood converter, magnet moments |
| 梦想屋 | `pages/shop/index` | Reward shop + wish item CRUD with photo upload |
| 记录 | `pages/records/index` | Growth timeline with category/tag filtering |
| 勋章 | `pages/badges/index` | Badge gallery with unlock progress |
| 家长 | `pages/profile/index` | Admin: task/reward CRUD, weekly milestones, profile editing |

### Key Subsystems

#### Feedback System (Animation + Sound + Vibration)

1. **`src/store/feedback.service.ts`** — `useFeedbackStore` (separate Zustand store) controls global reward animation visibility. `FeedbackService` static class triggers multi-modal feedback.
2. **`src/components/RewardAnimation.tsx`** — Renders on `useFeedbackStore.isVisible`. Tries Lottie Canvas first (WeChat-only), falls back to CSS emoji animations. Three modes: task complete, home run, redeem.
3. **`src/utils/sound.ts`** — `SoundService` singleton using `Taro.createWebAudioContext()` for synthesized sounds.
4. **`src/utils/platform.ts`** — Provides `vibrate('light'|'medium'|'heavy')` that works on both H5 and WeChat.

#### Daily & Monthly Reset Logic

- **Daily Reset**: `checkDailyReset()` in `app.tsx` `useDidShow` resets daily task `completed`/`completedCount`. Also auto-migrates old tasks missing the `type` field.
- **Monthly Reset**: `checkMonthlyReset()` called inside `checkDailyReset()`. Resets monthly task `monthlyProgress`/`history` when the month changes.

#### Math Gate (`src/components/ui/math-gate.component.tsx`)

Parent verification dialog that generates random addition problems (sum <= 9). Used before sensitive operations: admin pages, reward redemption, magnet manual adjustment.

#### Weekly Milestone System (`src/hooks/useWeeklyMilestone.ts`)

Calculates weekly earned magnets from logs (Monday-based week) and maps them to 4 milestone tiers (20/40/60/80 magnets → 1/1/1/2 star tokens). Claim IDs include the week start date to prevent duplicate claims.

#### Badge System (`src/config/badges.config.ts`)

10 badges with philosophical themes (courage, wisdom, autonomy, justice, vitality, streak, monthly, dreamer, recorder, homerun). Auto-unlocked via `checkAndUnlockBadges()` triggered on page show.

#### Home Run (全垒打) Check

In `toggleTask()`, after incrementing a task, the store checks if all daily tasks have reached their `dailyLimit`. If so and no bonus has been awarded today, it awards +5 magnets and triggers a home-run animation.

### Component Patterns

**All components must use Taro wrappers**, not raw HTML:

```tsx
import { View as TaroView, Text as TaroText, Image as TaroImage } from '@tarojs/components'
const View = TaroView as any
const Text = TaroText as any
```

The `as any` cast is needed because Taro's component types have strict props constraints that don't always align with Tailwind's arbitrary class names.

### Dual-Platform Details

- **`lottie-miniprogram`** is WeChat-only. In H5 builds, `config/index.js` aliases it to `src/shims/lottie-miniprogram.ts`. `RewardAnimation.tsx` uses a try/catch require pattern and falls back to CSS animations.
- **H5 uses hash routing** and relative `publicPath: './'` for Capacitor Android compatibility (WebView `file://`-style URLs).
- **Taro build cache is disabled** (`cache: { enable: false }`) to ensure Tailwind class name changes are picked up.

### Config Files

- **`config/index.js`** — Taro build config: design width 750, webpack5, postcss with tailwind, weapp-tailwindcss plugin with `rem2rpx: true`, H5 aliases and hash routing.
- **`tailwind.config.js`** — Custom theme (brand colors, glass shadows, `rpx` border radii, custom animations). `preflight: false` and several core plugins disabled for mini-program compatibility.
- **`babel.config.js`** — Uses `babel-preset-taro` with React + TypeScript.
- **`project.config.json`** — WeChat DevTools project config (appid: `touristappid`).

### Sibling Project: `native-android/`

A native Android Kotlin project using Gradle + Capacitor for building the APK. The H5 Taro build output in `dist/` is synced into this project's assets. The `android/` directory at repo root is the Capacitor-generated Android project structure.

## Important Constraints

- **No native WXSS** — all styles via Tailwind utility classes in JSX
- **No HTML tags** — use Taro components only (`View`, `Text`, `Image`, `Button`, `Canvas`, `Textarea`)
- **No `px` units** — use Tailwind classes or `rpx`; the design width is 750rpx
- **No main-package Lottie assets over 200KB** — load animations via remote URL or use CSS fallback
- **No production `console.log`**
- **All clickable elements** must include `active:scale-95 transition-all duration-200`
- **Bottom pages** must add `pb-[env(safe-area-inset-bottom)]`
- **Child-friendly copy** — use playful language (e.g., "约定已生效!" not "任务已保存")
- **Double-confirmation** for deduct operations via `Taro.showModal`
- **Math Gate** required before task/reward admin pages, magnet manual adjustment, and reward reset
- **Tailwind `preflight` must stay disabled** — it breaks mini-program rendering
- **Space/divide core plugins must stay disabled** — they use unsupported CSS selectors
- **Never use Tailwind arbitrary values** like `text-[10px]` — they produce WXSS-incompatible selectors; define custom values in tailwind.config.js
