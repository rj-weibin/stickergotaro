
const { UnifiedWebpackPluginV5 } = require('weapp-tailwindcss/webpack')
const path = require('path')

const config = {
  projectName: 'sticker-go-taro',
  date: '2024-02-22',
  designWidth: 750,
  deviceRatio: {
    640: 2.34 / 2,
    750: 1,
    828: 1.81 / 2
  },
  sourceRoot: 'src',
  outputRoot: 'dist',
  plugins: [],
  defineConstants: {
  },
  copy: {
    patterns: [
      { from: 'src/assets', to: 'dist/assets', ignore: ['*.tsx', '*.ts'] }
    ],
    options: {
    }
  },
  framework: 'react',
  compiler: 'webpack5',
  cache: {
    enable: false // 禁用缓存，避免 Tailwind 类名变动不生效
  },
  mini: {
    postcss: {
      pxtransform: {
        enable: true,
        config: {
        }
      },
      url: {
        enable: true,
        config: {
          limit: 1024
        }
      },
      cssModules: {
        enable: false,
        config: {
          namingPattern: 'module',
          generateScopedName: '[name]__[local]___[hash:base64:5]'
        }
      },
      // 关键：显式配置 tailwindcss 插件
      tailwindcss: {
        enable: true,
        config: {
          // 留空则自动读取根目录 tailwind.config.js
        }
      },
      autoprefixer: {
        enable: true,
        config: {}
      }
    },
    webpackChain(chain) {
      // 集成 weapp-tailwindcss
      chain.merge({
        plugin: {
          install: {
            plugin: UnifiedWebpackPluginV5,
            args: [{
              appType: 'taro',
              // 开启 rem 转 rpx，增强兼容性
              rem2rpx: true
            }]
          }
        }
      })
    }
  },
  h5: {
    // Capacitor 把 dist/ 内容放进 Android assets，必须用相对路径
    publicPath: './',
    staticDirectory: 'static',
    // 使用 hash 路由，避免 WebView file://-style 下 history 路由 404
    router: {
      mode: 'hash'
    },
    // 关闭 source map，缩小 apk 体积；调试时可改为 'source-map'
    devtool: false,
    postcss: {
      // 启用 px→rem 转换 + tailwind，跟 mini 端保持一致
      pxtransform: {
        enable: true,
        config: {}
      },
      tailwindcss: {
        enable: true,
        config: {}
      },
      autoprefixer: {
        enable: true,
        config: {}
      },
      cssModules: {
        enable: false,
        config: {
          namingPattern: 'module',
          generateScopedName: '[name]__[local]___[hash:base64:5]'
        }
      }
    },
    webpackChain(chain) {
      // lottie-miniprogram 是微信专属，H5 用本地 shim 替代避免打包失败
      chain.resolve.alias.set(
        'lottie-miniprogram',
        path.resolve(__dirname, '../src/shims/lottie-miniprogram.ts')
      )
    }
  }
}

module.exports = function (merge) {
  if (process.env.NODE_ENV === 'development') {
    return merge({}, config, require('./dev'))
  }
  return merge({}, config, require('./prod'))
}
