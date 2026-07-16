# Lottie 动画大改造 — 设计文档

**日期**: 2026-06-28
**目标**: 以 Lottie web 为主，Android/H5 端全面升级趣味动效
**风格**: Q版小怪兽 (圆润可爱，继承 smoothymon 风格)

---

## 一、作用域

四个子系统，按优先级排：

| # | 子系统 | 动画方案 | 复杂度 |
|---|--------|---------|--------|
| 1 | 任务精灵图标 | Lottie (idle loop + 点击 burst) | 中 |
| 2 | 扭蛋激励系统 | Lottie (胶囊掉落 → 摇晃 → 开箱) | 高 |
| 3 | 心情转换魔法 | Lottie (灰色 → 彩色渐变转变) | 中 |
| 4 | 图片点击展开 | CSS transform (shared-element 缩放) | 低 |

---

## 二、任务精灵图标

### 现状
- 任务卡片左侧是静态 emoji（🍚🛁🧸🎒🌙📚🏃📖🏀）
- 完成任务后走全屏 RewardAnimation，卡片本身无变化

### 目标
- 每个 active 任务旁有一个小怪兽 Lottie idle 动画（40×40px 容器）
- 点击完成时小怪兽播放一次 burst/jump 动画
- 未完成的卡片小怪兽微微浮动，完成的卡片小怪兽"睡着了"

### Lottie 资产
- `task_monster_meal.json` — 吃饭小怪兽（围兜 + 勺子）
- `task_monster_bath.json` — 洗澡小怪兽（泡泡 + 浴帽）
- `task_monster_tidy.json` — 收纳小怪兽（拿玩具箱）
- `task_monster_school.json` — 守时小怪兽（背书包 + 闹钟）
- `task_monster_sleep.json` — 作息小怪兽（月亮 + 被子）
- 每个动画包含：`idle` (loop) + `burst` (play once) 两个状态，或分两个文件

### 技术方案
- 新建 `src/components/TaskSprite.tsx` — 基于 MascotLottie 模式的小型 Lottie 组件
- idle 时 `loop: true`，点击时通过 ref 切换到 burst 动画
- H5 端：先用 emoji + CSS animate-float 作为 idle，后续替换

### 集成点
- `src/pages/home/index.tsx` — 替换任务卡片中的静态 emoji
- 每个任务映射到对应的 Lottie JSON

---

## 三、扭蛋激励系统

### 现状
- 15% 暴击机制是纯随机的，用户无感知
- 没有随机奖励的"仪式感"

### 目标
- 首页新增"每日扭蛋"入口（胶囊机 SVG 外壳 + Lottie 内部动画）
- 每天首次进入首页时扭蛋机闪烁提示"可以扭了！"
- 点击 → 蛋掉落 → 摇晃 → 裂开 → 光效 → 显示奖励（暴击 2× / 普通 +1 / 稀有 +5）
- 扭完后冷却 24 小时（第二天重置）

### Lottie 资产
- `gacha_machine_idle.json` — 扭蛋机待机（微微发光呼吸）
- `gacha_drop.json` — 蛋掉落 + 摇晃 + 裂开（约 2-3 秒完整序列）

### 奖励概率
- 60%: +1 磁贴（普通蛋）
- 25%: +2 磁贴（银色蛋）
- 10%: +3 磁贴（金色蛋）
- 5%: +5 磁贴 + 特效（彩虹蛋）

### 技术方案
- 新建 `src/components/GachaMachine.tsx`
- 新建 `src/components/GachaResult.tsx` — 开蛋结果弹窗
- 当日是否已扭存 `user.lastGachaDate`（复用 daily reset 逻辑）
- 扭蛋结果走 `addMagnets()`，打 `gacha` 类型 log

### 集成点
- 首页磁贴余额卡片旁边放扭蛋机入口
- 奖励商店也可放一个"许愿星扭蛋"（消耗 2 星扭一次更高级的）

---

## 四、心情转换魔法

### 现状
- 心情转换是底部弹窗选情绪 → +2 磁贴 → toast
- 过程偏功能性，缺"魔法感"

