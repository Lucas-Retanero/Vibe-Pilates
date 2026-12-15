<script setup>
import { ref, onMounted, computed } from 'vue'
import { CalendarPlus, CalendarDays, Building2, Users, ArrowRight, Wallet, LayoutDashboard } from 'lucide-vue-next'
import { api, sessao } from '../api.js'
import { DIAS } from '../mascaras.js'

const aulas = ref([])
const carregando = ref(true)
const equipe = computed(() => sessao.permissao !== 'Aluno')
const primeiroNome = computed(() => (sessao.nome || '').split(' ')[0])

onMounted(async () => {
  if (!equipe.value) {
    const r = await api(`/matricula/usuario/${sessao.id}`)
    if (r.ok && Array.isArray(r.data)) {
      aulas.value = r.data.flatMap((m) => (m.aulasSelecionadas || []).map((a) => ({ ...a, plano: m.plano?.nome })))
        .sort((a, b) => DIAS.indexOf(a.diaSemana) - DIAS.indexOf(b.diaSemana))
    }
  }
  carregando.value = false
})

const atalhos = computed(() => {
  const l = [
    { to: '/agendar', nome: 'Agendar aula', texto: 'Escolha a unidade e faça sua matrícula.', icone: CalendarPlus },
    { to: `/calendario/${sessao.id}`, nome: 'Calendário', texto: 'Veja suas aulas da semana.', icone: CalendarDays },
  ]
  if (sessao.permissao === 'Aluno') l.push({ to: '/pagamentos', nome: 'Pagamentos', texto: 'Veja suas mensalidades.', icone: Wallet })
  if (sessao.permissao === 'Administrador' || sessao.permissao === 'Recepcionista') {
    l.push({ to: '/painel', nome: 'Painel', texto: 'Aulas de hoje, ocupação e receita.', icone: LayoutDashboard })
    l.push({ to: '/financeiro', nome: 'Financeiro', texto: 'Dê baixa e veja quem está em atraso.', icone: Wallet })
  }
  if (sessao.permissao === 'Administrador') {
    l.push({ to: '/gerenciarPolos', nome: 'Unidades', texto: 'Cadastre aulas, horários e planos.', icone: Building2 })
    l.push({ to: '/usuarios', nome: 'Usuários', texto: 'Ajuste perfis e ative ou desative contas.', icone: Users })
  }
  return l
})
</script>

<template>
  <section class="flex flex-col gap-8">
    <header>
      <h1 class="titulo-pagina">Olá, {{ primeiroNome }}</h1>
      <p class="mt-1 text-secundario">{{ equipe ? 'O que vamos cuidar hoje?' : 'Respire fundo. Sua aula está a um toque.' }}</p>
    </header>

    <div v-if="!equipe" class="cartao">
      <h2 class="mb-3 text-xl">Suas aulas</h2>
      <p v-if="carregando" class="text-secundario">Carregando…</p>
      <ul v-else-if="aulas.length" class="divide-y divide-linha">
        <li v-for="(a, i) in aulas" :key="i" class="flex flex-wrap items-baseline justify-between gap-x-4 py-3">
          <span class="font-semibold">{{ a.diaSemana }}, {{ a.horario?.horaInicio }}–{{ a.horario?.horaFim }}</span>
          <span class="text-secundario">{{ a.modalidade }} · {{ a.horario?.professor }}</span>
        </li>
      </ul>
      <div v-else>
        <p class="mb-4 text-secundario">Você ainda não tem aulas marcadas. Escolha uma unidade e comece sua jornada.</p>
        <router-link to="/agendar" class="btn btn-primario">Agendar minha primeira aula</router-link>
      </div>
    </div>

    <ul class="grid gap-4 sm:grid-cols-2">
      <li v-for="a in atalhos" :key="a.nome">
        <router-link :to="a.to" class="cartao group flex h-full items-start gap-4 transition-colors hover:bg-areia">
          <component :is="a.icone" :size="26" class="mt-1 shrink-0 text-argila" aria-hidden="true" />
          <span class="flex-1">
            <span class="block font-display text-xl">{{ a.nome }}</span>
            <span class="text-secundario">{{ a.texto }}</span>
          </span>
          <ArrowRight :size="20" class="mt-1 text-argila transition-transform group-hover:translate-x-1" aria-hidden="true" />
        </router-link>
      </li>
    </ul>
  </section>
</template>
