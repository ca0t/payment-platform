/* ============================================================
   tradetest.js - 通道交易测试台
   ============================================================ */

registerPage('tradetest', function(container) {
  container.innerHTML = '<div class="loading">加载交易测试页面中…</div>';
  tradeTestPage.init(container).catch(error => {
    console.error('交易测试页面初始化失败', error);
    container.innerHTML = '<div class="empty">交易测试页面加载失败，请查看控制台日志</div>';
    toast(`交易测试页面初始化失败：${error.message || error}`, 'error');
  });
});

const tradeTestPage = (() => {
  const state = {
    bootstrap: null,
    view: 'list',
    selectedChannelCode: null,
    cards: [],
    verifyResults: [],
    bindResults: [],
    unbindResults: [],
    payResults: [],
    payoutResults: [],
    refundResults: [],
    merchantResults: [],
    expandedGroups: {
      merchant: false,
      bind: false,
      payout: false,
      pay: false,
      refund: false,
    },
  };

  function escapeHtml(value) {
    return String(value ?? '').replace(/[&<>"']/g, char => ({
      '&': '&amp;',
      '<': '&lt;',
      '>': '&gt;',
      '"': '&quot;',
      "'": '&#39;',
    }[char]));
  }

  function randomToken(prefix) {
    const time = Date.now();
    const rand = Math.random().toString(36).slice(2, 8).toUpperCase();
    return `${prefix}${time}${rand}`;
  }

  function pad2(value) {
    return String(value).padStart(2, '0');
  }

  function toDateTimeLocalValue(date) {
    return [
      date.getFullYear(),
      '-',
      pad2(date.getMonth() + 1),
      '-',
      pad2(date.getDate()),
      'T',
      pad2(date.getHours()),
      ':',
      pad2(date.getMinutes())
    ].join('');
  }

  function fillRandom(id, prefix) {
    const input = document.getElementById(id);
    if (input) input.value = randomToken(prefix);
  }

  function modeLabel(options, value) {
    return options.find(item => item.value === value)?.label || value;
  }

  function allChannels() {
    return state.bootstrap?.channels || [];
  }

  function channelByCode(channelCode) {
    return allChannels().find(item => item.channelCode === channelCode) || null;
  }

  function selectedChannel() {
    return channelByCode(state.selectedChannelCode);
  }

  function canUseChannel(channel) {
    return !!(channel?.enabled && channel?.adapterRegistered);
  }

  function canBind(channel) {
    return !!((channel?.supportedBindModes || []).length);
  }

  function canPay(channel) {
    return !!((channel?.supportedPayModes || []).length);
  }

  function canPayout(channel) {
    return !!channel?.supportPayout;
  }

  function canUnbind(channel) {
    return !!channel?.supportUnbind;
  }

  function canRefund(channel) {
    return !!channel?.supportRefund;
  }

  function resetResults() {
    state.cards = [];
    state.verifyResults = [];
    state.bindResults = [];
    state.unbindResults = [];
    state.payResults = [];
    state.payoutResults = [];
    state.refundResults = [];
    state.merchantResults = [];
    state.expandedGroups = {
      merchant: false,
      bind: false,
      payout: false,
      pay: false,
      refund: false,
    };
  }

  async function init(container) {
    const data = await http.get('/test/bootstrap');
    if (!data) {
      container.innerHTML = '<div class="empty">交易测试页面加载失败</div>';
      return;
    }
    state.bootstrap = data;
    if (state.selectedChannelCode && !channelByCode(state.selectedChannelCode)) {
      state.selectedChannelCode = null;
      state.view = 'list';
      resetResults();
    }
    render(container);
  }

  function render(container) {
    if (state.view === 'detail' && selectedChannel()) {
      renderDetail(container);
      return;
    }
    renderList(container);
  }

  function renderList(container) {
    const channels = allChannels();
    if (!channels.length) {
      container.innerHTML = `
        <div class="card">
          <div class="card-header">
            <span class="card-title">交易测试</span>
          </div>
          <div class="card-body">
            <div class="empty">暂无支付通道，请先在通道配置页创建通道。</div>
          </div>
        </div>
      `;
      return;
    }

    container.innerHTML = `
      <div class="card">
        <div class="card-header">
          <span class="card-title">支付通道测试入口</span>
          <div class="ml-auto flex gap-8">
            <button class="btn" onclick="tradeTestPage.refresh()">刷新配置</button>
          </div>
        </div>
        <div class="card-body">
          <div class="panel-desc">所有支付通道均以卡片方式展示，每行三个。点击卡片即可进入该通道的功能测试页面。</div>
          <div class="channel-card-grid">
            ${channels.map(renderChannelCard).join('')}
          </div>
        </div>
      </div>
    `;
  }

  function renderChannelCard(channel) {
    const bindModes = channel.supportedBindModes || [];
    const payModes = channel.supportedPayModes || [];
    const bindModeOptions = state.bootstrap?.bindModes || [];
    const payModeOptions = state.bootstrap?.payModes || [];
    return `
      <button type="button" class="channel-test-card" onclick="tradeTestPage.openForChannel('${escapeHtml(channel.channelCode)}')">
        <div class="channel-test-card__head">
          <div>
            <div class="channel-test-card__title">${escapeHtml(channel.channelName || channel.channelCode)}</div>
            <div class="channel-test-card__code">${escapeHtml(channel.channelCode)}</div>
          </div>
          <span class="tag ${canUseChannel(channel) ? 'tag-success' : 'tag-warning'}">
            ${canUseChannel(channel) ? '可测试' : '需启用'}
          </span>
        </div>
        <div class="channel-test-card__meta">
          <span class="hint-item">Adapter: ${escapeHtml(channel.adapterType || '-')}</span>
          ${enabledTag(channel.enabled)}
          ${channel.adapterRegistered ? '<span class="tag tag-info">已注册</span>' : '<span class="tag tag-warning">未注册</span>'}
        </div>
        <div class="channel-test-card__capability">
          <div><strong>绑卡</strong>${bindModes.length ? bindModes.map(value => escapeHtml(modeLabel(bindModeOptions, value))).join(' / ') : '不支持'}</div>
          <div><strong>解绑</strong>${canUnbind(channel) ? '支持' : '不支持'}</div>
          <div><strong>支付</strong>${payModes.length ? payModes.map(value => escapeHtml(modeLabel(payModeOptions, value))).join(' / ') : '不支持'}</div>
          <div><strong>代付</strong>${canPayout(channel) ? '支持' : '不支持'}</div>
          <div><strong>退款</strong>${canRefund(channel) ? '支持' : '不支持'}</div>
        </div>
        <div class="channel-test-card__footer">
          <span>点击进入功能测试</span>
        </div>
      </button>
    `;
  }

  function renderDetail(container) {
    const channel = selectedChannel();
    if (!channel) {
      state.view = 'list';
      renderList(container);
      return;
    }

    const bindModeOptions = state.bootstrap?.bindModes || [];
    const payModeOptions = state.bootstrap?.payModes || [];
    const paySourceOptions = state.bootstrap?.paySources || [];
    const payoutDefault = state.bootstrap?.payoutChannelCode || '';

    container.innerHTML = `
      <div class="card">
        <div class="card-header">
          <div class="test-page-heading">
            <div class="card-title">功能测试页面</div>
            <div class="test-channel-hero">
              <div class="test-channel-name">${escapeHtml(channel.channelName || channel.channelCode)}</div>
              <div class="test-channel-code">${escapeHtml(channel.channelCode)}</div>
            </div>
          </div>
          <div class="ml-auto flex gap-8">
            <button class="btn" onclick="tradeTestPage.backToList()">返回通道</button>
            <button class="btn" onclick="tradeTestPage.openChannelConfig()">修改配置</button>
            <button class="btn" onclick="tradeTestPage.refresh()">刷新配置</button>
          </div>
        </div>
        <div class="card-body">
          <div class="hint-list">
            ${enabledTag(channel.enabled)}
            ${channel.adapterRegistered ? '<span class="tag tag-info">Adapter 已注册</span>' : '<span class="tag tag-warning">Adapter 未注册</span>'}
            <span class="hint-item">Adapter: ${escapeHtml(channel.adapterType || '-')}</span>
            <span class="hint-item">绑卡: ${canBind(channel) ? bindModeText(channel, bindModeOptions) : '不支持'}</span>
            <span class="hint-item">解绑: ${canUnbind(channel) ? '支持' : '不支持'}</span>
            <span class="hint-item">支付: ${canPay(channel) ? payModeText(channel, payModeOptions) : '不支持'}</span>
            <span class="hint-item">代付: ${canPayout(channel) ? '支持' : '不支持'}</span>
            <span class="hint-item">退款: ${canRefund(channel) ? '支持' : '不支持'}</span>
          </div>
          ${canUseChannel(channel)
            ? ''
            : '<div class="feature-warning">当前通道未启用或适配器未注册，功能模块仍然展示，但提交按钮会被禁用。</div>'}
        </div>
      </div>

      <div class="test-grid">
        ${renderFeatureGroup('merchant', '商户', '余额查询、余额充值、转账、提现', `${renderMerchantPanel(channel)}`)}
        ${renderFeatureGroup('bind', '绑卡', '预绑卡、确认绑卡、查询绑卡结果、解绑、回调通知', `${renderVerifyPanel(channel)}${renderBindPanel(channel, bindModeOptions)}${renderUnbindPanel(channel)}`)}
        ${renderFeatureGroup('payout', '代付', '发起代付、代付结果查询、回调通知', `${renderPayoutPanel(channel, payoutDefault)}`)}
        ${renderFeatureGroup('pay', '支付', '预支付、确认支付、取消支付、查询支付结果、回调通知', `${renderPayPanel(channel, payModeOptions, paySourceOptions)}`)}
        ${renderFeatureGroup('refund', '退款', '发起退款、查询退款结果、回调通知', `${renderRefundPanel(channel)}`)}
      </div>
    `;

    syncCardOptions();
    bindPayoutActions(container);
  }

  function bindPayoutActions(container) {
    const actionMap = {
      'create-payout-card': createPayoutCard,
      'submit-payout': submitPayout,
      'query-payout': queryPayout,
    };
    Object.entries(actionMap).forEach(([action, handler]) => {
      const btn = container.querySelector(`[data-tt-action="${action}"]`);
      if (!btn) return;
      btn.addEventListener('click', event => {
        event.preventDefault();
        runPayoutAction(btn, handler);
      });
    });
  }

  async function runPayoutAction(btn, handler) {
    if (btn.disabled || btn.dataset.loading === 'true') return;
    btn.dataset.loading = 'true';
    btn.disabled = true;
    try {
      await handler();
    } catch (error) {
      console.error('交易测试代付操作失败', error);
      toast(`代付操作失败：${error.message || error}`, 'error');
    } finally {
      btn.dataset.loading = 'false';
      btn.disabled = false;
    }
  }

  function bindModeText(channel, bindModeOptions) {
    return (channel.supportedBindModes || []).map(value => escapeHtml(modeLabel(bindModeOptions, value))).join(' / ');
  }

  function payModeText(channel, payModeOptions) {
    return (channel.supportedPayModes || []).map(value => escapeHtml(modeLabel(payModeOptions, value))).join(' / ');
  }

  function payModeSelectLabel(value, fallbackLabel) {
    if (value === 'DIRECT_PAY') return '直接支付';
    if (value === 'SMS_PAY') return '短信支付';
    if (value === 'WECHAT_PAY') return '微信支付';
    if (value === 'ALIPAY_REDIRECT') return '支付宝支付';
    return fallbackLabel || value;
  }

  function renderCapabilityHint(supported, text) {
    return supported
      ? `<div class="panel-desc">${escapeHtml(text)}</div>`
      : `<div class="panel-desc text-danger">当前通道不支持该功能，模块按要求保留展示。</div>`;
  }

  function renderFeatureGroup(key, title, desc, content) {
    const expanded = !!state.expandedGroups[key];
    return `
      <div class="test-feature-group ${expanded ? 'is-expanded' : ''}" data-test-group="${escapeHtml(key)}">
        <button type="button" class="test-feature-group__header" onclick="tradeTestPage.toggleGroup('${key}')">
          <div>
            <div class="test-feature-group__title">${escapeHtml(title)}</div>
            <div class="test-feature-group__desc">${escapeHtml(desc)}</div>
          </div>
          <span class="test-feature-group__arrow">${expanded ? '收起' : '展开'}</span>
        </button>
        <div class="test-feature-group__body" ${expanded ? '' : 'style="display:none"'}>
          ${content}
        </div>
      </div>
    `;
  }

  function toggleGroup(key) {
    state.expandedGroups[key] = !state.expandedGroups[key];
    const group = document.querySelector(`.test-feature-group[data-test-group="${key}"]`);
    if (!group) return;
    const expanded = !!state.expandedGroups[key];
    group.classList.toggle('is-expanded', expanded);
    const body = group.querySelector('.test-feature-group__body');
    if (body) body.style.display = expanded ? '' : 'none';
    const arrow = group.querySelector('.test-feature-group__arrow');
    if (arrow) arrow.textContent = expanded ? '收起' : '展开';
  }

  async function submitTestRequest(url, payload) {
    const fullUrl = API + url;
    try {
      const res = await fetch(fullUrl, {
        method: 'POST',
        credentials: 'include',
        headers: buildAuthHeaders({
          'Content-Type': 'application/json',
          'Accept': 'application/json',
        }),
        body: JSON.stringify(payload || {}),
      });
      let json = null;
      try {
        json = await res.json();
      } catch (e) {
        json = null;
      }
      const success = res.ok && (json?.code === 0 || json?.code === 200 || json?.code === '0' || json?.code === '200');
      return {
        ok: success,
        message: json?.message || (success ? 'success' : '请求失败'),
        data: json?.data || null,
        raw: json,
      };
    } catch (e) {
      return {
        ok: false,
        message: `网络错误：${e.message}`,
        data: null,
        raw: null,
      };
    }
  }

  function renderVerifyPanel(channel) {
    const supported = canUseChannel(channel) && canBind(channel);
    return `
      <div class="test-panel test-panel-verify">
        <div class="test-panel-header">
          <h3>卡支持验证</h3>
          <span class="test-panel-badge">Verify</span>
        </div>
        ${renderCapabilityHint(supported, `先验证当前通道 ${channel.channelCode} 是否支持该银行卡，再把银行编码带入绑卡测试。`)}
        <div class="form-grid">
          <div class="form-item">
            <label>银行卡号</label>
            <input id="tt-verify-bankCardNo">
          </div>
          <div class="form-item">
            <label>开户行</label>
            <input id="tt-verify-bankName" >
          </div>
          <div class="form-item">
            <label>支行名称</label>
            <input id="tt-verify-bankBranchName" placeholder="选填">
          </div>
          <div class="form-item">
            <label>银行简称</label>
            <input id="tt-verify-bankShortName" placeholder="选填，如 BOC">
          </div>
          <div class="form-item">
            <label>银行编码</label>
            <input id="tt-verify-bankCode" placeholder="验证成功后自动回填">
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn btn-primary" onclick="tradeTestPage.verifyBindCard()" ${supported ? '' : 'disabled'}>验证银行卡支持</button>
        </div>
        <div class="panel-result" id="tt-verify-result">${renderVerifyResultList(state.verifyResults)}</div>
      </div>
    `;
  }

  function renderMerchantPanel(channel) {
    const supported = canUseChannel(channel);
    return `
      <div class="test-panel test-panel-merchant">
        <div class="test-panel-header">
          <h3>商户能力</h3>
          <span class="test-panel-badge">Merchant</span>
        </div>
        ${renderCapabilityHint(supported, `当前通道固定为 ${channel.channelCode}。公共参数走表单，通道私有字段走 extra JSON。`)}
        <div class="form-grid">
          <div class="form-item">
            <label>操作人</label>
            <input id="tt-merchant-operatorUserId" value="trade-test">
          </div>
          <div class="form-item">
            <label>请求IP</label>
            <input id="tt-merchant-clientIp" value="127.0.0.1">
          </div>
          <div class="form-item span2">
            <label>extra JSON</label>
            <textarea id="tt-merchant-extra" placeholder='{"key":"value"}'>{}</textarea>
          </div>
        </div>
        <div class="divider"></div>
        <div class="form-grid">
          <div class="form-item">
            <label>余额查询</label>
            <div class="helper-text">查询当前通道商户余额</div>
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn btn-primary" onclick="tradeTestPage.queryMerchantBalance()" ${supported ? '' : 'disabled'}>查询余额</button>
        </div>
        <div class="divider"></div>
        <div class="form-grid">
          <div class="form-item">
            <label>商户信息查询</label>
            <div class="helper-text">查询当前通道商户信息和余额（同时返回）</div>
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn btn-primary" onclick="tradeTestPage.queryMerchantInfo()" ${supported ? '' : 'disabled'}>查询商户信息</button>
        </div>
        <div class="divider"></div>
        <div class="form-grid">
          <div class="form-item">
            <label>充值请求号</label>
            <div class="input-action-row">
              <input id="tt-merchant-recharge-requestNo" value="${escapeHtml(randomToken('MR'))}">
              <button type="button" class="btn btn-sm" onclick="tradeTestPage.fillRandom('tt-merchant-recharge-requestNo','MR')">生成</button>
            </div>
          </div>
          <div class="form-item">
            <label>充值金额（分）</label>
            <input id="tt-merchant-recharge-amount" value="100">
          </div>
          <div class="form-item">
            <label>充值账户号</label>
            <input id="tt-merchant-recharge-accountNo" placeholder="选填">
          </div>
          <div class="form-item">
            <label>充值账户名</label>
            <input id="tt-merchant-recharge-accountName" placeholder="选填">
          </div>
          <div class="form-item">
            <label>充值银行卡号</label>
            <input id="tt-merchant-recharge-bankCardNo" placeholder="选填">
          </div>
          <div class="form-item">
            <label>开户行</label>
            <input id="tt-merchant-recharge-bankName" placeholder="选填">
          </div>
          <div class="form-item">
            <label>银行编码</label>
            <input id="tt-merchant-recharge-bankCode" placeholder="选填">
          </div>
          <div class="form-item">
            <label>联行号</label>
            <input id="tt-merchant-recharge-bankCnaps" placeholder="选填">
          </div>
          <div class="form-item span2">
            <label>备注</label>
            <input id="tt-merchant-recharge-remark" placeholder="选填">
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn" onclick="tradeTestPage.submitMerchantRecharge()" ${supported ? '' : 'disabled'}>余额充值</button>
        </div>
        <div class="divider"></div>
        <div class="form-grid">
          <div class="form-item">
            <label>转账请求号</label>
            <div class="input-action-row">
              <input id="tt-merchant-transfer-requestNo" value="${escapeHtml(randomToken('MT'))}">
              <button type="button" class="btn btn-sm" onclick="tradeTestPage.fillRandom('tt-merchant-transfer-requestNo','MT')">生成</button>
            </div>
          </div>
          <div class="form-item">
            <label>转账金额（分）</label>
            <input id="tt-merchant-transfer-amount" value="100">
          </div>
          <div class="form-item">
            <label>目标商户号</label>
            <input id="tt-merchant-transfer-targetMerchantId" placeholder="选填">
          </div>
          <div class="form-item">
            <label>目标账户号</label>
            <input id="tt-merchant-transfer-targetAccountNo" placeholder="选填">
          </div>
          <div class="form-item">
            <label>目标账户名</label>
            <input id="tt-merchant-transfer-targetAccountName" placeholder="选填">
          </div>
          <div class="form-item">
            <label>收款银行卡号</label>
            <input id="tt-merchant-transfer-bankCardNo" placeholder="选填">
          </div>
          <div class="form-item">
            <label>开户行</label>
            <input id="tt-merchant-transfer-bankName" placeholder="选填">
          </div>
          <div class="form-item">
            <label>银行编码</label>
            <input id="tt-merchant-transfer-bankCode" placeholder="选填">
          </div>
          <div class="form-item">
            <label>联行号</label>
            <input id="tt-merchant-transfer-bankCnaps" placeholder="选填">
          </div>
          <div class="form-item">
            <label>手机号</label>
            <input id="tt-merchant-transfer-mobile" placeholder="选填">
          </div>
          <div class="form-item">
            <label>身份证号</label>
            <input id="tt-merchant-transfer-idCardNo" placeholder="选填">
          </div>
          <div class="form-item span2">
            <label>备注</label>
            <input id="tt-merchant-transfer-remark" placeholder="选填">
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn" onclick="tradeTestPage.submitMerchantTransfer()" ${supported ? '' : 'disabled'}>转账</button>
        </div>
        <div class="divider"></div>
        <div class="form-grid">
          <div class="form-item">
            <label>提现请求号</label>
            <div class="input-action-row">
              <input id="tt-merchant-withdraw-requestNo" value="${escapeHtml(randomToken('MW'))}">
              <button type="button" class="btn btn-sm" onclick="tradeTestPage.fillRandom('tt-merchant-withdraw-requestNo','MW')">生成</button>
            </div>
          </div>
          <div class="form-item">
            <label>提现金额（分）</label>
            <input id="tt-merchant-withdraw-amount" value="100">
          </div>
          <div class="form-item">
            <label>提现银行卡号</label>
            <input id="tt-merchant-withdraw-bankCardNo" placeholder="选填">
          </div>
          <div class="form-item">
            <label>开户行</label>
            <input id="tt-merchant-withdraw-bankName" placeholder="选填">
          </div>
          <div class="form-item">
            <label>银行编码</label>
            <input id="tt-merchant-withdraw-bankCode" placeholder="选填">
          </div>
          <div class="form-item">
            <label>联行号</label>
            <input id="tt-merchant-withdraw-bankCnaps" placeholder="选填">
          </div>
          <div class="form-item">
            <label>账户名</label>
            <input id="tt-merchant-withdraw-accountName" placeholder="选填">
          </div>
          <div class="form-item">
            <label>手机号</label>
            <input id="tt-merchant-withdraw-mobile" placeholder="选填">
          </div>
          <div class="form-item">
            <label>身份证号</label>
            <input id="tt-merchant-withdraw-idCardNo" placeholder="选填">
          </div>
          <div class="form-item span2">
            <label>备注</label>
            <input id="tt-merchant-withdraw-remark" placeholder="选填">
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn" onclick="tradeTestPage.submitMerchantWithdraw()" ${supported ? '' : 'disabled'}>提现</button>
        </div>
        <div class="divider"></div>
        <div class="panel-desc">商户注册：提交注册信息开通通道商户账号。</div>
        <div class="form-grid">
          <div class="form-item">
            <label>商户名称</label>
            <input id="tt-merchant-reg-name">
          </div>
          <div class="form-item">
            <label>商户简称</label>
            <input id="tt-merchant-reg-shortName">
          </div>
          <div class="form-item">
            <label>商户类型</label>
            <input id="tt-merchant-reg-type" placeholder="企业/个体工商户/个人">
          </div>
          <div class="form-item">
            <label>信用代码</label>
            <input id="tt-merchant-reg-creditCode">
          </div>
          <div class="form-item">
            <label>经营地址</label>
            <input id="tt-merchant-reg-address">
          </div>
          <div class="form-item">
            <label>法人姓名</label>
            <input id="tt-merchant-reg-legalName">
          </div>
          <div class="form-item">
            <label>证件类型</label>
            <input id="tt-merchant-reg-legalCardType" placeholder="身份证">
          </div>
          <div class="form-item">
            <label>证件号码</label>
            <input id="tt-merchant-reg-legalCardId">
          </div>
          <div class="form-item">
            <label>法人手机号</label>
            <input id="tt-merchant-reg-legalMobile">
          </div>
          <div class="form-item">
            <label>法人邮箱</label>
            <input id="tt-merchant-reg-legalEmail" placeholder="选填">
          </div>
          <div class="form-item">
            <label>联系人姓名</label>
            <input id="tt-merchant-reg-contactName" placeholder="选填">
          </div>
          <div class="form-item">
            <label>联系人手机号</label>
            <input id="tt-merchant-reg-contactMobile" placeholder="选填">
          </div>
          <div class="form-item">
            <label>结算账户类型</label>
            <input id="tt-merchant-reg-accountType" placeholder="对公/对私">
          </div>
          <div class="form-item">
            <label>开户名称</label>
            <input id="tt-merchant-reg-accountName">
          </div>
          <div class="form-item">
            <label>银行账号</label>
            <input id="tt-merchant-reg-accountNo">
          </div>
          <div class="form-item">
            <label>开户银行</label>
            <input id="tt-merchant-reg-bankName">
          </div>
          <div class="form-item">
            <label>银行编码</label>
            <input id="tt-merchant-reg-bankCode">
          </div>
          <div class="form-item">
            <label>支行名称</label>
            <input id="tt-merchant-reg-bankBranchName" placeholder="选填">
          </div>
          <div class="form-item">
            <label>省编码</label>
            <input id="tt-merchant-reg-bankProvinceId" placeholder="选填">
          </div>
          <div class="form-item">
            <label>市编码</label>
            <input id="tt-merchant-reg-bankCityId" placeholder="选填">
          </div>
          <div class="form-item">
            <label>行业编码</label>
            <input id="tt-merchant-reg-industryCode" placeholder="选填">
          </div>
          <div class="form-item">
            <label>结算周期</label>
            <input id="tt-merchant-reg-settleCycle" placeholder="T+1">
          </div>
          <div class="form-item">
            <label>支付费率</label>
            <input id="tt-merchant-reg-payRate" placeholder="选填，如 0.005">
          </div>
          <div class="form-item">
            <label>代付费率</label>
            <input id="tt-merchant-reg-withdrawRate" placeholder="选填，如 0.003">
          </div>
          <div class="form-item span2">
            <label>平台类型</label>
            <input id="tt-merchant-reg-platformType" placeholder="小程序/公众号/APP/PC网站/H5">
          </div>
          <div class="form-item span2">
            <label>异步通知地址</label>
            <input id="tt-merchant-reg-notifyUrl" placeholder="选填">
          </div>
          <div class="form-item span2">
            <label>客服电话</label>
            <input id="tt-merchant-reg-servicePhone" placeholder="选填">
          </div>
          <div class="form-item span2">
            <label>商品/服务描述</label>
            <input id="tt-merchant-reg-productDescription" placeholder="选填">
          </div>
          <div class="form-item span2">
            <label>拓展参数 extra JSON</label>
            <textarea id="tt-merchant-reg-extra" placeholder='{"key":"value"}'>{}</textarea>
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn btn-primary" onclick="tradeTestPage.submitMerchantRegister()" ${supported ? '' : 'disabled'}>商户注册</button>
        </div>
        <div class="panel-result" id="tt-merchant-result">${renderResultList('merchant', state.merchantResults, '尚未发起商户测试')}</div>
      </div>
    `;
  }

  function renderBindPanel(channel, bindModeOptions) {
    const supported = canUseChannel(channel) && canBind(channel);
    return `
      <div class="test-panel test-panel-bind">
        <div class="test-panel-header">
          <h3>绑卡</h3>
          <span class="test-panel-badge">Bind</span>
        </div>
        ${renderCapabilityHint(supported, `当前测试通道固定为 ${channel.channelCode}，支持模式：${bindModeText(channel, bindModeOptions)}`)}
        <div class="form-grid">
          <div class="form-item">
            <label>绑卡订单号</label>
            <div class="input-action-row">
              <input id="tt-bind-bindOrderNo" value="${escapeHtml(randomToken('BIND'))}">
              <button type="button" class="btn btn-sm" onclick="tradeTestPage.fillRandom('tt-bind-bindOrderNo','BIND')">生成</button>
            </div>
          </div>
          <div class="form-item">
            <label>业务单号</label>
            <div class="input-action-row">
              <input id="tt-bind-bizOrderNo" value="${escapeHtml(randomToken('BIZBIND'))}">
              <button type="button" class="btn btn-sm" onclick="tradeTestPage.fillRandom('tt-bind-bizOrderNo','BIZBIND')">生成</button>
            </div>
          </div>
          <div class="form-item">
            <label>用户ID</label>
            <input id="tt-bind-userId" value="10001">
          </div>
          <div class="form-item">
            <label>绑卡组号</label>
            <input id="tt-bind-groupNo" placeholder="请先创建绑卡组">
          </div>
          <div class="form-item">
            <label>绑卡模式</label>
            <select id="tt-bind-bindMode" ${supported ? '' : 'disabled'}>
              ${canBind(channel)
                ? channel.supportedBindModes.map(value => `<option value="${escapeHtml(value)}">${escapeHtml(modeLabel(bindModeOptions, value))}</option>`).join('')
                : '<option value="">当前通道不支持绑卡</option>'}
            </select>
          </div>
          <div class="form-item">
            <label>卡类型</label>
            <input id="tt-bind-cardType" value="DEBIT">
          </div>
          <div class="form-item">
            <label>银行卡号</label>
            <input id="tt-bind-bankCardNo" >
          </div>
          <div class="form-item">
            <label>开户行</label>
            <input id="tt-bind-bankName" >
          </div>
          <div class="form-item">
            <label>支行名称</label>
            <input id="tt-bind-bankBranchName" placeholder="选填">
          </div>
          <div class="form-item">
            <label>银行简称</label>
            <input id="tt-bind-bankShortName" placeholder="如 BOC">
          </div>
          <div class="form-item">
            <label>银行编码</label>
            <div class="input-action-row">
              <input id="tt-bind-bankCnaps" placeholder="请先验证银行卡支持">
              <button type="button" class="btn btn-sm" onclick="tradeTestPage.verifyBindCard()">验证</button>
            </div>
          </div>
          <div class="form-item">
            <label>持卡人</label>
            <input id="tt-bind-userName">
          </div>
          <div class="form-item">
            <label>手机号</label>
            <input id="tt-bind-mobile" >
          </div>
          <div class="form-item">
            <label>身份证号</label>
            <input id="tt-bind-idCardNo" >
          </div>
          <div class="form-item">
            <label>请求IP</label>
            <input id="tt-bind-clientIp" value="127.0.0.1" placeholder="必填，如 127.0.0.1">
          </div>
          <div class="form-item span2">
            <label>extra JSON</label>
            <textarea id="tt-bind-extra" placeholder='{"key":"value"}'>{}</textarea>
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn" onclick="tradeTestPage.createBindGroup()" ${supported ? '' : 'disabled'}>创建绑卡组</button>
          <button class="btn" onclick="tradeTestPage.queryBindGroup()" ${supported ? '' : 'disabled'}>查询绑卡组</button>
        </div>
        <div class="panel-actions">
          <button class="btn btn-primary" onclick="tradeTestPage.submitBind()" ${supported ? '' : 'disabled'}>发起绑卡</button>
        </div>
        <div class="divider"></div>
        <div class="form-grid">
          <div class="form-item">
            <label>绑卡订单号</label>
            <input id="tt-bind-confirm-orderNo" placeholder="发起后自动回填">
          </div>
          <div class="form-item">
            <label>短信验证码</label>
            <input id="tt-bind-smsCode" value="123456">
          </div>
          <div class="form-item">
            <label>打款金额(分)</label>
            <input id="tt-bind-amount" placeholder="企业小额打款验证时填写">
          </div>
          <div class="form-item">
            <label>验证方式</label>
            <input id="tt-bind-verifyWay" placeholder="默认短信10，打款20">
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn" onclick="tradeTestPage.confirmBind()" ${supported ? '' : 'disabled'}>确认绑卡</button>
        </div>
        <div class="divider"></div>
        <div class="form-grid">
          <div class="form-item">
            <label>查询绑卡订单号</label>
            <input id="tt-bind-query-orderNo" placeholder="发起后自动回填">
          </div>
          <div class="form-item">
            <label>用户ID</label>
            <input id="tt-bind-query-userId" value="10001">
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn" onclick="tradeTestPage.queryBind()" ${supported ? '' : 'disabled'}>查询绑卡结果</button>
        </div>
        ${renderCallbackPanel('bind', '绑卡回调通知')}
        <div class="panel-result" id="tt-bind-result">${renderResultList('bind', state.bindResults, '尚未发起绑卡测试')}</div>
      </div>
    `;
  }

  function renderUnbindPanel(channel) {
    const supported = canUseChannel(channel) && canUnbind(channel);
    return `
      <div class="test-panel test-panel-unbind">
        <div class="test-panel-header">
          <h3>解绑</h3>
          <span class="test-panel-badge">Unbind</span>
        </div>
        ${renderCapabilityHint(supported, `解绑固定使用当前通道 ${channel.channelCode} 的已绑卡记录，请先加载该用户在当前通道下的卡列表。`)}
        <div class="form-grid">
          <div class="form-item">
            <label>用户ID</label>
            <input id="tt-unbind-userId" value="10001">
          </div>
          <div class="form-item span2">
            <label>已绑卡</label>
            <div class="input-action-row">
              <select id="tt-unbind-userCardId">
                <option value="">请先加载已绑卡</option>
              </select>
              <button type="button" class="btn btn-sm" onclick="tradeTestPage.loadCardsForUnbind()" ${supported ? '' : 'disabled'}>加载已绑卡</button>
            </div>
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn btn-primary" onclick="tradeTestPage.submitUnbind()" ${supported ? '' : 'disabled'}>发起解绑</button>
        </div>
        <div class="panel-result" id="tt-unbind-result">${renderResultList('unbind', state.unbindResults, '尚未发起解绑测试')}</div>
      </div>
    `;
  }

  function renderPayoutPanel(channel, payoutDefault) {
    const supported = canUseChannel(channel) && canPayout(channel);
    const defaultText = payoutDefault === channel.channelCode
      ? '该通道也是当前全局代付通道。'
      : '该通道不是当前全局代付通道，但可以按通道定向测试。';
    return `
      <div class="test-panel test-panel-payout">
        <div class="test-panel-header">
          <h3>代付</h3>
          <span class="test-panel-badge">Payout</span>
        </div>
        ${renderCapabilityHint(supported, `代付固定使用当前通道 ${channel.channelCode}。${defaultText}`)}
        <div class="form-grid">
          <div class="form-item">
            <label>用户ID</label>
            <input id="tt-payout-userId" value="10001">
          </div>
          <div class="form-item">
            <label>业务订单号</label>
            <div class="input-action-row">
              <input id="tt-payout-bizOrderNo" value="${escapeHtml(randomToken('PO'))}">
              <button type="button" class="btn btn-sm" onclick="tradeTestPage.fillRandom('tt-payout-bizOrderNo','PO')">生成</button>
            </div>
          </div>
          <div class="form-item">
            <label>代付金额（分）</label>
            <input id="tt-payout-amount" value="100">
          </div>
          <div class="form-item">
            <label>绑卡记录ID</label>
            <input id="tt-payout-userCardId" placeholder="可手填已有绑卡记录ID，或先添加打款银行卡">
          </div>
          <div class="form-item">
            <label>银行卡号</label>
            <input id="tt-payout-bankCardNo">
          </div>
          <div class="form-item">
            <label>开户行</label>
            <input id="tt-payout-bankName">
          </div>
          <div class="form-item">
            <label>银行卡code</label>
            <input id="tt-payout-bankCardCode" placeholder="选填">
          </div>
          <div class="form-item">
            <label>银行code</label>
            <input id="tt-payout-bankCode" placeholder="选填">
          </div>
          <div class="form-item">
            <label>银联行号</label>
            <input id="tt-payout-bankCnaps" placeholder="选填">
          </div>
          <div class="form-item">
            <label>打款人姓名</label>
            <input id="tt-payout-userName">
          </div>
          <div class="form-item">
            <label>打款人手机号</label>
            <input id="tt-payout-mobile">
          </div>
          <div class="form-item">
            <label>打款人身份证号</label>
            <input id="tt-payout-idCardNo">
          </div>
        </div>
        <div class="panel-actions">
          <button type="button" class="btn" data-tt-action="create-payout-card" ${supported ? '' : 'disabled'}>添加打款银行卡</button>
          <button type="button" class="btn btn-primary" data-tt-action="submit-payout" ${supported ? '' : 'disabled'}>发起代付</button>
        </div>
        <div class="divider"></div>
        <div class="form-grid">
          <div class="form-item span2">
            <label>代付单号</label>
            <input id="tt-payout-query-payoutNo" placeholder="发起后自动回填">
          </div>
        </div>
        <div class="panel-actions">
          <button type="button" class="btn" data-tt-action="query-payout" ${supported ? '' : 'disabled'}>查询代付结果</button>
        </div>
        ${renderCallbackPanel('payout', '代付回调通知')}
        <div class="panel-result" id="tt-payout-result">${renderResultList('payout', state.payoutResults, '尚未发起代付测试')}</div>
      </div>
    `;
  }

  function renderPayPanel(channel, payModeOptions, paySourceOptions) {
    const supported = canUseChannel(channel) && canPay(channel);
    const supportedPayModes = channel.supportedPayModes || [];
    return `
      <div class="test-panel test-panel-pay">
        <div class="test-panel-header">
          <h3>支付</h3>
          <span class="test-panel-badge">Pay</span>
        </div>
        ${renderCapabilityHint(supported, `支付默认走当前通道 ${channel.channelCode}。可手动选择短信支付、直接支付、微信支付、支付宝支付；不选择时按当前逻辑自动路由，默认优先直接支付。`)}
        <div class="form-grid">
          <div class="form-item">
            <label>业务订单号</label>
            <div class="input-action-row">
              <input id="tt-pay-bizOrderNo" value="${escapeHtml(randomToken('PAY'))}">
              <button type="button" class="btn btn-sm" onclick="tradeTestPage.fillRandom('tt-pay-bizOrderNo','PAY')">生成</button>
            </div>
          </div>
          <div class="form-item">
            <label>账单号</label>
            <div class="input-action-row">
              <input id="tt-pay-bizBillNo" value="${escapeHtml(randomToken('BILL'))}">
              <button type="button" class="btn btn-sm" onclick="tradeTestPage.fillRandom('tt-pay-bizBillNo','BILL')">生成</button>
            </div>
          </div>
          <div class="form-item">
            <label>用户ID</label>
            <input id="tt-pay-userId" value="10001">
          </div>
          <div class="form-item">
            <label>账单类型</label>
            <input id="tt-pay-billType" placeholder="选填，如 WATER_FEE">
          </div>
          <div class="form-item">
            <label>支付方式</label>
            <select id="tt-pay-payMode" ${supported ? '' : 'disabled'}>
              <option value="">自动选择（默认直接支付）</option>
              ${supportedPayModes.length
                ? supportedPayModes.map(value => {
                    const option = payModeOptions.find(item => item.value === value);
                    return `<option value="${escapeHtml(value)}">${escapeHtml(payModeSelectLabel(value, option?.label))}</option>`;
                  }).join('')
                : '<option value="" disabled>当前通道不支持支付</option>'}
            </select>
          </div>
          <div class="form-item">
            <label>支付金额（分）</label>
            <input id="tt-pay-amount" value="100">
          </div>
          <div class="form-item">
            <label>商品标题</label>
            <input id="tt-pay-subject" value="管理后台支付测试">
          </div>
          <div class="form-item">
            <label>操作人</label>
            <input id="tt-pay-operatorUserId" placeholder="记录调用接口的人">
          </div>
          <div class="form-item">
            <label>支付来源</label>
            <select id="tt-pay-paySource">
              ${paySourceOptions.map(item => `<option value="${escapeHtml(item.value)}">${escapeHtml(item.label)}</option>`).join('')}
            </select>
          </div>
          <div class="form-item span2">
            <label>备注</label>
            <input id="tt-pay-remark" placeholder="选填">
          </div>
          <div class="form-item span2">
            <label>已绑卡</label>
            <div class="input-action-row">
              <select id="tt-pay-userCardId">
                <option value="">请先加载已绑卡</option>
              </select>
              <button type="button" class="btn btn-sm" onclick="tradeTestPage.loadCards()" ${canUseChannel(channel) ? '' : 'disabled'}>加载已绑卡</button>
            </div>
          </div>
          <div class="form-item span2">
            <label>回调地址</label>
            <input id="tt-pay-notifyUrl" value="https://ansudah5.njskwl.cn">
          </div>
          <div class="form-item span2">
            <label>环境开关</label>
            <div class="checkbox-row">
              <!--<label><input type="checkbox" id="tt-pay-wechatEnv"> 微信环境</label>
              <label><input type="checkbox" id="tt-pay-alipayEnv"> 支付宝环境</label>
              <label><input type="checkbox" id="tt-pay-quickPayEnabled"> 已开通快捷支付</label>-->
              <label><input type="checkbox" id="tt-pay-forceDeduct"> 强制扣款</label>
            </div>
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn btn-primary" onclick="tradeTestPage.submitPay()" ${supported ? '' : 'disabled'}>发起支付</button>
        </div>
        <div class="divider"></div>
        <div class="form-grid">
          <div class="form-item">
            <label>支付单号</label>
            <input id="tt-pay-confirm-payNo" placeholder="发起后自动回填">
          </div>
          <div class="form-item">
            <label>短信验证码</label>
            <input id="tt-pay-smsCode" value="123456">
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn" onclick="tradeTestPage.confirmPay()" ${supported ? '' : 'disabled'}>确认支付</button>
        </div>
        <div class="divider"></div>
        <div class="form-grid">
          <div class="form-item">
            <label>支付单号</label>
            <input id="tt-pay-query-payNo" placeholder="发起后自动回填">
          </div>
          <div class="form-item">
            <label>用户ID</label>
            <input id="tt-pay-query-userId" value="10001">
          </div>
          <div class="form-item span2">
            <label>取消原因</label>
            <input id="tt-pay-cancel-reason" value="管理后台取消支付测试">
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn" onclick="tradeTestPage.queryPay()" ${supported ? '' : 'disabled'}>查询支付结果</button>
          <button class="btn btn-warning" onclick="tradeTestPage.cancelPay()" ${supported ? '' : 'disabled'}>取消支付</button>
        </div>
        ${renderCallbackPanel('pay', '支付回调通知')}
        <div class="panel-result" id="tt-pay-result">${renderResultList('pay', state.payResults, '尚未发起支付测试')}</div>
      </div>
    `;
  }

  function renderRefundPanel(channel) {
    const supported = canUseChannel(channel) && canRefund(channel);
    return `
      <div class="test-panel test-panel-refund">
        <div class="test-panel-header">
          <h3>退款</h3>
          <span class="test-panel-badge">Refund</span>
        </div>
        ${renderCapabilityHint(supported, `退款固定按当前通道 ${channel.channelCode} 对应的支付单发起。支付成功后会自动把 payNo 带到这里。`)}
        <div class="form-grid">
          <div class="form-item">
            <label>支付单号</label>
            <input id="tt-refund-payNo" placeholder="请输入 payNo">
          </div>
          <div class="form-item">
            <label>退款金额（分）</label>
            <input id="tt-refund-amount" value="100">
          </div>
          <div class="form-item span2">
            <label>退款原因</label>
            <input id="tt-refund-reason" value="管理后台退款测试">
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn btn-primary" onclick="tradeTestPage.submitRefund()" ${supported ? '' : 'disabled'}>发起退款</button>
        </div>
        <div class="divider"></div>
        <div class="form-grid">
          <div class="form-item span2">
            <label>退款单号</label>
            <input id="tt-refund-query-refundNo" placeholder="发起后自动回填">
          </div>
        </div>
        <div class="panel-actions">
          <button class="btn" onclick="tradeTestPage.queryRefund()" ${supported ? '' : 'disabled'}>查询退款结果</button>
        </div>
        ${renderCallbackPanel('refund', '退款回调通知')}
        <div class="panel-result" id="tt-refund-result">${renderResultList('refund', state.refundResults, '尚未发起退款测试')}</div>
      </div>
    `;
  }

  function renderCallbackPanel(section, title) {
    return `
      <div class="divider"></div>
      <div class="form-grid">
        <div class="form-item span2">
          <label>${escapeHtml(title)} POST Body JSON</label>
          <textarea id="tt-${section}-callback-body" placeholder="请手动填写通道回调 JSON 内容">{}</textarea>
        </div>
      </div>
      <div class="panel-actions">
        <button class="btn" onclick="tradeTestPage.submitCallback('${section}')">提交回调通知</button>
      </div>
    `;
  }

  function renderResultList(section, results, emptyText) {
    if (!results || !results.length) {
      return `<div class="helper-text">${escapeHtml(emptyText)}</div>`;
    }
    const normalResults = results.filter(item => item.type !== 'fallback' && item.record);
    const fallbackResults = results.filter(item => item.type === 'fallback');
    const content = [];
    if (normalResults.length) {
      content.push(renderResultTable(section, normalResults));
    }
    if (fallbackResults.length) {
      content.push(fallbackResults.map(renderFallbackResult).join(''));
    }
    return `<div class="result-history-list">${content.join('')}</div>`;
  }

  function renderResultTable(section, results) {
    const config = getResultTableConfig(section);
    if (!config) {
      return results.map(renderFallbackResult).join('');
    }
    return `
      <div class="table-wrap">
        <table class="compact-table">
          <thead>
            <tr>${config.columns.map(column => `<th>${escapeHtml(column.label)}</th>`).join('')}</tr>
          </thead>
          <tbody>
            ${results.map(result => renderResultRow(config, result)).join('')}
          </tbody>
        </table>
      </div>
    `;
  }

  function getResultTableConfig(section) {
    const bindModeOptions = state.bootstrap?.bindModes || [];
    const payModeOptions = state.bootstrap?.payModes || [];
    const paySourceOptions = state.bootstrap?.paySources || [];
    const getBindModeLabel = value => modeLabel(bindModeOptions, value);
    const getPayModeLabel = value => modeLabel(payModeOptions, value);
    const getPaySourceLabel = value => modeLabel(paySourceOptions, value);
    const configs = {
      bind: {
        columns: [
          { label: '绑卡单号', render: result => `<span class="fw-500">${escapeHtml(result.record.bindOrderNo || '-')}</span>` },
          { label: '流程组ID', render: result => fmtEmpty(result.record.groupNo) },
          { label: '通道', render: result => fmtEmpty(result.record.channelCode) },
          { label: '绑卡模式', render: result => escapeHtml(getBindModeLabel(result.record.bindMode)) },
          { label: '状态', render: result => statusTag(result.record.status || '-') },
          { label: '三方流水', render: result => fmtEmpty(result.record.channelTraceNo) },
          { label: '创建时间', render: result => fmtTime(result.record.createdAt) },
          { label: '操作', render: result => renderDetailButton(result) },
        ],
      },
      pay: {
        columns: [
          { label: '支付流水号', render: result => `<span class="fw-500">${escapeHtml(result.record.payNo || '-')}</span>` },
          { label: '业务单号', render: result => fmtEmpty(result.record.bizOrderNo) },
          { label: '金额', render: result => fmtAmount(result.record.thisAmount) },
          { label: '通道', render: result => fmtEmpty(result.record.channelCode) },
          { label: '支付模式', render: result => escapeHtml(getPayModeLabel(result.record.payMode)) },
          { label: '支付来源', render: result => escapeHtml(getPaySourceLabel(result.record.paySource)) },
          { label: '状态', render: result => statusTag(result.record.status || '-') },
          { label: '三方流水', render: result => fmtEmpty(result.record.channelTraceNo) },
          { label: '创建时间', render: result => fmtTime(result.record.createdAt) },
          { label: '操作', render: result => renderDetailButton(result) },
        ],
      },
      payout: {
        columns: [
          { label: '代付单号', render: result => `<span class="fw-500">${escapeHtml(result.record.payoutNo || '-')}</span>` },
          { label: '业务订单号', render: result => fmtEmpty(result.record.bizOrderNo) },
          { label: '尝试序号', render: result => fmtEmpty(result.record.attemptNo) },
          { label: '金额', render: result => fmtAmount(result.record.amount) },
          { label: '通道', render: result => fmtEmpty(result.record.channelCode) },
          { label: '状态', render: result => statusTag(result.record.status || '-') },
          { label: '三方流水', render: result => fmtEmpty(result.record.channelTraceNo) },
          { label: '创建时间', render: result => fmtTime(result.record.createdAt) },
          { label: '操作', render: result => renderDetailButton(result) },
        ],
      },
      refund: {
        columns: [
          { label: '退款单号', render: result => `<span class="fw-500">${escapeHtml(result.record.refundNo || '-')}</span>` },
          { label: '支付流水号', render: result => fmtEmpty(result.record.payNo) },
          { label: '退款金额', render: result => fmtAmount(result.record.refundAmount) },
          { label: '通道', render: result => fmtEmpty(result.record.channelCode) },
          { label: '状态', render: result => statusTag(result.record.status || '-') },
          { label: '三方流水', render: result => fmtEmpty(result.record.channelTraceNo) },
          { label: '创建时间', render: result => fmtTime(result.record.createdAt) },
          { label: '操作', render: result => renderDetailButton(result) },
        ],
      },
    };
    return configs[section] || null;
  }

  function renderResultRow(config, result) {
    return `
      <tr>
        ${config.columns.map(column => `<td>${column.render(result)}</td>`).join('')}
      </tr>
    `;
  }

  function renderDetailButton(result) {
    return `<button class="btn btn-sm" onclick="tradeTestPage.openRecordDetail('${result.type}', '${escapeHtml(result.bizNo || '')}')">详情</button>`;
  }

  function renderFallbackResult(result) {
    return `
      <div class="result-summary-card">
        ${Array.isArray(result.summary) && result.summary.length ? `
          <div class="result-summary-grid">
            ${result.summary.map(item => `
              <div>
                <span class="helper-text">${escapeHtml(item.label || '-')}</span>
                <div>${item.html || escapeHtml(item.value || '-')}</div>
              </div>
            `).join('')}
          </div>
        ` : ''}
        <div class="helper-text">${escapeHtml(result.message || '请求已完成')}</div>
      </div>
    `;
  }

  function renderVerifyResultList(results) {
    if (!results || !results.length) {
      return '<div class="helper-text">尚未执行卡支持验证</div>';
    }
    return results.map(renderVerifyResultCard).join('');
  }

  function renderVerifyResultCard(result) {
    const supported = !!result?.supported;
    return `
      <div class="result-summary-card">
        <div class="result-summary-grid">
          <div><span class="helper-text">通道</span><div>${escapeHtml(result.channelCode || '-')}</div></div>
          <div><span class="helper-text">验证结果</span><div>${supported ? '<span class="tag tag-success">支持</span>' : '<span class="tag tag-warning">不支持</span>'}</div></div>
          <div><span class="helper-text">银行编码</span><div>${escapeHtml(result.bankCode || '-')}</div></div>
          <div><span class="helper-text">银行名称</span><div>${escapeHtml(result.bankName || '-')}</div></div>
          <div><span class="helper-text">支行名称</span><div>${escapeHtml(result.bankBranchName || '-')}</div></div>
          <div><span class="helper-text">银行简称</span><div>${escapeHtml(result.bankShortName || '-')}</div></div>
          <div><span class="helper-text">来源</span><div>${escapeHtml(result.source || '-')}</div></div>
        </div>
        <div class="helper-text">${escapeHtml(result.message || '银行卡支持验证已完成')}</div>
      </div>
    `;
  }

  function pushResult(section, result) {
    if (section === 'verify') state.verifyResults.unshift(result);
    if (section === 'bind') state.bindResults.unshift(result);
    if (section === 'unbind') state.unbindResults.unshift(result);
    if (section === 'pay') state.payResults.unshift(result);
    if (section === 'payout') state.payoutResults.unshift(result);
    if (section === 'refund') state.refundResults.unshift(result);
    if (section === 'merchant') state.merchantResults.unshift(result);
    const box = document.getElementById(`tt-${section}-result`);
    if (!box) return;
    const mapping = {
      verify: state.verifyResults,
      bind: state.bindResults,
      unbind: state.unbindResults,
      pay: state.payResults,
      payout: state.payoutResults,
      refund: state.refundResults,
      merchant: state.merchantResults,
    };
    box.innerHTML = section === 'verify'
      ? renderVerifyResultList(mapping[section])
      : renderResultList(section, mapping[section], '暂无结果');
  }

  async function ensureRecordPagesReady() {
    const tasks = [];
    if (typeof brPage !== 'undefined' && typeof brPage.init === 'function') tasks.push(brPage.init());
    if (typeof prPage !== 'undefined' && typeof prPage.init === 'function') tasks.push(prPage.init());
    if (typeof poPage !== 'undefined' && typeof poPage.init === 'function') tasks.push(poPage.init());
    if (typeof roPage !== 'undefined' && typeof roPage.init === 'function') tasks.push(roPage.init());
    if (typeof opPage !== 'undefined' && typeof opPage.ensureMeta === 'function') tasks.push(opPage.ensureMeta());
    await Promise.all(tasks);
  }

  async function fetchRecordByDetailOrPage(detailUrl, pageUrl, keyName, keyValue, extraParams) {
    if (!keyValue) return null;
    const detail = await http.get(detailUrl);
    if (detail) return detail;
    const pageResult = await http.get(pageUrl, {
      page: 1,
      pageSize: 1,
      [keyName]: keyValue,
      ...(extraParams || {}),
    });
    return pageResult?.records?.[0] || null;
  }

  async function queryBindRecordByGroup(groupNo, channelCode) {
    if (!groupNo) return null;
    const batchDetail = await http.get(`/bind/group-flow/${groupNo}`);
    const bindOrders = batchDetail?.bindOrders || [];
    if (!bindOrders.length) return null;
    const sameChannelOrders = channelCode
      ? bindOrders.filter(item => item.channelCode === channelCode)
      : bindOrders;
    const candidates = sameChannelOrders.length ? sameChannelOrders : bindOrders;
    return candidates
      .slice()
      .sort((a, b) => new Date(b.createdAt || 0).getTime() - new Date(a.createdAt || 0).getTime())[0] || null;
  }

  async function buildBindResultView(rawResult) {
    const bindOrderNo = rawResult?.bindOrderNo;
    const groupNo = rawResult?.groupNo;
    if (!bindOrderNo && !groupNo) {
      return { type: 'fallback', message: rawResult?.message || '绑卡请求已完成' };
    }
    const [record, logResult] = await Promise.all([
      bindOrderNo
        ? fetchRecordByDetailOrPage(`/bind/record/${bindOrderNo}`, '/bind/record', 'bindOrderNo', bindOrderNo)
        : queryBindRecordByGroup(groupNo, rawResult?.currentChannelCode || state.selectedChannelCode),
      http.get('/oplog', { bizNo: bindOrderNo, page: 1, pageSize: 20 }),
    ]);
    if (!record) {
      return { type: 'fallback', message: rawResult?.message || '绑卡请求已完成' };
    }
    const resolvedBizNo = record.bindOrderNo || bindOrderNo || '';
    const logs = resolvedBizNo
      ? (logResult || await http.get('/oplog', { bizNo: resolvedBizNo, page: 1, pageSize: 20 }))?.records || []
      : [];
    return {
      type: 'bind',
      bizNo: resolvedBizNo,
      title: '绑卡记录',
      message: rawResult.message || '绑卡请求已完成',
      record,
      logs,
      summary: [
        { label: '绑卡单号', value: record.bindOrderNo },
        { label: '流程组ID', value: record.groupNo || '-' },
        { label: '通道', value: record.channelCode || '-' },
        { label: '绑卡模式', value: record.bindMode || '-' },
        { label: '状态', html: statusTag(record.status || '-') },
        { label: '三方流水', value: record.channelTraceNo || '-' },
      ],
    };
  }

  async function buildPayResultView(rawResult) {
    if (!rawResult?.payNo) {
      return { type: 'fallback', message: rawResult?.message || '支付请求已完成' };
    }
    const record = await fetchRecordByDetailOrPage(`/pay/record/${rawResult.payNo}`, '/pay/record', 'payNo', rawResult.payNo);
    if (!record) {
      return { type: 'fallback', message: rawResult?.message || '支付请求已完成' };
    }
    return {
      type: 'pay',
      bizNo: rawResult.payNo,
      title: '支付记录',
      message: rawResult.message || '支付请求已完成',
      record,
      logs: record.opLogs || [],
      summary: [
        { label: '支付流水号', value: record.payNo },
        { label: '业务单号', value: record.bizOrderNo || '-' },
        { label: '金额', value: fmtAmount(record.thisAmount) },
        { label: '通道', value: record.channelCode || '-' },
        { label: '状态', html: statusTag(record.status || '-') },
        { label: '三方流水', value: record.channelTraceNo || '-' },
      ],
    };
  }

  async function buildPayoutResultView(rawResult) {
    if (!rawResult?.payoutNo) {
      return { type: 'fallback', message: rawResult?.message || '代付请求已完成' };
    }
    const record = await fetchRecordByDetailOrPage(`/payout/order/${rawResult.payoutNo}`, '/payout/order', 'payoutNo', rawResult.payoutNo);
    if (!record) {
      return { type: 'fallback', message: rawResult?.message || '代付请求已完成' };
    }
    return {
      type: 'payout',
      bizNo: rawResult.payoutNo,
      title: '代付记录',
      message: rawResult.message || '代付请求已完成',
      record,
      logs: record.opLogs || [],
      summary: [
        { label: '代付单号', value: record.payoutNo },
        { label: '业务订单号', value: record.bizOrderNo || '-' },
        { label: '金额', value: fmtAmount(record.amount) },
        { label: '通道', value: record.channelCode || '-' },
        { label: '状态', html: statusTag(record.status || '-') },
        { label: '三方流水', value: record.channelTraceNo || '-' },
      ],
    };
  }

  async function buildRefundResultView(rawResult) {
    if (!rawResult?.refundNo) {
      return { type: 'fallback', message: rawResult?.message || '退款请求已完成' };
    }
    const record = await fetchRecordByDetailOrPage(`/refund/order/${rawResult.refundNo}`, '/refund/order', 'refundNo', rawResult.refundNo);
    if (!record) {
      return { type: 'fallback', message: rawResult?.message || '退款请求已完成' };
    }
    return {
      type: 'refund',
      bizNo: rawResult.refundNo,
      title: '退款记录',
      message: rawResult.message || '退款请求已完成',
      record,
      logs: record.opLogs || [],
      summary: [
        { label: '退款单号', value: record.refundNo },
        { label: '支付流水号', value: record.payNo || '-' },
        { label: '退款金额', value: fmtAmount(record.refundAmount) },
        { label: '通道', value: record.channelCode || '-' },
        { label: '状态', html: statusTag(record.status || '-') },
        { label: '三方流水', value: record.channelTraceNo || '-' },
      ],
    };
  }

  async function queryLatestBindRecord(userId, channelCode, startedAt) {
    const pageResult = await http.get('/bind/record', {
      page: 1,
      pageSize: 5,
      userId,
      channelCode,
      beginTime: toDateTimeLocalValue(new Date(startedAt.getTime() - 60 * 1000)),
    });
    return pageResult?.records?.[0] || null;
  }

  async function queryLatestPayRecord(bizOrderNo, channelCode, startedAt) {
    const pageResult = await http.get('/pay/record', {
      page: 1,
      pageSize: 5,
      bizOrderNo,
      channelCode,
      beginTime: toDateTimeLocalValue(new Date(startedAt.getTime() - 60 * 1000)),
    });
    return pageResult?.records?.[0] || null;
  }

  async function queryLatestPayoutRecord(bizOrderNo, channelCode, startedAt) {
    const pageResult = await http.get('/payout/order', {
      page: 1,
      pageSize: 5,
      bizOrderNo,
      channelCode,
      beginTime: toDateTimeLocalValue(new Date(startedAt.getTime() - 60 * 1000)),
    });
    return pageResult?.records?.[0] || null;
  }

  async function queryLatestRefundRecord(payNo, startedAt) {
    const pageResult = await http.get('/refund/order', {
      page: 1,
      pageSize: 5,
      payNo,
      beginTime: toDateTimeLocalValue(new Date(startedAt.getTime() - 60 * 1000)),
    });
    return pageResult?.records?.[0] || null;
  }

  async function openRecordDetail(type, bizNo) {
    if (!bizNo) return;
    await ensureRecordPagesReady();
    if (type === 'bind' && typeof brPage !== 'undefined' && typeof brPage.openDetail === 'function') {
      brPage.openDetail(bizNo);
      return;
    }
    if (type === 'pay' && typeof prPage !== 'undefined' && typeof prPage.openDetail === 'function') {
      prPage.openDetail(bizNo);
      return;
    }
    if (type === 'payout' && typeof poPage !== 'undefined' && typeof poPage.openDetail === 'function') {
      poPage.openDetail(bizNo);
      return;
    }
    if (type === 'refund' && typeof roPage !== 'undefined' && typeof roPage.openDetail === 'function') {
      roPage.openDetail(bizNo);
    }
  }

  async function openOpLogDetail(logId) {
    if (!logId || typeof opPage === 'undefined' || typeof opPage.openDetail !== 'function') return;
    await ensureRecordPagesReady();
    opPage.openDetail(logId);
  }

  async function refresh() {
    const main = document.getElementById('page-content');
    if (!main) return;
    main.innerHTML = '<div class="loading">刷新交易测试页面中…</div>';
    await init(main);
  }

  function openForChannel(channelCode) {
    state.selectedChannelCode = channelCode;
    state.view = 'detail';
    resetResults();
    navigateTo('tradetest');
  }

  function backToList() {
    state.view = 'list';
    state.selectedChannelCode = null;
    resetResults();
    const main = document.getElementById('page-content');
    if (main) render(main);
  }

  function openChannelConfig() {
    const channel = selectedChannel();
    if (!channel?.channelCode) {
      toast('未找到当前通道配置', 'error');
      return;
    }
    if (typeof channelPage === 'undefined' || typeof channelPage.openEdit !== 'function') {
      toast('通道配置页面尚未准备好', 'error');
      return;
    }
    channelPage.openEdit(channel.channelCode);
  }

  async function loadCards() {
    if (!canUseChannel(selectedChannel())) {
      toast('当前通道不可测试，无法加载已绑卡', 'error');
      return;
    }
    const userId = document.getElementById('tt-pay-userId')?.value?.trim();
    if (!userId) {
      toast('请先填写支付用户ID', 'error');
      return;
    }
    const list = await http.get('/test/cards', { userId });
    if (!list) return;
    state.cards = list.filter(item => item.channelCode === state.selectedChannelCode);
    syncCardOptions();
    toast(`已加载当前通道 ${state.cards.length} 张已绑卡`, 'success');
  }

  async function loadCardsForUnbind() {
    const unbindUserId = document.getElementById('tt-unbind-userId')?.value?.trim();
    const payUserInput = document.getElementById('tt-pay-userId');
    if (payUserInput && unbindUserId) {
      payUserInput.value = unbindUserId;
    }
    await loadCards();
  }

  function syncCardOptions() {
    const paySelect = document.getElementById('tt-pay-userCardId');
    if (paySelect) {
      paySelect.innerHTML = [
        '<option value="">不使用已绑卡</option>',
        ...state.cards.map(item => `<option value="${escapeHtml(item.id)}">${escapeHtml(item.bankCardNoMask || '未知卡号')} · ${escapeHtml(item.payTypeLabel || item.cardType || '-')}</option>`)
      ].join('');
    }
    const unbindSelect = document.getElementById('tt-unbind-userCardId');
    if (unbindSelect) {
      unbindSelect.innerHTML = [
        '<option value="">请选择要解绑的卡</option>',
        ...state.cards.map(item => `<option value="${escapeHtml(item.id)}">${escapeHtml(item.bankCardNoMask || '未知卡号')} · ${escapeHtml(item.payTypeLabel || item.cardType || '-')}</option>`)
      ].join('');
    }
  }

  function upsertCard(card) {
    if (!card?.id) return;
    const idx = state.cards.findIndex(item => item.id === card.id);
    if (idx >= 0) {
      state.cards[idx] = { ...state.cards[idx], ...card };
      return;
    }
    state.cards.unshift(card);
  }

  async function submitBind() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canBind(channel)) {
      toast('当前通道不支持绑卡测试', 'error');
      return;
    }
    const groupNo = document.getElementById('tt-bind-groupNo')?.value?.trim();
    if (!groupNo) {
      toast('请先创建绑卡组', 'error');
      return;
    }
    const payload = {
      bindOrderNo: document.getElementById('tt-bind-bindOrderNo')?.value,
      bizOrderNo: document.getElementById('tt-bind-bizOrderNo')?.value,
      userId: Number(document.getElementById('tt-bind-userId')?.value),
      groupNo,
      channelCode: state.selectedChannelCode,
      bindMode: document.getElementById('tt-bind-bindMode')?.value,
      cardType: document.getElementById('tt-bind-cardType')?.value,
      bankCardNo: document.getElementById('tt-bind-bankCardNo')?.value,
      bankName: document.getElementById('tt-bind-bankName')?.value,
      bankBranchName: document.getElementById('tt-bind-bankBranchName')?.value,
      bankShortName: document.getElementById('tt-bind-bankShortName')?.value,
      bankCnaps: document.getElementById('tt-bind-bankCnaps')?.value,
      userName: document.getElementById('tt-bind-userName')?.value,
      mobile: document.getElementById('tt-bind-mobile')?.value,
      idCardNo: document.getElementById('tt-bind-idCardNo')?.value,
      clientIp: document.getElementById('tt-bind-clientIp')?.value,
    };
    const extra = document.getElementById('tt-bind-extra')?.value?.trim();
    if (extra) {
      try {
        payload.extra = JSON.parse(extra);
      } catch (e) {
        toast('extra JSON 格式错误', 'error');
        return;
      }
    }
    const startedAt = new Date();
    const response = await submitTestRequest('/test/bind/initiate', payload);
    let result = response.data ? { ...response.data } : null;
    if (!result) {
      const latest = await queryLatestBindRecord(payload.userId, payload.channelCode, startedAt);
      if (latest?.bindOrderNo) {
        result = {
          bindOrderNo: latest.bindOrderNo,
          groupNo: latest.groupNo,
          currentChannelCode: latest.channelCode,
          message: response.message || '绑卡请求已处理',
        };
      }
    }
    if (!result) {
      toast(response.message || '绑卡请求失败', 'error');
      return;
    }
    const viewResult = await buildBindResultView(result);
    const confirmInput = document.getElementById('tt-bind-confirm-orderNo');
    if (confirmInput) confirmInput.value = viewResult?.record?.bindOrderNo || result.bindOrderNo || '';
    const queryInput = document.getElementById('tt-bind-query-orderNo');
    if (queryInput) queryInput.value = viewResult?.record?.bindOrderNo || result.bindOrderNo || '';
    pushResult('bind', viewResult);
    toast(response.ok ? (result.message || '绑卡请求已提交') : (response.message || '绑卡请求失败，已展示落库记录'), response.ok ? 'success' : 'error');
  }

  function buildCreateBindGroupPayload() {
    return {
      userId: Number(document.getElementById('tt-bind-userId')?.value),
      bankCardNo: document.getElementById('tt-bind-bankCardNo')?.value,
      bankName: document.getElementById('tt-bind-bankName')?.value,
      bankBranchName: document.getElementById('tt-bind-bankBranchName')?.value,
      bankShortName: document.getElementById('tt-bind-bankShortName')?.value,
      mobile: document.getElementById('tt-bind-mobile')?.value,
      userName: document.getElementById('tt-bind-userName')?.value,
      idCardNo: document.getElementById('tt-bind-idCardNo')?.value,
      cardType: document.getElementById('tt-bind-cardType')?.value,
    };
  }

  function buildBindGroupFallbackResult(result, fallbackMessage) {
    return {
      type: 'fallback',
      message: result?.message || fallbackMessage,
      summary: [
        { label: '绑卡组号', value: result?.groupNo || '-' },
        { label: '当前通道', value: result?.currentChannelCode || '-' },
        { label: '状态', html: statusTag(result?.status || '-') },
        { label: '已完成通道', value: result?.completedChannels ?? '-' },
        { label: '成功通道', value: result?.successChannels ?? '-' },
        { label: '总通道数', value: result?.totalChannels ?? '-' },
      ],
    };
  }

  async function createBindGroup() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canBind(channel)) {
      toast('当前通道不支持绑卡测试', 'error');
      return;
    }
    const payload = buildCreateBindGroupPayload();
    const response = await submitTestRequest('/test/bind/group/create', payload);
    const result = response.data;
    if (!result?.groupNo) {
      toast(response.message || '创建绑卡组失败', 'error');
      return;
    }
    const groupNoInput = document.getElementById('tt-bind-groupNo');
    if (groupNoInput) groupNoInput.value = result.groupNo;
    pushResult('bind', buildBindGroupFallbackResult(result, '绑卡组已创建'));
    toast(result.message || '绑卡组已创建', 'success');
  }

  async function queryBindGroup() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canBind(channel)) {
      toast('当前通道不支持绑卡测试', 'error');
      return;
    }
    const groupNo = document.getElementById('tt-bind-groupNo')?.value?.trim();
    const userIdText = document.getElementById('tt-bind-userId')?.value?.trim();
    if (!groupNo) {
      toast('请先填写绑卡组号', 'error');
      return;
    }
    const response = await submitTestRequest('/test/bind/group/query', {
      groupNo,
      userId: userIdText ? Number(userIdText) : null,
    });
    const result = response.data;
    if (!result?.groupNo) {
      toast(response.message || '查询绑卡组失败', 'error');
      return;
    }
    pushResult('bind', buildBindGroupFallbackResult(result, '绑卡组查询完成'));
    toast(result.message || '绑卡组查询完成', 'success');
  }

  async function verifyBindCard() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canBind(channel)) {
      toast('当前通道不支持绑卡测试', 'error');
      return;
    }
    const payload = {
      channelCode: state.selectedChannelCode,
      bankCardNo: document.getElementById('tt-verify-bankCardNo')?.value || document.getElementById('tt-bind-bankCardNo')?.value,
      bankName: document.getElementById('tt-verify-bankName')?.value || document.getElementById('tt-bind-bankName')?.value,
      bankBranchName: document.getElementById('tt-verify-bankBranchName')?.value || document.getElementById('tt-bind-bankBranchName')?.value,
      bankShortName: document.getElementById('tt-verify-bankShortName')?.value,
    };
    const response = await submitTestRequest('/test/bind/verify-bank-card', payload);
    const result = response.data;
    if (!response.ok || !result?.supported) {
      toast(response.message || result?.message || '银行卡支持验证失败', 'error');
      return;
    }
    const verifyBankCodeInput = document.getElementById('tt-verify-bankCode');
    if (verifyBankCodeInput) {
      verifyBankCodeInput.value = result.bankCode || '';
    }
    const bankCodeInput = document.getElementById('tt-bind-bankCnaps');
    if (bankCodeInput) {
      bankCodeInput.value = result.bankCode || '';
    }
    if (result.bankName) {
      const verifyBankNameInput = document.getElementById('tt-verify-bankName');
      if (verifyBankNameInput) verifyBankNameInput.value = result.bankName;
      const bankNameInput = document.getElementById('tt-bind-bankName');
      if (bankNameInput) bankNameInput.value = result.bankName;
    }
    if (result.bankBranchName) {
      const verifyBankBranchNameInput = document.getElementById('tt-verify-bankBranchName');
      if (verifyBankBranchNameInput) verifyBankBranchNameInput.value = result.bankBranchName;
      const bindBankBranchNameInput = document.getElementById('tt-bind-bankBranchName');
      if (bindBankBranchNameInput) bindBankBranchNameInput.value = result.bankBranchName;
    }
    if (result.bankShortName) {
      const verifyBankShortNameInput = document.getElementById('tt-verify-bankShortName');
      if (verifyBankShortNameInput) verifyBankShortNameInput.value = result.bankShortName;
      const bindBankShortNameInput = document.getElementById('tt-bind-bankShortName');
      if (bindBankShortNameInput) bindBankShortNameInput.value = result.bankShortName;
    }
    const verifyBankCardNoInput = document.getElementById('tt-verify-bankCardNo');
    const bindBankCardNoInput = document.getElementById('tt-bind-bankCardNo');
    if (verifyBankCardNoInput && bindBankCardNoInput) bindBankCardNoInput.value = verifyBankCardNoInput.value;
    pushResult('verify', {
      channelCode: result.channelCode || state.selectedChannelCode,
      supported: result.supported,
      bankCode: result.bankCode,
      bankName: result.bankName,
      bankBranchName: result.bankBranchName,
      bankShortName: result.bankShortName,
      source: result.source,
      message: result.message || (result.bankCode ? `银行卡支持验证通过，银行编码：${result.bankCode}` : '银行卡支持验证通过'),
    });
    toast(result.message || `银行卡支持验证通过，银行编码：${result.bankCode}`, 'success');
  }

  async function confirmBind() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canBind(channel)) {
      toast('当前通道不支持绑卡确认', 'error');
      return;
    }
    const payload = {
      bindOrderNo: document.getElementById('tt-bind-confirm-orderNo')?.value,
      smsCode: document.getElementById('tt-bind-smsCode')?.value,
      amount: document.getElementById('tt-bind-amount')?.value,
      verifyWay: document.getElementById('tt-bind-verifyWay')?.value,
    };
    const response = await submitTestRequest('/test/bind/confirm', payload);
    const result = response.data || { bindOrderNo: payload.bindOrderNo, message: response.message };
    if (!result.bindOrderNo) {
      toast(response.message || '绑卡确认失败', 'error');
      return;
    }
    const viewResult = await buildBindResultView(result);
    pushResult('bind', viewResult);
    const queryInput = document.getElementById('tt-bind-query-orderNo');
    if (queryInput) queryInput.value = viewResult?.record?.bindOrderNo || result.bindOrderNo || '';
    const bindUserId = document.getElementById('tt-bind-userId')?.value?.trim();
    if (bindUserId) {
      const payUserInput = document.getElementById('tt-pay-userId');
      if (payUserInput) payUserInput.value = bindUserId;
      await loadCards();
    }
    toast(response.ok ? (result.message || '绑卡确认已完成') : (response.message || '绑卡确认失败，已展示记录'), response.ok ? 'success' : 'error');
  }

  async function queryBind() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canBind(channel)) {
      toast('当前通道不支持绑卡查询', 'error');
      return;
    }
    const payload = {
      bindOrderNo: document.getElementById('tt-bind-query-orderNo')?.value,
      userId: document.getElementById('tt-bind-query-userId')?.value
        ? Number(document.getElementById('tt-bind-query-userId')?.value)
        : null,
    };
    const response = await submitTestRequest('/test/bind/query', payload);
    const result = response.data || { bindOrderNo: payload.bindOrderNo, message: response.message };
    if (!result.bindOrderNo) {
      toast(response.message || '绑卡结果查询失败', 'error');
      return;
    }
    const viewResult = await buildBindResultView(result);
    pushResult('bind', viewResult);
    toast(response.ok ? (result.message || '绑卡结果查询完成') : (response.message || '绑卡结果查询失败，已展示记录'), response.ok ? 'success' : 'error');
  }

  async function submitUnbind() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canUnbind(channel)) {
      toast('当前通道不支持解绑测试', 'error');
      return;
    }
    const payload = {
      userId: Number(document.getElementById('tt-unbind-userId')?.value),
      userCardId: document.getElementById('tt-unbind-userCardId')?.value
        ? Number(document.getElementById('tt-unbind-userCardId')?.value)
        : null,
    };
    if (!payload.userId) {
      toast('解绑用户ID不能为空', 'error');
      return;
    }
    if (!payload.userCardId) {
      toast('请选择要解绑的卡', 'error');
      return;
    }
    const response = await submitTestRequest('/test/bind/unbind', payload);
    const result = response.data;
    if (!result && !response.ok) {
      toast(response.message || '解绑请求失败', 'error');
      return;
    }
    const selectedCard = state.cards.find(item => item.id === payload.userCardId);
    pushResult('unbind', {
      type: 'fallback',
      message: (result && result.message) || response.message || '解绑请求已处理',
      summary: [
        { label: '用户ID', value: String(payload.userId) },
        { label: '绑卡记录ID', value: String(payload.userCardId) },
        { label: '银行卡', value: selectedCard?.bankCardNoMask || '-' },
        { label: '通道', value: result?.currentChannelCode || selectedCard?.channelCode || state.selectedChannelCode || '-' },
        { label: '状态', html: statusTag(result?.status || (response.ok ? 'SUCCESS' : 'FAILED')) },
        { label: '三方流水', value: result?.channelTraceNo || '-' },
      ],
    });
    if (response.ok) {
      state.cards = state.cards.filter(item => item.id !== payload.userCardId);
      syncCardOptions();
    }
    toast(response.ok ? ((result && result.message) || '解绑请求已提交') : (response.message || '解绑请求失败，已展示结果'), response.ok ? 'success' : 'error');
  }

  async function submitPay() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canPay(channel)) {
      toast('当前通道不支持支付测试', 'error');
      return;
    }
    const forceDeduct = document.getElementById('tt-pay-forceDeduct')?.checked;
    const selectedPaySource = document.getElementById('tt-pay-paySource')?.value || null;
    const payload = {
      userId: Number(document.getElementById('tt-pay-userId')?.value),
      bizOrderNo: document.getElementById('tt-pay-bizOrderNo')?.value,
      bizBillNo: document.getElementById('tt-pay-bizBillNo')?.value,
      billType: document.getElementById('tt-pay-billType')?.value,
      amount: Number(document.getElementById('tt-pay-amount')?.value),
      totalBillAmount: Number(document.getElementById('tt-pay-amount')?.value),
      channelCode: state.selectedChannelCode,
      payMode: document.getElementById('tt-pay-payMode')?.value || null,
      paySource: forceDeduct && selectedPaySource === 'USER_ACTIVE_PAY' ? 'MANUAL_DEDUCT' : selectedPaySource,
      userCardId: document.getElementById('tt-pay-userCardId')?.value ? Number(document.getElementById('tt-pay-userCardId')?.value) : null,
      subject: document.getElementById('tt-pay-subject')?.value,
      operatorUserId: document.getElementById('tt-pay-operatorUserId')?.value,
      remark: document.getElementById('tt-pay-remark')?.value,
      notifyUrl: document.getElementById('tt-pay-notifyUrl')?.value,
      wechatEnv: document.getElementById('tt-pay-wechatEnv')?.checked,
      alipayEnv: document.getElementById('tt-pay-alipayEnv')?.checked,
      quickPayEnabled: document.getElementById('tt-pay-quickPayEnabled')?.checked,
      forceDeduct,
    };
    const startedAt = new Date();
    const response = await submitTestRequest('/test/pay/initiate', payload);
    let result = response.data;
    if (!result) {
      const latest = await queryLatestPayRecord(payload.bizOrderNo, payload.channelCode, startedAt);
      if (latest?.payNo) {
        result = {
          payNo: latest.payNo,
          message: response.message || '支付请求已处理',
        };
      }
    }
    if (!result) {
      toast(response.message || '支付请求失败', 'error');
      return;
    }
    const viewResult = await buildPayResultView(result);
    const confirmInput = document.getElementById('tt-pay-confirm-payNo');
    if (confirmInput) confirmInput.value = result.payNo || '';
    const queryInput = document.getElementById('tt-pay-query-payNo');
    if (queryInput) queryInput.value = result.payNo || '';
    const refundInput = document.getElementById('tt-refund-payNo');
    if (refundInput && result.payNo) refundInput.value = result.payNo;
    pushResult('pay', viewResult);
    toast(response.ok ? (result.message || '支付请求已提交') : (response.message || '支付请求失败，已展示落库记录'), response.ok ? 'success' : 'error');
  }

  async function confirmPay() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canPay(channel)) {
      toast('当前通道不支持支付确认', 'error');
      return;
    }
    const payload = {
      payNo: document.getElementById('tt-pay-confirm-payNo')?.value,
      smsCode: document.getElementById('tt-pay-smsCode')?.value,
      userId: Number(document.getElementById('tt-pay-userId')?.value),
    };
    const response = await submitTestRequest('/test/pay/confirm', payload);
    const result = response.data || { payNo: payload.payNo, message: response.message };
    if (!result.payNo) {
      toast(response.message || '支付确认失败', 'error');
      return;
    }
    const viewResult = await buildPayResultView(result);
    const refundInput = document.getElementById('tt-refund-payNo');
    if (refundInput && result.payNo) refundInput.value = result.payNo;
    const queryInput = document.getElementById('tt-pay-query-payNo');
    if (queryInput) queryInput.value = result.payNo || '';
    pushResult('pay', viewResult);
    toast(response.ok ? (result.message || '支付确认已完成') : (response.message || '支付确认失败，已展示记录'), response.ok ? 'success' : 'error');
  }

  async function queryPay() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canPay(channel)) {
      toast('当前通道不支持支付查询', 'error');
      return;
    }
    const payload = {
      payNo: document.getElementById('tt-pay-query-payNo')?.value,
      userId: document.getElementById('tt-pay-query-userId')?.value
        ? Number(document.getElementById('tt-pay-query-userId')?.value)
        : null,
    };
    const response = await submitTestRequest('/test/pay/query', payload);
    const result = response.data || { payNo: payload.payNo, message: response.message };
    if (!result.payNo) {
      toast(response.message || '支付结果查询失败', 'error');
      return;
    }
    const viewResult = await buildPayResultView(result);
    pushResult('pay', viewResult);
    toast(response.ok ? (result.message || '支付结果查询完成') : (response.message || '支付结果查询失败，已展示记录'), response.ok ? 'success' : 'error');
  }

  async function cancelPay() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canPay(channel)) {
      toast('当前通道不支持支付取消', 'error');
      return;
    }
    const payload = {
      payNo: document.getElementById('tt-pay-query-payNo')?.value || document.getElementById('tt-pay-confirm-payNo')?.value,
      userId: document.getElementById('tt-pay-query-userId')?.value
        ? Number(document.getElementById('tt-pay-query-userId')?.value)
        : null,
      reason: document.getElementById('tt-pay-cancel-reason')?.value,
    };
    const response = await submitTestRequest('/test/pay/cancel', payload);
    const result = response.data || { payNo: payload.payNo, message: response.message };
    if (!result.payNo) {
      toast(response.message || '取消支付失败', 'error');
      return;
    }
    const viewResult = await buildPayResultView(result);
    pushResult('pay', viewResult);
    toast(response.ok ? (result.message || '取消支付完成') : (response.message || '取消支付失败，已展示记录'), response.ok ? 'success' : 'error');
  }

  async function submitPayout() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canPayout(channel)) {
      toast('当前通道不支持代付测试', 'error');
      return;
    }
    const payload = {
      userId: Number(document.getElementById('tt-payout-userId')?.value),
      bizOrderNo: document.getElementById('tt-payout-bizOrderNo')?.value,
      channelCode: state.selectedChannelCode,
      amount: Number(document.getElementById('tt-payout-amount')?.value),
      userCardId: document.getElementById('tt-payout-userCardId')?.value
        ? Number(document.getElementById('tt-payout-userCardId')?.value)
        : null,
      idCardNo: document.getElementById('tt-payout-idCardNo')?.value,
    };
    const startedAt = new Date();
    const response = await submitTestRequest('/test/payout/initiate', payload);
    let result = response.data;
    if (!result) {
      const latest = await queryLatestPayoutRecord(payload.bizOrderNo, payload.channelCode, startedAt);
      if (latest?.payoutNo) {
        result = {
          payoutNo: latest.payoutNo,
          message: response.message || '代付请求已处理',
        };
      }
    }
    if (!result) {
      toast(response.message || '代付请求失败', 'error');
      return;
    }
    const viewResult = await buildPayoutResultView(result);
    const queryInput = document.getElementById('tt-payout-query-payoutNo');
    if (queryInput) queryInput.value = result.payoutNo || '';
    pushResult('payout', viewResult);
    toast(response.ok ? (result.message || '代付请求已提交') : (response.message || '代付请求失败，已展示落库记录'), response.ok ? 'success' : 'error');
  }

  async function createPayoutCard() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canPayout(channel)) {
      toast('当前通道不支持添加打款银行卡', 'error');
      return;
    }
    const payload = {
      userId: Number(document.getElementById('tt-payout-userId')?.value),
      channelCode: state.selectedChannelCode,
      bankCardNo: document.getElementById('tt-payout-bankCardNo')?.value,
      bankName: document.getElementById('tt-payout-bankName')?.value,
      bankCardCode: document.getElementById('tt-payout-bankCardCode')?.value,
      bankCode: document.getElementById('tt-payout-bankCode')?.value,
      bankCnaps: document.getElementById('tt-payout-bankCnaps')?.value,
      userName: document.getElementById('tt-payout-userName')?.value,
      mobile: document.getElementById('tt-payout-mobile')?.value,
      idCardNo: document.getElementById('tt-payout-idCardNo')?.value,
    };
    const response = await submitTestRequest('/test/payout/card/create', payload);
    const result = response.data;
    if (!response.ok || !result?.userCardId) {
      toast(response.message || '添加打款银行卡失败', 'error');
      return;
    }
    const userCardInput = document.getElementById('tt-payout-userCardId');
    if (userCardInput) {
      userCardInput.value = result.userCardId;
    }
    upsertCard({
      id: result.userCardId,
      userId: payload.userId,
      channelCode: state.selectedChannelCode,
      bankCardNoMask: maskBankCardNo(payload.bankCardNo),
      cardType: 'DEBIT',
      payTypeLabel: '手工添加打款卡',
      status: 'ACTIVE',
      boundAt: new Date().toISOString(),
    });
    syncCardOptions();
    toast(`打款银行卡已创建，绑卡记录ID：${result.userCardId}`, 'success');
  }

  function maskBankCardNo(bankCardNo) {
    const normalized = String(bankCardNo || '').trim();
    if (!normalized || normalized.length <= 8) return normalized;
    return `${normalized.slice(0, 4)}****${normalized.slice(-4)}`;
  }

  async function queryPayout() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canPayout(channel)) {
      toast('当前通道不支持代付查询', 'error');
      return;
    }
    const payload = {
      payoutNo: document.getElementById('tt-payout-query-payoutNo')?.value,
    };
    const response = await submitTestRequest('/test/payout/query', payload);
    const result = response.data || { payoutNo: payload.payoutNo, message: response.message };
    if (!result.payoutNo) {
      toast(response.message || '代付结果查询失败', 'error');
      return;
    }
    const viewResult = await buildPayoutResultView(result);
    pushResult('payout', viewResult);
    toast(response.ok ? (result.message || '代付结果查询完成') : (response.message || '代付结果查询失败，已展示记录'), response.ok ? 'success' : 'error');
  }

  async function submitRefund() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canRefund(channel)) {
      toast('当前通道不支持退款测试', 'error');
      return;
    }
    const payload = {
      payNo: document.getElementById('tt-refund-payNo')?.value,
      refundAmount: Number(document.getElementById('tt-refund-amount')?.value),
      reason: document.getElementById('tt-refund-reason')?.value,
    };
    const startedAt = new Date();
    const response = await submitTestRequest('/test/refund/initiate', payload);
    let result = response.data;
    if (!result) {
      const latest = await queryLatestRefundRecord(payload.payNo, startedAt);
      if (latest?.refundNo) {
        result = {
          refundNo: latest.refundNo,
          message: response.message || '退款请求已处理',
        };
      }
    }
    if (!result) {
      toast(response.message || '退款请求失败', 'error');
      return;
    }
    const viewResult = await buildRefundResultView(result);
    const queryInput = document.getElementById('tt-refund-query-refundNo');
    if (queryInput) queryInput.value = result.refundNo || '';
    pushResult('refund', viewResult);
    toast(response.ok ? (result.message || '退款请求已提交') : (response.message || '退款请求失败，已展示落库记录'), response.ok ? 'success' : 'error');
  }

  function parseMerchantExtra() {
    const raw = document.getElementById('tt-merchant-extra')?.value?.trim();
    if (!raw) return {};
    try {
      const parsed = JSON.parse(raw);
      if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
        throw new Error('extra 必须是 JSON 对象');
      }
      return Object.fromEntries(Object.entries(parsed).map(([key, value]) => [key, value == null ? '' : String(value)]));
    } catch (error) {
      throw new Error(`extra JSON 不合法：${error.message}`);
    }
  }

  function buildMerchantCommonPayload() {
    return {
      channelCode: state.selectedChannelCode,
      operatorUserId: document.getElementById('tt-merchant-operatorUserId')?.value,
      clientIp: document.getElementById('tt-merchant-clientIp')?.value,
      extra: parseMerchantExtra(),
    };
  }

  function buildMerchantResultView(operation, response, result) {
    const balance = result?.merchantBalance || {};
    const summary = [
      { label: '操作', value: merchantOperationLabel(operation) },
      { label: '通道', value: result?.currentChannelCode || state.selectedChannelCode || '-' },
      { label: '状态', html: statusTag(result?.status || (response.ok ? 'SUCCESS' : 'FAILED')) },
      { label: '请求号', value: result?.requestId || '-' },
      { label: '通道流水', value: result?.channelTraceNo || '-' },
    ];
    if (operation === 'BALANCE') {
      summary.push(
        { label: '总余额', value: formatMerchantAmount(balance.totalBalance) },
        { label: '可用余额', value: formatMerchantAmount(balance.availableBalance) },
        { label: '冻结余额', value: formatMerchantAmount(balance.frozenBalance) },
        { label: '可提现余额', value: formatMerchantAmount(balance.withdrawableBalance) },
        { label: '提现中金额', value: formatMerchantAmount(balance.withdrawingAmount) },
        { label: '已提现金额', value: formatMerchantAmount(balance.withdrawnAmount) },
      );
    }
    if (operation === 'QUERY') {
      const info = result?.merchantInfo || {};
      summary.push(
        { label: '商户号', value: info.merchantId || '-' },
        { label: '商户名称', value: info.merchantName || '-' },
        { label: 'Token', value: info.token || '-' },
        { label: '总余额', value: formatMerchantAmount(balance.totalBalance) },
        { label: '可用余额', value: formatMerchantAmount(balance.availableBalance) },
        { label: '冻结余额', value: formatMerchantAmount(balance.frozenBalance) },
        { label: '可提现余额', value: formatMerchantAmount(balance.withdrawableBalance) },
        { label: '提现中金额', value: formatMerchantAmount(balance.withdrawingAmount) },
        { label: '已提现金额', value: formatMerchantAmount(balance.withdrawnAmount) },
      );
    }
    if (result?.rawResponse != null) {
      summary.push({ label: '原始响应', value: formatRawValue(result.rawResponse) });
    }
    if (result?.extResponse && Object.keys(result.extResponse).length) {
      summary.push({ label: '扩展响应', value: formatRawValue(result.extResponse) });
    }
    return {
      type: 'fallback',
      message: result?.message || response.message || `${merchantOperationLabel(operation)}完成`,
      summary,
    };
  }

  function merchantOperationLabel(operation) {
    const mapping = {
      BALANCE: '余额查询',
      QUERY: '商户信息查询',
      RECHARGE: '余额充值',
      TRANSFER: '转账',
      WITHDRAW: '提现',
      REGISTER: '商户注册',
    };
    return mapping[operation] || operation;
  }

  function formatMerchantAmount(value) {
    if (value == null || value === '') return '-';
    return String(value);
  }

  function formatRawValue(value) {
    if (value == null) return '-';
    if (typeof value === 'string') return value;
    try {
      return JSON.stringify(value);
    } catch (error) {
      return String(value);
    }
  }

  async function runMerchantRequest(operation, endpoint, payload) {
    const channel = selectedChannel();
    if (!canUseChannel(channel)) {
      toast('当前通道不可测试', 'error');
      return;
    }
    const response = await submitTestRequest(endpoint, payload);
    const result = response.data || {};
    pushResult('merchant', buildMerchantResultView(operation, response, result));
    toast(response.ok ? (result.message || `${merchantOperationLabel(operation)}完成`) : (response.message || `${merchantOperationLabel(operation)}失败`), response.ok ? 'success' : 'error');
  }

  async function queryMerchantBalance() {
    let payload;
    try {
      payload = buildMerchantCommonPayload();
    } catch (error) {
      toast(error.message || error, 'error');
      return;
    }
    await runMerchantRequest('BALANCE', '/test/merchant/balance', payload);
  }

  async function queryMerchantInfo() {
    let payload;
    try {
      payload = buildMerchantCommonPayload();
    } catch (error) {
      toast(error.message || error, 'error');
      return;
    }
    await runMerchantRequest('QUERY', '/test/merchant/query', payload);
  }

  async function submitMerchantRecharge() {
    let payload;
    try {
      payload = {
        ...buildMerchantCommonPayload(),
        requestNo: document.getElementById('tt-merchant-recharge-requestNo')?.value,
        amount: Number(document.getElementById('tt-merchant-recharge-amount')?.value),
        accountNo: document.getElementById('tt-merchant-recharge-accountNo')?.value,
        accountName: document.getElementById('tt-merchant-recharge-accountName')?.value,
        bankCardNo: document.getElementById('tt-merchant-recharge-bankCardNo')?.value,
        bankName: document.getElementById('tt-merchant-recharge-bankName')?.value,
        bankCode: document.getElementById('tt-merchant-recharge-bankCode')?.value,
        bankCnaps: document.getElementById('tt-merchant-recharge-bankCnaps')?.value,
        remark: document.getElementById('tt-merchant-recharge-remark')?.value,
      };
    } catch (error) {
      toast(error.message || error, 'error');
      return;
    }
    await runMerchantRequest('RECHARGE', '/test/merchant/recharge', payload);
  }

  async function submitMerchantTransfer() {
    let payload;
    try {
      payload = {
        ...buildMerchantCommonPayload(),
        requestNo: document.getElementById('tt-merchant-transfer-requestNo')?.value,
        amount: Number(document.getElementById('tt-merchant-transfer-amount')?.value),
        targetMerchantId: document.getElementById('tt-merchant-transfer-targetMerchantId')?.value,
        targetAccountNo: document.getElementById('tt-merchant-transfer-targetAccountNo')?.value,
        targetAccountName: document.getElementById('tt-merchant-transfer-targetAccountName')?.value,
        bankCardNo: document.getElementById('tt-merchant-transfer-bankCardNo')?.value,
        bankName: document.getElementById('tt-merchant-transfer-bankName')?.value,
        bankCode: document.getElementById('tt-merchant-transfer-bankCode')?.value,
        bankCnaps: document.getElementById('tt-merchant-transfer-bankCnaps')?.value,
        mobile: document.getElementById('tt-merchant-transfer-mobile')?.value,
        idCardNo: document.getElementById('tt-merchant-transfer-idCardNo')?.value,
        remark: document.getElementById('tt-merchant-transfer-remark')?.value,
      };
    } catch (error) {
      toast(error.message || error, 'error');
      return;
    }
    await runMerchantRequest('TRANSFER', '/test/merchant/transfer', payload);
  }

  async function submitMerchantWithdraw() {
    let payload;
    try {
      payload = {
        ...buildMerchantCommonPayload(),
        requestNo: document.getElementById('tt-merchant-withdraw-requestNo')?.value,
        amount: Number(document.getElementById('tt-merchant-withdraw-amount')?.value),
        bankCardNo: document.getElementById('tt-merchant-withdraw-bankCardNo')?.value,
        bankName: document.getElementById('tt-merchant-withdraw-bankName')?.value,
        bankCode: document.getElementById('tt-merchant-withdraw-bankCode')?.value,
        bankCnaps: document.getElementById('tt-merchant-withdraw-bankCnaps')?.value,
        accountName: document.getElementById('tt-merchant-withdraw-accountName')?.value,
        mobile: document.getElementById('tt-merchant-withdraw-mobile')?.value,
        idCardNo: document.getElementById('tt-merchant-withdraw-idCardNo')?.value,
        remark: document.getElementById('tt-merchant-withdraw-remark')?.value,
      };
    } catch (error) {
      toast(error.message || error, 'error');
      return;
    }
    await runMerchantRequest('WITHDRAW', '/test/merchant/withdraw', payload);
  }

  async function submitMerchantRegister() {
    let payload;
    try {
      const regExtraRaw = document.getElementById('tt-merchant-reg-extra')?.value?.trim();
      let regExtra = {};
      if (regExtraRaw) {
        const parsed = JSON.parse(regExtraRaw);
        if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
          throw new Error('extra 必须是 JSON 对象');
        }
        regExtra = Object.fromEntries(Object.entries(parsed).map(([key, value]) => [key, value == null ? '' : String(value)]));
      }
      payload = {
        ...buildMerchantCommonPayload(),
        extra: regExtra,
        merchantName: document.getElementById('tt-merchant-reg-name')?.value,
        merchantShortName: document.getElementById('tt-merchant-reg-shortName')?.value,
        merchantType: document.getElementById('tt-merchant-reg-type')?.value,
        merchantCreditCode: document.getElementById('tt-merchant-reg-creditCode')?.value,
        merchantAddress: document.getElementById('tt-merchant-reg-address')?.value,
        legalName: document.getElementById('tt-merchant-reg-legalName')?.value,
        legalCardType: document.getElementById('tt-merchant-reg-legalCardType')?.value,
        legalCardId: document.getElementById('tt-merchant-reg-legalCardId')?.value,
        legalMobile: document.getElementById('tt-merchant-reg-legalMobile')?.value,
        legalEmail: document.getElementById('tt-merchant-reg-legalEmail')?.value,
        contactName: document.getElementById('tt-merchant-reg-contactName')?.value,
        contactMobile: document.getElementById('tt-merchant-reg-contactMobile')?.value,
        contactEmail: document.getElementById('tt-merchant-reg-contactEmail')?.value,
        accountType: document.getElementById('tt-merchant-reg-accountType')?.value,
        accountName: document.getElementById('tt-merchant-reg-accountName')?.value,
        accountNo: document.getElementById('tt-merchant-reg-accountNo')?.value,
        bankName: document.getElementById('tt-merchant-reg-bankName')?.value,
        bankCode: document.getElementById('tt-merchant-reg-bankCode')?.value,
        bankBranchName: document.getElementById('tt-merchant-reg-bankBranchName')?.value,
        bankBranchCode: document.getElementById('tt-merchant-reg-bankBranchCode')?.value,
        unionPayCode: document.getElementById('tt-merchant-reg-unionPayCode')?.value,
        bankProvinceId: document.getElementById('tt-merchant-reg-bankProvinceId')?.value,
        bankCityId: document.getElementById('tt-merchant-reg-bankCityId')?.value,
        bankDistrictId: document.getElementById('tt-merchant-reg-bankDistrictId')?.value,
        industryCode: document.getElementById('tt-merchant-reg-industryCode')?.value,
        businessScope: document.getElementById('tt-merchant-reg-businessScope')?.value,
        settleCycle: document.getElementById('tt-merchant-reg-settleCycle')?.value,
        settleMode: document.getElementById('tt-merchant-reg-settleMode')?.value,
        payRate: document.getElementById('tt-merchant-reg-payRate')?.value ? Number(document.getElementById('tt-merchant-reg-payRate')?.value) : null,
        withdrawRate: document.getElementById('tt-merchant-reg-withdrawRate')?.value ? Number(document.getElementById('tt-merchant-reg-withdrawRate')?.value) : null,
        platformType: document.getElementById('tt-merchant-reg-platformType')?.value,
        notifyUrl: document.getElementById('tt-merchant-reg-notifyUrl')?.value,
        servicePhone: document.getElementById('tt-merchant-reg-servicePhone')?.value,
        productDescription: document.getElementById('tt-merchant-reg-productDescription')?.value,
      };
    } catch (error) {
      toast(error.message || error, 'error');
      return;
    }
    await runMerchantRequest('REGISTER', '/test/merchant/register', payload);
  }

  async function queryRefund() {
    const channel = selectedChannel();
    if (!canUseChannel(channel) || !canRefund(channel)) {
      toast('当前通道不支持退款查询', 'error');
      return;
    }
    const payload = {
      refundNo: document.getElementById('tt-refund-query-refundNo')?.value,
    };
    const response = await submitTestRequest('/test/refund/query', payload);
    const result = response.data || { refundNo: payload.refundNo, message: response.message };
    if (!result.refundNo) {
      toast(response.message || '退款结果查询失败', 'error');
      return;
    }
    const viewResult = await buildRefundResultView(result);
    pushResult('refund', viewResult);
    toast(response.ok ? (result.message || '退款结果查询完成') : (response.message || '退款结果查询失败，已展示记录'), response.ok ? 'success' : 'error');
  }

  async function submitCallback(section) {
    const endpoints = {
      bind: '/test/bind/callback',
      pay: '/test/pay/callback',
      payout: '/test/payout/callback',
      refund: '/test/refund/callback',
    };
    const endpoint = endpoints[section];
    if (!endpoint) return;
    const rawBody = document.getElementById(`tt-${section}-callback-body`)?.value;
    if (!rawBody || !rawBody.trim()) {
      toast('请填写回调 POST Body JSON 内容', 'error');
      return;
    }
    try {
      JSON.parse(rawBody);
    } catch (e) {
      toast(`回调 POST Body 不是合法 JSON：${e.message}`, 'error');
      return;
    }
    const response = await submitTestRequest(endpoint, {
      channelCode: state.selectedChannelCode,
      rawBody,
    });
    const result = response.data || { message: response.message };
    pushResult(section, {
      type: 'fallback',
      message: result.message || response.message || '回调通知已处理',
      summary: [
        { label: '通道', value: result.channelCode || state.selectedChannelCode || '-' },
        { label: '处理结果', html: statusTag(response.ok ? 'SUCCESS' : 'FAILED') },
        { label: '通道响应', value: result.rawResponse || '-' },
      ],
    });
    toast(response.ok ? (result.message || '回调通知处理完成') : (response.message || '回调通知处理失败，已展示结果'), response.ok ? 'success' : 'error');
  }

  return {
    init,
    refresh,
    openForChannel,
    backToList,
    openChannelConfig,
    openRecordDetail,
    openOpLogDetail,
    toggleGroup,
    fillRandom,
    loadCards,
    loadCardsForUnbind,
    verifyBindCard,
    createBindGroup,
    queryBindGroup,
    submitBind,
    confirmBind,
    queryBind,
    submitUnbind,
    submitPay,
    confirmPay,
    queryPay,
    cancelPay,
    submitPayout,
    createPayoutCard,
    queryPayout,
    submitRefund,
    queryRefund,
    queryMerchantBalance,
    queryMerchantInfo,
    submitMerchantRecharge,
    submitMerchantTransfer,
    submitMerchantWithdraw,
    submitMerchantRegister,
    submitCallback,
  };
})();
