/* ================================================================
 * VShop 商城 · 共享逻辑（vshop-common.js）
 * 约定：金额后端单位为分（int），前端 fen2yuan 展示；
 *      鉴权 Authorization: Bearer <token>；401/1008 → 清凭据跳独立登录页。
 * 依赖：页面需先引入 ../lib/qrcode.min.js，并包含
 *      #toastBox、#checkoutMask>#checkoutModal、#cashierMask>#cashierModal、
 *      #socialLoading>#socialLoadingText 等公共容器。
 * ================================================================ */
'use strict';

/* ---------- 常量与元数据 ---------- */
const API = '';
const TOKEN_KEY = 'vshop_token';
const REFRESH_KEY = 'vshop_refresh';
const USER_KEY = 'vshop_user';

const DELIVERY_META = {
  virtual_code:  { label:'兑换码',   mark:'CD-KEY', tag:'自动发码', grad:['#2b50ed','#1f3cc4'], note:'支付成功后系统自动发放兑换码，可在「我的订单」查看。' },
  virtual_rights:{ label:'虚拟权益', mark:'VIP',    tag:'自动开通', grad:['#0e8f82','#0ea5a4'], note:'支付成功后权益自动开通到您的账号，无需人工介入。' },
  channel_api:   { label:'API 商品', mark:'API',    tag:'API 交付', grad:['#3b3f8f','#7048e8'], note:'支付成功后系统自动向交付渠道开通，交付内容见「我的订单」。' },
  email:         { label:'电子书',   mark:'E-BOOK', tag:'邮件秒发', grad:['#c2410c','#e8590c'], note:'支付成功后商品将自动发送至您填写的邮箱，含下载链接（7 天有效）。' },
  express:       { label:'实体商品', mark:'SHIP',   tag:'物流发货', grad:['#155a94','#1971c2'], note:'支付成功后商家发货，可在订单详情查看物流轨迹。' }
};
const ORDER_STATUS = {
  CREATED: {text:'待支付', cls:'b-orange'},  PAID: {text:'已支付', cls:'b-blue'},
  DELIVERED:{text:'已发货', cls:'b-teal'},   COMPLETED: {text:'已完成', cls:'b-green'},
  CANCELED: {text:'已取消', cls:'b-gray'},   CLOSED: {text:'已关闭', cls:'b-gray'},
  REFUNDED: {text:'已退款', cls:'b-red'}
};
/* 支付方式由 trade.pay.visible-channels 配置驱动（GET /api/v1/trade/pay-channels 下发，启动时加载） */
const CHANNEL_DOT = { mock:'#8a90a0', alipay:'#1677ff', wechat:'#2ba245', ltzf:'#e4393c' };
let PAY_CHANNELS = [
  {code:'ltzf',   name:'蓝兔支付', dot:'#e4393c'}
];
async function loadPayChannels() {
  try {
    const list = await api('/api/v1/trade/pay-channels');
    if (list && list.length) PAY_CHANNELS = list.map(c => ({ code: c.code, name: c.name, dot: CHANNEL_DOT[c.code] || '#8a90a0' }));
  } catch (_) { /* 接口异常时保留兜底列表 */ }
}
const GRAD_FALLBACKS = [['#e4393c','#ff5000'],['#0e8f82','#2dd4bf'],['#e8590c','#f08c00'],['#7048e8','#9775fa'],['#1971c2','#4dabf7'],['#d6336c','#f06595']];

