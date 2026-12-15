<script setup>
import { Toaster } from 'vue-sonner'
import 'vue-sonner/style.css'
import { useRoute } from 'vue-router'
import Shell from './components/Shell.vue'

const route = useRoute()
</script>

<template>
  <a href="#conteudo" class="sr-only focus:not-sr-only focus:fixed focus:left-3 focus:top-3 focus:z-50 focus:rounded-full focus:bg-argila focus:px-4 focus:py-2 focus:text-papel">Ir para o conteúdo</a>
  <router-view v-if="route.meta.publica" />
  <Shell v-else>
    <router-view v-slot="{ Component }">
      <div :key="route.fullPath" class="tela-entra"><component :is="Component" /></div>
    </router-view>
  </Shell>
  <Toaster position="top-center" :toast-options="{ style: { fontFamily: 'var(--font-sans)' } }" />
</template>
