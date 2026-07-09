/**
 * chat.js - Echo Chat 聊天页JavaScript逻辑文件
 * 
 * 为什么存在？
 * 1. 聊天页面特有的JavaScript逻辑
 * 2. 包含联系人列表、消息渲染、背景设置等功能
 * 
 * 属于哪一层？
 * - 表现层（View层）的页面脚本
 * 
 * 什么时候用？
 * - index.html（聊天页面）加载时引用
 * 
 * 以后负责什么？
 * - 联系人列表管理
 * - 消息渲染与发送
 * - 联系人资料弹窗
 * - 背景设置功能
 * - 面板切换逻辑
 */

/* ============================================
   创建群聊模式全局变量
   ============================================ */

// 是否处于创建群聊模式
let isCreatingGroup = false;

// 已选中的好友ID列表
let selectedFriendIds = [];

// AI 用户 ID（Miya），用于判断会话是否为 AI 用户
let AI_USER_ID = null;

// 好友列表（通讯录专用）
let FRIENDS = [];

/* ============================================
   WebSocket 全局变量
   ============================================ */

// WebSocket 连接实例
let ws = null;

// 连接状态：0=未连接, 1=连接中, 2=已连接
let wsStatus = 0;

// 重连定时器
let reconnectTimer = null;

// 心跳定时器
let heartbeatTimer = null;

// 心跳间隔（毫秒）
const HEARTBEAT_INTERVAL = 30000;

// 重连延迟（毫秒），指数退避
let reconnectDelay = 1000;

// 最大重连延迟
const MAX_RECONNECT_DELAY = 30000;

/* ============================================
   登录状态检查
   ============================================ */
document.addEventListener('DOMContentLoaded', () => {
  const token = sessionStorage.getItem('token');
  const user = sessionStorage.getItem('user');
  
  if (!token || !user) {
    window.location.href = '/login.html';
    return;
  }
  
  const userData = JSON.parse(user);
  
  document.getElementById('sidebarInitials').textContent = userData.nickname ? userData.nickname.charAt(0) : '?';
  
  initMyProfile(userData);
  
  // 加载用户的背景图配置
  if (userData.background) {
    try {
      bgState.global = JSON.parse(userData.background);
      const label = bgState.global.type === 'none' ? '默认（无背景）' : bgState.global.type === 'image' ? '自定义图片' : bgState.global.value;
      const el = document.getElementById('myBgVal');
      if (el) el.textContent = label;
    } catch (e) {
      console.error('解析背景图配置失败:', e);
    }
  }
  
  loadConversationList();
  loadFriendList();
  
  connectWebSocket();
  
  // 应用背景图到聊天区域
  setTimeout(() => {
    applyCurrentChatBg();
  }, 100);
});

function logout() {
  const token = sessionStorage.getItem('token');
  
  fetch('/user/logout', {
    method: 'POST',
    headers: {
      'Authorization': 'Bearer ' + token
    }
  }).then(() => {}).catch(() => {});
  
  if (ws) {
    try {
      ws.close();
    } catch (e) {}
    ws = null;
  }
  
  sessionStorage.removeItem('token');
  sessionStorage.removeItem('user');
  
  window.location.href = '/login.html';
}

/**
 * 初始化个人资料（从真实用户信息）
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个函数？
 * ===========================================
 * myProfile 对象原本是硬编码的默认值（如"林小夏"），
 * 需要从 sessionStorage 中的真实用户信息初始化，
 * 这样个人资料界面显示的才是用户自己的信息。
 * 
 * ===========================================
 * 【老师讲解】数据来源
 * ===========================================
 * userData 来自 sessionStorage，登录时从后端获取：
 * - nickname: 用户昵称
 * - accountId: 账号（手机号或邮箱）
 * - echoId: Echo ID
 * - bio: 个人简介
 * - phone: 手机号（可能为空）
 * - avatar: 头像URL（可能为空）
 * 
 * @param {Object} userData - 用户信息对象
 */
function initMyProfile(userData) {
  myProfile = {
    name: userData.nickname || '未设置昵称',
    bio: userData.bio || '',
    phone: formatPhone(userData.accountId) || '',
    avatar: userData.avatar || '',
    avatarSrc: userData.avatar || '',
    echoId: userData.echoId || ''
  };
  
  const myProfileAv = document.getElementById('myProfileAv');
  if (myProfileAv) {
    const img = document.getElementById('myProfileImg');
    const initials = document.getElementById('myProfileInitials');
    
    if (myProfile.avatar) {
      img.src = myProfile.avatar;
      img.style.display = 'block';
      initials.style.display = 'none';
    } else {
      img.style.display = 'none';
      initials.style.display = 'block';
      initials.textContent = myProfile.name ? myProfile.name.charAt(0) : '我';
    }
  }
  
  const sidebarAvImg = document.getElementById('sidebarAvImg');
  const sidebarInitials = document.getElementById('sidebarInitials');
  if (sidebarAvImg && sidebarInitials) {
    if (myProfile.avatar) {
      sidebarAvImg.src = myProfile.avatar;
      sidebarAvImg.style.display = 'block';
      sidebarInitials.style.display = 'none';
    } else {
      sidebarAvImg.style.display = 'none';
      sidebarInitials.style.display = 'block';
      sidebarInitials.textContent = myProfile.name ? myProfile.name.charAt(0) : '我';
    }
  }
  
  console.log('个人资料初始化完成:', myProfile);
}

/**
 * 格式化手机号（隐藏中间四位）
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个函数？
 * ===========================================
 * 用户的账号可能是手机号或邮箱：
 * - 手机号：如 "13800008888" → 格式化为 "+86 138 **** 8888"
 * - 邮箱：保持原样
 * 
 * @param {string} accountId - 账号（手机号或邮箱）
 * @returns {string} 格式化后的手机号或邮箱
 */
function formatPhone(accountId) {
  if (!accountId) return '';
  
  // 判断是否是手机号
  const phoneRegex = /^1[3-9]\d{9}$/;
  if (phoneRegex.test(accountId)) {
    // 手机号格式：+86 138 **** 8888
    return '+86 ' + accountId.substring(0, 3) + ' **** ' + accountId.substring(7);
  }
  
  // 如果是邮箱，返回空（个人资料中的手机号字段只显示手机号）
  return '';
}

/**
 * 从后端加载好友列表（用于通讯录面板）
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 1. 从 sessionStorage 获取 Token
 * 2. 发送 GET 请求到 /friend/list
 * 3. 请求头携带 Authorization: Bearer <token>
 * 4. 后端验证 Token，解析用户 ID
 * 5. 查询 friend 表获取好友关系列表
 * 6. 查询 user 表获取好友用户信息
 * 7. 组装 FriendVO 返回
 * 8. 前端转换为 CONTACTS 格式
 * 9. 渲染好友列表
 * 
 * ===========================================
 * 【老师讲解】新注册用户为什么没有好友？
 * ===========================================
 * - 新用户注册时，只在 user 表插入一条记录
 * - friend 表中没有该用户的好友关系记录
 * - 后端返回空列表 []
 * - 前端显示"暂无好友"
 * 
 * ===========================================
 * 【老师讲解】如何添加好友？
 * ===========================================
 * - 通过添加好友功能发送好友请求
 * - 对方同意后，在 friend 表插入两条记录：
 *   1. user_id = 当前用户, friend_id = 好友
 *   2. user_id = 好友, friend_id = 当前用户
 * - 刷新好友列表即可看到新好友
 */
async function loadFriendList() {
  const token = sessionStorage.getItem('token');
  if (!token) {
    showToast('未登录，请重新登录');
    window.location.href = '/login.html';
    return;
  }
  
  try {
    // 发送 GET 请求获取好友列表
    const response = await fetch('/friend/list', {
      method: 'GET',
      headers: {
        'Authorization': 'Bearer ' + token
      }
    });
    
    const result = await response.json();
    
    if (result.code === 200) {
      console.log('好友列表数据:', JSON.stringify(result.data, null, 2));
      if (result.data && result.data.length > 0) {
        console.log('第一个好友的头像:', result.data[0].avatar);
      }
      
      // 转换后端数据格式为前端格式
      // 后端返回的是 FriendVO 列表，需要转换为 CONTACTS 格式
      FRIENDS = (result.data || []).map(friend => ({
        id: `${friend.friendId}_0`,
        targetId: friend.friendId,
        targetType: 0,
        kind: 'friend',
        name: friend.nickname,
        initial: friend.nickname ? friend.nickname.charAt(0) : '?',
        color: Math.abs(friend.friendId) % 6,
        echoId: friend.echoId || '',
        status: friend.status === 1 ? 'online' : 'offline',
        bio: friend.bio || '',
        phone: '',
        pinned: friend.pinned === 1,
        muted: friend.muted === 1,
        remark: friend.remark || '',
        alert: friend.alert === 1,
        avatar: friend.avatar || '',
        lastMsg: '',
        lastTime: '',
        unread: 0,
        msgs: []
      }));
      
      // ===========================================
      // 添加 AI 用户 Miya 到好友列表
      // ===========================================
      // AI 用户是系统内置的特殊用户，所有用户都可以与其聊天
      // 不需要好友关系验证，直接添加到好友列表
      await addAiFriend();
      
      // 如果当前没有会话（CONTACTS 为空），则使用好友列表作为消息页面的列表
      // 这样用户可以在消息页面看到好友列表
      if (CONTACTS.length === 0) {
        CONTACTS = [...FRIENDS];
        // 构建消息页面的会话列表
        buildConvList();
      } else {
        // 如果 CONTACTS 不为空（有会话记录），也要检查并添加 Miya
        // 因为 addAiFriend 已经把 Miya 添加到了 FRIENDS
        const aiUser = FRIENDS.find(f => f.isAi);
        if (aiUser) {
          const existsInContacts = CONTACTS.some(c => c.targetId === aiUser.targetId);
          if (!existsInContacts) {
            CONTACTS.push(aiUser);
            buildConvList();
          }
        }
      }
      
      // 渲染通讯录列表（使用 FRIENDS 数组，只显示好友）
      buildContacts(document.getElementById('contactSearchInput')?.value || '');
      
      // 如果没有好友，显示空状态
      if (FRIENDS.length === 0) {
        document.getElementById('emptyState').style.display = 'flex';
      }
    } else {
      showToast(result.message || '加载好友列表失败');
    }
  } catch (error) {
    console.error('加载好友列表失败：', error);
    showToast('网络异常，加载好友列表失败');
  }
}

/**
 * 添加 AI 用户 Miya 到好友列表
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个函数？
 * ===========================================
 * - AI 用户是系统内置的特殊用户
 * - 所有用户都可以直接与 Miya 聊天，不需要添加好友
 * - 通过此函数将 Miya 添加到前端好友列表中
 * - 用户可以像普通好友一样与 Miya 交流
 * 
 * ===========================================
 * 【老师讲解】执行流程
 * ===========================================
 * 1. 调用后端 /ai/info 接口获取 Miya 的用户信息
 * 2. 检查 Miya 是否已在好友列表中（避免重复添加）
 * 3. 如果不在，将 Miya 添加到 FRIENDS 数组
 * 4. 更新 CONTACTS 数组和会话列表
 * 
 * ===========================================
 * 【老师讲解】为什么不需要好友关系？
 * ===========================================
 * - AI 用户是系统级别的服务
 * - 类似于微信的"微信团队"或"文件传输助手"
 * - 所有用户都可以直接使用
 */
async function addAiFriend() {
  try {
    const response = await fetch('/ai/info', {
      method: 'GET'
    });
    
    const result = await response.json();
    
    if (result.code === 200 && result.data) {
      const aiUser = result.data;
      const aiUserId = parseInt(aiUser.id);
      
      // 保存 AI 用户 ID 到全局变量
      AI_USER_ID = aiUserId;
      
      console.log('AI 用户信息:', aiUser);
      console.log('aiUserId 类型:', typeof aiUserId);
      console.log('FRIENDS 中 targetId 类型:', FRIENDS.length > 0 ? typeof FRIENDS[0].targetId : '空');
      console.log('CONTACTS 中 targetId 类型:', CONTACTS.length > 0 ? typeof CONTACTS[0].targetId : '空');
      
      const exists = FRIENDS.some(f => parseInt(f.targetId) === aiUserId);
      
      if (!exists) {
        const aiFriend = {
          id: `${aiUserId}_0`,
          targetId: aiUserId,
          targetType: 0,
          kind: 'friend',
          name: aiUser.nickname,
          initial: aiUser.nickname ? aiUser.nickname.charAt(0) : 'M',
          color: Math.abs(aiUserId) % 6,
          echoId: aiUser.echoId || '',
          status: aiUser.status === 1 ? 'online' : 'offline',
          bio: aiUser.bio || '',
          phone: '',
          pinned: false,
          muted: false,
          remark: '',
          alert: false,
          avatar: aiUser.avatar || '',
          lastMsg: '',
          lastTime: '',
          unread: 0,
          msgs: [],
          isAi: true
        };
        
        FRIENDS.push(aiFriend);
        
        // 检查 CONTACTS 中是否已经有 Miya 的会话（可能从后端会话列表获取）
        const contactExists = CONTACTS.some(c => parseInt(c.targetId) === aiUserId);
        if (!contactExists) {
          CONTACTS.push(aiFriend);
          buildConvList();
        } else {
          // 如果已经存在，更新现有会话的 isAi 属性
          const existingContact = CONTACTS.find(c => parseInt(c.targetId) === aiUserId);
          if (existingContact) {
            existingContact.isAi = true;
            existingContact.initial = aiUser.nickname ? aiUser.nickname.charAt(0) : 'M';
            existingContact.color = Math.abs(aiUserId) % 6;
            buildConvList();
          }
        }
        
        console.log('AI 用户 Miya 已添加到好友列表');
        console.log('FRIENDS 长度:', FRIENDS.length);
        console.log('CONTACTS 长度:', CONTACTS.length);
      } else {
        console.log('AI 用户 Miya 已存在于好友列表');
      }
    }
  } catch (error) {
    console.error('添加 AI 用户失败：', error);
  }
}

/**
 * 加载最近会话列表（从后端API获取）
 * 
 * ===========================================
 * 【老师讲解】什么是最近会话？
 * ===========================================
 * 最近会话是用户最近有过聊天的对象列表，包括：
 * - 私聊会话（与好友的聊天）
 * - 群聊会话（加入的群组）
 * 
 * 会话列表按更新时间排序，最新消息的会话排在前面。
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 1. 页面加载完成
 * 2. 调用 loadConversationList()
 * 3. 发送 GET 请求到 /conversation/list
 * 4. 请求头携带 Authorization: Bearer <token>
 * 5. 后端查询 conversation 表，获取会话列表
 * 6. 查询每个会话对象的用户/群组信息
 * 7. 返回包含会话信息的列表（ConversationVO）
 * 8. 前端转换格式并渲染到页面
 * 
 * ===========================================
 * 【老师讲解】后端返回的数据结构（ConversationVO）
 * ===========================================
 * - conversationId: 会话ID
 * - targetId: 会话对象ID（用户ID或群组ID）
 * - targetType: 会话类型（0=好友, 1=群组）
 * - targetName: 会话对象名称（昵称或群组名）
 * - targetAvatar: 会话对象头像URL
 * - lastMsgContent: 最后一条消息预览
 * - unreadCount: 未读消息数量
 * - updatedAt: 更新时间
 * 
 * ===========================================
 * 【老师讲解】前端转换格式
 * ===========================================
 * - id: 会话对象ID
 * - conversationId: 会话ID
 * - name: 会话对象名称
 * - initial: 名称首字
 * - color: 头像颜色索引
 * - kind: 'friend' 或 'group'
 * - status: 'online' 或 'offline'
 * - lastMsg: 最后一条消息预览
 * - lastTime: 更新时间（格式化）
 * - unread: 未读数量
 * - msgs: 消息列表（初始为空）
 */
async function loadConversationList() {
  // 从 sessionStorage 获取 Token
  const token = sessionStorage.getItem('token');
  
  // 如果没有 Token，说明未登录，跳转到登录页
  if (!token) {
    showToast('未登录，请重新登录');
    window.location.href = '/login.html';
    return;
  }
  
  try {
    // 发送 GET 请求获取最近会话列表
    const response = await fetch('/conversation/list', {
      method: 'GET',
      headers: {
        // 请求头携带 Token，用于身份验证
        'Authorization': 'Bearer ' + token
      }
    });
    
    // 解析响应
    const result = await response.json();
    
    // 如果返回成功（code=200）
    if (result.code === 200) {
      const convData = result.data || [];
      
      // 如果有会话，显示会话列表
      if (convData.length > 0) {
        // 将后端数据转换为前端格式
        const newContacts = convData.map(conv => ({
          id: `${conv.targetId}_${conv.targetType}`,
          conversationId: conv.conversationId,
          targetId: conv.targetId,
          targetType: conv.targetType,
          name: conv.targetName,
          initial: conv.targetName ? conv.targetName.charAt(0) : '?',
          color: Math.abs(conv.targetId) % 6,
          kind: conv.targetType === 0 ? 'friend' : 'group',
          status: 'offline',
          avatar: conv.targetAvatar || '',
          bio: conv.targetBio || '',
          lastMsg: conv.lastMsgContent || '',
          lastTime: formatConversationTime(conv.updatedAt),
          unread: conv.unreadCount || 0,
          msgs: []
        }));
        
        // 保留已存在的 AI 用户（Miya），避免被覆盖
        // 但如果 newContacts 中已经包含 AI 用户（有聊天记录），就不再重复添加
        // 使用 AI_USER_ID 全局变量判断是否为 AI 用户
        const aiUsers = CONTACTS.filter(c => {
          if (!c.isAi) return false;
          // 如果 AI_USER_ID 已设置，检查 newContacts 中是否已经包含
          if (AI_USER_ID !== null) {
            const existsInNew = newContacts.some(nc => parseInt(nc.targetId) === AI_USER_ID);
            return !existsInNew;
          }
          // AI_USER_ID 还没设置，暂时保留
          return true;
        });
        CONTACTS = [...newContacts, ...aiUsers];
        
        // 构建会话列表 UI
        buildConvList();
        
        // 获取好友在线状态
        fetchOnlineStatus();
      } else {
        // 如果没有会话，显示好友列表（先检查是否已经加载了好友列表）
        // 好友列表会在 loadFriendList 中加载并构建
        // 这里不需要做任何操作，loadFriendList 会处理
      }
      
      // 如果没有会话也没有好友，显示空状态
      // 这个会在 loadFriendList 中判断
    } else {
      // 返回失败，显示错误信息
      showToast(result.message || '加载会话列表失败');
    }
  } catch (error) {
    // 网络错误，显示错误信息
    console.error('加载会话列表失败：', error);
    showToast('网络异常，加载会话列表失败');
  }
}