/* ---------- 工具 ---------- */
const $ = id => document.getElementById(id);
const fen2yuan = fen => (fen == null ? '0.00' : (fen / 100).toFixed(2));
const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const fmtTime = t => { if (!t) return '-'; const d = new Date(t); return isNaN(d) ? String(t) : d.toLocaleString('zh-CN', {hour12:false}); };
const gradOf = (id, type) => { const g = (DELIVERY_META[type] || {}).grad || GRAD_FALLBACKS[(id || 0) % GRAD_FALLBACKS.length]; return `linear-gradient(135deg, ${g[0]}, ${g[1]})`; };
const authed = () => !!localStorage.getItem(TOKEN_KEY);
const userInfo = () => { try { return JSON.parse(localStorage.getItem(USER_KEY) || 'null'); } catch (_) { return null; } };
const isAuthCode = (code, info) => code === '1008' || (info || '').includes('登录');
const extractDownloadUrl = content => {
  const m = /https?:\/\/[^\s"'<>]*\/api\/v1\/trade\/download\/[A-Za-z0-9]+/.exec(String(content || ''));
  return m ? m[0] : null;
};

/* ---------- 登录跳转（独立登录页 + 回跳） ---------- */
function isSafeRedirect(p) { return /^\/?[A-Za-z0-9_-]+\.html(\?.*)?$/.test(String(p || '')); }
/* 当前页地址（文件名 + query），作为登录后的回跳目标 */
function currentBackUrl() {
  return location.pathname.split('/').pop() + (location.search || '');
}
/* 跳独立登录页；back 为回跳地址（缺省用当前页） */
function goLogin(back) {
  const target = back && isSafeRedirect(back) ? back : currentBackUrl();
  location.href = 'login.html?redirect=' + encodeURIComponent(target);
}
/* 登录成功后的回跳：优先 sessionStorage（社交登录跨跳保留），其次 URL redirect 参数 */
function afterLoginRedirect() {
  const stored = sessionStorage.getItem('vshop_redirect');
  if (stored && isSafeRedirect(stored)) {
    sessionStorage.removeItem('vshop_redirect');
    location.href = stored;
    return true;
  }
  const p = new URLSearchParams(location.search).get('redirect');
  if (p && isSafeRedirect(p)) { location.href = p; return true; }
  return false;
}

/* ---------- Toast / Modal ---------- */
function toast(msg, type) {
  const el = document.createElement('div');
  el.className = 'toast' + (type ? ' ' + type : '');
  el.textContent = msg;
  $('toastBox').appendChild(el);
  setTimeout(() => { el.style.opacity = '0'; el.style.transition = 'opacity .3s'; setTimeout(() => el.remove(), 320); }, 2600);
}
function openModal(id) { $(id).classList.add('on'); }
function closeModal(id) { $(id).classList.remove('on'); if (id === 'cashierMask') stopCashierPoll(); }

/* ---------- API（401/1008 统一跳登录页） ---------- */
/* 静默续签：accessToken 30 分钟过期，用 refreshToken 换新令牌对（后端旋转续期：旧 refreshToken 用后即删）
 * 单飞 Promise 防并发：多个请求同时 401 时只发一次刷新，其余等待复用 */
let refreshingPromise = null;
async function refreshAccessToken() {
  const rt = localStorage.getItem(REFRESH_KEY);
  if (!rt) return false;
  if (!refreshingPromise) {
    refreshingPromise = (async () => {
      try {
        const res = await fetch(API + '/api/v1/auth/refresh-token', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ refreshToken: rt })
        });
        if (!res.ok) return false;
        const j = await res.json().catch(() => null);
        if (!j || j.code !== '0000' || !j.data || !j.data.accessToken) return false;
        localStorage.setItem(TOKEN_KEY, j.data.accessToken);
        if (j.data.refreshToken) localStorage.setItem(REFRESH_KEY, j.data.refreshToken);
        return true;
      } catch (_) { return false; }
      finally { setTimeout(() => { refreshingPromise = null; }, 0); }
    })();
  }
  return refreshingPromise;
}
async function api(path, opt) {
  opt = opt || {};
  const doFetch = () => {
    const headers = { 'Content-Type': 'application/json' };
    const token = localStorage.getItem(TOKEN_KEY);
    if (token) headers['Authorization'] = 'Bearer ' + token;
    return fetch(API + path, {
      method: opt.method || 'GET',
      headers,
      body: opt.body !== undefined ? JSON.stringify(opt.body) : undefined
    });
  };
  let res = await doFetch();
  let j = null; try { j = await res.json(); } catch (_) {}
  /* 登录态失效（401 / 1008 / 过期提示）：先用 refreshToken 静默续签，成功则重试原请求一次 */
  if ((res.status === 401 || (j && isAuthCode(j.code, j.info)))
      && !opt.__retried && localStorage.getItem(REFRESH_KEY)) {
    if (await refreshAccessToken()) return api(path, { ...opt, __retried: true });
    handleAuthInvalid();
    throw new Error('请先登录');
  }
  if (res.status === 401) { handleAuthInvalid(); throw new Error('请先登录'); }
  if (!res.ok) throw new Error((j && j.info) || ('HTTP ' + res.status));
  if (j.code === '0000') return j.data;
  if (isAuthCode(j.code, j.info)) { handleAuthInvalid(); throw new Error('请先登录'); }
  throw new Error(j.info || ('错误码 ' + j.code));
}
/* 登录态失效：清凭据 → 跳独立登录页（登录后回跳原页） */
function handleAuthInvalid() {
  localStorage.removeItem(TOKEN_KEY); localStorage.removeItem(USER_KEY); localStorage.removeItem(REFRESH_KEY);
  goLogin();
}
/* 带登录态保护的调用：未登录/失效先跳登录页，不再走默认处理 */
async function requireAuthApi(path, opt) {
  if (!authed()) { goLogin(); throw new Error('请先登录'); }
  return api(path, opt);
}

/* ================================================================
 * 社交登录（GitHub 回调自动登录/绑定）
 * ================================================================ */
