/* ============================================================
   channel.js - 通道配置管理
   ============================================================ */

registerPage('channel', function(container) {
  container.innerHTML = `
    <div class="card">
      <div class="card-header">
        <div>
          <span class="card-title">通道配置列表</span>
        </div>
        <div class="ml-auto flex gap-8">
          <button class="btn btn-primary" onclick="channelPage.openCreate()">＋ 新增通道</button>
          <button class="btn" onclick="channelPage.load()">↻ 刷新</button>
        </div>
      </div>
      <div class="table-wrap">
        <table id="channel-table">
          <thead><tr>
            <th>通道标识</th><th>名称</th><th>签名方案</th>
            <th>支付模式</th><th>支持代付</th><th>支持解绑</th><th>支持取消</th><th>状态</th>
            <th>Adapter</th><th>更新时间</th><th>操作</th>
          </tr></thead>
          <tbody id="channel-tbody"><tr><td colspan="11" class="loading">加载中…</td></tr></tbody>
        </table>
      </div>
    </div>`;

  channelPage.load();
});

registerPage('channelForm', function(container) {
  channelPage.initFormPage(container).catch(error => {
    container.innerHTML = `<div class="empty">页面加载失败：${error.message || '未知异常'}</div>`;
  });
});

const channelPage = (() => {
  let _data = [];
  let _formOptionsPromise = null;
  let _formOptions = null;
  let _adapterOptionsPromise = null;
  let _adapterOptions = [];

  function parseCsv(value) {
    return String(value || '')
      .split(',')
      .map(item => item.trim())
      .filter(Boolean);
  }

  function getCurrentFormState() {
    const state = typeof getCurrentPageState === 'function' ? getCurrentPageState() : {};
    return {
      mode: state.mode === 'edit' ? 'edit' : 'create',
      channelCode: state.channelCode || '',
      returnPage: state.returnPage || 'channel',
      returnTitle: state.returnTitle || '通道配置',
      returnActiveNav: state.returnActiveNav || 'channel',
    };
  }

  function resolveReturnRoute() {
    const currentPage = typeof getCurrentPageName === 'function' ? getCurrentPageName() : 'channel';
    if (currentPage === 'tradetest') {
      return {
        returnPage: 'tradetest',
        returnTitle: '交易测试',
        returnActiveNav: 'tradetest',
      };
    }
    return {
      returnPage: 'channel',
      returnTitle: '通道配置',
      returnActiveNav: 'channel',
    };
  }

  async function fetchFormOptions() {
    if (!_formOptionsPromise) {
      _formOptionsPromise = Promise.all([
        http.get('/channel/signMode'),
        http.get('/channel/payMode'),
        http.get('/channel/bindMode'),
        http.get('/channel/payoutMode'),
        http.get('/channel/refundMode'),
        http.get('/channel/resultMode'),
      ]).then(([signSchemes, payModes, bindModes, payoutModes, refundModes, resultModes]) => {
        if (!signSchemes || !payModes || !bindModes || !payoutModes || !refundModes || !resultModes) {
          throw new Error('表单选项加载失败');
        }
        _formOptions = { signSchemes, payModes, bindModes, payoutModes, refundModes, resultModes };
        return _formOptions;
      }).catch(err => {
        _formOptionsPromise = null;
        toast(err.message || '表单选项加载失败', 'error');
        return null;
      });
    }
    return _formOptionsPromise;
  }

  async function fetchAdapterOptions() {
    if (!_adapterOptionsPromise) {
      _adapterOptionsPromise = http.get('/adapter').then(list => {
        if (!list) {
          _adapterOptionsPromise = null;
          return null;
        }
        _adapterOptions = list.map(item => ({
          value: item.adapterType,
          label: item.adapterName || item.adapterType,
        }));
        return _adapterOptions;
      });
    }
    return _adapterOptionsPromise;
  }

  function buildSelectOptions(options, selectedValue) {
    return [
      '<option value="">请选择</option>',
      ...options.map(option => `<option value="${option.value}" ${selectedValue === option.value ? 'selected' : ''}>${option.label}</option>`)
    ].join('');
  }

  function bindCreateAdapterAutoFill(adapterOptions) {
    const adapterSelect = document.getElementById('f-adapterType');
    const channelCodeInput = document.getElementById('f-channelCode');
    const channelNameInput = document.getElementById('f-channelName');
    if (!adapterSelect || !channelCodeInput || !channelNameInput) return;

    adapterSelect.addEventListener('change', event => {
      const selected = adapterOptions.find(option => option.value === event.target.value);
      if (!selected) {
        channelCodeInput.value = '';
        channelNameInput.value = '';
        return;
      }
      channelCodeInput.value = selected.value || '';
      channelNameInput.value = selected.label || '';
    });
  }

  function getOptionLabel(options, value) {
    return options.find(option => option.value === value)?.label || value || '';
  }

  function getMultiOptionLabels(options, csvValue) {
    return parseCsv(csvValue).map(value => getOptionLabel(options, value));
  }

  function renderMultiSelectGroup(containerId, options, selectedValues) {
    const container = document.getElementById(containerId);
    if (!container) return;

    const values = (selectedValues || [])
      .map(value => String(value || '').trim())
      .filter((value, index, arr) => value && arr.indexOf(value) === index);
    if (!values.length || values[values.length - 1] !== '') values.push('');

    container.innerHTML = values.map((value, index) => `
      <div class="multi-select-row">
        <select class="multi-select-input" data-group="${containerId}">
          ${buildSelectOptions(options, value)}
        </select>
        <button
          type="button"
          class="btn btn-sm"
          onclick="channelPage.removeSelectRow('${containerId}', ${index})"
          ${values.length === 1 ? 'disabled' : ''}>
          删除
        </button>
      </div>
    `).join('');

    container.querySelectorAll('select').forEach((select, index) => {
      select.addEventListener('change', event => {
        values[index] = event.target.value;
        const normalized = values.filter((item, idx, arr) => item || idx !== arr.length - 1);
        renderMultiSelectGroup(containerId, options, normalized);
      });
    });
  }

  function removeSelectRow(containerId, index) {
    const container = document.getElementById(containerId);
    if (!container) return;
    const values = Array.from(container.querySelectorAll('select'))
      .map(select => select.value)
      .filter((_, idx) => idx !== index);
    renderMultiSelectGroup(containerId, getOptionsByContainer(containerId), values);
  }

  function getOptionsByContainer(containerId) {
    const store = document.getElementById('channel-form-page');
    if (!store?._modeOptions) return [];
    if (containerId === 'f-bindModes-group') return store._modeOptions.bindModes;
    if (containerId === 'f-payModes-group') return store._modeOptions.payModes;
    if (containerId === 'f-payoutModes-group') return store._modeOptions.payoutModes;
    if (containerId === 'f-refundModes-group') return store._modeOptions.refundModes;
    if (containerId === 'f-resultModes-group') return store._modeOptions.resultModes;
    return [];
  }

  function collectMultiSelectValues(containerId) {
    const container = document.getElementById(containerId);
    if (!container) return '';
    return Array.from(container.querySelectorAll('select'))
      .map(select => select.value.trim())
      .filter(Boolean)
      .filter((value, index, arr) => arr.indexOf(value) === index)
      .join(',');
  }

  function escapeHtml(value) {
    return String(value == null ? '' : value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function renderMemoryConfig(data) {
    if (!data.memoryConfigLoaded) {
      return '<div class="empty">当前通道未加载到内存，请确认适配器已注册并执行热加载。</div>';
    }
    return `<pre class="code-block">${escapeHtml(JSON.stringify(data.memoryConfig || {}, null, 2))}</pre>`;
  }

  async function load() {
    const [list] = await Promise.all([
      http.get('/channel'),
      fetchFormOptions(),
    ]);
    if (!list) return;
    _data = list;
    renderTable(list);
  }

  function renderTable(list) {
    const tbody = document.getElementById('channel-tbody');
    if (!tbody) return;
    if (!list.length) {
      tbody.innerHTML = '<tr><td colspan="11" class="empty">暂无数据</td></tr>';
      return;
    }
    const signOptions = _formOptions?.signSchemes || [];
    const payOptions = _formOptions?.payModes || [];
    tbody.innerHTML = list.map(c => `
      <tr>
        <td><b>${c.channelCode}</b></td>
        <td>${c.channelName}</td>
        <td>${getOptionLabel(signOptions, c.signScheme)}</td>
        <td><small>${(c.supportedPayModes || []).map(value => getOptionLabel(payOptions, value)).join(', ')}</small></td>
        <td>${c.supportPayout ? '<span class="tag tag-success">支持</span>' : '<span class="tag tag-default">不支持</span>'}</td>
        <td>${c.supportUnbind ? '<span class="tag tag-success">支持</span>' : '<span class="tag tag-default">不支持</span>'}</td>
        <td>${c.supportCancel ? '<span class="tag tag-success">支持</span>' : '<span class="tag tag-default">不支持</span>'}</td>
        <td>${enabledTag(c.enabled)}</td>
        <td title="${c.adapterStatusMessage || ''}">${c.adapterRegistered
          ? '<span class="tag tag-success">已注册</span>'
          : '<span class="tag tag-warning">未注册</span>'}
          <div class="text-muted mt-4">${fmtEmpty(c.adapterStatusMessage)}</div></td>
        <td>${fmtTime(c.updatedAt)}</td>
        <td>
          <div class="flex gap-8">
            <button class="btn btn-sm" onclick="channelPage.openDetail('${c.channelCode}')">详情</button>
            <button class="btn btn-sm btn-primary" onclick="channelPage.openTradeTest('${c.channelCode}')">进入测试</button>
            <button class="btn btn-sm" onclick="channelPage.openEdit('${c.channelCode}')">编辑</button>
            ${c.enabled
              ? `<button class="btn btn-sm btn-danger" onclick="channelPage.disable('${c.channelCode}')">禁用</button>`
              : `<button class="btn btn-sm btn-success" onclick="channelPage.enable('${c.channelCode}')">启用</button>`}
            <button class="btn btn-sm btn-warning" onclick="channelPage.reload('${c.channelCode}')">热加载</button>
            <button class="btn btn-sm" onclick="channelPage.test('${c.channelCode}')">测试</button>
          </div>
        </td>
      </tr>`).join('');
  }

  function openCreate() {
    const returnRoute = resolveReturnRoute();
    navigateTo('channelForm', {
      title: '新增通道',
      activeNav: 'channel',
      state: {
        mode: 'create',
        ...returnRoute,
      }
    });
  }

  function openEdit(channelCode) {
    const returnRoute = resolveReturnRoute();
    navigateTo('channelForm', {
      title: `编辑通道 · ${channelCode}`,
      activeNav: 'channel',
      state: {
        mode: 'edit',
        channelCode,
        ...returnRoute,
      }
    });
  }

  async function initFormPage(container) {
    const formState = getCurrentFormState();
    const isEdit = formState.mode === 'edit';

    container.innerHTML = '<div class="loading">表单准备中…</div>';
    const [options, adapterOptions, data] = await Promise.all([
      fetchFormOptions(),
      fetchAdapterOptions(),
      isEdit ? http.get(`/channel/${formState.channelCode}`) : Promise.resolve(null),
    ]);
    if (!options || !adapterOptions || (isEdit && !data)) {
      container.innerHTML = '<div class="empty">表单初始化失败，请返回列表重试</div>';
      return;
    }

    const summaryTips = isEdit
      ? `
        <div class="channel-form-hero__meta">
          <span class="tag tag-info">编辑模式</span>
          ${data.enabled ? '<span class="tag tag-success">当前启用</span>' : '<span class="tag tag-danger">当前禁用</span>'}
          ${data.adapterRegistered ? '<span class="tag tag-success">适配器已注册</span>' : '<span class="tag tag-warning">适配器未注册</span>'}
        </div>
        <div class="channel-form-hero__desc">当前正在修改通道 <b>${data.channelCode}</b></div>`
      : `
        <div class="channel-form-hero__meta">
          <span class="tag tag-primary">新增模式</span>
          <span class="tag tag-info">独立页面</span>
        </div>`;

    container.innerHTML = `
      <div id="channel-form-page" class="channel-form-page" xmlns="http://www.w3.org/1999/html">
        <div class="channel-form-hero card">
          <div class="card-body channel-form-hero__body">
            <div>
              <div class="channel-form-hero__title">${isEdit ? `编辑通道：${data.channelName || data.channelCode}` : '新增通道配置'}</div>
              ${summaryTips}
            </div>
            <div class="channel-form-hero__actions">
              <button class="btn" onclick="channelPage.goBackFromForm()">返回上一页</button>
              <button class="btn btn-primary" onclick="channelPage.submitForm('${isEdit ? data.channelCode : ''}')">${isEdit ? '保存修改' : '创建通道'}</button>
            </div>
          </div>
        </div>

        <div class="channel-form-layout">
          <div class="channel-form-main">
            <div class="channel-form-row">
              <div class="card">
                <div class="card-header">
                  <span class="card-title">基础信息</span>
                  <span class="page-subtitle">先确认适配器、通道标识、接入地址与签名策略。</span>
                </div>
                <div class="card-body">
                  <div class="form-grid">
                    <div class="form-item">
                      <label>适配器 <span class="required">*</span></label>
                      <select id="f-adapterType" ${isEdit ? 'disabled' : ''}>
                        ${buildSelectOptions(adapterOptions, data?.adapterType || '')}
                      </select>
                    </div>
                    <div class="form-item">
                      <label>通道标识 <span class="required">*</span></label>
                      <input id="f-channelCode" value="${data?.channelCode || ''}" ${isEdit ? 'readonly' : ''} placeholder="如 CHANNEL_A">
                    </div>
                    <div class="form-item">
                      <label>通道名称 <span class="required">*</span></label>
                      <input id="f-channelName" value="${data?.channelName || ''}" placeholder="展示名称">
                    </div>
                    <div class="form-item span2">
                      <label>接口地址 <span class="required">*</span></label>
                      <input id="f-apiUrl" value="${data?.apiUrl || ''}" placeholder="https://...">
                    </div>
                    <div class="form-item">
                      <label>回调超时(秒)</label>
                      <input id="f-callbackTimeoutSec" type="number" value="${data?.callbackTimeoutSec || 300}">
                    </div></br>
                    <div class="form-item">
                      <label>商户号</label>
                      <input id="f-merchantId" value="${data?.merchantId || ''}">
                    </div>
                    <div class="form-item">
                      <label>AppID/应用ID</label>
                      <input id="f-appId" value="${data?.appId || ''}">
                    </div>
                    <div class="form-item channel-mode-panel channel-secondary-grid__full">
                      <label>结果模式 <span class="required">*</span></label>
                      <div id="f-resultModes-group" class="multi-select-group"></div>
                      <span class="form-hint">结果模式是全局必填项，用于统一结果解析。</span>
                    </div>
                  </div>
                </div>
              </div>
              
              <div class="card">
                <div class="card-header">
                  <span class="card-title">安全与证书</span>
                </div>
                <div class="card-body">
                  <div class="form-grid">
                    <div class="form-item">
                      <label>加密方式 <span class="required">*</span></label>
                      <select id="f-signScheme">
                        ${buildSelectOptions(options.signSchemes, data?.signScheme || '')}
                      </select>
                    </div>
                    <div class="form-item">
                      <label>MD5密钥</label>
                      <input id="f-md5Secret" value="${data?.md5Secret || ''}">
                    </div>
                    <div class="form-item span2">
                      <label>商户密钥</label>
                      <input id="f-secretKey" value="${data?.secretKey || ''}" placeholder="渠道商户 secretKey">
                    </div>
                    <div class="form-item span2">
                      <label>公钥</label>
                      <textarea id="f-publicKey" placeholder="RSA 公钥，用于验签">${data?.publicKey || ''}</textarea>
                    </div>
                    <div class="form-item span2">
                      <label>私钥（明文，保存时自动加密）</label>
                      <textarea id="f-privateKey" placeholder="RSA 私钥">${data?.privateKey || ''}</textarea>
                    </div>
                    <div class="form-item span2">
                      <label>SSL私钥证书地址</label>
                      <input id="f-certPrivatePath" value="${data?.certPrivatePath || ''}" placeholder="/path/to/private.pem">
                    </div>
                    <div class="form-item span2">
                      <label>SSL公钥证书地址</label>
                      <input id="f-certPublicPath" value="${data?.certPublicPath || ''}" placeholder="/path/to/public.pem">
                    </div>
                    <div class="form-item span2">
                      <label>SSL证书密码</label>
                      <input id="f-certPassword" value="${data?.certPassword || ''}" placeholder="证书密码">
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <div class="card">
              <div class="card-header">
                <span class="card-title">能力开关与模式</span>
              </div>
              <div class="card-body">
                <div class="channel-capability-stack">
                  <div class="channel-capability-panel channel-capability-panel--bind" id="f-bind-panel">
                    <div class="channel-capability-panel__header">
                      <div>
                        <div class="channel-capability-panel__title">绑卡能力</div>
                        <div class="channel-capability-panel__desc">用于发起绑卡、确认绑卡、查询绑卡结果等场景。</div>
                      </div>
                      <div class="channel-capability-switch-row">
                        <div class="channel-capability-switch channel-capability-switch--callback">
                          <label>支持绑卡</label>
                          <select id="f-supportBind">
                            <option value="true" ${data?.supportBind !== false ? 'selected' : ''}>支持</option>
                            <option value="false" ${data?.supportBind === false ? 'selected' : ''}>不支持</option>
                          </select>
                          <label>绑卡回调地址</label>
                          <input id="f-bindCallbackUrl" class="channel-callback-url-input" value="${data?.bindCallbackUrl || ''}" placeholder="三方绑卡回调到本系统的地址">
                        </div>
                        <div class="channel-capability-switch" id="f-supportUnbind-section">
                          <label>支持解绑</label>
                          <select id="f-supportUnbind">
                            <option value="true" ${data?.supportUnbind === true ? 'selected' : ''}>支持</option>
                            <option value="false" ${data?.supportUnbind !== true ? 'selected' : ''}>不支持</option>
                          </select>
                        </div>
                      </div>
                    </div>
                    <div class="channel-capability-panel__body channel-mode-panel" id="f-bindModes-section">
                      <label>绑卡模式 <span class="required">*</span></label>
                      <div id="f-bindModes-group" class="multi-select-group"></div>
                      <span class="form-hint">仅在“支持绑卡”打开时生效，可连续追加多种模式。</span>
                    </div>
                  </div>

                  <div class="channel-capability-panel channel-capability-panel--pay" id="f-pay-panel">
                    <div class="channel-capability-panel__header">
                      <div>
                        <div class="channel-capability-panel__title">支付能力</div>
                        <div class="channel-capability-panel__desc">用于支付下单、确认支付、查询结果与取消支付等场景。</div>
                      </div>
                      <div class="channel-capability-switch-row">
                        <div class="channel-capability-switch channel-capability-switch--callback">
                          <label>支持支付</label>
                          <select id="f-supportPay">
                            <option value="true" ${data?.supportPay !== false ? 'selected' : ''}>支持</option>
                            <option value="false" ${data?.supportPay === false ? 'selected' : ''}>不支持</option>
                          </select>
                          <label>支付回调地址</label>
                          <input id="f-payCallbackUrl" class="channel-callback-url-input" value="${data?.payCallbackUrl || ''}" placeholder="三方支付回调到本系统的地址">
                        </div>
                        <div class="channel-capability-switch" id="f-supportCancel-section">
                          <label>支持取消支付</label>
                          <select id="f-supportCancel">
                            <option value="true" ${data?.supportCancel === true ? 'selected' : ''}>支持</option>
                            <option value="false" ${data?.supportCancel !== true ? 'selected' : ''}>不支持</option>
                          </select>
                        </div>
                      </div>
                    </div>
                    <div class="channel-capability-panel__body channel-mode-panel" id="f-payModes-section">
                      <label>支付模式 <span class="required">*</span></label>
                      <div id="f-payModes-group" class="multi-select-group"></div>
                      <span class="form-hint">建议只保留当前通道真实支持的支付模式，减少测试噪音。</span>
                    </div>
                  </div>

                  <div class="channel-capability-panel channel-capability-panel--payout" id="f-payout-panel">
                    <div class="channel-capability-panel__header">
                      <div>
                        <div class="channel-capability-panel__title">代付能力</div>
                        <div class="channel-capability-panel__desc">用于代付下单、代付查询与渠道回调处理等场景。</div>
                      </div>
                      <div class="channel-capability-switch-row">
                        <div class="channel-capability-switch channel-capability-switch--callback">
                          <label>支持代付</label>
                          <select id="f-supportPayout">
                            <option value="true" ${data?.supportPayout !== false ? 'selected' : ''}>支持</option>
                            <option value="false" ${data?.supportPayout === false ? 'selected' : ''}>不支持</option>
                          </select>
                          <label>代付回调地址</label>
                          <input id="f-payoutCallbackUrl" class="channel-callback-url-input" value="${data?.payoutCallbackUrl || ''}" placeholder="三方代付回调到本系统的地址">
                        </div>
                      </div>
                    </div>
                    <div class="channel-capability-panel__body channel-mode-panel" id="f-payoutModes-section">
                      <label>代付模式 <span class="required">*</span></label>
                      <div id="f-payoutModes-group" class="multi-select-group"></div>
                      <span class="form-hint">代付能力开启后必须给出至少一种代付模式。</span>
                    </div>
                  </div>

                  <div class="channel-capability-panel channel-capability-panel--refund" id="f-refund-panel">
                    <div class="channel-capability-panel__header">
                      <div>
                        <div class="channel-capability-panel__title">退款能力</div>
                        <div class="channel-capability-panel__desc">用于退款申请、退款查询以及退款结果回写场景。</div>
                      </div>
                      <div class="channel-capability-switch-row">
                        <div class="channel-capability-switch channel-capability-switch--callback">
                          <label>支持退款</label>
                          <select id="f-supportRefund">
                            <option value="true" ${data?.supportRefund !== false ? 'selected' : ''}>支持</option>
                            <option value="false" ${data?.supportRefund === false ? 'selected' : ''}>不支持</option>
                          </select>
                          <label>退款回调地址</label>
                          <input id="f-refundCallbackUrl" class="channel-callback-url-input" value="${data?.refundCallbackUrl || ''}" placeholder="三方退款回调到本系统的地址">
                        </div>
                      </div>
                    </div>
                    <div class="channel-capability-panel__body channel-mode-panel" id="f-refundModes-section">
                      <label>退款模式 <span class="required">*</span></label>
                      <div id="f-refundModes-group" class="multi-select-group"></div>
                      <span class="form-hint">退款模式一般与支付能力强相关，修改时注意联动验证。</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <div class="card">
              <div class="card-header">
                <span class="card-title">扩展配置</span>
                <span class="page-subtitle">用于承接差异化字段。这里风险最高，建议始终保持合法 JSON。</span>
              </div>
              <div class="card-body">
                <div class="form-grid">
                  <div class="form-item span2">
                    <label>扩展配置（JSON）</label>
                    <textarea id="f-extraConfig" class="channel-json-textarea" placeholder='{"appId":"xxx"}'>${data?.extraConfig || ''}</textarea>
                  </div>
                </div>
              </div>
            </div>
          </div>

          
        </div>
      </div>`;

    const page = document.getElementById('channel-form-page');
    if (page) {
      page._modeOptions = options;
      page._returnState = formState;
    }
    if (!isEdit) {
      bindCreateAdapterAutoFill(adapterOptions);
    }
    renderMultiSelectGroup('f-bindModes-group', options.bindModes, parseCsv(data?.bindModes));
    renderMultiSelectGroup('f-payModes-group', options.payModes, parseCsv(data?.payModes));
    renderMultiSelectGroup('f-payoutModes-group', options.payoutModes, parseCsv(data?.payoutModes));
    renderMultiSelectGroup('f-refundModes-group', options.refundModes, parseCsv(data?.refundModes));
    renderMultiSelectGroup('f-resultModes-group', options.resultModes, parseCsv(data?.resultModes));
    bindCapabilityToggles();
    applyCapabilityVisibility();
  }

  function goBackFromForm() {
    const page = document.getElementById('channel-form-page');
    const routeState = page?._returnState || getCurrentFormState();
    navigateTo(routeState.returnPage, {
      title: routeState.returnTitle,
      activeNav: routeState.returnActiveNav,
    });
  }

  function openDetail(channelCode) {
    http.get(`/channel/${channelCode}`).then(data => {
      if (!data) return;
      const signOptions = _formOptions?.signSchemes || [];
      const bindOptions = _formOptions?.bindModes || [];
      const payOptions = _formOptions?.payModes || [];
      const payoutOptions = _formOptions?.payoutModes || [];
      const refundOptions = _formOptions?.refundModes || [];
      const resultOptions = _formOptions?.resultModes || [];
      createModal({
        id: 'channel-detail-modal',
        title: `通道详情 - ${channelCode}`,
        size: 'modal-lg',
        content: `
          <div class="detail-grid">
            <div class="detail-label">适配器ID</div><div class="detail-value"><b>${data.adapterType}</b></div>
            <div class="detail-label">通道标识</div><div class="detail-value"><b>${data.channelCode}</b></div>
            <div class="detail-label">通道名称</div><div class="detail-value">${data.channelName}</div>
            <div class="detail-label">接口地址</div><div class="detail-value">${data.apiUrl}</div>
            <div class="detail-label">签名方案</div><div class="detail-value">${getOptionLabel(signOptions, data.signScheme)}</div>
            <div class="detail-label">支持绑卡</div><div class="detail-value">${data.supportBind ? '是' : '否'}</div>
            <div class="detail-label">绑卡回调地址</div><div class="detail-value">${fmtEmpty(data.bindCallbackUrl)}</div>
            <div class="detail-label">绑卡模式</div><div class="detail-value">${data.supportBind ? getMultiOptionLabels(bindOptions, data.bindModes).join('、') || '-' : '-'}</div>
            <div class="detail-label">支持支付</div><div class="detail-value">${data.supportPay ? '是' : '否'}</div>
            <div class="detail-label">支付回调地址</div><div class="detail-value">${fmtEmpty(data.payCallbackUrl)}</div>
            <div class="detail-label">支付模式</div><div class="detail-value">${data.supportPay ? getMultiOptionLabels(payOptions, data.payModes).join('、') || '-' : '-'}</div>
            <div class="detail-label">结果模式</div><div class="detail-value">${getMultiOptionLabels(resultOptions, data.resultModes).join('、')}</div>
            <div class="detail-label">支持代付</div><div class="detail-value">${data.supportPayout ? '是' : '否'}</div>
            <div class="detail-label">代付回调地址</div><div class="detail-value">${fmtEmpty(data.payoutCallbackUrl)}</div>
            <div class="detail-label">代付模式</div><div class="detail-value">${data.supportPayout ? getMultiOptionLabels(payoutOptions, data.payoutModes).join('、') || '-' : '-'}</div>
            <div class="detail-label">支持退款</div><div class="detail-value">${data.supportRefund ? '是' : '否'}</div>
            <div class="detail-label">退款回调地址</div><div class="detail-value">${fmtEmpty(data.refundCallbackUrl)}</div>
            <div class="detail-label">退款模式</div><div class="detail-value">${data.supportRefund ? getMultiOptionLabels(refundOptions, data.refundModes).join('、') || '-' : '-'}</div>
            <div class="detail-label">支持解绑</div><div class="detail-value">${data.supportUnbind ? '是' : '否'}</div>
            <div class="detail-label">支持取消支付</div><div class="detail-value">${data.supportCancel ? '是' : '否'}</div>
            <div class="detail-label">回调超时</div><div class="detail-value">${data.callbackTimeoutSec}s</div>
            <div class="detail-label">商户号</div><div class="detail-value">${data.merchantId}</div>
            <div class="detail-label">AppID/应用ID</div><div class="detail-value">${data.appId}</div>
            <div class="detail-label">商户密钥</div><div class="detail-value"><small>${fmtEmpty(data.secretKey)}</small></div>
            <div class="detail-label">公钥</div><div class="detail-value"><small>${fmtEmpty(data.publicKey)}</small></div>
            <div class="detail-label">私钥</div><div class="detail-value">${data.privateKeyConfigured ? '<span class="tag tag-success">已配置</span>' : '<span class="tag tag-default">未配置</span>'}</div>
            <div class="detail-label">MD5密钥</div><div class="detail-value">${data.md5SecretConfigured ? '<span class="tag tag-success">已配置</span>' : '<span class="tag tag-default">未配置</span>'}</div>
            <div class="detail-label">SSL证书</div><div class="detail-value">${data.certConfigured ? '<span class="tag tag-success">已配置</span>' : '<span class="tag tag-default">未配置</span>'}</div>
            <div class="detail-label">扩展配置</div><div class="detail-value"><small>${fmtEmpty(data.extraConfig)}</small></div>
            <div class="detail-label">状态</div><div class="detail-value">${enabledTag(data.enabled)}</div>
            <div class="detail-label">Adapter</div><div class="detail-value">${data.adapterRegistered ? '<span class="tag tag-success">已注册</span>' : '<span class="tag tag-warning">未注册</span>'}</div>
            <div class="detail-label">适配器状态</div><div class="detail-value">${fmtEmpty(data.adapterStatusMessage)}</div>
            <div class="detail-label">更新时间</div><div class="detail-value">${fmtTime(data.updatedAt)}</div>
          </div>
          <div class="detail-section">内存配置</div>
          ${renderMemoryConfig(data)}`,
        footer: `<button class="btn" onclick="closeModal('channel-detail-modal')">关闭</button>`
      });
      openModal('channel-detail-modal');
    });
  }

  function openTradeTest(channelCode) {
    if (!channelCode) return;
    tradeTestPage.openForChannel(channelCode);
  }

  function bindCapabilityToggles() {
    ['f-supportBind', 'f-supportPay', 'f-supportPayout', 'f-supportRefund'].forEach(id => {
      const el = document.getElementById(id);
      if (el) {
        el.addEventListener('change', applyCapabilityVisibility);
      }
    });
  }

  function applyCapabilityVisibility() {
    toggleModeSection('f-supportBind', 'f-bindModes-section');
    toggleModeSection('f-supportPay', 'f-payModes-section');
    toggleModeSection('f-supportPayout', 'f-payoutModes-section');
    toggleModeSection('f-supportRefund', 'f-refundModes-section');
    toggleAssistSection('f-supportBind', 'f-supportUnbind', 'f-supportUnbind-section');
    toggleAssistSection('f-supportPay', 'f-supportCancel', 'f-supportCancel-section');
  }

  function toggleModeSection(switchId, sectionId) {
    const enabled = document.getElementById(switchId)?.value === 'true';
    const section = document.getElementById(sectionId);
    if (!section) return;
    section.style.display = enabled ? '' : 'none';
  }

  function toggleAssistSection(parentSwitchId, childSwitchId, sectionId) {
    const enabled = document.getElementById(parentSwitchId)?.value === 'true';
    const section = document.getElementById(sectionId);
    const childSwitch = document.getElementById(childSwitchId);
    if (!section || !childSwitch) return;
    if (!enabled) {
      childSwitch.value = 'false';
    }
    section.style.display = enabled ? '' : 'none';
  }

  function collectForm() {
    const g = id => document.getElementById(id)?.value?.trim();
    const supportBind = g('f-supportBind') === 'true';
    const supportPay = g('f-supportPay') === 'true';
    const supportPayout = g('f-supportPayout') === 'true';
    const supportRefund = g('f-supportRefund') === 'true';
    return {
      channelCode: g('f-channelCode'),
      channelName: g('f-channelName'),
      adapterType: g('f-adapterType'),
      apiUrl: g('f-apiUrl'),
      signScheme: g('f-signScheme'),
      bindCallbackUrl: g('f-bindCallbackUrl'),
      payCallbackUrl: g('f-payCallbackUrl'),
      payoutCallbackUrl: g('f-payoutCallbackUrl'),
      refundCallbackUrl: g('f-refundCallbackUrl'),
      bindModes: supportBind ? collectMultiSelectValues('f-bindModes-group') : '',
      payModes: supportPay ? collectMultiSelectValues('f-payModes-group') : '',
      payoutModes: supportPayout ? collectMultiSelectValues('f-payoutModes-group') : '',
      refundModes: supportRefund ? collectMultiSelectValues('f-refundModes-group') : '',
      resultModes: collectMultiSelectValues('f-resultModes-group'),
      callbackTimeoutSec: parseInt(g('f-callbackTimeoutSec'), 10) || 300,
      merchantId: g('f-merchantId'),
      appId: g('f-appId'),
      secretKey: g('f-secretKey'),
      publicKey: g('f-publicKey'),
      privateKey: g('f-privateKey'),
      md5Secret: g('f-md5Secret'),
      certPrivatePath: g('f-certPrivatePath'),
      certPublicPath: g('f-certPublicPath'),
      certPassword: g('f-certPassword'),
      extraConfig: g('f-extraConfig'),
      supportBind,
      supportPay,
      supportPayout,
      supportRefund,
      supportUnbind: g('f-supportUnbind') === 'true',
      supportCancel: g('f-supportCancel') === 'true',
    };
  }

  async function submitForm(channelCode) {
    const page = document.getElementById('channel-form-page');
    const routeState = page?._returnState || getCurrentFormState();
    const body = collectForm();
    if (!body.adapterType) { toast('适配器不能为空', 'error'); return; }
    if (!body.channelCode) { toast('通道标识不能为空', 'error'); return; }
    if (!body.channelName) { toast('通道名称不能为空', 'error'); return; }
    if (!body.apiUrl) { toast('接口地址不能为空', 'error'); return; }
    if (!body.signScheme) { toast('签名方案不能为空', 'error'); return; }
    if (body.extraConfig) {
      try {
        JSON.parse(body.extraConfig);
      } catch (error) {
        toast('扩展配置必须是合法 JSON', 'error');
        return;
      }
    }
    if (body.supportBind && !body.bindModes) { toast('请至少选择一个绑卡模式', 'error'); return; }
    if (body.supportPay && !body.payModes) { toast('请至少选择一个支付模式', 'error'); return; }
    if (body.supportPayout && !body.payoutModes) { toast('请至少选择一个代付模式', 'error'); return; }
    if (body.supportRefund && !body.refundModes) { toast('请至少选择一个退款模式', 'error'); return; }
    if (!body.resultModes) { toast('请至少选择一个结果模式', 'error'); return; }

    let result;
    if (channelCode) {
      result = await http.put(`/channel/${channelCode}`, body);
    } else {
      result = await http.post('/channel', body);
    }
    if (result !== null) {
      toast(channelCode ? '编辑成功' : '新增成功', 'success');
      navigateTo(routeState.returnPage || 'channel', {
        title: routeState.returnTitle || '通道配置',
        activeNav: routeState.returnActiveNav || 'channel',
      });
    }
  }

  async function enable(code) {
    const r = await http.post(`/channel/${code}/enable`);
    if (r !== null) {
      toast('已启用', 'success');
      load();
    }
  }

  async function disable(code) {
    const r = await http.post(`/channel/${code}/disable`);
    if (r !== null) {
      toast('已禁用', 'success');
      load();
    }
  }

  async function reload(code) {
    const r = await http.post(`/channel/${code}/reload`);
    if (r !== null) toast('热加载成功', 'success');
  }

  async function test(code) {
    const current = _data.find(item => item.channelCode === code);
    if (!current?.adapterType) {
      toast('未配置适配器', 'error');
      return;
    }

    toast('连通性测试中…', 'info');
    const r = await http.post(`/channel/${code}/test`);
    if (r === null) return;

    const success = r === current.adapterType;
    toast('测试结果: ' + r, success ? 'success' : 'error');
  }

  return {
    load,
    initFormPage,
    openCreate,
    openEdit,
    openDetail,
    openTradeTest,
    goBackFromForm,
    submitForm,
    enable,
    disable,
    reload,
    test,
    removeSelectRow,
  };
})();
