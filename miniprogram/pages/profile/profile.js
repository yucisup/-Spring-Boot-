const request = require('../../utils/request');
const remind = require('../../utils/remind');
const app = getApp();

const ROLE_TEXT = {
  PATIENT: '患者',
  THERAPIST: '治疗师',
  ADMIN: '管理员'
};

Page({
  data: {
    user: null,
    patient: null,
    roleText: '患者',
    genderText: '未知',
    avatarText: '患'
  },

  /** 计算头像首字 */
  avatarTextOf(user) {
    if (!user) return '患';
    const name = user.realName || user.username || '';
    return name ? name.charAt(0) : '患';
  },

  onShow() {
    const cachedUser = app.globalData.userInfo || wx.getStorageSync('userInfo') || null;
    const cachedPatient = app.globalData.patient || wx.getStorageSync('patient') || null;
    if (cachedUser) {
      this.setData({
        user: cachedUser,
        roleText: ROLE_TEXT[cachedUser.role] || cachedUser.role,
        genderText: cachedUser.gender === 1 ? '男' : cachedUser.gender === 0 ? '女' : '未知',
        avatarText: this.avatarTextOf(cachedUser)
      });
    }
    if (cachedPatient) {
      this.setData({ patient: cachedPatient });
    }
    this.fetchMe();
    this.fetchPatient();
  },

  /** 拉取当前登录用户信息 /api/auth/me */
  fetchMe() {
    const self = this;
    request
      .get('/auth/me', {}, { showError: false })
      .then((data) => {
        // data 可能直接为 user, 也可能为 { user, patient }
        const user = data && data.user ? data.user : data;
        if (user && user.id) {
          app.globalData.userInfo = user;
          wx.setStorageSync('userInfo', user);
          self.setData({
            user: user,
            roleText: ROLE_TEXT[user.role] || user.role,
            genderText: user.gender === 1 ? '男' : user.gender === 0 ? '女' : '未知',
            avatarText: self.avatarTextOf(user)
          });
        }
        if (data && data.patient && data.patient.id) {
          app.globalData.patient = data.patient;
          app.globalData.patientId = data.patient.id;
          wx.setStorageSync('patient', data.patient);
          wx.setStorageSync('patientId', data.patient.id);
          self.setData({ patient: data.patient });
        }
      })
      .catch(() => {});
  },

  /** 拉取患者档案 /api/patients */
  fetchPatient() {
    const self = this;
    app
      .ensurePatientId()
      .then(() => {
        const patient = app.globalData.patient || wx.getStorageSync('patient') || null;
        if (patient) self.setData({ patient });
      })
      .catch(() => {});
  },

  goAssessment() {
    wx.navigateTo({ url: '/pages/assessment/assessment' });
  },

  goReassessment() {
    wx.navigateTo({ url: '/pages/reassessment/reassessment' });
  },

  goCalendar() {
    wx.navigateTo({ url: '/pages/calendar/calendar' });
  },

  goConsultation() {
    wx.navigateTo({ url: '/pages/consultation/consultation' });
  },

  enableRemind() {
    remind.enableRemind();
  },

  logout() {
    wx.showModal({
      title: '退出登录',
      content: '确定要退出当前账号吗？',
      confirmColor: '#12B886',
      success(res) {
        if (res.confirm) {
          app.logout();
          wx.reLaunch({ url: '/pages/login/login' });
        }
      }
    });
  }
});
