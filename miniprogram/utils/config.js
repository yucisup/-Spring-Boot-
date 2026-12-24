/**
 * 全局配置
 * 后端基址集中在此处维护, 所有请求通过 utils/request.js 统一发起
 */
module.exports = {
  // 本地联调用后端电脑当前的局域网 IP，真机须与电脑处在同一可互访的网络。
  // 发布时改为 HTTPS 域名，并在小程序后台配置合法域名。
  BASE_URL: 'http://192.168.15.90:8080',

  // API 前缀 (与后端基础路径 /api 对齐)
  API_PREFIX: '/api',

  // 患者默认账号 (用于登录页占位提示)
  DEFAULT_USERNAME: 'patient01',
  DEFAULT_PASSWORD: '123456',

  // 请求超时 (毫秒)
  TIMEOUT: 15000,
  STARTUP_TIMEOUT: 8000,

  // 微信订阅消息模板ID (需与后端 application.yml 的 rehab.wechat.template-id 一致)
  // 留空时「开启训练提醒」会提示先配置
  REMIND_TEMPLATE_ID: '',

  // 疼痛类型选项 (与 training_check_in.pain_type 取值对齐)
  PAIN_TYPES: ['无', '酸痛', '刺痛', '牵拉痛', '胀痛', '其他'],

  // 计划/排期状态文案
  SCHEDULE_STATUS: {
    PENDING: '待完成',
    DONE: '已完成',
    SKIPPED: '已跳过',
    OVERDUE: '已逾期'
  },
  PLAN_STATUS: {
    ACTIVE: '进行中',
    COMPLETED: '已完成',
    ADJUSTED: '已调整',
    CANCELED: '已取消'
  },

  // 计划状态下拉选项 (治疗师/管理员在小程序内变更计划状态)
  PLAN_STATUS_OPTIONS: [
    { value: 'ACTIVE', label: '进行中' },
    { value: 'COMPLETED', label: '已完成' },
    { value: 'ADJUSTED', label: '已调整' },
    { value: 'CANCELED', label: '已取消' }
  ]
};
