import request from './request'

/** 活动分页列表：params = { page, size, keyword, category, status } */
export function fetchActivities(params) {
  return request.get('/activities', { params })
}

/** 活动详情 */
export function fetchActivity(id) {
  return request.get(`/activities/${id}`)
}

/** 搜索（与列表同构，message 不同） */
export function searchActivities(params) {
  return request.get('/search', { params })
}

/** 浏览数 +1（进入详情页停留 5 秒后调用一次） */
export function reportView(id) {
  return request.post(`/activities/${id}/view`)
}

/** 活动详情页的组队招募（公开只读，DTO 不含联系方式） */
export function fetchActivityTeams(id) {
  return request.get(`/activities/${id}/teams`)
}
