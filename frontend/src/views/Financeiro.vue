<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { toast } from 'vue-sonner'
import { api } from '../api.js'
import { brl, dataCurta } from '../mascaras.js'
import Janela from '../components/Janela.vue'

const filtro = ref('')
const lista = ref([])
const carregando = ref(true)
const erro = ref('')
const baixa = ref(null)
const meio = ref('PIX')
const salvando = ref(false)

async function carregar() {
  carregando.value = true
  const r = await api(`/pagamentos${filtro.value ? `?situacao=${filtro.value}` : ''}`)
  carregando.value = false
  if (r.ok) { lista.value = r.data; erro.value = '' } else erro.value = r.erro
}
onMounted(carregar)
watch(filtro, carregar)

async function darBaixa() {
  salvando.value = true
  const r = await api(`/pagamentos/${baixa.value.id}/pagar`, { method: 'PUT', corpo: { meio: meio.value } })
  salvando.value = false
  if (r.ok) { toast.success('Pagamento registrado'); baixa.value = null; carregar() } else toast.error(r.erro)
}

const total = computed(() => lista.value.reduce((s, p) => s + Number(p.valor), 0))
const rotulo = { PENDENTE: 'A vencer', ATRASADO: 'Atrasado', PAGO: 'Pago' }
const classe = { PENDENTE: 'selo-neutro', ATRASADO: 'selo-erro', PAGO: 'selo-ok' }
const MEIOS = [['PIX', 'Pix'], ['CARTAO', 'Cartão'], ['DINHEIRO', 'Dinheiro'], ['TRANSFERENCIA', 'Transferência']]
</script>

<template>
  <section class="mx-auto flex max-w-3xl flex-col gap-6">
    <header class="flex flex-wrap items-end justify-between gap-4">
      <div>
        <h1 class="titulo-pagina">Financeiro</h1>
        <p class="mt-1 text-secundario">Mensalidades de todos os alunos.</p>
      </div>
      <div class="campo w-48"><label for="fin-filtro">Mostrar</label>
        <select id="fin-filtro" v-model="filtro" class="entrada">
          <option value="">Todas</option><option value="ATRASADO">Atrasadas</option><option value="PENDENTE">A vencer</option><option value="PAGO">Pagas</option>
        </select></div>
    </header>

    <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
    <div v-else-if="carregando && !lista.length" class="cartao h-20 animate-pulse" aria-busy="true"></div>
    <div v-else-if="!lista.length" class="cartao"><p class="font-display text-xl">Nada por aqui</p><p class="text-secundario">Nenhuma mensalidade com esse filtro.</p></div>
    <template v-else>
      <p class="text-secundario" role="status">{{ lista.length }} mensalidade{{ lista.length > 1 ? 's' : '' }} · {{ brl(total) }}</p>
      <ul class="flex flex-col gap-3" :class="carregando && 'opacity-60'">
        <li v-for="p in lista" :key="p.id" class="cartao flex flex-wrap items-center justify-between gap-3">
          <div>
            <p class="font-semibold">{{ p.nomeAluno }}</p>
            <p class="text-secundario">{{ brl(p.valor) }} · vence {{ dataCurta(p.vencimento) }}<span v-if="p.pagoEm"> · pago em {{ dataCurta(p.pagoEm) }} ({{ p.meio }})</span></p>
          </div>
          <div class="flex items-center gap-3">
            <span class="selo" :class="classe[p.situacao]">{{ rotulo[p.situacao] }}</span>
            <button v-if="p.situacao !== 'PAGO'" type="button" class="btn btn-contorno btn-pequeno" @click="baixa = p; meio = 'PIX'">Dar baixa</button>
          </div>
        </li>
      </ul>
    </template>

    <Janela :aberta="!!baixa" titulo="Registrar pagamento" @fechar="baixa = null">
      <p v-if="baixa" class="mb-4 text-secundario">{{ baixa.nomeAluno }} · {{ brl(baixa.valor) }}</p>
      <div class="campo mb-6"><label for="fin-meio">Como foi pago?</label>
        <select id="fin-meio" v-model="meio" class="entrada"><option v-for="m in MEIOS" :key="m[0]" :value="m[0]">{{ m[1] }}</option></select></div>
      <div class="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
        <button type="button" class="btn btn-sutil" @click="baixa = null">Voltar</button>
        <button type="button" class="btn btn-primario" :disabled="salvando" @click="darBaixa">Registrar pagamento</button>
      </div>
    </Janela>
  </section>
</template>
