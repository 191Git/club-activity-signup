import request from './request'

/** 报名：{ activityId, remark } */
export function signup(data) {
  return request.post('/registrations', data)
}

/** 取消本人报名 */
export function cancelRegistration(id) {
  return request.delete(`/registrations/${id}`)
}

/** 我的报名列表 */
export function fetchMyRegistrations() {
  return request.get('/registrations/mine')
}
