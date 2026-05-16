import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.stickergo.app',
  appName: '磁贴成长纪',
  webDir: 'dist',
  android: {
    // 允许 WebView 在 release 中也能调试（上线前可改为 false）
    webContentsDebuggingEnabled: true,
    allowMixedContent: false,
    captureInput: true
  },
  plugins: {
    SplashScreen: {
      launchShowDuration: 1200,
      launchAutoHide: true,
      backgroundColor: '#eff6ff',
      androidSplashResourceName: 'splash',
      androidScaleType: 'CENTER_CROP',
      showSpinner: false,
      splashFullScreen: true,
      splashImmersive: true
    },
    StatusBar: {
      style: 'LIGHT',
      backgroundColor: '#eff6ff',
      overlaysWebView: false
    }
  }
};

export default config;
