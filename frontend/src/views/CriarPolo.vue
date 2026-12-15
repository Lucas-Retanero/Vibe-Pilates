<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft, Plus, Trash2 } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import { api } from '../api.js'
import { cep, moeda, moedaParaNumero, soDigitos, DIAS, RECORRENCIAS } from '../mascaras.js'

const props = defineProps({ idPolo: String })
const router = useRouter()
const editando = !!props.idPolo

const etapa = ref(1)
const erro = ref('')
const salvando = ref(false)
const usuarios = ref([])
const polo = reactive({
  idPolo: props.idPolo || null, idUsuario: null, nome: '',
  endereco: { rua: '', numero: '', bairro: '', cidade: '', estado: '', cep: '' },
  aulasDisponiveis: [], planosDisponiveis: [],
})
const equipe = computed(() => usuarios.value.filter((u) => u.permissao !== 'Aluno'))

onMounted(async () => {
  const ur = await api('/usuario')
  if (ur.ok) usuarios.value = ur.data
  else erro.value = ur.erro
  if (editando) {
    const r = await api(`/polo/${props.idPolo}`)
    if (!r.ok) { erro.value = r.erro; return }
    Object.assign(polo, r.data, { endereco: { ...polo.endereco, ...(r.data.endereco || {}) } })
    polo.planosDisponiveis = (r.data.planosDisponiveis || []).map((p) => ({ ...p, preco: moeda(parseFloat(p.preco)) }))
    polo.aulasDisponiveis = r.data.aulasDisponiveis || []
  }
})

function avancar() {
  erro.value = ''
  if (etapa.value === 1 && !polo.idUsuario) { erro.value = 'Escolha quem é o responsável pela unidade.'; return }
  etapa.value++
}

const addAula = () => polo.aulasDisponiveis.push({ modalidade: '', diadasemana: '', horarios: [] })
const addHorario = (a) => a.horarios.push({ horaInicio: '', horaFim: '', professor: null })
const addPlano = () => polo.planosDisponiveis.push({ nome: '', recorrencia: '', preco: '' })
const mascararPreco = (p, v) => { const d = soDigitos(v); p.preco = d ? moeda(parseInt(d, 10) / 100) : '' }

async function salvar() {
  erro.value = ''
  salvando.value = true
  const corpo = JSON.parse(JSON.stringify(polo))
  corpo.planosDisponiveis = corpo.planosDisponiveis.map((p) => ({ ...p, preco: moedaParaNumero(p.preco) }))
  const r = await api(editando ? `/polo/${polo.idPolo}` : '/polo', { method: editando ? 'PUT' : 'POST', corpo })
  salvando.value = false
  if (!r.ok) { erro.value = r.erro; return }
  toast.success(editando ? 'Unidade atualizada' : 'Unidade criada')
  router.push('/gerenciarPolos')
}

const passos = ['Dados', 'Aulas', 'Planos']
</script>