const GH_OCTOCAT = '<svg width="18" height="18" viewBox="0 0 16 16" fill="#fff"><path d="M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27s1.36.09 2 .27c1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.01 8.01 0 0 0 16 8c0-4.42-3.58-8-8-8Z"/></svg>';
/* GitHub 登录入口（登录页/引导条共用）：把回跳地址挂到 sessionStorage，授权回来登录成功后自动续接 */
async function githubLogin() {
  try {
    const redirectParam = new URLSearchParams(location.search).get('redirect');
    if (redirectParam && isSafeRedirect(redirectParam)) sessionStorage.setItem('vshop_redirect', redirectParam);
    const d = await api('/api/v1/auth/social-auth-url?platform=social_github');
    /* state 即回调路由标识：覆盖授权 URL 中网关生成的随机 state，确保 302 落回商城页 */
    let url = d.authorizeUrl.replace(/([?&])state=[^&]*/, '$1state=vshop');
    if (!/state=/.test(url)) url += (url.includes('?') ? '&' : '?') + 'state=vshop';
    location.href = url;
  } catch (e) { toast(e.message, 'err'); }
}
async function saveLogin(d) {
  localStorage.setItem(TOKEN_KEY, d.accessToken);
  if (d.refreshToken) localStorage.setItem(REFRESH_KEY, d.refreshToken);
  localStorage.setItem(USER_KEY, JSON.stringify({ userId: d.userId, username: d.username, nickname: d.nickname }));
  /* 首次社交登录续接：登录成功后自动绑定挂起的社交账号并换票重登 */
  const pending = sessionStorage.getItem('pending_social_bind');
  if (pending) {
    sessionStorage.removeItem('pending_social_bind');
    try {
      const pb = JSON.parse(pending);
      await api('/api/v1/auth/social/bind', { method: 'POST', body: { platform: pb.platform, socialCode: pb.socialCode } });
      const d2 = await api('/api/v1/auth/login', { method: 'POST', body: { loginType: pb.platform, socialCode: pb.socialCode } });
      toast('社交账号绑定成功', 'ok');
      return saveLogin(d2);
    } catch (e) { toast('社交账号绑定失败：' + e.message, 'err'); }
  }
  toast('欢迎回来，' + (d.nickname || d.username) + '！', 'ok');
  /* 回跳：社交登录跨跳走 sessionStorage；普通登录走 URL redirect；都没挂则由页面钩子接管 */
  if (afterLoginRedirect()) return;
  if (typeof window.onVshopLogin === 'function') window.onVshopLogin();
}
/* 社交登录等待遮罩 */
function showSocialLoading(text) { $('socialLoadingText').textContent = text; $('socialLoading').style.display = 'flex'; }
function hideSocialLoading() { $('socialLoading').style.display = 'none'; }
/* GitHub 回调落地：?platform=xx&socialCode=xx → 自动登录（未绑定且已登录则绑定） */
async function handleSocialCallbackParams() {
  const p = new URLSearchParams(location.search);
  const platform = p.get('platform'), socialCode = p.get('socialCode');
  if (!platform || !socialCode) return;
  /* 清掉回调参数（platform/socialCode 已消费），保留 redirect 回跳参数 */
  const redirect = p.get('redirect');
  history.replaceState(null, '', location.pathname + (redirect ? '?redirect=' + encodeURIComponent(redirect) : ''));
  /* 本次回调携带的是全新授权码：清掉历史挂起的绑定上下文（旧授权码已过期，避免登录成功后误重放报错） */
  sessionStorage.removeItem('pending_social_bind');
  /* 授权码换票需 2~5s（后端同步访问 GitHub API），立即给加载反馈避免「无响应」感 */
  const platformName = platform === 'social_github' ? 'GitHub' : '社交账号';
  showSocialLoading('正在完成 ' + platformName + ' 登录，请稍候…');
  try {
    const d = await api('/api/v1/auth/login', { method: 'POST', body: { loginType: platform, socialCode } });
    hideSocialLoading();
    saveLogin(d);
  } catch (e) {
    hideSocialLoading();
    const msg = String(e.message);
    const unbound = msg.includes('1001') || msg.includes('未绑定');
    if (unbound && authed()) {
      try {
        await api('/api/v1/auth/social/bind', { method: 'POST', body: { platform, socialCode } });
        const d = await api('/api/v1/auth/login', { method: 'POST', body: { loginType: platform, socialCode } });
        saveLogin(d); return;
      } catch (e2) { toast(e2.message, 'err'); return; }
    }
    if (unbound && !authed()) {
      /* 兜底（后端自动注册生效后正常不会进入）：挂起绑定上下文，登录后自动续接 */
      sessionStorage.setItem('pending_social_bind', JSON.stringify({ platform, socialCode }));
      toast('首次使用' + platformName + '登录，请先登录已有账号完成绑定', 'err');
      return;
    }
    /* 授权失败（授权码过期/重复使用/网络等）：明确报错引导重试 */
    toast(platformName + '登录失败：' + msg + '。请重新点击「' + platformName + ' 登录」再试一次', 'err');
  }
}

/* ================================================================
 * 下单确认（邮箱 / 地址 / 优惠券 / 支付渠道）——共享流程
 * 页面状态容器 VS：curSku / curProduct / addresses / selAddrNo /
 *                myCoupons / selCouponId / ckPayIdx
 * ================================================================ */
const VS = { curSku: null, curProduct: null, addresses: [], selAddrNo: '', myCoupons: [], selCouponId: null, ckPayIdx: 0, reopenCheckout: false };

