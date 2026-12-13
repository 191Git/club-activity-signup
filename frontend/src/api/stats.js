import request from './request'

/** 数据看板总览（仅 ADMIN / SCHOOL） */
export function fetchStatsOverview() {
  return request.get('/stats/overview')
}

/** 门户首页公开统计（匿名可读，仅 4 个计数） */
export function fetchPublicStats() {
  return request.get('/stats/public')
}