### 目标
- 点击"心情转换"展开一个全屏魔法界面
- 中央一个灰色/阴郁的小怪兽，周围有暗色粒子
- 孩子选择"我准备好了" → 小怪兽从灰色渐变为彩色 → 周围粒子变成星星/花朵 → 磁贴飞入
- 配合振动 + 音效（已有 soundService.playChime）

### Lottie 资产
- `mood_transform.json` — 灰色小怪兽 → 彩色转变（约 2 秒序列，loop: false）

### 技术方案
- 改造现有 mood 弹窗 → 变成全屏 Lottie 动画 + 文案引导
- 复用 RewardAnimation 的 overlay 模式

### 集成点
- `src/pages/home/index.tsx` — 替换现有 showMood / moodSuccess 逻辑

---

## 五、图片点击展开平滑化

### 现状
- 心愿卡片/记录列表中的图片点击后，用底部弹窗重新渲染同一张图
- 没有从原位置放大到详情尺寸的过渡，体验生硬

### 目标
- 点击图片 → 图片从卡片位置 scale + translate 到全屏居中
- 关闭 → 反向缩小回原位
- 使用 CSS `transform` + `transition`，不需要额外 Lottie

### 技术方案
- 新建 `src/components/ImageLightbox.tsx`
- 点击时：读取原图 DOM rect（`getBoundingClientRect`）→ 在 overlay 中创建 clone 元素从该位置出发 → `transform: translate(x,y) scale(s)` → `transition: 300ms cubic-bezier(0.4,0,0.2,1)` → 目标位置
- 关闭同理反向

### 集成点
- `src/pages/shop/index.tsx` — 心愿卡照片点击
- `src/pages/records/index.tsx` — 时间线照片点击
- 可选：`src/pages/home/index.tsx` — 如果有照片展示

---

## 六、技术架构变更

### 新增依赖
```
npm install lottie-web    # H5 端 Lottie 渲染引擎
```

### 移除/替换
- 删除 `src/shims/lottie-miniprogram.ts` 的 H5 alias（不再需要，lottie-web 直接可用）
- `config/index.js` 中移除 lottie-miniprogram alias

### 新文件结构
```
src/
├── components/
│   ├── lottie/
│   │   ├── LottiePlayer.tsx        # 通用 Lottie 播放器（lottie-web based）
│   │   ├── TaskSprite.tsx          # 任务小怪兽精灵
│   │   ├── GachaMachine.tsx        # 扭蛋机
│   │   ├── GachaResult.tsx         # 扭蛋结果
│   │   └── ImageLightbox.tsx       # 图片平滑展开
│   ├── MascotLottie.tsx           # 保留，可逐步迁移到 LottiePlayer
│   └── RewardAnimation.tsx        # 改造：也走 lottie-web
├── assets/lottie/
│   ├── task_monster_meal.json     # 新增
│   ├── task_monster_bath.json     # 新增
│   ├── task_monster_tidy.json     # 新增
│   ├── task_monster_school.json   # 新增
│   ├── task_monster_sleep.json    # 新增
│   ├── gacha_machine_idle.json    # 新增
│   ├── gacha_drop.json            # 新增
│   ├── mood_transform.json        # 新增
│   └── (existing files remain)
```

### H5 端 Lottie 渲染方案
- `lottie-web` 的 `loadAnimation` 接受一个 DOM container（div），在 H5 中直接渲染为 SVG
- 不需要 Canvas，直接用 div ref 挂载
- 小程序端保持不变（lottie-miniprogram + Canvas）

---

## 七、实施顺序

| Phase | 内容 | 预计文件数 |
|-------|------|-----------|
| Phase 1 | LottiePlayer 通用组件 + 图片展开优化 | 2 新文件 |
| Phase 2 | 任务精灵 + 集成到 home 页 | 1 新组件 + 5 Lottie JSON + home 改造 |
| Phase 3 | 扭蛋机 + 首页集成 | 2 新组件 + 2 Lottie JSON + home 改造 |
| Phase 4 | 心情转换魔法 | 1 Lottie JSON + home mood 改造 |

---

## 八、设计自审

- [x] 无 TBD/占位符
- [x] 四个子系统互不阻塞，可独立开发
- [x] 与现有 store/feedback 系统兼容
- [x] H5 端明确技术方案
- [ ] Lottie JSON 文件需要外部设计资源或 LottieFiles 获取（Phase 2-4 的动画资产）
