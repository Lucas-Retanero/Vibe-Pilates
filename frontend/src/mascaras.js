export const soDigitos = (v) => String(v ?? '').replace(/\D/g, '')

export function telefone(v) {
  const d = soDigitos(v).slice(0, 11)
  if (d.length <= 2) return d ? `(${d}` : ''
  if (d.length <= 6) return `(${d.slice(0, 2)}) ${d.slice(2)}`
  if (d.length <= 10) return `(${d.slice(0, 2)}) ${d.slice(2, 6)}-${d.slice(6)}`
  return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`
}

export function cpf(v) {
  const d = soDigitos(v).slice(0, 11)
  return d.replace(/(\d{3})(\d)/, '$1.$2').replace(/(\d{3})(\d)/, '$1.$2').replace(/(\d{3})(\d{1,2})$/, '$1-$2')
}

export function cep(v) {
  const d = soDigitos(v).slice(0, 8)
  return d.length > 5 ? `${d.slice(0, 5)}-${d.slice(5)}` : d
}

export function moeda(v) {
  const n = typeof v === 'number' ? v : parseFloat(String(v ?? '').replace(/R\$\s?/g, '').replace(/\./g, '').replace(',', '.'))
  if (Number.isNaN(n)) return ''
  return n.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
}

// "R$ 1.289,00" -> 1289
export function moedaParaNumero(v) {
  const n = parseFloat(String(v ?? '').replace(/[R$\s.]/g, '').replace(',', '.'))
  return Number.isNaN(n) ? 0 : n
}

export function dataBr(iso) {
  if (!iso) return ''
  return new Date(iso).toLocaleDateString('pt-BR', { timeZone: 'UTC' })
}

export const DIAS = ['Domingo', 'Segunda-feira', 'Terça-feira', 'Quarta-feira', 'Quinta-feira', 'Sexta-feira', 'Sábado']
export const RECORRENCIAS = ['Mensal', 'Bimestral', 'Trimestral', 'Semestral', 'Anual']
export const PERFIS = ["Aluno", "Recepcionista", "Instrutor", "Administrador"]

// Datas locais como texto ISO (2026-12-21), sem passar por UTC.
export const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
export const daqui = (iso8601, dias) => { const d = new Date(`${iso8601}T12:00:00`); d.setDate(d.getDate() + dias); return iso(d) }
export const segundaDe = (iso8601) => { const d = new Date(`${iso8601}T12:00:00`); d.setDate(d.getDate() - ((d.getDay() + 6) % 7)); return iso(d) }
export const diaCurto = (iso8601) => new Date(`${iso8601}T12:00:00`).toLocaleDateString('pt-BR', { weekday: 'short', day: '2-digit' }).replace('.', '')
export const diaLongo = (iso8601) => new Date(`${iso8601}T12:00:00`).toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' })
export const jaComecou = (data, hora) => new Date(`${data}T${hora}:00`) <= new Date()

export const brl = (v) => Number(v).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
export const dataCurta = (iso8601) => (iso8601 ? new Date(`${iso8601}T12:00:00`).toLocaleDateString('pt-BR') : '—')
