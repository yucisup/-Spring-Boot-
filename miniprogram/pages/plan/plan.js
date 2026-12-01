const request = require('../../utils/request');
const util = require('../../utils/util');
const config = require('../../utils/config');
const app = getApp();

Page({
  data: {
    plans: [],
    loading: true,
    statusText: config.PLAN_STATUS,
    // 治疗师/管理员: 患者切换
    isManager: false,
    patients: [],
    patientNames: [],
    patientIndex: 0,
    patientLoading: false
  },

  onShow() {
    const manager = app.isManager();
    this.setData({ isManager: manager });
    if (manager) {
      this.loadPatients().then(() => this.loadData());
    } else {
      this.loadData();
    }
  },

  onPullDownRefresh() {
    const task = this.data.isManager
      ? this.loadPatients().then(() => this.loadData())
      : this.loadData();
    task.finally(() => wx.stopPullDownRefresh());
  },

  /** 治疗师/管理员: 加载名下患者, 并定位当前查看患者 */
  loadPatients() {
    const self = this;
    self.setData({ patientLoading: true });
    return request
      .get('/patients', {}, { showError: false })
      .then((data) => {
        const patients = util.toList(data);
        const names = patients.map((p) => p.realName || p.name || '患者#' + p.id);
        const active = wx.getStorageSync('activePatient') || null;
        let index = 0;
        if (active && active.id) {
          const found = patients.findIndex((p) => String(p.id) === String(active.id));
          index = found >= 0 ? found : 0;
        }
        if (patients.length) {
          app.setActivePatient(patients[index]);
        }
        self.setData({ patients, patientNames: names, patientIndex: index });
      })
      .catch((err) => {
        console.error('[plan] 患者列表加载失败', err);
      })
      .finally(() => {
        self.setData({ patientLoading: false });
      });
  },

  /** 切换当前查看患者 */
  onPatientChange(e) {
    const index = Number(e.detail.value) || 0;
    const patient = this.data.patients[index];
    if (!patient) return;
    app.setActivePatient(patient);
    this.setData({ patientIndex: index, plans: [], loading: true });
    this.loadData();
  },

  loadData() {
    const self = this;
    self.setData({ loading: true });
    return app
      .ensurePatientId()
      .then((patientId) => request.get('/plans', { patientId }))
      .then((data) => {
        const list = util.toList(data);
        self.setData({
          plans: list.map((p) => ({
            id: p.id,
            name: p.name || '治疗计划',
            stage: p.stage,
            startDate: p.startDate,
            endDate: p.endDate,
            frequencyPerWeek: p.frequencyPerWeek,
            remark: p.remark,
            status: p.status || 'ACTIVE',
            patientName: p.patientName || null,
            therapistName: p.therapistName || (p.therapist && p.therapist.realName) || null
          }))
        });
      })
      .catch((err) => {
        console.error('[plan] 加载失败', err);
      })
      .finally(() => {
        self.setData({ loading: false });
      });
  },

  goDetail(e) {
    const id = e.currentTarget.dataset.id;
    wx.navigateTo({ url: '/pages/plan-detail/plan-detail?planId=' + id });
  }
});
