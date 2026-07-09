/**
 * 聊天记录模块。
 *
 * 本文件只负责“聊天记录”这个独立模块：
 * 1. 打开会话时，从后端加载真实历史消息。
 * 2. 将消息安全渲染到聊天窗口。
 * 3. 打开会话后标记消息已读。
 * 4. 发送文本消息并把后端保存成功的消息显示到页面。
 *
 * 本文件在 chat.js 之后加载，会覆盖 chat.js 中旧的同名函数。
 * 这样可以逐步替换旧的模拟逻辑，避免一次性改动过大。
 */

/**
 * 获取当前登录 token。
 *
 * login.js 当前写入 sessionStorage；保留 localStorage 兼容旧调试数据。
 */
function getMessageAuthToken() {
  return sessionStorage.getItem('token') || localStorage.getItem('token');
}

/**
 * 登录态校验。
 */
function requireMessageAuthToken() {
  const token = getMessageAuthToken();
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
 * 读取当前登录用户 ID。
 */
function getCurrentUserId() {
  try {
    const userText = sessionStorage.getItem('user') || localStorage.getItem('user');
    const user = userText ? JSON.parse(userText) : null;
    return user && user.id ? Number(user.id) : null;
  } catch (error) {
    console.warn('解析当前用户信息失败：', error);
    return null;
  }
}

/**
 * 判断会话类型。
 *
 * @param {Object} contact 当前会话对象
 * @returns {number} 0=私聊，1=群聊
 */
function getConversationType(contact) {
  return contact && contact.kind === 'group' ? 1 : 0;
}

/**
 * 加载历史聊天记录。
 *
 * 数据流：
 * 1. 前端带 token 请求 GET /message/history。
 * 2. 后端从 token 中解析当前用户 ID。
 * 3. 后端校验当前用户是否有权限查看该会话。
 * 4. 后端返回按时间正序排列的消息列表。
 * 5. 前端转换为页面需要的格式并渲染。
 */
async function loadHistoryMessages(contact) {
  if (!contact) {
    return;
  }

  const token = requireMessageAuthToken();
  if (!token) {
    return;
  }

  const wrap = document.getElementById('messagesWrap');
  if (wrap) {
    wrap.innerHTML = '<div style="padding:24px;text-align:center;color:var(--text-placeholder)">加载中...</div>';
  }

  try {
    const targetType = getConversationType(contact);
    const url = `/message/history?targetId=${encodeURIComponent(contact.targetId)}&targetType=${targetType}&page=0&size=50`;
    const response = await fetch(url, {
      method: 'GET',
      headers: {
        'Authorization': 'Bearer ' + token
      }
    });
    const result = await response.json();

    if (result.code !== 200) {
      contact.msgs = [];
      renderMessages(contact);
      showToast(result.message || '加载聊天记录失败');
      return;
    }

    const currentUserId = getCurrentUserId();
    contact.msgs = (result.data || []).map(message => ({
      id: message.id,
      out: currentUserId !== null && Number(message.senderId) === currentUserId,
      text: message.content || '',
      time: formatMessageTime(message.createdAt),
      rawTime: message.createdAt,
      isRead: Number(message.isRead) === 1,
      type: Number(message.type || 0),
      senderId: message.senderId,
      senderNickname: message.senderNickname,
      senderAvatar: message.senderAvatar || ''
    }));

    if (contact.msgs.length > 0) {
      const lastMessage = contact.msgs[contact.msgs.length - 1];
      contact.lastMsg = lastMessage.text;
      contact.lastTime = lastMessage.time || '刚刚';
    }

    renderMessages(contact);
  } catch (error) {
    console.error('加载聊天记录失败：', error);
    if (wrap) {
      wrap.innerHTML = '<div style="padding:24px;text-align:center;color:var(--text-placeholder)">聊天记录加载失败</div>';
    }
    showToast('网络异常，加载聊天记录失败');
  }
}

/**
 * 标记当前会话消息已读。
 */
async function markMessagesAsRead(contact) {
  if (!contact) {
    return;
  }

  const token = getMessageAuthToken();
  if (!token) {
    return;
  }

  try {
    await fetch('/message/read', {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': 'Bearer ' + token
      },
      body: JSON.stringify({
        targetId: contact.targetId,
        targetType: getConversationType(contact)
      })
    });
  } catch (error) {
    console.error('标记消息已读失败：', error);
  }
}

/**
 * 安全渲染消息列表。
 *
 * 这里使用 textContent 写入消息内容，避免用户输入 HTML 后被浏览器当成页面结构执行。
 */
