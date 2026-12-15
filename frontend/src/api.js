import { reactive } from 'vue'

const CHAVES = ['usuarioId', 'usuarioNome', 'usuarioEmail', 'usuarioPermissao']

// Dados de exibição da sessão. Quem protege os dados é o servidor (cookie de login).
export const sessao = reactive({
  id: localStorage.getItem('usuarioId'),
  nome: localStorage.getItem('usuarioNome'),
  email: localStorage.getItem('usuarioEmail'),
  permissao: localStorage.getItem('usuarioPermissao'),
})

export function iniciarSessao(u) {
  sessao.id = u.idUsuario
  sessao.nome = u.nome
  sessao.email = u.email
  sessao.permissao = u.permissao
  localStorage.setItem('usuarioId', u.idUsuario)
  localStorage.setItem('usuarioNome', u.nome)
  localStorage.setItem('usuarioEmail', u.email)
  localStorage.setItem('usuarioPermissao', u.permissao)
}

export function limparSessao() {
  CHAVES.forEach((c) => localStorage.removeItem(c))
  sessao.id = sessao.nome = sessao.email = sessao.permissao = null
}

export const ehAdmin = () => sessao.permissao === 'Administrador'
export const ehEquipe = () => !!sessao.permissao && sessao.permissao !== 'Aluno'

function tokenCsrf() {
  const c = document.cookie.split('; ').find((x) => x.startsWith('XSRF-TOKEN='))
  return c ? decodeURIComponent(c.split('=')[1]) : null
}

/**
 * Chamada à API. Devolve { ok, status, data, erro }. `erro` já vem em português,
 * pronto para mostrar. Se a sessão expirar, volta para o login.
 */
export async function api(url, { method = 'GET', corpo } = {}) {
  const headers = {}
  if (corpo !== undefined) headers['Content-Type'] = 'application/json'
  if (method !== 'GET') {
    const t = tokenCsrf()
    if (t) headers['X-XSRF-TOKEN'] = t
  }
  let res
  try {
    res = await fetch(url, { method, headers, body: corpo !== undefined ? JSON.stringify(corpo) : undefined })
  } catch {
    return { ok: false, status: 0, data: null, erro: 'Não foi possível falar com o servidor. Verifique sua conexão.' }
  }
  const texto = await res.text()
  let data = texto
  try { data = texto ? JSON.parse(texto) : null } catch { /* resposta em texto puro */ }

  if (res.status === 401 && !url.includes('/usuario/login')) {
    limparSessao()
    if (location.hash !== '#/') location.hash = '#/'
  }
  const erro = res.ok ? null
    : (data && (data.error || data.mensagem || data.message)) || (typeof data === 'string' && data) || `Erro ${res.status}`
  return { ok: res.ok, status: res.status, data, erro }
}

export async function sair() {
  await api('/usuario/logout', { method: 'POST' })
  limparSessao()
}
