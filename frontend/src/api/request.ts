import axios, { type AxiosError, type AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import type { CommonResult } from '../types'

const request = axios.create({
  baseURL: '',
  timeout: 15000,
})

request.interceptors.response.use(
  (response) => {
    const res = response.data as CommonResult<unknown>
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return response
  },
  (error: AxiosError<{ message?: string }>) => {
    const message = error.response?.data?.message || error.message || '网络错误'
    ElMessage.error(message)
    return Promise.reject(error)
  },
)

export function unwrapResponse<T>(promise: Promise<AxiosResponse<CommonResult<T>>>) {
  return promise.then((response) => response.data)
}

export default request
