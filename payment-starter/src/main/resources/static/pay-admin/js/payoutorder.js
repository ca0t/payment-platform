/* ============================================================
   payoutorder.js - 代付订单查询
   ============================================================ */

registerPage('payoutorder', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="filter-bar">
        <div class="filter-item"><label>代付单号</label><input id="po-payoutNo" placeholder="PAYOUT..."></div>
        <div class="filter-item"><label>业务订单号</label><input id="po-bizOrderNo" placeholder="BIZ..."></div>
        <div class="filter-item"><label>通道</label><select id="po-channelCode"><option value="">全部</option></select></div>
        <div class="filter-item"><label>状态</label>
          <select id="po-status">
            <option value="">全部</option>
            <option value="INIT">初始化</option>
            <option value="PROCESSING">处理中</option>
            <option value="SUCCESS">成功</option>
            <option value="FAILED">失败</option>
          </select>
        </div>
        <div class="filter-item"><label>三方流水</label><input id="po-channelTraceNo" placeholder=""></div>
        <div class="filter-item"><label>开始时间</label><input id="po-beginTime" type="datetime-local"></div>
        <div class="filter-item"><label>结束时间</label><input id="po-endTime" type="datetime-local"></div>
        <button class="btn btn-primary" onclick="poPage.search()">查询</button>
        <button class="btn" onclick="poPage.reset()">重置</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr>
            <th>代付单号</th><th>业务订单号</th><th>尝试序号</th><th>金额</th><th>通道</th><th>状态</th><th>三方流水</th><th>创建时间</th><th>操作</th>
          </tr></thead>
	          <tbody id="po-tbody"><tr><td colspan="10" class="loading">加载中…</td></tr></tbody>
        </table>
      </div>
      <div id="po-pagination" class="pagination"></div>
    </div>`;

  poPage.init();
  poPage.search(1);
});

const poPage = (() => {
  let _channels = [];
  let _channelsPromise = null;

  const STATUS_LABELS = {
    INIT: '初始化',
    PROCESSING: '处理中',
    SUCCESS: '成功',
    FAILED: '失败',
  };

  async function init() {
    await fetchChannels();
  }

  async function fetchChannels() {
    if (!_channelsPromise) {
      _channelsPromise = http.get('/channel').then(list => {
        if (!list) {
          _channelsPromise = null;
          return null;
        }
        _channels = list;
        const el = document.getElementById('po-channelCode');
        if (el) {
          el.innerHTML = ['<option value="">全部</option>', ...list.map(c => `<option value="${c.channelCode}">${c.channelName || c.channelCode}</option>`)].join('');
        }
        return list;
      });
    }
    return _channelsPromise;
  }

  function getChannelLabel(channelCode) {
    return _channels.find(item => item.channelCode === channelCode)?.channelName || channelCode || '-';
  }

  function renderStatus(status) {
    return `<span class="tag tag-${({
      SUCCESS: 'success',
      FAILED: 'danger',
      PROCESSING: 'info',
      INIT: 'default',
    }[status] || 'default')}">${STATUS_LABELS[status] || status || '-'}</span>`;
  }

  function getParams(page) {
    const g = id => document.getElementById(id)?.value?.trim();
    return {
      page: page || 1,
      pageSize: 20,
      payoutNo: g('po-payoutNo') || undefined,
      bizOrderNo: g('po-bizOrderNo') || undefined,
      channelCode: g('po-channelCode') || undefined,
      status: g('po-status') || undefined,
      channelTraceNo: g('po-channelTraceNo') || undefined,
      beginTime: g('po-beginTime') || undefined,
      endTime: g('po-endTime') || undefined,
    };
  }

  function search(page) {
    http.get('/payout/order', getParams(page)).then(result => {
      if (!result) return;
      renderTable(result.records || []);
      renderPagination('po-pagination', result, p => search(p));
    });
  }

  function reset() {
    ['po-payoutNo','po-bizOrderNo','po-channelCode','po-status','po-channelTraceNo','po-beginTime','po-endTime']
      .forEach(id => { const el = document.getElementById(id); if (el) el.value = ''; });
    search(1);
  }

  function renderTable(list) {
    const tbody = document.getElementById('po-tbody');
    if (!tbody) return;
    if (!list.length) {
      tbody.innerHTML = '<tr><td colspan="10" class="empty">暂无数据</td></tr>';
      return;
    }
    tbody.innerHTML = list.map(item => `
      <tr>
        <td><span class="fw-500">${item.payoutNo}</span></td>
        <td>${fmtEmpty(item.bizOrderNo)}</td>
        <td>${fmtEmpty(item.attemptNo)}</td>
        <td>${fmtAmount(item.amount)}</td>
        <td>${getChannelLabel(item.channelCode)}</td>
        <td>${renderStatus(item.status)}</td>
        <td>${fmtEmpty(item.channelTraceNo)}</td>
        <td>${fmtTime(item.createdAt)}</td>
        <td><button class="btn btn-sm" onclick="poPage.openDetail('${item.payoutNo}')">详情</button></td>
      </tr>`).join('');
  }

  function openDetail(payoutNo) {
    http.get(`/payout/order/${payoutNo}`).then(item => {
      if (!item) return;
      const opRows = (item.opLogs || []).map(log => `
        <tr>
          <td>${fmtTime(log.createdAt)}</td>
          <td>${fmtEmpty(log.bizNo)}</td>
          <td>${fmtEmpty(log.opType)}</td>
          <td>${fmtEmpty(log.reqSource)}</td>
          <td>${statusTag(log.resultStatus || 'PENDING')}</td>
          <td>${log.durationMs != null ? `${log.durationMs}ms` : '-'}</td>
          <td><button class="btn btn-sm" onclick="poPage.openOpLogDetail(${log.id})">日志详情</button></td>
        </tr>`).join('') || '<tr><td colspan="7" class="empty">暂无关联业务日志</td></tr>';
      createModal({
        id: 'po-detail-modal',
        title: `代付详情 - ${payoutNo}`,
        size: 'modal-xl',
        content: `
          <div class="detail-grid">
            <div class="detail-label">代付单号</div><div class="detail-value">${item.payoutNo}</div>
            <div class="detail-label">业务订单号</div><div class="detail-value">${fmtEmpty(item.bizOrderNo)}</div>
            <div class="detail-label">尝试序号</div><div class="detail-value">${fmtEmpty(item.attemptNo)}</div>
            <div class="detail-label">用户ID</div><div class="detail-value">${fmtEmpty(item.userId)}</div>
            <div class="detail-label">银行卡ID</div><div class="detail-value">${fmtEmpty(item.bankCardId)}</div>
            <div class="detail-label">银行卡号</div><div class="detail-value">${fmtEmpty(item.bankCardNoEnc)}</div>
            <div class="detail-label">金额</div><div class="detail-value">${fmtAmount(item.amount)}</div>
            <div class="detail-label">通道</div><div class="detail-value">${getChannelLabel(item.channelCode)}</div>
            <div class="detail-label">状态</div><div class="detail-value">${renderStatus(item.status)}</div>
            <div class="detail-label">三方流水</div><div class="detail-value">${fmtEmpty(item.channelTraceNo)}</div>
            <div class="detail-label">结算时间</div><div class="detail-value">${fmtTime(item.settledAt)}</div>
            <div class="detail-label">失败码</div><div class="detail-value">${fmtDetailText(item.failCode)}</div>
            <div class="detail-label">失败原因</div><div class="detail-value">${fmtDetailText(item.failMsg)}</div>
            <div class="detail-label">创建时间</div><div class="detail-value">${fmtTime(item.createdAt)}</div>
            <div class="detail-label">更新时间</div><div class="detail-value">${fmtTime(item.updatedAt)}</div>
          </div>
          <div class="detail-section">关联业务日志</div>
          <table><thead><tr><th>时间</th><th>业务单号</th><th>操作类型</th><th>来源</th><th>结果</th><th>耗时</th><th>操作</th></tr></thead>
          <tbody>${opRows}</tbody></table>`,
        footer: `<button class="btn" onclick="closeModal('po-detail-modal')">关闭</button>`
      });
      openModal('po-detail-modal');
    });
  }

  function openOpLogDetail(id) {
    if (typeof opPage?.openDetail === 'function') {
      opPage.openDetail(id);
    }
  }

  function fmtFail(code, msg) {
    if (!code && !msg) return '-';
    if (code && msg) return `${code} / ${msg}`;
    return code || msg || '-';
  }

  function renderFailCell(code, msg) {
    const text = fmtFail(code, msg);
    if (text === '-') return text;
    const escaped = escapeHtml(text);
    return `<span class="po-fail-text" title="${escaped}">${escaped}</span>`;
  }

  function fmtDetailText(value) {
    return value ? escapeHtml(value) : '<span class="text-muted">-</span>';
  }

  function escapeHtml(value) {
    return String(value ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  return { init, search, reset, openDetail, openOpLogDetail };
})();
