export function formatDateTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

export function formatDate(value) {
  if (!value) return '-'
  return String(value).slice(0, 10)
}

export function localDate(date = new Date()) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export function scoreNumber(score) {
  if (score == null || (typeof score === 'string' && !score.trim())) return null
  if (typeof score !== 'number' && typeof score !== 'string') return NaN
  const text = String(score).trim()
  if (!/^\d+(\.\d{1,2})?$/.test(text)) return NaN
  const value = Number(text)
  return Number.isFinite(value) && value <= 100 ? value : NaN
}

export function formatScore(score) {
  const value = scoreNumber(score)
  if (value === null) return '未录入'
  return Number.isNaN(value) ? '异常数据' : value.toFixed(2)
}

export function scoreLevel(score) {
  const value = scoreNumber(score)
  if (value === null) return '未录入'
  if (Number.isNaN(value)) return '异常数据'
  if (value >= 90) return '优秀'
  if (value >= 80) return '良好'
  if (value >= 70) return '中等'
  if (value >= 60) return '及格'
  return '不及格'
}

export function scoreTagType(score) {
  const value = scoreNumber(score)
  if (value === null || Number.isNaN(value)) return 'info'
  if (value >= 90) return 'success'
  if (value >= 80) return 'primary'
  if (value >= 70) return 'warning'
  if (value >= 60) return 'info'
  return 'danger'
}

export function fixed(value, digits = 2) {
  const number = Number(value)
  return Number.isNaN(number) ? '0.00' : number.toFixed(digits)
}
