<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { House, CalendarPlus, CalendarDays, UserRound, Building2, Users, ClipboardCheck, LayoutDashboard, Wallet, MessageCircle, Ellipsis } from 'lucide-vue-next'
import { sessao } from '../api.js'
import Janela from './Janela.vue'

const route = useRoute()
const equipe = computed(() => !!sessao.permissao && sessao.permissao !== 'Aluno')
const gestao = computed(() => sessao.permissao === 'Administrador' || sessao.permissao === 'Recepcionista')
const itens = computed(() => {
  const inicio = { to: '/home', nome: 'Início', icone: House }
  const agendar = { to: '/agendar', nome: 'Agendar', icone: CalendarPlus, tambem: '/agenda' }
  const calendario = { to: `/calendario/${sessao.id}`, nome: 'Calendário', icone: CalendarDays, prefixo: '/calendario' }
  const mensagens = { to: '/conversas', nome: 'Mensagens', icone: MessageCircle, prefixo: '/conversas', tambem: '/chat' }
  const conta = { to: '/conta', nome: 'Conta', icone: UserRound, tambem: '/ficha' }
  if (!equipe.value) return [inicio, agendar, calendario, mensagens, { to: '/pagamentos', nome: 'Pagamentos', icone: Wallet }, conta]
  const lista = [inicio]
  if (gestao.value) lista.push({ to: '/painel', nome: 'Painel', icone: LayoutDashboard })
  lista.push({ to: '/chamada', nome: 'Chamada', icone: ClipboardCheck }, mensagens)
  if (gestao.value) lista.push({ to: '/financeiro', nome: 'Financeiro', icone: Wallet })
  lista.push(agendar, calendario)
  if (sessao.permissao === 'Administrador') {
    lista.push({ to: '/gerenciarPolos', nome: 'Unidades', icone: Building2, prefixo: '/gerenciarPolos', tambem: '/criarPolo' })
    lista.push({ to: '/usuarios', nome: 'Usuários', icone: Users })
  }
  lista.push(conta)
  return lista
})
// No celular cabem 4 itens e o botão "Mais".
const NA_BARRA = 4
const barra = computed(() => (itens.value.length > NA_BARRA + 1 ? itens.value.slice(0, NA_BARRA) : itens.value))
const resto = computed(() => (itens.value.length > NA_BARRA + 1 ? itens.value.slice(NA_BARRA) : []))
const maisAberto = ref(false)
watch(() => route.path, () => { maisAberto.value = false })
const ativo = (i) => {
  const p = route.path
  return p === i.to || (i.prefixo && p.startsWith(i.prefixo)) || (i.tambem && p.startsWith(i.tambem))
}
const restoAtivo = computed(() => resto.value.some(ativo))
</script>

<template>
  <div class="min-h-dvh md:flex" :class="equipe ? 'md:flex-row' : 'md:flex-col'">
    <!-- Equipe, computador: menu lateral -->
    <aside v-if="equipe" class="hidden md:flex md:w-60 md:shrink-0 md:flex-col md:gap-8 md:border-r md:border-linha md:bg-papel md:px-4 md:py-6">
      <router-link to="/home" class="px-3 font-display text-2xl text-argila">Vibe Pilates</router-link>
      <nav aria-label="Principal">
        <ul class="flex flex-col gap-1">
          <li v-for="i in itens" :key="i.nome">
            <router-link :to="i.to" class="flex min-h-11 items-center gap-3 rounded-xl px-3 font-medium text-cafe transition-colors hover:bg-areia"
              :class="ativo(i) && 'bg-areia text-argila'" :aria-current="ativo(i) ? 'page' : undefined">
              <component :is="i.icone" :size="20" aria-hidden="true" /> {{ i.nome }}
            </router-link>
          </li>
        </ul>
      </nav>
      <p class="mt-auto px-3 text-sm text-secundario">{{ sessao.nome }}<br /><span class="text-xs">{{ sessao.permissao }}</span></p>
    </aside>

    <!-- Aluno, computador: barra no topo -->
    <header v-else class="hidden border-b border-linha bg-papel md:block">
      <div class="mx-auto flex max-w-5xl items-center justify-between px-6 py-3">
        <router-link to="/home" class="font-display text-2xl text-argila">Vibe Pilates</router-link>
        <nav aria-label="Principal">
          <ul class="flex gap-1">
            <li v-for="i in itens" :key="i.nome">
              <router-link :to="i.to" class="flex min-h-11 items-center rounded-full px-4 font-medium transition-colors hover:bg-areia"
                :class="ativo(i) && 'bg-areia text-argila'" :aria-current="ativo(i) ? 'page' : undefined">{{ i.nome }}</router-link>
            </li>
          </ul>
        </nav>
      </div>
    </header>

    <!-- Celular: marca no topo -->
    <div class="flex items-center border-b border-linha bg-papel px-4 py-3 md:hidden">
      <router-link to="/home" class="font-display text-xl text-argila">Vibe Pilates</router-link>
    </div>

    <main id="conteudo" class="mx-auto w-full max-w-5xl flex-1 px-4 pb-28 pt-6 md:px-8 md:pb-12 md:pt-10" tabindex="-1">
      <slot />
    </main>

    <!-- Celular: barra inferior -->
    <nav aria-label="Principal" class="fixed inset-x-0 bottom-0 z-30 border-t border-linha bg-papel pb-[env(safe-area-inset-bottom)] md:hidden">
      <ul class="flex">
        <li v-for="i in barra" :key="i.nome" class="min-w-0 flex-1">
          <router-link :to="i.to" class="flex min-h-14 flex-col items-center justify-center gap-0.5 px-1 text-[0.7rem] font-medium"
            :class="ativo(i) ? 'text-argila' : 'text-secundario'" :aria-current="ativo(i) ? 'page' : undefined">
            <component :is="i.icone" :size="22" aria-hidden="true" />
            <span class="truncate">{{ i.nome }}</span>
          </router-link>
        </li>
        <li v-if="resto.length" class="min-w-0 flex-1">
          <button type="button" class="flex min-h-14 w-full flex-col items-center justify-center gap-0.5 px-1 text-[0.7rem] font-medium"
            :class="restoAtivo ? 'text-argila' : 'text-secundario'" aria-haspopup="dialog" @click="maisAberto = true">
            <Ellipsis :size="22" aria-hidden="true" /><span>Mais</span>
          </button>
        </li>
      </ul>
    </nav>

    <Janela :aberta="maisAberto" titulo="Mais opções" @fechar="maisAberto = false">
      <ul class="flex flex-col gap-1">
        <li v-for="i in resto" :key="i.nome">
          <router-link :to="i.to" class="flex min-h-12 items-center gap-3 rounded-xl px-3 font-medium hover:bg-areia" :class="ativo(i) && 'bg-areia text-argila'">
            <component :is="i.icone" :size="22" aria-hidden="true" /> {{ i.nome }}
          </router-link>
        </li>
      </ul>
    </Janela>
  </div>
</template>
