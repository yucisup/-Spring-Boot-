const request = require('../../utils/request');
const util = require('../../utils/util');
const config = require('../../utils/config');
const remind = require('../../utils/remind');
const app = getApp();

Page({
  data: {
    greeting: '',
    realName: '',
    today: '',
    compliance: null,        // { rate, completed, total }
    schedules: [],
    doneCount: 0,
    taskError: '',
    tasksLoading: true,
    complianceLoading: true,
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
    const loadId = (this.loadId || 0) + 1;
    this.loadId = loadId;
    this.setData({ tasksLoading: true, complianceLoading: true, taskError: '' });
    return app
      .ensurePatientId()
      .then((patientId) => {
        if (this.loadId !== loadId) return;
        return Promise.all([
          this.fetchSchedules(patientId, loadId),
          this.fetchCompliance(patientId, loadId)
        ]);
      })
      .catch((err) => {
        if (this.loadId !== loadId || err?.message === 'UNAUTHORIZED') return;
        console.error('[home] 加载失败', err);
        const missingProfile = err && err.message === '未找到患者档案，请确认账号已建档';
        this.setData({
          compliance: null,
          schedules: [],
          doneCount: 0,
          tasksLoading: false,
          complianceLoading: false,
          taskError: missingProfile ? '暂无患者档案，请联系治疗师建档' : '训练任务加载失败，请刷新重试'
        });
      });
  },

  fetchCompliance(patientId, loadId) {
    const end = new Date();
    const start = new Date(end);
    start.setDate(end.getDate() - 29);
    return request
      .get('/stats/compliance', { patientId, start: util.formatDate(start), end: util.formatDate(end) }, {
        showError: false,
        timeout: config.STARTUP_TIMEOUT
      })
      .then((data) => {
        if (this.loadId !== loadId) return;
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
        if (compliance) {
          const rate = Number(compliance.rate);
          compliance.width = Math.min(100, Math.max(0, rate || 0));
          compliance.label = compliance.rate != null && Number.isFinite(rate) && compliance.total !== 0
            ? `${compliance.width.toFixed(0)}%`
            : '—';
        }
        this.setData({ compliance, complianceLoading: false });
      })
      .catch(() => {
        if (this.loadId === loadId) this.setData({ compliance: null, complianceLoading: false });
      });
  },

  fetchSchedules(patientId, loadId) {
    return request
      .get('/schedules', { patientId, date: this.data.today }, {
        showError: false,
        timeout: config.STARTUP_TIMEOUT
      })
      .then((data) => {
        if (this.loadId !== loadId) return;
        const list = util.toList(data);
        const schedules = list.map((s) => this.decorateSchedule(s));
        const doneCount = schedules.filter((schedule) => schedule.status === 'DONE').length;
        this.setData({ schedules, doneCount, tasksLoading: false });
      })
      .catch(() => {
        if (this.loadId !== loadId) return;
        this.setData({
          schedules: [], doneCount: 0, tasksLoading: false,
          taskError: '训练任务加载失败，请刷新重试'
        });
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

  goCalendar() {
    wx.navigateTo({ url: '/pages/calendar/calendar' });
  },

  goConsultation() {
    wx.navigateTo({ url: '/pages/consultation/consultation' });
  },

  enableRemind() {
    remind.enableRemind();
  }
});
