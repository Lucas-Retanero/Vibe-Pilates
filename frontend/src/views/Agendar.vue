<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { MessageCircle, MapPin, ArrowLeft } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import { api, sessao } from '../api.js'
import { telefone, cpf, cep, moeda } from '../mascaras.js'
import Janela from '../components/Janela.vue'

const router = useRouter()
const polos = ref([])
const carregando = ref(true)
const erroLista = ref('')

onMounted(async () => {
  const r = await api('/polo')
  if (r.ok && Array.isArray(r.data)) {
    polos.value = await Promise.all(r.data.map(async (p) => {
      let responsavel = null
      if (p.idUsuario) {
        const u = await api(`/usuario/${p.idUsuario}`)
        responsavel = u.ok ? u.data.nome : null
      }
      return { ...p, responsavel }
    }))
  } else if (r.status !== 404) {
    erroLista.value = r.erro
  }
  carregando.value = false
})

const menorPreco = (p) => {
  const nums = (p.planosDisponiveis || []).map((x) => parseFloat(x.preco)).filter((n) => !Number.isNaN(n))
  return nums.length ? moeda(Math.min(...nums)) : null
}

// --- cadastro completo, exigido antes da primeira matrícula ---
const poloEscolhido = ref(null)
const aviso = ref(false)
const form = ref(false)
const etapa = ref(1)
const salvando = ref(false)
const erroForm = ref('')
const vazio = () => ({ telefone: '', cpf: '', dataNasc: '', cep: '', rua: '', numero: '', complemento: '', bairro: '', cidade: '', estado: '' })
const d = reactive(vazio())

async function matricular(polo) {
  const r = await api('/usuario/eu')
  if (!r.ok) { toast.error(r.erro); return }
  poloEscolhido.value = polo
  if (r.data.endereco == null) {
    aviso.value = true
  } else {
    router.push(`/matricula/${polo.idPolo}`)
  }
}

function fecharForm() {
  form.value = false
  aviso.value = false
  etapa.value = 1
  erroForm.value = ''
  Object.assign(d, vazio())
}

async function salvarCadastro() {
  erroForm.value = ''
  salvando.value = true
  const r = await api(`/usuario/${sessao.id}`, {
    method: 'PUT',
    corpo: {
      telefone: d.telefone, cpf: d.cpf, dataNasc: d.dataNasc,
      endereco: { cep: d.cep, rua: d.rua, numero: d.numero, complemento: d.complemento, bairro: d.bairro, cidade: d.cidade, estado: d.estado },
    },
  })
  salvando.value = false
  if (!r.ok) { erroForm.value = r.erro; return }
  const id = poloEscolhido.value.idPolo
  fecharForm()
  toast.success('Cadastro finalizado')
  router.push(`/matricula/${id}`)
}

function conversar(polo) {
  if (!polo.idUsuario || !polo.responsavel) { toast.error('Esta unidade ainda não tem alguém para conversar.'); return }
  router.push(`/chat/${polo.idUsuario}`)
}
</script>

