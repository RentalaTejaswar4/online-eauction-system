import api from './api'

export function mediaUrl(path) {
  if (!path) return ''
  if (api.defaults.baseURL?.startsWith('/')) {
    return new URL(path, window.location.origin).toString()
  }
  try {
    return new URL(path, api.defaults.baseURL).toString()
  } catch {
    return path
  }
}
