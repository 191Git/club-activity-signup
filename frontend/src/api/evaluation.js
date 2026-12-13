import request from './request'

/** 活动评价分页列表（公开） */
export function fetchEvaluations(activityId, params) {
  return request.get(`/activities/${activityId}/evaluations`, { params })
}

/** 提交评价（需登录） */
export function createEvaluation(activityId, payload) {
  return request.post(`/activities/${activityId}/evaluations`, payload)
}
