import Taro from '@tarojs/taro'

export const isH5 = process.env.TARO_ENV === 'h5'

/**
 * 压缩并转换图片为 base64，供持久化存储。
 * H5：通过 canvas 压缩；weapp：直接读取 base64。
 */
export async function compressToBase64(tempPath: string, maxSize = 800, quality = 0.72): Promise<string> {
  if (isH5) {
    try {
      const resp = await fetch(tempPath)
      const blob = await resp.blob()
      return new Promise((resolve) => {
        const img = new Image()
        img.onload = () => {
          let w = img.naturalWidth
          let h = img.naturalHeight
          if (w > maxSize) { h = Math.round(h * maxSize / w); w = maxSize }
          if (h > maxSize) { w = Math.round(w * maxSize / h); h = maxSize }
          const canvas = document.createElement('canvas')
          canvas.width = w
          canvas.height = h
          const ctx = canvas.getContext('2d')!
          ctx.drawImage(img, 0, 0, w, h)
          resolve(canvas.toDataURL('image/jpeg', quality))
        }
        img.onerror = () => resolve(tempPath)
        img.src = URL.createObjectURL(blob)
      })
    } catch {
      return tempPath
    }
  }
  // weapp
  try {
    const fs = Taro.getFileSystemManager()
    const data = fs.readFileSync(tempPath, 'base64') as string
    return `data:image/jpeg;base64,${data}`
  } catch {
    return tempPath
  }
}

/**
 * 唤起图片选择器（相册 + 拍照），返回已压缩的 base64。
 */
export async function pickImageAsBase64(): Promise<string | null> {
  return new Promise((resolve) => {
    Taro.chooseImage({
      count: 1,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: async (res) => {
        const path = res.tempFilePaths[0]
        if (!path) { resolve(null); return }
        const b64 = await compressToBase64(path)
        resolve(b64)
      },
      fail: () => resolve(null)
    })
  })
}