<template>
  <section class="mx-auto flex max-w-2xl flex-col gap-6">
    <button type="button" class="btn btn-sutil self-start" @click="router.push('/gerenciarPolos')"><ArrowLeft :size="18" aria-hidden="true" /> Voltar</button>
    <h1 class="titulo-pagina">{{ editando ? 'Editar unidade' : 'Nova unidade' }}</h1>

    <ol class="flex gap-2 text-sm" aria-label="Etapas">
      <li v-for="(p, i) in passos" :key="p" class="flex-1 rounded-full px-3 py-1.5 text-center font-medium"
        :class="etapa === i + 1 ? 'bg-argila text-papel' : 'bg-areia text-secundario'" :aria-current="etapa === i + 1 ? 'step' : undefined">{{ p }}</li>
    </ol>

    <form class="flex flex-col gap-6" @submit.prevent="etapa < 3 ? avancar() : salvar()">
      <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>

      <template v-if="etapa === 1">
        <div class="cartao flex flex-col gap-4">
          <div class="campo"><label for="p-nome">Nome da unidade</label><input id="p-nome" v-model="polo.nome" class="entrada" required /></div>
          <div class="campo"><label for="p-cep">CEP</label>
            <input id="p-cep" class="entrada" inputmode="numeric" :value="polo.endereco.cep" required pattern="\d{5}-\d{3}" title="CEP no formato 12345-678" placeholder="12345-678" @input="polo.endereco.cep = cep($event.target.value)" /></div>
          <div class="campo"><label for="p-rua">Rua</label><input id="p-rua" v-model="polo.endereco.rua" class="entrada" required /></div>
          <div class="grid grid-cols-2 gap-3">
            <div class="campo"><label for="p-num">Número</label><input id="p-num" v-model="polo.endereco.numero" class="entrada" required /></div>
            <div class="campo"><label for="p-bairro">Bairro</label><input id="p-bairro" v-model="polo.endereco.bairro" class="entrada" required /></div>
          </div>
          <div class="grid grid-cols-[1fr_6rem] gap-3">
            <div class="campo"><label for="p-cid">Cidade</label><input id="p-cid" v-model="polo.endereco.cidade" class="entrada" required /></div>
            <div class="campo"><label for="p-uf">Estado</label><input id="p-uf" v-model="polo.endereco.estado" class="entrada" maxlength="2" placeholder="SP" required /></div>
          </div>
        </div>
        <div class="cartao campo">
          <label for="p-resp">Responsável</label>
          <select id="p-resp" v-model="polo.idUsuario" class="entrada" required>
            <option :value="null" disabled>Escolha alguém da equipe</option>
            <option v-for="u in equipe" :key="u.idUsuario" :value="u.idUsuario">{{ u.nome }} ({{ u.email }})</option>
          </select>
        </div>
      </template>

      <template v-else-if="etapa === 2">
        <p v-if="!polo.aulasDisponiveis.length" class="cartao text-secundario">Nenhuma aula ainda. Adicione a primeira.</p>
        <div v-for="(a, i) in polo.aulasDisponiveis" :key="i" class="cartao flex flex-col gap-4">
          <div class="flex items-center justify-between"><h2 class="text-xl">Aula {{ i + 1 }}</h2>
            <button type="button" class="btn btn-sutil btn-pequeno text-erro" @click="polo.aulasDisponiveis.splice(i, 1)"><Trash2 :size="16" aria-hidden="true" /> Remover<span class="sr-only"> aula {{ i + 1 }}</span></button></div>
          <div class="grid gap-3 sm:grid-cols-2">
            <div class="campo"><label :for="`a-mod-${i}`">Modalidade</label><input :id="`a-mod-${i}`" v-model="a.modalidade" class="entrada" placeholder="Reformer, Solo…" required /></div>
            <div class="campo"><label :for="`a-dia-${i}`">Dia da semana</label>
              <select :id="`a-dia-${i}`" v-model="a.diadasemana" class="entrada" required><option disabled value="">Escolha</option><option v-for="d in DIAS" :key="d">{{ d }}</option></select></div>
          </div>
          <div v-for="(h, j) in a.horarios" :key="j" class="rounded-xl border border-linha p-3">
            <div class="mb-2 flex items-center justify-between"><h3 class="font-sans text-base font-semibold">Horário {{ j + 1 }}</h3>
              <button type="button" class="btn btn-sutil btn-pequeno text-erro" @click="a.horarios.splice(j, 1)"><Trash2 :size="16" aria-hidden="true" /> Remover<span class="sr-only"> horário {{ j + 1 }}</span></button></div>
            <div class="grid gap-3 sm:grid-cols-3">
              <div class="campo"><label :for="`h-i-${i}-${j}`">Início</label><input :id="`h-i-${i}-${j}`" v-model="h.horaInicio" type="time" class="entrada" required /></div>
              <div class="campo"><label :for="`h-f-${i}-${j}`">Fim</label><input :id="`h-f-${i}-${j}`" v-model="h.horaFim" type="time" class="entrada" required /></div>
              <div class="campo"><label :for="`h-p-${i}-${j}`">Professor(a)</label>
                <select :id="`h-p-${i}-${j}`" v-model="h.professor" class="entrada" required><option :value="null" disabled>Escolha</option><option v-for="u in equipe" :key="u.idUsuario" :value="u.nome">{{ u.nome }}</option></select></div>
            </div>
          </div>
          <button type="button" class="btn btn-contorno btn-pequeno self-start" @click="addHorario(a)"><Plus :size="16" aria-hidden="true" /> Adicionar horário</button>
        </div>
        <button type="button" class="btn btn-contorno self-start" @click="addAula"><Plus :size="18" aria-hidden="true" /> Adicionar aula</button>
      </template>

      <template v-else>
        <p v-if="!polo.planosDisponiveis.length" class="cartao text-secundario">Nenhum plano ainda. Adicione o primeiro.</p>
        <div v-for="(p, i) in polo.planosDisponiveis" :key="i" class="cartao flex flex-col gap-4">
          <div class="flex items-center justify-between"><h2 class="text-xl">Plano {{ i + 1 }}</h2>
            <button type="button" class="btn btn-sutil btn-pequeno text-erro" @click="polo.planosDisponiveis.splice(i, 1)"><Trash2 :size="16" aria-hidden="true" /> Remover<span class="sr-only"> plano {{ i + 1 }}</span></button></div>
          <div class="grid gap-3 sm:grid-cols-3">
            <div class="campo"><label :for="`pl-n-${i}`">Nome</label><input :id="`pl-n-${i}`" v-model="p.nome" class="entrada" required /></div>
            <div class="campo"><label :for="`pl-r-${i}`">Recorrência</label>
              <select :id="`pl-r-${i}`" v-model="p.recorrencia" class="entrada" required><option disabled value="">Escolha</option><option v-for="r in RECORRENCIAS" :key="r">{{ r }}</option></select></div>
            <div class="campo"><label :for="`pl-p-${i}`">Preço</label>
              <input :id="`pl-p-${i}`" class="entrada" inputmode="numeric" :value="p.preco" placeholder="R$ 0,00" required @input="mascararPreco(p, $event.target.value)" /></div>
          </div>
        </div>
        <button type="button" class="btn btn-contorno self-start" @click="addPlano"><Plus :size="18" aria-hidden="true" /> Adicionar plano</button>
      </template>

      <div class="flex flex-col-reverse gap-2 sm:flex-row sm:justify-between">
        <button v-if="etapa > 1" type="button" class="btn btn-sutil" @click="etapa--"><ArrowLeft :size="18" aria-hidden="true" /> Voltar</button><span v-else></span>
        <button type="submit" class="btn btn-primario" :disabled="salvando">{{ etapa < 3 ? 'Avançar' : salvando ? 'Salvando…' : editando ? 'Salvar alterações' : 'Criar unidade' }}</button>
      </div>
    </form>
  </section>
</template>
