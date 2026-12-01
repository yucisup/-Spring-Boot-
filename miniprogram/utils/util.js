/**
 * 通用工具函数
 */

/** 格式化日期为 YYYY-MM-DD (本地时间) */
function formatDate(date) {
  const d = date || new Date();
  const y = d.getFullYear();
  const m = ('0' + (d.getMonth() + 1)).slice(-2);
  const day = ('0' + d.getDate()).slice(-2);
  return y + '-' + m + '-' + day;
}

/** 按当前时间返回问候语 */
function greeting() {
  const h = new Date().getHours();
  if (h < 6) return '夜深了';
  if (h < 9) return '早上好';
  if (h < 12) return '上午好';
  if (h < 14) return '中午好';
  if (h < 18) return '下午好';
  return '晚上好';
}

/**
 * 归一化接口返回的列表: 兼容数组 / PageResult {records} / 单对象
 * @returns {Array}
 */
function toList(data) {
  if (!data) return [];
  if (Array.isArray(data)) return data;
  if (Array.isArray(data.records)) return data.records;
  if (Array.isArray(data.list)) return data.list;
  return [data];
}

/**
 * 从多种可能的结构中取值, 用于兼容字段命名差异
 * @param {Object} obj 源对象
 * @param {Array<string>} keys 候选键名 (按优先级)
 */
function pick(obj, keys, fallback) {
  if (!obj) return fallback;
  for (let i = 0; i < keys.length; i++) {
    const v = obj[keys[i]];
    if (v !== undefined && v !== null && v !== '') return v;
  }
  return fallback;
}

/**
 * 百分比格式化: 兼容 0-1 比例 与 0-100 百分比
 */
function formatPercent(value) {
  if (value == null || value === '') return '--';
  const p = typeof value === 'number' ? value : parseFloat(value);
  if (isNaN(p)) return '--';
  if (p >= 0 && p <= 1) return (p * 100).toFixed(0) + '%';
  return p.toFixed(0) + '%';
}

module.exports = {
  formatDate,
  greeting,
  toList,
  pick,
  formatPercent
};
