/* ============================================================
   bindroute.js - 绑卡规则管理
   ============================================================ */

registerPage('bindroute', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="card-header">
        <span class="card-title">绑卡路由规则</span>
        <div class="ml-auto flex gap-8">
          <!--<button class="btn" onclick="bindRoutePage.openRuleTest()">🧪 规则测试</button>-->
          <button class="btn btn-primary" onclick="bindRoutePage.openCreate()">＋ 新增通道</button>
          <button class="btn" onclick="bindRoutePage.load()">↻ 刷新</button>
        </div>
      </div>
      <div class="card-body" style="padding-bottom:8px">
        <div class="text-muted">拖动列表行可调整优先级，排序变化后会自动保存。</div>
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th style="width:72px">排序</th>
              <th style="width:64px">拖动</th>
              <th>通道</th>
              <th>状态</th>
              <th>操作人</th>
              <th>更新时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody id="bind-route-tbody"><tr><td colspan="7" class="loading">加载中…</td></tr></tbody>
        </table>
      </div>
    </div>`;

  bindRoutePage.load();
});

const bindRoutePage = (() => {
  let _channelsPromise = null;
  let _channels = [];
  let _list = [];
  let _draggingCode = '';

  async function fetchChannels() {
    if (!_channelsPromise) {
      _channelsPromise = http.get('/channel').then(list => {
        if (!list) {
          _channelsPromise = null;
          return null;
        }
        _channels = (list || []).filter(item => Array.isArray(item.supportedBindModes) && item.supportedBindModes.length);
        return _channels;
      });
    }
    return _channelsPromise;
  }

  function getChannelLabel(channelCode) {
    const channel = (_channels || []).find(item => item.channelCode === channelCode);
    return channel ? (channel.channelName || channel.channelCode) : channelCode;
  }

  async function load() {
    const [list, channels] = await Promise.all([
      http.get('/bind-route'),
      fetchChannels(),
    ]);
    if (!list || !channels) return;
    _list = list.slice().sort((a, b) => (a.sort || 0) - (b.sort || 0));
    renderTable();
  }

  function renderTable() {
    const tbody = document.getElementById('bind-route-tbody');
    if (!tbody) return;
    if (!_list.length) {
      tbody.innerHTML = '<tr><td colspan="7" class="empty">暂无数据</td></tr>';
      return;
    }

    tbody.innerHTML = _list.map(item => `
      <tr draggable="true" data-channel-code="${item.channelCode}">
        <td><b>${item.sort}</b></td>
        <td><span class="drag-handle" title="拖动调整顺序">⋮⋮</span></td>
        <td>${getChannelLabel(item.channelCode)}<div class="text-muted mt-4">${item.channelCode}</div></td>
        <td>${enabledTag(item.enabled)}</td>
        <td>${fmtEmpty(item.updatedBy)}</td>
        <td>${fmtTime(item.updatedAt)}</td>
        <td>
          <div class="flex gap-8">
            ${item.enabled
              ? `<button class="btn btn-sm btn-warning" onclick="bindRoutePage.disable('${item.channelCode}')">禁用</button>`
              : `<button class="btn btn-sm btn-success" onclick="bindRoutePage.enable('${item.channelCode}')">启用</button>`}
            <button class="btn btn-sm btn-danger" onclick="bindRoutePage.del('${item.channelCode}')">删除</button>
          </div>
        </td>
      </tr>
    `).join('');

    bindDragEvents(tbody);
  }

  function bindDragEvents(tbody) {
    Array.from(tbody.querySelectorAll('tr[data-channel-code]')).forEach(row => {
      row.addEventListener('dragstart', event => {
        _draggingCode = row.dataset.channelCode || '';
        row.classList.add('dragging');
        if (event.dataTransfer) {
          event.dataTransfer.effectAllowed = 'move';
          event.dataTransfer.setData('text/plain', _draggingCode);
        }
      });

      row.addEventListener('dragend', () => {
        row.classList.remove('dragging');
        tbody.querySelectorAll('tr').forEach(item => item.classList.remove('drag-over'));
      });

      row.addEventListener('dragover', event => {
        event.preventDefault();
        if (_draggingCode && _draggingCode !== row.dataset.channelCode) {
          row.classList.add('drag-over');
        }
      });

      row.addEventListener('dragleave', () => {
        row.classList.remove('drag-over');
      });

      row.addEventListener('drop', async event => {
        event.preventDefault();
        row.classList.remove('drag-over');
        const targetCode = row.dataset.channelCode || '';
        if (!_draggingCode || !targetCode || _draggingCode === targetCode) return;

        const draggingIndex = _list.findIndex(item => item.channelCode === _draggingCode);
        const targetIndex = _list.findIndex(item => item.channelCode === targetCode);
        if (draggingIndex < 0 || targetIndex < 0) return;

        const nextList = _list.slice();
        const [moved] = nextList.splice(draggingIndex, 1);
        nextList.splice(targetIndex, 0, moved);
        _list = nextList.map((item, index) => ({ ...item, sort: index + 1 }));
        renderTable();
        await persistSort();
      });
    });
  }

  async function persistSort() {
    const result = await http.put('/bind-route/sort', {
      channelCodes: _list.map(item => item.channelCode),
    });
    if (result !== null) {
      toast('排序已更新', 'success');
      load();
      return;
    }
    load();
  }

  async function openCreate() {
    const [channels, bindRoutes] = await Promise.all([fetchChannels(), http.get('/bind-route')]);
    if (!channels || !bindRoutes) return;
    const selectedCodes = new Set((bindRoutes || []).map(item => item.channelCode));
    const availableChannels = channels.filter(item => !selectedCodes.has(item.channelCode));
    if (!availableChannels.length) {
      toast('暂无可新增的绑卡通道', 'info');
      return;
    }

    createModal({
      id: 'bind-route-form-modal',
      title: '新增绑卡通道',
      content: `
        <div class="form-item">
          <label>通道 <span class="required">*</span></label>
          <select id="bind-route-channel-code">
            <option value="">请选择通道</option>
            ${availableChannels.map(item => `
              <option value="${item.channelCode}">${item.channelName || item.channelCode} (${item.channelCode})</option>
            `).join('')}
          </select>
        </div>`,
      footer: `
        <button class="btn" onclick="closeModal('bind-route-form-modal')">取消</button>
        <button class="btn btn-primary" onclick="bindRoutePage.submit()">保存</button>`
    });
    openModal('bind-route-form-modal');
  }

  async function submit() {
    const channelCode = document.getElementById('bind-route-channel-code')?.value?.trim();
    if (!channelCode) {
      toast('请选择通道', 'error');
      return;
    }
    const result = await http.post('/bind-route', { channelCode });
    if (result !== null) {
      toast('新增成功', 'success');
      closeModal('bind-route-form-modal');
      load();
    }
  }

  async function enable(channelCode) {
    const result = await http.put(`/bind-route/${channelCode}/enable`);
    if (result !== null) {
      toast('已启用', 'success');
      load();
    }
  }

  async function disable(channelCode) {
    const result = await http.put(`/bind-route/${channelCode}/disable`);
    if (result !== null) {
      toast('已禁用', 'success');
      load();
    }
  }

  async function del(channelCode) {
    if (!confirm(`确认删除绑卡通道 "${channelCode}"？`)) return;
    const result = await http.delete(`/bind-route/${channelCode}`);
    if (result !== null) {
      toast('已删除', 'success');
      load();
    }
  }

  function openRuleTest() {
    // 采用独立页：相对当前管理前缀跳转到 bindtest.html
    const base = (window.__PAYMENT_ADMIN_BASE__ || '/payment-admin');
    window.open(base + '/bindtest.html', '_blank');
  }

  return { load, openCreate, submit, enable, disable, del, openRuleTest };
})();