/**
 * 获取好友在线状态
 * 
 * ===========================================
 * 【老师讲解】在线状态获取流程
 * ===========================================
 * 1. 遍历好友列表（会话列表中的好友）
 * 2. 批量请求后端获取在线状态
 * 3. 更新本地状态
 * 4. 刷新会话列表 UI
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个函数？
 * ===========================================
 * - 页面加载时需要知道好友在线状态
 * - WebSocket 广播只在状态变化时触发
 * - 需要主动获取初始状态
 */
async function fetchOnlineStatus() {
  const token = sessionStorage.getItem('token');
  if (!token) return;
  
  // 获取所有好友的 ID（排除群聊）
  const friendIds = CONTACTS
    .filter(c => c.kind === 'friend')
    .map(c => c.targetId);
  
  if (friendIds.length === 0) return;
  
  try {
    // 批量获取在线状态
    for (const userId of friendIds) {
      const response = await fetch(`/online/online?userId=${userId}`, {
        method: 'GET',
        headers: { 'Authorization': 'Bearer ' + token }
      });
      const result = await response.json();
      
      if (result.code === 200 && result.data) {
        const { online } = result.data;
        
        // 更新会话列表中的状态
        const conv = CONTACTS.find(c => c.targetId === userId && c.kind === 'friend');
        if (conv) {
          conv.status = online ? 'online' : 'offline';
        }
        
        // 更新好友列表中的状态
        const friend = FRIENDS.find(f => f.id === userId);
        if (friend) {
          friend.status = online ? 'online' : 'offline';
        }
      }
    }
    
    // 刷新会话列表 UI
    buildConvList(document.getElementById('searchInput').value);
  } catch (error) {
    console.error('获取在线状态失败:', error);
  }
}

/* ============================================
   WebSocket 连接与消息处理
   ============================================ */

/**
 * 建立 WebSocket 连接
 * 
 * ===========================================
 * 【老师讲解】连接流程
 * ===========================================
 * 1. 构建 SockJS URL：http://localhost:8081/ws
 * 2. 添加 Token 到查询参数（用于认证）
 * 3. 创建 SockJS 连接
 * 4. 设置消息回调函数
 * 5. 设置连接状态回调
 * 6. 启动心跳定时器
 * 
 * ===========================================
 * 【老师讲解】为什么使用 SockJS？
 * ===========================================
 * - SockJS 提供了跨浏览器的 WebSocket 支持
 * - 在不支持 WebSocket 的环境下自动降级为其他协议（如 XHR streaming）
 * - 后端 Spring WebSocket 配置了 SockJS 支持
 * 
 * ===========================================
 * 【老师讲解】连接失败处理
 * ===========================================
 * - 连接失败后自动触发重连机制
 * - 使用指数退避策略（1s → 2s → 4s → ... → 30s）
 * - 避免频繁重试导致服务器压力
 */
function connectWebSocket() {
  const token = sessionStorage.getItem('token');
  if (!token) {
    console.warn('未登录，无法建立 WebSocket 连接');
    return;
  }

  // 清理旧连接
  if (ws) {
    try {
      ws.close();
    } catch (e) {
      console.error('关闭旧连接失败:', e);
    }
    ws = null;
  }

  // 清理定时器
  if (reconnectTimer) {
    clearTimeout(reconnectTimer);
    reconnectTimer = null;
  }
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer);
    heartbeatTimer = null;
  }

  // 更新状态为连接中
  wsStatus = 1;
  console.log('正在建立 WebSocket 连接...');

  // 构建 WebSocket URL，携带 Token 进行认证
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
  const wsUrl = `${protocol}//${window.location.host}/websocket?token=${encodeURIComponent(token)}`;

  try {
    // 创建纯 WebSocket 连接
    ws = new WebSocket(wsUrl);

    /**
     * 连接成功回调
     */
    ws.onopen = function() {
      wsStatus = 2;
      reconnectDelay = 1000;
      console.log('WebSocket 连接成功');
      showToast('已连接到消息服务器');

      // 启动心跳定时器
      startHeartbeat();
    };

    /**
     * 收到消息回调
     */
    ws.onmessage = function(event) {
      handleWebSocketMessage(event.data);
    };

    /**
     * 连接关闭回调
     */
    ws.onclose = function(event) {
      wsStatus = 0;
      console.log('WebSocket 连接关闭:', event.code, event.reason);

      // 清理心跳定时器
      stopHeartbeat();

      // 如果不是手动关闭（代码 1000 表示正常关闭），触发重连
      if (event.code !== 1000) {
        scheduleReconnect();
      }
    };

    /**
     * 连接错误回调
     */
    ws.onerror = function(error) {
      wsStatus = 0;
      console.error('WebSocket 连接错误:', error);

      // 清理心跳定时器
      stopHeartbeat();

      // 触发重连
      scheduleReconnect();
    };

  } catch (e) {
    console.error('创建 WebSocket 连接失败:', e);
    scheduleReconnect();
  }
}

/**
 * 启动心跳定时器
 * 
 * ===========================================
 * 【老师讲解】心跳机制
 * ===========================================
 * - 客户端每隔 30 秒发送一次 PING 消息
 * - 保持 WebSocket 连接活跃
 * - 防止服务器超时断开连接
 * - 如果服务器长时间没有响应，可以检测连接异常
 */
function startHeartbeat() {
  // 先发送一次心跳
  sendHeartbeat();

  // 设置定时心跳
  heartbeatTimer = setInterval(function() {
    sendHeartbeat();
  }, HEARTBEAT_INTERVAL);
}

/**
 * 停止心跳定时器
 */
function stopHeartbeat() {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer);
    heartbeatTimer = null;
  }
}

/**
 * 发送心跳消息
 */
function sendHeartbeat() {
  if (ws && wsStatus === 2) {
    try {
      ws.send(JSON.stringify({ type: 'PING' }));
      console.log('发送心跳 PING');
    } catch (e) {
      console.error('发送心跳失败:', e);
    }
  }
}

/**
 * 调度重连
 * 
 * ===========================================
 * 【老师讲解】指数退避策略
 * ===========================================
 * - 第一次重连延迟 1 秒
 * - 第二次重连延迟 2 秒
 * - 第三次重连延迟 4 秒
 * - 每次翻倍，最大延迟 30 秒
 * - 避免频繁重试导致服务器压力
 */
function scheduleReconnect() {
  if (reconnectTimer) {
    clearTimeout(reconnectTimer);
  }

  console.log(`WebSocket 连接断开，${reconnectDelay / 1000} 秒后尝试重连...`);
  
  reconnectTimer = setTimeout(function() {
    connectWebSocket();
    // 重连延迟翻倍，但不超过最大值
    reconnectDelay = Math.min(reconnectDelay * 2, MAX_RECONNECT_DELAY);
  }, reconnectDelay);
}

/**
 * 发送 WebSocket 消息
 * 
 * ===========================================
 * 【老师讲解】消息格式
 * ===========================================
 * {
 *   "type": "CHAT",           // 消息类型
 *   "receiverId": 2,          // 接收者 ID
 *   "receiverType": 0,        // 接收者类型（0=私聊, 1=群聊）
 *   "content": "你好"         // 消息内容
 * }
 * 
 * @param {Object} message - 消息对象
 */
function sendWebSocketMessage(message) {
  if (ws && wsStatus === 2) {
    try {
      ws.send(JSON.stringify(message));
      console.log('发送 WebSocket 消息:', message);
    } catch (e) {
      console.error('发送消息失败:', e);
    }
  } else {
    console.warn('WebSocket 未连接，消息将通过 HTTP 发送');
    // 如果 WebSocket 未连接，降级到 HTTP 请求
  }
}

/**
 * 处理 WebSocket 消息
 * 
 * ===========================================
 * 【老师讲解】消息类型
 * ===========================================
 * - CHAT: 聊天消息
 * - PONG: 心跳响应
 * - ONLINE_STATUS: 在线状态通知
 * - SYSTEM: 系统消息
 * 
 * @param {string} data - 消息内容（JSON 字符串）
 */
function handleWebSocketMessage(data) {
  try {
    const message = JSON.parse(data);
    console.log('收到 WebSocket 消息:', message);

    switch (message.type) {
      case 'CHAT':
        handleChatMessage(message);
        break;
      case 'PONG':
        console.log('收到心跳响应 PONG');
        break;
      case 'ONLINE_STATUS':
        handleOnlineStatus(message);
        break;
      case 'SYSTEM':
        handleSystemMessage(message);
        break;
      default:
        console.warn('未知消息类型:', message.type);
    }
  } catch (e) {
    console.error('解析 WebSocket 消息失败:', e);
  }
}

/**
 * 处理聊天消息
 * 
 * ===========================================
 * 【老师讲解】收到消息后的处理流程
 * ===========================================
 * 1. 判断是否是当前打开的聊天窗口
 * 2. 如果是，直接添加到消息列表（群聊需要显示发送者信息）
 * 3. 如果不是，更新会话列表的最后消息和未读数量
 * 4. 播放提示音（可选）
 * 
 * ===========================================
 * 【老师讲解】群聊消息和私聊消息的区别
 * ===========================================
 * - 私聊消息：只需要显示消息内容和时间
 * - 群聊消息：需要显示发送者头像、昵称和消息内容
 * 
 * @param {Object} message - 聊天消息
 */
/**
 * 处理聊天消息
 * 
 * ===========================================
 * 【老师讲解】收到消息后的处理流程
 * ===========================================
 * 1. 判断是否是当前打开的聊天窗口
 * 2. 如果是，直接添加到消息列表（群聊需要显示发送者信息）
 * 3. 如果不是，更新会话列表的最后消息和未读数量
 * 4. 新增：如果当前在该会话，收到新消息后自动标记已读
 * 
 * ===========================================
 * 【老师讲解】为什么要自动标记已读？
 * ===========================================
 * - 用户正在聊天窗口中，说明已经看到了消息
 * - 自动标记已读可以避免未读计数累积
 * - 刷新页面后不会显示之前已读的消息为未读
 * 
 * @param {Object} message - 聊天消息
 */
function handleChatMessage(message) {
  const { senderId, senderNickname, senderAvatar, receiverId, receiverType, content, timestamp } = message;

  // 确定会话目标 ID（私聊是对方 ID，群聊是群 ID）
  let targetId = receiverType === 0 ? senderId : receiverId;
  const targetType = receiverType;
  const convId = `${targetId}_${targetType}`;

  // 更新消息列表
  if (activeId === convId) {
    const isSelf = senderId === getCurrentUserId();
    const isGroup = receiverType === 1;
    
    if (isGroup && !isSelf) {
      addGroupMsgToChat(senderId, senderNickname, senderAvatar, content, timestamp);
    } else {
      addMsgToChat(content, timestamp, isSelf);
    }
    
    // ===========================================
    // 更新左侧联系人列表（当前会话收到消息时也需要更新）
    // ===========================================
    // 问题：之前只在 activeId !== convId 时更新联系人列表
    // 现在需要在所有情况下都更新，确保左侧列表实时显示最新消息
    const convIndex = CONTACTS.findIndex(c => c.targetId === targetId && c.targetType === targetType);
    if (convIndex !== -1) {
      const conv = CONTACTS[convIndex];
      conv.lastMsg = content;
      conv.lastTime = formatConversationTime(timestamp);
      
      // 如果是自己发送的消息，不需要增加未读计数
      if (!isSelf) {
        // ===========================================
        // 自动标记已读（当收到对方发来的新消息时）
        // ===========================================
        markMessagesAsRead(conv);
      }
      
      // 将该联系人移到数组最前面
      CONTACTS.splice(convIndex, 1);
      CONTACTS.unshift(conv);
      
      // 刷新左侧联系人列表
      buildConvList(document.getElementById('searchInput').value);
    }
  } else {
    // 更新会话列表中的最后消息和未读数量
    const convIndex = CONTACTS.findIndex(c => c.targetId === targetId && c.targetType === targetType);
    if (convIndex !== -1) {
      const conv = CONTACTS[convIndex];
      conv.lastMsg = content;
      conv.lastTime = formatConversationTime(timestamp);
      conv.unread = (conv.unread || 0) + 1;
      
      // 将该联系人移到数组最前面
      CONTACTS.splice(convIndex, 1);
      CONTACTS.unshift(conv);
      
      buildConvList(document.getElementById('searchInput').value);
    }
  }
}

/**
 * 处理在线状态消息
 * 
 * ===========================================
 * 【老师讲解】在线状态更新
 * ===========================================
 * - 更新好友列表中的在线状态显示
 * - 更新会话列表中的在线状态
 * - 在聊天窗口中显示对方状态
 * 
 * @param {Object} message - 在线状态消息
 */
function handleOnlineStatus(message) {
  const { userId, online } = message;

  // 更新好友列表中的状态
  const friend = FRIENDS.find(f => f.id === userId);
  if (friend) {
    friend.status = online ? 'online' : 'offline';
  }

  // 更新会话列表中的状态
  const conv = CONTACTS.find(c => c.targetId === userId && c.kind === 'friend');
  if (conv) {
    conv.status = online ? 'online' : 'offline';
    buildConvList(document.getElementById('searchInput').value);
  }

  // 如果当前聊天窗口是该用户，更新状态显示
  if (activeId && activeId.startsWith(`${userId}_0`)) {
    updateChatHeaderStatus(online ? 'online' : 'offline');
  }

  console.log(`用户 ${userId} ${online ? '上线' : '下线'}`);
}

/**
 * 处理系统消息
 * 
 * @param {Object} message - 系统消息
 */
function handleSystemMessage(message) {
  showToast(message.content || '系统消息');
}

/**
 * 获取当前用户 ID
 * 
 * @returns {number} 当前用户 ID
 */
function getCurrentUserId() {
  const user = sessionStorage.getItem('user');
  if (user) {
    return JSON.parse(user).id;
  }
  return null;
}

/**
 * 更新聊天头部状态显示
 * 
 * @param {string} status - 状态（online/offline）
 */
function updateChatHeaderStatus(status) {
  const statusEl = document.getElementById('chatHeaderStatus');
  if (statusEl) {
    statusEl.textContent = status === 'online' ? '在线' : '离线';
    statusEl.className = 'chat-header-status ' + status;
  }
}

/**
 * 格式化会话时间
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个函数？
 * ===========================================
 * 会话列表中的时间显示需要根据时间差动态调整：
 * - 今天：显示 "HH:mm"
 * - 昨天：显示 "昨天"
 * - 本周：显示星期几（如 "周一"）
 * - 更早：显示 "MM-DD"
 * 
 * @param {string} dateStr - ISO 格式的时间字符串
 * @returns {string} 格式化后的时间
 */
function formatConversationTime(dateStr) {
  if (!dateStr) {
    return '';
  }
  
  try {
    const date = new Date(dateStr);
    const now = new Date();
    const diffMs = now.getTime() - date.getTime();
    const diffDays = Math.floor(diffMs / (1000 * 60 * 60 * 24));
    
    // 今天
    if (diffDays === 0) {
      const hours = date.getHours().toString().padStart(2, '0');
      const minutes = date.getMinutes().toString().padStart(2, '0');
      return `${hours}:${minutes}`;
    }
    
    // 昨天
    if (diffDays === 1) {
      return '昨天';
    }
    
    // 本周
    if (diffDays < 7) {
      const weekdays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
      return weekdays[date.getDay()];
    }
    
    // 更早：MM-DD
    const month = (date.getMonth() + 1).toString().padStart(2, '0');
    const day = date.getDate().toString().padStart(2, '0');
    return `${month}-${day}`;
  } catch (error) {
    return '';
  }
}

/**
 * 格式化消息时间（通用时间格式）
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个函数？
 * ===========================================
 * 消息时间显示需要根据日期远近采用不同的格式：
 * - 今天：只显示时间，简洁明了
 * - 昨天：显示"昨天"，突出时效性
 * - 今年：显示月日，保持简洁
 * - 往年：显示完整年月日，避免歧义
 * 
 * ===========================================
 * 【老师讲解】时间判断逻辑
 * ===========================================
 * 使用 Date 对象进行比较，而非字符串截取：
 * 1. 创建消息时间的 Date 对象
 * 2. 创建当前时间的 Date 对象
 * 3. 使用 getFullYear(), getMonth(), getDate() 比较日期
 * 
 * ===========================================
 * 【老师讲解】后端时间格式处理
 * ===========================================
 * 后端返回 LocalDateTime 序列化后的字符串：
 * - 格式：2026-07-01T11:30:00
 * - 注意：没有时区信息，浏览器会按本地时区解析
 * - 如果需要UTC时间，需要后端追加 'Z' 后缀
 * 
 * @param {string} dateStr - 日期字符串（支持 ISO 8601 格式如 2026-07-01T11:30:00）
 * @returns {string} 格式化后的时间字符串
 */
