import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { User } from '../types'

function parseStoredUser(): User | null {
  const raw = localStorage.getItem('userInfo')
  if (!raw) {
    return null
  }

  try {
    return JSON.parse(raw) as User
  } catch {
    localStorage.removeItem('userInfo')
    return null
  }
}

function parseStoredUserId(): number | null {
  const raw = localStorage.getItem('userId')
  if (!raw) {
    return null
  }

  const value = Number(raw)
  return Number.isNaN(value) ? null : value
}

export const useUserStore = defineStore('user', () => {
  const userId = ref<number | null>(parseStoredUserId())
  const userInfo = ref<User | null>(parseStoredUser())

  function loadFromLocalStorage() {
    userId.value = parseStoredUserId()
    userInfo.value = parseStoredUser()
  }

  function login(user: User) {
    userId.value = user.id
    userInfo.value = user
    localStorage.setItem('userId', String(user.id))
    localStorage.setItem('userInfo', JSON.stringify(user))
  }

  function updateUser(user: User) {
    userInfo.value = user
    userId.value = user.id
    localStorage.setItem('userId', String(user.id))
    localStorage.setItem('userInfo', JSON.stringify(user))
  }

  function logout() {
    userId.value = null
    userInfo.value = null
    localStorage.removeItem('userId')
    localStorage.removeItem('userInfo')
  }

  return {
    userId,
    userInfo,
    loadFromLocalStorage,
    login,
    updateUser,
    logout,
  }
})
