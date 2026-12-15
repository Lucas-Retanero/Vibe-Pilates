<script setup>
import { ref, reactive, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client/dist/sockjs.min.js'
import { X, SendHorizontal } from 'lucide-vue-next'
import { api, sessao } from '../api.js'

const props = defineProps({ id: String })
const router = useRouter()

const nome = ref('Equipe')
const mensagens = ref([])
const texto = ref('')
const estado = ref('conectando') // conectando | on | off
const lista = ref(null)
const campo = ref(null)
const historico = reactive({}) // mensagens recebidas de outras conversas enquanto esta está aberta
let cliente = null

function rolar() { nextTick(() => { if (lista.value) lista.value.scrollTop = lista.value.scrollHeight }) }

onMounted(async () => {
  const r = await api(`/usuario/${props.id}`)
  if (r.ok) nome.value = r.data.nome
  const h = await api(`/conversas/${props.id}/mensagens`)
  if (h.ok) { mensagens.value = h.data.map((m) => ({ de: m.idRemetente, texto: m.mensagem })); rolar() }

  // A identidade vem do cookie de login; o navegador não informa quem é.
  cliente = new Client({
    webSocketFactory: () => new SockJS('/ws'),
    reconnectDelay: 4000,
    onConnect: () => {
      estado.value = 'on'
      cliente.subscribe('/user/queue/messages', (msg) => {
        const m = JSON.parse(msg.body)
        if (m.sender === props.id) { mensagens.value.push({ de: m.sender, texto: m.content }); rolar() }
        else (historico[m.sender] ||= []).push(m)
      })
    },
    onWebSocketClose: () => { estado.value = 'off' },
    onStompError: () => { estado.value = 'off' },
  })
  cliente.activate()
  campo.value?.focus()
})

onBeforeUnmount(() => cliente?.deactivate())

function enviar() {
  const t = texto.value.trim()
  if (!t || estado.value !== 'on') return
  cliente.publish({ destination: '/app/chat.privateMessage', body: JSON.stringify({ recipient: props.id, content: t, type: 'CHAT' }) })
  mensagens.value.push({ de: sessao.id, texto: t })
  texto.value = ''
  rolar()
  campo.value?.focus()
}
</script>

<template>
  <section class="mx-auto flex h-[calc(100dvh-11rem)] max-w-2xl flex-col overflow-hidden rounded-3xl border border-linha bg-papel md:h-[calc(100dvh-8rem)]">
    <header class="flex items-center gap-3 border-b border-linha px-4 py-3">
      <button type="button" class="flex size-11 items-center justify-center rounded-full hover:bg-areia" aria-label="Fechar conversa" @click="router.back()"><X :size="22" aria-hidden="true" /></button>
      <div class="min-w-0">
        <h1 class="truncate font-display text-xl">{{ nome }}</h1>
        <p class="text-xs" :class="estado === 'on' ? 'text-ok' : 'text-secundario'" role="status">
          {{ estado === 'on' ? 'Conectado' : estado === 'conectando' ? 'Conectando…' : 'Sem conexão, tentando de novo…' }}
        </p>
      </div>
    </header>

    <ol ref="lista" class="flex flex-1 flex-col gap-3 overflow-y-auto bg-linho px-4 py-4" aria-live="polite">
      <li v-if="!mensagens.length" class="m-auto max-w-xs text-center text-secundario">Escreva a primeira mensagem. A equipe responde assim que puder.</li>
      <li v-for="(m, i) in mensagens" :key="i" class="max-w-[80%] rounded-2xl px-4 py-2" :class="m.de === sessao.id ? 'self-end rounded-br-md bg-argila text-papel' : 'self-start rounded-bl-md bg-areia'">
        <span class="sr-only">{{ m.de === sessao.id ? 'Você' : nome }}: </span>{{ m.texto }}
      </li>
    </ol>

    <form class="flex gap-2 border-t border-linha p-3" @submit.prevent="enviar">
      <label for="msg" class="sr-only">Mensagem</label>
      <input id="msg" ref="campo" v-model="texto" class="entrada" placeholder="Digite uma mensagem…" autocomplete="off" maxlength="1000" />
      <button type="submit" class="btn btn-primario shrink-0" :disabled="estado !== 'on' || !texto.trim()" aria-label="Enviar"><SendHorizontal :size="20" aria-hidden="true" /></button>
    </form>
  </section>
</template>
