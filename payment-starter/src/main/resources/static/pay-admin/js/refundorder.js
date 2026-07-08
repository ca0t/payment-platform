/* ============================================================
   refundorder.js - 退款订单查询
   ============================================================ */

registerPage('refundorder', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="filter-bar">
        <div class="filter-item"><label>退款单号</label><input id="ro-refundNo" placeholder="REFUND..."></div>
        <div class="filter-item"><label>支付流水号</label><input id="ro-payNo" placeholder="PAY..."></div>
        <div class="filter-item"><label>通道</label><select id="ro-channelCode"><option value="">全部</option></select></div>
        <div class="filter-item"><label>状态</label>
          <select id="ro-status">
            <option value="">全部</option>
            <option value="INIT">初始化</option>
            <option value="PROCESSING">处理中</option>
            <option value="SUCCESS">成功</option>
            <option value="FAILED">失败</option>
          </select>
        </div>
        <div class="filter-item"><label>三方流水</label><input id="ro-channelTraceNo" placeholder=""></div>
        <div class="filter-item"><label>开始时间</label><input id="ro-beginTime" type="datetime-local"></div>
        <div class="filter-item"><label>结束时间</label><input id="ro-endTime" type="datetime-local"></div>
        <button class="btn btn-primary" onclick="roPage.search()">查询</button>
        <button class="btn" onclick="roPage.reset()">重置</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr>
            <th>退款单号</th><th>支付流水号</th><th>退款金额</th><th>通道</th><th>状态</th><th>三方流水</th><th>创建时间</th><th>操作</th>
          </tr></thead>
          <tbody id="ro-tbody"><tr><td colspan="8" class="loading">加载中…</td></tr></tbody>
        </table>
      </div>
      <div id="ro-pagination" class="pagination"></div>
    </div>`;

  roPage.init();
  roPage.search(1);
});

const roPage = (() => {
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
        const el = document.getElementById('ro-channelCode');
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
      refundNo: g('ro-refundNo') || undefined,
      payNo: g('ro-payNo') || undefined,
      channelCode: g('ro-channelCode') || undefined,
      status: g('ro-status') || undefined,
      channelTraceNo: g('ro-channelTraceNo') || undefined,
      beginTime: g('ro-beginTime') || undefined,
      endTime: g('ro-endTime') || undefined,
    };
  }

  function search(page) {
    http.get('/refund/order', getParams(page)).then(result => {
      if (!result) return;
      renderTable(result.records || []);
      renderPagination('ro-pagination', result, p => search(p));
    });
  }

  function reset() {
    ['ro-refundNo','ro-payNo','ro-channelCode','ro-status','ro-channelTraceNo','ro-beginTime','ro-endTime']
      .forEach(id => { const el = document.getElementById(id); if (el) el.value = ''; });
    search(1);
  }

  function renderTable(list) {
    const tbody = document.getElementById('ro-tbody');
    if (!tbody) return;
    if (!list.length) {
      tbody.innerHTML = '<tr><td colspan="8" class="empty">暂无数据</td></tr>';
      return;
    }
    tbody.innerHTML = list.map(item => `
      <tr>
        <td><span class="fw-500">${item.refundNo}</span></td>
        <td>${fmtEmpty(item.payNo)}</td>
        <td>${fmtAmount(item.refundAmount)}</td>
        <td>${getChannelLabel(item.channelCode)}</td>
        <td>${renderStatus(item.status)}</td>
        <td>${fmtEmpty(item.channelTraceNo)}</td>
        <td>${fmtTime(item.createdAt)}</td>
        <td><button class="btn btn-sm" onclick="roPage.openDetail('${item.refundNo}')">详情</button></td>
      </tr>`).join('');
  }

  function openDetail(refundNo) {
    http.get(`/refund/order/${refundNo}`).then(item => {
      if (!item) return;
      const opRows = (item.opLogs || []).map(log => `
        <tr>
          <td>${fmtTime(log.createdAt)}</td>
          <td>${fmtEmpty(log.bizNo)}</td>
          <td>${fmtEmpty(log.opType)}</td>
          <td>${fmtEmpty(log.reqSource)}</td>
          <td>${statusTag(log.resultStatus || 'PENDING')}</td>
          <td>${log.durationMs != null ? `${log.durationMs}ms` : '-'}</td>
          <td><button class="btn btn-sm" onclick="roPage.openOpLogDetail(${log.id})">日志详情</button></td>
        </tr>`).join('') || '<tr><td colspan="7" class="empty">暂无关联业务日志</td></tr>';
      createModal({
        id: 'ro-detail-modal',
        title: `退款详情 - ${refundNo}`,
        size: 'modal-xl',
        content: `
          <div class="detail-grid">
            <div class="detail-label">退款单号</div><div class="detail-value">${item.refundNo}</div>
            <div class="detail-label">支付流水号</div><div class="detail-value">${fmtEmpty(item.payNo)}</div>
            <div class="detail-label">退款金额</div><div class="detail-value">${fmtAmount(item.refundAmount)}</div>
            <div class="detail-label">通道</div><div class="detail-value">${getChannelLabel(item.channelCode)}</div>
            <div class="detail-label">状态</div><div class="detail-value">${renderStatus(item.status)}</div>
            <div class="detail-label">三方流水</div><div class="detail-value">${fmtEmpty(item.channelTraceNo)}</div>
            <div class="detail-label">退款原因</div><div class="detail-value">${fmtEmpty(item.refundReason)}</div>
            <div class="detail-label">创建时间</div><div class="detail-value">${fmtTime(item.createdAt)}</div>
            <div class="detail-label">更新时间</div><div class="detail-value">${fmtTime(item.updatedAt)}</div>
          </div>
          <div class="detail-section">关联业务日志</div>
          <table><thead><tr><th>时间</th><th>业务单号</th><th>操作类型</th><th>来源</th><th>结果</th><th>耗时</th><th>操作</th></tr></thead>
          <tbody>${opRows}</tbody></table>`,
        footer: `<button class="btn" onclick="closeModal('ro-detail-modal')">关闭</button>`
      });
      openModal('ro-detail-modal');
    });
  }

  function openOpLogDetail(id) {
    if (typeof opPage?.openDetail === 'function') {
      opPage.openDetail(id);
    }
  }

  return { init, search, reset, openDetail, openOpLogDetail };
})();
