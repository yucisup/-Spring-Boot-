const request = require('../../utils/request');
const util = require('../../utils/util');

Page({
  data: {
    scheduleId: null,
    planDetailId: null,
    actionId: null,
    action: {
      id: null,
      name: '',
      description: '',
      bodyPart: '',
      difficulty: null,
      durationMin: null,
      videoId: null
    },
    sets: 1,
    reps: 1,
    durationMin: 0,
    holdSeconds: 0,
    videoUrl: '',
    loading: true,
    videoLoading: false,
    noVideo: false
  },

  onLoad(options) {
    this.setData({
      scheduleId: options.scheduleId || '',
      planDetailId: options.planDetailId || '',
      actionId: options.actionId || '',
      sets: parseInt(options.sets, 10) || 1,
      reps: parseInt(options.reps, 10) || 1,
      durationMin: parseInt(options.durationMin, 10) || 0,
      holdSeconds: parseInt(options.holdSeconds, 10) || 0
    });
    if (options.actionName) {
      this.setData({ 'action.name': decodeURIComponent(options.actionName) });
    }
    if (options.actionId) {
      this.setData({ 'action.id': options.actionId });
    }
    this.loadAction();
  },

  /** 通过动作列表获取动作详情(含 videoId), 再获取播放地址 */
  loadAction() {
    const self = this;
    if (!this.data.actionId) {
      // 无 actionId: 仅展示传入的说明
      self.setData({ loading: false, noVideo: true });
      return;
    }
    request
      .get('/actions', {}, { showError: false })
      .then((data) => {
        const list = util.toList(data);
        const action = list.find((a) => String(a.id) === String(self.data.actionId)) || null;
        if (!action) {
          throw new Error('未找到动作');
        }
        self.setData({
          action: {
            id: action.id,
            name: action.name || self.data.action.name || '训练动作',
            description: action.description || '',
            bodyPart: action.bodyPart,
            difficulty: action.difficulty,
            durationMin: action.durationMin,
            videoId: action.videoId
          }
        });
        if (action.videoId) {
          return self.loadVideoUrl(action.videoId);
        }
        self.setData({ noVideo: true });
      })
      .catch((err) => {
        console.error('[training] 加载动作失败', err);
        self.setData({ noVideo: true });
      })
      .finally(() => {
        self.setData({ loading: false });
      });
  },

  /** 调用 /api/videos/{id}/play 获取带鉴权的播放地址 */
  loadVideoUrl(videoId) {
    const self = this;
    self.setData({ videoLoading: true });
    return request
      .get('/videos/' + videoId + '/play', {}, { showError: false })
      .then((data) => {
        let url = '';
        if (typeof data === 'string') {
          url = data;
        } else if (data && typeof data === 'object') {
          url = data.url || data.playUrl || data.src || data.playUrl || '';
          // 若返回相对路径, 拼接后端基址
          if (url && url.indexOf('http') !== 0) {
            url = request.config.BASE_URL + '/' + url.replace(/^\/+/, '');
          }
        }
        self.setData({ videoUrl: url, noVideo: !url });
      })
      .catch((err) => {
        console.error('[training] 获取播放地址失败', err);
        self.setData({ videoUrl: '', noVideo: true });
      })
      .finally(() => {
        self.setData({ videoLoading: false });
      });
  },

  onVideoError() {
    wx.showToast({ title: '视频加载失败', icon: 'none' });
  },

  goCheckin() {
    const d = this.data;
    const parts = [];
    if (d.scheduleId) parts.push('scheduleId=' + d.scheduleId);
    if (d.planDetailId) parts.push('planDetailId=' + d.planDetailId);
    if (d.actionId) parts.push('actionId=' + d.actionId);
    if (d.action && d.action.name) parts.push('actionName=' + encodeURIComponent(d.action.name));
    wx.navigateTo({ url: '/pages/checkin/checkin?' + parts.join('&') });
  }
});
