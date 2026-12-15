<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api.js'
import { brl } from '../mascaras.js'

const router = useRouter()
const r = ref(null)
const erro = ref('')

onMounted(async () => {
  const x = await api('/painel/resumo')
  if (x.ok) r.value = x.data
  else erro.value = x.erro
})
</script>

<template>
  <section class="flex flex-col gap-8">
    <header>
      <h1 class="titulo-pagina">Painel</h1>
      <p class="mt-1 text-secundario">O dia e a semana da unidade, num lugar só.</p>
    </header>
    <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
    <div v-else-if="!r" class="grid gap-4 sm:grid-cols-2" aria-busy="true"><div v-for="n in 4" :key="n" class="cartao h-28 animate-pulse"></div></div>
    <template v-else>
      <div class="grid gap-4 sm:grid-cols-2">
        <article class="cartao">
          <h2 class="text-lg text-secundario">Hoje</h2>
          <p class="font-display text-4xl">{{ r.aulasHoje }} <span class="font-sans text-base text-secundario">aula{{ r.aulasHoje === 1 ? '' : 's' }}</span></p>
          <p class="text-secundario">{{ r.reservasHoje }} reserva{{ r.reservasHoje === 1 ? '' : 's' }}</p>
          <button type="button" class="btn btn-sutil btn-pequeno mt-3 -ml-3" @click="router.push('/chamada')">Abrir chamada</button>
        </article>
        <article class="cartao">
          <h2 class="text-lg text-secundario">Próximos 7 dias</h2>
          <p class="font-display text-4xl">{{ r.ocupacaoProximos7Dias }}% <span class="font-sans text-base text-secundario">ocupado</span></p>
          <p class="text-secundario">{{ r.reservasProximos7Dias }} reserva{{ r.reservasProximos7Dias === 1 ? '' : 's' }}</p>
          <div class="mt-3 h-2 overflow-hidden rounded-full bg-areia" role="img" :aria-label="`${r.ocupacaoProximos7Dias}% das vagas ocupadas`"><div class="h-full rounded-full bg-argila" :style="{ width: Math.min(100, r.ocupacaoProximos7Dias) + '%' }"></div></div>
        </article>
        <article class="cartao">
          <h2 class="text-lg text-secundario">Alunos ativos</h2>
          <p class="font-display text-4xl">{{ r.alunosAtivos }}</p>
          <p class="text-secundario">com matrícula em vigor</p>
        </article>
        <article class="cartao">
          <h2 class="text-lg text-secundario">Receita do mês</h2>
          <p class="font-display text-4xl">{{ brl(r.receitaMes) }}</p>
          <p class="text-secundario">pagamentos registrados</p>
        </article>
      </div>
      <article class="cartao flex flex-wrap items-center justify-between gap-4" :class="r.pagamentosAtrasados && 'border-erro'">
        <div>
          <h2 class="text-xl">Mensalidades atrasadas</h2>
          <p v-if="r.pagamentosAtrasados" class="text-erro">{{ r.pagamentosAtrasados }} em atraso, somando {{ brl(r.valorEmAtraso) }}</p>
          <p v-else class="text-ok">Nenhuma em atraso.</p>
        </div>
        <button type="button" class="btn btn-contorno" @click="router.push('/financeiro')">Ver financeiro</button>
      </article>
    </template>
  </section>
</template>
