<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { LogOut } from 'lucide-vue-next'
import { api, sessao, sair } from '../api.js'
import { dataBr } from '../mascaras.js'
import Confirmar from '../components/Confirmar.vue'

const router = useRouter()
const u = ref(null)
const erro = ref('')
const confirmando = ref(false)

onMounted(async () => {
  const r = await api('/usuario/eu')
  if (r.ok) u.value = r.data
  else erro.value = r.erro
})

async function sairDaConta() {
  confirmando.value = false
  await sair()
  router.push('/')
}
</script>

<template>
  <section class="mx-auto flex max-w-2xl flex-col gap-6">
    <h1 class="titulo-pagina">Minha conta</h1>
    <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
    <div v-else-if="!u" class="cartao animate-pulse"><div class="h-6 w-1/2 rounded bg-areia"></div><div class="mt-4 h-4 w-3/4 rounded bg-areia"></div></div>
    <template v-else>
      <div class="cartao">
        <p class="font-display text-2xl">{{ u.nome }}</p>
        <p class="text-secundario">{{ u.email }}</p>
        <span class="selo selo-neutro mt-2">{{ u.permissao }}</span>
      </div>
      <div class="cartao">
        <h2 class="mb-3 text-xl">Informações pessoais</h2>
        <dl class="grid grid-cols-[auto_1fr] gap-x-6 gap-y-2">
          <dt class="text-secundario">CPF</dt><dd>{{ u.cpf || '—' }}</dd>
          <dt class="text-secundario">Telefone</dt><dd>{{ u.telefone || '—' }}</dd>
          <dt class="text-secundario">Nascimento</dt><dd>{{ dataBr(u.dataNasc) || '—' }}</dd>
          <dt class="text-secundario">Membro desde</dt><dd>{{ dataBr(u.dataCad) || '—' }}</dd>
        </dl>
      </div>
      <div v-if="u.endereco" class="cartao">
        <h2 class="mb-3 text-xl">Endereço</h2>
        <p>{{ u.endereco.rua }}, {{ u.endereco.numero }}<span v-if="u.endereco.complemento"> · {{ u.endereco.complemento }}</span></p>
        <p>{{ u.endereco.bairro }} · {{ u.endereco.cidade }}/{{ u.endereco.estado }}</p>
        <p class="text-secundario">{{ u.endereco.cep }}</p>
      </div>
      <div v-if="u.permissao === 'Aluno'" class="cartao flex flex-wrap items-center justify-between gap-3">
        <div><h2 class="text-xl">Ficha de saúde</h2><p class="text-secundario">Conte ao instrutor o que ele precisa saber.</p></div>
        <button type="button" class="btn btn-contorno" @click="router.push(`/ficha/${sessao.id}`)">Abrir ficha</button>
      </div>
      <button type="button" class="btn btn-contorno self-start" @click="confirmando = true"><LogOut :size="18" aria-hidden="true" /> Sair da conta</button>
    </template>
    <Confirmar :aberta="confirmando" titulo="Sair da conta?" texto="Você precisará entrar de novo para ver suas aulas." confirmar="Sair" :perigo="false"
      @confirmar="sairDaConta" @fechar="confirmando = false" />
  </section>
</template>
