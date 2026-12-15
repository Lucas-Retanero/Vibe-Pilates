<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { Eye, EyeOff } from 'lucide-vue-next'
import { api, iniciarSessao } from '../api.js'
import { telefone as mascaraTelefone } from '../mascaras.js'
import foto from '../assets/login-arco.jpg'

const router = useRouter()
const modo = ref('login') // login | cadastro | recuperacao
const verSenha = ref(false)
const carregando = ref(false)
const erro = ref('')
const aviso = ref('')

const login = reactive({ email: '', senha: '' })
const cadastro = reactive({ nome: '', email: '', telefone: '', senha: '', aceite: false })

function trocar(m) {
  modo.value = m
  erro.value = ''
  aviso.value = ''
  verSenha.value = false
}

async function entrar() {
  erro.value = ''
  carregando.value = true
  const r = await api('/usuario/login', { method: 'POST', corpo: { email: login.email.trim(), senha: login.senha } })
  carregando.value = false
  if (!r.ok) { erro.value = r.erro; return }
  iniciarSessao(r.data.usuario)
  router.replace('/home')
}

async function criarConta() {
  erro.value = ''
  carregando.value = true
  const r = await api('/usuario', {
    method: 'POST',
    corpo: { nome: cadastro.nome, email: cadastro.email, telefone: cadastro.telefone || null, senha: cadastro.senha },
  })
  carregando.value = false
  if (!r.ok) { erro.value = r.erro; return }
  login.email = cadastro.email
  login.senha = ''
  trocar('login')
  aviso.value = 'Conta criada. Entre com seu e-mail e sua senha.'
}
</script>

