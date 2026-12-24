import { defineBoot } from '#q-app/wrappers'
import VueCookies from 'vue3-cookies'

export default defineBoot(({ app }) => {
  app.use(VueCookies, {
    expireTimes: '1h',
    secure: false,
  })
})
