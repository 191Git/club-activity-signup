import axios from 'axios'

// 后端统一响应：{ code, message, data, timestamp }，成功 code=0
const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

function clearAuthAndRedirect() {
  localStorage.removeItem('club_token')
  localStorage.removeItem('club_user')
  // 同步清理 Pinia 内存态，避免登录过期后顶部仍显示旧身份；动态 import 以避免循环依赖
  import('../stores/user').then(({ useUserStore }) => {
    try {
      useUserStore().clear()
    } catch (e) {
      // store 尚未初始化时忽略，localStorage 已清理
    }
  })
  // 动态导入 router，避免 request -> router -> views -> request 的循环依赖
  import('../router').then(({ default: router }) => {
    if (router.currentRoute.value.path !== '/login') {
      router.replace({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
    }
  })
}

function isUnauthorized(status, code) {
  return status === 401 || code === 401 || code === 1002
}

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('club_token')
  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number' && body.code !== 0) {
      if (isUnauthorized(response.status, body.code)) {
        clearAuthAndRedirect()
      }
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const code = error.response?.data?.code
    if (isUnauthorized(status, code)) {
      clearAuthAndRedirect()
    }
    // 服务端有响应体：优先用后端返回的中文 message
    if (error.response?.data?.message) {
      return Promise.reject(new Error(error.response.data.message))
    }
    // 无响应体（服务未启动/网络中断/CORS），axios 的 error.message 是英文
    // （Network Error / timeout of xxx ms exceeded 等），统一改成中文文案，避免英文暴露给用户
    return Promise.reject(new Error('没有发现新提交的活动'))
  }
)

export default request
