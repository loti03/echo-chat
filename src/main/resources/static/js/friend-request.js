/**
 * 好友申请模块。
 *
 * 本文件只负责“添加好友”和“处理好友申请”这一个独立模块：
 * 1. 在添加好友页面搜索用户。
 * 2. 给搜索到的用户发送好友申请。
 * 3. 加载当前用户收到的待处理好友申请。
 * 4. 同意或拒绝好友申请。
 *
 * 注意：
 * - login.js 登录成功后把 token 写入 sessionStorage。
 * - 这里仍然兼容 localStorage，是为了避免旧页面或手动调试时取不到 token。
 * - 本文件在 index.html 中晚于 chat.js 引入，因此同名函数会覆盖 chat.js 中旧的模拟实现。
 */

/**
 * 统一读取登录令牌。
 *
 * @returns {string|null} JWT token；未登录时返回 null
 */
function getAuthToken() {
  return sessionStorage.getItem('token') || localStorage.getItem('token');
}

/**
 * 检查登录状态。
 *
 * 前端所有需要登录的接口都必须带 Authorization 请求头。
 * 如果本地没有 token，继续请求只会得到后端的未登录错误，所以这里提前提示并跳转登录页。
 *
 * @returns {string|null} 可用的 token；未登录时返回 null
 */
function requireAuthToken() {
  const token = getAuthToken();

  if (!token) {
    showToast('登录已过期，请重新登录');
    setTimeout(() => {
      window.location.href = '/login.html';
    }, 600);
    return null;
  }

  return token;
}

/**
 * 转义用户输入内容，避免昵称、签名、申请留言中包含 HTML 时破坏页面结构。
 *
 * @param {unknown} value 后端返回或用户输入的任意值
 * @returns {string} 可安全插入 innerHTML 的文本
 */
function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

/**
 * 添加好友页面的真实搜索功能。
 *
 * 数据流：
 * 1. 用户输入昵称、账号、Echo ID、手机号或数字用户 ID。
 * 2. 前端请求 GET /friend/search?keyword=xxx。
 * 3. 后端查询 user 表并返回匹配用户。
 * 4. 前端渲染结果，并给非好友显示“加好友”按钮。
 */
async function doAddSearch() {
  const input = document.getElementById('addFriendInput');
  const container = document.getElementById('addResults');
  const keyword = input ? input.value.trim() : '';

  if (!keyword) {
    showToast('请输入搜索内容');
    return;
  }

  const token = requireAuthToken();
  if (!token) {
    return;
  }

  container.innerHTML = `
    <div class="recent-section">
      <div class="recent-label">搜索结果</div>
      <div id="searchResultsList">
        <div style="padding:20px;text-align:center;color:var(--text-placeholder)">搜索中...</div>
      </div>
    </div>
  `;

  const list = document.getElementById('searchResultsList');

  try {
    const response = await fetch('/friend/search?keyword=' + encodeURIComponent(keyword), {
      method: 'GET',
      headers: {
        'Authorization': 'Bearer ' + token
      }
    });
    const result = await response.json();

    if (result.code !== 200) {
      list.innerHTML = `<div style="padding:20px;text-align:center;color:var(--text-placeholder)">${escapeHtml(result.message || '搜索失败')}</div>`;
      return;
    }

    const users = result.data || [];
    if (users.length === 0) {
      list.innerHTML = '<div style="padding:20px;text-align:center;color:var(--text-placeholder)">未找到匹配的用户</div>';
      return;
    }

    list.innerHTML = users.map(user => buildFriendSearchItem(user)).join('');
  } catch (error) {
    console.error('搜索好友失败：', error);
    list.innerHTML = '<div style="padding:20px;text-align:center;color:var(--text-placeholder)">网络异常，搜索失败</div>';
  }
}

/**
 * 构建单个搜索结果 HTML。
 *
 * @param {Object} user 后端 UserVO 数据
 * @returns {string} 搜索结果列表项 HTML
 */
function buildFriendSearchItem(user) {
  const name = user.nickname || '未设置昵称';
  const safeName = escapeHtml(name);
  const initial = escapeHtml(name.charAt(0) || '?');
  const color = Math.abs(user.id || 0) % 6;
  const echoId = user.echoId || '';
  const safeEchoId = escapeHtml(echoId || '未设置');
  const safeBio = escapeHtml(user.bio || '这个人还没有填写签名');
  const existing = typeof CONTACTS !== 'undefined' && Array.isArray(CONTACTS)
    && CONTACTS.find(contact => contact.id === user.id || (echoId && contact.echoId === echoId));
  const buttonHtml = existing
    ? '<button class="add-btn pending" disabled>已是好友</button>'
    : `<button class="add-btn" onclick="sendFriendRequest(this, ${Number(user.id)})">加好友</button>`;

  return `
    <div class="suggest-item">
      <div class="av av-color-${color}">${initial}</div>
      <div class="suggest-info">
        <div class="suggest-name">${safeName}</div>
        <div class="suggest-bio">${safeBio}</div>
        <div class="suggest-mutual">Echo ID: ${safeEchoId}</div>
      </div>
      ${buttonHtml}
    </div>
  `;
}

