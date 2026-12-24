/**
 * 统一请求封装
 * - 自动拼接 BASE_URL + API_PREFIX
 * - 自动携带 Authorization: Bearer <token>
 * - 统一处理 Result<T> 结构 { code, message, data }
 * - 401 时清除登录态并跳转登录页
 */
const config = require('./config');

/**
 * 构造完整请求地址, 支持两种写法:
 *  - request('/auth/login')         -> BASE_URL + '/api/auth/login'
 *  - request('/api/auth/login')     -> BASE_URL + '/api/auth/login'
 */
function buildUrl(url) {
  if (!url) return '';
  if (url.indexOf('http://') === 0 || url.indexOf('https://') === 0) {
    return url;
  }
  let path = url;
  if (path.indexOf(config.API_PREFIX) === 0) {
    path = path.slice(config.API_PREFIX.length);
  }
  if (path.charAt(0) !== '/') {
    path = '/' + path;
  }
  return config.BASE_URL + config.API_PREFIX + path;
}

/**
 * 跳转登录页 (清除本地登录态)
 */
function redirectToLogin() {
  getApp().logout();
  wx.reLaunch({ url: '/pages/login/login' });
}

/**
 * 核心请求方法
 * @param {Object} options { url, method, data, header, needAuth, showError }
 */
function request(options) {
  const {
    url,
    method = 'GET',
    data = {},
    header = {},
    needAuth = true,
    showError = true,
    timeout = config.TIMEOUT
  } = options || {};

  const token = wx.getStorageSync('token');
  const finalHeader = Object.assign(
    { 'Content-Type': 'application/json' },
    header
  );
  if (needAuth && token) {
    finalHeader.Authorization = 'Bearer ' + token;
  }

  return new Promise((resolve, reject) => {
    wx.request({
      url: buildUrl(url),
      method: method,
      data: data,
      header: finalHeader,
      timeout,
      success(res) {
        const status = res.statusCode;
        const body = res.data;

        // 未登录 / token 失效
        if (needAuth && (status === 401 || (body && body.code === 401))) {
          if (token === wx.getStorageSync('token')) {
            if (showError) {
              wx.showToast({ title: '登录已过期，请重新登录', icon: 'none' });
            }
            redirectToLogin();
          }
          reject(new Error('UNAUTHORIZED'));
          return;
        }

        // 统一 Result 结构
        if (body && typeof body === 'object' && 'code' in body) {
          if (body.code === 200) {
            resolve(body.data);
          } else {
            if (showError) {
              wx.showToast({ title: body.message || '请求失败', icon: 'none' });
            }
            reject(new Error(body.message || '请求失败'));
          }
          return;
        }

        // 非标准结构: 只要 HTTP 2xx 即视为成功
        if (status >= 200 && status < 300) {
          resolve(body);
        } else {
          if (showError) {
            wx.showToast({ title: '服务异常(' + status + ')', icon: 'none' });
          }
          reject(new Error('HTTP ' + status));
        }
      },
      fail(err) {
        if (showError) {
          const message = err?.errMsg?.includes('timeout') ? '连接超时，请检查网络后重试' : '网络异常，请检查后端服务';
          wx.showToast({ title: message, icon: 'none' });
        }
        reject(err);
      }
    });
  });
}

module.exports = {
  config: config,
  request: request,

  get(url, data, options) {
    return request(Object.assign({ url, method: 'GET', data }, options));
  },
  post(url, data, options) {
    return request(Object.assign({ url, method: 'POST', data }, options));
  },
  put(url, data, options) {
    return request(Object.assign({ url, method: 'PUT', data }, options));
  },
  del(url, data, options) {
    return request(Object.assign({ url, method: 'DELETE', data }, options));
  }
};
