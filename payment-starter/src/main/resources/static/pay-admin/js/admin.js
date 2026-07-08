/* ============================================================
   admin.js - 公共工具库
   ============================================================ */

// ── API 基础路径 ──────────────────────────────────────────────
const API = `${window.__PAYMENT_ADMIN_BASE__ || '/payment-admin'}/api`;

function readCookie(name) {
  const escapedName = name.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const match = document.cookie.match(new RegExp(`(?:^|;\\s*)${escapedName}=([^;]*)`));
  return match ? decodeURIComponent(match[1]) : '';
}

function readStorageToken() {
  const storageKeys = [
    'Admin-Token',
    'admin-token',
    'Authorization',
    'authorization',
    'token',
  ];

  for (const storage of [window.localStorage, window.sessionStorage]) {
    if (!storage) continue;
    for (const key of storageKeys) {
      const value = storage.getItem(key);
      if (value) return value;
    }
  }
  return '';
}

function normalizeAuthorizationToken(rawToken) {
  if (!rawToken) return '';
  const token = String(rawToken).trim();
  if (!token || token === 'null' || token === 'undefined') return '';
  return token.startsWith('Bearer ') ? token.slice(7).trim() : token;
}

function getAdminAuthorizationToken() {
  return normalizeAuthorizationToken(readCookie('Admin-Token') || readStorageToken());
}

function buildAuthHeaders(extraHeaders = {}) {
  const token = getAdminAuthorizationToken();
  const headers = {
    'Timestamp': String(Date.now()),
    'ClientType': 'admin',
    ...extraHeaders,
  };

  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  return headers;
}

// ── fetch 封装 ───────────────────────────────────────────────
async function request(method, url, data) {
  const opts = {
    method,
    credentials: 'include',
    headers: buildAuthHeaders({
      'Content-Type': 'application/json',
      'Accept': 'application/json'
    }),
  };
  if (data && method !== 'GET') opts.body = JSON.stringify(data);

  const fullUrl = url.startsWith('http') ? url : API + url;
  try {
    const res = await fetch(fullUrl, opts);
    const json = await res.json();
    const success = res.ok && (json.code === 0 || json.code === 200 || json.code === '0' || json.code === '200');
    if (!success) {
      toast(json.message || '请求失败', 'error');
      return null;
    }
    return json.data == null ? true : json.data;
  } catch (e) {
    toast('网络错误：' + e.message, 'error');
    return null;
  }
}

const http = {
  get:    (url, params) => {
    const qs = params ? '?' + new URLSearchParams(
      Object.fromEntries(Object.entries(params).filter(([,v]) => v !== undefined && v !== ''))
    ).toString() : '';
    return request('GET', url + qs);
  },
  post:   (url, data)   => request('POST',   url, data),
  put:    (url, data)   => request('PUT',    url, data),
  delete: (url)         => request('DELETE', url),
};

// ── Toast ─────────────────────────────────────────────────────
let _toastContainer;
function getToastContainer() {
  if (!_toastContainer) {
    _toastContainer = document.createElement('div');
    _toastContainer.id = 'toast-container';
    document.body.appendChild(_toastContainer);
  }
  return _toastContainer;
}

function toast(msg, type = 'info') {
  const el = document.createElement('div');
  el.className = `toast toast-${type}`;
  el.textContent = msg;
  getToastContainer().appendChild(el);
  setTimeout(() => el.remove(), 3000);
}

// ── Modal ─────────────────────────────────────────────────────
function openModal(id) {
  document.getElementById(id).style.display = 'flex';
}
function closeModal(id) {
  document.getElementById(id).style.display = 'none';
}

function createModal({ id, title, size = '', content, footer }) {
  const existing = document.getElementById(id);
  if (existing) existing.remove();

  const mask = document.createElement('div');
  mask.className = 'modal-mask';
  mask.id = id;
  mask.style.display = 'none';
  mask.innerHTML = `
    <div class="modal ${size}">
      <div class="modal-header">
        <h3>${title}</h3>
        <button class="modal-close" onclick="closeModal('${id}')">&times;</button>
      </div>
      <div class="modal-body">${content}</div>
      <div class="modal-footer">${footer}</div>
    </div>`;
  // Close on mask click
  mask.addEventListener('click', e => { if (e.target === mask) closeModal(id); });
  document.body.appendChild(mask);
  return mask;
}

// ── Pagination ────────────────────────────────────────────────
function renderPagination(containerId, pageResult, onPageChange) {
  const { total, page, pageSize, totalPages } = pageResult;
  const el = document.getElementById(containerId);
  if (!el) return;
  const start = (page - 1) * (pageSize || 10) + 1;
  const end = Math.min(start + (pageSize || 10) - 1, total);

  el.innerHTML = `
    <span class="page-info">第 ${start}-${end} 条，共 ${total} 条</span>
    <div class="pagination-btns">
      <button class="page-btn" data-page="${page - 1}" ${page <= 1 ? 'disabled' : ''}>‹</button>
      ${buildPageNumbers(page, totalPages)}
      <button class="page-btn" data-page="${page + 1}" ${page >= totalPages ? 'disabled' : ''}>›</button>
    </div>
  `;

  bindPaginationEvents(el, onPageChange);
}

