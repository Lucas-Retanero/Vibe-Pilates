<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft, MessageCircle } from 'lucide-vue-next'
import { api, sessao } from '../api.js'
import { moeda } from '../mascaras.js'
import Janela from '../components/Janela.vue'

const props = defineProps({ id: String })
const router = useRouter()

const polo = ref(null)
const responsavel = ref('')
const carregando = ref(true)
const erroCarga = ref('')
const erro = ref('')
const enviando = ref(false)
const concluida = ref(false)

const frequencia = ref('')
const escolhidas = reactive({}) // chave "modalidade|dia" -> índice do horário ('' enquanto não escolhido)
const planoIdx = ref('')

const limite = computed(() => ({ '1x por semana': 1, '2x por semana': 2, '3x por semana': 3 }[frequencia.value] || 0))
const chave = (a) => `${a.modalidade}|${a.diadasemana}`
const qtd = computed(() => Object.keys(escolhidas).length)

onMounted(async () => {
  const r = await api(`/polo/${props.id}`)
  if (!r.ok) { erroCarga.value = r.erro; carregando.value = false; return }
  polo.value = r.data
  const u = await api(`/usuario/${r.data.idUsuario}`)
  responsavel.value = u.ok ? u.data.nome : ''
  carregando.value = false
})

function trocarFrequencia() {
  Object.keys(escolhidas).forEach((k) => delete escolhidas[k])
  erro.value = ''
}

function alternar(a, marcado) {
  const k = chave(a)
  if (!marcado) { delete escolhidas[k]; erro.value = ''; return }
  if (qtd.value >= limite.value) { erro.value = `Você pode escolher até ${limite.value} aula(s). Desmarque uma para trocar.`; return }
  escolhidas[k] = ''
  erro.value = ''
}

const hora = (h) => (typeof h === 'string' ? h.slice(0, 5) : h ? `${String(h.hour).padStart(2, '0')}:${String(h.minute).padStart(2, '0')}` : '')

async function enviar() {
  erro.value = ''
  if (!limite.value) { erro.value = 'Escolha quantas vezes por semana você quer vir.'; return }
  const aulas = polo.value.aulasDisponiveis
    .filter((a) => chave(a) in escolhidas && escolhidas[chave(a)] !== '')
    .map((a) => ({ modalidade: a.modalidade, diaSemana: a.diadasemana, horario: a.horarios[escolhidas[chave(a)]] }))
  if (!aulas.length) { erro.value = 'Escolha pelo menos uma aula e o horário dela.'; return }
  if (planoIdx.value === '') { erro.value = 'Escolha um plano.'; return }
  const plano = polo.value.planosDisponiveis[planoIdx.value]

  enviando.value = true
  const r = await api('/matricula', {
    method: 'POST',
    corpo: { idUsuario: sessao.id, idPolo: polo.value.idPolo, frequencia: frequencia.value, plano: { ...plano, preco: String(plano.preco) }, aulasSelecionadas: aulas },
  })
  enviando.value = false
  if (!r.ok) { erro.value = r.erro; return }
  concluida.value = true
}
</script>