async function startCheckout(sku, product) {
  if (!authed()) { sessionStorage.setItem('vshop_pending_sku', String(sku.skuId)); sessionStorage.setItem('vshop_pending_pid', String(product.productId)); goLogin(); return; }
  const m = DELIVERY_META[product.deliveryType] || {};
  let addrHtml = '', couponHtml = '', emailHtml = '';
  if (product.deliveryType === 'email') {
    /* 收件邮箱：默认取地址簿默认地址的邮箱；支持地址 chips 快速切换；
       地址簿无邮箱时引导添加（保存后自动回到本弹窗并回填） */
    let emailPickHtml = '', defaultEmail = '';
    try { VS.addresses = await api('/api/v1/trade/address/list'); } catch (_) { VS.addresses = []; }
    const emailAddrs = (VS.addresses || []).filter(a => a.email);
    if (emailAddrs.length) {
      const def = emailAddrs.find(a => a.isDefault) || emailAddrs[0];
      defaultEmail = def.email;
      emailPickHtml = `<div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:8px">` +
        emailAddrs.map(a => `<div class="pay-chip addr-email-chip${a.email === defaultEmail ? ' on' : ''}" data-no="${esc(a.addressNo)}" title="${esc(a.receiver)} ${esc(a.phone)}" onclick="pickEmailAddr('${esc(a.addressNo)}')">${esc(a.email)}${a.isDefault ? ' · 默认' : ''}</div>`).join('') +
        `<div class="pay-chip" style="border-style:dashed" onclick="addAddrForCheckout()">＋ 地址簿</div></div>`;
    } else {
      emailPickHtml = `<div style="display:flex;gap:10px;align-items:center;margin-top:8px;flex-wrap:wrap">
        <span class="form-tip" style="margin:0">地址簿中暂无带邮箱的地址，可先添加（保存后自动回填）：</span>
        <button type="button" class="btn btn-line" style="padding:6px 14px" onclick="addAddrForCheckout()">＋ 添加地址</button></div>`;
    }
    emailHtml = `<div class="form-item"><label>收件邮箱<span class="req">*</span></label>
      <input type="email" id="ckEmail" value="${esc(defaultEmail)}" placeholder="电子书将发送至该邮箱">
      ${emailPickHtml}
      <div class="form-tip">支付成功后系统自动发送交付邮件（含下载链接，7 天有效）${emailAddrs.length ? ' · 点击下方地址可快速切换收件邮箱' : ''}</div>
      <div class="form-err" id="ckEmailErr"></div></div>`;
  }
  if (product.deliveryType === 'express') {
    try {
      VS.addresses = await api('/api/v1/trade/address/list');
      if (!VS.addresses.length) addrHtml = `<div class="form-item"><label>收货地址<span class="req">*</span></label>
        <div class="form-tip" style="color:var(--brand)">暂无收货地址，请先到「收货地址」页新增</div></div>`;
      else {
        VS.selAddrNo = (VS.addresses.find(a => a.isDefault) || VS.addresses[0]).addressNo;
        addrHtml = `<div class="form-item"><label>收货地址<span class="req">*</span></label>
          ${VS.addresses.map(a => `
            <div class="addr-pick" data-no="${esc(a.addressNo)}" onclick="pickAddr('${a.addressNo}')">
              <div><div class="a-main">${esc(a.receiver)} ${esc(a.phone)}</div>
              <div class="a-sub">${esc(a.province)}${esc(a.city)}${esc(a.region)} ${esc(a.detailAddress)}</div></div>
              ${a.isDefault ? '<span class="tag-default">默认</span>' : ''}
            </div>`).join('')}
          <div class="form-tip">快递快照下单时的收件人信息，发货后可在订单查看物流</div></div>`;
      }
    } catch (_) { addrHtml = '<div class="form-item"><div class="form-tip" style="color:var(--brand)">地址加载失败，请重试</div></div>'; }
  }
  try {
    VS.myCoupons = authed() ? (await api('/api/v1/trade/coupon/mine?status=0&limit=50').catch(() => [])) : [];
  } catch (_) { VS.myCoupons = []; }
  VS.selCouponId = null;
  const basePrice = sku.price * 1;
  const usable = VS.myCoupons.filter(c => basePrice >= (c.minSpend || 0));
  const disabled = VS.myCoupons.filter(c => basePrice < (c.minSpend || 0));
  if (VS.myCoupons.length) {
    const pick = list => list.map(c => `
      <div class="coupon-pick" data-cid="${c.userCouponId}" onclick="pickCoupon(${c.userCouponId})">
        <span>${esc(c.couponName)} <b style="color:var(--price)">-¥${fen2yuan(c.deductAmount)}</b></span>
        <small style="color:var(--ink-3)">满 ¥${fen2yuan(c.minSpend)} 可用</small>
      </div>`).join('');
    couponHtml = `<div class="form-item"><label>优惠券</label>${pick(usable)}
      ${disabled.length ? `<div style="font-size:.76rem;color:var(--ink-3);margin-top:4px">${disabled.length} 张券不满足门槛，不可用</div>` : ''}
      ${!usable.length && !disabled.length ? '<div class="form-tip">暂无可用优惠券</div>' : ''}</div>`;
  }
  $('checkoutModal').innerHTML = `
    <button class="modal-close" onclick="closeModal('checkoutMask')">✕</button>
    <h3><span class="h3-accent">确认订单</span></h3>
    <div style="display:flex;gap:12px;align-items:center;background:var(--bg);border-radius:12px;padding:12px 14px;margin-bottom:18px">
      <div style="width:52px;height:52px;border-radius:9px;background:${gradOf(product.productId, product.deliveryType)};display:flex;align-items:center;justify-content:center;overflow:hidden"><span class="cover-mark" style="font-size:.6rem;letter-spacing:1px">${m.mark || 'STORE'}</span></div>
      <div style="flex:1;min-width:0"><div style="font-weight:600;font-size:.9rem">${esc(product.productName)}</div>
        <div style="color:var(--ink-3);font-size:.78rem;margin-top:3px">${esc(sku.skuName)} · 库存 ${sku.stock}</div></div>
      <div style="color:var(--price);font-weight:800">¥${fen2yuan(sku.price)}</div>
    </div>
    <div class="form-item"><label>购买数量</label>
      <div class="count-ctrl" style="width:130px">
        <button onclick="ckCount(-1)">−</button><span id="ckCountNum">1</span><button onclick="ckCount(1)">＋</button>
      </div></div>
    ${emailHtml}${addrHtml}${couponHtml}
    <div class="form-item"><label>支付方式</label>
      <div class="pay-channels">${PAY_CHANNELS.map((c, i) => `
        <div class="pay-chip${i === 0 ? ' on' : ''}" data-i="${i}" onclick="pickPay(${i})">
          <span class="pay-dot" style="background:${c.dot}"></span>${esc(c.name)}</div>`).join('')}</div>
      <div class="form-tip">可用支付方式由平台统一配置开通，收款经官方渠道完成</div></div>
    <div class="form-item"><label>备注（选填）</label><textarea id="ckRemark" rows="2" placeholder="给商家的留言"></textarea></div>
    <div class="checkout-sum">
      <div class="row"><span>商品金额</span><span id="sumBase">¥${fen2yuan(basePrice)}</span></div>
      <div class="row"><span>优惠券抵扣</span><span id="sumDiscount" style="color:var(--ok)">-¥0.00</span></div>
      <div class="row final"><span>应付</span><b id="sumFinal">${fen2yuan(basePrice)}</b></div>
    </div>
    <button class="btn btn-pri btn-block" style="margin-top:16px" id="ckSubmit" onclick="submitOrder()">提交订单</button>`;
  VS.curSku = sku; VS.curProduct = product;
  VS.ckPayIdx = 0;
  openModal('checkoutMask');
}
function pickAddr(no) {
  VS.selAddrNo = no;
  document.querySelectorAll('#checkoutModal .addr-pick').forEach(el => el.classList.toggle('on', el.dataset.no === no));
}
/* 虚拟商品：点击地址 chips 快速切换收件邮箱 */
function pickEmailAddr(no) {
  const a = (VS.addresses || []).find(x => x.addressNo === no);
  if (!a || !a.email) return;
  const input = $('ckEmail');
  if (input) input.value = a.email;
  const err = $('ckEmailErr'); if (err) err.style.display = 'none';
  document.querySelectorAll('#checkoutModal .addr-email-chip').forEach(el => el.classList.toggle('on', el.dataset.no === no));
}
/* 虚拟商品下单缺邮箱地址：本页拉起地址表单（保存后自动重回下单）；
   详情页无地址表单 → 挂起购买意图跳首页地址页，添加后自动续接下单 */
