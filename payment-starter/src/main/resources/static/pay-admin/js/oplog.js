/* ============================================================
   oplog.js - 业务日志查询
   ============================================================ */

registerPage('oplog', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="filter-bar">
        <div class="filter-item"><label>业务单号</label><input id="op-bizNo" placeholder="payNo / bindOrderNo"></div>
        <div class="filter-item"><label>通道</label><input id="op-channel" placeholder="CHANNEL_A"></div>
        <div class="filter-item"><label>操作类型</label>
          <select id="op-type"><option value="">加载中…</option></select>
        </div>
        <div class="filter-item"><label>来源</label>
          <select id="op-source"><option value="">加载中…</option></select>
        </div>
        <div class="filter-item"><label>链路ID</label><input id="op-traceId" placeholder="traceId"></div>
        <div class="filter-item"><label>开始时间</label><input id="op-beginTime" type="datetime-local"></div>
        <div class="filter-item"><label>结束时间</label><input id="op-endTime" type="datetime-local"></div>
        <button class="btn btn-primary" onclick="opPage.search()">查询</button>
        <button class="btn" onclick="opPage.reset()">重置</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr>
            <th>ID</th><th>业务单号</th><th>通道</th><th>操作类型</th><th>来源</th><th>结果</th><th>耗时</th><th>创建时间</th><th>操作</th>
          </tr></thead>
          <tbody id="op-tbody"><tr><td colspan="9" class="empty">请输入查询条件后点击查询</td></tr></tbody>
        </table>
      </div>
      <div id="op-pagination" class="pagination"></div>
    </div>`;

  opPage.init();
});

const opPage = (() => {
  let _curPage = 1;
  let _optionsPromise = null;
  let _channelsPromise = null;
  let _typeOptions = [];
  let _sourceOptions = [];
  let _channels = [];

  const RESULT_STATUS_LABELS = {
    SUCCESS: '成功',
    FAILED: '失败',
    PENDING: '处理中',
    NEED_CONFIRM: '待确认',
    REDIRECT: '待跳转',
  };

  function buildOptions(values) {
    return [
      '<option value="">全部</option>',
      ...values.map(item => `<option value="${item.value}">${item.label}</option>`)
    ].join('');
  }

  function applyOptionElements() {
    const typeEl = document.getElementById('op-type');
    const sourceEl = document.getElementById('op-source');
    if (typeEl && _typeOptions.length) typeEl.innerHTML = buildOptions(_typeOptions);
    if (sourceEl && _sourceOptions.length) sourceEl.innerHTML = buildOptions(_sourceOptions);
  }

  function getOptionLabel(options, value) {
    return options.find(item => item.value === value)?.label || value || '-';
  }

  function getChannelLabel(channelCode) {
    return _channels.find(item => item.channelCode === channelCode)?.channelName || channelCode || '-';
  }

  function getResultStatusLabel(status) {
    return RESULT_STATUS_LABELS[status] || status || '-';
  }

  function renderLabeledTag(rawValue, label) {
    return `<span class="tag tag-${({
      SUCCESS: 'success',
      FAILED: 'danger',
      PENDING: 'info',
      NEED_CONFIRM: 'info',
      REDIRECT: 'info',
    }[rawValue] || 'default')}">${label || rawValue || '-'}</span>`;
  }

  async function init() {
    const ok = await Promise.all([loadOptions(), loadChannels()]).then(([optionsOk]) => optionsOk);
    if (!ok) return;
    applyOptionElements();
    search(1);
  }

  async function ensureMeta() {
    await Promise.all([loadOptions(), loadChannels()]);
    applyOptionElements();
  }

  async function loadOptions() {
    if (_typeOptions.length && _sourceOptions.length) {
      applyOptionElements();
      return true;
    }

    if (!_optionsPromise) {
      _optionsPromise = Promise.all([
        http.get('/oplog/OpLogType'),
        http.get('/oplog/opLogSourceMode'),
      ]).then(([types, sources]) => {
        if (!types || !sources) return false;
        _typeOptions = types;
        _sourceOptions = sources;
        applyOptionElements();
        return true;
      }).catch(() => {
        _optionsPromise = null;
        return false;
      });
    }
    return _optionsPromise;
  }

  async function loadChannels() {
    if (!_channelsPromise) {
      _channelsPromise = http.get('/channel').then(list => {
        if (!list) {
          _channelsPromise = null;
          return null;
        }
        _channels = list;
        return list;
      });
    }
    return _channelsPromise;
  }

  function getParams(page) {
    const g = id => document.getElementById(id)?.value?.trim();
    return {
      page: page || 1,
      pageSize: 20,
      bizNo: g('op-bizNo') || undefined,
      channelCode: g('op-channel') || undefined,
      opType: g('op-type') || undefined,
      reqSource: g('op-source') || undefined,
      traceId: g('op-traceId') || undefined,
      beginTime: g('op-beginTime') || undefined,
      endTime: g('op-endTime') || undefined,
    };
  }

  function search(page) {
    _curPage = page || 1;
    http.get('/oplog', getParams(_curPage)).then(result => {
      if (!result) return;
      renderTable(result.records || []);
      renderPagination('op-pagination', result, p => search(p));
    });
  }

  function reset() {
    ['op-bizNo','op-channel','op-type','op-source','op-traceId','op-beginTime','op-endTime']
      .forEach(id => { const el = document.getElementById(id); if (el) el.value = ''; });
    search(1);
  }

  function renderTable(list) {
    const tbody = document.getElementById('op-tbody');
    if (!tbody) return;
    if (!list.length) {
      tbody.innerHTML = '<tr><td colspan="9" class="empty">暂无数据</td></tr>';
      return;
    }
    tbody.innerHTML = list.map(log => `
      <tr>
        <td>${log.id}</td>
        <td>${fmtEmpty(log.bizNo)}</td>
        <td>${getChannelLabel(log.channelCode)}</td>
        <td>${statusTag(getOptionLabel(_typeOptions, log.opType))}</td>
        <td>${statusTag(getOptionLabel(_sourceOptions, log.reqSource))}</td>
        <td>${renderLabeledTag(log.resultStatus || 'PENDING', getResultStatusLabel(log.resultStatus || 'PENDING'))}</td>
        <td>${log.durationMs != null ? `${log.durationMs}ms` : '-'}</td>
        <td>${fmtTime(log.createdAt)}</td>
        <td><button class="btn btn-sm" onclick="opPage.openDetail(${log.id})">详情</button></td>
      </tr>`).join('');
  }

  function openDetail(id) {
    ensureMeta().then(() => http.get(`/oplog/${id}`)).then(log => {
      if (!log) return;
      createModal({
        id: 'oplog-detail-modal',
        title: `业务日志 #${id}`,
        size: 'modal-xl',
        content: `
          <div class="detail-grid" style="margin-bottom:16px">
            <div class="detail-label">业务单号</div><div class="detail-value">${fmtEmpty(log.bizNo)}</div>
            <div class="detail-label">通道</div><div class="detail-value">${getChannelLabel(log.channelCode)}</div>
            <div class="detail-label">操作类型</div><div class="detail-value">${getOptionLabel(_typeOptions, log.opType)}</div>
            <div class="detail-label">来源</div><div class="detail-value">${getOptionLabel(_sourceOptions, log.reqSource)}</div>
            <div class="detail-label">结果</div><div class="detail-value">${getResultStatusLabel(log.resultStatus)}</div>
            <div class="detail-label">失败码</div><div class="detail-value">${fmtEmpty(log.failCode)}</div>
            <div class="detail-label">失败信息</div><div class="detail-value">${fmtEmpty(log.failMsg)}</div>
            <div class="detail-label">耗时</div><div class="detail-value">${log.durationMs != null ? `${log.durationMs}ms` : '-'}</div>
            <div class="detail-label">链路ID</div><div class="detail-value">${fmtEmpty(log.traceId)}</div>
            <div class="detail-label">操作人</div><div class="detail-value">${fmtEmpty(log.operator)}</div>
            <div class="detail-label">服务节点</div><div class="detail-value">${fmtEmpty(log.serverIp)}</div>
            <div class="detail-label">创建时间</div><div class="detail-value">${fmtTime(log.createdAt)}</div>
          </div>
          <div class="detail-section">业务入参</div>
          <div class="code-block">${escHtml(formatJson(log.bizRequest))}</div>
          <div class="detail-section">通道请求</div>
          <div class="code-block">${escHtml(formatJson(log.channelRequest))}</div>
          <div class="detail-section">通道响应</div>
          <div class="code-block">${escHtml(formatJson(log.channelResponse))}</div>`,
        footer: `<button class="btn" onclick="closeModal('oplog-detail-modal')">关闭</button>`
      });
      openModal('oplog-detail-modal');
    });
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
    return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
  }

  return { init, search, reset, openDetail, ensureMeta };
})();
