// 全局常量与字典（与后端枚举/状态保持一致）

export const ROLE_LABELS = {
  ADMIN: '管理员',
  THERAPIST: '治疗师',
  PATIENT: '患者'
}

export const GENDER_LABELS = {
  0: '女',
  1: '男'
}

export const USER_STATUS = {
  0: '禁用',
  1: '启用'
}

export const PLAN_STATUS = {
  ACTIVE: '进行中',
  COMPLETED: '已完成',
  ADJUSTED: '已调整',
  CANCELED: '已取消'
}

export const PLAN_STATUS_TAG = {
  ACTIVE: 'success',
  COMPLETED: 'info',
  ADJUSTED: 'warning',
  CANCELED: 'danger'
}

export const GOAL_STATUS = {
  PENDING: '待复评',
  ACHIEVED: '已达成',
  NOT_ACHIEVED: '未达成'
}

export const SCHEDULE_STATUS = {
  PENDING: '待完成',
  DONE: '已完成',
  SKIPPED: '已跳过',
  OVERDUE: '已逾期'
}

export const SCHEDULE_STATUS_TAG = {
  PENDING: 'warning',
  DONE: 'success',
  SKIPPED: 'info',
  OVERDUE: 'danger'
}

export const ALERT_TYPE = {
  PAIN: '疼痛',
  COMPLIANCE: '依从性',
  SCORE_DECLINE: '功能退步',
  OVERDUE: '逾期'
}

export const ALERT_LEVEL = {
  LOW: '低',
  MEDIUM: '中',
  HIGH: '高'
}

export const ALERT_LEVEL_TAG = {
  LOW: 'info',
  MEDIUM: 'warning',
  HIGH: 'danger'
}

export const ITEM_TYPE = {
  SINGLE: '单选计分',
  MULTI: '多选计分',
  TEXT: '主观描述'
}

export const STAGE_LABELS = {
  INITIAL: '初评',
  REASSESS: '复评'
}

export const DIFFICULTY_OPTIONS = [1, 2, 3, 4, 5].map((n) => ({
  value: n,
  label: `${n} 级`
}))
