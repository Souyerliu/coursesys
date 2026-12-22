import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

http.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && body.code === 'OK') {
      return body.data
    }
    const err = {
      code: body?.code ?? 'UNKNOWN',
      message: body?.message ?? '请求失败',
      traceId: body?.traceId,
    }
    return Promise.reject(err)
  },
  (error) => {
    const status = error.response?.status
    const body = error.response?.data

    if (status === 401) {
      sessionStorage.removeItem('token')
      sessionStorage.removeItem('user')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
      return Promise.reject({
        code: body?.code ?? 'UNAUTHORIZED',
        message: body?.message ?? '未登录或登录已过期',
        traceId: body?.traceId,
      })
    }

    if (status === 403) {
      return Promise.reject({
        code: body?.code ?? 'FORBIDDEN',
        message: body?.message ?? '权限不足',
        traceId: body?.traceId,
      })
    }

    return Promise.reject({
      code: body?.code ?? 'NETWORK_ERROR',
      message: body?.message ?? '网络异常，请稍后重试',
      traceId: body?.traceId,
    })
  }
)

export default http