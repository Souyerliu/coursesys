import http from './http'

export interface AdminDashboardData {
  campaign: {
    id: number
    name: string
    term: string
    state: string
    currentRound: number
  }
  rounds: Array<{ roundNo: number; state: string }>
  pendingReleaseTotal: number
  summary: {
    studentCount: number
    courseCount: number
    classCount: number
    meetingCount: number
    totalCapacity: number
    enrolledCount: number
    pendingReleaseCount: number
  }
}

export interface StatsOverview {
  studentCount: number
  courseCount: number
  classCount: number
  totalCapacity: number
  enrolledCount: number
  pendingReleaseCount: number
  fillRate: number
}

export interface RoundStats {
  roundNo: number
  state: string
  bidCount: number
  bidStudentCount: number
  winnerCount: number
  loserCount: number
  withdrawnBidCount: number
  averagePoints: number
}

export interface ClassStats {
  classId: number
  jxbmc: string
  courseName: string
  capacity: number
  enrolledCount: number
  pendingReleaseCount: number
  availableCount: number
  fillRate: number
  bidCount: number
}

export interface AuditLogItem {
  id: number
  actorName: string
  action: string
  targetType: string
  targetId: string
  detail: any
  createdAt: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface AdminClassItem {
  id: number
  jxbmc: string
  courseCode: string
  courseName: string
  teacher: string
  college?: string
  capacity: number
  enrolledCount: number
  pendingReleaseCount: number
  availableCount: number
  scheduleText?: string
  locationText?: string
}

export function getDashboard(): Promise<AdminDashboardData> {
  return http.get('/admin/dashboard') as unknown as Promise<AdminDashboardData>
}

export function startRound(roundNo: number) {
  return http.post(`/admin/rounds/${roundNo}/start`)
}

export function closeRound(roundNo: number) {
  return http.post(`/admin/rounds/${roundNo}/close`)
}

export function drawRound(roundNo: number) {
  return http.post(`/admin/rounds/${roundNo}/draw`)
}

export function publishRound(roundNo: number) {
  return http.post(`/admin/rounds/${roundNo}/publish`)
}

export function releasePending() {
  return http.post('/admin/rounds/3/release-pending')
}

export function getAdminClasses(params?: {
  keyword?: string
  college?: string
  hasSeat?: boolean
  page?: number
  size?: number
}): Promise<PageResult<AdminClassItem>> {
  return http.get('/admin/classes', { params }) as unknown as Promise<PageResult<AdminClassItem>>
}

export function importCourses(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return http.post('/admin/import/courses', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

export function getStatsOverview(): Promise<StatsOverview> {
  return http.get('/admin/stats/overview') as unknown as Promise<StatsOverview>
}

export function getRoundStats(): Promise<RoundStats[]> {
  return http.get('/admin/stats/rounds') as unknown as Promise<RoundStats[]>
}

export function getClassStats(params?: { sort?: string; limit?: number }): Promise<ClassStats[]> {
  return http.get('/admin/stats/classes', { params }) as unknown as Promise<ClassStats[]>
}

export function getAuditLogs(params?: { page?: number; size?: number }): Promise<PageResult<AuditLogItem>> {
  return http.get('/admin/logs', { params }) as unknown as Promise<PageResult<AuditLogItem>>
}