function renderMessages(contact) {
  const wrap = document.getElementById('messagesWrap');
  if (!wrap || !contact) {
    return;
  }

  wrap.innerHTML = '';

  const messages = Array.isArray(contact.msgs) ? contact.msgs : [];
  if (messages.length === 0) {
    const empty = document.createElement('div');
    empty.style.cssText = 'padding:24px;text-align:center;color:var(--text-placeholder)';
    empty.textContent = '暂无聊天记录';
    wrap.appendChild(empty);
    return;
  }

  let previousDate = null;

  messages.forEach(message => {
    const currentDate = message.rawTime;
    
    if (!previousDate || !isSameDate(previousDate, currentDate)) {
      const divider = document.createElement('div');
      divider.className = 'date-divider';
      divider.textContent = formatMessageDateDivider(currentDate);
      wrap.appendChild(divider);
    }
    previousDate = currentDate;

    const item = document.createElement('div');
    item.className = 'msg ' + (message.out ? 'out' : 'in');

    const time = document.createElement('span');
    time.className = 'msg-time';
    time.textContent = message.time || '';

    const bubbleWrap = document.createElement('div');
    const bubble = document.createElement('div');
    bubble.className = 'bubble';
    bubble.textContent = message.text || '';
    bubbleWrap.appendChild(bubble);

    if (message.out) {
      const tick = document.createElement('span');
      tick.className = 'tick';
      tick.textContent = message.isRead ? '✓✓' : '✓';
      time.appendChild(tick);
      item.appendChild(time);
      item.appendChild(bubbleWrap);
    } else {
      const isGroup = contact.kind === 'group';
      const senderInitial = message.senderNickname ? message.senderNickname.charAt(0) : '?';
      const senderColor = Math.abs(message.senderId || 0) % 6;

      let avatar;
      if (isGroup && message.senderAvatar) {
        avatar = document.createElement('img');
        avatar.src = message.senderAvatar;
        avatar.style.cssText = 'width:40px;height:40px;border-radius:50%;object-fit:cover;flex-shrink:0';
      } else if (!isGroup && contact.avatar) {
        avatar = document.createElement('img');
        avatar.src = contact.avatar;
        avatar.style.cssText = 'width:40px;height:40px;border-radius:50%;object-fit:cover;flex-shrink:0';
      } else {
        avatar = document.createElement('div');
        avatar.className = `msg-av av-color-${isGroup ? senderColor : (contact.color || 0)}`;
        avatar.textContent = isGroup ? senderInitial : (contact.initial || '?');
      }
      item.appendChild(avatar);

      if (isGroup && message.senderNickname) {
        const senderName = document.createElement('span');
        senderName.className = 'msg-sender-name';
        senderName.textContent = message.senderNickname;
        bubbleWrap.insertBefore(senderName, bubble);
      }

      item.appendChild(bubbleWrap);
      item.appendChild(time);
    }

    wrap.appendChild(item);
  });

  wrap.scrollTop = wrap.scrollHeight;
}

/**
 * 发送文本消息。
 *
 * 发送成功后只展示后端真实保存的消息，不再生成模拟自动回复。
 */
async function sendMessage() {
  const input = document.getElementById('msgInput');
  const text = input ? input.value.trim() : '';

  if (!text || !activeId) {
    return;
  }

  const contact = CONTACTS.find(item => item.id === activeId);
  if (!contact) {
    showToast('请选择聊天对象');
    return;
  }

  const token = requireMessageAuthToken();
  if (!token) {
    return;
  }

  try {
    const response = await fetch('/message/send', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': 'Bearer ' + token
      },
      body: JSON.stringify({
        receiverId: contact.targetId,
        receiverType: getConversationType(contact),
        type: 0,
        content: text
      })
    });
    const result = await response.json();

    if (result.code !== 200) {
      showToast(result.message || '发送失败');
      return;
    }

    const savedMessage = result.data || {};
    if (!Array.isArray(contact.msgs)) {
      contact.msgs = [];
    }

    contact.msgs.push({
      id: savedMessage.id,
      out: true,
      text: savedMessage.content || text,
      time: formatMessageTime(savedMessage.createdAt) || formatMessageTime(new Date().toISOString()),
      rawTime: savedMessage.createdAt || new Date().toISOString(),
      isRead: Number(savedMessage.isRead) === 1,
      type: Number(savedMessage.type || 0)
    });
    contact.lastMsg = savedMessage.content || text;
    contact.lastTime = '刚刚';

    input.value = '';
    document.getElementById('sendBtn').disabled = true;
    autoResize(input);

    renderMessages(contact);
    buildConvList(document.getElementById('searchInput').value);
  } catch (error) {
    console.error('发送消息失败：', error);
    showToast('网络异常，发送失败');
  }
}
