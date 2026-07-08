/* ============================================================
   deductrule.js - 代扣规则管理
   ============================================================ */

registerPage('deductrule', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="card-header">
        <span class="card-title">代扣规则</span>
        <div class="ml-auto flex gap-8">
          <button class="btn btn-primary" onclick="deductRulePage.openCreate()">＋ 新增规则</button>
          <button class="btn" onclick="deductRulePage.load()">↻ 刷新</button>
        </div>
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>支付通道</th>
              <th>单笔账单日可扣款次数</th>
              <th>单笔账单日失败最大次数</th>
              <th>单笔账单月可扣款次数</th>
              <th>单笔账单月失败最大次数</th>
              <th>是否支持强制扣款</th>
              <th>操作人</th>
              <th>更新时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody id="deduct-rule-tbody"><tr><td colspan="9" class="loading">加载中…</td></tr></tbody>
        </table>
      </div>
    </div>`;

  deductRulePage.load();
});

const deductRulePage = (() => {
  let _channelsPromise = null;
  let _channels = [];

  async function fetchChannels() {
    if (!_channelsPromise) {
      _channelsPromise = http.get('/channel').then(list => {
        if (!list) {
          _channelsPromise = null;
          return null;
        }
        _channels = list || [];
        return _channels;
      });
    }
    return _channelsPromise;
  }

  function getChannelLabel(channelCode) {
    const channel = (_channels || []).find(item => item.channelCode === channelCode);
    return channel ? (channel.channelName || channel.channelCode) : channelCode;
  }

  function fmtRuleValue(value) {
    return value == null ? '<span class="text-muted">不限</span>' : value;
  }

  async function load() {
    const [list, channels] = await Promise.all([
      http.get('/deduct-rule'),
      fetchChannels(),
    ]);
    if (!list || !channels) return;
    const tbody = document.getElementById('deduct-rule-tbody');
    if (!tbody) return;
    if (!list.length) {
      tbody.innerHTML = '<tr><td colspan="9" class="empty">暂无数据</td></tr>';
      return;
    }
    tbody.innerHTML = list.map(item => `
      <tr data-channel-code="${item.channelCode}">
        <td>${getChannelLabel(item.channelCode)}<div class="text-muted mt-4">${item.channelCode}</div></td>
        <td>${fmtRuleValue(item.dailyLimit)}</td>
        <td>${fmtRuleValue(item.dailyFailLimit)}</td>
        <td>${fmtRuleValue(item.monthlyLimit)}</td>
        <td>${fmtRuleValue(item.monthlyFailLimit)}</td>
        <td>${item.supportForceDeduct ? '<span class="tag tag-warning">支持</span>' : '<span class="tag">不支持</span>'}</td>
        <td>${fmtEmpty(item.updatedBy)}</td>
        <td>${fmtTime(item.updatedAt)}</td>
        <td>
          <div class="flex gap-8">
            <button class="btn btn-sm" onclick='deductRulePage.openEdit(${JSON.stringify(item)})'>编辑</button>
            <button class="btn btn-sm btn-danger" onclick='deductRulePage.del(${JSON.stringify(item.channelCode)})'>删除</button>
          </div>
        </td>
      </tr>
    `).join('');
  }

  async function openCreate() {
    const channels = await fetchChannels();
    if (!channels) return;
    buildModal(null, channels);
    openModal('deduct-rule-modal');
  }

  async function openEdit(item) {
    const channels = await fetchChannels();
    if (!channels) return;
    buildModal(item, channels);
    openModal('deduct-rule-modal');
  }

  function buildModal(item, channels) {
    const editing = !!item?.channelCode;
    const usedChannels = new Set();
    const existingRows = document.getElementById('deduct-rule-tbody');
    if (existingRows) {
      Array.from(existingRows.querySelectorAll('tr[data-channel-code]')).forEach(row => usedChannels.add(row.dataset.channelCode));
    }
    const availableChannels = editing
      ? channels
      : channels.filter(channel => !usedChannels.has(channel.channelCode));

    createModal({
      id: 'deduct-rule-modal',
      title: editing ? '编辑代扣规则' : '新增代扣规则',
      content: `
        <div class="form-grid">
          <div class="form-item">
            <label>支付通道 <span class="required">*</span></label>
            <select id="dr-channelCode" ${editing ? 'disabled' : ''}>
              <option value="">请选择通道</option>
              ${availableChannels.map(channel => `
                <option value="${channel.channelCode}" ${channel.channelCode === item?.channelCode ? 'selected' : ''}>
                  ${channel.channelName || channel.channelCode} (${channel.channelCode})
                </option>
              `).join('')}
            </select>
          </div>
          <div class="form-item">
            <label>单笔账单日可扣款次数</label>
            <input id="dr-dailyLimit" type="number" min="1" value="${item?.dailyLimit ?? ''}" placeholder="为空表示不限">
          </div>
          <div class="form-item">
            <label>单笔账单日失败最大次数</label>
            <input id="dr-dailyFailLimit" type="number" min="1" value="${item?.dailyFailLimit ?? ''}" placeholder="为空表示不限">
          </div>
          <div class="form-item">
            <label>单笔账单月可扣款次数</label>
            <input id="dr-monthlyLimit" type="number" min="1" value="${item?.monthlyLimit ?? ''}" placeholder="为空表示不限">
          </div>
          <div class="form-item">
            <label>单笔账单月失败最大次数</label>
            <input id="dr-monthlyFailLimit" type="number" min="1" value="${item?.monthlyFailLimit ?? ''}" placeholder="为空表示不限">
          </div>
          <div class="form-item">
            <label>是否支持强制扣款</label>
            <label><input id="dr-supportForceDeduct" type="checkbox" ${item?.supportForceDeduct ? 'checked' : ''}> 支持强制扣款</label>
          </div>
        </div>`,
      footer: `
        <button class="btn" onclick="closeModal('deduct-rule-modal')">取消</button>
        <button class="btn btn-primary" onclick='deductRulePage.submit(${JSON.stringify(item?.channelCode || "")})'>保存</button>`
    });
  }

  function parseOptionalPositiveInt(value, label) {
    if (!value) return null;
    const num = Number(value);
    if (!Number.isInteger(num) || num <= 0) {
      throw new Error(`${label} 必须是大于 0 的整数`);
    }
    return num;
  }

  async function submit(originalChannelCode) {
    const channelCode = (originalChannelCode || document.getElementById('dr-channelCode')?.value || '').trim();
    if (!channelCode) {
      toast('请选择支付通道', 'error');
      return;
    }

    let payload;
    try {
      payload = {
        channelCode,
        dailyLimit: parseOptionalPositiveInt(document.getElementById('dr-dailyLimit')?.value?.trim(), '单笔账单日可扣款次数'),
        dailyFailLimit: parseOptionalPositiveInt(document.getElementById('dr-dailyFailLimit')?.value?.trim(), '单笔账单日失败最大次数'),
        monthlyLimit: parseOptionalPositiveInt(document.getElementById('dr-monthlyLimit')?.value?.trim(), '单笔账单月可扣款次数'),
        monthlyFailLimit: parseOptionalPositiveInt(document.getElementById('dr-monthlyFailLimit')?.value?.trim(), '单笔账单月失败最大次数'),
        supportForceDeduct: document.getElementById('dr-supportForceDeduct')?.checked,
      };
    } catch (error) {
      toast(error.message, 'error');
      return;
    }

    const result = originalChannelCode
      ? await http.put(`/deduct-rule/${originalChannelCode}`, payload)
      : await http.post('/deduct-rule', payload);
    if (result !== null) {
      toast('保存成功', 'success');
      closeModal('deduct-rule-modal');
      load();
    }
  }

  async function del(channelCode) {
    if (!confirm(`确认删除通道 "${channelCode}" 的代扣规则？`)) return;
    const result = await http.delete(`/deduct-rule/${channelCode}`);
    if (result !== null) {
      toast('已删除', 'success');
      load();
    }
  }

  return { load, openCreate, openEdit, submit, del };
})();
