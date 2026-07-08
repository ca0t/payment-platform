/* ============================================================
   route.js - 路由规则管理
   ============================================================ */

registerPage('route', function(container) {
  container.innerHTML = `
    <div class="card" style="margin-bottom:16px">
      <div class="card-header">
        <span class="card-title">全局代付通道</span>
      </div>
      <div class="card-body flex gap-8" style="align-items:center">
        <span>当前代付通道：</span>
        <span id="payout-channel" class="tag tag-info">加载中…</span>
        <button class="btn btn-sm" onclick="routePage.openPayoutEdit()">修改</button>
      </div>
    </div>
    <div class="card">
      <div class="card-header">
        <span class="card-title">账单路由规则</span>
        <div class="ml-auto flex gap-8">
          <button class="btn btn-primary" onclick="routePage.openCreate()">＋ 新增规则</button>
          <button class="btn" onclick="routePage.load()">↻ 刷新</button>
        </div>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>账单类型</th><th>账单类型描述</th><th>路由通道</th><th>操作人</th><th>更新时间</th><th>操作</th></tr></thead>
          <tbody id="route-tbody"><tr><td colspan="6" class="loading">加载中…</td></tr></tbody>
        </table>
      </div>
    </div>`;

  routePage.load();
  routePage.loadPayout();
});