function addAddrForCheckout() {
  if (typeof openAddrForm === 'function' && $('addrMask')) {
    closeModal('checkoutMask');
    VS.reopenCheckout = true;
    openAddrForm();
  } else {
    sessionStorage.setItem('vshop_pending_sku', String(VS.curSku.skuId));
    sessionStorage.setItem('vshop_pending_pid', String(VS.curProduct.productId));
    sessionStorage.setItem('vshop_pending_ctx', 'addform');
    location.href = 'index.html?v=addr';
  }
}
/* 跨页恢复：从详情页跳到首页地址页——
   ctx=addform：直接打开地址表单（保存后自动续接下单，见 saveAddr）；
   ctx=checkout：直接拉起挂起的下单弹窗。force=true 由保存地址后回调触发 */
async function resumePendingCheckout(force) {
  if (!authed()) return;
  const ctx = sessionStorage.getItem('vshop_pending_ctx');
  if (!force && !ctx) return;
  if (ctx === 'addform' && !force) {
    sessionStorage.removeItem('vshop_pending_ctx');
    VS.reopenCheckout = true;
    if (typeof openAddrForm === 'function') openAddrForm();
    return;
  }
  sessionStorage.removeItem('vshop_pending_ctx');
  const pid = Number(sessionStorage.getItem('vshop_pending_pid'));
  const skuId = Number(sessionStorage.getItem('vshop_pending_sku'));
  if (!pid || !skuId) return;
  sessionStorage.removeItem('vshop_pending_sku');
  sessionStorage.removeItem('vshop_pending_pid');
  try {
    const p = await api(`/api/v1/product/detail?id=${pid}`);
    VS.curProduct = p;
    const sku = (p.skus || []).find(s => s.skuId === skuId) || (p.skus || []).find(s => s.stock > 0) || (p.skus || [])[0];
    if (sku) startCheckout(sku, p);
  } catch (_) { /* 详情失效则忽略挂起意图 */ }
}
function pickCoupon(id) {
  VS.selCouponId = VS.selCouponId === id ? null : id;
  document.querySelectorAll('#checkoutModal .coupon-pick').forEach(el => {
    const match = Number(el.dataset.cid) === id;
    el.classList.toggle('on', match && VS.selCouponId === id);
  });
  updateCheckoutSum();
}
function pickPay(i) {
  VS.ckPayIdx = i;
  document.querySelectorAll('#checkoutModal .pay-chip').forEach(el => el.classList.toggle('on', Number(el.dataset.i) === i));
}
function ckCount(d) {
  const sku = VS.curSku, el = $('ckCountNum');
  const n = Math.max(1, Math.min((parseInt(el.textContent) || 1) + d, sku.stock || 1, 10));
  el.textContent = n;
  const c = VS.myCoupons.find(x => x.userCouponId === VS.selCouponId);
  if (c && sku.price * n < (c.minSpend || 0)) { VS.selCouponId = null; toast('数量变化后优惠券不满足门槛，已移除', 'err'); }
  updateCheckoutSum();
}
function updateCheckoutSum() {
  const sku = VS.curSku, n = parseInt($('ckCountNum').textContent) || 1;
  const base = sku.price * n;
  const c = VS.myCoupons.find(x => x.userCouponId === VS.selCouponId);
  const deduct = c ? (c.deductAmount || 0) : 0;
  $('sumBase').textContent = '¥' + fen2yuan(base);
  $('sumDiscount').textContent = '-¥' + fen2yuan(deduct);
  $('sumFinal').textContent = fen2yuan(Math.max(base - deduct, 1));
}
async function submitOrder() {
  const sku = VS.curSku, product = VS.curProduct;
  const count = parseInt($('ckCountNum').textContent) || 1;
  const body = { skuId: sku.skuId, count, remark: $('ckRemark').value.trim() || null,
                 payChannel: PAY_CHANNELS[VS.ckPayIdx || 0].code || null };
  if (product.deliveryType === 'email') {
    const email = $('ckEmail').value.trim();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      const err = $('ckEmailErr'); err.textContent = '请填写正确的邮箱地址（如 reader@qq.com）'; err.style.display = 'block'; return;
    }
    body.email = email;
  }
  if (product.deliveryType === 'express') {
    if (!VS.addresses.length) return toast('请先新增收货地址', 'err');
    body.addressNo = VS.selAddrNo;
  }
  if (VS.selCouponId) body.userCouponId = VS.selCouponId;
  const btn = $('ckSubmit'); btn.disabled = true; btn.textContent = '下单中…';
  try {
    const order = await api('/api/v1/trade/order/create', { method: 'POST', body });
    closeModal('checkoutMask');
    openCashier(order);
  } catch (e) {
    toast(e.message, 'err');
    btn.disabled = false; btn.textContent = '提交订单';
  }
}

