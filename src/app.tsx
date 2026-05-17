
import { PropsWithChildren, useEffect } from 'react'
import { useDidShow } from '@tarojs/taro'
import { useStore } from './store/useStore'
import { App as CapApp } from '@capacitor/app'
import { backStack } from './utils/backStack'
import './app.css' // 假设这里引入了 @tailwind 指令

function App({ children }: PropsWithChildren<any>) {
  const checkDailyReset = useStore(state => state.checkDailyReset)

  useDidShow(() => {
    // 每次切回小程序前台时检查是否需要重置任务
    checkDailyReset()
  })

  // Android back button / swipe-back: navigate browser history instead of exiting the app
  useEffect(() => {
    let listener: any
    CapApp.addListener('backButton', ({ canGoBack }: { canGoBack: boolean }) => {
      // First give any open modal a chance to close itself
      if (backStack.handleBack()) return
      if (canGoBack) window.history.back()
      // When canGoBack is false we're at the root — let Android show its app-switch UI naturally
    }).then((l: any) => { listener = l })
    return () => { listener?.remove?.() }
  }, [])

  return children
}

export default App
