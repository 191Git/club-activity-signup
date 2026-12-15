import request from './request'

/** 管理端单个活动完整详情（含审批意见与图片） */
export function fetchAdminActivity(id) {
  return request.get(`/admin/activities/${id}`)
}

/** 管理端分页列表：params = { keyword, status, page, size } */
export function fetchAdminActivities(params) {
  return request.get('/admin/activities', { params })
}

export function createActivity(data) {
  return request.post('/admin/activities', data)
}

export function updateActivity(id, data) {
  return request.put(`/admin/activities/${id}`, data)
}

export function deleteActivity(id) {
  return request.delete(`/admin/activities/${id}`)
}

export function submitActivity(id) {
  return request.post(`/admin/activities/${id}/submit`)
}

export function withdrawActivity(id) {
  return request.post(`/admin/activities/${id}/withdraw`)
}

export function publishActivity(id) {
  return request.post(`/admin/activities/${id}/publish`)
}
