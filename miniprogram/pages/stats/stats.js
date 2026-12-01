const request = require('../../utils/request');
const util = require('../../utils/util');
const app = getApp();

Page({
  data: {
    compliance: null,     // { rate, completed, total }
    improvements: [],     // [{scaleName, initialScore, latestScore, improvement}]
    painTrend: [],        // [{time, painLevel, painLocation, painType, barWidth}]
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
      .then((patientId) => {
        return Promise.all([
          self.fetchCompliance(patientId),
          self.fetchImprovement(patientId),
          self.fetchPainTrend(patientId)
        ]);
      })
      .catch((err) => {
        console.error('[stats] 加载失败', err);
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
          compliance = { rate: data };
        } else if (data && typeof data === 'object') {
          compliance = {
            rate: util.pick(data, ['rate', 'complianceRate', 'compliance'], null),
            completed: util.pick(data, ['completed', 'done', 'completedCount'], null),
            total: util.pick(data, ['total', 'should', 'totalCount', 'expected'], null)
          };
        }
        self.setData({ compliance });
      })
      .catch(() => {});
  },

  fetchImprovement(patientId) {
    const self = this;
    return request
      .get('/stats/improvement', { patientId }, { showError: false })
      .then((data) => {
        let improvements = [];
        if (typeof data === 'number') {
          improvements = [{ scaleName: '总体功能改善', improvement: data }];
        } else if (data && typeof data === 'object') {
          const list = util.toList(data);
          if (list.length > 0) {
            improvements = list.map((it) => {
              const improvement = it.improvement != null ? it.improvement : it.improveAmount;
              return {
                scaleName: it.scaleName || (it.scale && it.scale.name) || ('量表 #' + it.scaleId),
                initialScore: it.initialScore != null ? it.initialScore : it.baselineScore,
                latestScore: it.latestScore != null ? it.latestScore : it.currentScore,
                improvement: improvement,
                improveAbs: improvement != null ? Math.abs(Number(improvement) || 0) : 0,
                improveUp: Number(improvement) >= 0
              };
            });
          } else {
            const improvement = data.improvement;
            improvements = [{
              scaleName: '功能改善幅度',
              initialScore: data.initialScore,
              latestScore: data.latestScore,
              improvement: improvement,
              improveAbs: improvement != null ? Math.abs(Number(improvement) || 0) : 0,
              improveUp: Number(improvement) >= 0
            }];
          }
        }
        self.setData({ improvements });
      })
      .catch(() => {});
  },

  fetchPainTrend(patientId) {
    const self = this;
    return request
      .get('/stats/pain-trend', { patientId }, { showError: false })
      .then((data) => {
        const list = util.toList(data);
        const painTrend = list
          .map((p) => {
            const level = util.pick(p, ['painLevel', 'score', 'level'], 0);
            const num = Number(level) || 0;
            return {
              time: util.pick(p, ['feedbackTime', 'time', 'date', 'checkInTime'], ''),
              painLevel: num,
              painLocation: util.pick(p, ['painLocation', 'location'], ''),
              painType: util.pick(p, ['painType', 'type'], ''),
              barWidth: Math.min(100, Math.round((num / 10) * 100))
            };
          })
          .slice(-20) // 最近 20 条
          .reverse(); // 最新在前
        self.setData({ painTrend });
      })
      .catch(() => {});
  },

  /** 依从率文本 */
  formatRate(rate) {
    return util.formatPercent(rate);
  },

  /** 进度条宽度百分比 */
  progressWidth(rate) {
    if (rate == null || rate === '') return 0;
    const p = typeof rate === 'number' ? rate : parseFloat(rate);
    if (isNaN(p)) return 0;
    if (p >= 0 && p <= 1) return Math.min(100, Math.round(p * 100));
    return Math.min(100, Math.round(p));
  }
});