<template>
  <section class="flex flex-col gap-6">
    <header>
      <h1 class="titulo-pagina">Agendar aula</h1>
      <p class="mt-1 text-secundario">Escolha a unidade onde você quer praticar.</p>
    </header>

    <div v-if="carregando" class="grid gap-4 sm:grid-cols-2" aria-busy="true">
      <div v-for="n in 2" :key="n" class="cartao h-44 animate-pulse"><div class="h-6 w-2/3 rounded bg-areia"></div><div class="mt-4 h-4 w-1/2 rounded bg-areia"></div></div>
    </div>
    <p v-else-if="erroLista" class="aviso aviso-erro" role="alert">{{ erroLista }}</p>
    <div v-else-if="!polos.length" class="cartao text-center">
      <p class="font-display text-xl">Nenhuma unidade disponível agora</p>
      <p class="mt-1 text-secundario">Volte em breve ou fale com a recepção.</p>
    </div>
    <ul v-else class="grid gap-4 sm:grid-cols-2">
      <li v-for="p in polos" :key="p.idPolo" class="cartao flex flex-col gap-4">
        <div>
          <h2 class="text-2xl">{{ p.nome }}</h2>
          <p v-if="p.responsavel" class="text-secundario">Recepção: {{ p.responsavel }}</p>
          <p v-if="p.endereco" class="mt-2 flex items-start gap-2 text-sm text-secundario">
            <MapPin :size="16" class="mt-0.5 shrink-0" aria-hidden="true" />{{ p.endereco.rua }}, {{ p.endereco.numero }} · {{ p.endereco.cidade }}/{{ p.endereco.estado }}
          </p>
          <p v-if="menorPreco(p)" class="mt-3 text-sm">A partir de <strong class="text-argila">{{ menorPreco(p) }}</strong></p>
        </div>
        <div class="mt-auto flex flex-wrap gap-2">
          <button type="button" class="btn btn-primario" @click="router.push(`/agenda/${p.idPolo}`)">Ver agenda e reservar</button>
          <button type="button" class="btn btn-contorno" @click="matricular(p)">Fazer matrícula</button>
          <button type="button" class="btn btn-contorno" @click="conversar(p)"><MessageCircle :size="18" aria-hidden="true" /> Falar com a recepção</button>
        </div>
      </li>
    </ul>

    <Janela :aberta="aviso && !form" titulo="Quase lá!" @fechar="aviso = false">
      <p class="mb-6 text-secundario">Antes de começar sua matrícula, precisamos de algumas informações do seu perfil.</p>
      <div class="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
        <button type="button" class="btn btn-sutil" @click="aviso = false">Agora não</button>
        <button type="button" class="btn btn-primario" @click="form = true">Prosseguir</button>
      </div>
    </Janela>

    <Janela :aberta="form" titulo="Finalizar cadastro" @fechar="fecharForm">
      <form class="flex flex-col gap-4" @submit.prevent="etapa === 1 ? (etapa = 2) : salvarCadastro()">
        <p class="text-sm text-secundario">Etapa {{ etapa }} de 2</p>
        <p v-if="erroForm" class="aviso aviso-erro" role="alert">{{ erroForm }}</p>
        <template v-if="etapa === 1">
          <div class="campo"><label for="f-tel">Celular</label>
            <input id="f-tel" class="entrada" type="tel" inputmode="tel" autocomplete="tel" :value="d.telefone" placeholder="(11) 91234-5678" required pattern="\(\d{2}\) \d{4,5}-\d{4}" title="Telefone no formato (11) 91234-5678" @input="d.telefone = telefone($event.target.value)" /></div>
          <div class="campo"><label for="f-cpf">CPF</label>
            <input id="f-cpf" class="entrada" inputmode="numeric" :value="d.cpf" placeholder="123.456.789-00" required pattern="\d{3}\.\d{3}\.\d{3}-\d{2}" title="CPF no formato 123.456.789-00" @input="d.cpf = cpf($event.target.value)" /></div>
          <div class="campo"><label for="f-nasc">Data de nascimento</label>
            <input id="f-nasc" v-model="d.dataNasc" class="entrada" type="date" autocomplete="bday" required max="2100-12-31" /></div>
          <button type="submit" class="btn btn-primario">Avançar</button>
        </template>
        <template v-else>
          <div class="campo"><label for="f-cep">CEP</label>
            <input id="f-cep" class="entrada" inputmode="numeric" autocomplete="postal-code" :value="d.cep" placeholder="12345-678" required pattern="\d{5}-\d{3}" title="CEP no formato 12345-678" @input="d.cep = cep($event.target.value)" /></div>
          <div class="campo"><label for="f-rua">Rua</label><input id="f-rua" v-model="d.rua" class="entrada" autocomplete="address-line1" required /></div>
          <div class="grid grid-cols-2 gap-3">
            <div class="campo"><label for="f-num">Número</label><input id="f-num" v-model="d.numero" class="entrada" required /></div>
            <div class="campo"><label for="f-comp">Complemento</label><input id="f-comp" v-model="d.complemento" class="entrada" placeholder="Apto, bloco…" /></div>
          </div>
          <div class="campo"><label for="f-bairro">Bairro</label><input id="f-bairro" v-model="d.bairro" class="entrada" required /></div>
          <div class="grid grid-cols-[1fr_6rem] gap-3">
            <div class="campo"><label for="f-cid">Cidade</label><input id="f-cid" v-model="d.cidade" class="entrada" autocomplete="address-level2" required /></div>
            <div class="campo"><label for="f-uf">Estado</label><input id="f-uf" v-model="d.estado" class="entrada" autocomplete="address-level1" maxlength="2" required placeholder="SP" /></div>
          </div>
          <div class="flex flex-col-reverse gap-2 sm:flex-row sm:justify-between">
            <button type="button" class="btn btn-sutil" @click="etapa = 1"><ArrowLeft :size="18" aria-hidden="true" /> Voltar</button>
            <button type="submit" class="btn btn-primario" :disabled="salvando">{{ salvando ? 'Salvando…' : 'Finalizar cadastro' }}</button>
          </div>
        </template>
      </form>
    </Janela>
  </section>
</template>