/* ================================================================
 * 收银台（二维码 + 轮询 + 主动查单补偿）——共享流程
 * ================================================================ */
function openCashier(order) {
  const ch = PAY_CHANNELS.find(c => c.code === order.channelCode) || { name: order.channelCode, dot: '#9aa1b0' };
  $('cashierModal').innerHTML = `
    <button class="modal-close" onclick="closeModal('cashierMask')">✕</button>
    <h3><span class="h3-accent">收银台</span></h3>
    <div class="cashier-amount">
      <div class="amt">${fen2yuan(order.payPrice)}</div>
      <div class="ch">订单号 ${esc(order.orderNo)} · ${esc(ch.name)}</div>
    </div>
    <div class="cashier-body" id="cashierBody"></div>
    <div class="cashier-actions" id="cashierActions"></div>
    <div class="cashier-note" id="cashierNote"></div>`;
  openModal('cashierMask');
  renderCashierWaiting(order);
}
function renderCashierWaiting(order) {
  const body = $('cashierBody');
  const qrText = order.prepayInfo || order.payUrl || '';
  /* 蓝兔 Native 收款返回微信原生收款码（wxp://），仅微信可扫；http 链接为聚合收银页 */
  const isWechatCode = qrText && (qrText.startsWith('weixin://') || qrText.startsWith('wxp://'));
  const scanHint = isWechatCode ? '请使用微信「扫一扫」识别二维码完成支付'
    : qrText ? '请使用微信或支付宝「扫一扫」识别二维码完成支付' : '';
  body.innerHTML = `
    ${qrText ? `<div class="pay-qrcode" id="payQr"></div>` : ''}
    ${scanHint ? `<div class="scan-hint">${scanHint}</div>` : ''}
    <div class="pay-countdown">支付剩余时间 <b id="payLeft">15:00</b>（超时订单自动关闭并回补库存）</div>
    <div class="pay-status"><span class="pulse"></span><span id="payStatusText">等待支付中…（每 10 秒自动查询支付结果）</span></div>`;
  if (qrText && window.qrcode) { try { const qr = qrcode(0, 'M'); qr.addData(qrText); qr.make(); $('payQr').innerHTML = qr.createImgTag(); } catch (_) { $('payQr').textContent = qrText; } }
  else if (qrText) $('payQr').textContent = qrText;
  /* 15 分钟支付倒计时：归零停止轮询，提示超时重新下单 */
  startPayCountdown();
  const actions = [];
  if (order.payUrl) actions.push(`<button class="btn btn-line" onclick="window.open('${order.payUrl}','_blank')">打开收银页面</button>`);
  actions.push(`<button class="btn btn-line" onclick="manualConfirmPaid('${order.orderNo}','${order.channelCode}')">我已支付 · 立即确认</button>`);
  $('cashierActions').innerHTML = actions.join('');
  $('cashierNote').textContent = '支付由官方渠道完成收款；支付成功后自动确认交付。若已付款未自动确认，点击「我已支付 · 立即确认」。';
  /* 自动查单：每 10 秒主动查询渠道交易状态（蓝兔查单接口限频约 10 秒/次，5 秒轮询会被拒） */
  stopCashierPoll();
  VS.cashierTimer = setInterval(async () => {
    try { await activeNotify(order.orderNo, order.channelCode, true); } catch (_) {}
  }, 10000);
}
/* 支付倒计时（手动确认循环期间会暂停，超轮未确认后重启续走） */
function startPayCountdown() {
  if (VS.cashierCountdown) { clearInterval(VS.cashierCountdown); VS.cashierCountdown = null; }
  let left = 15 * 60;
  const tick = () => {
    left--;
    const el = $('payLeft');
    if (!el) { clearInterval(VS.cashierCountdown); VS.cashierCountdown = null; return; }
    el.textContent = String(Math.floor(left / 60)).padStart(2, '0') + ':' + String(left % 60).padStart(2, '0');
    if (left <= 60) el.parentElement.classList.add('over');
    if (left <= 0) {
      clearInterval(VS.cashierCountdown); VS.cashierCountdown = null;
      stopCashierPoll();
      $('payStatusText').textContent = '支付已超时';
      $('cashierNote').textContent = '订单支付超时，库存已回补。可重新下单购买。';
      $('cashierActions').innerHTML = `<button class="btn btn-line" onclick="closeModal('cashierMask')">我知道了</button>`;
    }
  };
  VS.cashierCountdown = setInterval(tick, 1000);
}
function stopCashierPoll() {
  if (VS.cashierTimer) { clearInterval(VS.cashierTimer); VS.cashierTimer = null; }
  if (VS.cashierCountdown) { clearInterval(VS.cashierCountdown); VS.cashierCountdown = null; }
}
/* 主动查单确认支付：silent=true 为收银台自动轮询（不弹提示），手动点击按钮才弹查询结果 */
async function activeNotify(orderNo, channel, silent) {
  try {
    const r = await api(`/api/v1/payment/active-notify/${channel || 'mock'}?orderNo=${orderNo}`, { method: 'POST' });
    if (String(r) === 'TRADE_SUCCESS') { if (!silent) toast('支付已确认', 'ok'); cashierSuccess({ orderNo }); return true; }
    if (!silent) toast('查询结果：' + r + '（未支付完成）', 'err');
    return false;
  } catch (e) { if (!silent) toast(e.message, 'err'); return false; }
}
/* 手动确认支付：进入「确认中」状态连续轮询（渠道入账常有几秒延迟，单次查询 TRADE_WAIT 不算失败）；
 * 期间暂停 10 秒自动轮询避免并发限频；查到成功即进入交付页，超轮未查到交回自动轮询兜底 */
