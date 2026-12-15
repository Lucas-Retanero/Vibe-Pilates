<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api.js'

const router = useRouter()
const lista = ref([])
const carregando = ref(true)
const erro = ref('')

onMounted(async () => {
  const r = await api('/conversas')
  carregando.value = false
  if (r.ok) lista.value = r.data
  else erro.value = r.erro
})

const hora = (d) => {
  const x = new Date(d)
  const mesmoDia = x.toDateString() === new Date().toDateString()
  return mesmoDia ? x.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' }) : x.toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit' })
}
</script>

<template>
  <section class="mx-auto flex max-w-2xl flex-col gap-6">
    <header>
      <h1 class="titulo-pagina">Mensagens</h1>
      <p class="mt-1 text-secundario">Suas conversas com a equipe.</p>
    </header>
    <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
    <div v-else-if="carregando" class="cartao h-20 animate-pulse" aria-busy="true"></div>
    <div v-else-if="!lista.length" class="cartao">
      <p class="font-display text-xl">Nenhuma conversa ainda</p>
      <p class="text-secundario">Para falar com a recepção, abra uma unidade em Agendar e toque em “Falar com a recepção”.</p>
      <button type="button" class="btn btn-primario mt-4" @click="router.push('/agendar')">Ver unidades</button>
    </div>
    <ul v-else class="flex flex-col gap-3">
      <li v-for="c in lista" :key="c.idUsuario">
        <button type="button" class="cartao flex w-full items-center justify-between gap-4 text-left transition-colors hover:bg-areia" @click="router.push(`/chat/${c.idUsuario}`)">
          <span class="min-w-0">
            <span class="block font-display text-xl">{{ c.nome }}</span>
            <span class="block truncate text-secundario" :class="c.naoLidas && 'font-semibold text-cafe'">{{ c.ultimaMensagem }}</span>
          </span>
          <span class="flex shrink-0 flex-col items-end gap-1 text-sm text-secundario">
            {{ hora(c.dataHora) }}
            <span v-if="c.naoLidas" class="selo selo-neutro bg-argila text-papel">{{ c.naoLidas }} nova{{ c.naoLidas > 1 ? 's' : '' }}</span>
          </span>
        </button>
      </li>
    </ul>
  </section>
</template>