function formatMessageTime(dateStr) {
  if (!dateStr) {
    return '';
  }
  
  try {
    // 将后端返回的时间字符串转换为 Date 对象
    // 后端返回格式：2026-07-01T11:30:00（ISO 8601）
    // 浏览器的 Date 构造函数可以直接解析这种格式
    const messageDate = new Date(dateStr);
    
    // 获取当前时间
    const now = new Date();
    
    // 提取消息时间的年月日时分
    const msgYear = messageDate.getFullYear();
    const msgMonth = messageDate.getMonth();
    const msgDay = messageDate.getDate();
    const msgHours = messageDate.getHours().toString().padStart(2, '0');
    const msgMinutes = messageDate.getMinutes().toString().padStart(2, '0');
    
    // 提取当前时间的年月日
    const nowYear = now.getFullYear();
    const nowMonth = now.getMonth();
    const nowDay = now.getDate();
    
    // ===========================================
    // 情况1：今天的消息
    // ===========================================
    // 判断条件：年份、月份、日期都相同
    // 显示格式：HH:mm（如 11:02）
    // 业务场景：今天的消息只需要知道具体时间，不需要日期
    if (msgYear === nowYear && msgMonth === nowMonth && msgDay === nowDay) {
      return `${msgHours}:${msgMinutes}`;
    }
    
    // ===========================================
    // 情况2：昨天的消息
    // ===========================================
    // 判断条件：消息时间是当前时间的前一天
    // 计算方式：当前日期减1天，然后比较年月日
    // 显示格式：昨天 HH:mm（如 昨天 23:27）
    // 业务场景：昨天的消息用"昨天"标识，突出时效性
    const yesterday = new Date(now);
    yesterday.setDate(nowDay - 1);
    const yesterdayYear = yesterday.getFullYear();
    const yesterdayMonth = yesterday.getMonth();
    const yesterdayDay = yesterday.getDate();
    
    if (msgYear === yesterdayYear && msgMonth === yesterdayMonth && msgDay === yesterdayDay) {
      return `昨天 ${msgHours}:${msgMinutes}`;
    }
    
    // ===========================================
    // 情况3：今年的消息（非今天、非昨天）
    // ===========================================
    // 判断条件：年份相同，但月份或日期不同
    // 显示格式：MM-dd HH:mm（如 06-29 15:30）
    // 业务场景：今年的消息不需要显示年份，保持简洁
    if (msgYear === nowYear) {
      const msgMonthStr = (msgMonth + 1).toString().padStart(2, '0');
      const msgDayStr = msgDay.toString().padStart(2, '0');
      return `${msgMonthStr}-${msgDayStr} ${msgHours}:${msgMinutes}`;
    }
    
    // ===========================================
    // 情况4：往年的消息
    // ===========================================
    // 判断条件：年份不同
    // 显示格式：yyyy-MM-dd HH:mm（如 2025-12-31 20:00）
    // 业务场景：往年的消息需要显示完整日期，避免歧义
    const msgYearStr = msgYear.toString();
    const msgMonthStr = (msgMonth + 1).toString().padStart(2, '0');
    const msgDayStr = msgDay.toString().padStart(2, '0');
    return `${msgYearStr}-${msgMonthStr}-${msgDayStr} ${msgHours}:${msgMinutes}`;
    
  } catch (error) {
    console.error('格式化消息时间失败:', error);
    return '';
  }
}

/**
 * 格式化消息日期分隔线（用于消息列表中的日期分组）
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个函数？
 * ===========================================
 * 聊天消息需要按日期分组显示，类似微信的日期分隔线：
 * - 今天的消息上方显示"今天"
 * - 昨天的消息上方显示"昨天"
 * - 今年的消息上方显示"MM月dd日"
 * - 往年的消息上方显示"yyyy年MM月dd日"
 * 
 * ===========================================
 * 【老师讲解】日期比较逻辑
 * ===========================================
 * 使用完整的年月日比较，而非仅比较日期：
 * - 年份比较：getFullYear()
 * - 月份比较：getMonth()
 * - 日期比较：getDate()
 * 
 * ===========================================
 * 【老师讲解】后端时间格式处理
 * ===========================================
 * 后端返回 LocalDateTime 序列化后的字符串：
 * - 格式：2026-07-01T11:30:00（ISO 8601）
 * - 浏览器的 Date 构造函数可以直接解析这种格式
 * 
 * @param {string} dateStr - 日期字符串（支持 ISO 8601 格式如 2026-07-01T11:30:00）
 * @returns {string} 日期分隔线文本（如"今天"、"昨天"、"07月01日"、"2025年12月31日"）
 */
function formatMessageDateDivider(dateStr) {
  if (!dateStr) {
    return '';
  }
  
  try {
    // 将后端返回的时间字符串转换为 Date 对象
    const messageDate = new Date(dateStr);
    
    // 获取当前时间
    const now = new Date();
    
    // 提取消息时间的年月日
    const msgYear = messageDate.getFullYear();
    const msgMonth = messageDate.getMonth();
    const msgDay = messageDate.getDate();
    
    // 提取当前时间的年月日
    const nowYear = now.getFullYear();
    const nowMonth = now.getMonth();
    const nowDay = now.getDate();
    
    // ===========================================
    // 情况1：今天
    // ===========================================
    // 判断条件：年份、月份、日期都相同
    // 显示格式：今天
    // 业务场景：今天的消息分组，使用"今天"更直观
    if (msgYear === nowYear && msgMonth === nowMonth && msgDay === nowDay) {
      return '今天';
    }
    
    // ===========================================
    // 情况2：昨天
    // ===========================================
    // 判断条件：消息时间是当前时间的前一天
    // 计算方式：当前日期减1天，然后比较年月日
    // 显示格式：昨天
    // 业务场景：昨天的消息分组，使用"昨天"突出时效性
    const yesterday = new Date(now);
    yesterday.setDate(nowDay - 1);
    const yesterdayYear = yesterday.getFullYear();
    const yesterdayMonth = yesterday.getMonth();
    const yesterdayDay = yesterday.getDate();
    
    if (msgYear === yesterdayYear && msgMonth === yesterdayMonth && msgDay === yesterdayDay) {
      return '昨天';
    }
    
    // ===========================================
    // 情况3：今年的消息（非今天、非昨天）
    // ===========================================
    // 判断条件：年份相同，但月份或日期不同
    // 显示格式：MM月dd日（如 07月01日）
    // 业务场景：今年的消息不需要显示年份，保持简洁
    if (msgYear === nowYear) {
      const msgMonthStr = (msgMonth + 1).toString().padStart(2, '0');
      const msgDayStr = msgDay.toString().padStart(2, '0');
      return `${msgMonthStr}月${msgDayStr}日`;
    }
    
    // ===========================================
    // 情况4：往年的消息
    // ===========================================
    // 判断条件：年份不同
    // 显示格式：yyyy年MM月dd日（如 2025年12月31日）
    // 业务场景：往年的消息需要显示完整日期，避免歧义
    const msgYearStr = msgYear.toString();
    const msgMonthStr = (msgMonth + 1).toString().padStart(2, '0');
    const msgDayStr = msgDay.toString().padStart(2, '0');
    return `${msgYearStr}年${msgMonthStr}月${msgDayStr}日`;
    
  } catch (error) {
    console.error('格式化消息日期分隔线失败:', error);
    return '';
  }
}

/**
 * 判断两个日期字符串是否属于同一天
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个函数？
 * ===========================================
 * 在消息渲染时，需要判断当前消息和上一条消息是否属于同一天：
 * - 如果不是同一天，需要插入日期分隔线
 * - 如果是同一天，不需要插入日期分隔线
 * 
 * ===========================================
 * 【老师讲解】日期比较逻辑
 * ===========================================
 * 必须使用完整的年月日比较：
 * - 年份比较：getFullYear()
 * - 月份比较：getMonth()
 * - 日期比较：getDate()
 * 
 * 禁止使用：
 * - date.getDate() 单独比较（可能跨年、跨月）
 * - 字符串截取比较（容易出错，不推荐）
 * 
 * @param {string} dateStr1 - 第一个日期字符串
 * @param {string} dateStr2 - 第二个日期字符串
 * @returns {boolean} 是否属于同一天
 */
function isSameDate(dateStr1, dateStr2) {
  if (!dateStr1 || !dateStr2) {
    return false;
  }
  
  try {
    const date1 = new Date(dateStr1);
    const date2 = new Date(dateStr2);
    
    // 比较完整的年月日
    return date1.getFullYear() === date2.getFullYear() &&
           date1.getMonth() === date2.getMonth() &&
           date1.getDate() === date2.getDate();
  } catch (error) {
    console.error('比较日期失败:', error);
    return false;
  }
}

/* ============================================
   全局数据
   作用：存储所有联系人和从后端获取的数据
   ============================================ */

/**
 * 联系人列表数据（从后端API获取）
 * 
 * ===========================================
 * 【老师讲解】为什么改为动态加载？
 * ===========================================
 * - 原来使用模拟数据 CONTACTS，所有用户都看到相同的好友列表
 * - 现在从后端 API /friend/list 获取真实好友关系
 * - 新注册用户没有好友，返回空列表
 * - 好友关系存储在数据库的 friend 表中
 * 
 * ===========================================
 * 【老师讲解】数据结构说明
 * ===========================================
 * 从后端获取的 FriendVO 包含：
 * - friendId: 好友用户ID
 * - nickname: 好友昵称
 * - avatar: 好友头像URL
 * - remark: 备注名
 * - pinned: 是否置顶（0=否, 1=是）
 * - muted: 是否免打扰（0=否, 1=是）
 * - alert: 是否特别关注（0=否, 1=是）
 * - status: 在线状态（0=离线, 1=在线）
 * - createdAt: 添加时间
 * 
 * 前端需要补充的字段：
 * - id: 同 friendId（保持兼容）
 * - name: 同 nickname（保持兼容）
 * - initial: 昵称首字（用于头像显示）
 * - color: 头像颜色索引（0-5）
 * - echoId: Echo ID
 * - bio: 个人简介
 * - phone: 手机号
 * - lastMsg: 最后一条消息
 * - lastTime: 最后消息时间
 * - unread: 未读数量
 * - msgs: 消息历史
 */
let CONTACTS = [];

/**
 * 陌生人池（推荐好友功能）
 */
const STRANGER_POOL = [
  { id: 101, name: '周晨阳', initial: '周', color: 0, echoId: 'echo_zchenyang', bio: '旅行博主 · 走过 42 国', phone: '+86 180 1234 5678', status: 'online', tags: ['旅行', '摄影'], added: false },
  { id: 102, name: '方雨晴', initial: '方', color: 2, echoId: 'echo_fangyuq', bio: '插画师 & 猫奴', phone: '+86 132 8888 9999', status: 'online', tags: ['设计', '艺术'], added: false },
  { id: 103, name: '许明远', initial: '许', color: 1, echoId: 'echo_xumy', bio: 'AI 研究员 | 喜欢爬山', phone: '+86 158 6666 7777', status: 'offline', tags: ['科技', '运动'], added: false },
  { id: 104, name: '林小雨', initial: '雨', color: 0, echoId: 'echo_lxy', bio: '热爱摄影 & 旅行', phone: '+86 138 0000 1111', status: 'online', tags: ['摄影'], added: true },
  { id: 105, name: '沈嘉文', initial: '沈', color: 3, echoId: 'echo_shenjw', bio: '音乐人 · 吉他手', phone: '+86 139 5555 4444', status: 'offline', tags: ['音乐'], added: false },
  { id: 106, name: '顾诗语', initial: '顾', color: 4, echoId: 'echo_gushiyu', bio: '读书 / 写作 / 慢生活', phone: '+86 176 2222 3333', status: 'online', tags: ['文学'], added: false },
];

/** 群组成员数据 */
const GROUP_MEMBERS = {
  4: [
    { id: 1, name: '林小雨', initial: '雨', color: 0, status: 'online' },
    { id: 2, name: '陈建国', initial: '陈', color: 1, status: 'offline' },
    { id: 3, name: '王思琦', initial: '思', color: 2, status: 'online' },
    { id: 6, name: '赵宇', initial: '赵', color: 5, status: 'online' },
    { id: 5, name: '刘悦', initial: '悦', color: 4, status: 'offline' },
  ]
};

/* ============================================
   全局状态变量
   ============================================ */

let activeId = null;                      // 当前激活的联系人ID
let currentEditKey = null;                 // 当前编辑的字段key
let convTab = 'all';                        // 当前会话列表筛选标签
let recentSearches = [];                   // 最近搜索记录

/** 当前用户个人资料 */
let myProfile = {
  name: '林小夏',
  bio: '分享生活的每一刻 ✦',
  phone: '+86 138 **** 8888',
  avatarSrc: ''
};

/** 背景状态管理 */
let bgState = {
  global: { type: 'none', value: '' },     // 全局默认背景
  perContact: {}                            // 按联系人单独设置的背景，key为联系人ID
};

let bgPickerCtx = { scope: 'global', contactId: null };  // 当前背景选择器上下文
let bgPickerTemp = { type: 'none', value: '' };           // 背景选择器临时状态

/** 预设背景颜色列表 */
const BG_PRESETS = [
  { label: '无背景', value: '', type: 'none' },
  { label: '苹果灰', value: '#F2F2F7', type: 'color' },
  { label: '天空蓝', value: '#D6EAFF', type: 'color' },
  { label: '薄荷绿', value: '#D4F5E2', type: 'color' },
  { label: '樱花粉', value: '#FFE4EC', type: 'color' },
  { label: '暖奶白', value: '#FFF8EE', type: 'color' },
  { label: '深空灰', value: '#1C1C1E', type: 'color' },
  { label: '极夜蓝', value: '#0D1B2A', type: 'color' },
  { label: '烟紫', value: '#EDE7F6', type: 'color' },
  { label: '珊瑚橙', value: '#FFF0E6', type: 'color' },
];


/* ============================================
   联系人列表构建
   ============================================ */

/**
 * 对联系人列表排序（按更新时间排序，会话列表已由后端排序）
 * 
 * ===========================================
 * 【老师讲解】为什么不需要额外排序？
 * ===========================================
 * 会话列表由后端查询时已经按 updatedAt 降序排序，
 * 最新消息的会话排在前面，所以前端不需要再排序。
 * 
 * @returns {Array} 排序后的联系人列表
 */
function sortedContacts() {
  return [...CONTACTS];
}

/**
 * 构建会话列表UI
 * 
 * ===========================================
 * 【老师讲解】会话列表与好友列表的区别
 * ===========================================
 * - 好友列表：显示所有好友，按置顶状态排序
 * - 会话列表：显示最近有过聊天的对象，按更新时间排序
 * 
 * 会话数据来自后端 conversation 表：
 * - 包含私聊和群聊
 * - 有最后消息预览
 * - 有未读数量
 * - 有更新时间
 * 
 * @param {string} filter - 搜索过滤关键字
 */
function buildConvList(filter) {
  const list = document.getElementById('convList');
  list.innerHTML = '';
  
  const q = (filter || '').trim().toLowerCase();
  
  // 根据条件过滤联系人
  sortedContacts().filter(c => {
    // 搜索过滤
    if (q && !c.name.toLowerCase().includes(q)) return false;
    // 标签过滤：未读
    if (convTab === 'unread' && c.unread === 0) return false;
    // 标签过滤：群组
    if (convTab === 'group' && c.kind !== 'group') return false;
    return true;
  }).forEach(c => {
    const div = document.createElement('div');
    const displayName = c.remark || c.name;
    
    // 设置样式类
    div.className = 'conv-item' + (activeId === c.id ? ' active' : '');
    div.onclick = () => openConv(c.id);
    
    // 构建头像HTML
    const convAvatarHtml = c.avatar 
      ? `<img src="${c.avatar}" style="width:46px;height:46px;border-radius:50%;object-fit:cover;position:relative;flex-shrink:0" onclick="event.stopPropagation();activeId='${c.id}';openContactProfile()">${c.kind !== 'group' && c.status === 'online' ? '<span class="av-dot"></span>' : ''}`
      : `<div class="av av-color-${c.color}" style="position:relative;flex-shrink:0" onclick="event.stopPropagation();activeId='${c.id}';openContactProfile()"><span>${c.initial}</span>${c.kind !== 'group' && c.status === 'online' ? '<span class="av-dot"></span>' : ''}</div>`;
    
    // 构建HTML
    div.innerHTML = `
      ${convAvatarHtml}
      <div class="conv-body">
        <div class="conv-row1">
          <span class="conv-name">${displayName}</span>
          <span class="conv-time">${c.lastTime}</span>
        </div>
        <div class="conv-preview">${c.lastMsg || ''}</div>
      </div>
      ${c.unread > 0 ? `<span class="badge">${c.unread}</span>` : ''}
    `;
    list.appendChild(div);
  });
}


/* ============================================
   打开会话
   ============================================ */

/**
 * 打开与指定联系人的会话
 * 
 * 为什么这个函数要放在这里？
 * - 这是聊天页面的核心功能
 * - 负责显示聊天界面、更新UI状态
 * 
 * @param {number} id - 联系人ID
 */
function openConv(id) {
  activeId = id;
  const c = CONTACTS.find(x => x.id === id);
  
  // 清除未读数
  c.unread = 0;
  buildConvList(document.getElementById('searchInput').value);
  
  // 显示聊天界面
  document.getElementById('emptyState').style.display = 'none';
  document.getElementById('chatHeader').style.display = 'flex';
  document.getElementById('messagesWrap').style.display = 'flex';
  document.getElementById('inputBar').style.display = 'flex';
  
  // 更新聊天头部信息
  const hav = document.getElementById('chatHeaderAv');
  if (c.avatar) {
    hav.innerHTML = `<img src="${c.avatar}" style="width:48px;height:48px;border-radius:50%;object-fit:cover">`;
    hav.className = 'chat-header-av';
  } else {
    hav.textContent = c.initial;
    hav.className = `chat-header-av av-color-${c.color}`;
  }
  
  const displayName = c.remark || c.name;
  document.getElementById('chatHeaderName').textContent = displayName;
  
  const statusEl = document.getElementById('chatHeaderStatus');
  if (c.kind === 'group') {
    statusEl.textContent = '';
  } else {
    statusEl.textContent = c.status === 'online' ? '在线' : '离线';
    statusEl.style.color = c.status === 'online' ? 'var(--success)' : 'var(--text-placeholder)';
  }
  
  // 加载历史消息（从后端API获取）
  loadHistoryMessages(c);
  
  // 标记消息已读
  markMessagesAsRead(c);
  
  // 应用背景
  applyCurrentChatBg();
  switchPanel('chat');
}


/* ============================================
   历史消息加载
   ============================================ */

/**
 * 加载历史消息（从后端API获取）
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 1. 用户打开聊天对话框
 * 2. 调用 loadHistoryMessages(c)
 * 3. 发送 GET 请求到 /message/history
 * 4. 请求头携带 Authorization: Bearer <token>
 * 5. 请求参数：targetId（好友或群组ID）、targetType（0=好友, 1=群聊）
 * 6. 后端查询数据库，返回消息列表
 * 7. 前端转换消息格式并渲染
 * 
 * ===========================================
 * 【老师讲解】为什么需要分页？
 * ===========================================
 * - 如果聊天记录很多，一次加载所有消息会很慢
 * - 分页加载可以只加载最近的消息
 * - 用户滚动到顶部时再加载更多历史消息
 * 
 * ===========================================
 * 【老师讲解】消息格式转换
 * ===========================================
 * 后端返回的 MessageVO 包含：
 * - id: 消息ID
 * - senderId: 发送者ID
 * - senderNickname: 发送者昵称
 * - content: 消息内容
 * - type: 消息类型（0=文本）
 * - isRead: 是否已读
 * - createdAt: 创建时间
 * 
 * 前端需要转换为：
 * - out: 是否是自己发送的（senderId == 当前用户ID）
 * - text: 消息内容
 * - time: 格式化的时间（HH:mm）
 * 
 * @param {Object} c - 联系人对象
 */
