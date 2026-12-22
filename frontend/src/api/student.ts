import http from './http'

export interface StudentSelectionInfo {
  campaign: {
    id: number
    name: string
    term: string
    state: string
  }
  round: {
    roundNo: number
    state: string
    openedAt?: string | null
    closedAt?: string | null
    drawnAt?: string | null
    publishedAt?: string | null
  }
  points: {
    total: number
    used: number
    remaining: number
  } | null
  activeBidCount: number
  confirmedCourseCount: number
  serverTime: string
}

export interface TeachingClassItem {
  id: number
  jxbmc: string
  courseCode: string
  courseName: string
  teacher: string
  teachingTeam?: string
  college?: string
  credits?: number
  courseType?: string
  capacity: number
  enrolledCount: number
  pendingReleaseCount: number
  availableCount: number
  scheduleText?: string
  locationText?: string
  restrictionText?: string
  gradeText?: string
}

export interface ClassMeeting {
  seq: number
  weekday: number
  weekdayText: string
  weekMask: number
  periodMask: number
  weekText: string
  periodText: string
  timeText: string
  location: string
}

export interface TeachingClassDetail extends TeachingClassItem {
  meetings: ClassMeeting[]
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface BidItem {
  bidId: number
  roundNo: number
  classId: number
  courseCode: string
  courseName: string
  jxbmc: string
  points: number
  weightSnapshot?: number
  status: string
  resultRank?: number | null
}

export interface EnrollmentItem {
  enrollmentId: number
  classId: number
  courseCode: string
  courseName: string
  jxbmc: string
  source: string
  status: string
  withdrawalMode?: string | null
  availableCount?: number
  pendingReleaseCount?: number
}

export interface ScheduleItem {
  classId: number
  courseCode: string
  courseName: string
  jxbmc: string
  teacher?: string
  meetings: ClassMeeting[]
}

export function getSelectionInfo(): Promise<StudentSelectionInfo> {
  return http.get('/student/selection') as unknown as Promise<StudentSelectionInfo>
}

export function getClasses(params?: {
  keyword?: string
  college?: string
  courseType?: string
  hasSeat?: boolean
  page?: number
  size?: number
}): Promise<PageResult<TeachingClassItem>> {
  return http.get('/student/classes', { params }) as unknown as Promise<PageResult<TeachingClassItem>>
}

export function getClassDetail(classId: number): Promise<TeachingClassDetail> {
  return http.get(`/student/classes/${classId}`) as unknown as Promise<TeachingClassDetail>
}

export function getBids(roundNo: number): Promise<BidItem[]> {
  return http.get('/student/bids', { params: { roundNo } }) as unknown as Promise<BidItem[]>
}

export function createBid(data: {
  roundNo: number
  classId: number
  points: number
}) {
  return http.post('/student/bids', data)
}

export function updateBid(bidId: number, points: number) {
  return http.put(`/student/bids/${bidId}`, { points })
}

export function withdrawBid(bidId: number) {
  return http.delete(`/student/bids/${bidId}`)
}

export function getResults(roundNo: number): Promise<BidItem[]> {
  return http.get('/student/results', { params: { roundNo } }) as unknown as Promise<BidItem[]>
}

export function getEnrollments(): Promise<EnrollmentItem[]> {
  return http.get('/student/enrollments') as unknown as Promise<EnrollmentItem[]>
}

export function dropEnrollment(enrollmentId: number) {
  return http.delete(`/student/enrollments/${enrollmentId}`)
}

export function getSchedule(): Promise<ScheduleItem[]> {
  return http.get('/student/schedule') as unknown as Promise<ScheduleItem[]>
}

export function grabClass(classId: number) {
  return http.post(`/student/classes/${classId}/grab`)
}