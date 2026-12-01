const request = require('../../utils/request');
const config = require('../../utils/config');
const app = getApp();

Page({
  data: {
    username: '',
    password: '',
    loading: false,
    defaultUsername: config.DEFAULT_USERNAME,
    defaultPassword: config.DEFAULT_PASSWORD
  },

  onLoad() {
    // 已登录则直接进入首页
    const token = wx.getStorageSync('token');
    if (token) {
      wx.switchTab({ url: '/pages/home/home' });
    }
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
      .post('/auth/login', { username, password }, { needAuth: false })
      .then((data) => {
        // data: { token, user: {id, username, realName, phone, role, gender, avatar} }
        const token = data && data.token;
        const user = data && data.user;
        if (!token || !user) {
          throw new Error('登录返回数据异常');
        }
        wx.setStorageSync('token', token);
        wx.setStorageSync('userInfo', user);
        app.globalData.userInfo = user;
        app.globalData.patientId = null;
        app.globalData.patient = null;

        // 登录后解析患者档案, 失败不阻塞登录
        return app
          .ensurePatientId()
          .catch(() => null)
          .then(() => {
            wx.showToast({ title: '登录成功', icon: 'success' });
            setTimeout(() => {
              wx.switchTab({ url: '/pages/home/home' });
            }, 400);
          });
      })
      .catch((err) => {
        // 用户名密码错误等, request 已 toast; 这里兜底
        if (err && err.message && err.message !== 'UNAUTHORIZED') {
          // 已提示, 不再重复
        }
      })
      .finally(() => {
        this.setData({ loading: false });
      });
  }
});