async function loadHistoryMessages(c) {
  const token = sessionStorage.getItem('token');
  if (!token) {
    showToast('未登录，请重新登录');
    window.location.href = '/login.html';
    return;
  }
  
  try {
    // 判断是私聊还是群聊
    const targetType = c.kind === 'group' ? 1 : 0;
    
    // 发送 GET 请求获取历史消息
    const response = await fetch(`/message/history?targetId=${c.targetId}&targetType=${targetType}&page=0&size=50`, {
      method: 'GET',
      headers: {
        'Authorization': 'Bearer ' + token
      }
    });
    
    const result = await response.json();
    
    if (result.code === 200) {
      // 获取当前用户信息（用于判断消息方向）
      const user = sessionStorage.getItem('user');
      const userId = user ? JSON.parse(user).id : null;
      
      // 转换后端消息格式为前端格式
      // 群聊消息需要保留发送者信息，私聊消息不需要
      c.msgs = result.data.map(msg => {
        const isOut = userId !== null && msg.senderId === userId;
        const message = {
          out: isOut,
          text: msg.content,
          time: formatMessageTime(msg.createdAt),
          rawTime: msg.createdAt,
          id: msg.id,
          isRead: msg.isRead === 1
        };
        
        // 如果是群聊且不是自己发送的消息，添加发送者信息
        if (targetType === 1 && !isOut && msg.senderNickname) {
          message.senderId = msg.senderId;
          message.senderNickname = msg.senderNickname;
          message.senderAvatar = msg.senderAvatar || '';
        }
        
        return message;
      });
      
      // 更新最后一条消息
      if (c.msgs.length > 0) {
        const lastMsg = c.msgs[c.msgs.length - 1];
        c.lastMsg = lastMsg.text;
        c.lastTime = '刚刚';
      }
      
      // 渲染消息
      renderMessages(c);
    } else {
      showToast(result.message || '加载历史消息失败');
    }
  } catch (error) {
    console.error('加载历史消息失败：', error);
    showToast('网络异常，加载历史消息失败');
  }
}

/**
 * 标记消息已读
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 1. 用户打开聊天对话框
 * 2. 调用 markMessagesAsRead(c)
 * 3. 发送 PUT 请求到 /message/read
 * 4. 请求头携带 Authorization: Bearer <token>
 * 5. 请求体包含 targetId、targetType
 * 6. 后端更新数据库中未读消息的 is_read 字段为 1
 * 7. 返回成功结果
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个功能？
 * ===========================================
 * - 用户打开聊天对话框后，所有未读消息应该标记为已读
 * - 更新数据库中的已读状态，下次打开时不再显示未读标记
 * - 用于显示已读回执（对方可以看到消息已读）
 * 
 * @param {Object} c - 联系人对象
 */
/**
 * 标记消息已读
 * 
 * ===========================================
 * 【老师讲解】自动已读机制
 * ===========================================
 * 1. 打开聊天窗口时自动调用
 * 2. 收到新消息时自动调用（如果当前在该会话）
 * 3. 调用后端 API 更新数据库状态
 * 4. 更新本地未读计数，保持界面同步
 * 
 * ===========================================
 * 【老师讲解】为什么需要更新本地状态？
 * ===========================================
 * - 后端更新数据库后，前端需要同步更新
 * - 如果只更新数据库不更新本地，界面上的未读红点不会消失
 * - 用户体验不好，以为消息还是未读状态
 * 
 * @param {Object} c - 联系人对象
 */
async function markMessagesAsRead(c) {
  const token = sessionStorage.getItem('token');
  if (!token) {
    return;
  }
  
  try {
    // 判断是私聊还是群聊
    const targetType = c.kind === 'group' ? 1 : 0;
    
    // 发送 PUT 请求标记消息已读
    await fetch('/message/read', {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': 'Bearer ' + token
      },
      body: JSON.stringify({
        targetId: c.targetId,
        targetType: targetType
      })
    });
    
    // ===========================================
    // 更新本地未读计数
    // ===========================================
    // 确保界面上的未读红点立即消失
    c.unread = 0;
    buildConvList(document.getElementById('searchInput').value);
    
    console.log('消息已标记为已读:', c.name);
    
  } catch (error) {
    console.error('标记消息已读失败：', error);
  }
}

/**
 * 渲染消息列表
 * 
 * @param {Object} c - 联系人对象
 */
/**
 * 渲染消息列表
 * 
 * ===========================================
 * 【老师讲解】群聊消息和私聊消息的渲染区别
 * ===========================================
 * - 私聊消息：使用统一的会话对象头像（c.initial, c.color）
 * - 群聊消息：使用发送者的头像和昵称（m.senderId, m.senderNickname）
 * 
 * ===========================================
 * 【老师讲解】消息数据结构
 * ===========================================
 * 私聊消息：{ out: true/false, text: '', time: '' }
 * 群聊消息：{ out: true/false, text: '', time: '', senderId: '', senderNickname: '' }
 * 
 * @param {Object} c - 联系人/群聊对象
 */
/**
 * 渲染消息列表
 * 
 * ===========================================
 * 【老师讲解】Markdown 渲染逻辑
 * ===========================================
 * 1. 判断当前聊天对象是否为 AI 用户（Miya）
 * 2. 如果是 Miya 的消息（非自己发送），使用 marked() 解析 Markdown
 * 3. 如果是普通用户消息，直接显示纯文本
 * 4. 使用 marked.setOptions 配置渲染选项，确保安全和美观
 * 
 * ===========================================
 * 【老师讲解】为什么只对 Miya 的消息渲染 Markdown？
 * ===========================================
 * - 普通用户发送的消息通常是纯文本
 * - Miya 的回复是 AI 生成的，可能包含格式化内容
 * - 避免对普通用户消息误渲染
 */
function renderMessages(c) {
  const wrap = document.getElementById('messagesWrap');
  wrap.innerHTML = '';
  
  // 配置 Markdown 渲染选项
  // breaks: true 表示换行符会被转换为 <br>
  // gfm: true 表示支持 GitHub Flavored Markdown
  marked.setOptions({
    breaks: true,
    gfm: true
  });
  
  let previousDate = null;
  
  c.msgs.forEach(m => {
    const currentDate = m.rawTime;
    
    if (!previousDate || !isSameDate(previousDate, currentDate)) {
      const dateDivider = document.createElement('div');
      dateDivider.className = 'date-divider';
      dateDivider.textContent = formatMessageDateDivider(currentDate);
      wrap.appendChild(dateDivider);
    }
    previousDate = currentDate;
    
    const div = document.createElement('div');
    div.className = 'msg ' + (m.out ? 'out' : 'in');
    
    /**
     * 判断是否为 AI 用户（Miya）的消息
     * 
     * ===========================================
     * 【老师讲解】为什么只对 AI 消息做特殊处理？
     * ===========================================
     * - Miya 的消息是 AI 生成的，可能包含 Markdown 格式
     * - 普通用户消息通常是纯文本
     * - AI 消息可能没有换行符，需要自动分段
     */
    const isAiMessage = c.isAi && !m.out;
    
    // 调试信息：确认 AI 判断逻辑
    console.log('渲染消息调试:', {
      isAi: c.isAi,
      isOut: m.out,
      isAiMessage: isAiMessage,
      markedAvailable: typeof marked !== 'undefined',
      messageText: m.text.substring(0, 50) + '...'
    });
    
    // 处理消息内容
    let messageContent = m.text;
    
    if (isAiMessage && typeof marked !== 'undefined') {
      /**
       * ===========================================
       * 【老师讲解】AI 消息处理流程
       * ===========================================
       * 1. 预处理：智能识别段落边界并添加换行
       *    - AI 回复可能是一整段没有换行的文本
       *    - 通过多种规则识别段落边界
       * 2. 使用 marked() 解析 Markdown
       *    - 支持标题、列表、代码块等格式
       * 3. 添加 .markdown-content 类，应用样式
       */
      try {
        // 预处理：智能分段
        // ===========================================
        // 规则1：在句号、问号、感叹号后添加换行（句子结束）
        // ===========================================
        let processedText = m.text
          .replace(/([。.？?！!])\s*/g, '$1\n\n');
        
        // ===========================================
        // 规则2：在列表项前添加换行（以 - 或 * 开头的列表）
        // ===========================================
        processedText = processedText.replace(/([^\n])\s*(-\s)/g, '$1\n\n$2');
        
        // ===========================================
        // 规则3：在加粗文本前添加换行（**内容**）
        // ===========================================
        processedText = processedText.replace(/([^\n])\s*\*\*/g, '$1\n\n**');
        
        // ===========================================
        // 规则4：清理多余换行（保持最多两个连续换行）
        // ===========================================
        processedText = processedText.replace(/\n{3,}/g, '\n\n').trim();
        
        // ===========================================
        // 规则5：如果文本非常长（超过500字符）且没有换行，
        //        按每100字符左右自动分段
        // ===========================================
        if (processedText.length > 500 && processedText.indexOf('\n') === -1) {
          processedText = processedText.replace(/(.{80,120}[。.？?！!；;]|.{80,120})/g, '$1\n\n').trim();
        }
        
        // 使用 marked() 将 Markdown 转换为 HTML
        const htmlContent = marked.parse(processedText);
        
        // 调试信息：确认 marked 解析结果
        console.log('marked 解析结果:', htmlContent.substring(0, 100) + '...');
        
        messageContent = `<div class="markdown-content">${htmlContent}</div>`;
      } catch (e) {
        console.error('Markdown 渲染失败:', e);
        // 降级处理：简单替换换行符
        messageContent = m.text.replace(/\n/g, '<br>');
      }
    } else {
      /**
       * ===========================================
       * 【老师讲解】备份方案：智能分段处理
       * ===========================================
       * 当 isAi 判断失败但消息看起来像是 AI 回复时，
       * 使用简单的字符串替换来处理换行，确保可读性。
       * 
       * 判断条件：
       * 1. 消息内容包含 ** 标记（Markdown 加粗）
       * 2. 消息内容很长且没有换行符
       * 
       * 处理方式：
       * 1. 在句号、问号、感叹号后添加 <br><br>
       * 2. 在 ** 标记前添加 <br><br>
       * 3. 在列表项前添加 <br>
       */
      let processedText = m.text;
      
      // 如果消息看起来像是 AI 回复（包含 ** 标记或很长），进行智能分段
      if (processedText.includes('**') || processedText.length > 200) {
        // 规则1：在句号、问号、感叹号后添加换行
        processedText = processedText.replace(/([。.？?！!])\s*/g, '$1<br><br>');
        
        // 规则2：在列表项前添加换行
        processedText = processedText.replace(/([^\n])\s*(-\s)/g, '$1<br><br>$2');
        
        // 规则3：在 ** 标记前添加换行
        processedText = processedText.replace(/([^\n])\s*\*\*/g, '$1<br><br>**');
        
        // 规则4：清理多余换行
        processedText = processedText.replace(/<br><br><br>/g, '<br><br>');
        
        messageContent = `<div class="markdown-content">${processedText}</div>`;
      } else {
        // 普通消息，简单处理换行
        messageContent = m.text.replace(/\n/g, '<br>');
      }
    }
    
    if (m.out) {
      div.innerHTML = `
        <span class="msg-time">${m.time}<span class="tick">✓✓</span></span>
        <div><div class="bubble">${messageContent}</div></div>
      `;
    } else {
      const isGroup = c.kind === 'group';
      if (isGroup && m.senderId && m.senderNickname) {
        const senderInitial = m.senderNickname.charAt(0);
        const senderColor = Math.abs(m.senderId) % 6;
        const senderAvatarHtml = m.senderAvatar 
          ? `<img src="${m.senderAvatar}" style="width:40px;height:40px;border-radius:50%;object-fit:cover">`
          : `<div class="msg-av av-color-${senderColor}">${senderInitial}</div>`;
        div.innerHTML = `
          ${senderAvatarHtml}
          <div>
            <div class="msg-sender">${m.senderNickname}</div>
            <div class="bubble">${messageContent}</div>
          </div>
          <span class="msg-time">${m.time}</span>
        `;
      } else {
        const avatarHtml = c.avatar 
          ? `<img src="${c.avatar}" style="width:40px;height:40px;border-radius:50%;object-fit:cover">`
          : `<div class="msg-av av-color-${c.color}">${c.initial}</div>`;
        div.innerHTML = `
          ${avatarHtml}
          <div><div class="bubble">${messageContent}</div></div>
          <span class="msg-time">${m.time}</span>
        `;
      }
    }
    wrap.appendChild(div);
  });
  
  // 滚动到底部
  wrap.scrollTop = wrap.scrollHeight;
}


/* ============================================
   发送消息
   ============================================ */

/**
 * 发送消息
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 1. 用户在输入框输入消息并点击发送
 * 2. 调用 sendMessage() 函数
 * 3. 发送 POST 请求到 /message/send
 * 4. 请求头携带 Authorization: Bearer <token>
 * 5. 请求体包含 receiverId, receiverType, type, content
 * 6. 后端保存消息到数据库
 * 7. 返回 MessageVO（包含消息ID、发送者信息等）
 * 8. 前端显示发送的消息
 * 
 * ===========================================
 * 【老师讲解】为什么使用 fetch()？
 * ===========================================
 * fetch() 是现代浏览器提供的 HTTP 请求 API：
 * 1. Promise-based：支持异步操作，代码更清晰
 * 2. 原生支持：不需要引入 jQuery 等第三方库
 * 3. 功能强大：支持 POST、GET、PUT、DELETE 等方法
 * 
 * ===========================================
 * 【老师讲解】请求参数说明
 * ===========================================
 * - receiverId: 当前聊天对象的ID（好友或群组）
 * - receiverType: 0=私聊, 1=群聊（根据是否是群组判断）
 * - type: 0=文本消息（默认）
 * - content: 消息内容
 * 
 * ===========================================
 * 【老师讲解】如何判断私聊还是群聊？
 * ===========================================
 * 通过联系人的 echoId 是否为空判断：
 * - echoId 为空 → 群组（如"项目组 Echo"）
 * - echoId 不为空 → 好友（如"林小雨"）
 */
async function sendMessage() {
  const input = document.getElementById('msgInput');
  const text = input.value.trim();
  
  // 验证：消息内容不为空且有选中的聊天对象
  if (!text || !activeId) return;
  
  const c = CONTACTS.find(x => x.id === activeId);
  const now = new Date();
  const t = `${now.getHours().toString().padStart(2, '0')}:${now.getMinutes().toString().padStart(2, '0')}`;
  const rawTime = now.toISOString();
  
  // 获取 Token（登录时保存到 sessionStorage）
  const token = sessionStorage.getItem('token');
  if (!token) {
    showToast('未登录，请重新登录');
    window.location.href = '/login.html';
    return;
  }
  
  // 判断是私聊还是群聊
  // echoId 为空表示群组，不为空表示好友
  const receiverType = c.kind === 'group' ? 1 : 0;
  
  try {
    // 优先使用 WebSocket 发送消息
    if (ws && wsStatus === 2) {
      // 使用 WebSocket 发送消息
      sendWebSocketMessage({
        type: 'CHAT',
        receiverId: c.targetId,
        receiverType: receiverType,
        content: text
      });
      
      // 发送成功后的本地处理
      handleMessageSentSuccess(c, text, t, rawTime);
    } else {
      // WebSocket 未连接，使用 HTTP 发送
      const response = await fetch('/message/send', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': 'Bearer ' + token
        },
        body: JSON.stringify({
          receiverId: c.targetId,
          receiverType: receiverType,
          type: 0,  // 文本消息
          content: text
        })
      });
      
      const result = await response.json();
      
      if (result.code === 200) {
        handleMessageSentSuccess(c, text, t, rawTime);
      } else {
        showToast(result.message || '发送失败');
      }
    }
  } catch (error) {
    // 网络错误
    console.error('发送消息失败：', error);
    showToast('网络异常，发送失败');
  }
}

/**
 * 添加群聊消息到聊天窗口
 * 
 * ===========================================
 * 【老师讲解】群聊消息处理
 * ===========================================
 * 群聊消息需要显示发送者的头像和昵称，
 * 而不是群聊的统一头像。
 * 
 * @param {number} senderId - 发送者 ID
 * @param {string} senderNickname - 发送者昵称
 * @param {string} senderAvatar - 发送者头像 URL
 * @param {string} content - 消息内容
 * @param {string} timestamp - 时间戳
 */
function addGroupMsgToChat(senderId, senderNickname, senderAvatar, content, timestamp) {
  const c = CONTACTS.find(c => c.id === activeId);
  if (!c) return;
  
  const timeStr = formatMessageTime(timestamp);
  
  c.msgs.push({
    out: false,
    text: content,
    time: timeStr,
    rawTime: timestamp,
    senderId: senderId,
    senderNickname: senderNickname,
    senderAvatar: senderAvatar || ''
  });
  
  renderMessages(c);
}

function addMsgToChat(content, timestamp, isSelf) {
  const c = CONTACTS.find(c => c.id === activeId);
  if (!c) return;
  
  const timeStr = formatMessageTime(timestamp);
  
  c.msgs.push({
    out: isSelf,
    text: content,
    time: timeStr,
    rawTime: timestamp
  });
  
  renderMessages(c);
}

/**
 * 消息发送成功后的本地处理
 * 
 * ===========================================
 * 【老师讲解】为什么需要这个函数？
 * ===========================================
 * - WebSocket 和 HTTP 发送成功后都需要执行相同的本地处理逻辑
 * - 提取为独立函数，避免代码重复
 * 
 * @param {Object} c - 联系人对象
 * @param {string} text - 消息内容
 * @param {string} time - 发送时间
 */
function handleMessageSentSuccess(c, text, time, rawTime) {
  // 添加发送的消息到本地数据
  c.msgs.push({ out: true, text, time, rawTime });
  c.lastMsg = text;
  c.lastTime = '刚刚';
  
  // 将该联系人移到数组最前面
  const convIndex = CONTACTS.findIndex(x => x.id === c.id);
  if (convIndex !== -1) {
    CONTACTS.splice(convIndex, 1);
    CONTACTS.unshift(c);
  }
  
  // 清空输入框
  const input = document.getElementById('msgInput');
  input.value = '';
  document.getElementById('sendBtn').disabled = true;
  autoResize(input);
  
  // 重新渲染消息
  renderMessages(c);
  buildConvList(document.getElementById('searchInput').value);
}

/* ============================================
   联系人资料弹窗
   ============================================ */

