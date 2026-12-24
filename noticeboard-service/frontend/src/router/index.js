import { defineRouter } from '#q-app/wrappers'
import { createRouter, createWebHistory } from 'vue-router'
import routes from './routes'

export default defineRouter(() =>
  createRouter({
    history: createWebHistory(process.env.VUE_ROUTER_BASE),
    routes,
    scrollBehavior(to, from, savedPosition) {
      // 뒤로 가기는 보던 위치로, 그 외 이동은 항상 상단으로 설정
      return savedPosition || { top: 0 }
    },
  }),
)
