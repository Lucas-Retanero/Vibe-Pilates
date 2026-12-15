<script setup>
import { ref, computed, onMounted } from 'vue'
import { api } from '../api.js'
import { brl, dataCurta } from '../mascaras.js'

const lista = ref([])
const carregando = ref(true)
const erro = ref('')

onMounted(async () => {
  const r = await api('/pagamentos/meus')
  carregando.value = false
  if (r.ok) lista.value = r.data
  else erro.value = r.erro
})

const emAberto = computed(() => lista.value.filter((p) => p.situacao !== 'PAGO'))
const total = computed(() => emAberto.value.reduce((s, p) => s + Number(p.valor), 0))
const rotulo = { PENDENTE: 'A vencer', ATRASADO: 'Atrasado', PAGO: 'Pago' }
const classe = { PENDENTE: 'selo-neutro', ATRASADO: 'selo-erro', PAGO: 'selo-ok' }
</script>

<template>
  <section class="mx-auto flex max-w-2xl flex-col gap-6">
    <header>
      <h1 class="titulo-pagina">Pagamentos</h1>
      <p class="mt-1 text-secundario">Suas mensalidades. O pagamento é registrado pela recepção da unidade.</p>
    </header>
    <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
    <div v-else-if="carregando" class="cartao h-20 animate-pulse" aria-busy="true"></div>
    <div v-else-if="!lista.length" class="cartao">
      <p class="font-display text-xl">Nenhuma mensalidade ainda</p>
      <p class="text-secundario">Elas aparecem aqui quando você faz uma matrícula.</p>
    </div>
    <template v-else>
      <p v-if="emAberto.length" class="aviso" :class="emAberto.some((p) => p.situacao === 'ATRASADO') ? 'aviso-erro' : 'aviso-ok'" role="status">
        Em aberto: <strong>{{ brl(total) }}</strong> em {{ emAberto.length }} mensalidade{{ emAberto.length > 1 ? 's' : '' }}.
      </p>
      <ul class="flex flex-col gap-3">
        <li v-for="p in lista" :key="p.id" class="cartao flex items-center justify-between gap-4">
          <div>
            <p class="font-display text-xl">{{ brl(p.valor) }}</p>
            <p class="text-secundario">Vence em {{ dataCurta(p.vencimento) }}<span v-if="p.pagoEm"> · pago em {{ dataCurta(p.pagoEm) }}</span></p>
          </div>
          <span class="selo" :class="classe[p.situacao]">{{ rotulo[p.situacao] }}</span>
        </li>
      </ul>
    </template>
  </section>
</template>
