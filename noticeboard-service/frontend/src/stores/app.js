import { defineStore } from 'pinia'
import { Notify } from 'quasar'
import { useCookies } from 'vue3-cookies'

export const useToastStore = defineStore('toast', {
  actions: {
    setToast(message, type = 'success') {
      Notify.create({
        message,
        color: type === 'danger' ? 'negative' : 'dark',
        textColor: 'white',
      })
    },
  },
})

export const useStorageStore = defineStore('storage', {
  state: () => {
    const { cookies } = useCookies()
    const userIdInCookie = cookies.get('userId')
    const tokenInCookie = cookies.get('token')
    return {
      userId: userIdInCookie || '',
      token: tokenInCookie || '',
    }
  },
  getters: {
    isLogin(state) {
      return !!state.token
    },
    getToken(state) {
      return `${state.token}`
    },
    getUserId(state) {
      return state.userId
    },
  },
  actions: {
    login(userId, token) {
      this.userId = userId
      this.token = token
    },
    logout() {
      const { cookies } = useCookies()
      this.userId = ''
      this.token = ''
      cookies.remove('userId')
      cookies.remove('token')
    },
  },
})