async function manualConfirmPaid(orderNo, channel) {
  if (VS.confirmingOrder) return;
  VS.confirmingOrder = orderNo;
  stopCashierPoll();
  const MAX = 6, GAP = 3500;
  const renderBusy = (n) => {
    $('cashierActions').innerHTML = `<button class="btn btn-line" disabled style="opacity:.55;cursor:default">
      <span class="pulse"></span>确认中…（第 ${n}/${MAX} 次查询）</button>`;
    const st = $('payStatusText');
    if (st) st.textContent = '正在确认支付结果…（渠道入账可能有几秒延迟，请勿关闭）';
  };
  try {
    let paid = false;
    for (let i = 1; i <= MAX; i++) {
      renderBusy(i);
      try {
        const r = await api(`/api/v1/payment/active-notify/${channel || 'mock'}?orderNo=${orderNo}`, { method: 'POST' });
        if (String(r) === 'TRADE_SUCCESS') { paid = true; break; }
      } catch (_) { /* 渠道限频/网络抖动：静默重试下一轮 */ }
      if (i < MAX) await new Promise(res => setTimeout(res, GAP));
      /* 用户中途关掉收银台：终止确认循环 */
      if (!$('payStatusText')) return;
    }
    if (paid) { toast('支付已确认', 'ok'); cashierSuccess({ orderNo }); return; }
    /* 超轮未查到：大概率渠道入账延迟，交回 10 秒自动轮询兜底，避免用户反复手点 */
    const st = $('payStatusText');
    if (st) st.textContent = '暂未查询到入账结果（渠道入账可能有延迟）';
    $('cashierNote').textContent = '若你已完成支付，系统会每 10 秒自动查询，确认到账后自动完成交付，无需重复操作；也可稍后再点「再次确认」。';
    $('cashierActions').innerHTML = `<button class="btn btn-line" onclick="manualConfirmPaid('${orderNo}','${channel}')">再次确认</button>`;
    startPayCountdown();
    VS.cashierTimer = setInterval(async () => {
      try { await activeNotify(orderNo, channel, true); } catch (_) {}
    }, 10000);
  } finally { VS.confirmingOrder = null; }
}
async function cashierSuccess(order) {
  stopCashierPoll();
  try { const d = await api(`/api/v1/trade/order/detail?orderNo=${order.orderNo}`); renderDeliverResult(d); }
  catch (_) {
    $('cashierBody').innerHTML = `<div class="pay-ok">✓</div>
      <div style="font-weight:800;font-size:1.05rem">支付成功</div>
      <div style="font-size:.82rem;color:var(--ink-3)">订单 ${esc(order.orderNo)}</div>`;
    $('cashierActions').innerHTML = `<button class="btn btn-pri" onclick="closeModal('cashierMask');switchView('orders')">查看我的订单</button>`;
  }
}
function renderDeliverResult(order) {
  const items = order.items || [];
  const first = items[0] || {};
  const dls = order.deliveries || [];
  const downloadUrl = dls.map(d => extractDownloadUrl(d.deliveryContent)).find(Boolean);
  const codeContent = dls.find(d => d.deliveryType === 'virtual_code');
  $('cashierBody').innerHTML = `
    <div class="pay-ok">✓</div>
    <div style="font-weight:800;font-size:1.05rem">支付成功 · ${esc(ORDER_STATUS[order.status] ? ORDER_STATUS[order.status].text : order.status)}</div>
    <div class="deliver-ok">
      ${order.deliveryType === 'email'
        ? `交付邮件已发送至 <b>${esc(order.receiverEmail || '您的邮箱')}</b>，请查收（含商品下载链接，7 天有效）。<br>如未收到请检查垃圾箱，或在「我的订单」重新获取。`
        : order.deliveryType === 'virtual_code' && codeContent
          ? `兑换码：<b style="user-select:all">${esc(codeContent.deliveryContent)}</b>`
          : order.deliveryType === 'express'
            ? `商家已受理，发货后可在「我的订单」查看物流轨迹。`
            : `交付已完成，交付内容可在「我的订单」查看。`}
    </div>
    ${downloadUrl ? `<a class="btn btn-pri" href="${downloadUrl}" download>⬇️ 立即下载商品文件</a>` : ''}
    <div style="font-size:.8rem;color:var(--ink-3)">${esc(first.skuName || '')} × ${first.count || 1} · 实付 ¥${fen2yuan(order.payPrice)}</div>`;
  $('cashierActions').innerHTML = `
    <button class="btn btn-line" onclick="closeModal('cashierMask');switchView('orders')">我的订单</button>
    <button class="btn btn-pri" onclick="closeModal('cashierMask');switchView('home')">继续逛逛</button>`;
}

