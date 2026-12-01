const request = require('../../utils/request');
const config = require('../../utils/config');
const app = getApp();

Page({
  data: {
    scheduleId: null,
    planDetailId: null,
    actionId: null,
    actionName: '',
    completion: 100,
    durationMin: '',
    painLevel: 0,
    painLocation: '',
    painTypeIndex: 0,
    painTypes: config.PAIN_TYPES,
    note: '',
    submitting: false
  },

  onLoad(options) {
    this.setData({
      scheduleId: options.scheduleId || null,
      planDetailId: options.planDetailId || null,
      actionId: options.actionId || null,
      actionName: options.actionName ? decodeURIComponent(options.actionName) : ''
    });
  },

  onCompletionChange(e) {
    this.setData({ completion: e.detail.value });
  },

  onPainLevelChange(e) {
    this.setData({ painLevel: e.detail.value });
  },

  onDurationInput(e) {
    this.setData({ durationMin: e.detail.value });
  },

  onLocationInput(e) {
    this.setData({ painLocation: e.detail.value });
  },

  onNoteInput(e) {
    this.setData({ note: e.detail.value });
  },

  onPainTypeChange(e) {
    this.setData({ painTypeIndex: Number(e.detail.value) });
  },

  validate() {
    const d = this.data;
    const durationMin = parseInt(d.durationMin, 10);
    if (isNaN(durationMin) || durationMin <= 0) {
      wx.showToast({ title: '请填写实际训练时长(分钟)', icon: 'none' });
      return null;
    }
    if (durationMin > 600) {
      wx.showToast({ title: '训练时长请填写 600 分钟以内', icon: 'none' });
      return null;
    }
    const completion = Number(d.completion);
    if (isNaN(completion) || completion < 0 || completion > 100) {
      wx.showToast({ title: '完成度需在 0-100 之间', icon: 'none' });
      return null;
    }
    const painType = d.painTypes[d.painTypeIndex] || '无';
    if (d.painLevel > 0 && painType === '无') {
      wx.showToast({ title: '请选择疼痛类型', icon: 'none' });
      return null;
    }
    return {
      durationMin,
      completion,
      painLevel: Number(d.painLevel),
      painLocation: (d.painLocation || '').trim(),
      painType,
      note: (d.note || '').trim()
    };
  },

  submit() {
    if (this.data.submitting) return;
    const payload = this.validate();
    if (!payload) return;

    const self = this;
    self.setData({ submitting: true });

    app
      .ensurePatientId()
      .then((patientId) => {
        return request.post('/checkins', {
          scheduleId: self.data.scheduleId || null,
          planDetailId: self.data.planDetailId || null,
          patientId: patientId,
          actionId: self.data.actionId || null,
          durationMin: payload.durationMin,
          completion: payload.completion,
          painLevel: payload.painLevel,
          painLocation: payload.painLocation || null,
          painType: payload.painType === '无' ? null : payload.painType,
          note: payload.note || null
        });
      })
      .then(() => {
        // 打卡成功后同步排期状态为 DONE (依从率统计依据)
        if (self.data.scheduleId) {
          return request
            .put('/schedules/' + self.data.scheduleId + '/status', { status: 'DONE' }, { showError: false })
            .catch(() => null);
        }
      })
      .then(() => {
        wx.showToast({ title: '打卡成功', icon: 'success' });
        setTimeout(() => {
          wx.navigateBack({
            delta: 1,
            fail: () => wx.switchTab({ url: '/pages/home/home' })
          });
        }, 600);
      })
      .catch(() => {})
      .finally(() => {
        self.setData({ submitting: false });
      });
  }
});
