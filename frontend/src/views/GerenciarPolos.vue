<script setup>
import { ref, onMounted } from 'vue'
import { Plus, Pencil, Trash2 } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import { api } from '../api.js'
import Confirmar from '../components/Confirmar.vue'

const polos = ref([])
const carregando = ref(true)
const erro = ref('')
const excluindo = ref(null)

onMounted(async () => {
  const [pr, ur] = await Promise.all([api('/polo'), api('/usuario')])
  const nomes = ur.ok ? Object.fromEntries(ur.data.map((u) => [u.idUsuario, u.nome])) : {}
  if (pr.ok) polos.value = pr.data.map((p) => ({ ...p, responsavel: nomes[p.idUsuario] || '—' }))
  else if (pr.status !== 404) erro.value = pr.erro
  carregando.value = false
})

async function excluir() {
  const p = excluindo.value
  excluindo.value = null
  const r = await api(`/polo/${p.idPolo}`, { method: 'DELETE' })
  if (!r.ok) { toast.error(r.erro); return }
  polos.value = polos.value.filter((x) => x.idPolo !== p.idPolo)
  toast.success('Unidade excluída')
}
</script>

<template>
  <section class="flex flex-col gap-6">
    <header class="flex flex-wrap items-center justify-between gap-4">
      <h1 class="titulo-pagina">Unidades</h1>
      <router-link to="/criarPolo" class="btn btn-primario"><Plus :size="18" aria-hidden="true" /> Nova unidade</router-link>
    </header>

    <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
    <p v-else-if="carregando" class="text-secundario" aria-busy="true">Carregando…</p>
    <div v-else-if="!polos.length" class="cartao flex flex-col items-start gap-3">
      <p class="font-display text-xl">Nenhuma unidade cadastrada</p>
      <p class="text-secundario">Cadastre a primeira unidade, com suas aulas, horários e planos.</p>
      <router-link to="/criarPolo" class="btn btn-primario">Cadastrar unidade</router-link>
    </div>
    <ul v-else class="flex flex-col gap-3">
      <li v-for="p in polos" :key="p.idPolo" class="cartao flex flex-wrap items-center justify-between gap-3">
        <div class="min-w-0">
          <p class="font-display text-xl">{{ p.nome }}</p>
          <p class="text-sm text-secundario">{{ p.endereco?.rua }}, {{ p.endereco?.numero }} · {{ p.endereco?.cidade }}</p>
          <p class="text-sm text-secundario">Responsável: {{ p.responsavel }}</p>
        </div>
        <div class="flex gap-2">
          <router-link :to="`/criarPolo/${p.idPolo}`" class="btn btn-contorno btn-pequeno"><Pencil :size="16" aria-hidden="true" /> Editar<span class="sr-only"> {{ p.nome }}</span></router-link>
          <button type="button" class="btn btn-sutil btn-pequeno text-erro" @click="excluindo = p"><Trash2 :size="16" aria-hidden="true" /> Excluir<span class="sr-only"> {{ p.nome }}</span></button>
        </div>
      </li>
    </ul>

    <Confirmar :aberta="!!excluindo" titulo="Excluir unidade?" :texto="excluindo ? `${excluindo.nome} será removida com suas aulas e planos. Isso não pode ser desfeito.` : ''" confirmar="Excluir"
      @confirmar="excluir" @fechar="excluindo = null" />
  </section>
</template>
