import request from './request'

/** 讨论区：公开读取 */
export function fetchComments(activityId) {
  return request.get(`/activities/${activityId}/comments`)
}

/** 发表留言（需登录） */
export function createComment(activityId, content) {
  return request.post(`/activities/${activityId}/comments`, { content })
}

/** 获取评论作者内部引用（用于私信，页面不显示数字） */
export function fetchCommentPeer(commentId) {
  return request.get(`/comments/${commentId}/peer`)
}

/** 举报评论 */
export function reportComment(commentId, reason) {
  return request.post(`/comments/${commentId}/report`, { reason })
}

/** 我的会话列表 */
export function fetchConversations() {
  return request.get('/messages/conversations')
}

/** 与某人的聊天记录 */
export function fetchMessages(peerId) {
  return request.get(`/messages/${peerId}`)
}

/** 发送私信 */
export function sendMessage(payload) {
  return request.post('/messages', payload)
}

/** 我的黑名单 */
export function fetchBlocks() {
  return request.get('/blocks')
}

/** 解除拉黑 */
export function unblockUser(userId) {
  return request.delete(`/blocks/${userId}`)
}

/** 管理端举报列表 */
export function fetchReports(params) {
  return request.get('/admin/reports', { params })
}

/** 处理举报：DISMISS / DELETE_TARGET */
export function handleReport(id, action, handleRemark) {
  return request.post(`/admin/reports/${id}/handle`, { action, handleRemark })
}

/** 期待/撒花点击 */
export function celebrate(activityId, type) {
  return request.post(`/activities/${activityId}/celebrate`, { type })
}

/** 公开的期待/撒花计数 */
export function fetchCelebrationCounts(activityId) {
  return request.get(`/activities/${activityId}/celebrate/count`)
}
