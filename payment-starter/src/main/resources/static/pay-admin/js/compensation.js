/* ============================================================
   compensation.js - 补偿任务管理
   ============================================================ */

registerPage('compensation', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="filter-bar">
        <div class="filter-item"><label>状态</label>
          <select id="comp-status">
            <option value="">全部</option>
            <option>PENDING</option><option>DONE</option><option>EXHAUSTED</option>
          </select>
        </div>
        <div class="filter-item"><label>操作类型</label>
          <select id="comp-opType">
            <option value="">全部</option>
            <option>PAY</option><option>BIND</option><option>PAYOUT</option><option>REFUND</option>
          </select>
        </div>
        <div class="filter-item"><label>通道</label><input id="comp-channel" placeholder="CHANNEL_A"></div>
        <div class="filter-item"><label>业务单号</label><input id="comp-bizNo" placeholder="PAY..."></div>
        <button class="btn btn-primary" onclick="compPage.search()">查询</button>
        <button class="btn" onclick="compPage.reset()">重置</button>
        <button class="btn btn-warning" style="margin-left:auto"
          onclick="compPage.retryAllExhausted()">批量重试 EXHAUSTED</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr>
            <th>任务ID</th><th>业务单号</th><th>操作类型</th><th>通道</th>
            <th>重试次数</th><th>下次执行</th><th>状态</th><th>操作</th>
          </tr></thead>
          <tbody id="comp-tbody"><tr><td colspan="8" class="empty">请选择条件后查询</td></tr></tbody>
        </table>
      </div>
      <div id="comp-pagination" class="pagination"></div>
    </div>`;
  compPage.search();
});

const compPage = (() => {
  let _curPage = 1;

  function getParams(page) {
    const g = id => document.getElementById(id)?.value?.trim();
    return {
      page: page || 1, pageSize: 20,
      status:      g('comp-status')  || undefined,
      opType:      g('comp-opType')  || undefined,
      channelCode: g('comp-channel') || undefined,
      bizNo:       g('comp-bizNo')   || undefined,
    };
  }

  function search(page) {
    _curPage = page || 1;
    http.get('/compensation', getParams(_curPage)).then(result => {
      if (!result) return;
      renderTable(result.records || []);
      renderPagination('comp-pagination', result, p => search(p));
    });
  }

  function reset() {
    ['comp-status','comp-opType','comp-channel','comp-bizNo']
      .forEach(id => { const el = document.getElementById(id); if (el) el.value = ''; });
    search(1);
  }

  function renderTable(list) {
    const tbody = document.getElementById('comp-tbody');
    if (!tbody) return;
    if (!list.length) { tbody.innerHTML = '<tr><td colspan="8" class="empty">暂无数据</td></tr>'; return; }
    tbody.innerHTML = list.map(t => `
      <tr>
        <td><small>${t.taskId}</small></td>
        <td>${t.bizNo}</td>
        <td><span class="tag tag-info">${t.opType}</span></td>
        <td>${t.channelCode}</td>
        <td>${t.retryCount} / ${t.maxRetry}</td>
        <td>${fmtTime(t.nextQueryTime)}</td>
        <td>${statusTag(t.status)}</td>
        <td>
          ${t.status !== 'DONE'
            ? `<button class="btn btn-sm btn-warning" onclick="compPage.retry('${t.taskId}')">手动触发</button>`
            : '<span class="text-muted">-</span>'}
        </td>
      </tr>`).join('');
  }

  async function retry(taskId) {
    toast('执行中…', 'info');
    const r = await http.post(`/compensation/${taskId}/retry`);
    if (r !== null) {
      toast('结果: ' + r, r.includes('SUCCESS') || r.includes('完成') ? 'success' : 'info');
      search(_curPage);
    }
  }

  async function retryAllExhausted() {
    if (!confirm('确认将所有 EXHAUSTED 任务重置为 PENDING？')) return;
    const r = await http.post('/compensation/retry-exhausted');
    if (r !== null) {
      toast(`已重置 ${r.resetCount} 个任务`, 'success');
      search(_curPage);
    }
  }

  return { search, reset, retry, retryAllExhausted };
})();
