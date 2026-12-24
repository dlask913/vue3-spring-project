const baseUrl = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/+$/, '')

// 백엔드가 내려주는 경로(/image/..., /images/...)에 서버 주소를 붙인다
export const hostUrl = path => (path ? baseUrl + path : '')

export const won = price => `${Number(price ?? 0).toLocaleString('ko-KR')}원`

// 'YYYY-MM-DD hh:mm:ss' -> 'YYYY-MM-DD'
export const dateOnly = date => (date ? date.split(/[ T]/)[0] : '')

// 'YYYY-MM-DD hh:mm:ss.ffffff' -> 'YYYY-MM-DD hh:mm'
export const dateTime = date =>
  date ? date.replace('T', ' ').slice(0, 16) : ''

// 마감일(YYYY-MM-DD)까지 남은 일수. 마감일 당일은 0, 지났으면 음수
export const daysLeft = (deadline, now = new Date()) => {
  if (!deadline) return null
  const [year, month, day] = dateOnly(deadline).split('-').map(Number)
  const today = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate())
  return Math.round((Date.UTC(year, month - 1, day) - today) / 86400000)
}

export const deadlineLabel = days => {
  if (days === null) return ''
  if (days < 0) return '마감'
  if (days === 0) return '오늘 마감'
  if (days === 1) return '내일 마감'
  return `${days}일 남음`
}
