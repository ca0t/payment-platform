/* ============================================================
   channelbank.js - 通道支持银行配置
   ============================================================ */

registerPage('channelbank', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="card-header">
        <span class="card-title">通道支持银行配置</span>
        <div class="ml-auto flex gap-8">
          <button class="btn btn-primary" onclick="channelBankPage.openCreate()">＋ 新增银行</button>
          <button class="btn" onclick="channelBankPage.load()">↻ 刷新</button>
        </div>
      </div>
      <div class="card-body">
        <div class="form-grid">
          <div class="form-item">
            <label>通道</label>
            <select id="channel-bank-filter-channel" onchange="channelBankPage.onFilterChange()">
              <option value="">请选择通道</option>
            </select>
          </div>
          <div class="form-item">
            <label>关键字</label>
            <input id="channel-bank-filter-keyword" placeholder="银行名称 / 银行编码 / 简称" oninput="channelBankPage.onFilterChange()">
          </div>
        </div>
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>通道</th>
              <th>银行名称</th>
              <th>银行编码</th>
              <th>银行简称</th>
              <th>数字编码</th>
              <th>银联行号</th>
              <th>名单类型</th>
              <th>状态</th>
              <th>备注</th>
              <th>更新时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody id="channel-bank-tbody"><tr><td colspan="11" class="empty">请选择通道后查询</td></tr></tbody>
        </table>
      </div>
      <div id="channel-bank-pagination" class="pagination"></div>
    </div>`;

  channelBankPage.load();
});

const channelBankPage = (() => {
  let _channels = [];
  let _rows = [];
  let _curPage = 1;
  const PAGE_SIZE = 20;

  async function load() {
    const selectedChannelCode = document.getElementById('channel-bank-filter-channel')?.value?.trim();
    const channels = await http.get('/channel');
    if (!channels) return;
    _channels = channels.slice().sort((a, b) => String(a.channelCode || '').localeCompare(String(b.channelCode || '')));
    renderChannelFilter();
    if (selectedChannelCode) {
      document.getElementById('channel-bank-filter-channel').value = selectedChannelCode;
      await loadRows(_curPage);
    } else {
      renderEmptyPrompt();
    }
  }

  async function loadRows(page) {
    const filterChannelCode = document.getElementById('channel-bank-filter-channel')?.value?.trim();
    if (!filterChannelCode) {
      renderEmptyPrompt();
      return;
    }

    _curPage = page || 1;
    const keyword = document.getElementById('channel-bank-filter-keyword')?.value?.trim();
    const result = await http.get('/channel-supported-bank', {
      channelCode: filterChannelCode,
      keyword: keyword || undefined,
      page: _curPage,
      pageSize: PAGE_SIZE,
    });
    if (!result) return;

    const channel = _channels.find(item => item.channelCode === filterChannelCode);
    _rows = (result.records || []).map(item => ({
      ...item,
      channelName: channel?.channelName || item.channelCode,
    }));
    renderTable();
    if (Number(result.total || 0) > 0) {
      renderPagination('channel-bank-pagination', result, p => loadRows(p));
    } else {
      clearPagination();
    }
  }

  function renderChannelFilter() {
    const select = document.getElementById('channel-bank-filter-channel');
    if (!select) return;
    const currentValue = select.value;
    select.innerHTML = [
      '<option value="">请选择通道</option>',
      ..._channels.map(item => `<option value="${escapeHtml(item.channelCode)}">${escapeHtml(item.channelName || item.channelCode)} (${escapeHtml(item.channelCode)})</option>`)
    ].join('');
    if (currentValue) {
      select.value = currentValue;
    }
  }

  function renderEmptyPrompt() {
    _rows = [];
    _curPage = 1;
    const tbody = document.getElementById('channel-bank-tbody');
    if (tbody) {
      tbody.innerHTML = '<tr><td colspan="11" class="empty">请选择通道后查询</td></tr>';
    }
    clearPagination();
  }

  function clearPagination() {
    const pagination = document.getElementById('channel-bank-pagination');
    if (pagination) pagination.innerHTML = '';
  }

  function renderTable() {
    const tbody = document.getElementById('channel-bank-tbody');
    if (!tbody) return;

    const list = _rows || [];

    if (!list.length) {
      tbody.innerHTML = '<tr><td colspan="11" class="empty">暂无数据</td></tr>';
      return;
    }

    tbody.innerHTML = list.map(item => `
      <tr>
        <td>
          <div class="fw-500">${item.channelName || item.channelCode}</div>
          <div class="text-muted mt-4">${item.channelCode}</div>
        </td>
        <td>${item.bankName}</td>
        <td><span class="fw-500">${item.bankCode}</span></td>
        <td>${item.bankShortName}</td>
        <td>${fmtEmpty(item.bankCardCode)}</td>
        <td>${fmtEmpty(item.bankCardCnaps)}</td>
        <td>${renderSupportType(item.supportType)}</td>
        <td>${Number(item.status) === 1 ? enabledTag(true) : enabledTag(false)}</td>
        <td>${fmtEmpty(item.remark)}</td>
        <td>${fmtTime(item.updatedAt)}</td>
        <td>
          <div class="flex gap-8">
            <button class="btn btn-sm" onclick="channelBankPage.openEdit(${item.id})">编辑</button>
            ${Number(item.status) === 1
              ? `<button class="btn btn-sm btn-warning" onclick="channelBankPage.disable(${item.id})">禁用</button>`
              : `<button class="btn btn-sm btn-success" onclick="channelBankPage.enable(${item.id})">启用</button>`}
          </div>
        </td>
      </tr>
    `).join('');
  }

  function onFilterChange() {
    const filterChannelCode = document.getElementById('channel-bank-filter-channel')?.value?.trim();
    if (filterChannelCode) {
      loadRows(1);
    } else {
      renderEmptyPrompt();
    }
  }

  function openCreate() {
    if (!_channels.length) {
      toast('暂无可用通道，请先配置通道', 'error');
      return;
    }
    buildFormModal('新增支持银行', null);
    openModal('channel-bank-form-modal');
  }

  function openEdit(id) {
    const item = (_rows || []).find(row => Number(row.id) === Number(id));
    if (!item) {
      toast('记录不存在，请刷新后重试', 'error');
      return;
    }
    buildFormModal('编辑支持银行', item);
    openModal('channel-bank-form-modal');
  }

  function buildFormModal(title, item) {
    createModal({
      id: 'channel-bank-form-modal',
      title,
      size: 'modal-lg',
      content: `
        <div class="form-grid">
          <div class="form-item">
            <label>通道 <span class="required">*</span></label>
            <select id="cbf-channelCode">
              <option value="">请选择通道</option>
              ${_channels.map(channel => `
                <option value="${channel.channelCode}" ${item?.channelCode === channel.channelCode ? 'selected' : ''}>
                  ${channel.channelName || channel.channelCode} (${channel.channelCode})
                </option>
              `).join('')}
            </select>
          </div>
          <div class="form-item">
            <label>银行编码 <span class="required">*</span></label>
            <input id="cbf-bankCode" value="${escapeHtml(item?.bankCode || '')}" placeholder="如 01020000 / ICBC">
          </div>
          <div class="form-item">
            <label>状态</label>
            <select id="cbf-status">
              <option value="1" ${Number(item?.status ?? 1) === 1 ? 'selected' : ''}>启用</option>
              <option value="0" ${Number(item?.status ?? 1) === 0 ? 'selected' : ''}>禁用</option>
            </select>
          </div>
          <div class="form-item">
            <label>银行名称 <span class="required">*</span></label>
            <input id="cbf-bankName" value="${escapeHtml(item?.bankName || '')}" placeholder="如 中国工商银行">
          </div>
          <div class="form-item">
            <label>名单类型</label>
            <select id="cbf-supportType">
              <option value="SUPPORTED" ${(item?.supportType || 'SUPPORTED') === 'SUPPORTED' ? 'selected' : ''}>支持</option>
              <option value="UNSUPPORTED" ${item?.supportType === 'UNSUPPORTED' ? 'selected' : ''}>不支持</option>
            </select>
          </div>
          <div class="form-item">
            <label>银行简称 <span class="required">*</span></label>
            <input id="cbf-bankShortName" value="${escapeHtml(item?.bankShortName || '')}" placeholder="如 ICBC / 中行">
          </div>
          <div class="form-item">
            <label>数字编码</label>
            <input id="cbf-bankCardCode" value="${escapeHtml(item?.bankCardCode || '')}" placeholder="如 01020000">
          </div>
          <div class="form-item">
            <label>银联行号</label>
            <input id="cbf-bankCardCnaps" value="${escapeHtml(item?.bankCardCnaps || '')}" placeholder="如 102100099996">
          </div>
          <div class="form-item span2">
            <label>备注</label>
            <textarea id="cbf-remark" rows="3" placeholder="可选">${escapeHtml(item?.remark || '')}</textarea>
          </div>
        </div>`,
      footer: `
        <button class="btn" onclick="closeModal('channel-bank-form-modal')">取消</button>
        <button class="btn btn-primary" onclick="channelBankPage.submit(${item?.id || 'null'})">保存</button>`
    });
  }

  async function submit(id) {
    const payload = {
      channelCode: document.getElementById('cbf-channelCode')?.value?.trim(),
      bankName: document.getElementById('cbf-bankName')?.value?.trim(),
      bankCode: document.getElementById('cbf-bankCode')?.value?.trim(),
      bankShortName: document.getElementById('cbf-bankShortName')?.value?.trim().toUpperCase(),
      bankCardCode: document.getElementById('cbf-bankCardCode')?.value?.trim(),
      bankCardCnaps: document.getElementById('cbf-bankCardCnaps')?.value?.trim(),
      supportType: document.getElementById('cbf-supportType')?.value || 'SUPPORTED',
      status: Number(document.getElementById('cbf-status')?.value || 1),
      updatedBy: document.getElementById('cbf-updatedBy')?.value?.trim(),
      remark: document.getElementById('cbf-remark')?.value?.trim(),
    };

    if (!payload.channelCode || !payload.bankName || !payload.bankCode || !payload.bankShortName) {
      toast('请填写必填字段', 'error');
      return;
    }

    const result = id == null
      ? await http.post('/channel-supported-bank', payload)
      : await http.put(`/channel-supported-bank/${id}`, payload);

    if (result !== null) {
      toast(id == null ? '新增成功' : '更新成功', 'success');
      closeModal('channel-bank-form-modal');
      await loadRows(_curPage);
    }
  }

  async function enable(id) {
    const result = await http.post(`/channel-supported-bank/${id}/enable`);
    if (result !== null) {
      toast('已启用', 'success');
      await loadRows(_curPage);
    }
  }

  async function disable(id) {
    const result = await http.post(`/channel-supported-bank/${id}/disable`);
    if (result !== null) {
      toast('已禁用', 'success');
      await loadRows(_curPage);
    }
  }

  function escapeHtml(value) {
    return String(value || '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function renderSupportType(value) {
    return String(value || 'SUPPORTED').toUpperCase() === 'UNSUPPORTED'
      ? '<span class="tag tag-danger">不支持</span>'
      : '<span class="tag tag-success">支持</span>';
  }

  return {
    load,
    onFilterChange,
    openCreate,
    openEdit,
    submit,
    enable,
    disable,
  };
})();