<template>
  <section class="mx-auto flex max-w-2xl flex-col gap-6">
    <button type="button" class="btn btn-sutil self-start" @click="router.push('/agendar')"><ArrowLeft :size="18" aria-hidden="true" /> Voltar</button>
    <h1 class="titulo-pagina">Matrícula</h1>

    <p v-if="carregando" class="text-secundario" aria-busy="true">Carregando a unidade…</p>
    <p v-else-if="erroCarga" class="aviso aviso-erro" role="alert">{{ erroCarga }}</p>

    <form v-else class="flex flex-col gap-6" @submit.prevent="enviar">
      <div class="cartao">
        <h2 class="text-2xl">{{ polo.nome }}</h2>
        <p v-if="responsavel" class="text-secundario">Recepção: {{ responsavel }}</p>
        <p v-if="polo.endereco" class="text-secundario">{{ [`${polo.endereco.rua}, ${polo.endereco.numero}`, polo.endereco.bairro, `${polo.endereco.cidade}/${polo.endereco.estado}`].filter(Boolean).join(' · ') }}</p>
      </div>

      <fieldset class="cartao flex flex-col gap-3">
        <legend class="px-1 font-display text-xl">Quantas vezes por semana?</legend>
        <div class="grid gap-2 sm:grid-cols-3">
          <label v-for="f in ['1x por semana', '2x por semana', '3x por semana']" :key="f"
            class="flex min-h-11 cursor-pointer items-center justify-center rounded-xl border-[1.5px] px-3 font-medium transition-colors"
            :class="frequencia === f ? 'border-argila bg-areia text-argila' : 'border-borda bg-papel'">
            <input v-model="frequencia" type="radio" name="freq" :value="f" class="sr-only" required @change="trocarFrequencia" /> {{ f }}
          </label>
        </div>
        <router-link v-if="polo.idUsuario" :to="`/chat/${polo.idUsuario}`" class="inline-flex min-h-11 items-center gap-2 self-start text-sm text-argila underline underline-offset-4">
          <MessageCircle :size="16" aria-hidden="true" /> Precisa de outro combinado? Fale com a recepção
        </router-link>
      </fieldset>

      <fieldset class="cartao flex flex-col gap-4">
        <legend class="px-1 font-display text-xl">Aulas</legend>
        <p class="ajuda">{{ limite ? `Escolha até ${limite} aula(s) e o horário de cada uma.` : 'Escolha a frequência para liberar as aulas.' }}</p>
        <p v-if="!polo.aulasDisponiveis?.length" class="text-secundario">Esta unidade ainda não cadastrou aulas.</p>
        <div v-for="a in polo.aulasDisponiveis" :key="chave(a)" class="rounded-xl border border-linha p-3">
          <label class="flex min-h-11 items-center gap-3 font-medium">
            <input type="checkbox" class="size-5 accent-argila" :checked="chave(a) in escolhidas" :disabled="!limite" @change="alternar(a, $event.target.checked)" />
            {{ a.modalidade }} · {{ a.diadasemana }}
          </label>
          <div v-if="chave(a) in escolhidas" class="campo mt-2">
            <label :for="'h-' + chave(a)" class="sr-only">Horário de {{ a.modalidade }} {{ a.diadasemana }}</label>
            <select :id="'h-' + chave(a)" v-model="escolhidas[chave(a)]" class="entrada">
              <option disabled value="">Escolha um horário</option>
              <option v-for="(h, i) in a.horarios" :key="i" :value="i">{{ hora(h.horaInicio) }} às {{ hora(h.horaFim) }} ({{ h.professor }})</option>
            </select>
          </div>
        </div>
      </fieldset>

      <fieldset class="cartao flex flex-col gap-3">
        <legend class="px-1 font-display text-xl">Plano</legend>
        <p v-if="!polo.planosDisponiveis?.length" class="text-secundario">Esta unidade ainda não cadastrou planos.</p>
        <label v-for="(p, i) in polo.planosDisponiveis" :key="i"
          class="flex min-h-12 cursor-pointer items-center justify-between gap-3 rounded-xl border-[1.5px] px-4 py-2 transition-colors"
          :class="planoIdx === i ? 'border-argila bg-areia' : 'border-borda bg-papel'">
          <span><input v-model="planoIdx" type="radio" name="plano" :value="i" class="sr-only" /><span class="font-semibold">{{ p.nome }}</span> <span class="text-secundario">· {{ p.recorrencia }}</span></span>
          <span class="font-semibold text-argila">{{ moeda(p.preco) }}</span>
        </label>
      </fieldset>

      <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
      <button type="submit" class="btn btn-primario" :disabled="enviando">{{ enviando ? 'Enviando…' : 'Finalizar matrícula' }}</button>
    </form>

    <Janela :aberta="concluida" titulo="Matrícula realizada" @fechar="router.push('/home')">
      <p class="mb-6 text-secundario">Sua matrícula está registrada. Suas aulas já aparecem no calendário.</p>
      <div class="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
        <button type="button" class="btn btn-sutil" @click="router.push('/home')">Ir para o início</button>
        <button type="button" class="btn btn-primario" @click="router.push(`/calendario/${sessao.id}`)">Ver meu calendário</button>
      </div>
    </Janela>
  </section>
</template>