<template>
  <div class="relative isolate flex min-h-dvh items-center justify-center overflow-hidden bg-argila px-4 py-10">
    <svg class="pointer-events-none absolute inset-0 -z-10 h-full w-full" viewBox="0 0 1200 800" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      <path d="M0 620 C 200 540 360 700 600 620 S 1000 520 1200 600 V800 H0Z" fill="#9A6350" />
      <path d="M0 700 C 240 640 420 760 680 690 S 1040 620 1200 690 V800 H0Z" fill="#7B4B3B" />
      <path d="M0 120 C 220 60 420 190 640 110 S 1000 40 1200 130" fill="none" stroke="#C47E68" stroke-width="2" opacity=".6" />
      <path d="M0 160 C 220 100 420 230 640 150 S 1000 80 1200 170" fill="none" stroke="#C47E68" stroke-width="2" opacity=".35" />
    </svg>

    <main id="conteudo" class="w-full max-w-md rounded-[2rem] bg-linho p-6 shadow-2xl sm:p-9" tabindex="-1">
      <div class="mb-6 flex items-center gap-4">
        <img :src="foto" alt="" width="64" height="80" class="h-20 w-16 rounded-t-full object-cover" />
        <div>
          <p class="font-script text-4xl leading-none text-terracota">Vibe</p>
          <p class="font-display text-2xl text-argila">Pilates</p>
        </div>
      </div>

      <!-- Entrar -->
      <form v-if="modo === 'login'" class="flex flex-col gap-4" @submit.prevent="entrar" novalidate>
        <h1 class="text-3xl">Que bom ver você</h1>
        <p v-if="aviso" class="aviso aviso-ok" role="status">{{ aviso }}</p>
        <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
        <div class="campo">
          <label for="l-email">E-mail</label>
          <input id="l-email" v-model="login.email" class="entrada" type="email" autocomplete="username" inputmode="email" required />
        </div>
        <div class="campo">
          <label for="l-senha">Senha</label>
          <div class="relative">
            <input id="l-senha" v-model="login.senha" class="entrada pr-12" :type="verSenha ? 'text' : 'password'" autocomplete="current-password" required />
            <button type="button" class="absolute right-1 top-1/2 flex size-10 -translate-y-1/2 items-center justify-center rounded-full text-secundario hover:bg-areia"
              :aria-label="verSenha ? 'Ocultar senha' : 'Mostrar senha'" :aria-pressed="verSenha" @click="verSenha = !verSenha">
              <component :is="verSenha ? EyeOff : Eye" :size="20" aria-hidden="true" />
            </button>
          </div>
        </div>
        <button type="submit" class="btn btn-primario mt-1" :disabled="carregando || !login.email || !login.senha">
          {{ carregando ? 'Entrando…' : 'Entrar' }}
        </button>
        <div class="flex flex-wrap justify-between gap-2 text-sm">
          <button type="button" class="min-h-11 text-argila underline underline-offset-4" @click="trocar('recuperacao')">Esqueci minha senha</button>
          <button type="button" class="min-h-11 text-argila underline underline-offset-4" @click="trocar('cadastro')">Criar conta</button>
        </div>
      </form>

      <!-- Criar conta -->
      <form v-else-if="modo === 'cadastro'" class="flex flex-col gap-4" @submit.prevent="criarConta">
        <h1 class="text-3xl">Criar conta</h1>
        <p v-if="erro" class="aviso aviso-erro" role="alert">{{ erro }}</p>
        <div class="campo">
          <label for="c-nome">Nome</label>
          <input id="c-nome" v-model="cadastro.nome" class="entrada" autocomplete="name" required maxlength="120" />
        </div>
        <div class="campo">
          <label for="c-email">E-mail</label>
          <input id="c-email" v-model="cadastro.email" class="entrada" type="email" autocomplete="email" inputmode="email" required />
        </div>
        <div class="campo">
          <label for="c-tel">Celular <span class="font-normal text-secundario">(opcional)</span></label>
          <input id="c-tel" :value="cadastro.telefone" class="entrada" type="tel" autocomplete="tel" inputmode="tel" placeholder="(11) 91234-5678"
            @input="cadastro.telefone = mascaraTelefone($event.target.value)" />
        </div>
        <div class="campo">
          <label for="c-senha">Senha</label>
          <div class="relative">
            <input id="c-senha" v-model="cadastro.senha" class="entrada pr-12" :type="verSenha ? 'text' : 'password'" autocomplete="new-password" minlength="8" maxlength="72" required aria-describedby="c-ajuda" />
            <button type="button" class="absolute right-1 top-1/2 flex size-10 -translate-y-1/2 items-center justify-center rounded-full text-secundario hover:bg-areia"
              :aria-label="verSenha ? 'Ocultar senha' : 'Mostrar senha'" :aria-pressed="verSenha" @click="verSenha = !verSenha">
              <component :is="verSenha ? EyeOff : Eye" :size="20" aria-hidden="true" />
            </button>
          </div>
          <p id="c-ajuda" class="ajuda">Use pelo menos 8 caracteres.</p>
        </div>
        <label class="flex min-h-11 items-start gap-3 text-sm">
          <input v-model="cadastro.aceite" type="checkbox" class="mt-1 size-5 accent-argila" required />
          <span>Concordo que o estúdio use meus dados para gerir minhas aulas e falar comigo.</span>
        </label>
        <button type="submit" class="btn btn-primario" :disabled="carregando || !cadastro.aceite">{{ carregando ? 'Criando…' : 'Criar conta' }}</button>
        <button type="button" class="min-h-11 text-sm text-argila underline underline-offset-4" @click="trocar('login')">Já tenho conta</button>
      </form>

      <!-- Recuperar senha -->
      <div v-else class="flex flex-col gap-4">
        <h1 class="text-3xl">Esqueceu a senha?</h1>
        <p class="text-secundario">O envio automático por e-mail ainda não está disponível. Fale com a recepção do estúdio e ela redefine sua senha.</p>
        <button type="button" class="btn btn-contorno" @click="trocar('login')">Voltar para entrar</button>
      </div>
    </main>
  </div>
</template>
