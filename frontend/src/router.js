import { createRouter, createWebHashHistory } from 'vue-router'
import { sessao } from './api.js'

const rotas = [
  { path: '/', component: () => import('./views/Login.vue'), meta: { publica: true } },
  { path: '/home', component: () => import('./views/Home.vue') },
  { path: '/agendar', component: () => import('./views/Agendar.vue') },
  { path: '/agenda/:idPolo', component: () => import('./views/Agenda.vue'), props: true },
  { path: '/chamada', component: () => import('./views/Chamada.vue'), meta: { equipe: true } },
  { path: '/conversas', component: () => import('./views/Conversas.vue') },
  { path: '/pagamentos', component: () => import('./views/Pagamentos.vue') },
  { path: '/financeiro', component: () => import('./views/Financeiro.vue'), meta: { gestao: true } },
  { path: '/painel', component: () => import('./views/Painel.vue'), meta: { gestao: true } },
  { path: '/ficha/:id', component: () => import('./views/Ficha.vue'), props: true },
  { path: '/matricula/:id', component: () => import('./views/Matricula.vue'), props: true },
  { path: '/calendario/:usuarioId', component: () => import('./views/Calendario.vue'), props: true },
  { path: '/conta', component: () => import('./views/Conta.vue') },
  { path: '/chat/:id', component: () => import('./views/Chat.vue'), name: 'chat', props: true },
  { path: '/gerenciarPolos', component: () => import('./views/GerenciarPolos.vue'), meta: { admin: true } },
  { path: '/criarPolo', component: () => import('./views/CriarPolo.vue'), meta: { admin: true } },
  { path: '/criarPolo/:idPolo', component: () => import('./views/CriarPolo.vue'), props: true, meta: { admin: true } },
  { path: '/usuarios', component: () => import('./views/Usuarios.vue'), meta: { admin: true } },
  { path: '/:resto(.*)*', redirect: '/home' },
]

export const router = createRouter({ history: createWebHashHistory(), routes: rotas })

// Só esconde telas que o perfil não usa; quem protege os dados é o servidor.
router.beforeEach((to) => {
  if (!sessao.id && !to.meta.publica) return '/'
  if (sessao.id && to.path === '/') return '/home'
  if (to.meta.equipe && (!sessao.permissao || sessao.permissao === 'Aluno')) return '/home'
  if (to.meta.gestao && sessao.permissao !== 'Administrador' && sessao.permissao !== 'Recepcionista') return '/home'
  if (to.meta.admin && sessao.permissao !== 'Administrador') return '/home'
})
