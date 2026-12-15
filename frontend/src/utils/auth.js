const USER_KEY = 'sams_user'

export function readAuth() {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? JSON.parse(raw) : null
  } catch (e) {
    return null
  }
}

export function writeAuth(data) {
  localStorage.setItem(USER_KEY, JSON.stringify(data))
}

export function clearAuth() {
  localStorage.removeItem(USER_KEY)
}

export function readToken() {
  const data = readAuth()
  return data && data.token ? data.token : ''
}

export function readProfile() {
  const data = readAuth()
  return data && data.profile ? data.profile : null
}
