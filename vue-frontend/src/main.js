import { createApp } from 'vue'
import '@/assets/style.css'
import App from '@/App.vue'
import { setUnauthorizedHandler } from '@/api/httpClient'
import { clearSession } from '@/api/sessionStorage'
import router from '@/router'

setUnauthorizedHandler(() => {
  clearSession()

  if (router.currentRoute.value.name !== 'login') {
    router.push({ name: 'login', query: { expired: '1' } })
  }
})

createApp(App).use(router).mount('#app')
