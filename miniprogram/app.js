/**
 * 小程序入口
 * 统一管理登录态、当前用户信息与患者档案 (patientId 解析)
 *
 * 两种使用身份:
 *  - PATIENT: 患者本人, patientId 即本人档案
 *  - THERAPIST / ADMIN: 治疗师/管理员, 可切换"当前查看患者", 用于查看并维护该患者的计划
 */
const request = require('./utils/request');

App({
  globalData: {
    userInfo: null,   // sys_user 登录用户 (含 id/username/realName/role...)
    patient: null,    // patient 档案 (含 id/userId/age/diagnosis...)
    patientId: null,  // 患者档案主键 (用于 patientId 参数)
    resolvingPatient: null
  },

  onLaunch() {
    // 恢复本地登录态
    this.globalData.userInfo = wx.getStorageSync('userInfo') || null;
    this.globalData.patient = wx.getStorageSync('patient') || null;
    this.globalData.patientId = wx.getStorageSync('patientId') || null;
  },

  /** 当前登录用户信息 */
  getUserInfo() {
    return this.globalData.userInfo || wx.getStorageSync('userInfo') || {};
  },

  /** 当前角色: PATIENT / THERAPIST / ADMIN */
  getRole() {
    return this.getUserInfo().role || 'PATIENT';
  },

  /** 是否为治疗师或管理员 (可维护计划) */
  isManager() {
    const role = this.getRole();
    return role === 'THERAPIST' || role === 'ADMIN';
  },

  /**
   * 设置"当前查看患者"。
   * 治疗师/管理员在患者列表或计划页切换患者时调用, 同时把该患者同步到
   * patientId/patient 缓存, 使首页今日任务等页面一起切换。
   * @param {Object|null} patient 患者档案对象 {id, userId, realName...}
   */
  setActivePatient(patient) {
    this.globalData.patient = patient || null;
    this.globalData.patientId = patient && patient.id ? patient.id : null;
    if (patient && patient.id) {
      wx.setStorageSync('activePatient', patient);
      wx.setStorageSync('patient', patient);
      wx.setStorageSync('patientId', patient.id);
    } else {
      wx.removeStorageSync('activePatient');
      wx.removeStorageSync('patient');
      wx.removeStorageSync('patientId');
    }
  },

  /**
   * 获取当前患者档案 id。
   * - 患者角色: 缓存优先, 缺失时调用 GET /api/patients 解析 (仅返回本人档案);
   * - 治疗师/管理员: 优先取"当前查看患者", 未选择时自动取名下第一位患者。
   * @returns {Promise<number>}
   */
  ensurePatientId() {
    if (this.isManager()) {
      return this.resolveManagerPatientId();
    }

    const cached = wx.getStorageSync('patientId');
    if (cached) {
      this.globalData.patientId = cached;
      return Promise.resolve(cached);
    }
    return this.resolveFromApi(false);
  },

  /** 治疗师/管理员: 解析当前查看的患者 */
  resolveManagerPatientId() {
    const active = wx.getStorageSync('activePatient');
    if (active && active.id) {
      this.globalData.patient = active;
      this.globalData.patientId = active.id;
      return Promise.resolve(active.id);
    }
    return this.resolveFromApi(true);
  },

  /**
   * 通过 GET /api/patients 解析患者档案
   * @param {boolean} preferFirst 治疗师场景下直接取第一条(名下患者)
   */
  resolveFromApi(preferFirst) {
    if (this.globalData.resolvingPatient) {
      return this.globalData.resolvingPatient;
    }

    const self = this;
    const userInfo = this.getUserInfo();

    this.globalData.resolvingPatient = request
      .get('/patients', {}, { showError: false })
      .then((data) => {
        let patient = null;
        if (Array.isArray(data)) {
          patient = preferFirst
            ? data[0]
            : data.find((p) => p && Number(p.userId) === Number(userInfo.id)) || data[0];
        } else if (data && Array.isArray(data.records)) {
          const records = data.records;
          patient = preferFirst
            ? records[0]
            : records.find((p) => p && Number(p.userId) === Number(userInfo.id)) || records[0];
        } else if (data && data.id && (data.userId || data.age !== undefined || data.diagnosis !== undefined)) {
          patient = data;
        }

        if (patient && patient.id) {
          self.setActivePatient(patient);
          return patient.id;
        }
        throw new Error('未找到患者档案，请确认账号已建档');
      })
      .finally(() => {
        self.globalData.resolvingPatient = null;
      });

    return this.globalData.resolvingPatient;
  },

  /** 清除登录态 */
  logout() {
    wx.removeStorageSync('token');
    wx.removeStorageSync('userInfo');
    wx.removeStorageSync('patient');
    wx.removeStorageSync('patientId');
    wx.removeStorageSync('activePatient');
    this.globalData.userInfo = null;
    this.globalData.patient = null;
    this.globalData.patientId = null;
  }
});
