/**
 * 教学资源平台 - API 工具库
 * 统一封装 fetch 请求，处理 JWT 认证、错误处理
 */
const API_BASE = 'http://localhost:8080/api';

const Api = {
  /**
   * 获取存储的 JWT Token
   */
  getToken() {
    return localStorage.getItem('token');
  },

  /**
   * 获取当前登录用户信息
   */
  getUser() {
    try {
      const u = localStorage.getItem('user');
      return u ? JSON.parse(u) : null;
    } catch { return null; }
  },

  /**
   * 保存用户信息
   */
  setUser(user) {
    localStorage.setItem('user', JSON.stringify(user));
  },

  /**
   * 保存 Token
   */
  setToken(token) {
    localStorage.setItem('token', token);
  },

  /**
   * 清除登录状态
   */
  logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
  },

  /**
   * 是否已登录
   */
  isLoggedIn() {
    return !!this.getToken();
  },

  /**
   * 通用请求方法
   */
  async request(method, path, options = {}) {
    const url = path.startsWith('http') ? path : `${API_BASE}${path}`;
    const headers = {};

    // 如果有 body 且不是 FormData，设 JSON
    if (options.body && !(options.body instanceof FormData)) {
      headers['Content-Type'] = 'application/json';
    }

    // JWT Token
    const token = localStorage.getItem('token');
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    try {
      const res = await fetch(url, {
        method,
        headers,
        ...options,
        body: options.body instanceof FormData
          ? options.body
          : options.body ? JSON.stringify(options.body) : undefined
      });

      // 处理 401
      if (res.status === 401) {
        Api.logout();
        if (window.location.pathname.indexOf('login.html') === -1) {
          window.location.href = 'login.html?expired=1';
        }
        throw new Error('登录已过期，请重新登录');
      }

      const data = await res.json();
      if (!res.ok || (data.code && data.code !== 200)) {
        throw new Error(data.message || `请求失败 (${res.status})`);
      }
      return data;
    } catch (err) {
      if (err.name === 'TypeError' && err.message.includes('fetch')) {
        throw new Error('网络连接失败，请检查后端服务是否启动');
      }
      throw err;
    }
  },

  get(path, params = {}) {
    const qs = Object.entries(params)
      .filter(([, v]) => v !== undefined && v !== null && v !== '')
      .map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(v)}`)
      .join('&');
    const fullPath = qs ? `${path}?${qs}` : path;
    return this.request('GET', fullPath);
  },

  post(path, body) {
    return this.request('POST', path, { body });
  },

  put(path, body) {
    return this.request('PUT', path, { body });
  },

  delete(path) {
    return this.request('DELETE', path);
  },

  /**
   * 上传文件
   */
  async upload(path, formData, onProgress) {
    const url = path.startsWith('http') ? path : `${API_BASE}${path}`;
    const token = localStorage.getItem('token');

    return new Promise((resolve, reject) => {
      const xhr = new XMLHttpRequest();
      xhr.open('POST', url);
      if (token) xhr.setRequestHeader('Authorization', `Bearer ${token}`);

      xhr.upload.onprogress = (e) => {
        if (e.lengthComputable && onProgress) {
          onProgress(Math.round((e.loaded / e.total) * 100));
        }
      };

      xhr.onload = () => {
        if (xhr.status === 401) {
          Api.logout();
          window.location.href = 'login.html?expired=1';
          reject(new Error('登录已过期'));
          return;
        }
        try {
          const data = JSON.parse(xhr.responseText);
          if (xhr.status >= 200 && xhr.status < 300 && (!data.code || data.code === 200)) {
            resolve(data);
          } else {
            reject(new Error(data.message || `上传失败 (${xhr.status})`));
          }
        } catch {
          reject(new Error('解析响应失败'));
        }
      };

      xhr.onerror = () => reject(new Error('网络连接失败'));
      xhr.send(formData);
    });
  }
};

// ===== Toast 消息 =====
function toast(type, msg) {
  let w = document.getElementById('toasts');
  if (!w) {
    w = document.createElement('div');
    w.id = 'toasts';
    w.className = 'toasts';
    document.body.appendChild(w);
  }
  const el = document.createElement('div');
  el.className = 'toast ' + type;
  el.innerHTML = `<span style="color:${type === 'ok' ? 'var(--ok)' : 'var(--red)'};font-weight:700">${type === 'ok' ? '✓' : '✕'}</span> ${msg}`;
  w.appendChild(el);
  setTimeout(() => { el.classList.add('out'); setTimeout(() => el.remove(), 300); }, 2500);
}

// ===== 弹窗 =====
function openMod(id) {
  document.getElementById(id).classList.add('on');
  document.body.style.overflow = 'hidden';
}
function closeMod(id) {
  document.getElementById(id).classList.remove('on');
  document.body.style.overflow = '';
}

// ===== 格式化 =====
function formatDate(str) {
  if (!str) return '';
  const d = new Date(str);
  return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')} ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}`;
}

function formatSize(bytes) {
  if (!bytes) return '0 B';
  const units = ['B','KB','MB','GB'];
  let i = 0;
  let size = bytes;
  while (size >= 1024 && i < units.length - 1) { size /= 1024; i++; }
  return size.toFixed(i > 0 ? 1 : 0) + ' ' + units[i];
}

function formatCount(n) {
  if (n >= 10000) return (n / 10000).toFixed(1) + '万';
  if (n >= 1000) return (n / 1000).toFixed(1) + 'k';
  return String(n);
}

// ===== 状态映射 =====
const STATUS_MAP = {
  'DRAFT': { cls: 'info', text: '草稿' },
  'PENDING_REVIEW': { cls: 'warn', text: '待审核' },
  'PUBLISHED': { cls: 'ok', text: '已发布' },
  'REJECTED': { cls: 'err', text: '已驳回' },
  'OPEN': { cls: 'ok', text: '进行中' },
  'CLOSED': { cls: 'err', text: '已关闭' },
  'REVIEWING': { cls: 'warn', text: '评审中' },
  'COMPLETED': { cls: 'info', text: '已完成' }
};

function statusBadge(status) {
  const s = STATUS_MAP[status] || { cls: 'info', text: status };
  return `<span class="badge ${s.cls}">${s.text}</span>`;
}

// ===== 页面初始化 =====
document.addEventListener('DOMContentLoaded', () => {
  // 弹窗关闭
  document.querySelectorAll('.overlay').forEach(o => {
    o.addEventListener('click', function(e) {
      if (e.target === this) { this.classList.remove('on'); document.body.style.overflow = ''; }
    });
  });
  document.addEventListener('keydown', e => {
    if (e.key === 'Escape') {
      document.querySelectorAll('.overlay.on').forEach(o => { o.classList.remove('on'); document.body.style.overflow = ''; });
    }
  });
});
