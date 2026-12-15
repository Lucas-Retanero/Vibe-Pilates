<script setup>
import { ref, computed, onMounted } from 'vue'
import FullCalendar from '@fullcalendar/vue3'
import dayGridPlugin from '@fullcalendar/daygrid'
import timeGridPlugin from '@fullcalendar/timegrid'
import interactionPlugin from '@fullcalendar/interaction'
import ptBr from '@fullcalendar/core/locales/pt-br'
import { api } from '../api.js'
import { DIAS } from '../mascaras.js'
import Janela from '../components/Janela.vue'

const props = defineProps({ usuarioId: String })
const eventos = ref([])
const carregando = ref(true)
const erro = ref('')
const detalhe = ref(null)

const SEMANAS = { mensal: 4, bimestral: 8, trimestral: 12, semestral: 24, anual: 48 }

onMounted(async () => {
  const r = await api(`/matricula/usuario/${props.usuarioId}`)
  if (r.ok && Array.isArray(r.data)) {
    const hoje = new Date()
    const lista = []
    for (const m of r.data) {
      const semanas = SEMANAS[(m.plano?.recorrencia || '').toLowerCase()] || 4
      for (const a of m.aulasSelecionadas || []) {
        const alvo = DIAS.indexOf(a.diaSemana)
        if (alvo < 0 || !a.horario?.horaInicio || !a.horario?.horaFim) continue
        const base = new Date(hoje)
        base.setDate(hoje.getDate() + ((alvo - hoje.getDay() + 7) % 7))
        for (let i = 0; i < semanas; i++) {
          const dia = new Date(base)
          dia.setDate(base.getDate() + 7 * i)
          const ds = `${dia.getFullYear()}-${String(dia.getMonth() + 1).padStart(2, '0')}-${String(dia.getDate()).padStart(2, '0')}`
          lista.push({
            title: `${a.modalidade} · ${a.horario.professor}`,
            start: `${ds}T${a.horario.horaInicio}`, end: `${ds}T${a.horario.horaFim}`,
            backgroundColor: '#895644', textColor: '#FFFCF8',
            extendedProps: { modalidade: a.modalidade, professor: a.horario.professor, dia: a.diaSemana, inicio: a.horario.horaInicio, fim: a.horario.horaFim },
          })
        }
      }
    }
    eventos.value = lista
  } else if (r.status !== 404) {
    erro.value = r.erro
  }
  carregando.value = false
})

const celular = window.matchMedia('(max-width: 767px)').matches
const opcoes = computed(() => ({
  plugins: [dayGridPlugin, timeGridPlugin, interactionPlugin],
  initialView: celular ? 'timeGridDay' : 'timeGridWeek',
  locale: ptBr,
  nowIndicator: true,
  height: 'auto',
  allDaySlot: false,
  slotMinTime: '06:00:00',
  slotMaxTime: '22:00:00',
  scrollTime: '07:00:00',
  headerToolbar: { left: 'prev,next today', center: 'title', right: 'dayGridMonth,timeGridWeek,timeGridDay' },
  buttonText: { today: 'Hoje', month: 'Mês', week: 'Semana', day: 'Dia' },
  events: eventos.value,
  eventClick: (info) => { detalhe.value = info.event.extendedProps },
}))
</script>

<template>
  <section class="flex flex-col gap-6">
    <h1 class="titulo-pagina">Calendário</h1>
    <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
    <p v-else-if="carregando" class="text-secundario" aria-busy="true">Carregando suas aulas…</p>
    <template v-else>
      <div v-if="!eventos.length" class="cartao flex flex-col items-start gap-3">
        <p class="font-display text-xl">Nenhuma aula marcada ainda</p>
        <p class="text-secundario">Quando você fizer uma matrícula, as aulas aparecem aqui.</p>
        <router-link to="/agendar" class="btn btn-primario">Agendar aula</router-link>
      </div>
      <div class="cartao p-2 sm:p-4"><FullCalendar :options="opcoes" /></div>
    </template>

    <Janela :aberta="!!detalhe" titulo="Detalhes da aula" @fechar="detalhe = null">
      <dl v-if="detalhe" class="mb-6 grid grid-cols-[auto_1fr] gap-x-6 gap-y-2">
        <dt class="text-secundario">Modalidade</dt><dd>{{ detalhe.modalidade }}</dd>
        <dt class="text-secundario">Professor(a)</dt><dd>{{ detalhe.professor }}</dd>
        <dt class="text-secundario">Dia</dt><dd>{{ detalhe.dia }}</dd>
        <dt class="text-secundario">Horário</dt><dd>{{ detalhe.inicio }} – {{ detalhe.fim }}</dd>
      </dl>
      <div class="flex justify-end"><button type="button" class="btn btn-primario" @click="detalhe = null">Fechar</button></div>
    </Janela>
  </section>
</template>
