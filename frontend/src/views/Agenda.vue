<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft, ChevronLeft, ChevronRight, Check } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import { api } from '../api.js'
import { iso, daqui, segundaDe, diaCurto, diaLongo, jaComecou } from '../mascaras.js'
import Confirmar from '../components/Confirmar.vue'

const props = defineProps({ idPolo: String })
const router = useRouter()

const hoje = iso(new Date())
const semana = ref(segundaDe(hoje))
const dia = ref(hoje)
const nomePolo = ref('')
const aulas = ref([])
const carregando = ref(true)
const erro = ref('')
const trabalhando = ref(null)
const cancelando = ref(null)

const dias = computed(() => Array.from({ length: 7 }, (_, i) => daqui(semana.value, i)))
const doDia = computed(() => aulas.value.filter((a) => a.data === dia.value))

async function carregar() {
  carregando.value = true
  const r = await api(`/aulas?unidade=${props.idPolo}&de=${semana.value}&ate=${daqui(semana.value, 6)}`)
  carregando.value = false
  if (r.ok) { aulas.value = r.data; erro.value = '' } else erro.value = r.erro
}

onMounted(async () => {
  const p = await api(`/polo/${props.idPolo}`)
  if (p.ok) nomePolo.value = p.data.nome
  carregar()
})

function mudarSemana(n) {
  semana.value = daqui(semana.value, 7 * n)
  dia.value = n === 0 ? hoje : semana.value
}
watch(semana, carregar)

async function reservar(a) {
  trabalhando.value = a.id
  const r = await api(`/aulas/${a.id}/reservas`, { method: 'POST' })
  trabalhando.value = null
  if (r.ok) toast.success('Aula reservada')
  else toast.error(r.erro)
  carregar()
}

async function cancelar() {
  const a = cancelando.value
  cancelando.value = null
  trabalhando.value = a.id
  const r = await api(`/reservas/${a.minhaReserva}`, { method: 'DELETE' })
  trabalhando.value = null
  if (r.ok) toast.success('Reserva cancelada')
  else toast.error(r.erro)
  carregar()
}

const vagasTexto = (a) => (a.vagas === 0 ? 'Lotada' : a.vagas === 1 ? '1 vaga' : `${a.vagas} vagas`)
</script>

<template>
  <section class="mx-auto flex max-w-2xl flex-col gap-6">
    <button type="button" class="btn btn-sutil self-start" @click="router.push('/agendar')"><ArrowLeft :size="18" aria-hidden="true" /> Unidades</button>
    <header>
      <h1 class="titulo-pagina">Agenda</h1>
      <p class="mt-1 text-secundario">{{ nomePolo }}</p>
    </header>

    <div class="flex items-center gap-2">
      <button type="button" class="flex size-11 items-center justify-center rounded-full hover:bg-areia" aria-label="Semana anterior" @click="mudarSemana(-1)"><ChevronLeft :size="22" aria-hidden="true" /></button>
      <ol class="grid flex-1 grid-cols-7 gap-1" aria-label="Dias da semana">
        <li v-for="d in dias" :key="d">
          <button type="button" class="flex min-h-14 w-full flex-col items-center justify-center rounded-xl text-xs font-medium capitalize transition-colors"
            :class="d === dia ? 'bg-argila text-papel' : d === hoje ? 'bg-areia' : 'hover:bg-areia'" :aria-pressed="d === dia" @click="dia = d">
            {{ diaCurto(d) }}
          </button>
        </li>
      </ol>
      <button type="button" class="flex size-11 items-center justify-center rounded-full hover:bg-areia" aria-label="Próxima semana" @click="mudarSemana(1)"><ChevronRight :size="22" aria-hidden="true" /></button>
    </div>

    <h2 class="text-xl first-letter:uppercase">{{ diaLongo(dia) }}</h2>

    <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
    <div v-else-if="carregando && !aulas.length" class="cartao h-24 animate-pulse" aria-busy="true"></div>
    <div v-else-if="!doDia.length" class="cartao">
      <p class="font-display text-xl">Sem aulas neste dia</p>
      <p class="text-secundario">Escolha outro dia da semana.</p>
    </div>
    <ul v-else class="flex flex-col gap-3" :class="carregando && 'opacity-60'">
      <li v-for="a in doDia" :key="a.id" class="cartao flex flex-wrap items-center justify-between gap-3">
        <div>
          <p class="font-display text-xl">{{ a.horaInicio }} <span class="font-sans text-base text-secundario">às {{ a.horaFim }}</span></p>
          <p>{{ a.modalidade }} <span class="text-secundario">· {{ a.professor }}</span></p>
          <p class="mt-1 flex items-center gap-2">
            <span class="selo" :class="a.vagas === 0 ? 'selo-erro' : 'selo-neutro'">{{ vagasTexto(a) }}</span>
            <span v-if="a.minhaReserva" class="selo selo-ok"><Check :size="14" class="mr-1" aria-hidden="true" /> Reservada</span>
          </p>
        </div>
        <button v-if="a.minhaReserva" type="button" class="btn btn-contorno btn-pequeno" :disabled="trabalhando === a.id || jaComecou(a.data, a.horaInicio)" @click="cancelando = a">Cancelar</button>
        <button v-else type="button" class="btn btn-primario btn-pequeno" :disabled="trabalhando === a.id || a.vagas === 0 || jaComecou(a.data, a.horaInicio)" @click="reservar(a)">
          {{ jaComecou(a.data, a.horaInicio) ? 'Encerrada' : a.vagas === 0 ? 'Lotada' : 'Reservar' }}
        </button>
      </li>
    </ul>

    <Confirmar :aberta="!!cancelando" titulo="Cancelar reserva?" :texto="cancelando ? `${cancelando.modalidade}, ${diaLongo(cancelando.data)} às ${cancelando.horaInicio}. O cancelamento só é possível até 3 horas antes da aula.` : ''" confirmar="Cancelar reserva" @confirmar="cancelar" @fechar="cancelando = null" />
  </section>
</template>