/**
 * 打开联系人资料弹窗
 * 
 * 为什么这个函数要放在这里？
 * - 这是聊天页面的辅助功能
 * - 显示联系人详细信息和快捷操作
 */
async function openContactProfile() {
  if (!activeId) return;
  let c = CONTACTS.find(x => x.id === activeId);
  
  const token = sessionStorage.getItem('token');
  if (token && c.kind !== 'group') {
    try {
      const response = await fetch(`/user/info/${c.targetId}`, {
        method: 'GET',
        headers: {
          'Authorization': 'Bearer ' + token
        }
      });
      const result = await response.json();
      if (result.code === 200 && result.data) {
        const userInfo = result.data;
        c.avatar = userInfo.avatar || c.avatar;
        c.name = userInfo.nickname || c.name;
        c.bio = userInfo.bio || c.bio;
        c.echoId = userInfo.echoId || c.echoId;
        c.status = userInfo.status === 1 ? 'online' : 'offline';
      }
    } catch (error) {
      console.error('获取联系人信息失败:', error);
    }
  }
  
  const sheet = document.getElementById('contactSheet');
  const statusColor = c.status === 'online' ? 'var(--success)' : 'var(--text-placeholder)';
  
  sheet.innerHTML = `
    <div class="sheet-header">
      <h3>联系人资料</h3>
      <button class="sheet-close" onclick="closeOverlay('contactOverlay')"><i class="ti ti-x"></i></button>
    </div>
    <div class="profile-avatar-section">
      <div class="profile-av-ring">
        ${c.avatar ? `<img src="${c.avatar}" class="profile-av" style="width:80px;height:80px;border-radius:50%;object-fit:cover">` : `<div class="profile-av av-color-${c.color}" style="font-size:28px;font-weight:600;color:inherit"><span>${c.initial}</span></div>`}
        ${c.kind !== 'group' ? `<div class="profile-av-static"><i class="ti ti-${c.status === 'online' ? 'circle-check' : 'circle-x'}" style="color:${statusColor};font-size:13px"></i></div>` : ''}
      </div>
      <div class="settings-name-display">${c.remark || c.name}</div>
      ${c.remark ? `<div style="font-size:12px;color:var(--text-placeholder)">原名：${c.name}</div>` : ''}
      <div class="settings-bio-display">${c.bio}</div>
      ${c.echoId ? `<div style="font-size:12px;color:var(--text-placeholder);margin-top:2px">${c.echoId}</div>` : ''}
    </div>
    <div class="contact-quick-actions">
      <div class="quick-action" onclick="closeOverlay('contactOverlay');openConv('${c.id}')">
        <div class="quick-action-btn"><i class="ti ti-message-circle"></i></div>
        <span>发消息</span>
      </div>
      <div class="quick-action" onclick="showToast('语音通话')">
        <div class="quick-action-btn"><i class="ti ti-phone"></i></div>
        <span>语音</span>
      </div>
      <div class="quick-action" onclick="showToast('视频通话')">
        <div class="quick-action-btn"><i class="ti ti-video"></i></div>
        <span>视频</span>
      </div>
      ${c.phone ? `<div class="quick-action" onclick="showToast('拨打 ${c.phone}')">
        <div class="quick-action-btn"><i class="ti ti-device-mobile"></i></div>
        <span>拨号</span>
      </div>` : ''}
    </div>
    <div class="settings-group">
      <div class="settings-group-label">备注与设置</div>
      <div class="settings-row" onclick="openEditSheet('remark_${c.id}','设置备注名','text','${c.remark || ''}')">
        <div class="settings-row-icon" style="background:#E3F0FF"><i class="ti ti-tag" style="color:#0063CC"></i></div>
        <div class="settings-row-body">
          <div class="settings-row-label">备注名</div>
          <div class="settings-row-value" id="contactRemarkVal_${c.id}">${c.remark || '未设置备注'}</div>
        </div>
        <i class="ti ti-chevron-right settings-row-arrow"></i>
      </div>
      <div class="settings-row" onclick="toggleContactProp('${c.id}','pinned')">
        <div class="settings-row-icon" style="background:#FFF0E3"><i class="ti ti-pin" style="color:#C84B00"></i></div>
        <div class="settings-row-body"><div class="settings-row-label">置顶聊天</div></div>
        <label class="toggle" onclick="event.stopPropagation()">
          <input type="checkbox" id="togglePin_${c.id}" ${c.pinned ? 'checked' : ''} onchange="toggleContactProp('${c.id}','pinned')">
          <div class="toggle-track"></div>
          <div class="toggle-thumb"></div>
        </label>
      </div>
      <div class="settings-row" onclick="toggleContactProp('${c.id}','muted')">
        <div class="settings-row-icon" style="background:#F0E3FF"><i class="ti ti-bell-off" style="color:#702FCB"></i></div>
        <div class="settings-row-body"><div class="settings-row-label">消息免打扰</div></div>
        <label class="toggle" onclick="event.stopPropagation()">
          <input type="checkbox" id="toggleMute_${c.id}" ${c.muted ? 'checked' : ''} onchange="toggleContactProp('${c.id}','muted')">
          <div class="toggle-track"></div>
          <div class="toggle-thumb"></div>
        </label>
      </div>
      <div class="settings-row" onclick="toggleContactProp('${c.id}','alert')">
        <div class="settings-row-icon" style="background:#F3E5F9"><i class="ti ti-star" style="color:#7B2FB5"></i></div>
        <div class="settings-row-body">
          <div class="settings-row-label">特别关注</div>
          <div class="settings-row-value">消息来时强提醒</div>
        </div>
        <label class="toggle" onclick="event.stopPropagation()">
          <input type="checkbox" id="toggleAlert_${c.id}" ${c.alert ? 'checked' : ''} onchange="toggleContactProp('${c.id}','alert')">
          <div class="toggle-track"></div>
          <div class="toggle-thumb"></div>
        </label>
      </div>
    </div>
    ${c.phone ? `
    <div class="settings-group">
      <div class="settings-group-label">联系方式</div>
      <div class="settings-row">
        <div class="settings-row-icon" style="background:#E3F9F9"><i class="ti ti-phone" style="color:#0A8585"></i></div>
        <div class="settings-row-body"><div class="settings-row-label">手机号</div><div class="settings-row-value">${c.phone}</div></div>
      </div>
    </div>` : ''}
    ${c.kind === 'group' ? buildGroupSettingsHTML(c.targetId, c.name) : ''}
    <div class="settings-group">
      <div class="settings-group-label">聊天外观</div>
      <div class="settings-row" onclick="closeBgOverlayAndOpenBg('${c.id}')">
        <div class="settings-row-icon" style="background:#E5F9EE"><i class="ti ti-palette" style="color:#1B7A3B"></i></div>
        <div class="settings-row-body">
          <div class="settings-row-label">单独设置背景</div>
          <div class="settings-row-value" id="chatBgVal_${c.id}">${bgState.perContact[c.id] ? bgState.perContact[c.id].type === 'image' ? '自定义图片' : bgState.perContact[c.id].value : '跟随全局设置'}</div>
        </div>
        <i class="ti ti-chevron-right settings-row-arrow"></i>
      </div>
    </div>
    <div class="settings-group" style="padding-bottom:20px">
      <div class="settings-group-label">操作</div>
      <div class="settings-row" onclick="showToast('已举报 ${c.name}')">
        <div class="settings-row-icon" style="background:#FFF3E3"><i class="ti ti-alert-triangle" style="color:#B5680A"></i></div>
        <div class="settings-row-body"><div class="settings-row-label" style="color:#B5680A">举报</div></div>
      </div>
      <div class="settings-row" onclick="showToast('已拉黑 ${c.name}')">
        <div class="settings-row-icon" style="background:#FDECEA"><i class="ti ti-user-off" style="color:var(--danger)"></i></div>
        <div class="settings-row-body"><div class="settings-row-label" style="color:var(--danger)">拉黑</div></div>
      </div>
      ${c.kind === 'friend' ? `<div class="settings-row" onclick="deleteFriend(${c.targetId}, '${c.name}')">
        <div class="settings-row-icon" style="background:#FDECEA"><i class="ti ti-trash" style="color:var(--danger)"></i></div>
        <div class="settings-row-body"><div class="settings-row-label" style="color:var(--danger)">删除好友</div></div>
      </div>` : ''}
    </div>
  `;
  document.getElementById('contactOverlay').classList.add('open');
  
  if (c.kind === 'group') {
    updateGroupActionBtn(c.targetId);
  }
}

/**
 * 删除好友
 * 
 * ============================================
 * 【老师讲解】数据流向
 * ============================================
 * 1. 用户在联系人资料弹窗中点击"删除好友"按钮
 * 2. 弹出确认对话框
 * 3. 用户确认后，发送 DELETE 请求到 /friend/{friendId}
 * 4. 请求头携带 Authorization: Bearer <token>
 * 5. 后端处理成功后，返回 Result.success()
 * 6. 前端显示提示消息，并关闭弹窗
 * 
 * @param {number} friendId - 好友ID
 * @param {string} friendName - 好友昵称
 */
function deleteFriend(friendId, friendName) {
  // 确认对话框
  if (!confirm(`确定要删除好友 "${friendName}" 吗？删除后将无法恢复。`)) {
    return;
  }

  fetch('/friend/' + friendId, {
    method: 'DELETE',
    headers: {
      'Authorization': 'Bearer ' + sessionStorage.getItem('token')
    }
  })
  .then(response => response.json())
  .then(data => {
    if (data.code === 200) {
      showToast('已删除好友');
      closeOverlay('contactOverlay');
      
      // 更新会话列表（从本地移除）
      const index = CONTACTS.findIndex(c => c.targetId === friendId && c.kind === 'friend');
      if (index > -1) {
        CONTACTS.splice(index, 1);
        buildConvList(document.getElementById('searchInput').value);
      }
      
      // 更新通讯录好友列表（从本地移除）
      const friendIndex = FRIENDS.findIndex(f => f.id === friendId);
      if (friendIndex > -1) {
        FRIENDS.splice(friendIndex, 1);
        buildContacts(document.getElementById('contactSearchInput').value);
      }
      
      // 如果正在聊天的好友被删除，显示空状态
      if (activeId && activeId.startsWith(`${friendId}_0`)) {
        activeId = null;
        document.getElementById('emptyState').style.display = 'flex';
        document.getElementById('chatHeader').style.display = 'none';
        document.getElementById('messagesWrap').style.display = 'none';
        document.getElementById('inputBar').style.display = 'none';
      }
    } else {
      showToast(data.message || '删除失败');
    }
  })
  .catch(error => {
    console.error('Error:', error);
    showToast('网络错误');
  });
}


/* ============================================
   群聊设置
   ============================================ */

/**
 * 构建群聊设置HTML
 * 
 * ===========================================
 * 【老师讲解】群聊设置功能
 * ===========================================
 * - 群昵称设置：修改群名称（只有群主或管理员可以修改）
 * - 群成员列表：显示群成员信息
 * - 解散群聊：只有群主可以操作
 * - 退出群聊：普通成员可以操作
 * 
 * ===========================================
 * 【老师讲解】为什么需要动态获取角色？
 * ===========================================
 * 用户角色不同，显示的操作按钮不同：
 * - 群主：显示"解散群聊"按钮
 * - 普通成员：显示"退出群聊"按钮
 * 需要先调用接口获取用户角色，再生成对应的按钮。
 * 
 * @param {number} groupId - 群组ID
 * @param {string} groupName - 群组名称
 * @returns {string} 群聊设置HTML
 */
function buildGroupSettingsHTML(groupId, groupName) {
  return `
    <div class="settings-group">
      <div class="settings-group-label">群聊设置</div>
      <div class="settings-row" onclick="openEditSheet('groupNickname_${groupId}','设置我的群昵称','text','')">
        <div class="settings-row-icon" style="background:#E3F0FF"><i class="ti ti-tag" style="color:#0063CC"></i></div>
        <div class="settings-row-body">
          <div class="settings-row-label">我的群昵称</div>
          <div class="settings-row-value" id="groupNicknameVal_${groupId}">使用默认昵称</div>
        </div>
        <i class="ti ti-chevron-right settings-row-arrow"></i>
      </div>
      <div class="settings-row" onclick="showGroupMembers(${groupId}, '${groupName}')">
        <div class="settings-row-icon" style="background:#E5F9EE"><i class="ti ti-users" style="color:#1B7A3B"></i></div>
        <div class="settings-row-body">
          <div class="settings-row-label">群成员</div>
          <div class="settings-row-value">查看全部</div>
        </div>
        <i class="ti ti-chevron-right settings-row-arrow"></i>
      </div>
    </div>
    <div class="settings-group">
      <div class="settings-group-label">危险操作</div>
      <div id="groupActionBtn_${groupId}" class="settings-row danger-action">
        <div class="settings-row-icon" style="background:#FFECEC"><i class="ti ti-alert-triangle" style="color:#D93025"></i></div>
        <div class="settings-row-body">
          <div class="settings-row-label">获取角色中...</div>
          <div class="settings-row-value"></div>
        </div>
      </div>
    </div>
  `;
}

/**
 * 获取用户在群中的角色并更新操作按钮
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 1. 调用 GET /group-member/role?groupId=&userId= 获取角色
 * 2. 根据角色（0=成员, 1=管理员, 2=群主）显示不同按钮
 * 3. 群主显示"解散群聊"，普通成员显示"退出群聊"
 * 
 * @param {number} groupId - 群组ID
 */
async function updateGroupActionBtn(groupId) {
  const userId = getCurrentUserId();
  if (!userId) {
    return;
  }
  
  try {
    const response = await fetch(`/group-member/role?groupId=${groupId}&userId=${userId}`, {
      method: 'GET',
      headers: { 'Authorization': 'Bearer ' + sessionStorage.getItem('token') }
    });
    const result = await response.json();
    
    const btnEl = document.getElementById(`groupActionBtn_${groupId}`);
    if (!btnEl) return;
    
    if (result.code === 200 && result.data !== null) {
      const role = result.data;
      if (role === 2) {
        btnEl.innerHTML = `
          <div class="settings-row-icon" style="background:#FFECEC"><i class="ti ti-alert-triangle" style="color:#D93025"></i></div>
          <div class="settings-row-body">
            <div class="settings-row-label">解散群聊</div>
            <div class="settings-row-value"></div>
          </div>
          <i class="ti ti-chevron-right settings-row-arrow"></i>
        `;
        btnEl.onclick = () => dissolveGroup(groupId);
      } else {
        btnEl.innerHTML = `
          <div class="settings-row-icon" style="background:#FFECEC"><i class="ti ti-arrow-left-circle" style="color:#D93025"></i></div>
          <div class="settings-row-body">
            <div class="settings-row-label">退出群聊</div>
            <div class="settings-row-value"></div>
          </div>
          <i class="ti ti-chevron-right settings-row-arrow"></i>
        `;
        btnEl.onclick = () => leaveGroup(groupId);
      }
    } else {
      btnEl.style.display = 'none';
    }
  } catch (error) {
    console.error('获取群角色失败:', error);
    document.getElementById(`groupActionBtn_${groupId}`).style.display = 'none';
  }
}

/**
 * 解散群聊
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 1. 弹出确认对话框，确认解散群聊
 * 2. 发送 DELETE 请求到 /group/{groupId}
 * 3. 成功后更新前端会话列表，显示空状态
 * 
 * ===========================================
 * 【老师讲解】为什么需要二次确认？
 * ===========================================
 * 解散群聊是危险操作，一旦执行不可恢复：
 * - 所有成员的会话记录会被删除
 * - 所有群成员关系会被删除
 * - 群组本身会被删除
 * 需要二次确认防止误操作。
 * 
 * @param {number} groupId - 群组ID
 */
function dissolveGroup(groupId) {
  const c = CONTACTS.find(x => x.targetId === groupId && x.kind === 'group');
  const groupName = c ? c.name : '该群聊';
  
  if (!confirm(`确定要解散群聊"${groupName}"吗？\n\n此操作不可恢复，所有群成员将会被移出群聊。`)) {
    return;
  }
  
  fetch(`/group/${groupId}`, {
    method: 'DELETE',
    headers: {
      'Authorization': 'Bearer ' + sessionStorage.getItem('token')
    }
  })
  .then(response => response.json())
  .then(data => {
    if (data.code === 200) {
      showToast('群聊已解散');
      closeOverlay('contactOverlay');
      
      const index = CONTACTS.findIndex(x => x.targetId === groupId && x.kind === 'group');
      if (index > -1) {
        CONTACTS.splice(index, 1);
        buildConvList(document.getElementById('searchInput').value);
      }
      
      if (activeId && activeId.startsWith(`${groupId}_`)) {
        activeId = null;
        document.getElementById('emptyState').style.display = 'flex';
        document.getElementById('chatHeader').style.display = 'none';
        document.getElementById('messagesWrap').style.display = 'none';
        document.getElementById('inputBar').style.display = 'none';
      }
    } else {
      showToast(data.message || '解散失败');
    }
  })
  .catch(error => {
    console.error('解散群聊失败:', error);
    showToast('网络错误');
  });
}

/**
 * 退出群聊
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 1. 弹出确认对话框，确认退出群聊
 * 2. 发送 DELETE 请求到 /group/{groupId}/leave
 * 3. 成功后更新前端会话列表，显示空状态
 * 
 * ===========================================
 * 【老师讲解】退出和解散的区别
 * ===========================================
 * - 退出群聊：只有当前用户离开，群组继续存在
 * - 解散群聊：所有成员都被移出，群组被删除
 * 
 * @param {number} groupId - 群组ID
 */
function leaveGroup(groupId) {
  const c = CONTACTS.find(x => x.targetId === groupId && x.kind === 'group');
  const groupName = c ? c.name : '该群聊';
  
  if (!confirm(`确定要退出群聊"${groupName}"吗？\n\n退出后将不再接收该群消息。`)) {
    return;
  }
  
  fetch(`/group/${groupId}/leave`, {
    method: 'DELETE',
    headers: {
      'Authorization': 'Bearer ' + sessionStorage.getItem('token')
    }
  })
  .then(response => response.json())
  .then(data => {
    if (data.code === 200) {
      showToast('已退出群聊');
      closeOverlay('contactOverlay');
      
      const index = CONTACTS.findIndex(x => x.targetId === groupId && x.kind === 'group');
      if (index > -1) {
        CONTACTS.splice(index, 1);
        buildConvList(document.getElementById('searchInput').value);
      }
      
      if (activeId && activeId.startsWith(`${groupId}_`)) {
        activeId = null;
        document.getElementById('emptyState').style.display = 'flex';
        document.getElementById('chatHeader').style.display = 'none';
        document.getElementById('messagesWrap').style.display = 'none';
        document.getElementById('inputBar').style.display = 'none';
      }
    } else {
      showToast(data.message || '退出失败');
    }
  })
  .catch(error => {
    console.error('退出群聊失败:', error);
    showToast('网络错误');
  });
}

