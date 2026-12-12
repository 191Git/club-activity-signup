import request from './request'

/** 待审批列表 */
export function fetchPending() {
  return request.get('/approvals/pending')
}

/** 已处理列表 */
export function fetchProcessed() {
  return request.get('/approvals/processed')
}

/** 审批通过（remark 可空） */
export function approveActivity(id, remark) {
  return request.post(`/approvals/${id}/approve`, { remark: remark || null })
}

/** 驳回（remark 必填） */
export function rejectActivity(id, remark) {
  return request.post(`/approvals/${id}/reject`, { remark })
}
