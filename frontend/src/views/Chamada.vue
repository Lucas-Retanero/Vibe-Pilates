<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { toast } from 'vue-sonner'
import { api } from '../api.js'
import { iso, diaLongo, jaComecou } from '../mascaras.js'

const router = useRouter()
const polos = ref([])
const idPolo = ref('')
const data = ref(iso(new Date()))
const aulas = ref([])
const aula = ref(null)
const alunos = ref([])
const carregando = ref(false)
const erro = ref('')

onMounted(async () => {
  const r = await api('/polo')
  if (r.ok) { polos.value = r.data; idPolo.value = r.data[0]?.idPolo || '' }
})

async function carregarAulas() {
  aula.value = null
  alunos.value = []
  if (!idPolo.value) return
  carregando.value = true
  const r = await api(`/aulas?unidade=${idPolo.value}&de=${data.value}&ate=${data.value}`)
  carregando.value = false
  if (r.ok) { aulas.value = r.data; erro.value = '' } else erro.value = r.erro
}
watch([idPolo, data], carregarAulas)
watch(idPolo, (v, antigo) => { if (antigo === '' && v) carregarAulas() })

async function abrir(a) {
  aula.value = a
  const r = await api(`/aulas/${a.id}/reservas`)
  alunos.value = r.ok ? r.data : []
  if (!r.ok) toast.error(r.erro)
}

async function marcar(al, situacao) {
  const r = await api(`/aulas/${aula.value.id}/presencas`, { method: 'PUT', corpo: [{ idUsuario: al.idUsuario, situacao }] })
  if (!r.ok) { toast.error(r.erro); return }
  al.situacao = situacao
}

const iniciou = computed(() => aula.value && jaComecou(aula.value.data, aula.value.horaInicio))
const rotulo = { CONFIRMADA: 'Reservada', PRESENTE: 'Presente', FALTA: 'Faltou' }
</script>

<template>
  <section class="mx-auto flex max-w-3xl flex-col gap-6">
    <header>
      <h1 class="titulo-pagina">Chamada</h1>
      <p class="mt-1 text-secundario">Marque quem veio em cada aula.</p>
    </header>

    <div class="grid gap-4 sm:grid-cols-2">
      <div class="campo"><label for="ch-polo">Unidade</label>
        <select id="ch-polo" v-model="idPolo" class="entrada"><option v-for="p in polos" :key="p.idPolo" :value="p.idPolo">{{ p.nome }}</option></select></div>
      <div class="campo"><label for="ch-data">Dia</label><input id="ch-data" v-model="data" type="date" class="entrada" /></div>
    </div>

    <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
    <p v-else-if="carregando" class="text-secundario" aria-busy="true">Carregando…</p>
    <div v-else-if="!aulas.length" class="cartao"><p class="font-display text-xl">Sem aulas em {{ diaLongo(data) }}</p></div>

    <div v-else class="grid gap-6 md:grid-cols-[16rem_1fr]">
      <ul class="flex flex-col gap-2" aria-label="Aulas do dia">
        <li v-for="a in aulas" :key="a.id">
          <button type="button" class="cartao w-full text-left transition-colors hover:bg-areia" :class="aula?.id === a.id && 'border-argila bg-areia'" :aria-pressed="aula?.id === a.id" @click="abrir(a)">
            <span class="block font-display text-lg">{{ a.horaInicio }} · {{ a.modalidade }}</span>
            <span class="text-sm text-secundario">{{ a.professor }} · {{ a.vagasOcupadas }}/{{ a.capacidade }} reservas</span>
          </button>
        </li>
      </ul>

      <div v-if="aula" class="cartao">
        <h2 class="mb-1 text-xl">{{ aula.modalidade }} às {{ aula.horaInicio }}</h2>
        <p v-if="!iniciou" class="aviso aviso-ok mb-3">A chamada abre quando a aula começa.</p>
        <p v-if="!alunos.length" class="text-secundario">Ninguém reservou esta aula.</p>
        <ul v-else class="divide-y divide-linha">
          <li v-for="al in alunos" :key="al.id" class="flex flex-wrap items-center justify-between gap-2 py-3">
            <span><span class="font-semibold">{{ al.nomeAluno }}</span> <span class="selo ml-2" :class="al.situacao === 'PRESENTE' ? 'selo-ok' : al.situacao === 'FALTA' ? 'selo-erro' : 'selo-neutro'">{{ rotulo[al.situacao] }}</span></span>
            <span class="flex flex-wrap gap-2">
              <button type="button" class="btn btn-sutil btn-pequeno" @click="router.push({ path: `/ficha/${al.idUsuario}`, query: { nome: al.nomeAluno } })">Ficha</button>
              <button type="button" class="btn btn-pequeno" :class="al.situacao === 'PRESENTE' ? 'btn-primario' : 'btn-contorno'" :disabled="!iniciou" @click="marcar(al, 'PRESENTE')">Presente</button>
              <button type="button" class="btn btn-pequeno" :class="al.situacao === 'FALTA' ? 'btn-perigo' : 'btn-contorno'" :disabled="!iniciou" @click="marcar(al, 'FALTA')">Faltou</button>
            </span>
          </li>
        </ul>
      </div>
      <p v-else class="text-secundario">Escolha uma aula para ver a lista.</p>
    </div>
  </section>
</template>
