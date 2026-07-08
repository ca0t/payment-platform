/* ============================================================
   bindtest.js - 绑卡规则前端编排测试页（独立页）
   说明：页面按规则顺序逐个通道执行，每个通道固定按 1/2/3 步推进。
   步骤：1. 发起绑卡 -> 展示查询/跳过
        2. 查询结果 -> 点击解析结果，根据 nextAction 展示验证码/跳转/授权
        3. 当前通道成功 -> 展示下一通道
   ============================================================ */

(function () {
  const root = document.getElementById('bindtest-root');
  const GROUP_STORAGE_KEY = 'bindtest.group';

  const STEP_STAGE = {
    INIT: 'INIT',
    WAIT_QUERY: 'WAIT_QUERY',
    RESULT_READY: 'RESULT_READY',
    ACTION_READY: 'ACTION_READY',
    COMPLETED: 'COMPLETED',
  };

  if (!root) {
    console.error('未找到 bindtest-root 容器');
    return;
  }

  const state = {
    bootstrap: null,
    results: [],
    apiLogs: [],
    group: {
      steps: [],
      index: 0,
      groupNo: '',
      bindRoutes: [],
      payload: null,
      finished: false,
      summary: '',
    }
  };

  const ui = {
    escape(v) {
      return String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', '\'': '&#39;' }[c]));
    },
    pad2(n) {
      return String(n).padStart(2, '0');
    },
    nowLocal() {
      const d = new Date();
      return `${d.getFullYear()}-${ui.pad2(d.getMonth() + 1)}-${ui.pad2(d.getDate())} ${ui.pad2(d.getHours())}:${ui.pad2(d.getMinutes())}:${ui.pad2(d.getSeconds())}`;
    },
    random(prefix) {
      return `${prefix}${Date.now()}${Math.random().toString(36).slice(2, 8).toUpperCase()}`;
    },
    statusBadge(status) {
      const map = {
        INIT: 'info',
        PENDING: 'info',
        PROCESSING: 'info',
        REDIRECT: 'info',
        NEED_CONFIRM: 'warning',
        WAIT_CONFIRM: 'warning',
        SUCCESS: 'success',
        FAILED: 'danger',
        SKIPPED: 'danger',
      };
      const color = map[status] || 'info';
      return `<span class="tag tag-${color}">${ui.escape(status || '-')}</span>`;
    },
    stageBadge(stage) {
      const map = {
        INIT: '未发起',
        WAIT_QUERY: '待查询',
        RESULT_READY: '待解析',
        ACTION_READY: '待执行',
        COMPLETED: '已完成',
      };
      return `<span class="tag tag-info">${ui.escape(map[stage] || stage || '-')}</span>`;
    },
    renderResultList() {
      if (!state.results.length) {
        return '<div class="empty">尚无日志</div>';
      }
      return state.results.map(item => `
        <div class="result-item">
          <div class="result-meta">${ui.escape(item.time)} · ${ui.escape(item.title)}</div>
          <pre class="result-pre">${ui.escape(JSON.stringify(item.data, null, 2))}</pre>
        </div>
      `).join('');
    },
    renderApiLogList() {
      if (!state.apiLogs.length) {
        return '<div class="empty">尚无接口日志</div>';
      }
      return `<div class="bt-log-list">
        ${state.apiLogs.map(item => `
          <div class="bt-log-item">
            <div class="bt-log-title">${ui.escape(item.title)}</div>
            <div class="bt-log-time">${ui.escape(item.time)}</div>
            <pre class="bt-log-pre">${ui.escape(item.status || '-')}</pre>
          </div>
        `).join('')}
      </div>`;
    },
    phoneContent() {
      const step = currentGroupStep();
      const progressText = getProgressText();

      if (!state.group.steps.length) {
        return `
          <div class="h5-status">${ui.statusBadge('INIT')}<span class="h5-status__text">请先填写信息并点击开始绑卡</span></div>
          <div class="h5-info">${ui.escape(progressText)}</div>
        `;
      }

      if (state.group.finished) {
        return `
          <div class="h5-status">${ui.statusBadge('SUCCESS')}<span class="h5-status__text">${ui.escape(state.group.summary || '本次绑卡组已结束')}</span></div>
          <div class="h5-info">${ui.escape(progressText)}</div>
          <div class="panel-actions">
            <button class="btn" id="ph-clear">清空进度</button>
          </div>
        `;
      }

      if (!step) {
        return `
          <div class="h5-status">${ui.statusBadge('SUCCESS')}<span class="h5-status__text">全部规则已完成</span></div>
          <div class="h5-info">${ui.escape(progressText)}</div>
        `;
      }

      const header = `
        <div class="h5-status">${ui.statusBadge(step.status)}<span class="h5-status__text">${ui.escape(step.message || '')}</span></div>
        <div class="h5-info">${ui.escape(progressText)} · 当前通道：${ui.escape(step.channelCode)} · ${ui.escape(step.channelName || step.channelCode)}</div>
        <div class="h5-info">当前阶段：${ui.escape(getStageLabel(step.stage))}${step.nextAction ? ` · nextAction：${ui.escape(step.nextAction)}` : ''}</div>
      `;

      if (step.stage === STEP_STAGE.INIT) {
        return `
          ${header}
          <div class="panel-desc">当前通道准备发起绑卡。</div>
          <div class="panel-actions">
            <button class="btn btn-primary" id="ph-start">发起当前通道绑卡</button>
          </div>
        `;
      }

      if (step.stage === STEP_STAGE.WAIT_QUERY) {
        return `
          ${header}
          <div class="panel-desc">当前动作已提交，可继续查询当前通道结果。</div>
          <div class="panel-actions">
            <button class="btn btn-primary" id="ph-query">查询绑卡结果</button>
          </div>
        `;
      }

      if (step.stage === STEP_STAGE.RESULT_READY) {
        return `
          ${header}
          <div class="panel-desc">已接收到当前结果，请点击“解析结果”决定下一步动作。</div>
          <div class="panel-actions">
            <button class="btn btn-primary" id="ph-parse">解析结果</button>
            <button class="btn" id="ph-query">重新查询</button>
          </div>
        `;
      }

      if (step.stage === STEP_STAGE.ACTION_READY) {
        if (isInputCodeAction(step.nextAction)) {
          return `
            ${header}
            <div class="form-grid">
              <div class="form-item"><label>短信验证码</label><input id="ph-sms" value="123456"></div>
            </div>
            <div class="panel-actions">
              <button class="btn btn-primary" id="ph-confirm">输入验证码</button>
              <button class="btn" id="ph-query">查询绑卡结果</button>
            </div>
          `;
        }

        if (isRedirectAction(step.nextAction)) {
          const buttonText = isOauthAction(step.nextAction) ? '跳转授权按钮' : '跳转三方页面按钮';
          return `
            ${header}
            <div class="panel-desc">${ui.escape(step.message || '请先跳转完成当前动作，再回来查询结果')}</div>
            <div class="panel-actions">
              <a class="btn btn-primary" id="ph-open" href="javascript:void(0)">${buttonText}</a>
              <button class="btn" id="ph-query">查询绑卡结果</button>
            </div>
          `;
        }

        return `
          ${header}
          <div class="panel-desc">${ui.escape(step.message || '当前结果仍需继续查询')}</div>
          <div class="panel-actions">
            <button class="btn btn-primary" id="ph-query">查询绑卡结果</button>
          </div>
        `;
      }

      return `
        ${header}
        <div class="panel-desc">${ui.escape(step.message || '当前通道已结束')}</div>
        <div class="panel-actions">
          ${isRetryAction(step.nextAction) ? '<button class="btn btn-primary" id="ph-retry">重试当前通道</button>' : (hasNextStep() ? '<button class="btn btn-primary" id="ph-advance">下一个通道</button>' : '<button class="btn btn-primary" id="ph-finish">完成本组</button>')}
        </div>
      `;
    },
    renderRuleFlow() {
      const routes = state.group.bindRoutes || [];
      const activeChannelCode = getActiveChannelCode();
      if (!routes.length) {
        return '<div class="empty">暂无绑卡规则，请先到管理后台配置</div>';
      }
      return `
        <div class="flow-steps">
          ${routes.map((route, index) => `
            <div class="flow-step ${route.channelCode === activeChannelCode ? 'flow-step--current' : ''}">
              <span class="flow-step__idx">${index + 1}</span>
              <div>
                <div>${ui.escape(route.channelName || route.channelCode || '-')}</div>
                <div class="flow-caption">${route.enabled ? '启用' : '禁用'} · 排序 ${route.sort ?? '-'}</div>
              </div>
            </div>
          `).join('')}
        </div>
      `;
    },
    renderGroupTable() {
      if (!state.group.steps.length) {
        return '<div class="empty">当前还没有执行记录。</div>';
      }
      return `
        <div class="table">
          <div class="table-head">
            <div class="th" style="width:60px">序号</div>
            <div class="th" style="width:120px">通道</div>
            <div class="th" style="width:120px">状态</div>
            <div class="th" style="width:120px">阶段</div>
            <div class="th" style="width:140px">动作</div>
            <div class="th">说明</div>
          </div>
          ${state.group.steps.map((step, index) => `
            <div class="table-row">
              <div class="td">${index + 1}</div>
              <div class="td">${ui.escape(step.channelCode)}</div>
              <div class="td">${ui.statusBadge(step.status)}</div>
              <div class="td">${ui.stageBadge(step.stage)}</div>
              <div class="td">${ui.escape(step.nextAction || '-')}</div>
              <div class="td">${ui.escape(step.message || '-')}</div>
            </div>
          `).join('')}
        </div>
      `;
    }
  };

  function createStep(route) {
    return {
      channelCode: route.channelCode,
      channelName: route.channelName || route.channelCode,
      status: 'INIT',
      bindOrderNo: '',
      redirectUrl: '',
      nextAction: '',
      message: '',
      stage: STEP_STAGE.INIT,
      lastResponse: null,
    };
  }

  function normalizeStep(step) {
    return {
      channelCode: step.channelCode,
      channelName: step.channelName || step.channelCode,
      status: step.status || 'INIT',
      bindOrderNo: step.bindOrderNo || '',
      redirectUrl: step.redirectUrl || '',
      nextAction: step.nextAction || '',
      message: step.message || '',
      stage: step.stage || (isFinalLikeAction(step.nextAction, step.status) ? STEP_STAGE.COMPLETED : STEP_STAGE.INIT),
      lastResponse: step.lastResponse || null,
    };
  }

  function persistGroup() {
    try {
      localStorage.setItem(GROUP_STORAGE_KEY, JSON.stringify(state.group));
    } catch (e) {
      console.warn('保存组绑卡进度失败', e);
    }
  }

  function restoreGroup() {
    try {
      const raw = localStorage.getItem(GROUP_STORAGE_KEY);
      if (!raw) {
        return;
      }
      const data = JSON.parse(raw);
      state.group = {
        steps: Array.isArray(data.steps) ? data.steps.map(normalizeStep) : [],
        index: Number.isInteger(data.index) ? data.index : 0,
        groupNo: data.groupNo || '',
        bindRoutes: data.bindRoutes || [],
        payload: data.payload || null,
        finished: Boolean(data.finished),
        summary: data.summary || '',
      };
      normalizeRestoredGroup();
    } catch (e) {
      console.warn('恢复组绑卡进度失败', e);
    }
  }

  function normalizeRestoredGroup() {
    if (!state.group.steps.length) {
      clearGroup();
      return;
    }

    const enabledRoutes = (state.group.bindRoutes || []).filter(route => route.enabled !== false);
    const enabledRouteCodes = new Set(enabledRoutes.map(route => route.channelCode));
    const hasUnknownStep = state.group.steps.some(step => !enabledRouteCodes.has(step.channelCode));
    const allFinished = state.group.steps.every(step => step.stage === STEP_STAGE.COMPLETED);

    if (state.group.finished || allFinished || hasUnknownStep) {
      clearGroup();
      return;
    }

    if (state.group.index < 0 || state.group.index >= state.group.steps.length) {
      state.group.index = 0;
    }
  }

  function clearGroup() {
    state.group = {
      steps: [],
      index: 0,
      groupNo: '',
      bindRoutes: [],
      payload: null,
      finished: false,
      summary: '',
    };
    persistGroup();
  }

  function buildStepsFromRoutes() {
    const routes = state.group.bindRoutes || [];
    return routes.filter(route => route.enabled !== false).map(createStep);
  }

  function currentGroupStep() {
    return state.group.steps[state.group.index] || null;
  }

  function hasNextStep() {
    return state.group.index < state.group.steps.length - 1;
  }

  function getActiveChannelCode() {
    if (state.group.finished && state.group.steps.length) {
      return state.group.steps[state.group.steps.length - 1].channelCode;
    }
    return currentGroupStep()?.channelCode || '';
  }

  function getCurrentRoute() {
    const activeChannelCode = getActiveChannelCode();
    if (!activeChannelCode) {
      return null;
    }
    const routes = state.group.bindRoutes || [];
    return routes.find(route => route.channelCode === activeChannelCode) || null;
  }

  function getRouteBindMode(route) {
    const supportBindModes = Array.isArray(route?.supportBindModes) ? route.supportBindModes : [];
    return supportBindModes[0] || '';
  }

  function syncBindModeToCurrentRoute() {
    const route = getCurrentRoute();
    const bindModeEl = document.getElementById('bt-bindMode');
    if (!bindModeEl) {
      return;
    }
    const routeBindMode = getRouteBindMode(route);
    if (routeBindMode) {
      bindModeEl.value = routeBindMode;
    }
  }

  function getProgressText() {
    if (!state.group.steps.length) {
      return '当前位置：未开始';
    }
    if (state.group.finished) {
      return `当前位置：已完成（共 ${state.group.steps.length} 步）`;
    }
    const current = Math.min(state.group.index + 1, state.group.steps.length);
    return `当前位置：步骤 ${current}/${state.group.steps.length}`;
  }

  function getStageLabel(stage) {
    const map = {
      INIT: '步骤1-待发起',
      WAIT_QUERY: '步骤1-待查询',
      RESULT_READY: '步骤2-待解析',
      ACTION_READY: '步骤2-待操作',
      COMPLETED: '步骤3-可继续下一通道',
    };
    return map[stage] || stage || '-';
  }

  function isInputCodeAction(nextAction) {
    return nextAction === 'INPUT_CODE';
  }

  function isRedirectAction(nextAction) {
    return nextAction === 'REDIRECT' || isOauthAction(nextAction);
  }

  function isOauthAction(nextAction) {
    return nextAction === 'OAUTH';
  }

  function isAdvanceAction(nextAction) {
    return nextAction === 'INITIATE_NEXT' || nextAction === 'SKIPPED' || nextAction === 'DONE' || isRetryAction(nextAction);
  }

  function isRetryAction(nextAction) {
    return nextAction === 'INITIATE_RETRY';
  }

  function isFinalLikeAction(nextAction, status) {
    return isAdvanceAction(nextAction) || status === 'SUCCESS' || status === 'FAILED';
  }

  function snapshotPayload() {
    syncBindModeToCurrentRoute();
    return {
      userId: Number(document.getElementById('bt-userId')?.value || 0),
      bindMode: document.getElementById('bt-bindMode')?.value || '',
      cardType: document.getElementById('bt-cardType')?.value || 'DEBIT',
      bankCardNo: document.getElementById('bt-bankCardNo')?.value || '',
      bankName: document.getElementById('bt-bankName')?.value || '',
      bankShortName: document.getElementById('bt-bankShortName')?.value || '',
      bankCnaps: document.getElementById('bt-bankCnaps')?.value || '',
      mobile: document.getElementById('bt-mobile')?.value || '',
      userName: document.getElementById('bt-userName')?.value || '',
      idCardNo: document.getElementById('bt-idCardNo')?.value || '',
      clientIp: document.getElementById('bt-clientIp')?.value || '',
      bizOrderNo: document.getElementById('bt-bizOrderNo')?.value || ui.random('BB'),
    };
  }

  function pushResult(title, data) {
    state.results.unshift({ time: ui.nowLocal(), title, data });
    const box = document.getElementById('bt-results');
    if (box) {
      box.innerHTML = ui.renderResultList();
    }
  }

  function pushApiLog(title, payload) {
    state.apiLogs.unshift({
      time: ui.nowLocal(),
      title,
      status: typeof payload === 'string' ? payload : (payload?.status || '-'),
    });
    if (state.apiLogs.length > 30) {
      state.apiLogs.length = 30;
    }
    const box = document.getElementById('bt-api-logs');
    if (box) {
      box.innerHTML = ui.renderApiLogList();
    }
  }

  async function callApi(logTitle, url, data) {
    const response = await http.post(url, data);
    pushApiLog(logTitle, response == null ? { status: 'ERROR' } : { status: response.status || '-' });
    return response;
  }

  function updateStepFromResponse(step, response) {
    step.status = response.status || step.status;
    step.bindOrderNo = response.bindOrderNo || step.bindOrderNo;
    step.redirectUrl = response.redirectUrl || step.redirectUrl;
    step.nextAction = response.nextAction || step.nextAction;
    step.message = response.message || step.message || '';
    step.lastResponse = response;
  }

  function syncGroupFromResponse(response) {
    if (!response) {
      return;
    }
    if (response.groupNo) {
      state.group.groupNo = response.groupNo;
    }
    if (response.currentChannelCode) {
      const idx = state.group.steps.findIndex(step => step.channelCode === response.currentChannelCode);
      if (idx >= 0) {
        state.group.index = idx;
      }
    }
  }

  function moveStepToWaitQuery(step, fallbackMessage) {
    step.stage = STEP_STAGE.WAIT_QUERY;
    step.message = fallbackMessage || step.message || '发起绑卡成功，请查询当前通道结果';
  }

  function completeCurrentStep(step, fallbackMessage) {
    step.stage = STEP_STAGE.COMPLETED;
    step.message = fallbackMessage || step.message || (hasNextStep() ? '当前通道已完成，可进入下一通道' : '本次绑卡组已完成');
  }

  function applyPostActionState(step, response, fallbackMessage) {
    if (response && isFinalLikeAction(response.nextAction, response.status)) {
      completeCurrentStep(step, fallbackMessage);
      return;
    }
    moveStepToWaitQuery(step, fallbackMessage);
  }

  async function bootstrap() {
    const data = await http.get('/test/bootstrap');
    state.bootstrap = data || { bindModes: [] };
    restoreGroup();
    render();
  }

  function render() {
    const currentRoute = getCurrentRoute();
    const currentRouteBindMode = getRouteBindMode(currentRoute);
    const currentChannelLabel = getActiveChannelCode() || '未开始';
    root.innerHTML = `
      <div class="bt-grid">
        <div>
          <div class="phone-sim">
            <div class="phone-screen">
              <div class="h5-header">绑卡</div>
              <div class="h5-body">${ui.phoneContent()}</div>
            </div>
          </div>
        </div>

        <div>
          <div class="card">
            <div class="card-header"><span class="card-title">规则流程</span></div>
            <div class="card-body">
              ${ui.renderRuleFlow()}
              <div class="flow-caption" style="margin-top:12px;">当前规则位置：${ui.escape(getProgressText())}</div>
            </div>
          </div>

          <div class="bt-dual-grid">
            <div class="card">
            <div class="card-header">
              <span class="card-title">绑卡参数</span>
            </div>
            <div class="card-body">
              <div class="panel-desc">每个通道固定按“发起绑卡 → 查询绑卡结果 → 解析结果/执行动作 → 成功后进入下一通道”推进。</div>
              <div class="form-grid" style="margin-bottom:16px;">
                <div class="form-item"><label>当前通道</label><input value="${ui.escape(currentChannelLabel)}" disabled></div>
                <div class="form-item"><label>当前规则绑卡模式</label><input value="${ui.escape(currentRouteBindMode || '-')}" disabled></div>
              </div>
              <div class="form-grid">
                <div class="form-item"><label>用户ID</label><input id="bt-userId" value="10001"></div>
                <div class="form-item"><label>绑卡模式</label><select id="bt-bindMode">${(state.bootstrap?.bindModes || []).map(item => `<option value="${ui.escape(item.value)}" ${item.value === currentRouteBindMode ? 'selected' : ''}>${ui.escape(item.label)}</option>`).join('')}</select></div>
                <div class="form-item"><label>卡类型</label><select id="bt-cardType"><option value="DEBIT">借记卡</option><option value="CREDIT">信用卡</option></select></div>
                  <div class="form-item span2"><label>银行卡号</label><input id="bt-bankCardNo" ></div>
                  <div class="form-item"><label>开户行名称</label><input id="bt-bankName" ></div>
                  <div class="form-item"><label>银行简称</label><input id="bt-bankShortName" ></div>
                  <div class="form-item"><label>联行号(可选)</label><input id="bt-bankCnaps"></div>
                  <div class="form-item"><label>预留手机号</label><input id="bt-mobile"></div>
                  <div class="form-item"><label>持卡人姓名</label><input id="bt-userName" ></div>
                  <div class="form-item"><label>身份证号</label><input id="bt-idCardNo" ></div>
                  <div class="form-item"><label>请求IP</label><input id="bt-clientIp" value="127.0.0.1" placeholder="必填，如 127.0.0.1"></div>
                  <div class="form-item"><label>业务订单号</label><div class="input-action-row"><input id="bt-bizOrderNo" value="${ui.escape(ui.random('BB'))}"><button class="btn btn-sm" id="btn-gen-biz">生成</button></div></div>
                </div>
                <div class="panel-actions">
                  <button class="btn btn-primary" id="btn-initiate">${state.group.steps.length && !state.group.finished ? '重新开始绑卡' : '开始绑卡'}</button>
                  <button class="btn" id="btn-bootstrap">刷新规则</button>
                  <button class="btn" id="btn-clear-progress">清空进度</button>
                </div>
              </div>
            </div>

            <div class="card">
              <div class="card-header"><span class="card-title">日志输出</span></div>
              <div class="card-body"><div id="bt-api-logs">${ui.renderApiLogList()}</div></div>
            </div>
          </div>

          <div class="card">
            <div class="card-header"><span class="card-title">执行进度</span></div>
            <div class="card-body">${ui.renderGroupTable()}</div>
          </div>

          <div class="card">
            <div class="card-header"><span class="card-title">结果/日志</span></div>
            <div class="card-body"><div id="bt-results">${ui.renderResultList()}</div></div>
          </div>
        </div>
      </div>
    `;

    bindEvents();
    syncBindModeToCurrentRoute();
  }

  function bindEvents() {
    const genBiz = document.getElementById('btn-gen-biz');
    if (genBiz) {
      genBiz.onclick = () => {
        document.getElementById('bt-bizOrderNo').value = ui.random('BB');
      };
    }

    const initiate = document.getElementById('btn-initiate');
    if (initiate) {
      initiate.onclick = onInitiate;
    }

    const refreshRule = document.getElementById('btn-bootstrap');
    if (refreshRule) {
      refreshRule.onclick = bootstrap;
    }

    const clearProgress = document.getElementById('btn-clear-progress');
    if (clearProgress) {
      clearProgress.onclick = () => {
        clearGroup();
        render();
      };
    }

    const phoneOpen = document.getElementById('ph-open');
    if (phoneOpen) {
      phoneOpen.onclick = () => {
        const step = currentGroupStep();
        if (step?.redirectUrl) {
          window.open(step.redirectUrl, '_blank');
        }
      };
    }

    const phoneQuery = document.getElementById('ph-query');
    if (phoneQuery) {
      phoneQuery.onclick = () => queryCurrentStep();
    }

    const phoneParse = document.getElementById('ph-parse');
    if (phoneParse) {
      phoneParse.onclick = parseCurrentStepResult;
    }

    const phoneStart = document.getElementById('ph-start');
    if (phoneStart) {
      phoneStart.onclick = executeCurrentStep;
    }

    const phoneConfirm = document.getElementById('ph-confirm');
    if (phoneConfirm) {
      phoneConfirm.onclick = onConfirmCurrentStep;
    }

    const phoneAdvance = document.getElementById('ph-advance');
    if (phoneAdvance) {
      phoneAdvance.onclick = onAdvanceStep;
    }

    const phoneRetry = document.getElementById('ph-retry');
    if (phoneRetry) {
      phoneRetry.onclick = executeCurrentStep;
    }

    const phoneFinish = document.getElementById('ph-finish');
    if (phoneFinish) {
      phoneFinish.onclick = () => finishGroup('本次绑卡组标记完结');
    }

    const phoneClear = document.getElementById('ph-clear');
    if (phoneClear) {
      phoneClear.onclick = () => {
        clearGroup();
        render();
      };
    }
  }

  async function onInitiate() {
    const payload = snapshotPayload();
    const groupResponse = await callApi('创建绑卡组', '/test/bind/group/create', payload);
    if (!groupResponse?.groupNo) {
      toast('创建绑卡组失败', 'error');
      return;
    }
    const bindRoutes = Array.isArray(groupResponse.bindRoutes) ? groupResponse.bindRoutes : [];
    payload.bindMode = getRouteBindMode(bindRoutes[0]) || payload.bindMode;

    state.group = {
      steps: [],
      index: 0,
      groupNo: groupResponse.groupNo,
      bindRoutes,
      payload,
      finished: false,
      summary: '',
    };
    state.group.steps = buildStepsFromRoutes();

    if (!state.group.steps.length) {
      toast('当前没有可执行的绑卡规则', 'error');
      render();
      return;
    }

    persistGroup();
    pushResult('创建绑卡组', groupResponse);
    render();
  }

  async function executeCurrentStep() {
    const step = currentGroupStep();
    if (!step) {
      finishGroup('本次绑卡组执行完结');
      return;
    }

    step.status = 'PENDING';
    step.message = `开始发起 ${step.channelCode} 通道绑卡`;
    persistGroup();
    render();

    const request = Object.assign({}, state.group.payload, {
      groupNo: state.group.groupNo,
      channelCode: step.channelCode,
      bindMode: getRouteBindMode(getCurrentRoute()) || state.group.payload.bindMode,
    });
    const response = await callApi(`发起绑卡-${step.channelCode}`, '/test/bind/initiate', request);
    if (!response) {
      step.status = 'FAILED';
      step.message = '发起绑卡失败';
      persistGroup();
      render();
      return;
    }

    pushResult(`发起绑卡-${step.channelCode}`, response);
    syncGroupFromResponse(response);
    updateStepFromResponse(step, response);

    step.stage = STEP_STAGE.RESULT_READY;
    step.message = response.message || '已收到发起结果，请先解析结果';

    persistGroup();
    render();
  }

  async function queryCurrentStep() {
    const step = currentGroupStep();
    if (!step?.bindOrderNo) {
      toast('当前步骤还没有绑卡单号', 'error');
      return;
    }

    const response = await callApi(`查询绑卡结果-${step.channelCode}`, '/test/bind/query', { bindOrderNo: step.bindOrderNo });
    if (!response) {
      return;
    }

    pushResult(`查询绑卡-${step.channelCode}`, response);
    syncGroupFromResponse(response);
    updateStepFromResponse(step, response);
    step.stage = STEP_STAGE.RESULT_READY;
    step.message = response.message || '查询结果已返回，请解析结果';

    persistGroup();
    render();
  }

  function parseCurrentStepResult() {
    const step = currentGroupStep();
    const response = step?.lastResponse;
    if (!step || !response) {
      toast('当前没有可解析的结果', 'error');
      return;
    }

    if (isFinalLikeAction(response.nextAction, response.status)) {
      completeCurrentStep(step, response.message || '绑卡结果成功，可进入下一通道');
    } else if (isInputCodeAction(response.nextAction)) {
      step.stage = STEP_STAGE.ACTION_READY;
      step.message = response.message || '请输入验证码完成当前通道绑卡';
    } else if (isRedirectAction(response.nextAction)) {
      step.stage = STEP_STAGE.ACTION_READY;
      step.message = response.message || (isOauthAction(response.nextAction) ? '请跳转授权页面完成授权' : '请跳转三方页面完成绑卡');
    } else {
      step.stage = STEP_STAGE.ACTION_READY;
      step.message = response.message || '当前结果仍需继续查询';
    }

    persistGroup();
    render();
  }

  async function onConfirmCurrentStep() {
    const step = currentGroupStep();
    if (!step?.bindOrderNo) {
      toast('当前步骤还没有绑卡单号', 'error');
      return;
    }

    const smsCode = document.getElementById('ph-sms')?.value || '';
    const response = await callApi(`提交验证码-${step.channelCode}`, '/test/bind/confirm', { bindOrderNo: step.bindOrderNo, smsCode });
    if (!response) {
      return;
    }

    pushResult(`确认绑卡-${step.channelCode}`, response);
    syncGroupFromResponse(response);
    updateStepFromResponse(step, response);
    applyPostActionState(step, response, response.message || '验证码提交成功，请继续查询绑卡结果');
    persistGroup();
    render();
  }

  async function onAdvanceStep() {
    if (!hasNextStep()) {
      finishGroup('本次绑卡组标记完结');
      return;
    }

    if (!state.group.groupNo) {
      toast('当前组号不存在，无法进入下一通道', 'error');
      return;
    }

    const nextIndex = state.group.index + 1;
    const nextStep = state.group.steps[nextIndex];
    state.group.index = nextIndex;
    persistGroup();
    render();
    await executeCurrentStep();
  }

  function finishGroup(summary) {
    state.group.finished = true;
    state.group.summary = summary;
    persistGroup();
    render();
  }

  bootstrap();
})();
