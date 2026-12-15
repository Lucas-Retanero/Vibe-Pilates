<script setup>
import { ref, computed, onMounted } from 'vue'
import { Pencil, Trash2 } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import { api, sessao } from '../api.js'
import { PERFIS } from '../mascaras.js'
import Janela from '../components/Janela.vue'
import Confirmar from '../components/Confirmar.vue'

const usuarios = ref([])
const carregando = ref(true)
const erro = ref('')
const filtro = ref('Todos')
const editando = ref(null)
const novaPermissao = ref('')
const novoEstado = ref(true)
const excluindo = ref(null)

const visiveis = computed(() => (filtro.value === 'Todos' ? usuarios.value : usuarios.value.filter((u) => u.permissao === filtro.value)))

onMounted(async () => {
  const r = await api('/usuario')
  if (r.ok) usuarios.value = r.data
  else erro.value = r.erro
  carregando.value = false
})

function editar(u) { editando.value = u; novaPermissao.value = u.permissao; novoEstado.value = u.estado }

async function salvar() {
  const u = editando.value
  const r = await api(`/usuario/${u.idUsuario}`, { method: 'PUT', corpo: { permissao: novaPermissao.value, estado: novoEstado.value } })
  if (!r.ok) { toast.error(r.erro); return }
  u.permissao = novaPermissao.value
  u.estado = novoEstado.value
  editando.value = null
  toast.success('Usuário atualizado')
}

async function excluir() {
  const u = excluindo.value
  excluindo.value = null
  const r = await api(`/usuario/${u.idUsuario}`, { method: 'DELETE' })
  if (!r.ok) { toast.error(r.erro); return }
  usuarios.value = usuarios.value.filter((x) => x.idUsuario !== u.idUsuario)
  toast.success('Usuário excluído')
}
</script>

<template>
  <section class="flex flex-col gap-6">
    <header class="flex flex-wrap items-end justify-between gap-4">
      <h1 class="titulo-pagina">Usuários</h1>
      <div class="campo w-full sm:w-56">
        <label for="filtro">Filtrar por perfil</label>
        <select id="filtro" v-model="filtro" class="entrada"><option>Todos</option><option v-for="p in PERFIS" :key="p">{{ p }}</option></select>
      </div>
    </header>

    <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
    <p v-else-if="carregando" class="text-secundario" aria-busy="true">Carregando…</p>
    <p v-else-if="!visiveis.length" class="cartao text-secundario">Nenhum usuário com este perfil.</p>

    <ul v-else class="flex flex-col gap-3">
      <li v-for="u in visiveis" :key="u.idUsuario" class="cartao flex flex-wrap items-center justify-between gap-3">
        <div class="min-w-0">
          <p class="truncate font-semibold">{{ u.nome }}</p>
          <p class="truncate text-sm text-secundario">{{ u.email }}<span v-if="u.telefone"> · {{ u.telefone }}</span></p>
          <p class="mt-1 flex gap-2"><span class="selo selo-neutro">{{ u.permissao }}</span><span class="selo" :class="u.estado ? 'selo-ok' : 'selo-erro'">{{ u.estado ? 'Ativo' : 'Inativo' }}</span></p>
        </div>
        <div class="flex gap-2">
          <button type="button" class="btn btn-contorno btn-pequeno" @click="editar(u)"><Pencil :size="16" aria-hidden="true" /> Editar<span class="sr-only"> {{ u.nome }}</span></button>
          <button v-if="u.idUsuario !== sessao.id" type="button" class="btn btn-sutil btn-pequeno text-erro" @click="excluindo = u"><Trash2 :size="16" aria-hidden="true" /> Excluir<span class="sr-only"> {{ u.nome }}</span></button>
        </div>
      </li>
    </ul>

    <Janela :aberta="!!editando" :titulo="editando ? `Editar ${editando.nome}` : ''" @fechar="editando = null">
      <form class="flex flex-col gap-4" @submit.prevent="salvar">
        <div class="campo"><label for="perfil">Perfil</label><select id="perfil" v-model="novaPermissao" class="entrada"><option v-for="p in PERFIS" :key="p">{{ p }}</option></select></div>
        <label class="flex min-h-11 items-center gap-3"><input v-model="novoEstado" type="checkbox" class="size-5 accent-argila" /> Conta ativa</label>
        <div class="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <button type="button" class="btn btn-sutil" @click="editando = null">Cancelar</button>
          <button type="submit" class="btn btn-primario">Salvar</button>
        </div>
      </form>
    </Janela>

    <Confirmar :aberta="!!excluindo" titulo="Excluir usuário?" :texto="excluindo ? `${excluindo.nome} será removido e não poderá mais entrar. Isso não pode ser desfeito.` : ''" confirmar="Excluir"
      @confirmar="excluir" @fechar="excluindo = null" />
  </section>
</template>
