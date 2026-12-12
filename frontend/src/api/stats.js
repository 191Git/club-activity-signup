import request from './request'

/** 数据看板总览（仅 ADMIN / SCHOOL） */
export function fetchStatsOverview() {
  return request.get('/stats/overview')
}
