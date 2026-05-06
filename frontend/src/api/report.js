import http from './http'

export function createContentReport(payload) {
  return http.post('/api/reports', payload)
}
