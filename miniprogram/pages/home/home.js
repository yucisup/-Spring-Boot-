const request = require('../../utils/request');
const util = require('../../utils/util');
const config = require('../../utils/config');
const app = getApp();

Page({
  data: {
    greeting: '',
    realName: '',
    today: '',
    compliance: null,        // { rate, completed, total }
    schedules: [],
    loading: true,
    statusText: config.SCHEDULE_STATUS
  },

  onShow() {
    const userInfo = app.globalData.userInfo || wx.getStorageSync('userInfo') || {};
    this.setData({
      greeting: util.greeting(),
      realName: userInfo.realName || userInfo.username || '患者',
      today: util.formatDate(new Date())
    });
    this.loadData();
  },

  onPullDownRefresh() {
    this.loadData().finally(() => wx.stopPullDownRefresh());
  },

  loadData() {
    const self = this;
    self.setData({ loading: true });
    return app
      .ensurePatientId()
      .then((patientId) => {
        return Promise.all([
          self.fetchCompliance(patientId),
          self.fetchSchedules(patientId)
        ]);
      })
      .catch((err) => {
        console.error('[home] 加载失败', err);
        if (err && err.message === '未找到患者档案，请确认账号已建档') {
          wx.showToast({ title: '暂无患者档案', icon: 'none' });
        }
      })
      .finally(() => {
        self.setData({ loading: false });
      });
  },

  fetchCompliance(patientId) {
    const self = this;
    return request
      .get('/stats/compliance', { patientId }, { showError: false })
      .then((data) => {
        let compliance = null;
        if (typeof data === 'number') {
          compliance = { rate: data, completed: null, total: null };
        } else if (data && typeof data === 'object') {
          const rate = util.pick(data, ['rate', 'complianceRate', 'compliance', 'percentage'], null);
          const completed = util.pick(data, ['completed', 'done', 'completedCount'], null);
          const total = util.pick(data, ['total', 'should', 'totalCount', 'expected'], null);
          compliance = {
            rate: rate != null ? rate : null,
            completed: completed,
            total: total
          };
        }
        self.setData({ compliance });
      })
      .catch(() => {
        self.setData({ compliance: null });
      });
  },

  fetchSchedules(patientId) {
    const self = this;
    return request
      .get('/schedules', { patientId, date: this.data.today }, { showError: false })
      .then((data) => {
        const list = util.toList(data);
        const schedules = list.map((s) => self.decorateSchedule(s));
        self.setData({ schedules });
      })
      .catch(() => {
        self.setData({ schedules: [] });
      });
  },

  /** 规范化排期展示字段, 兼容嵌套 action/detail 结构 */
  decorateSchedule(s) {
    const action = s.action || (s.planDetail && s.planDetail.action) || null;
    const detail = s.planDetail || null;
    return {
      id: s.id,
      planId: s.planId,
      planDetailId: s.planDetailId,
      patientId: s.patientId,
      scheduleDate: s.scheduleDate,
      remindTime: s.remindTime,
      status: s.status || 'PENDING',
      actionId: util.pick(s, ['actionId'], action && action.id),
      actionName:
        util.pick(s, ['actionName'], null) ||
        (action && action.name) ||
        util.pick(detail, ['actionName'], null) ||
        '训练动作',
      description: action && action.description,
      videoId: action && action.videoId,
      sets: util.pick(detail, ['sets'], util.pick(s, ['sets'], 1)),
      reps: util.pick(detail, ['reps'], util.pick(s, ['reps'], 1)),
      durationMin: util.pick(detail, ['durationMin'], util.pick(s, ['durationMin'], action && action.durationMin || 0)),
      holdSeconds: util.pick(detail, ['holdSeconds'], util.pick(s, ['holdSeconds'], 0))
    };
  },

  /** 进入跟练 */
  goTraining(e) {
    const id = e.currentTarget.dataset.id;
    const item = this.data.schedules.find((s) => String(s.id) === String(id));
    if (!item) return;
    const qs = this.buildTrainingQuery(item);
    wx.navigateTo({ url: '/pages/training/training' + qs });
  },

  /** 进入打卡 */
  goCheckin(e) {
    const id = e.currentTarget.dataset.id;
    const item = this.data.schedules.find((s) => String(s.id) === String(id));
    if (!item) return;
    const qs =
      '?scheduleId=' + (item.id || '') +
      '&planDetailId=' + (item.planDetailId || '') +
      '&actionId=' + (item.actionId || '') +
      '&actionName=' + encodeURIComponent(item.actionName || '');
    wx.navigateTo({ url: '/pages/checkin/checkin' + qs });
  },

  buildTrainingQuery(item) {
    const parts = [];
    parts.push('scheduleId=' + (item.id || ''));
    if (item.planDetailId) parts.push('planDetailId=' + item.planDetailId);
    if (item.actionId) parts.push('actionId=' + item.actionId);
    if (item.actionName) parts.push('actionName=' + encodeURIComponent(item.actionName));
    if (item.sets) parts.push('sets=' + item.sets);
    if (item.reps) parts.push('reps=' + item.reps);
    if (item.durationMin) parts.push('durationMin=' + item.durationMin);
    if (item.holdSeconds) parts.push('holdSeconds=' + item.holdSeconds);
    return '?' + parts.join('&');
  },

  /** 依从率显示文本: 兼容 0-1 比例 与 0-100 百分比两种返回 */
  formatRate(rate) {
    if (rate == null) return '--';
    const p = typeof rate === 'number' ? rate : parseFloat(rate);
    if (isNaN(p)) return '--';
    if (p >= 0 && p <= 1) return (p * 100).toFixed(0) + '%';
    return p.toFixed(0) + '%';
  }
});
