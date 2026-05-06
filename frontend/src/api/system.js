import http from './http'

export function fetchPublicFeatureSwitches() {
  return http.get('/api/system/features')
}

export function fetchAdminFeatureSwitches() {
  return http.get('/api/admin/system/features')
}

export function updateAdminFeatureSwitch(featureKey, payload) {
  return http.put(`/api/admin/system/features/${featureKey}`, payload)
}
