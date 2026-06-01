import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { User } from '../types'

export const useUserStore = defineStore('user', () => {
  const userId = ref<number | null>(null)
  const userInfo = ref<User | null>(null)

  function init() {
    const stored = localStorage.getItem('userId')
    if (stored) {
      userId.value = Number(stored)
    }
    const storedInfo = localStorage.getItem('userInfo')
    if (storedInfo) {
      userInfo.value = JSON.parse(storedInfo)
    }
  }

  function setUser(user: User) {
    userId.value = user.id
    userInfo.value = user
    localStorage.setItem('userId', String(user.id))
    localStorage.setItem('userInfo', JSON.stringify(user))
  }

  function logout() {
    userId.value = null
    userInfo.value = null
    localStorage.removeItem('userId')
    localStorage.removeItem('userInfo')
  }

  init()

  return { userId, userInfo, setUser, logout }
})