/**
 * 设置群昵称（群名称）
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 1. 用户在群聊设置中点击"群昵称"
 * 2. 弹出编辑框，用户输入新群名称
 * 3. 点击确定后，发送 PUT 请求到 /group/update
 * 4. 请求体：{"id": groupId, "name": newGroupName}
 * 5. 请求头携带 Authorization: Bearer <token>
 * 6. 后端处理成功后，返回 Result.success() 包含更新后的群组信息
 * 7. 前端显示提示消息，并更新会话列表和聊天头部
 * 
 * ===========================================
 * 【老师讲解】为什么使用 PUT 请求？
 * ===========================================
 * PUT 请求用于更新资源，符合 RESTful API 规范。
 * 更新群组信息是对现有资源的修改，应该使用 PUT 方法。
 * 
 * @param {number} groupId - 群组ID
 * @param {string} groupName - 新的群名称
 */
/**
 * 设置群昵称（群名称）
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 1. 用户在群聊设置中点击"群昵称"
 * 2. 弹出编辑框，用户输入新群昵称
 * 3. 点击确定后，发送 PUT 请求到 /group-member/group-nickname
 * 4. 后端更新 group_member 表的 group_nickname 字段
 * 5. 前端更新界面显示和本地缓存
 * 
 * ===========================================
 * 【老师讲解】为什么需要更新本地缓存？
 * ===========================================
 * - 刷新页面后，前端会从后端重新加载数据
 * - 如果只更新界面不更新缓存，刷新后数据会从数据库重新加载
 * - 但这里的问题是：群昵称存储在 group_member 表中，刷新后应该从数据库读取
 * - 实际问题：群昵称设置成功后，需要更新本地 CONTACTS 数组中的群昵称信息
 * 
 * @param {number} groupId - 群组ID
 * @param {string} groupNickname - 新的群昵称
 */
function setGroupNickname(groupId, groupNickname) {
  const token = sessionStorage.getItem('token');
  if (!token) {
    showToast('请先登录');
    return;
  }

  fetch('/group-member/group-nickname', {
    method: 'PUT',
    headers: {
      'Authorization': 'Bearer ' + token,
      'Content-Type': 'application/x-www-form-urlencoded'
    },
    body: `groupId=${groupId}&groupNickname=${encodeURIComponent(groupNickname || '')}`
  })
  .then(response => response.json())
  .then(data => {
    if (data.code === 200) {
      showToast('群昵称设置成功');
      
      // 更新设置弹窗中的显示
      const valEl = document.getElementById(`groupNicknameVal_${groupId}`);
      if (valEl) {
        valEl.textContent = groupNickname || '使用默认昵称';
      }

      // ===========================================
      // 更新本地缓存中的群昵称
      // ===========================================
      // 找到对应的群聊联系人
      const c = CONTACTS.find(x => x.targetId === groupId && x.kind === 'group');
      if (c) {
        // 更新群昵称（如果有设置），否则使用原昵称
        c.groupNickname = groupNickname || null;
        
        // 如果当前正在该群聊窗口中，刷新消息列表以更新昵称显示
        if (activeId === c.id) {
          loadMessages(c);
        }
        
        // 刷新会话列表
        buildConvList(document.getElementById('searchInput').value);
      }
    } else {
      showToast(data.message || '设置失败');
    }
  })
  .catch(error => {
    console.error('Error:', error);
    showToast('网络错误');
  });
}

/**
 * 显示群成员列表
 * 
 * ===========================================
 * 【老师讲解】完整的群成员列表展示功能
 * ===========================================
 * 
 * 完整调用链：
 * 点击群成员按钮 → showGroupMembers() → fetch API → GET /group-member/list?groupId=1 → 后端返回 GroupMemberVO 列表 → 渲染成员列表
 * 
 * ===========================================
 * 【老师讲解】数据流向
 * ===========================================
 * 1. 点击群成员按钮
 * 2. 调用 showGroupMembers(groupId, groupName)
 * 3. 发送 GET 请求到 /group-member/list?groupId=groupId
 * 4. 后端返回群成员列表（GroupMemberVO 数组）
 * 5. 渲染群成员列表弹窗
 * 6. 显示成员的头像、昵称、角色和在线状态
 * 
 * ===========================================
 * 【老师讲解】角色显示逻辑
 * ===========================================
 * - role=0：普通成员，不显示角色标识
 * - role=1：管理员，显示"管理员"标签
 * - role=2：群主，显示"群主"标签
 * 
 * ===========================================
 * 【老师讲解】在线状态显示逻辑
 * ===========================================
 * - status=0：离线，显示灰色圆点
 * - status=1：在线，显示绿色圆点
 * 
 * @param {number} groupId - 群组ID
 * @param {string} groupName - 群组名称
 */
function showGroupMembers(groupId, groupName) {
  const token = sessionStorage.getItem('token');
  if (!token) {
    showToast('请先登录');
    return;
  }

  const contactOverlay = document.getElementById('contactOverlay');
  if (contactOverlay) {
    contactOverlay.classList.remove('open');
  }

  const loadingToast = document.createElement('div');
  loadingToast.className = 'toast';
  loadingToast.textContent = '加载中...';
  document.body.appendChild(loadingToast);
  setTimeout(() => loadingToast.remove(), 2000);

  fetch(`/group-member/list?groupId=${groupId}`, {
    method: 'GET',
    headers: {
      'Authorization': `Bearer ${token}`,
      'Content-Type': 'application/json'
    }
  })
  .then(response => {
    if (!response.ok) {
      throw new Error('网络请求失败');
    }
    return response.json();
  })
  .then(data => {
    if (data.code === 200 && data.data) {
      console.log('群成员数据:', data.data);
      renderGroupMembers(data.data, groupName);
    } else {
      showToast(data.message || '获取群成员列表失败');
    }
  })
  .catch(error => {
    console.error('获取群成员列表失败:', error);
    showToast('获取群成员列表失败');
  });
}

/**
 * 渲染群成员列表弹窗
 * 
 * @param {Array} members - 群成员列表
 * @param {string} groupName - 群组名称
 */
function renderGroupMembers(members, groupName) {
  const modal = document.createElement('div');
  modal.className = 'overlay';
  modal.id = 'groupMemberOverlay';
  modal.onclick = (e) => {
    if (e.target === modal) {
      modal.classList.remove('open');
      setTimeout(() => modal.remove(), 300);
    }
  };

  const modalContent = document.createElement('div');
  modalContent.className = 'sheet';
  modalContent.onclick = (e) => e.stopPropagation();

  const header = document.createElement('div');
  header.className = 'sheet-header';
  header.innerHTML = `
    <h3>${groupName} - 群成员 (${members.length})</h3>
    <button class="sheet-close" onclick="document.getElementById('groupMemberOverlay').classList.remove('open');setTimeout(()=>document.getElementById('groupMemberOverlay').remove(),300)"><i class="ti ti-x"></i></button>
  `;

  const memberList = document.createElement('div');
  memberList.style.maxHeight = '500px';
  memberList.style.overflowY = 'auto';
  memberList.style.padding = '12px';

  members.sort((a, b) => {
    const roleA = a.role || 0;
    const roleB = b.role || 0;
    return roleB - roleA;
  });

  members.forEach(member => {
    const memberItem = document.createElement('div');
    memberItem.className = 'group-member-item';
    memberItem.style.display = 'flex';
    memberItem.style.alignItems = 'center';
    memberItem.style.padding = '12px';
    memberItem.style.borderBottom = '1px solid #f0f0f0';

    const avatar = document.createElement('div');
    avatar.className = 'msg-av av-color-' + (Math.abs(member.userId) % 6);
    avatar.style.width = '40px';
    avatar.style.height = '40px';
    avatar.style.borderRadius = '50%';
    avatar.style.display = 'flex';
    avatar.style.alignItems = 'center';
    avatar.style.justifyContent = 'center';
    avatar.style.color = 'white';
    avatar.style.fontWeight = 'bold';
    avatar.style.marginRight = '12px';
    avatar.textContent = member.nickname ? member.nickname.charAt(0) : '?';

    const info = document.createElement('div');
    info.style.flex = '1';

    const nameRow = document.createElement('div');
    nameRow.style.display = 'flex';
    nameRow.style.alignItems = 'center';
    nameRow.style.gap = '8px';

    const nickname = document.createElement('span');
    nickname.style.fontWeight = '500';
    nickname.textContent = member.groupNickname || member.nickname || '未知';

    let roleLabel = '';
    if (member.role === 2) {
      roleLabel = '群主';
    } else if (member.role === 1) {
      roleLabel = '管理员';
    }

    if (roleLabel) {
      const roleSpan = document.createElement('span');
      roleSpan.style.fontSize = '11px';
      roleSpan.style.padding = '2px 6px';
      roleSpan.style.borderRadius = '4px';
      roleSpan.style.background = member.role === 2 ? '#ff6b6b' : '#ffa502';
      roleSpan.style.color = 'white';
      roleSpan.textContent = roleLabel;
      nameRow.appendChild(roleSpan);
    }

    nameRow.appendChild(nickname);
    info.appendChild(nameRow);

    if (member.echoId) {
      const echoId = document.createElement('div');
      echoId.style.fontSize = '12px';
      echoId.style.color = '#999';
      echoId.textContent = member.echoId;
      info.appendChild(echoId);
    }

    memberItem.appendChild(avatar);
    memberItem.appendChild(info);
    memberList.appendChild(memberItem);
  });

  modalContent.appendChild(header);
  modalContent.appendChild(memberList);
  modal.appendChild(modalContent);
  document.body.appendChild(modal);

  setTimeout(() => {
    modal.classList.add('open');
  }, 10);
}

/* ============================================
   切换联系人属性
   ============================================ */

/**
 * 切换联系人的属性（置顶、免打扰、特别关注）
 * 
 * @param {number} id - 联系人ID
 * @param {string} prop - 属性名
 */
function toggleContactProp(id, prop) {
  const c = CONTACTS.find(x => x.id === id);
  c[prop] = !c[prop];
  
  const checkEl = document.getElementById(`toggle${prop.charAt(0).toUpperCase() + prop.slice(1)}_${id}`);
  if (checkEl) checkEl.checked = c[prop];
  
  const labels = {
    pinned: ['已置顶', '取消置顶'],
    muted: ['消息免打扰已开启', '消息免打扰已关闭'],
    alert: ['已设为特别关注', '已取消特别关注']
  };
  
  showToast(c[prop] ? labels[prop][0] : labels[prop][1]);
  buildConvList(document.getElementById('searchInput').value);
  
  if (activeId === id) {
    document.getElementById('chatHeaderName').textContent = c.remark ? `${c.remark} (${c.name})` : c.name;
  }
  
  // 如果显示了背景值，也更新一下
  const bgValEl = document.getElementById('chatBgVal_' + id);
  if (bgValEl) {
    const bg = bgState.perContact[id];
    bgValEl.textContent = bg ? bg.type === 'image' ? '自定义图片' : bg.value : '跟随全局设置';
  }
}


/* ============================================
   通讯录面板
   ============================================ */

/**
 * 构建通讯录列表
 * 
 * ===========================================
 * 【老师讲解】为什么使用 FRIENDS 数组？
 * ===========================================
 * - FRIENDS 数组专门存储好友列表，不包含群聊
 * - CONTACTS 数组存储会话列表（包含私聊和群聊）
 * - 通讯录应该只显示好友，不应该显示群聊
 * 
 * @param {string} filter - 搜索过滤关键字
 */
function buildContacts(filter) {
  const body = document.getElementById('contactsBody');
  body.innerHTML = '';
  
  const q = (filter || '').trim().toLowerCase();
  // 使用 FRIENDS 数组（只包含好友），不使用 CONTACTS（包含会话和群聊）
  const filtered = FRIENDS.filter(c => !q
    || (c.name || '').toLowerCase().includes(q)
    || (c.remark || '').toLowerCase().includes(q)
    || (c.echoId || '').toLowerCase().includes(q));
  
  // 按首字母分组
  const groups = {};
  filtered.forEach(c => {
    const key = (c.remark || c.name)[0];
    if (!groups[key]) groups[key] = [];
    groups[key].push(c);
  });
  
  if (!filtered.length) {
    body.innerHTML = `<div style="padding:48px 20px;text-align:center;color:var(--text-placeholder);font-size:14px">无匹配联系人</div>`;
    return;
  }
  
  Object.keys(groups).sort().forEach(key => {
    const g = document.createElement('div');
    g.className = 'alpha-group';
    g.innerHTML = `<div class="alpha-label">${key}</div>`;
    
    groups[key].forEach(c => {
      const row = document.createElement('div');
      row.className = 'contact-row';
      // 添加好友ID到data属性，用于选中状态判断
      row.dataset.friendId = c.targetId;
      const displayName = c.remark || c.name;
      
      // 创建群聊模式下，好友变为可选中状态，点击切换选中
      if (isCreatingGroup) {
        // 检查是否已选中
        if (selectedFriendIds.includes(c.targetId)) {
          row.classList.add('selected');
        }
        
        const avatarHtml = c.avatar 
          ? `<img src="${c.avatar}" style="width:44px;height:44px;border-radius:50%;object-fit:cover;position:relative">${c.status === 'online' ? '<span class="av-dot"></span>' : ''}`
          : `<div class="av av-color-${c.color}" style="width:44px;height:44px;font-size:15px;position:relative"><span>${c.initial}</span>${c.status === 'online' ? '<span class="av-dot"></span>' : ''}</div>`;
        
        row.innerHTML = `
          ${avatarHtml}
          <div class="contact-info">
            <div class="contact-name">${displayName}${c.pinned ? ' 📌' : ''}</div>
            <div class="contact-bio">${c.bio}</div>
          </div>
        `;
        row.onclick = () => toggleFriendSelection(c.targetId);
      } else {
        // 正常模式，显示发消息按钮
        const avatarHtml2 = c.avatar 
          ? `<img src="${c.avatar}" style="width:44px;height:44px;border-radius:50%;object-fit:cover;position:relative">${c.status === 'online' ? '<span class="av-dot"></span>' : ''}`
          : `<div class="av av-color-${c.color}" style="width:44px;height:44px;font-size:15px;position:relative"><span>${c.initial}</span>${c.status === 'online' ? '<span class="av-dot"></span>' : ''}</div>`;
        
        row.innerHTML = `
          ${avatarHtml2}
          <div class="contact-info">
            <div class="contact-name">${displayName}${c.pinned ? ' 📌' : ''}</div>
            <div class="contact-bio">${c.bio}</div>
          </div>
          <button class="contact-msg-btn" onclick="event.stopPropagation();switchPanel('chat');openConv('${c.id}')" title="发消息"><i class="ti ti-message-circle"></i></button>
        `;
        row.onclick = () => { activeId = c.id; openContactProfile(); };
      }
      g.appendChild(row);
    });
    body.appendChild(g);
  });
}

/** 过滤通讯录 */
function filterContacts(v) { buildContacts(v) }

/* ============================================
   创建群聊功能
   ============================================ */

/**
 * 进入创建群聊模式
 * 
 * ===========================================
 * 【老师讲解】功能说明
 * ===========================================
 * 点击创建群聊按钮后：
 * 1. 隐藏通讯录头部，显示创建群聊头部
 * 2. 设置创建群聊模式标志为 true
 * 3. 重新渲染通讯录列表（好友变为可选中状态）
 * 4. 清空之前选中的好友列表
 * 
 * ===========================================
 * 【老师讲解】交互设计
 * ===========================================
 * - 通讯录头部隐藏，显示"选择联系人"头部
 * - 显示"已选 X 人"的计数
 * - 创建群聊按钮默认禁用（至少选择1人）
 * - 好友列表中的每个好友都可以点击选中/取消选中
 */
function enterCreateGroupMode() {
  isCreatingGroup = true;
  selectedFriendIds = [];
  
  // 隐藏通讯录头部，显示创建群聊头部
  document.getElementById('contactsHeader').style.display = 'none';
  document.getElementById('createGroupHeader').style.display = 'flex';
  
  // 更新选中计数和按钮状态
  updateSelectedCount();
  
  // 重新渲染通讯录列表（好友变为可选中状态）
  buildContacts(document.getElementById('contactSearchInput').value);
  
  showToast('请选择要添加到群聊的好友');
}

/**
 * 退出创建群聊模式
 * 
 * ===========================================
 * 【老师讲解】功能说明
 * ===========================================
 * 点击返回按钮后：
 * 1. 显示通讯录头部，隐藏创建群聊头部
 * 2. 设置创建群聊模式标志为 false
 * 3. 清空选中的好友列表
 * 4. 重新渲染通讯录列表（恢复正常模式）
 */
/**
 * 退出创建群聊模式
 * 
 * ===========================================
 * 【老师讲解】功能说明
 * ===========================================
 * 点击返回按钮后：
 * 1. 显示通讯录头部，隐藏创建群聊头部
 * 2. 设置创建群聊模式标志为 false
 * 3. 清空选中的好友列表
 * 4. 清空群名称输入框
 * 5. 重新渲染通讯录列表（恢复正常模式）
 */
function exitCreateGroupMode() {
  isCreatingGroup = false;
  selectedFriendIds = [];
  
  // 显示通讯录头部，隐藏创建群聊头部
  document.getElementById('contactsHeader').style.display = 'flex';
  document.getElementById('createGroupHeader').style.display = 'none';
  
  // 清空群名称输入框
  const groupNameInput = document.getElementById('groupNameInput');
  if (groupNameInput) {
    groupNameInput.value = '';
  }
  
  // 重新渲染通讯录列表（恢复正常模式）
  buildContacts(document.getElementById('contactSearchInput').value);
}

/**
 * 切换好友选中状态
 * 
 * ===========================================
 * 【老师讲解】功能说明
 * ===========================================
 * 在创建群聊模式下，点击好友时：
 * 1. 如果已选中，从选中列表中移除
 * 2. 如果未选中，添加到选中列表
 * 3. 更新选中计数和按钮状态
 * 4. 更新好友的选中样式
 * 
 * @param {number} friendId - 好友ID
 */
