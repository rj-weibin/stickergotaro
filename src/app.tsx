
import { PropsWithChildren, useEffect } from 'react'
import { useDidShow } from '@tarojs/taro'
import { useStore } from './store/useStore'
import './app.css' // 假设这里引入了 @tailwind 指令

function App({ children }: PropsWithChildren<any>) {
  const checkDailyReset = useStore(state => state.checkDailyReset)

  useDidShow(() => {
    // 每次切回小程序前台时检查是否需要重置任务
    checkDailyReset()
  })

  // Android back button: navigate browser history instead of exiting the app
  useEffect(() => {
    if (typeof window === 'undefined') return
    let listener: any
    try {
      // eslint-disable-next-line @typescript-eslint/no-var-requires
      const { App: CapApp } = require('@capacitor/app')
      CapApp.addListener('backButton', ({ canGoBack }: { canGoBack: boolean }) => {
        if (canGoBack) {
          window.history.back()
        }
        // Don’t call exitApp() – let the OS handle it naturally when history is exhausted
      }).then((l: any) => { listener = l })
    } catch {
      // Not running in Capacitor (browser dev mode) – ignore
    }
    return () => { listener?.remove?.() }
  }, [])

  return children
}

export default App