/* ================================================================
 * 领券（客服导购卡片 / 领券中心共用）
 * ================================================================ */
async function receiveCoupon(couponId) {
  if (!authed()) { goLogin('index.html?v=coupon'); return; }
  try { await api(`/api/v1/trade/coupon/receive?couponId=${couponId}`, { method: 'POST' }); toast('领取成功，下单时记得使用', 'ok'); }
  catch (e) { toast(e.message, 'err'); }
}

/* ---------- 公共容器 HTML（页面 body 末尾注入） ---------- */
function injectVshopCommonDom() {
  const wrap = document.createElement('div');
  wrap.innerHTML = `
  <div class="loading-mask" id="socialLoading" style="display:none">
    <div class="spinner"></div>
    <div id="socialLoadingText">正在完成登录…</div>
  </div>
  <div class="mask" id="checkoutMask"><div class="modal wide" id="checkoutModal"></div></div>
  <div class="mask" id="cashierMask"><div class="modal" id="cashierModal"></div></div>
  <div class="toast-box" id="toastBox"></div>`;
  document.body.appendChild(wrap);
  /* 点遮罩空白处关闭浮层（电商通用交互）；收银台关闭时同步停轮询 */
  ['checkoutMask', 'cashierMask'].forEach(id => {
    $(id).addEventListener('click', e => { if (e.target === e.currentTarget) closeModal(id); });
  });
}