function toggleFriendSelection(friendId) {
  if (!isCreatingGroup) {
    return;
  }
  
  const index = selectedFriendIds.indexOf(friendId);
  if (index > -1) {
    // 取消选中
    selectedFriendIds.splice(index, 1);
  } else {
    // 添加选中
    selectedFriendIds.push(friendId);
  }
  
  // 更新选中计数和按钮状态
  updateSelectedCount();
  
  // 更新好友的选中样式
  updateFriendSelectionStyle();
}

/**
 * 更新选中计数和按钮状态
 * 
 * ===========================================
 * 【老师讲解】功能说明
 * ===========================================
 * - 更新"已选 X 人"的显示
 * - 至少选择1人时启用创建群聊按钮
 * - 未选择任何人时禁用创建群聊按钮
 */
function updateSelectedCount() {
  const countEl = document.getElementById('selectedCount');
  const confirmBtn = document.getElementById('createGroupConfirmBtn');
  
  if (countEl) {
    countEl.textContent = `已选 ${selectedFriendIds.length} 人`;
  }
  
  if (confirmBtn) {
    confirmBtn.disabled = selectedFriendIds.length === 0;
  }
}

/**
 * 更新好友的选中样式
 * 
 * ===========================================
 * 【老师讲解】功能说明
 * ===========================================
 * 根据选中状态更新好友行的样式：
 * - 选中的好友添加 'selected' 类（背景加深）
 * - 未选中的好友移除 'selected' 类
 */
function updateFriendSelectionStyle() {
  const rows = document.querySelectorAll('.contact-row');
  rows.forEach(row => {
    const friendId = parseInt(row.dataset.friendId);
    if (selectedFriendIds.includes(friendId)) {
      row.classList.add('selected');
    } else {
      row.classList.remove('selected');
    }
  });
}

/**
 * 创建群聊
 * 
 * ===========================================
 * 【老师讲解】功能说明
 * ===========================================
 * 用户选择好友后点击"创建群聊"按钮：
 * 1. 构建群聊名称（使用选中好友的昵称）
 * 2. 发送 POST 请求到 /group/create
 * 3. 请求体包含群聊名称、描述、初始成员列表
 * 4. 创建成功后退出创建群聊模式
 * 5. 显示成功提示
 * 6. 刷新会话列表
 * 
 * ===========================================
 * 【老师讲解】群聊名称规则
 * ===========================================
 * - 选中1人：显示"我和XX"
 * - 选中2-3人：显示"XX、XX和我"或"XX、XX、XX和我"
 * - 选中4人以上：显示"XX、XX等X人"
 */
/**
 * 创建群聊
 * 
 * ===========================================
 * 【老师讲解】功能说明
 * ===========================================
 * 用户选择好友后点击"创建群聊"按钮：
 * 1. 获取用户输入的群名称（如果有）
 * 2. 如果没有输入群名称，自动构建群聊名称
 * 3. 发送 POST 请求到 /group/create
 * 4. 请求体包含群聊名称、描述、初始成员列表
 * 5. 创建成功后退出创建群聊模式
 * 6. 显示成功提示
 * 7. 刷新会话列表
 * 
 * ===========================================
 * 【老师讲解】群聊名称规则
 * ===========================================
 * - 如果用户输入了群名称，使用用户输入的名称
 * - 如果没有输入，自动构建：
 *   - 选中1人：显示"我和XX"
 *   - 选中2-3人：显示"XX、XX和我"或"XX、XX、XX和我"
 *   - 选中4人以上：显示"XX、XX等X人"
 */
async function createGroup() {
  if (selectedFriendIds.length === 0) {
    showToast('请至少选择一个好友');
    return;
  }
  
  const token = sessionStorage.getItem('token');
  if (!token) {
    showToast('未登录，请重新登录');
    window.location.href = '/login.html';
    return;
  }
  
  // 获取用户输入的群名称
  const customGroupName = document.getElementById('groupNameInput')?.value?.trim();
  
  // 如果用户输入了群名称，使用用户输入的名称；否则自动构建
  const groupName = customGroupName || buildGroupName(selectedFriendIds);
  
  try {
    // 发送创建群聊请求
    const response = await fetch('/group/create', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': 'Bearer ' + token
      },
      body: JSON.stringify({
        name: groupName,
        description: '',
        initialMembers: selectedFriendIds
      })
    });
    
    const result = await response.json();
    
    if (result.code === 200) {
      showToast('群聊创建成功');
      
      // 退出创建群聊模式
      exitCreateGroupMode();
      
      // 刷新会话列表
      loadConversationList();
      
      // 刷新好友列表
      loadFriendList();
    } else {
      showToast(result.message || '创建群聊失败');
    }
  } catch (error) {
    console.error('创建群聊失败：', error);
    showToast('网络异常，创建群聊失败');
  }
}

/**
 * 构建群聊名称
 * 
 * ===========================================
 * 【老师讲解】命名规则
 * ===========================================
 * - 选中1人："我和XX"
 * - 选中2人："XX、XX和我"
 * - 选中3人："XX、XX、XX和我"
 * - 选中4人以上："XX、XX等X人"（X为总人数+1，包含自己）
 * 
 * @param {Array} friendIds - 选中的好友ID列表
 * @returns {string} 群聊名称
 */
function buildGroupName(friendIds) {
  // 根据好友ID获取好友信息（使用 FRIENDS 数组，确保只查找好友）
  const selectedFriends = friendIds.map(id => FRIENDS.find(c => c.targetId === id))
                                   .filter(Boolean);
  
  const selectedNames = selectedFriends.map(f => f.remark || f.name);
  
  if (selectedNames.length === 1) {
    // 选中1人："我和XX"
    return `我和${selectedNames[0]}`;
  } else if (selectedNames.length === 2) {
    // 选中2人："XX、XX和我"
    return `${selectedNames[0]}、${selectedNames[1]}和我`;
  } else if (selectedNames.length === 3) {
    // 选中3人："XX、XX、XX和我"
    return `${selectedNames[0]}、${selectedNames[1]}、${selectedNames[2]}和我`;
  } else {
    // 选中4人以上："XX、XX等X人"
    const totalMembers = selectedNames.length + 1; // +1 包含自己
    return `${selectedNames[0]}、${selectedNames[1]}等${totalMembers}人`;
  }
}


/* ============================================
   添加好友
   ============================================ */

/**
 * 渲染推荐好友列表
 */
function renderSuggestList() {
  const el = document.getElementById('suggestList');
  if (!el) return;
  
  const strangers = STRANGER_POOL.filter(p => !p.added && !CONTACTS.find(c => c.echoId === p.echoId));
  
  if (!strangers.length) {
    document.getElementById('suggestSection').style.display = 'none';
    return;
  }
  
  // 模拟共同好友
  const mutuals = [['陈建国', '王思琦'], ['赵宇', '刘悦'], ['林小雨'], ['王思琦', '赵宇'], ['陈建国'], ['刘悦', '林小雨']];
  
  el.innerHTML = strangers.slice(0, 4).map((p, i) => {
    const m = mutuals[i % mutuals.length];
    const mutualText = `${m[0]}${m.length > 1 ? ` 等 ${m.length} 位` : ''}也认识`;
    const isExisting = CONTACTS.find(c => c.echoId === p.echoId);
    const btnHtml = isExisting || p.added
      ? `<button class="add-btn pending" disabled>已添加</button>`
      : `<button class="add-btn" onclick="sendRequest(this, ${p.id})">加好友</button>`;
    
    return `
      <div class="suggest-item">
        <div class="av av-color-${p.color}" style="width:52px;height:52px;font-size:18px">
          <span>${p.initial}</span>
          ${p.status === 'online' ? '<span class="av-dot"></span>' : ''}
        </div>
        <div class="suggest-info">
          <div class="suggest-name">${p.name}</div>
          <div class="suggest-bio">${p.bio}</div>
          <div class="suggest-mutual">${mutualText}</div>
        </div>
        ${btnHtml}
      </div>
    `;
  }).join('');
}

/**
 * 发送好友请求
 * 
 * @param {HTMLElement} btn - 按钮元素
 * @param {number} id - 陌生人ID
 */
function sendRequest(btn, id) {
  const p = STRANGER_POOL.find(x => x.id === id);
  if (!p) return;
  
  setTimeout(() => {
    p.added = true;
    if (btn) {
      btn.textContent = '请求已发送';
      btn.className = 'add-btn pending';
    }
    showToast(`好友请求已发送给 ${p.name}`);
  }, 800);
}


/* ============================================
   面板切换
   ============================================ */

/**
 * 切换主面板
 * 
 * @param {string} panel - 面板名称：'chat', 'contacts', 'addFriend', 'friendRequest'
 */
function switchPanel(panel) {
  document.getElementById('chatView').style.display = 'none';
  document.getElementById('contactsView').style.display = 'none';
  document.getElementById('addFriendView').style.display = 'none';
  document.getElementById('friendRequestView').style.display = 'none';
  
  if (panel === 'chat') {
    document.getElementById('chatView').style.display = 'flex';
  } else if (panel === 'contacts') {
    document.getElementById('contactsView').style.display = 'flex';
    buildContacts();
  } else if (panel === 'addFriend') {
    document.getElementById('addFriendView').style.display = 'flex';
    renderRecentTags();
    setTimeout(() => document.getElementById('addFriendInput').focus(), 50);
  } else if (panel === 'friendRequest') {
    document.getElementById('friendRequestView').style.display = 'flex';
    loadFriendRequests();
  }
}


/* ============================================
   好友申请
   ============================================ */

/**
 * 加载好友申请列表
 * 
 * ============================================
 * 【老师讲解】数据流向
 * ============================================
 * 1. 调用 fetch() 请求后端接口 GET /friend-request/list
 * 2. 请求头携带 Authorization: Bearer <token>
 * 3. 后端返回 Result<List<FriendRequestVO>>
 * 4. 渲染到页面上显示
 */
function loadFriendRequests() {
  const listEl = document.getElementById('friendRequestList');
  listEl.innerHTML = '<div style="text-align:center;padding:40px;color:var(--text-placeholder)">加载中...</div>';
  
  fetch('/friend-request/list', {
    method: 'GET',
    headers: {
      'Authorization': 'Bearer ' + sessionStorage.getItem('token')
    }
  })
  .then(response => response.json())
  .then(data => {
    if (data.code === 200) {
      renderFriendRequests(data.data);
    } else {
      showToast(data.message || '加载失败');
      listEl.innerHTML = '<div style="text-align:center;padding:40px;color:var(--text-placeholder)">加载失败</div>';
    }
  })
  .catch(error => {
    console.error('Error:', error);
    listEl.innerHTML = '<div style="text-align:center;padding:40px;color:var(--text-placeholder)">网络错误</div>';
  });
}

/**
 * 渲染好友申请列表
 * 
 * @param {Array} requests - 好友申请列表数据
 */
function renderFriendRequests(requests) {
  const listEl = document.getElementById('friendRequestList');
  
  if (!requests || requests.length === 0) {
    listEl.innerHTML = '<div style="text-align:center;padding:40px;color:var(--text-placeholder)">暂无好友申请</div>';
    return;
  }
  
  listEl.innerHTML = requests.map(req => {
    const initial = req.senderNickname ? req.senderNickname[0] : '?';
    const time = formatTime(req.createdAt);
    return `
      <div class="friend-request-item">
        <div class="av av-color-0" style="width:52px;height:52px;font-size:18px">
          <span>${initial}</span>
        </div>
        <div class="friend-request-info">
          <div class="friend-request-name">${req.senderNickname || '未知用户'}</div>
          <div class="friend-request-bio">${req.senderBio || ''}</div>
          <div class="friend-request-time">${time}</div>
          ${req.message ? '<div class="friend-request-message">"' + req.message + '"</div>' : ''}
        </div>
        <div class="friend-request-actions">
          <button class="btn-accept" onclick="handleFriendRequest(${req.requestId}, 1)">同意</button>
          <button class="btn-reject" onclick="handleFriendRequest(${req.requestId}, 2)">拒绝</button>
        </div>
      </div>
    `;
  }).join('');
}

/**
 * 处理好友请求（同意/拒绝）
 * 
 * ============================================
 * 【老师讲解】数据流向
 * ============================================
 * 1. 用户点击"同意"或"拒绝"按钮
 * 2. 调用本函数，传入 requestId 和 action（1=同意, 2=拒绝）
 * 3. 根据 action 构建对应的 API 路径：
 *    - 同意：PUT /friend-request/accept/{requestId}
 *    - 拒绝：PUT /friend-request/reject/{requestId}（后续实现）
 * 4. 请求头携带 Authorization: Bearer <token>
 * 5. 后端处理成功后，返回 Result.success()
 * 6. 前端显示提示消息，并重新加载好友申请列表
 * 
 * @param {number} requestId - 请求ID
 * @param {number} action - 操作类型：1=同意, 2=拒绝
 */
function handleFriendRequest(requestId, action) {
  const url = action === 1 
    ? '/friend-request/accept/' + requestId 
    : '/friend-request/reject/' + requestId;
  
  fetch(url, {
    method: 'PUT',
    headers: {
      'Authorization': 'Bearer ' + sessionStorage.getItem('token')
    }
  })
  .then(response => response.json())
  .then(data => {
    if (data.code === 200) {
      showToast(action === 1 ? '已同意好友请求' : '已拒绝好友请求');
      loadFriendRequests();
      
      // 如果是同意好友申请，需要更新好友列表和会话列表
      if (action === 1) {
        loadFriendList();
        loadConversationList();
      }
    } else {
      showToast(data.message || '操作失败');
    }
  })
  .catch(error => {
    console.error('Error:', error);
    showToast('网络错误');
  });
}

/**
 * 格式化时间
 * 
 * @param {string} dateStr - ISO格式时间字符串
 * @returns {string} 格式化后的时间
 */
function formatTime(dateStr) {
  if (!dateStr) return '';
  
  const date = new Date(dateStr);
  const now = new Date();
  const diff = now.getTime() - date.getTime();
  
  const minutes = Math.floor(diff / 60000);
  const hours = Math.floor(diff / 3600000);
  const days = Math.floor(diff / 86400000);
  
  if (minutes < 1) return '刚刚';
  if (minutes < 60) return minutes + '分钟前';
  if (hours < 24) return hours + '小时前';
  if (days < 7) return days + '天前';
  
  return date.getMonth() + 1 + '月' + date.getDate() + '日';
}

/* ============================================
   弹窗管理
   ============================================ */

/**
 * 打开设置弹窗（个人资料）
 * 
 * ===========================================
 * 【老师讲解】为什么需要更新显示内容？
 * ===========================================
 * HTML 中的个人资料默认显示硬编码的值（如"林小夏"），
 * 需要在打开弹窗时使用 myProfile 对象中的真实用户信息更新显示，
 * 这样用户看到的才是自己的注册信息。
 * 
 * ===========================================
 * 【老师讲解】更新哪些内容？
 * ===========================================
 * 1. 头像首字（myProfileInitials）
 * 2. 昵称显示（myNameDisplay, myNameVal）
 * 3. 个人简介（myBioDisplay, myBioVal）
 * 4. 手机号（myPhoneVal）
 * 5. Echo ID
 * 6. 头像图片（如有）
 */
function openSettings() {
  // 更新个人资料显示内容
  const myNameDisplay = document.getElementById('myNameDisplay');
  const myNameVal = document.getElementById('myNameVal');
  const myBioDisplay = document.getElementById('myBioDisplay');
  const myBioVal = document.getElementById('myBioVal');
  const myPhoneVal = document.getElementById('myPhoneVal');
  const myProfileInitials = document.getElementById('myProfileInitials');
  const myProfileImg = document.getElementById('myProfileImg');
  
  if (myNameDisplay) myNameDisplay.textContent = myProfile.name || '未设置昵称';
  if (myNameVal) myNameVal.textContent = myProfile.name || '未设置昵称';
  if (myBioDisplay) myBioDisplay.textContent = myProfile.bio || '暂无简介';
  if (myBioVal) myBioVal.textContent = myProfile.bio || '';
  if (myPhoneVal) myPhoneVal.textContent = myProfile.phone || '未绑定';
  if (myProfileInitials) myProfileInitials.textContent = myProfile.name ? myProfile.name.charAt(0) : '我';
  
  // 更新头像显示
  if (myProfileImg) {
    if (myProfile.avatarSrc) {
      myProfileImg.src = myProfile.avatarSrc;
      myProfileImg.style.display = 'block';
      if (myProfileInitials) myProfileInitials.style.display = 'none';
    } else {
      myProfileImg.style.display = 'none';
      if (myProfileInitials) myProfileInitials.style.display = 'block';
    }
  }
  
  // 更新 Echo ID 显示
  const echoIdElements = document.querySelectorAll('.settings-row-value');
  echoIdElements.forEach(el => {
    if (el.textContent.startsWith('echo_')) {
      el.textContent = myProfile.echoId || '未设置';
    }
  });
  
  // 打开弹窗
  document.getElementById('settingsOverlay').classList.add('open');
}

/** 打开联系人资料（通过ID） */
function openContactProfile2(id) {
  activeId = id;
  openContactProfile();
}

/**
 * 关闭弹窗
 * 
 * @param {string} id - 弹窗overlay的ID
 * @param {Event} e - 点击事件
 */
function closeOverlay(id, e) {
  if (!e || e.target === document.getElementById(id)) {
    document.getElementById(id).classList.remove('open');
  }
}


/* ============================================
   个人头像更新
   ============================================ */

let avatarUploadCount = 0;

/**
 * 更新当前用户的头像
 * 
 * @param {HTMLInputElement} input - 文件输入框
 */