/**
 * 发送好友申请。
 *
 * 当前登录用户不从前端传入，后端会从 JWT 中解析 senderId，
 * 这样可以避免前端伪造“发送人 ID”。
 *
 * @param {HTMLButtonElement} button 被点击的按钮
 * @param {number} receiverId 接收好友申请的用户 ID
 */
async function sendFriendRequest(button, receiverId) {
  if (!receiverId) {
    showToast('接收者 ID 不能为空');
    return;
  }

  const token = requireAuthToken();
  if (!token) {
    return;
  }

  button.disabled = true;
  button.textContent = '发送中...';

  try {
    const response = await fetch('/friend-request/send', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': 'Bearer ' + token
      },
      body: JSON.stringify({
        receiverId,
        message: '你好，我想加你为好友'
      })
    });
    const result = await response.json();

    if (result.code === 200) {
      button.className = 'add-btn pending';
      button.textContent = '请求已发送';
      showToast('好友申请已发送');
    } else {
      button.disabled = false;
      button.textContent = '加好友';
      showToast(result.message || '发送好友申请失败');
    }
  } catch (error) {
    console.error('发送好友申请失败：', error);
    button.disabled = false;
    button.textContent = '加好友';
    showToast('网络异常，发送失败');
  }
}

/**
 * 加载当前用户收到的待处理好友申请。
 *
 * 数据流：
 * 1. 前端请求 GET /friend-request/list。
 * 2. 后端从 JWT 中解析当前用户 ID。
 * 3. 后端返回“别人发给当前用户、状态为待处理”的申请列表。
 * 4. 前端渲染同意、拒绝按钮。
 */
function loadFriendRequests() {
  const listEl = document.getElementById('friendRequestList');
  if (!listEl) {
    return;
  }

  const token = requireAuthToken();
  if (!token) {
    return;
  }

  listEl.innerHTML = '<div style="text-align:center;padding:40px;color:var(--text-placeholder)">加载中...</div>';

  fetch('/friend-request/list', {
    method: 'GET',
    headers: {
      'Authorization': 'Bearer ' + token
    }
  })
    .then(response => response.json())
    .then(data => {
      if (data.code === 200) {
        renderFriendRequests(data.data || []);
      } else {
        showToast(data.message || '加载失败');
        listEl.innerHTML = '<div style="text-align:center;padding:40px;color:var(--text-placeholder)">加载失败</div>';
      }
    })
    .catch(error => {
      console.error('加载好友申请失败：', error);
      listEl.innerHTML = '<div style="text-align:center;padding:40px;color:var(--text-placeholder)">网络错误</div>';
    });
}

/**
 * 渲染好友申请列表。
 *
 * @param {Array} requests 好友申请列表；元素来自后端 FriendRequestVO
 */
function renderFriendRequests(requests) {
  const listEl = document.getElementById('friendRequestList');
  if (!listEl) {
    return;
  }

  if (!requests || requests.length === 0) {
    listEl.innerHTML = '<div style="text-align:center;padding:40px;color:var(--text-placeholder)">暂无好友申请</div>';
    return;
  }

  listEl.innerHTML = requests.map(req => {
    const name = req.senderNickname || '未知用户';
    const initial = escapeHtml(name.charAt(0) || '?');
    const color = Math.abs(req.senderId || req.requestId || 0) % 6;
    const time = typeof formatTime === 'function' ? formatTime(req.createdAt) : (req.createdAt || '');
    const messageHtml = req.message
      ? `<div class="friend-request-message">"${escapeHtml(req.message)}"</div>`
      : '';

    return `
      <div class="friend-request-item">
        <div class="av av-color-${color}" style="width:52px;height:52px;font-size:18px">
          <span>${initial}</span>
        </div>
        <div class="friend-request-info">
          <div class="friend-request-name">${escapeHtml(name)}</div>
          <div class="friend-request-bio">${escapeHtml(req.senderBio || '')}</div>
          <div class="friend-request-time">${escapeHtml(time)}</div>
          ${messageHtml}
        </div>
        <div class="friend-request-actions">
          <button class="btn-accept" onclick="handleFriendRequest(${Number(req.requestId)}, 1)">同意</button>
          <button class="btn-reject" onclick="handleFriendRequest(${Number(req.requestId)}, 2)">拒绝</button>
        </div>
      </div>
    `;
  }).join('');
}

/**
 * 处理好友申请。
 *
 * @param {number} requestId 好友申请 ID
 * @param {number} action 操作类型：1 表示同意，2 表示拒绝
 */
function handleFriendRequest(requestId, action) {
  const token = requireAuthToken();
  if (!token) {
    return;
  }

  const url = action === 1
    ? '/friend-request/accept/' + requestId
    : '/friend-request/reject/' + requestId;

  fetch(url, {
    method: 'PUT',
    headers: {
      'Authorization': 'Bearer ' + token
    }
  })
    .then(response => response.json())
    .then(data => {
      if (data.code === 200) {
        showToast(action === 1 ? '已同意好友申请' : '已拒绝好友申请');
        loadFriendRequests();

        // 同意申请后，后端已经创建好友关系，这里立即刷新好友列表让页面状态保持一致。
        if (action === 1 && typeof loadFriendList === 'function') {
          loadFriendList();
        }
      } else {
        showToast(data.message || '操作失败');
      }
    })
    .catch(error => {
      console.error('处理好友申请失败：', error);
      showToast('网络错误');
    });
}
