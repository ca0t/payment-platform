/* ============================================================
   bindrecord.js - 绑卡记录查询
   ============================================================ */

registerPage('bindrecord', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="filter-bar">
        <div class="filter-item"><label>绑卡单号</label><input id="br-bindOrderNo" placeholder="BIND..."></div>
        <div class="filter-item"><label>用户ID</label><input id="br-userId" placeholder="10001"></div>
        <div class="filter-item"><label>通道</label><select id="br-channelCode"><option value="">全部</option></select></div>
        <div class="filter-item"><label>绑卡模式</label><select id="br-bindMode"><option value="">全部</option></select></div>
        <div class="filter-item"><label>状态</label>
          <select id="br-status">
            <option value="">全部</option>
            <option value="INIT">初始化</option>
            <option value="PROCESSING">处理中</option>
            <option value="WAIT_CONFIRM">待确认</option>
            <option value="SUCCESS">成功</option>
            <option value="FAILED">失败</option>
          </select>
        </div>
        <div class="filter-item"><label>三方流水</label><input id="br-channelTraceNo" placeholder=""></div>
        <div class="filter-item"><label>开始时间</label><input id="br-beginTime" type="datetime-local"></div>
        <div class="filter-item"><label>结束时间</label><input id="br-endTime" type="datetime-local"></div>
        <button class="btn btn-primary" onclick="brPage.search()">查询</button>
        <button class="btn" onclick="brPage.reset()">重置</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr>
            <th>绑卡单号</th><th>流程组ID</th><th>路由顺位</th><th>用户ID</th><th>通道</th><th>绑卡模式</th><th>状态</th><th>三方流水</th><th>创建时间</th><th>操作</th>
          </tr></thead>
          <tbody id="br-tbody"><tr><td colspan="10" class="loading">加载中…</td></tr></tbody>
        </table>
      </div>
      <div id="br-pagination" class="pagination"></div>
    </div>`;

  brPage.init();
  brPage.search(1);
});

const brPage = (() => {
  let _channels = [];
  let _bindModes = [];
  let _channelsPromise = null;
  let _bindModesPromise = null;

  const STATUS_LABELS = {
    INIT: '初始化',
    PROCESSING: '处理中',
    WAIT_CONFIRM: '待确认',
    SUCCESS: '成功',
    FAILED: '失败',
  };

  async function init() {
    await Promise.all([fetchChannels(), fetchBindModes()]);
  }

  async function fetchChannels() {
    if (!_channelsPromise) {
      _channelsPromise = http.get('/channel').then(list => {
        if (!list) {
          _channelsPromise = null;
          return null;
        }
        _channels = list;
        const el = document.getElementById('br-channelCode');
        if (el) {
          el.innerHTML = ['<option value="">全部</option>', ...list.map(c => `<option value="${c.channelCode}">${c.channelName || c.channelCode}</option>`)].join('');
        }
        return list;
      });
    }
    return _channelsPromise;
  }

  async function fetchBindModes() {
    if (!_bindModesPromise) {
      _bindModesPromise = http.get('/channel/bindMode').then(list => {
        if (!list) {
          _bindModesPromise = null;
          return null;
        }
        _bindModes = list;
        const el = document.getElementById('br-bindMode');
        if (el) {
          el.innerHTML = ['<option value="">全部</option>', ...list.map(item => `<option value="${item.value}">${item.label}</option>`)].join('');
        }
        return list;
      });
    }
    return _bindModesPromise;
  }

  function getChannelLabel(channelCode) {
    return _channels.find(item => item.channelCode === channelCode)?.channelName || channelCode || '-';
  }

  function getBindModeLabel(bindMode) {
    return _bindModes.find(item => item.value === bindMode)?.label || bindMode || '-';
  }

  function getStatusLabel(status) {
    return STATUS_LABELS[status] || status || '-';
  }

  function renderStatus(status) {
    return `<span class="tag tag-${({
      SUCCESS: 'success',
      FAILED: 'danger',
      PROCESSING: 'info',
      WAIT_CONFIRM: 'info',
      INIT: 'default',
    }[status] || 'default')}">${getStatusLabel(status)}</span>`;
  }

  function getParams(page) {
    const g = id => document.getElementById(id)?.value?.trim();
    return {
      page: page || 1,
      pageSize: 20,
      bindOrderNo: g('br-bindOrderNo') || undefined,
      userId: g('br-userId') || undefined,
      channelCode: g('br-channelCode') || undefined,
      bindMode: g('br-bindMode') || undefined,
      status: g('br-status') || undefined,
      channelTraceNo: g('br-channelTraceNo') || undefined,
      beginTime: g('br-beginTime') || undefined,
      endTime: g('br-endTime') || undefined,
    };
  }

  function search(page) {
    http.get('/bind/record', getParams(page)).then(result => {
      if (!result) return;
      renderTable(result.records || []);
      renderPagination('br-pagination', result, p => search(p));
    });
  }

  function reset() {
    ['br-bindOrderNo','br-userId','br-channelCode','br-bindMode','br-status','br-channelTraceNo','br-beginTime','br-endTime']
      .forEach(id => { const el = document.getElementById(id); if (el) el.value = ''; });
    search(1);
  }

  function renderTable(list) {
    const tbody = document.getElementById('br-tbody');
    if (!tbody) return;
    if (!list.length) {
      tbody.innerHTML = '<tr><td colspan="10" class="empty">暂无数据</td></tr>';
      return;
    }
    tbody.innerHTML = list.map(item => `
      <tr>
        <td><span class="fw-500">${item.bindOrderNo}</span></td>
        <td>${fmtEmpty(item.groupNo)}</td>
        <td>${fmtEmpty(item.routeIndex)}</td>
        <td>${fmtEmpty(item.userId)}</td>
        <td>${getChannelLabel(item.channelCode)}</td>
        <td>${getBindModeLabel(item.bindMode)}</td>
        <td>${renderStatus(item.status)}</td>
        <td>${fmtEmpty(item.channelTraceNo)}</td>
        <td>${fmtTime(item.createdAt)}</td>
        <td><button class="btn btn-sm" onclick="brPage.openDetail('${item.bindOrderNo}')">详情</button></td>
      </tr>`).join('');
  }

  function openDetail(bindOrderNo) {
    Promise.all([
      http.get(`/bind/record/${bindOrderNo}`),
      http.get('/oplog', { bizNo: bindOrderNo, page: 1, pageSize: 20 })
    ]).then(([item, logResult]) => {
      if (!item) return;
      const logs = logResult?.records || [];
      createModal({
        id: 'br-detail-modal',
        title: `绑卡详情 - ${bindOrderNo}`,
        size: 'modal-xl',
        content: `
          <div class="detail-grid">
            <div class="detail-label">绑卡单号</div><div class="detail-value">${item.bindOrderNo}</div>
            <div class="detail-label">流程组ID</div><div class="detail-value">${fmtEmpty(item.groupNo)}</div>
            <div class="detail-label">路由顺位</div><div class="detail-value">${fmtEmpty(item.routeIndex)}</div>
            <div class="detail-label">用户ID</div><div class="detail-value">${fmtEmpty(item.userId)}</div>
            <div class="detail-label">通道</div><div class="detail-value">${getChannelLabel(item.channelCode)}</div>
            <div class="detail-label">绑卡模式</div><div class="detail-value">${getBindModeLabel(item.bindMode)}</div>
            <div class="detail-label">状态</div><div class="detail-value">${renderStatus(item.status)}</div>
            <div class="detail-label">三方流水</div><div class="detail-value">${fmtEmpty(item.channelTraceNo)}</div>
            <div class="detail-label">银行卡</div><div class="detail-value">${fmtEmpty(item.bankCardNoMask)}</div>
            <div class="detail-label">卡类型</div><div class="detail-value">${fmtEmpty(item.cardType)}</div>
            <div class="detail-label">授权码</div><div class="detail-value">${fmtEmpty(item.authCode)}</div>
            <div class="detail-label">失败原因</div><div class="detail-value">${fmtEmpty(item.failReason)}</div>
            <div class="detail-label">创建时间</div><div class="detail-value">${fmtTime(item.createdAt)}</div>
            <div class="detail-label">更新时间</div><div class="detail-value">${fmtTime(item.updatedAt)}</div>
          </div>
          <div class="detail-section">关联业务日志</div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>日志ID</th><th>操作类型</th><th>结果</th><th>耗时</th><th>创建时间</th><th>操作</th></tr></thead>
              <tbody>
                ${logs.length ? logs.map(log => `
                  <tr>
                    <td>${log.id}</td>
                    <td>${fmtEmpty(log.opType)}</td>
                    <td>${fmtEmpty(log.resultStatus)}</td>
                    <td>${log.durationMs != null ? `${log.durationMs}ms` : '-'}</td>
                    <td>${fmtTime(log.createdAt)}</td>
                    <td><button class="btn btn-sm" onclick="opPage.openDetail(${log.id})">日志详情</button></td>
                  </tr>`).join('') : '<tr><td colspan="6" class="empty">暂无关联业务日志</td></tr>'}
              </tbody>
            </table>
          </div>`,
        footer: `<button class="btn" onclick="closeModal('br-detail-modal')">关闭</button>`
      });
      openModal('br-detail-modal');
    });
  }

  return { init, search, reset, openDetail };
})();
