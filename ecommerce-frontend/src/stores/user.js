import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import request from '@/utils/request'

export const useUserStore = defineStore('user', () => {
  const user = ref(JSON.parse(localStorage.getItem('user') || 'null'))
  const token = ref(localStorage.getItem('token') || '')

  const isLoggedIn = computed(() => !!token.value)
  const username = computed(() => user.value?.username || '')

  async function login(username, password) {
    const data = await request.post('/user/login', null, { params: { username, password } })
    user.value = data
    token.value = data.id + '_token'
    localStorage.setItem('user', JSON.stringify(data))
    localStorage.setItem('token', token.value)
    localStorage.setItem('userId', data.id)
    return data
  }

  async function register(form) {
    const data = await request.post('/user/register', form)
    return data
  }

  function logout() {
    user.value = null
    token.value = ''
    localStorage.removeItem('user')
    localStorage.removeItem('token')
    localStorage.removeItem('userId')
  }

  return { user, token, isLoggedIn, username, login, register, logout }
})