function buildPageNumbers(current, total) {
  if (total <= 1) return '';
  const pages = [];
  const addBtn = (p, label) =>
    `<button class="page-btn ${p === current ? 'active' : ''}" data-page="${p}">${label}</button>`;

  if (total <= 7) {
    for (let i = 1; i <= total; i++) pages.push(addBtn(i, i));
  } else {
    pages.push(addBtn(1, 1));
    if (current > 4) pages.push('<span class="page-btn" style="border:none;background:none;cursor:default;color:var(--color-text-tertiary)">…</span>');
    for (let i = Math.max(2, current - 2); i <= Math.min(total - 1, current + 2); i++)
      pages.push(addBtn(i, i));
    if (current < total - 3) pages.push('<span class="page-btn" style="border:none;background:none;cursor:default;color:var(--color-text-tertiary)">…</span>');
    pages.push(addBtn(total, total));
  }
  return pages.join('');
}

function bindPaginationEvents(container, onPageChange) {
  container.querySelectorAll('.page-btn[data-page]').forEach(button => {
    button.addEventListener('click', () => {
      if (button.disabled) return;
      const page = Number(button.dataset.page);
      if (Number.isNaN(page)) return;
      onPageChange(page);
    });
  });
}

// ── Tag helpers ───────────────────────────────────────────────
function statusTag(status) {
  const map = {
    PAID: 'success', SUCCESS: 'success', ACTIVE: 'success', DONE: 'success',
    FAILED: 'danger', DISABLED: 'danger', EXHAUSTED: 'danger', SIGN_FAIL: 'danger', PARSE_ERROR: 'danger',
    PROCESSING: 'info', PENDING: 'info', PARTIAL: 'info', WAIT_CONFIRM: 'info',
    LOADED: 'success', UNLOADED: 'warning', MISSING: 'danger',
    INIT: 'default', ENABLED: 'success',
  };
  const type = map[status] || 'default';
  return `<span class="tag tag-${type}">${status}</span>`;
}

function enabledTag(enabled) {
  return enabled
    ? '<span class="tag tag-success">启用</span>'
    : '<span class="tag tag-danger">禁用</span>';
}

// ── Format helpers ────────────────────────────────────────────
function fmtAmount(fen) {
  if (fen == null) return '-';
  return '<span style="color:#4e76ae;font-weight:500">¥ ' + (fen / 100).toFixed(2) + '</span>';
}

function fmtTime(t) {
  if (!t) return '-';
  return new Date(t).toLocaleString('zh-CN', { hour12: false });
}

function fmtEmpty(v) {
  return v != null && v !== '' ? v : '<span class="text-muted">-</span>';
}

// ── Theme Switcher ────────────────────────────────────────────
const THEME_KEY = 'pay-admin-theme';
const DEFAULT_THEME = 'classic';

function getSavedTheme() {
  try {
    return localStorage.getItem(THEME_KEY) || DEFAULT_THEME;
  } catch (_) {
    return DEFAULT_THEME;
  }
}

function switchTheme(theme) {
  document.documentElement.setAttribute('data-theme', theme);
  try {
    localStorage.setItem(THEME_KEY, theme);
  } catch (_) { /* ignore */ }
  const sel = document.getElementById('theme-selector');
  if (sel) sel.value = theme;
}

// Initialize theme on load
(function initTheme() {
  const theme = getSavedTheme();
  document.documentElement.setAttribute('data-theme', theme);
  const sel = document.getElementById('theme-selector');
  if (sel) sel.value = theme;
})();

// ── SPA Router ────────────────────────────────────────────────
const pages = {};
const currentRoute = {
  name: '',
  state: null,
};

// Page-to-group mapping for breadcrumb path
const PAGE_GROUP = {
  adapter: '通道管理', channel: '通道管理', route: '通道管理', deductrule: '通道管理', bindroute: '通道管理',
  bindrecord: '业务查询', bindgroup: '业务查询', payoutorder: '业务查询', payrecord: '业务查询', refundorder: '业务查询',
  tradetest: '运维工具', channelbank: '运维工具', compensation: '运维工具', oplog: '运维工具', plugin: '运维工具', pluginhistory: '运维工具',
};

function registerPage(name, initFn) {
  pages[name] = initFn;
}

function getCurrentPageName() {
  return currentRoute.name;
}

function getCurrentPageState() {
  return currentRoute.state || {};
}

function navigateTo(name, options = {}) {
  currentRoute.name = name;
  currentRoute.state = options.state || null;

  const activeNav = options.activeNav || name;
  // Update sidebar
  document.querySelectorAll('.nav-item').forEach(el => {
    el.classList.toggle('active', el.dataset.page === activeNav);
  });
  // Update breadcrumb title and path
  const navEl = document.querySelector(`.nav-item[data-page="${activeNav}"]`);
  const pageLabel = options.title || navEl?.querySelector('.nav-label')?.textContent || '';
  const titleEl = document.getElementById('topbar-title');
  if (titleEl) {
    titleEl.textContent = pageLabel;
  }
  const pathEl = document.getElementById('breadcrumb-path');
  if (pathEl) {
    const group = PAGE_GROUP[activeNav] || '';
    pathEl.textContent = ['支付中台', group, pageLabel].filter(Boolean).join(' / ');
  }

  // Render page
  const main = document.getElementById('page-content');
  main.innerHTML = '<div class="loading">加载中…</div>';

  const initFn = pages[name];
  if (initFn) {
    setTimeout(() => { main.innerHTML = ''; initFn(main); }, 0);
  } else {
    main.innerHTML = '<div class="empty">页面不存在</div>';
  }
}
