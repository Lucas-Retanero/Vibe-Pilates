import { createApp } from 'vue'
import './style.css'
import App from './App.vue'
import { router } from './router.js'
import { api, sessao } from './api.js'

createApp(App).use(router).mount('#app')

// Confere se a sessão guardada ainda vale (o cookie pode ter expirado).
if (sessao.id) api('/usuario/eu')
