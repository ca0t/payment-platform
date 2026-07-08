/* ============================================================
   bindgroup.js - 绑卡组流程查询
   ============================================================ */

registerPage('bindgroup', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="filter-bar">
        <div class="filter-item"><label>组号</label><input id="bb-groupNo" placeholder="GROUP..."></div>
        <div class="filter-item"><label>用户ID</label><input id="bb-userId" placeholder="10001"></div>
        <div class="filter-item"><label>绑卡模式</label><select id="bb-bindMode"><option value="">全部</option></select></div>
        <div class="filter-item"><label>状态</label>
          <select id="bb-status">
            <option value="">全部</option>
            <option value="INIT">初始化</option>
            <option value="PROCESSING">处理中</option>
            <option value="WAIT_CONFIRM">待确认</option>
            <option value="SUCCESS">成功</option>
            <option value="FAILED">失败</option>
          </select>
        </div>
        <div class="filter-item"><label>当前通道</label><select id="bb-currentChannelCode"><option value="">全部</option></select></div>
        <div class="filter-item"><label>开始时间</label><input id="bb-beginTime" type="datetime-local"></div>
        <div class="filter-item"><label>结束时间</label><input id="bb-endTime" type="datetime-local"></div>
        <button class="btn btn-primary" onclick="bbPage.search()">查询</button>
        <button class="btn" onclick="bbPage.reset()">重置</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr>
            <th>组号</th><th>用户ID</th><th>银行卡</th><th>进度</th><th>当前通道</th><th>状态</th><th>创建时间</th><th>操作</th>
          </tr></thead>
          <tbody id="bb-tbody"><tr><td colspan="8" class="loading">加载中…</td></tr></tbody>
        </table>
      </div>
      <div id="bb-pagination" class="pagination"></div>
    </div>`;

  bbPage.init();
  bbPage.search(1);
});

const bbPage = (() => {
  let _channels = [];
  let _bindModes = [];

  function escapeText(value) {
    return String(value ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  async function init() {
    const [channels, bindModes] = await Promise.all([
      http.get('/channel'),
      http.get('/channel/bindMode')
    ]);
    _channels = channels || [];
    _bindModes = bindModes || [];

    const channelEl = document.getElementById('bb-currentChannelCode');
    if (channelEl) {
      channelEl.innerHTML = ['<option value="">全部</option>', ..._channels.map(c => `<option value="${c.channelCode}">${c.channelName || c.channelCode}</option>`)].join('');
    }
    const bindModeEl = document.getElementById('bb-bindMode');
    if (bindModeEl) {
      bindModeEl.innerHTML = ['<option value="">全部</option>', ..._bindModes.map(item => `<option value="${item.value}">${item.label}</option>`)].join('');
    }
  }

  function getChannelLabel(code) {
    return _channels.find(item => item.channelCode === code)?.channelName || code || '-';
  }

  function getBindModeLabel(bindMode) {
    return _bindModes.find(item => item.value === bindMode)?.label || bindMode || '-';
  }

  function renderStatus(status) {
    return statusTag(status === 'WAIT_CONFIRM' ? 'WAIT_CONFIRM' : status);
  }

  function renderAction(action) {
    if (!action) {
      return '<span class="muted">-</span>';
    }
    const map = {
      POLL: 'info',
      INPUT_CODE: 'warning',
      REDIRECT: 'info',
      OAUTH: 'info',
      INITIATE_NEXT: 'success',
      SKIPPED: 'warning',
      INITIATE_RETRY: 'danger',
      DONE: 'success',
    };
    const color = map[action] || 'info';
    return `<span class="tag tag-${color}">${escapeText(action)}</span>`;
  }

  function renderStatusWithAction(status, action) {
    if (!action) {
      return renderStatus(status);
    }
    return `
      <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center">
        ${renderStatus(status)}
        ${renderAction(action)}
      </div>
    `;
  }

  function getBindRecordHint(order) {
    if (order.status === 'PROCESSING') {
      return '处理中，尚未生成正式卡记录';
    }
    if (order.status === 'SUCCESS') {
      return '已成功，但未查询到卡记录';
    }
    return '当前子单未生成正式卡记录';
  }

  function buildBindRecordRows(cards, orders, orderMap) {
    if (cards.length) {
      return cards.map((card, index) => `
        <tr>
          <td>${index + 1}</td>
          <td>${card.id}</td>
          <td>${fmtEmpty(orderMap[card.bindOrderNo]?.routeIndex)}</td>
          <td>${getChannelLabel(card.channelCode)}</td>
          <td>${card.bindOrderNo}</td>
          <td>${fmtEmpty(card.cardType)}</td>
          <td>${fmtEmpty(card.bindGroupNo)}</td>
          <td>${fmtTime(card.boundAt)}</td>
          <td><button class="btn btn-sm" onclick="brPage.openDetail('${card.bindOrderNo}')">绑卡详情</button></td>
        </tr>`).join('');
    }
    if (!orders.length) {
      return '<tr><td colspan="9" class="empty">暂无绑卡记录</td></tr>';
    }
    return orders.map((order, index) => `
      <tr>
        <td>${index + 1}</td>
        <td>-</td>
        <td>${fmtEmpty(order.routeIndex)}</td>
        <td>${getChannelLabel(order.channelCode)}</td>
        <td>${fmtEmpty(order.bindOrderNo)}</td>
        <td>${fmtEmpty(order.cardType)}</td>
        <td>${fmtEmpty(order.groupNo)}</td>
        <td>${fmtTime(order.updatedAt || order.createdAt)}</td>
        <td>
          <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center">
            ${renderStatus(order.status)}
            ${renderAction(order.nextAction)}
          </div>
          <div class="muted" style="margin-top:4px">${getBindRecordHint(order)}</div>
        </td>
      </tr>`).join('');
  }

  function getParams(page) {
    const g = id => document.getElementById(id)?.value?.trim();
    return {
      page: page || 1,
      pageSize: 20,
      groupNo: g('bb-groupNo') || undefined,
      userId: g('bb-userId') || undefined,
      bindMode: g('bb-bindMode') || undefined,
      status: g('bb-status') || undefined,
      currentChannelCode: g('bb-currentChannelCode') || undefined,
      beginTime: g('bb-beginTime') || undefined,
      endTime: g('bb-endTime') || undefined,
    };
  }

  function search(page) {
    http.get('/bind/group-flow', getParams(page)).then(result => {
      if (!result) return;
      renderTable(result.records || []);
      renderPagination('bb-pagination', result, p => search(p));
    });
  }

  function reset() {
    ['bb-groupNo','bb-userId','bb-bindMode','bb-status','bb-currentChannelCode','bb-beginTime','bb-endTime']
      .forEach(id => { const el = document.getElementById(id); if (el) el.value = ''; });
    search(1);
  }

  function renderProgress(item) {
    const total = Number(item.totalChannels || 0);
    const success = Number(item.successChannels || 0);
    const tried = Number(item.triedChannels || 0);
    const pct = total > 0 ? Math.min(100, Math.round((tried / total) * 100)) : 0;
    return `
      <div style="min-width:150px">
        <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
        <div class="progress-text">已尝试 ${tried}/${total}，成功 ${success}</div>
      </div>`;
  }

  function renderTable(list) {
    const tbody = document.getElementById('bb-tbody');
    if (!tbody) return;
    if (!list.length) {
      tbody.innerHTML = '<tr><td colspan="8" class="empty">暂无数据</td></tr>';
      return;
    }
    tbody.innerHTML = list.map(item => `
      <tr>
        <td><span class="fw-500">${item.groupNo}</span></td>
        <td>${fmtEmpty(item.userId)}</td>
        <td>${fmtEmpty(item.bankCardNoMask)}</td>
        <td>${renderProgress(item)}</td>
        <td>${fmtEmpty(getChannelLabel(item.currentChannelCode))}</td>
        <td>${renderStatus(item.status)}</td>
        <td>${fmtTime(item.createdAt)}</td>
        <td><button class="btn btn-sm" onclick="bbPage.openDetail('${item.groupNo}')">详情</button></td>
      </tr>`).join('');
  }

  function openDetail(groupNo) {
    http.get(`/bind/group-flow/${groupNo}`).then(data => {
      if (!data) return;
      const batch = data.groupFlow || data.batch || {};
      const orders = data.bindOrders || [];
      const cards = [...(data.cards || [])].sort((a, b) => {
        const routeA = Number(Object.fromEntries(orders.map(order => [order.bindOrderNo, order]))[a.bindOrderNo]?.routeIndex || 999999);
        const routeB = Number(Object.fromEntries(orders.map(order => [order.bindOrderNo, order]))[b.bindOrderNo]?.routeIndex || 999999);
        return routeA - routeB || Number(a.id || 0) - Number(b.id || 0);
      });
      const group = data.group;
      const orderMap = Object.fromEntries(orders.map(order => [order.bindOrderNo, order]));
      const currentOrder = batch.currentBindOrderNo ? orderMap[batch.currentBindOrderNo] : null;
      const total = Number(batch.totalChannels || 0);
      const tried = Number(batch.triedChannels || 0);
      const success = Number(batch.successChannels || 0);
      const pct = total > 0 ? Math.min(100, Math.round((tried / total) * 100)) : 0;

      createModal({
        id: 'bb-detail-modal',
        title: `绑卡组流程详情 - ${groupNo}`,
        size: 'modal-xl',
        content: `
          <div class="metric-grid">
            <div class="metric-card"><div class="metric-label">组状态</div><div class="metric-value">${batch.status || '-'}</div></div>
            <div class="metric-card"><div class="metric-label">绑卡模式</div><div class="metric-value">${getBindModeLabel(batch.bindMode)}</div></div>
            <div class="metric-card"><div class="metric-label">当前通道</div><div class="metric-value">${getChannelLabel(batch.currentChannelCode)}</div></div>
            <div class="metric-card"><div class="metric-label">当前顺位</div><div class="metric-value">${currentOrder?.routeIndex || '-'}</div></div>
            <div class="metric-card"><div class="metric-label">组号</div><div class="metric-value">${batch.groupNo || '-'}</div></div>
          </div>
          <div class="card" style="margin-bottom:16px">
            <div class="card-body">
              <div class="detail-grid">
                <div class="detail-label">组号</div><div class="detail-value">${batch.groupNo || '-'}</div>
                <div class="detail-label">用户ID</div><div class="detail-value">${fmtEmpty(batch.userId)}</div>
                <div class="detail-label">银行卡</div><div class="detail-value">${fmtEmpty(batch.bankCardNoMask)}</div>
                <div class="detail-label">卡类型</div><div class="detail-value">${fmtEmpty(batch.cardType)}</div>
                <div class="detail-label">当前子单</div><div class="detail-value">${fmtEmpty(batch.currentBindOrderNo)}</div>
                <div class="detail-label">失败原因</div><div class="detail-value">${fmtEmpty(batch.failReason)}</div>
                <div class="detail-label">创建时间</div><div class="detail-value">${fmtTime(batch.createdAt)}</div>
                <div class="detail-label">更新时间</div><div class="detail-value">${fmtTime(batch.updatedAt)}</div>
              </div>
              <div style="margin-top:16px">
                <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
                <div class="progress-text">总通道 ${total}，已尝试 ${tried}，已成功 ${success}</div>
              </div>
            </div>
          </div>
          <div class="detail-section">路由执行明细</div>
          <div class="timeline-list">
            ${orders.length ? orders.map(order => `
              <div class="timeline-item">
                <div class="timeline-head">
                  <div class="timeline-title">第 ${order.routeIndex || '-'} 路 · ${getChannelLabel(order.channelCode)} · ${order.bindOrderNo}</div>
                  <div>${renderStatusWithAction(order.status, order.nextAction)}</div>
                </div>
                <div class="detail-grid">
                  <div class="detail-label">下一动作</div><div class="detail-value">${order.nextAction ? renderAction(order.nextAction) : '-'}</div>
                  <div class="detail-label">三方流水</div><div class="detail-value">${fmtEmpty(order.channelTraceNo)}</div>
                  <div class="detail-label">银行卡</div><div class="detail-value">${fmtEmpty(order.bankCardNoMask)}</div>
                  <div class="detail-label">失败原因</div><div class="detail-value">${fmtEmpty(order.failReason)}</div>
                  <div class="detail-label">创建时间</div><div class="detail-value">${fmtTime(order.createdAt)}</div>
                  <div class="detail-label">更新时间</div><div class="detail-value">${fmtTime(order.updatedAt)}</div>
                </div>
              </div>`).join('') : '<div class="empty">暂无子单数据</div>'}
          </div>
          <div class="detail-section">组内绑卡记录</div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>组内顺序ID</th><th>卡记录ID</th><th>路由顺位</th><th>通道</th><th>来源子单</th><th>卡类型</th><th>组号</th><th>绑卡时间</th><th>操作</th></tr></thead>
              <tbody>
                ${buildBindRecordRows(cards, orders, orderMap)}
              </tbody>
            </table>
          </div>
          ${group ? `<div class="detail-section">组概览</div>
            <div class="detail-grid">
              <div class="detail-label">组号</div><div class="detail-value">${group.groupNo}</div>
              <div class="detail-label">通道列表</div><div class="detail-value">${fmtEmpty(group.channelCodes)}</div>
              <div class="detail-label">记录数</div><div class="detail-value">${fmtEmpty(group.cardCount)}</div>
              <div class="detail-label">创建时间</div><div class="detail-value">${fmtTime(group.createdAt)}</div>
            </div>` : ''}
        `,
        footer: `<button class="btn" onclick="closeModal('bb-detail-modal')">关闭</button>`
      });
      openModal('bb-detail-modal');
    });
  }

  return { init, search, reset, openDetail };
})();
