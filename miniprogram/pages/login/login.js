const request = require('../../utils/request');
const config = require('../../utils/config');
const remind = require('../../utils/remind');
const app = getApp();

Page({
  data: {
    username: '',
    password: '',
    loading: false,
    defaultUsername: config.DEFAULT_USERNAME,
    defaultPassword: config.DEFAULT_PASSWORD
  },

  onUsernameInput(e) {
    this.setData({ username: e.detail.value });
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value });
  },

  /** 填入默认测试账号 */
  fillDefault() {
    this.setData({
      username: config.DEFAULT_USERNAME,
      password: config.DEFAULT_PASSWORD
    });
  },

  submit() {
    const username = (this.data.username || '').trim();
    const password = (this.data.password || '').trim();

    if (!username) {
      wx.showToast({ title: '请输入用户名', icon: 'none' });
      return;
    }
    if (!password) {
      wx.showToast({ title: '请输入密码', icon: 'none' });
      return;
    }

    if (this.data.loading) return;
    this.setData({ loading: true });

    request
      .post('/auth/login', { username, password }, { needAuth: false, timeout: config.STARTUP_TIMEOUT })
      .then((data) => {
        // data: { token, user: {id, username, realName, phone, role, gender, avatar} }
        const token = data && data.token;
        const user = data && data.user;
        if (!token || !user) {
          wx.showToast({ title: '登录返回数据异常，请重试', icon: 'none' });
          return;
        }
        wx.setStorageSync('token', token);
        wx.setStorageSync('userInfo', user);
        app.globalData.userInfo = user;
        app.globalData.patientId = null;
        app.globalData.patient = null;

        wx.switchTab({
          url: '/pages/home/home',
          fail() {
            wx.showToast({ title: '首页打开失败，请重试', icon: 'none' });
          }
        });
        // 本地演示未配置订阅模板时，无需向微信请求登录凭证。
        if (config.REMIND_TEMPLATE_ID) remind.bindOpenid();
      })
      .catch(() => { /* 请求模块已提示错误 */ })
      .finally(() => {
        this.setData({ loading: false });
      });
  }
});
