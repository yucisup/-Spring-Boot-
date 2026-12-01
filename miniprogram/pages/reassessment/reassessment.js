const request = require('../../utils/request');
const util = require('../../utils/util');
const app = getApp();

Page({
  data: {
    records: [],
    loading: true
  },

  onShow() {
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
      .then((patientId) => request.get('/reassessments', { patientId }))
      .then((data) => {
        const list = util.toList(data);
        self.setData({
          records: list.map((r) => self.decorate(r))
        });
      })
      .catch((err) => {
        console.error('[reassessment] 加载失败', err);
      })
      .finally(() => {
        self.setData({ loading: false });
      });
  },

  decorate(r) {
    const scale = r.scale || null;
    return {
      id: r.id,
      scaleName: r.scaleName || (scale && scale.name) || ('量表 #' + r.scaleId),
      totalScore: r.totalScore != null ? r.totalScore : 0,
      conclusion: r.conclusion,
      assessDate: r.assessDate,
      improvement: r.improvement != null ? r.improvement : (r.improveAmount != null ? r.improveAmount : null),
      planId: r.planId
    };
  },

  goAssessment() {
    wx.navigateTo({ url: '/pages/assessment/assessment' });
  }
});
