/* ============================================================
   plugin.js - 插件管理
   ============================================================ */

registerPage('plugin', function(container) {
  container.innerHTML = `
    <div class="plugin-summary-grid" id="plugin-summary-grid">
      <div class="card"><div class="card-body loading">摘要加载中…</div></div>
    </div>
    <div class="card">
      <div class="filter-bar">
        <div class="filter-item">
          <label>状态</label>
          <select id="plugin-status" onchange="pluginPage.renderTable()">
            <option value="">全部</option>
            <option value="LOADED">LOADED</option>
            <option value="MISSING">MISSING</option>
            <option value="UNLOADED">UNLOADED</option>
          </select>
        </div>
        <div class="filter-item">
          <label>运行时</label>
          <select id="plugin-registered" onchange="pluginPage.renderTable()">
            <option value="">全部</option>
            <option value="true">已注册</option>
            <option value="false">未注册</option>
          </select>
        </div>
        <div class="filter-item">
          <label>关键字</label>
          <input id="plugin-keyword" placeholder="adapterType / 类名 / jar" oninput="pluginPage.renderTable()">
        </div>
        <button class="btn btn-success" onclick="pluginPage.scan()">扫描插件</button>
        <button class="btn" onclick="pluginPage.load()">刷新</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr>
            <th>适配器</th><th>状态</th><th>运行时</th><th>实现类</th><th>Jar 文件</th><th>版本</th><th>指纹</th><th>最近扫描</th><th>最近加载</th><th>错误信息</th><th>操作</th>
          </tr></thead>
          <tbody id="plugin-tbody"><tr><td colspan="11" class="loading">加载中…</td></tr></tbody>
        </table>
      </div>
    </div>`;
  pluginPage.load();
});

const pluginPage = (() => {
  let _summary = null;
  let _plugins = [];

  async function load() {
    const [summary, plugins] = await Promise.all([
      http.get('/adapter/plugins/summary'),
      http.get('/adapter/plugins')
    ]);
    if (!summary || !plugins) return;
    _summary = summary;
    _plugins = Array.isArray(plugins) ? plugins : [];
    renderSummary();
    renderTable();
  }

  function renderSummary() {
    const container = document.getElementById('plugin-summary-grid');
    if (!container || !_summary) return;
    container.innerHTML = `
      ${summaryCard('插件总数', _summary.totalPlugins, 'info')}
      ${summaryCard('已加载', _summary.loadedPlugins, 'success')}
      ${summaryCard('缺失', _summary.missingPlugins, _summary.missingPlugins > 0 ? 'danger' : 'default')}
      ${summaryCard('运行时已注册', _summary.registeredPlugins, 'primary')}
      ${summaryCard('手工适配器', _summary.manualAdapters, 'warning')}
    `;
  }

  function summaryCard(title, value, tone) {
    return `
      <div class="card plugin-summary-card plugin-summary-card--${tone}">
        <div class="card-body">
          <div class="plugin-summary-card__title">${title}</div>
          <div class="plugin-summary-card__value">${value ?? 0}</div>
        </div>
      </div>
    `;
  }

  function renderTable() {
    const tbody = document.getElementById('plugin-tbody');
    if (!tbody) return;
    const status = document.getElementById('plugin-status')?.value?.trim() || '';
    const registered = document.getElementById('plugin-registered')?.value?.trim() || '';
    const keyword = (document.getElementById('plugin-keyword')?.value || '').trim().toLowerCase();

    const list = _plugins.filter(item => {
      if (status && item.status !== status) return false;
      if (registered && String(Boolean(item.registered)) !== registered) return false;
      if (!keyword) return true;
      return [
        item.adapterType,
        item.adapterName,
        item.adapterClassName,
        item.jarFileName,
        item.jarFilePath,
        item.pluginVersion,
        item.lastErrorMessage
      ].filter(Boolean).some(value => String(value).toLowerCase().includes(keyword));
    });

    if (!list.length) {
      tbody.innerHTML = '<tr><td colspan="11" class="empty">暂无插件数据</td></tr>';
      return;
    }

    tbody.innerHTML = list.map(item => `
      <tr>
        <td>
          <div class="fw-500">${item.adapterType}</div>
          <div class="text-muted mt-4">${fmtEmpty(item.adapterName)}</div>
        </td>
        <td>${statusTag(item.status || 'UNKNOWN')}</td>
        <td>${item.registered ? '<span class="tag tag-success">已注册</span>' : '<span class="tag tag-warning">未注册</span>'}</td>
        <td title="${item.adapterClassName || ''}">${fmtEmpty(item.adapterClassName)}</td>
        <td title="${item.jarFilePath || ''}">
          <div>${fmtEmpty(item.jarFileName)}</div>
          <div class="text-muted mt-4">${fmtEmpty(item.jarFilePath)}</div>
        </td>
        <td>${fmtEmpty(item.pluginVersion)}</td>
        <td title="${item.jarFingerprint || ''}">${fmtFingerprint(item.jarFingerprint)}</td>
        <td>${fmtTime(item.lastScanAt)}</td>
        <td>${fmtTime(item.loadedAt)}</td>
        <td title="${item.lastErrorMessage || ''}">${fmtEmpty(item.lastErrorMessage)}</td>
        <td>
          <button class="btn btn-sm" onclick="pluginPage.reload('${item.adapterType}')">${item.registered ? '热更新' : '重新加载'}</button>
          ${item.registered && item.status === 'LOADED'
            ? `<button class="btn btn-sm btn-danger" onclick="pluginPage.unload('${item.adapterType}')">卸载</button>`
            : ''}
        </td>
      </tr>
    `).join('');
  }

  async function scan() {
    const result = await http.post('/adapter/plugins/scan');
    if (result !== null) {
      toast(result.message || '插件扫描完成', 'success');
      await load();
    }
  }

  async function unload(adapterType) {
    if (!confirm(`确认卸载插件适配器 ${adapterType}？`)) return;
    const result = await http.post(`/adapter/plugins/${encodeURIComponent(adapterType)}/unload`);
    if (result !== null) {
      toast(result.message || '插件卸载成功', 'success');
      await load();
    }
  }

  async function reload(adapterType) {
    if (!confirm(`确认重新加载插件适配器 ${adapterType}？如插件 jar 已替换，将执行热更新。`)) return;
    const result = await http.post(`/adapter/plugins/${encodeURIComponent(adapterType)}/reload`);
    if (result !== null) {
      const fingerprintTip = result.jarFingerprint ? `，指纹：${result.jarFingerprint.slice(0, 12)}...` : '';
      toast((result.message || '插件重新加载成功') + fingerprintTip, 'success');
      await load();
    }
  }

  function fmtFingerprint(value) {
    if (!value) return '<span class="text-muted">-</span>';
    const shortValue = `${value.slice(0, 12)}...${value.slice(-8)}`;
    return `<span class="mono" title="${value}">${shortValue}</span>`;
  }

  return { load, renderTable, scan, unload, reload };
})();
