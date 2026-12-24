// 数据格式化与归一化工具

// 归一化列表数据：兼容数组 / {records} / {list}
export function toList(data) {
  if (Array.isArray(data)) return data
  if (data && Array.isArray(data.records)) return data.records
  if (data && Array.isArray(data.list)) return data.list
  return []
}

// 归一化总数：兼容分页结构
export function toTotal(data, listLen) {
  if (data && typeof data.total === 'number') return data.total
  if (data && typeof data.total === 'string') return Number(data.total)
  return listLen
}

// 时间字符串展示：去除 ISO 的 T 与毫秒
export function fmtDate(s) {
  if (s === null || s === undefined || s === '') return ''
  return String(s)
    .replace('T', ' ')
    .replace(/\.\d+Z?$/, '')
    .slice(0, 19)
}

// 从对象中取第一个存在的字段
export function pick(obj, keys, def = 0) {
  if (!obj) return def
  for (const k of keys) {
    if (obj[k] !== undefined && obj[k] !== null) return obj[k]
  }
  return def
}

// 患者显示名（兼容列表联表后的多种结构）
export function patientName(p) {
  if (!p) return ''
  const user = p.user || p.patient?.user || {}
  const name =
    user.realName ||
    p.userRealName ||
    p.patientName ||
    p.realName ||
    p.patient?.realName
  if (name) return name
  // 无姓名时优先按患者 id 展示(而非记录 id), 便于在纯记录对象上兜底
  if (p.patientId) return `患者#${p.patientId}`
  if (p.userId) return `患者#${p.userId}`
  return p.id ? `患者#${p.id}` : ''
}

// 治疗师显示名
export function therapistName(p) {
  if (!p) return ''
  const t = p.therapist || p.therapistUser || {}
  return t.realName || p.therapistRealName || p.therapistName || ''
}

// 用户显示名
export function userName(u) {
  if (!u) return ''
  return u.realName || u.realUsername || u.username || ''
}

// JSON 解析（字符串 → 对象/数组），失败返回 fallback
export function jsonParse(s, fallback = null) {
  if (s === null || s === undefined || s === '') return fallback
  if (typeof s === 'object') return s
  try {
    return JSON.parse(s)
  } catch (e) {
    return fallback
  }
}
