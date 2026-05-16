import { defineAppConfig } from '@tarojs/taro'

export default defineAppConfig({
  pages: [
    'pages/home/index',
    'pages/shop/index',
    'pages/records/index',
    'pages/badges/index',
    'pages/profile/index'
  ],
  window: {
    backgroundTextStyle: 'light',
    navigationBarBackgroundColor: '#eff6ff',
    navigationBarTitleText: '星愿成长纪',
    navigationBarTextStyle: 'black',
    backgroundColor: '#eff6ff'
  },
  tabBar: {
    color: '#9ca3af',
    selectedColor: '#4f46e5',
    backgroundColor: '#ffffff',
    borderStyle: 'white',
    list: [
      {
        pagePath: 'pages/home/index',
        text: '今日',
        iconPath: './assets/icons/home.png',
        selectedIconPath: './assets/icons/home-active.png'
      },
      {
        pagePath: 'pages/shop/index',
        text: '梦想屋',
        iconPath: './assets/icons/shop.png',
        selectedIconPath: './assets/icons/shop-active.png'
      },
      {
        pagePath: 'pages/records/index',
        text: '记录',
        iconPath: './assets/icons/camera.png',
        selectedIconPath: './assets/icons/camera-active.png'
      },
      {
        pagePath: 'pages/badges/index',
        text: '勋章',
        iconPath: './assets/icons/chart.png',
        selectedIconPath: './assets/icons/chart-active.png'
      },
      {
        pagePath: 'pages/profile/index',
        text: '家长',
        iconPath: './assets/icons/user.png',
        selectedIconPath: './assets/icons/user-active.png'
      }
    ]
  }
})
