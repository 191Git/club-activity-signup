import request from './request'

/** 活动附件列表（公开，不含 uploaderId） */
export function fetchAttachments(activityId) {
  return request.get(`/activities/${activityId}/attachments`)
}

/** 上传活动图片（multipart/form-data，字段名 file） */
export function uploadAttachment(activityId, file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post(`/activities/${activityId}/attachments`, formData)
}

/** 通用图片上传（登录用户）：返回 { url, storedName, fileSize } */
export function uploadImage(file) {
  const data = new FormData()
  data.append('file', file)
  return request.post('/uploads/image', data)
}