function updateMyAvatar(input) {
  avatarUploadCount++;
  console.log('updateMyAvatar 被调用，次数:', avatarUploadCount);
  
  const file = input.files[0];
  if (!file) return;
  
  const reader = new FileReader();
  reader.onload = e => {
    myProfile.avatarSrc = e.target.result;
    
    const img = document.getElementById('myProfileImg');
    img.src = e.target.result;
    img.style.display = 'block';
    document.getElementById('myProfileInitials').style.display = 'none';
    
    const sImg = document.getElementById('sidebarAvImg');
    sImg.src = e.target.result;
    sImg.style.display = 'block';
    document.getElementById('sidebarInitials').style.display = 'none';
  };
  reader.readAsDataURL(file);
  
  const formData = new FormData();
  formData.delete('file');
  formData.append('file', file);
  
  console.log('上传文件:', file);
  const entries = [];
  for (let [key, value] of formData.entries()) {
    entries.push({key, name: value.name});
  }
  console.log('FormData entries:', JSON.stringify(entries));
  
  const token = sessionStorage.getItem('token');
  if (!token) {
    showToast('请先登录');
    return;
  }
  
  console.log('上传请求 token:', token.substring(0, 20) + '...');
  
  fetch('/user/avatar/upload', {
    method: 'POST',
    headers: {
      'Authorization': 'Bearer ' + token
    },
    body: formData
  })
  .then(response => {
    console.log('上传响应状态:', response.status);
    return response.json();
  })
  .then(res => {
    console.log('上传响应:', res);
    if (res.code === 200) {
      myProfile.avatar = res.data.avatar;
      
      const storedUser = JSON.parse(sessionStorage.getItem('user') || '{}');
      storedUser.avatar = res.data.avatar;
      sessionStorage.setItem('user', JSON.stringify(storedUser));
      
      showToast('头像上传成功');
      
      loadFriendList();
      loadConversationList();
    } else {
      showToast(res.message || '头像上传失败');
    }
  })
  .catch(error => {
    console.error('上传头像异常:', error);
    showToast('头像上传失败');
  });
}


/* ============================================
   编辑弹窗
   ============================================ */

/**
 * 打开编辑弹窗
 * 
 * @param {string} key - 编辑字段的标识
 * @param {string} title - 弹窗标题
 * @param {string} type - 输入类型：'text' 或 'textarea'
 * @param {string} val - 当前值
 */
function openEditSheet(key, title, type, val) {
  currentEditKey = key;
  document.getElementById('editSheetTitle').textContent = title;
  
  const b = document.getElementById('editSheetBody');
  if (type === 'textarea') {
    b.innerHTML = `<div class="edit-field"><label>${title}</label><textarea id="editInput" maxlength="80" placeholder="输入内容…">${val || ''}</textarea></div>`;
  } else {
    b.innerHTML = `<div class="edit-field"><label>${title}</label><input type="text" id="editInput" value="${val || ''}" maxlength="30" placeholder="输入内容…"></div>`;
  }
  
  document.getElementById('editOverlay').classList.add('open');
  setTimeout(() => document.getElementById('editInput')?.focus(), 100);
}

/**
 * 保存编辑内容
 */
function saveEdit() {
  const val = document.getElementById('editInput')?.value?.trim();
  const key = currentEditKey;
  
  if (key === 'myname') {
    if (!val) { showToast('昵称不能为空'); return; }
    myProfile.name = val;
    document.getElementById('myNameDisplay').textContent = val;
    document.getElementById('myNameVal').textContent = val;
    document.getElementById('myProfileInitials').textContent = val[0] || '我';
    document.getElementById('sidebarInitials').textContent = val[0] || '我';
    updateProfileApi({ nickname: val });
  } else if (key === 'mybio') {
    myProfile.bio = val || '';
    document.getElementById('myBioDisplay').textContent = val || '暂无简介';
    document.getElementById('myBioVal').textContent = val || '暂无简介';
    updateProfileApi({ bio: val });
  } else if (key === 'myphone') {
    if (!val) { showToast('手机号不能为空'); return; }
    myProfile.phone = val;
    document.getElementById('myPhoneVal').textContent = val;
    updateProfileApi({ phone: val });
  } else if (key && key.startsWith('remark_')) {
    const parts = key.split('_');
    const cid = parts[1] + '_' + parts[2];
    const c = CONTACTS.find(x => x.id === cid);
    if (c) {
      c.remark = val || '';
      const valEl = document.getElementById(`contactRemarkVal_${cid}`);
      if (valEl) valEl.textContent = val || '未设置备注';
      buildConvList(document.getElementById('searchInput').value);
      if (activeId === cid) {
        document.getElementById('chatHeaderName').textContent = c.remark || c.name;
      }
      
      const token = sessionStorage.getItem('token');
      if (token) {
        let url, body;
        if (c.targetType === 0) {
          url = '/friend/remark';
          body = `friendId=${c.targetId}&remark=${encodeURIComponent(val || '')}`;
        } else {
          url = '/group/remark';
          body = `groupId=${c.targetId}&remark=${encodeURIComponent(val || '')}`;
        }
        fetch(url, {
          method: 'PUT',
          headers: {
            'Authorization': 'Bearer ' + token,
            'Content-Type': 'application/x-www-form-urlencoded'
          },
          body: body
        })
        .then(response => response.json())
        .then(res => {
          if (res.code === 200) {
            showToast('备注名更新成功');
            loadFriendList();
          } else {
            showToast(res.message || '备注名更新失败');
          }
        })
        .catch(error => {
          console.error('更新备注名失败:', error);
          showToast('备注名更新失败');
        });
      }
    }
    return;
  } else if (key && key.startsWith('groupNickname_')) {
    const groupId = parseInt(key.split('_')[1]);
    setGroupNickname(groupId, val);
    closeOverlay('editOverlay');
    return;
  }
  
  closeOverlay('editOverlay');
  showToast('已保存');
}

/**
 * 更新个人资料 API
 */
function updateProfileApi(data) {
  const token = sessionStorage.getItem('token');
  if (!token) return;
  
  fetch('/user/profile', {
    method: 'PUT',
    headers: {
      'Authorization': `Bearer ${token}`,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(data)
  })
  .then(response => response.json())
  .then(res => {
    if (res.code === 200) {
      console.log('个人资料更新成功:', res.data);
    } else {
      console.error('个人资料更新失败:', res.message);
    }
  })
  .catch(error => {
    console.error('更新个人资料异常:', error);
  });
}


/* ============================================
   工具函数
   ============================================ */

/**
 * 输入框内容变化时调用
 */
function onInputChange() {
  const v = document.getElementById('msgInput').value.trim();
  document.getElementById('sendBtn').disabled = !v;
  autoResize(document.getElementById('msgInput'));
}

/**
 * 自动调整输入框高度
 * 
 * @param {HTMLTextAreaElement} el - 输入框元素
 */
function autoResize(el) {
  el.style.height = 'auto';
  el.style.height = Math.min(el.scrollHeight, 100) + 'px';
}

/**
 * 输入框按键事件
 * 
 * @param {KeyboardEvent} e - 键盘事件
 */
function onInputKey(e) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault();
    sendMessage();
  }
}

/**
 * 过滤会话列表
 * 
 * @param {string} v - 搜索关键字
 */
function filterConvs(v) { buildConvList(v) }

/**
 * 设置会话列表标签
 * 
 * @param {HTMLElement} btn - 点击的按钮
 * @param {string} tab - 标签名
 */
function setConvTab(btn, tab) {
  document.querySelectorAll('.tab-pill').forEach(b => b.classList.remove('active'));
  btn.classList.add('active');
  convTab = tab;
  buildConvList(document.getElementById('searchInput').value);
}

/* ============================================
   背景选择器
   ============================================ */

/**
 * 打开背景选择器
 * 
 * @param {string} scope - 范围：'global' 或 'contact'
 * @param {number} contactId - 联系人ID（如果是 perContact 范围）
 */
function openBgPicker(scope, contactId) {
  bgPickerCtx = { scope, contactId: contactId || null };
  
  // 加载当前背景设置
  let cur;
  if (scope === 'contact' && contactId !== null) {
    cur = bgState.perContact[contactId] || { type: 'none', value: '' };
  } else {
    cur = bgState.global;
  }
  bgPickerTemp = { ...cur };

  const title = scope === 'global' ? '聊天背景（全局）' :
    scope === 'contact' ? `${CONTACTS.find(x => x.id === contactId)?.name || ''} 的背景` : '聊天背景';
  document.getElementById('bgSheetTitle').textContent = title;

  const note = scope === 'global'
    ? '此设置作为所有对话的默认背景，可在单个对话中单独覆盖。'
    : '仅对此对话生效，会覆盖全局背景设置。';
  document.getElementById('bgScopeNote').textContent = note;

  renderSwatches();
  applyPreviewBg();
  document.getElementById('bgOverlay').classList.add('open');
}

/**
 * 关闭背景选择器
 * 
 * @param {Event} e - 点击事件
 */
function closeBgPicker(e) {
  if (e && e.target !== document.getElementById('bgOverlay')) return;
  document.getElementById('bgOverlay').classList.remove('open');
}

/**
 * 渲染颜色预设选择块
 */
function renderSwatches() {
  const el = document.getElementById('colorSwatches');
  el.innerHTML = BG_PRESETS.map((p, i) => {
    const isSel = bgPickerTemp.type === p.type && bgPickerTemp.value === p.value;
    const bg = p.type === 'none'
      ? 'background:linear-gradient(135deg,#f2f2f7 50%,#e5e5ea 50%)'
      : `background:${p.value}`;
    return `<div class="color-swatch${isSel ? ' selected' : ''}" style="${bg};border:2px solid var(--border-strong)" 
      title="${p.label}" onclick="selectSwatch(${i})"></div>`;
  }).join('');
}

/**
 * 选择预设颜色
 * 
 * @param {number} i - 预设索引
 */
function selectSwatch(i) {
  const p = BG_PRESETS[i];
  bgPickerTemp = { type: p.type, value: p.value };
  renderSwatches();
  applyPreviewBg();
  
  // 清除上传的图片
  if (p.type !== 'image') document.getElementById('bgImgInput').value = '';
}

/**
 * 预览上传的背景图片
 * 
 * @param {HTMLInputElement} input - 文件输入框
 */
function previewBgImage(input) {
  const file = input.files[0];
  if (!file) return;
  
  if (file.size > 8 * 1024 * 1024) {
    showToast('图片不能超过 8MB');
    return;
  }
  
  const reader = new FileReader();
  reader.onload = e => {
    bgPickerTemp = { type: 'image', value: e.target.result };
    renderSwatches();
    applyPreviewBg();
  };
  reader.readAsDataURL(file);
}

/**
 * 应用预览背景到预览框
 */
function applyPreviewBg() {
  const box = document.getElementById('bgPreviewBox');
  setBgStyle(box, bgPickerTemp);
}

/**
 * 设置元素的背景样式
 * 
 * @param {HTMLElement} el - 目标元素
 * @param {Object} bg - 背景配置 { type: 'none'|'color'|'image', value: string }
 */
function setBgStyle(el, bg) {
  if (!el) return;
  
  if (bg.type === 'none') {
    el.style.background = '';
    el.style.backgroundImage = '';
    el.style.backgroundColor = '';
  } else if (bg.type === 'color') {
    el.style.backgroundImage = '';
    el.style.backgroundColor = bg.value;
  } else if (bg.type === 'image') {
    el.style.backgroundColor = '';
    el.style.backgroundImage = `url('${bg.value}')`;
    el.style.backgroundSize = 'cover';
    el.style.backgroundPosition = 'center';
  }
}

/**
 * 应用背景设置
 */
async function applyBg() {
  const ctx = bgPickerCtx;
  
  if (ctx.scope === 'global') {
    bgState.global = { ...bgPickerTemp };
    const label = bgPickerTemp.type === 'none' ? '默认（无背景）' : bgPickerTemp.type === 'image' ? '自定义图片' : bgPickerTemp.value;
    const el = document.getElementById('myBgVal');
    if (el) el.textContent = label;
    
    // 保存到后端数据库
    try {
      const response = await fetch('/user/background', {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': 'Bearer ' + sessionStorage.getItem('token')
        },
        body: JSON.stringify(bgState.global)
      });
      const result = await response.json();
      if (result.code === 200) {
        // 更新 sessionStorage 中的用户信息
        const storedUser = JSON.parse(sessionStorage.getItem('user') || '{}');
        storedUser.background = JSON.stringify(bgState.global);
        sessionStorage.setItem('user', JSON.stringify(storedUser));
        showToast('全局背景已更新');
      } else {
        console.error('背景图保存失败:', result.message);
        showToast('背景图保存失败');
      }
    } catch (error) {
      console.error('背景图保存失败:', error);
      showToast('背景图保存失败');
    }
  } else {
    bgState.perContact[ctx.contactId] = { ...bgPickerTemp };
    showToast('此对话背景已单独设置');
  }
  
  // 应用到当前聊天
  applyCurrentChatBg();
  document.getElementById('bgOverlay').classList.remove('open');
}

/**
 * 应用当前聊天的背景
 */
function applyCurrentChatBg() {
  const bg = activeId ? (bgState.perContact[activeId] || bgState.global) : bgState.global;
  const wrap = document.getElementById('messagesWrap');
  if (wrap) setBgStyle(wrap, bg);
}


/* ============================================
   群组成员HTML构建
   ============================================ */

/**
 * 构建群组成员列表的HTML
 * 
 * @param {number} groupId - 群组ID
 * @returns {string} HTML字符串
 */
function buildGroupMembersHTML(groupId) {
  const members = GROUP_MEMBERS[groupId];
  if (!members) return '';
  
  return `<div class="group-members-section">
    <div class="group-members-label">群成员 (${members.length})</div>
    <div class="group-members-row">
      ${members.map(m => `
        <div class="group-member-item" onclick="closeOverlay('contactOverlay');activeId='${m.id}_0';openContactProfile()" title="${m.name}">
          <div class="group-member-av av-color-${m.color}" style="position:relative">
            ${m.initial}
            ${m.status === 'online' ? '<span class="av-dot"></span>' : ''}
          </div>
          <div class="group-member-name">${m.name}</div>
        </div>
      `).join('')}
      <div class="group-member-item" onclick="switchPanel('addFriend')">
        <div class="group-member-add"><i class="ti ti-plus" style="font-size:18px"></i></div>
        <div class="group-member-name" style="color:var(--text-placeholder)">添加</div>
      </div>
    </div>
  </div>`;
}

/**
 * 关闭联系人弹窗并打开背景选择器
 * 
 * @param {number} contactId - 联系人ID
 */
function closeBgOverlayAndOpenBg(contactId) {
  closeOverlay('contactOverlay');
  setTimeout(() => openBgPicker('contact', contactId), 180);
}


/* ============================================
   渲染最近使用的标签（添加好友页）
   ============================================ */

/**
 * 渲染最近使用过的标签
 */
function renderRecentTags() {
  // 实际项目中，这里应该从 sessionStorage 或后端获取最近使用的标签
  // 目前只是演示功能
}

/**
 * 添加好友页面的搜索功能
 */
function doAddSearch() {
  const input = document.getElementById('addFriendInput');
  const q = input.value.trim().toLowerCase();
  
  if (!q) {
    showToast('请输入搜索内容');
    return;
  }
  
  const results = STRANGER_POOL.filter(s => 
    s.name.toLowerCase().includes(q) || 
    s.echoId.toLowerCase().includes(q) || 
    s.phone.includes(q)
  );
  
  const container = document.getElementById('addResults');
  container.innerHTML = `
    <div class="recent-section">
      <div class="recent-label">搜索结果</div>
      <div id="searchResultsList"></div>
    </div>
  `;
  
  const list = document.getElementById('searchResultsList');
  
  if (results.length === 0) {
    list.innerHTML = '<div style="padding:20px;text-align:center;color:var(--text-placeholder)">未找到匹配的用户</div>';
  } else {
    list.innerHTML = results.map(s => `
      <div class="suggest-item">
        <div class="av av-color-${s.color}">${s.initial}</div>
        <div class="suggest-info">
          <div class="suggest-name">${s.name}</div>
          <div class="suggest-bio">${s.bio}</div>
          <div class="suggest-mutual">Echo ID: ${s.echoId}</div>
        </div>
        <button class="add-btn ${s.added ? 'pending' : ''}" onclick="${s.added ? 'showToast(\'已添加\')' : 'showToast(\'添加请求已发送\')'}">
          ${s.added ? '已添加' : '添加'}
        </button>
      </div>
    `).join('');
  }
  
  if (!recentSearches.includes(q)) {
    recentSearches.unshift(q);
    if (recentSearches.length > 5) recentSearches.pop();
  }
}


/* ============================================
   初始化
   ============================================ */

// 页面加载完成后初始化会话列表
// 注意：buildConvList() 已经在 loadFriendList() 中调用，这里不需要重复调用
// loadFriendList() 在第一个 DOMContentLoaded 事件中被触发

/**
 * 添加好友页面的真实搜索功能。
 *
 * 说明：
 * 1. 旧版本只搜索前端写死的 STRANGER_POOL 模拟数据，所以数据库里的用户搜不到。
 * 2. 这里改为请求后端 /friend/search 接口，由后端 Service 查询 user 表。
 * 3. 支持搜索昵称、账号、Echo ID、手机号。
 * 4. 这个函数放在文件末尾，会覆盖前面同名的模拟搜索函数。
 */
async function doAddSearch() {
  const input = document.getElementById('addFriendInput');
  const keyword = input.value.trim();

  if (!keyword) {
    showToast('请输入搜索内容');
    return;
  }

  const container = document.getElementById('addResults');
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
        'Authorization': 'Bearer ' + sessionStorage.getItem('token')
      }
    });
    const result = await response.json();

    if (result.code !== 200) {
      list.innerHTML = `<div style="padding:20px;text-align:center;color:var(--text-placeholder)">${result.message || '搜索失败'}</div>`;
      return;
    }

    const users = result.data || [];
    if (users.length === 0) {
      list.innerHTML = '<div style="padding:20px;text-align:center;color:var(--text-placeholder)">未找到匹配的用户</div>';
      return;
    }

    list.innerHTML = users.map(user => {
      const name = user.nickname || '未设置昵称';
      const initial = name.charAt(0);
      const color = Math.abs(user.id || 0) % 6;
      const echoId = user.echoId || '';
      const bio = user.bio || '这个人还没有填写签名';
      const existing = CONTACTS.find(c => c.targetId === user.id || (echoId && c.echoId === echoId));
      const buttonHtml = existing
        ? '<button class="add-btn pending" disabled>已是好友</button>'
        : `<button class="add-btn" onclick="showToast('好友申请发送功能下一模块接入')">加好友</button>`;

      return `
        <div class="suggest-item">
          <div class="av av-color-${color}">${initial}</div>
          <div class="suggest-info">
            <div class="suggest-name">${name}</div>
            <div class="suggest-bio">${bio}</div>
            <div class="suggest-mutual">Echo ID: ${echoId || '未设置'}</div>
          </div>
          ${buttonHtml}
        </div>
      `;
    }).join('');

    if (!recentSearches.includes(keyword)) {
      recentSearches.unshift(keyword);
      if (recentSearches.length > 5) recentSearches.pop();
    }
  } catch (error) {
    console.error('搜索好友失败：', error);
    list.innerHTML = '<div style="padding:20px;text-align:center;color:var(--text-placeholder)">网络异常，搜索失败</div>';
  }
}
