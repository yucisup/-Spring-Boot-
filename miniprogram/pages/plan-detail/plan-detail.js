const request = require('../../utils/request');
const util = require('../../utils/util');
const config = require('../../utils/config');
const app = getApp();

const STATUS_OPTIONS = config.PLAN_STATUS_OPTIONS || [];
const STATUS_LABELS = STATUS_OPTIONS.map((o) => o.label);
const GOAL_STATUS = { PENDING: '待复评', ACHIEVED: '已达成', NOT_ACHIEVED: '未达成' };

Page({
  data: {
    planId: null,
    plan: null,
    details: [],
    goals: [],
    goalsLoading: true,
    goalsError: false,
    loading: true,
    statusText: config.PLAN_STATUS,
    isManager: false,
    canAdjust: false,
    // ---- 弹层 ----
    modalVisible: false,
    modalType: '', // detail 跟练动作 | plan 编辑计划 | schedule 生成排期
    modalTitle: '',
    saving: false,
    // 跟练动作
    step: 'pick', // pick 选动作 | form 填组次
    actionLoading: false,
    actionList: [],
    filteredActions: [],
    keyword: '',
    pickedAction: null,
    editingId: null,
    form: {
      actionId: null,
      sets: 3,
      reps: 10,
      durationMin: 0,
      holdSeconds: 0,
      remark: ''
    },
    // 计划编辑
    statusLabels: STATUS_LABELS,
    statusIndex: 0,
    planForm: {
      name: '',
      stage: 1,
      frequencyPerWeek: 5,
      startDate: '',
      endDate: '',
      remark: '',
      status: 'ACTIVE'
    },
    // 生成排期
    scheduleForm: {
      startDate: '',
      endDate: ''
    }
  },

  onLoad(options) {
    this.setData({ planId: options.planId, isManager: app.isManager() });
    this.loadDetail(options.planId);
  },

  onShow() {
    this.loadGoals();
  },

  onPullDownRefresh() {
    Promise.all([this.loadDetail(this.data.planId), this.loadGoals()])
      .finally(() => wx.stopPullDownRefresh());
  },

  async loadGoals() {
    const planId = this.data.planId;
    if (!planId) return;
    this.setData({ goalsLoading: true, goalsError: false });
    try {
      const rows = await request.get('/plans/' + planId + '/goals', {}, { showError: false });
      const goals = util.toList(rows).map((goal) => ({ ...goal, statusLabel: GOAL_STATUS[goal.status] }));
      this.setData({ goals });
    } catch {
      this.setData({ goalsError: true });
    } finally {
      this.setData({ goalsLoading: false });
    }
  },

  loadDetail(planId) {
    const self = this;
    if (!planId) {
      wx.showToast({ title: '缺少计划参数', icon: 'none' });
      return;
    }
    self.setData({ loading: true });
    return request
      .get('/plans/' + planId)
      .then((data) => {
        // data 可能为 { ...plan, details:[...] } 或 { plan:{...}, details:[...] }
        const plan = data && data.plan ? data.plan : data;
        const status = plan.status || 'ACTIVE';
        self.setData({
          plan: {
            id: plan.id,
            name: plan.name || '治疗计划',
            stage: plan.stage,
            startDate: plan.startDate,
            endDate: plan.endDate,
            frequencyPerWeek: plan.frequencyPerWeek,
            remark: plan.remark,
            status: status,
            patientName: plan.patientName || null,
            therapistName: plan.therapistName || null
          },
          canAdjust: status === 'ACTIVE' || status === 'ADJUSTED',
          details: util
            .toList(data && data.details ? data.details : plan.details)
            .map((d) => self.decorateDetail(d))
        });
      })
      .catch((err) => {
        console.error('[plan-detail] 加载失败', err);
      })
      .finally(() => {
        self.setData({ loading: false });
      });
  },

  decorateDetail(d) {
    const action = d.action || null;
    const equipment = d.equipment || null;
    return {
      id: d.id,
      planId: d.planId,
      actionId: d.actionId || (action && action.id),
      actionName: (action && action.name) || d.actionName || '训练动作',
      description: (action && action.description) || d.actionDescription || d.description || null,
      bodyPart: (action && action.bodyPart) || d.bodyPart || null,
      difficulty: (action && action.difficulty) || d.difficulty || null,
      videoId: (action && action.videoId) || d.videoId || null,
      equipmentName: (equipment && equipment.name) || d.equipmentName || null,
      sets: d.sets != null ? d.sets : 1,
      reps: d.reps != null ? d.reps : 1,
      durationMin: d.durationMin != null ? d.durationMin : 0,
      holdSeconds: d.holdSeconds != null ? d.holdSeconds : 0,
      sortOrder: d.sortOrder,
      remark: d.remark,
      source: d.source || 'THERAPIST',
      isSelf: (d.source || 'THERAPIST') === 'PATIENT',
      // 患者端仅能维护自己添加的动作, 是否可编辑由服务端判定
      editable: d.editable !== false
    };
  },

  // ============================================================
  // 弹层通用
  // ============================================================
  closeModal() {
    this.setData({ modalVisible: false, saving: false });
  },

  /** 禁止弹层滚动穿透 */
  noop() {},

  // ============================================================
  // 编辑计划 (治疗师/管理员)
  // ============================================================
  openPlanEditor() {
    const plan = this.data.plan || {};
    const idx = STATUS_OPTIONS.findIndex((o) => o.value === (plan.status || 'ACTIVE'));
    this.setData({
      modalVisible: true,
      modalType: 'plan',
      modalTitle: '编辑治疗计划',
      statusIndex: idx >= 0 ? idx : 0,
      planForm: {
        name: plan.name || '',
        stage: plan.stage || 1,
        frequencyPerWeek: plan.frequencyPerWeek || 5,
        startDate: plan.startDate || '',
        endDate: plan.endDate || '',
        remark: plan.remark || '',
        status: plan.status || 'ACTIVE'
      }
    });
  },

  onPlanInput(e) {
    const field = e.currentTarget.dataset.field;
    const value = e.detail.value;
    if (field === 'name' || field === 'remark') {
      this.setData({ ['planForm.' + field]: value });
      return;
    }
    const num = parseInt(value, 10);
    this.setData({ ['planForm.' + field]: isNaN(num) ? 0 : num });
  },

  onPlanDateChange(e) {
    const field = e.currentTarget.dataset.field;
    this.setData({ ['planForm.' + field]: e.detail.value });
  },

  onPlanStatusChange(e) {
    const index = Number(e.detail.value) || 0;
    const option = STATUS_OPTIONS[index];
    this.setData({ statusIndex: index, 'planForm.status': option ? option.value : 'ACTIVE' });
  },

  savePlan() {
    const self = this;
    const d = self.data;
    const form = d.planForm;
    if (d.saving) return;
    if (!form.name || !form.name.trim()) {
      wx.showToast({ title: '请填写计划名称', icon: 'none' });
      return;
    }
    if (form.startDate && form.endDate && form.startDate > form.endDate) {
      wx.showToast({ title: '结束日期不能早于开始日期', icon: 'none' });
      return;
    }

    const payload = {
      name: form.name.trim(),
      stage: form.stage > 0 ? form.stage : 1,
      frequencyPerWeek: form.frequencyPerWeek > 0 ? form.frequencyPerWeek : 5,
      remark: form.remark || ''
    };
    if (form.startDate) payload.startDate = form.startDate;
    if (form.endDate) payload.endDate = form.endDate;

    const statusChanged = form.status && form.status !== (d.plan && d.plan.status);

    self.setData({ saving: true });
    request
      .put('/plans/' + d.planId, payload)
      .then(() => {
        if (!statusChanged) return null;
        return request.put('/plans/' + d.planId + '/status', { status: form.status });
      })
      .then(() => {
        wx.showToast({ title: '计划已更新', icon: 'success' });
        self.setData({ modalVisible: false, saving: false });
        self.loadDetail(d.planId);
      })
      .catch((err) => {
        console.error('[plan-detail] 保存计划失败', err);
        self.setData({ saving: false });
      });
  },

  // ============================================================
  // 生成排期 (治疗师/管理员)
  // ============================================================
  openSchedule() {
    const plan = this.data.plan || {};
    const today = util.formatDate(new Date());
    this.setData({
      modalVisible: true,
      modalType: 'schedule',
      modalTitle: '生成训练排期',
      scheduleForm: {
        startDate: plan.startDate || today,
        endDate: plan.endDate || today
      }
    });
  },

  onScheduleDateChange(e) {
    const field = e.currentTarget.dataset.field;
    this.setData({ ['scheduleForm.' + field]: e.detail.value });
  },

  doGenerateSchedule() {
    const self = this;
    const d = self.data;
    const f = d.scheduleForm;
    if (d.saving) return;
    if (!f.startDate || !f.endDate) {
      wx.showToast({ title: '请选择排期起止日期', icon: 'none' });
      return;
    }
    if (f.startDate > f.endDate) {
      wx.showToast({ title: '结束日期不能早于开始日期', icon: 'none' });
      return;
    }
    self.setData({ saving: true });
    request
      .post('/plans/' + d.planId + '/schedule', { startDate: f.startDate, endDate: f.endDate })
      .then((count) => {
        const n = typeof count === 'number' ? count : parseInt(count, 10) || 0;
        wx.showToast({ title: '已生成 ' + n + ' 条排期', icon: 'none' });
        self.setData({ modalVisible: false, saving: false });
      })
      .catch((err) => {
        console.error('[plan-detail] 生成排期失败', err);
        self.setData({ saving: false });
      });
  },

  // ============================================================
  // 跟练动作: 自选 / 添加 / 调整 / 删除
  // ============================================================
  openAdd() {
    this.setData({
      modalVisible: true,
      modalType: 'detail',
      modalTitle: this.data.isManager ? '添加跟练动作' : '自选跟练动作',
      step: 'pick',
      keyword: '',
      pickedAction: null,
      editingId: null,
      form: { actionId: null, sets: 3, reps: 10, durationMin: 0, holdSeconds: 0, remark: '' }
    });
    this.loadActions();
  },

  openEdit(e) {
    const id = e.currentTarget.dataset.id;
    const item = this.data.details.find((d) => String(d.id) === String(id));
    if (!item) return;
    this.setData({
      modalVisible: true,
      modalType: 'detail',
      modalTitle: '调整跟练动作',
      step: 'form',
      editingId: item.id,
      pickedAction: {
        id: item.actionId,
        name: item.actionName,
        description: item.description,
        bodyPart: item.bodyPart,
        difficulty: item.difficulty
      },
      form: {
        actionId: item.actionId,
        sets: item.sets || 1,
        reps: item.reps || 0,
        durationMin: item.durationMin || 0,
        holdSeconds: item.holdSeconds || 0,
        remark: item.remark || ''
      }
    });
  },

  backToPick() {
    this.setData({ step: 'pick', pickedAction: null });
  },

  loadActions() {
    const self = this;
    if (self.data.actionLoading) return;
    self.setData({ actionLoading: true });
    return request
      .get('/actions', {}, { showError: false })
      .then((data) => {
        const usedIds = (self.data.details || []).map((d) => String(d.actionId));
        const list = util.toList(data).map((a) => ({
          id: a.id,
          name: a.name || '训练动作',
          description: a.description || '',
          bodyPart: a.bodyPart || '',
          difficulty: a.difficulty,
          durationMin: a.durationMin || 0,
          used: usedIds.indexOf(String(a.id)) >= 0
        }));
        self.setData({ actionList: list });
        self.applyFilter();
      })
      .catch((err) => {
        console.error('[plan-detail] 动作库加载失败', err);
      })
      .finally(() => {
        self.setData({ actionLoading: false });
      });
  },

  onKeywordInput(e) {
    this.setData({ keyword: e.detail.value || '' });
    this.applyFilter();
  },

  applyFilter() {
    const kw = (this.data.keyword || '').trim().toLowerCase();
    const list = this.data.actionList || [];
    const filtered = kw
      ? list.filter(
          (a) =>
            (a.name || '').toLowerCase().indexOf(kw) >= 0 ||
            (a.bodyPart || '').toLowerCase().indexOf(kw) >= 0
        )
      : list;
    this.setData({ filteredActions: filtered });
  },

  pickAction(e) {
    const id = e.currentTarget.dataset.id;
    const action = (this.data.actionList || []).find((a) => String(a.id) === String(id));
    if (!action) return;
    if (action.used) {
      wx.showToast({ title: '该动作已在计划中', icon: 'none' });
      return;
    }
    this.setData({
      step: 'form',
      pickedAction: action,
      'form.actionId': action.id,
      'form.durationMin': action.durationMin || 0
    });
  },

  onFormInput(e) {
    const field = e.currentTarget.dataset.field;
    const value = e.detail.value;
    const num = parseInt(value, 10);
    this.setData({ ['form.' + field]: isNaN(num) ? 0 : num });
  },

  onRemarkInput(e) {
    this.setData({ 'form.remark': e.detail.value || '' });
  },

  saveAction() {
    const self = this;
    const d = self.data;
    if (!d.form.actionId) {
      wx.showToast({ title: '请选择跟练动作', icon: 'none' });
      return;
    }
    if (d.saving) return;

    const payload = {
      actionId: d.form.actionId,
      sets: d.form.sets > 0 ? d.form.sets : 1,
      reps: d.form.reps >= 0 ? d.form.reps : 0,
      durationMin: d.form.durationMin >= 0 ? d.form.durationMin : 0,
      holdSeconds: d.form.holdSeconds >= 0 ? d.form.holdSeconds : 0,
      remark: d.form.remark || '',
      syncSchedule: true
    };

    self.setData({ saving: true });
    const task = d.editingId
      ? request.put('/plans/' + d.planId + '/details/' + d.editingId, payload)
      : request.post('/plans/' + d.planId + '/details', payload);

    task
      .then(() => {
        wx.showToast({ title: d.editingId ? '已更新' : '已添加', icon: 'success' });
        self.setData({ modalVisible: false, saving: false });
        self.loadDetail(d.planId);
      })
      .catch((err) => {
        console.error('[plan-detail] 保存跟练动作失败', err);
        self.setData({ saving: false });
      });
  },

  removeDetail(e) {
    const self = this;
    const id = e.currentTarget.dataset.id;
    const item = self.data.details.find((d) => String(d.id) === String(id));
    if (!item) return;
    wx.showModal({
      title: '删除跟练动作',
      content: '确认删除「' + item.actionName + '」？该动作未完成的排期会同步清理。',
      confirmColor: '#EF4444',
      success(res) {
        if (!res.confirm) return;
        request
          .del('/plans/' + self.data.planId + '/details/' + id)
          .then(() => {
            wx.showToast({ title: '已删除', icon: 'success' });
            self.loadDetail(self.data.planId);
          })
          .catch((err) => {
            console.error('[plan-detail] 删除失败', err);
          });
      }
    });
  },

  goTraining(e) {
    const id = e.currentTarget.dataset.id;
    const item = this.data.details.find((d) => String(d.id) === String(id));
    if (!item) return;
    const parts = [];
    if (this.data.planId) parts.push('planId=' + this.data.planId);
    if (item.id) parts.push('planDetailId=' + item.id);
    if (item.actionId) parts.push('actionId=' + item.actionId);
    if (item.actionName) parts.push('actionName=' + encodeURIComponent(item.actionName));
    if (item.sets) parts.push('sets=' + item.sets);
    if (item.reps) parts.push('reps=' + item.reps);
    if (item.durationMin) parts.push('durationMin=' + item.durationMin);
    if (item.holdSeconds) parts.push('holdSeconds=' + item.holdSeconds);
    wx.navigateTo({ url: '/pages/training/training?' + parts.join('&') });
  }
});
