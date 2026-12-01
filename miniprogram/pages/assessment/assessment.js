const request = require('../../utils/request');
const util = require('../../utils/util');
const app = getApp();

Page({
  data: {
    scales: [],
    activeScaleId: null,
    scale: null,          // { id, code, name, category, description, maxScore }
    items: [],            // 已解析条目 [{id,itemName,itemType,required,scoreWeight,options:[{label,score,checked}]}]
    note: '',
    previewScore: 0,
    loading: false,
    submitting: false
  },

  onLoad() {
    this.loadScales();
  },

  loadScales() {
    const self = this;
    request
      .get('/scales', {}, { showError: false })
      .then((data) => {
        const list = util.toList(data);
        self.setData({ scales: list });
        if (list.length > 0) {
          self.selectScale({ currentTarget: { dataset: { id: list[0].id } } });
        }
      })
      .catch((err) => {
        console.error('[assessment] 加载量表失败', err);
      });
  },

  selectScale(e) {
    const scaleId = e.currentTarget.dataset.id;
    if (String(scaleId) === String(this.data.activeScaleId)) return;
    this.setData({ activeScaleId: scaleId, loading: true, note: '', previewScore: 0 });
    const self = this;
    request
      .get('/scales/' + scaleId)
      .then((data) => {
        // data 可能为 { ...scale, items:[...] } 或含 scale 字段
        const scale = data && data.scale ? data.scale : data;
        const items = util.toList(data && data.items ? data.items : scale.items).map((it) => self.parseItem(it));
        self.setData({
          scale: {
            id: scale.id,
            code: scale.code,
            name: scale.name,
            category: scale.category,
            description: scale.description,
            maxScore: scale.maxScore
          },
          items
        });
      })
      .catch((err) => {
        console.error('[assessment] 加载量表详情失败', err);
      })
      .finally(() => {
        self.setData({ loading: false });
      });
  },

  /** 解析条目: options JSON 字符串 -> 数组, 附加 checked 状态 */
  parseItem(it) {
    let options = [];
    if (typeof it.options === 'string') {
      try {
        options = JSON.parse(it.options) || [];
      } catch (e) {
        options = [];
      }
    } else if (Array.isArray(it.options)) {
      options = it.options;
    }
    return {
      id: it.id,
      itemName: it.itemName,
      itemType: (it.itemType || 'SINGLE').toUpperCase(),
      required: it.required != null ? it.required : 1,
      scoreWeight: Number(it.scoreWeight || 1),
      options: options.map((o) => ({
        label: o.label,
        score: Number(o.score),
        checked: false
      }))
    };
  },

  /** 单选: 点击选项 */
  onOptionTap(e) {
    const itemId = String(e.currentTarget.dataset.itemId);
    const optIndex = e.currentTarget.dataset.index;
    const items = this.data.items.map((it) => {
      if (String(it.id) === itemId) {
        return Object.assign({}, it, {
          options: it.options.map((o, i) => Object.assign({}, o, { checked: i === optIndex }))
        });
      }
      return it;
    });
    this.setData({ items });
    this.updatePreview(items);
  },

  /** 多选: 切换选项 */
  onOptionToggle(e) {
    const itemId = String(e.currentTarget.dataset.itemId);
    const optIndex = e.currentTarget.dataset.index;
    const items = this.data.items.map((it) => {
      if (String(it.id) === itemId) {
        return Object.assign({}, it, {
          options: it.options.map((o, i) => Object.assign({}, o, { checked: i === optIndex ? !o.checked : o.checked }))
        });
      }
      return it;
    });
    this.setData({ items });
    this.updatePreview(items);
  },

  onNoteInput(e) {
    this.setData({ note: e.detail.value });
  },

  /** 计算试算总分 (Σ score × weight) */
  updatePreview(items) {
    let total = 0;
    (items || this.data.items).forEach((it) => {
      const checkedOptions = it.options.filter((o) => o.checked);
      let itemScore = 0;
      if (it.itemType === 'MULTI') {
        itemScore = checkedOptions.reduce((sum, o) => sum + o.score, 0);
      } else {
        itemScore = checkedOptions.length > 0 ? checkedOptions[0].score : 0;
      }
      total += itemScore * it.scoreWeight;
    });
    this.setData({ previewScore: Math.round(total * 100) / 100 });
  },

  /** 构建 answers 并做必填校验 */
  buildAnswers() {
    const answers = [];
    const missing = [];
    this.data.items.forEach((it) => {
      const checkedOptions = it.options.filter((o) => o.checked);
      if (it.itemType === 'TEXT') return; // 主观描述不进计分 answers
      if (it.required && checkedOptions.length === 0) {
        missing.push(it.itemName);
        return;
      }
      if (it.itemType === 'MULTI') {
        checkedOptions.forEach((o) => {
          answers.push({ itemId: it.id, selectedScore: o.score });
        });
      } else if (checkedOptions.length > 0) {
        answers.push({ itemId: it.id, selectedScore: checkedOptions[0].score });
      }
    });
    return { answers, missing };
  },

  submit() {
    if (this.data.submitting) return;
    if (!this.data.scale) {
      wx.showToast({ title: '请选择量表', icon: 'none' });
      return;
    }
    const { answers, missing } = this.buildAnswers();
    if (missing.length > 0) {
      wx.showToast({ title: '请完成：' + missing[0], icon: 'none' });
      return;
    }
    if (answers.length === 0) {
      wx.showToast({ title: '请选择至少一个条目', icon: 'none' });
      return;
    }

    const self = this;
    self.setData({ submitting: true });

    app
      .ensurePatientId()
      .then((patientId) => {
        return request.post('/assessments', {
          patientId: patientId,
          scaleId: self.data.scale.id,
          therapistId: null,
          stage: 'INITIAL',
          note: (self.data.note || '').trim() || null,
          answers: answers
        });
      })
      .then(() => {
        wx.showToast({ title: '评估提交成功', icon: 'success' });
      })
      .catch(() => {})
      .finally(() => {
        self.setData({ submitting: false });
      });
  }
});
