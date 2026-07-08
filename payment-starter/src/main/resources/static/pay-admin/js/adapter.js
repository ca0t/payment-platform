/* ============================================================
   adapter.js - 适配器配置
   ============================================================ */

registerPage('adapter', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="card-header">
        <span class="card-title">适配器列表</span>
        <div class="ml-auto flex gap-8">
          <button class="btn btn-success" onclick="adapterPage.scanPlugins()">扫描插件</button>
          <button class="btn btn-primary" onclick="adapterPage.openCreate()">＋ 新增适配器</button>
          <button class="btn" onclick="adapterPage.load()">↻ 刷新</button>
        </div>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>适配器标识</th><th>适配器名称</th><th>来源</th><th>状态</th><th>运行时</th><th>实现类</th><th>插件 Jar</th><th>版本</th><th>最近扫描</th><th>错误信息</th></tr></thead>
          <tbody id="adapter-tbody"><tr><td colspan="10" class="loading">加载中…</td></tr></tbody>
        </table>
      </div>
    </div>`;

  adapterPage.load();
});

const adapterPage = (() => {
  function load() {
    http.get('/adapter').then(list => {
      const tbody = document.getElementById('adapter-tbody');
      if (!tbody || !list) return;
      if (!list.length) {
        tbody.innerHTML = '<tr><td colspan="10" class="empty">暂无数据</td></tr>';
        return;
      }
      tbody.innerHTML = list.map(item => `
        <tr>
          <td><span class="fw-500">${item.adapterType}</span></td>
          <td>${fmtEmpty(item.adapterName)}</td>
          <td>${sourceTag(item.sourceType)}</td>
          <td>${statusTag(item.status || 'UNKNOWN')}</td>
          <td>${item.registered ? '<span class="tag tag-success">已注册</span>' : '<span class="tag tag-warning">未注册</span>'}</td>
          <td title="${item.adapterClassName || ''}">${fmtEmpty(item.adapterClassName)}</td>
          <td title="${item.jarFilePath || ''}">${fmtEmpty(item.jarFileName)}</td>
          <td>${fmtEmpty(item.pluginVersion)}</td>
          <td>${fmtTime(item.lastScanAt)}</td>
          <td title="${item.lastErrorMessage || ''}">${fmtEmpty(item.lastErrorMessage)}</td>
        </tr>`).join('');
    });
  }

  function openCreate() {
    createModal({
      id: 'adapter-form-modal',
      title: '新增适配器',
      content: `
        <div class="form-grid">
          <div class="form-item">
            <label>适配器标识 <span class="required">*</span></label>
            <input id="a-adapterType" placeholder="如 XINGYUN">
          </div>
          <div class="form-item">
            <label>适配器名称 <span class="required">*</span></label>
            <input id="a-adapterName" placeholder="如 星云支付">
          </div>
        </div>`,
      footer: `
        <button class="btn" onclick="closeModal('adapter-form-modal')">取消</button>
        <button class="btn btn-primary" onclick="adapterPage.submit()">保存</button>`
    });
    openModal('adapter-form-modal');
  }

  async function submit() {
    const adapterType = document.getElementById('a-adapterType')?.value?.trim();
    const adapterName = document.getElementById('a-adapterName')?.value?.trim();
    if (!adapterType || !adapterName) {
      toast('字段不能为空', 'error');
      return;
    }
    const result = await http.post('/adapter', { adapterType, adapterName });
    if (result !== null) {
      toast('新增成功', 'success');
      closeModal('adapter-form-modal');
      load();
    }
  }

  async function scanPlugins() {
    const result = await http.post('/adapter/plugins/scan');
    if (result !== null) {
      toast(result.message || '插件扫描完成', 'success');
      load();
    }
  }

  function sourceTag(sourceType) {
    const value = sourceType || 'UNKNOWN';
    if (value === 'PLUGIN') return '<span class="tag tag-info">插件</span>';
    if (value === 'MANUAL') return '<span class="tag tag-default">手工</span>';
    if (value === 'RUNTIME') return '<span class="tag tag-warning">运行时</span>';
    return `<span class="tag tag-default">${value}</span>`;
  }

  return { load, openCreate, submit, scanPlugins };
})();