const routePage = (() => {
  let _channelsPromise = null;
  let _channelsCache = [];
  let _modalSelectedChannels = [];
  let _modalDraggingCode = '';

  async function fetchChannels() {
    if (!_channelsPromise) {
      _channelsPromise = http.get('/channel').then(list => {
        if (!list) {
          _channelsPromise = null;
          return null;
        }
        _channelsCache = list || [];
        return list;
      });
    }
    return _channelsPromise;
  }

  function getChannelLabel(channel) {
    if (!channel) return '';
    return channel.channelName || channel.channelCode || '';
  }

  function getChannelMap(channels) {
    return new Map((channels || []).map(channel => [channel.channelCode, channel]));
  }

  function buildChannelOptions(channels, selectedChannelCode) {
    return [
      '<option value="">请选择通道</option>',
      ...channels.map(channel => `
        <option value="${channel.channelCode}" ${channel.channelCode === selectedChannelCode ? 'selected' : ''}>
          ${getChannelLabel(channel)}
        </option>`)
    ].join('');
  }

  function escapeHtml(value) {
    return String(value == null ? '' : value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function getChannelMapCache() {
    return getChannelMap(_channelsCache || []);
  }

  function renderSelectedChannels() {
    const tbody = document.getElementById('r-selectedChannels');
    if (!tbody) return;
    if (!_modalSelectedChannels.length) {
      tbody.innerHTML = '<tr><td colspan="4" class="empty">请先从下拉列表添加通道</td></tr>';
      syncRouteChannelOptions();
      return;
    }

    tbody.innerHTML = _modalSelectedChannels.map((item, index) => `
      <tr draggable="true" data-channel-code="${escapeHtml(item.channelCode)}">
        <td><b>${index + 1}</b></td>
        <td><span class="drag-handle" title="拖动调整顺序">⋮⋮</span></td>
        <td>${escapeHtml(getChannelLabel(item) || item.channelCode)}<div class="text-muted mt-4">${escapeHtml(item.channelCode)}</div></td>
        <td><button class="btn btn-sm btn-danger" onclick='routePage.removeChannel(${JSON.stringify(item.channelCode)})'>移除</button></td>
      </tr>
    `).join('');

    bindSelectedChannelDragEvents(tbody);
    syncRouteChannelOptions();
  }

  function syncRouteChannelOptions() {
    const selectEl = document.getElementById('r-channelSelect');
    if (!selectEl) return;
    const selectedCodes = new Set(_modalSelectedChannels.map(item => item.channelCode));
    const channels = Array.from(getChannelMapCache().values()).filter(channel => !selectedCodes.has(channel.channelCode));
    selectEl.innerHTML = [
      '<option value="">请选择通道</option>',
      ...channels.map(channel => `
        <option value="${channel.channelCode}">
          ${getChannelLabel(channel)}
        </option>`)
    ].join('');
  }

  function bindSelectedChannelDragEvents(tbody) {
    Array.from(tbody.querySelectorAll('tr[data-channel-code]')).forEach(row => {
      row.addEventListener('dragstart', event => {
        _modalDraggingCode = row.dataset.channelCode || '';
        row.classList.add('dragging');
        if (event.dataTransfer) {
          event.dataTransfer.effectAllowed = 'move';
          event.dataTransfer.setData('text/plain', _modalDraggingCode);
        }
      });

      row.addEventListener('dragend', () => {
        row.classList.remove('dragging');
        tbody.querySelectorAll('tr').forEach(item => item.classList.remove('drag-over'));
      });

      row.addEventListener('dragover', event => {
        event.preventDefault();
        if (_modalDraggingCode && _modalDraggingCode !== row.dataset.channelCode) {
          row.classList.add('drag-over');
        }
      });

      row.addEventListener('dragleave', () => {
        row.classList.remove('drag-over');
      });

      row.addEventListener('drop', event => {
        event.preventDefault();
        row.classList.remove('drag-over');
        const targetCode = row.dataset.channelCode || '';
        if (!_modalDraggingCode || !targetCode || _modalDraggingCode === targetCode) return;

        const draggingIndex = _modalSelectedChannels.findIndex(item => item.channelCode === _modalDraggingCode);
        const targetIndex = _modalSelectedChannels.findIndex(item => item.channelCode === targetCode);
        if (draggingIndex < 0 || targetIndex < 0) return;

        const nextList = _modalSelectedChannels.slice();
        const [moved] = nextList.splice(draggingIndex, 1);
        nextList.splice(targetIndex, 0, moved);
        _modalSelectedChannels = nextList;
        renderSelectedChannels();
      });
    });
  }

  async function load() {
    const [list, channels] = await Promise.all([
      http.get('/route'),
      fetchChannels(),
    ]);
    const channelMap = getChannelMap(channels);
    if (list) {
      const tbody = document.getElementById('route-tbody');
      if (!tbody || !list) return;
      if (!list.length) { tbody.innerHTML = '<tr><td colspan="6" class="empty">暂无数据</td></tr>'; return; }
      tbody.innerHTML = list.map(r => `
        <tr>
          <td><b>${escapeHtml(r.billType)}</b></td>
          <td>${fmtEmpty(r.billTypeDesc)}</td>
          <td>${(r.channelCodes || []).map(code => getChannelLabel(channelMap.get(code)) || code).join('、')}</td>
          <td>${fmtEmpty(r.updatedBy)}</td>
          <td>${fmtTime(r.updatedAt)}</td>
          <td>
            <div class="flex gap-8">
              <button class="btn btn-sm" onclick='routePage.openEdit(${JSON.stringify(r.billType)}, ${JSON.stringify(r.billTypeDesc || '')}, ${JSON.stringify(r.channelCodes || [])})'>编辑</button>
              <button class="btn btn-sm btn-danger" onclick='routePage.del(${JSON.stringify(r.billType)})'>删除</button>
            </div>
          </td>
        </tr>`).join('');
    }
  }

  async function loadPayout() {
    const [data, channels] = await Promise.all([
      http.get('/payout/config'),
      fetchChannels(),
    ]);
    if (data) {
      const channelMap = getChannelMap(channels);
      const el = document.getElementById('payout-channel');
      if (el) {
        el.textContent = getChannelLabel(channelMap.get(data.channelCode)) || data.channelCode || '未配置';
      }
    }
  }

  async function openCreate() {
    const channels = await fetchChannels();
    if (!channels) return;
    buildFormModal('', '', [], channels);
    openModal('route-form-modal');
  }

  async function openEdit(billType, billTypeDesc, channelCodes) {
    const channels = await fetchChannels();
    if (!channels) return;
    buildFormModal(billType, billTypeDesc || '', channelCodes || [], channels);
    openModal('route-form-modal');
  }

  function buildFormModal(billType, billTypeDesc, channelCodes, channels) {
    const isEdit = !!billType;
    const channelMap = getChannelMap(channels);
    _modalSelectedChannels = (channelCodes || [])
      .map(code => channelMap.get(code))
      .filter(Boolean);
    createModal({
      id: 'route-form-modal', title: isEdit ? '编辑路由规则' : '新增路由规则',
      content: `
        <div class="form-grid">
          <div class="form-item">
            <label>账单类型 <span class="required">*</span></label>
            <input id="r-billType" value="${escapeHtml(billType)}" ${isEdit ? 'readonly' : ''} placeholder="如 GOODS">
          </div>
          <div class="form-item">
            <label>账单类型描述</label>
            <input id="r-billTypeDesc" value="${escapeHtml(billTypeDesc)}" placeholder="如 商品账单">
          </div>
          <div class="form-item">
            <label>添加通道 <span class="required">*</span></label>
            <div class="flex gap-8">
              <select id="r-channelSelect"></select>
              <button type="button" class="btn" onclick="routePage.addChannel()">添加</button>
            </div>
            <div class="form-help">已添加的通道可拖动调整顺序，后端会按该顺序返回。</div>
          </div>
        </div>
        <div class="table-wrap" style="margin-top:12px">
          <table>
            <thead>
              <tr><th style="width:72px">排序</th><th style="width:64px">拖动</th><th>通道</th><th style="width:88px">操作</th></tr>
            </thead>
            <tbody id="r-selectedChannels"></tbody>
          </table>
        </div>`,
      footer: `
        <button class="btn" onclick="closeModal('route-form-modal')">取消</button>
        <button class="btn btn-primary" onclick='routePage.submit(${JSON.stringify(billType)})'>保存</button>`
    });
    renderSelectedChannels();
  }

  function addChannel() {
    const selectEl = document.getElementById('r-channelSelect');
    const channelCode = selectEl?.value?.trim();
    if (!channelCode) {
      toast('请选择通道', 'error');
      return;
    }
    const channel = getChannelMapCache().get(channelCode);
    if (!channel) {
      toast('通道不存在', 'error');
      return;
    }
    _modalSelectedChannels = _modalSelectedChannels.concat(channel);
    renderSelectedChannels();
  }

  function removeChannel(channelCode) {
    _modalSelectedChannels = _modalSelectedChannels.filter(item => item.channelCode !== channelCode);
    renderSelectedChannels();
  }

  async function submit(originalBillType) {
    const billType = document.getElementById('r-billType')?.value?.trim();
    const billTypeDesc = document.getElementById('r-billTypeDesc')?.value?.trim();
    const channelCodes = _modalSelectedChannels.map(item => item.channelCode);
    if (!billType || !channelCodes.length) { toast('字段不能为空', 'error'); return; }

    let result;
    if (originalBillType) {
      result = await http.put(`/route/${originalBillType}`, { billTypeDesc, channelCodes });
    } else {
      result = await http.post('/route', { billType, billTypeDesc, channelCodes });
    }
    if (result !== null) {
      toast('保存成功', 'success');
      closeModal('route-form-modal');
      load();
    }
  }

  async function del(billType) {
    if (!confirm(`确认删除路由规则 "${billType}"？`)) return;
    const r = await http.delete(`/route/${billType}`);
    if (r !== null) { toast('已删除', 'success'); load(); }
  }

  async function openPayoutEdit() {
    const [data, channels] = await Promise.all([
      http.get('/payout/config'),
      fetchChannels(),
    ]);
    if (!channels) return;

      createModal({
        id: 'payout-modal', title: '修改全局代付通道',
        content: `
          <div class="form-item">
            <label>代付通道 <span class="required">*</span></label>
            <select id="p-channelCode">
              ${buildChannelOptions(channels, data?.channelCode || '')}
            </select>
          </div>`,
        footer: `
          <button class="btn" onclick="closeModal('payout-modal')">取消</button>
          <button class="btn btn-primary" onclick="routePage.submitPayout()">保存</button>`
      });
      openModal('payout-modal');
  }

  async function submitPayout() {
    const channelCode = document.getElementById('p-channelCode')?.value?.trim();
    if (!channelCode) { toast('通道不能为空', 'error'); return; }
    const r = await http.put('/payout/config', { channelCode });
    if (r !== null) {
      toast('保存成功', 'success');
      closeModal('payout-modal');
      loadPayout();
    }
  }

  return { load, loadPayout, openCreate, openEdit, addChannel, removeChannel, submit, del, openPayoutEdit, submitPayout };
})();
