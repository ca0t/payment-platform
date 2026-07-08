/* ============================================================
   payrecord.js - 支付订单查询
   ============================================================ */

registerPage('payrecord', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="filter-bar">
        <div class="filter-item"><label>支付流水号</label><input id="pr-payNo" placeholder="PAY..."></div>
        <div class="filter-item"><label>业务单号</label><input id="pr-bizOrderNo" placeholder="BIZ..."></div>
        <div class="filter-item"><label>通道</label>
          <select id="pr-channelCode">
            <option value="">全部</option>
            <option>CHANNEL_A</option><option>CHANNEL_B</option><option>CHANNEL_C</option>
          </select>
        </div>
        <div class="filter-item"><label>支付来源</label>
          <select id="pr-paySource"><option value="">全部</option></select>
        </div>
        <div class="filter-item"><label>状态</label>
          <select id="pr-status"></select>
        </div>
        <div class="filter-item"><label>开始时间</label><input id="pr-beginTime" type="datetime-local"></div>
        <div class="filter-item"><label>结束时间</label><input id="pr-endTime" type="datetime-local"></div>
        <button class="btn btn-primary" onclick="prPage.search()">查询</button>
        <button class="btn" onclick="prPage.reset()">重置</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr>
            <th>流水号</th><th>业务单号</th><th>金额</th><th>通道</th>
            <th>支付模式</th><th>支付来源</th><th>操作人</th><th>扣款类型</th><th>状态</th><th>三方流水</th><th>创建时间</th><th>操作</th>
          </tr></thead>
          <tbody id="pr-tbody"><tr><td colspan="12" class="empty">请输入查询条件后点击查询</td></tr></tbody>
        </table>
      </div>
      <div id="pr-pagination" class="pagination"></div>
    </div>`;

  prPage.init();
  prPage.search(1);
});

const prPage = (() => {
  let _curPage = 1;
  let _currentOpLogs = [];
  let _channelsPromise = null;
  let _payModesPromise = null;
  let _paySourcesPromise = null;
  let _opTypesPromise = null;
  let _opSourcesPromise = null;
  let _channels = [];
  let _payModes = [];
  let _paySources = [];
  let _opTypes = [];
  let _opSources = [];

  const STATUS_LABELS = {
    INIT: '初始化',
    PROCESSING: '处理中',
    SUCCESS: '成功',
    FAILED: '失败',
    PENDING: '处理中',
    NEED_CONFIRM: '待确认',
    REDIRECT: '待跳转',
    DONE: '已完成',
  };

  const PAY_STATUS_FILTER_OPTIONS = ['INIT', 'PROCESSING', 'SUCCESS', 'FAILED'];

  const OP_RESULT_LABELS = {
    SUCCESS: '成功',
    FAILED: '失败',
    PENDING: '处理中',
    NEED_CONFIRM: '待确认',
    REDIRECT: '待跳转',
  };

  function renderLabeledTag(rawValue, label) {
    const type = rawValue || label || 'default';
    return `<span class="tag tag-${({
      PAID: 'success', SUCCESS: 'success', DONE: 'success',
      FAILED: 'danger',
      PROCESSING: 'info', PENDING: 'info', WAIT_CONFIRM: 'info', NEED_CONFIRM: 'info', REDIRECT: 'info',
      INIT: 'default',
    }[type] || 'default')}">${label || rawValue || '-'}</span>`;
  }

  async function fetchChannels() {
    if (!_channelsPromise) {
      _channelsPromise = http.get('/channel').then(list => {
        if (!list) {
          _channelsPromise = null;
          return null;
        }
        _channels = list;
        const channelEl = document.getElementById('pr-channelCode');
        if (channelEl) {
          channelEl.innerHTML = [
            '<option value="">全部</option>',
            ...list.map(item => `<option value="${item.channelCode}">${item.channelName || item.channelCode}</option>`)
          ].join('');
        }
        return list;
      });
    }
    return _channelsPromise;
  }

  async function fetchPayModes() {
    if (!_payModesPromise) {
      _payModesPromise = http.get('/channel/payMode').then(list => {
        if (!list) {
          _payModesPromise = null;
          return null;
        }
        _payModes = list;
        return list;
      });
    }
    return _payModesPromise;
  }

  async function fetchPaySources() {
    if (!_paySourcesPromise) {
      _paySourcesPromise = http.get('/channel/paySource').then(list => {
        if (!list) {
          _paySourcesPromise = null;
          return null;
        }
        _paySources = list;
        const sourceEl = document.getElementById('pr-paySource');
        if (sourceEl) {
          sourceEl.innerHTML = [
            '<option value="">全部</option>',
            ...list.map(item => `<option value="${item.value}">${item.label || item.value}</option>`)
          ].join('');
        }
        return list;
      });
    }
    return _paySourcesPromise;
  }

  async function fetchOpTypes() {
    if (!_opTypesPromise) {
      _opTypesPromise = http.get('/oplog/OpLogType').then(list => {
        if (!list) {
          _opTypesPromise = null;
          return null;
        }
        _opTypes = list;
        return list;
      });
    }
    return _opTypesPromise;
  }

  async function fetchOpSources() {
    if (!_opSourcesPromise) {
      _opSourcesPromise = http.get('/oplog/opLogSourceMode').then(list => {
        if (!list) {
          _opSourcesPromise = null;
          return null;
        }
        _opSources = list;
        return list;
      });
    }
    return _opSourcesPromise;
  }

  function getChannelLabel(channelCode) {
    return _channels.find(item => item.channelCode === channelCode)?.channelName || channelCode || '-';
  }

  function getPayModeLabel(payMode) {
    return _payModes.find(item => item.value === payMode)?.label || payMode || '-';
  }

  function getPaySourceLabel(paySource) {
    return _paySources.find(item => item.value === paySource)?.label || paySource || '-';
  }

  function getOpTypeLabel(opType) {
    return _opTypes.find(item => item.value === opType)?.label || opType || '-';
  }

  function getOpSourceLabel(reqSource) {
    return _opSources.find(item => item.value === reqSource)?.label || reqSource || '-';
  }

  function getStatusLabel(status) {
    return STATUS_LABELS[status] || status || '-';
  }

  function getOpResultLabel(status) {
    return OP_RESULT_LABELS[status] || status || '-';
  }

  function init() {
    const statusEl = document.getElementById('pr-status');
    if (statusEl) {
      statusEl.innerHTML = [
        '<option value="">全部</option>',
        ...PAY_STATUS_FILTER_OPTIONS.map(status => `<option value="${status}">${getStatusLabel(status)}</option>`)
      ].join('');
    }
    Promise.all([fetchChannels(), fetchPayModes(), fetchPaySources(), fetchOpTypes(), fetchOpSources()]);
  }

  function getParams(page) {
    const g = id => document.getElementById(id)?.value?.trim();
    return {
      page: page || _curPage,
      pageSize: 20,
      payNo:        g('pr-payNo')        || undefined,
      bizOrderNo:   g('pr-bizOrderNo')   || undefined,
      channelCode:  g('pr-channelCode')  || undefined,
      paySource:    g('pr-paySource')    || undefined,
      status:       g('pr-status')       || undefined,
      beginTime:    g('pr-beginTime')    || undefined,
      endTime:      g('pr-endTime')      || undefined,
    };
  }

  function search(page) {
    _curPage = page || 1;
    http.get('/pay/record', getParams(_curPage)).then(result => {
      if (!result) return;
      renderTable(result.records || []);
      renderPagination('pr-pagination', result, p => search(p));
    });
  }

  function reset() {
    ['pr-payNo','pr-bizOrderNo','pr-channelCode','pr-paySource','pr-status','pr-beginTime','pr-endTime']
      .forEach(id => { const el = document.getElementById(id); if (el) el.value = ''; });
    search(1);
  }

  function renderTable(list) {
    const tbody = document.getElementById('pr-tbody');
    if (!tbody) return;
    if (!list.length) { tbody.innerHTML = '<tr><td colspan="12" class="empty">暂无数据</td></tr>'; return; }
    tbody.innerHTML = list.map(r => `
      <tr>
        <td><span class="fw-500">${r.payNo}</span></td>
        <td>${r.bizOrderNo}</td>
        <td>${fmtAmount(r.thisAmount)}</td>
        <td>${getChannelLabel(r.channelCode)}</td>
        <td><small>${getPayModeLabel(r.payMode)}</small></td>
        <td>${getPaySourceLabel(r.paySource)}</td>
        <td>${fmtEmpty(r.operatorUserId)}</td>
        <td>${r.forceDeduct ? '<span class="tag tag-warning">强制扣款</span>' : '<span class="tag tag-info">普通扣款</span>'}</td>
        <td>${renderLabeledTag(r.status, getStatusLabel(r.status))}</td>
        <td><small>${fmtEmpty(r.channelTraceNo)}</small></td>
        <td>${fmtTime(r.createdAt)}</td>
        <td><button class="btn btn-sm" onclick="prPage.openDetail('${r.payNo}')">详情</button></td>
      </tr>`).join('');
  }

  function openDetail(payNo) {
    http.get(`/pay/record/${payNo}`).then(d => {
      if (!d) return;
      _currentOpLogs = d.opLogs || [];
      const refundRows = (d.refunds || []).map(r => `
        <tr>
          <td>${r.refundNo}</td><td>${fmtAmount(r.refundAmount)}</td>
          <td>${renderLabeledTag(r.status, getStatusLabel(r.status))}</td><td>${fmtEmpty(r.channelTraceNo)}</td>
          <td>${fmtTime(r.createdAt)}</td>
        </tr>`).join('') || '<tr><td colspan="5" class="empty">无退款记录</td></tr>';

      const cbRows = (d.callbackLogs || []).map(l => `
        <tr>
          <td>${fmtTime(l.receivedAt)}</td><td>${l.channelCode}</td>
          <td>${fmtEmpty(l.channelTraceNo)}</td><td>${statusTag(l.parseStatus)}</td>
          <td><button class="btn btn-sm" onclick="prPage.showRaw(${l.id})">查看报文</button></td>
        </tr>`).join('') || '<tr><td colspan="5" class="empty">无回调记录</td></tr>';

      const opRows = _currentOpLogs.map((log, index) => `
        <tr>
          <td>${fmtTime(log.createdAt)}</td>
          <td>${fmtEmpty(log.bizNo)}</td>
          <td>${getChannelLabel(log.channelCode)}</td>
          <td>${getOpTypeLabel(log.opType)}</td>
          <td>${getOpSourceLabel(log.reqSource)}</td>
          <td>${renderLabeledTag(log.resultStatus || 'PENDING', getOpResultLabel(log.resultStatus || 'PENDING'))}</td>
          <td>${log.durationMs != null ? `${log.durationMs}ms` : '-'}</td>
          <td><button class="btn btn-sm" onclick="prPage.showOpLog(${index})">查看详情</button></td>
        </tr>`).join('') || '<tr><td colspan="8" class="empty">无业务日志记录</td></tr>';

      createModal({
        id: 'pr-detail-modal', title: `支付详情 - ${payNo}`, size: 'modal-xl',
        content: `
          <div class="detail-section">基本信息</div>
          <div class="detail-grid">
            <div class="detail-label">流水号</div><div class="detail-value">${d.payNo}</div>
            <div class="detail-label">业务单号</div><div class="detail-value">${d.bizOrderNo}</div>
            <div class="detail-label">账单号</div><div class="detail-value">${d.bizBillNo}</div>
            <div class="detail-label">本次金额</div><div class="detail-value">${fmtAmount(d.thisAmount)}</div>
            <div class="detail-label">通道</div><div class="detail-value">${getChannelLabel(d.channelCode)}</div>
            <div class="detail-label">支付模式</div><div class="detail-value">${getPayModeLabel(d.payMode)}</div>
            <div class="detail-label">支付来源</div><div class="detail-value">${getPaySourceLabel(d.paySource)}</div>
            <div class="detail-label">操作人</div><div class="detail-value">${fmtEmpty(d.operatorUserId)}</div>
            <div class="detail-label">备注</div><div class="detail-value">${fmtEmpty(d.remark)}</div>
            <div class="detail-label">扣款类型</div><div class="detail-value">${d.forceDeduct ? '<span class="tag tag-warning">强制扣款</span>' : '<span class="tag tag-info">普通扣款</span>'}</div>
            <div class="detail-label">状态</div><div class="detail-value">${renderLabeledTag(d.status, getStatusLabel(d.status))}</div>
            <div class="detail-label">三方流水</div><div class="detail-value">${fmtEmpty(d.channelTraceNo)}</div>
            <div class="detail-label">支付时间</div><div class="detail-value">${fmtTime(d.paidAt)}</div>
            <div class="detail-label">失败原因</div><div class="detail-value">${d.failCode ? d.failCode + ' - ' + d.failMsg : '-'}</div>
            <div class="detail-label">创建时间</div><div class="detail-value">${fmtTime(d.createdAt)}</div>
          </div>
          ${d.totalAmount != null ? `
          <div class="detail-section">账单会话</div>
          <div class="detail-grid">
            <div class="detail-label">账单总额</div><div class="detail-value">${fmtAmount(d.totalAmount)}</div>
            <div class="detail-label">已付金额</div><div class="detail-value">${fmtAmount(d.paidAmount)}</div>
            <div class="detail-label">会话状态</div><div class="detail-value">${renderLabeledTag(d.sessionStatus, getStatusLabel(d.sessionStatus))}</div>
          </div>` : ''}
          <div class="detail-section">退款记录</div>
          <table><thead><tr><th>退款单号</th><th>金额</th><th>状态</th><th>三方流水</th><th>时间</th></tr></thead>
          <tbody>${refundRows}</tbody></table>
          <div class="detail-section">业务日志</div>
          <table><thead><tr><th>时间</th><th>业务单号</th><th>通道</th><th>操作类型</th><th>来源</th><th>结果</th><th>耗时</th><th>操作</th></tr></thead>
          <tbody>${opRows}</tbody></table>`,
        footer: `<button class="btn" onclick="closeModal('pr-detail-modal')">关闭</button>`
      });
      openModal('pr-detail-modal');
    });
  }

  function showRaw(logId) {
    http.get(`/callback/log/${logId}`).then(d => {
      if (!d) return;
      createModal({
        id: 'raw-modal', title: '原始回调报文',
        size: 'modal-lg',
        content: `<div class="code-block">${escHtml(d.rawBody || '(空)')}</div>`,
        footer: `<button class="btn" onclick="closeModal('raw-modal')">关闭</button>`
      });
      openModal('raw-modal');
    });
  }

  function showOpLog(index) {
    const log = _currentOpLogs[index];
    if (!log) return;
    createModal({
      id: 'oplog-modal',
      title: `业务日志 #${log.id}`,
      size: 'modal-xl',
      content: `
        <div class="detail-grid" style="margin-bottom:16px">
          <div class="detail-label">业务单号</div><div class="detail-value">${fmtEmpty(log.bizNo)}</div>
          <div class="detail-label">通道</div><div class="detail-value">${getChannelLabel(log.channelCode)}</div>
          <div class="detail-label">操作类型</div><div class="detail-value">${getOpTypeLabel(log.opType)}</div>
          <div class="detail-label">来源</div><div class="detail-value">${getOpSourceLabel(log.reqSource)}</div>
          <div class="detail-label">结果</div><div class="detail-value">${getOpResultLabel(log.resultStatus)}</div>
          <div class="detail-label">失败码</div><div class="detail-value">${fmtEmpty(log.failCode)}</div>
          <div class="detail-label">失败信息</div><div class="detail-value">${fmtEmpty(log.failMsg)}</div>
          <div class="detail-label">耗时</div><div class="detail-value">${log.durationMs != null ? `${log.durationMs}ms` : '-'}</div>
          <div class="detail-label">链路ID</div><div class="detail-value">${fmtEmpty(log.traceId)}</div>
          <div class="detail-label">创建时间</div><div class="detail-value">${fmtTime(log.createdAt)}</div>
        </div>
        <div class="detail-section">业务入参</div>
        <div class="code-block">${escHtml(formatJson(log.bizRequest))}</div>
        <div class="detail-section">通道请求</div>
        <div class="code-block">${escHtml(formatJson(log.channelRequest))}</div>
        <div class="detail-section">通道响应</div>
        <div class="code-block">${escHtml(formatJson(log.channelResponse))}</div>`,
      footer: `<button class="btn" onclick="closeModal('oplog-modal')">关闭</button>`
    });
    openModal('oplog-modal');
  }

  function formatJson(content) {
    if (!content) return '(空)';
    try {
      return JSON.stringify(JSON.parse(content), null, 2);
    } catch (e) {
      return String(content);
    }
  }

  function escHtml(s) {
    return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
  }

  return { init, search, reset, openDetail, showRaw, showOpLog };
})();
