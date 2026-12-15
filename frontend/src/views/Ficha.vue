<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ArrowLeft } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import { api, sessao } from '../api.js'
import { dataCurta } from '../mascaras.js'

const props = defineProps({ id: String })
const router = useRouter()
const rota = useRoute()
const ficha = ref(null)
const nome = ref(String(rota.query.nome || ''))
const salvando = ref(false)
const erro = ref('')

// Instrutor lê; só o próprio aluno e a recepção editam.
const podeEditar = computed(() => props.id === sessao.id || ['Administrador', 'Recepcionista'].includes(sessao.permissao))

onMounted(async () => {
  const r = await api(`/alunos/${props.id}/ficha`)
  if (!r.ok) { erro.value = r.erro; return }
  ficha.value = r.data
})

async function salvar() {
  salvando.value = true
  const { restricoes, observacoes, consentimento } = ficha.value
  const r = await api(`/alunos/${props.id}/ficha`, { method: 'PUT', corpo: { restricoes, observacoes, consentimento } })
  salvando.value = false
  if (r.ok) { ficha.value = r.data; toast.success('Ficha salva') } else toast.error(r.erro)
}
</script>

<template>
  <section class="mx-auto flex max-w-2xl flex-col gap-6">
    <button type="button" class="btn btn-sutil self-start" @click="router.back()"><ArrowLeft :size="18" aria-hidden="true" /> Voltar</button>
    <header>
      <h1 class="titulo-pagina">Ficha de saúde</h1>
      <p v-if="nome" class="mt-1 text-secundario">{{ nome }}</p>
    </header>
    <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
    <div v-else-if="!ficha" class="cartao h-40 animate-pulse" aria-busy="true"></div>
    <form v-else class="cartao flex flex-col gap-5" @submit.prevent="salvar">
      <div class="campo"><label for="f-restr">Restrições e condições de saúde</label>
        <textarea id="f-restr" v-model="ficha.restricoes" class="entrada min-h-28" maxlength="1000" :disabled="!podeEditar" placeholder="Lesões, cirurgias, gravidez, pressão, dores…"></textarea>
        <p class="text-sm text-secundario">O instrutor lê isto antes da aula.</p></div>
      <div class="campo"><label for="f-obs">Observações</label>
        <textarea id="f-obs" v-model="ficha.observacoes" class="entrada min-h-24" maxlength="1000" :disabled="!podeEditar"></textarea></div>
      <label class="flex items-start gap-3">
        <input v-model="ficha.consentimento" type="checkbox" class="mt-1 size-5 accent-argila" :disabled="!podeEditar" />
        <span>Autorizo o estúdio a usar estas informações de saúde só para adaptar minhas aulas.
          <span v-if="ficha.consentimentoEm" class="block text-sm text-secundario">Autorizado em {{ dataCurta(ficha.consentimentoEm) }}</span></span>
      </label>
      <button v-if="podeEditar" type="submit" class="btn btn-primario self-start" :disabled="salvando">Salvar ficha</button>
    </form>
  </section>
</template>
