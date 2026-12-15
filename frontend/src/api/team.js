import request from './request'

/** 公开：全部已发布活动的组队招募 */
export function fetchTeams(params) {
  return request.get('/teams', { params })
}

/** 公开：队伍详情（成员为匿名昵称 + peerRef） */
export function fetchTeamDetail(id) {
  return request.get(`/teams/${id}`)
}

/** 已报名该活动的登录用户：发布队伍招募 */
export function createTeam(payload) {
  return request.post('/teams', payload)
}

/** 队员退出队伍 */
export function leaveTeam(id) {
  return request.post(`/teams/${id}/leave`)
}

/** 队长删除自己的队伍 */
export function deleteMyTeam(id) {
  return request.delete(`/teams/${id}/mine`)
}

/** 登录：加入队伍（同一事务内联动报名活动） */
export function joinTeam(id) {
  return request.post(`/teams/${id}/join`)
}

/** 管理员：解散队伍并通知队员 */
export function deleteTeam(id) {
  return request.delete(`/admin/teams/${id}`)
}
