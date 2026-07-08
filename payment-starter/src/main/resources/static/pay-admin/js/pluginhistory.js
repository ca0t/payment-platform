/* ============================================================
   pluginhistory.js - 插件扫描日志
   ============================================================ */

registerPage('pluginhistory', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="filter-bar">
        <div class="filter-item">
          <label>状态</label>
          <select id="plugin-history-status">
            <option value="">全部</option>
            <option value="SUCCESS">SUCCESS</option>
            <option value="PARTIAL">PARTIAL</option>
            <option value="FAILED">FAILED</option>
          </select>
        </div>
        <div class="filter-item">
          <label>关键字</label>
          <input id="plugin-history-keyword" placeholder="批次号 / 目录 / 日志内容">
        </div>
        <button class="btn btn-primary" onclick="pluginHistoryPage.search()">查询</button>
        <button class="btn" onclick="pluginHistoryPage.reset()">重置</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr>
            <th>批次号</th><th>状态</th><th>目录</th><th>Jar</th><th>新增</th><th>跳过</th><th>失败</th><th>耗时</th><th>扫描时间</th><th>操作</th>
          </tr></thead>
          <tbody id="plugin-history-tbody"><tr><td colspan="10" class="loading">加载中…</td></tr></tbody>
        </table>
      </div>
      <div id="plugin-history-pagination" class="pagination"></div>
    </div>`;
  pluginHistoryPage.search();
});

const pluginHistoryPage = (() => {
  let _curPage = 1;
  let _records = [];

  function getParams(page) {
    return {
      page: page || 1,
      pageSize: 20,
      status: document.getElementById('plugin-history-status')?.value?.trim() || undefined,
      keyword: document.getElementById('plugin-history-keyword')?.value?.trim() || undefined,
    };
  }

  function search(page) {
    _curPage = page || 1;
    http.get('/plugin-history', getParams(_curPage)).then(result => {
      if (!result) return;
      _records = result.records || [];
      renderTable(_records);
      renderPagination('plugin-history-pagination', result, p => search(p));
    });
  }

  function reset() {
    ['plugin-history-status', 'plugin-history-keyword'].forEach(id => {
      const el = document.getElementById(id);
      if (el) el.value = '';
    });
    search(1);
  }

  function renderTable(list) {
    const tbody = document.getElementById('plugin-history-tbody');
    if (!tbody) return;
    if (!list.length) {
      tbody.innerHTML = '<tr><td colspan="10" class="empty">暂无扫描记录</td></tr>';
      return;
    }
    tbody.innerHTML = list.map(item => `
      <tr>
        <td><span class="fw-500">${item.scanBatchNo}</span></td>
        <td>${statusTag(item.status)}</td>
        <td title="${item.pluginDir || ''}">${fmtEmpty(item.pluginDir)}</td>
        <td>${item.scannedJarCount ?? 0}</td>
        <td>${item.loadedAdapterCount ?? 0}</td>
        <td>${item.skippedJarCount ?? 0}</td>
        <td>${item.failedJarCount ?? 0}</td>
        <td>${item.durationMs != null ? item.durationMs + 'ms' : '-'}</td>
        <td>${fmtTime(item.scannedAt)}</td>
        <td><button class="btn btn-sm" onclick="pluginHistoryPage.openDetail(${item.id})">详情</button></td>
      </tr>
    `).join('');
  }

  function openDetail(id) {
    const item = _records.find(row => Number(row.id) === Number(id));
    if (!item) {
      toast('记录不存在，请刷新后重试', 'error');
      return;
    }
    createModal({
      id: 'plugin-history-detail-modal',
      title: `扫描详情 #${item.scanBatchNo}`,
      size: 'modal-xl',
      content: `
        <div class="detail-grid" style="margin-bottom:16px">
          <div class="detail-label">批次号</div><div class="detail-value">${fmtEmpty(item.scanBatchNo)}</div>
          <div class="detail-label">状态</div><div class="detail-value">${statusTag(item.status)}</div>
          <div class="detail-label">插件目录</div><div class="detail-value">${fmtEmpty(item.pluginDir)}</div>
          <div class="detail-label">扫描 Jar</div><div class="detail-value">${item.scannedJarCount ?? 0}</div>
          <div class="detail-label">新增加载</div><div class="detail-value">${item.loadedAdapterCount ?? 0}</div>
          <div class="detail-label">跳过</div><div class="detail-value">${item.skippedJarCount ?? 0}</div>
          <div class="detail-label">失败</div><div class="detail-value">${item.failedJarCount ?? 0}</div>
          <div class="detail-label">耗时</div><div class="detail-value">${item.durationMs != null ? item.durationMs + 'ms' : '-'}</div>
          <div class="detail-label">扫描时间</div><div class="detail-value">${fmtTime(item.scannedAt)}</div>
          <div class="detail-label">摘要</div><div class="detail-value">${fmtEmpty(item.message)}</div>
        </div>
        <div class="detail-section">详细日志</div>
        <div class="code-block">${escapeHtml(item.detailLog || '(空)')}</div>`,
      footer: `<button class="btn" onclick="closeModal('plugin-history-detail-modal')">关闭</button>`
    });
    openModal('plugin-history-detail-modal');
  }

  function escapeHtml(value) {
    return String(value ?? '').replace(/[&<>"']/g, char => ({
      '&': '&amp;',
      '<': '&lt;',
      '>': '&gt;',
      '"': '&quot;',
      "'": '&#39;',
    }[char]));
  }

  return { search, reset, openDetail };
})();
