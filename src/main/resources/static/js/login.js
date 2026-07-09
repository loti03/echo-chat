/**
 * login.js - Echo Chat 登录页JavaScript逻辑文件
 * 
 * 为什么存在？
 * 1. 登录/注册页面特有的JavaScript逻辑
 * 2. 包含表单验证、Tab切换、密码强度检测等功能
 * 
 * 属于哪一层？
 * - 表现层（View层）的页面脚本
 * 
 * 什么时候用？
 * - login.html 页面加载时引用
 * 
 * 以后负责什么？
 * - Tab切换动画
 * - 表单验证逻辑
 * - 密码强度检测
 * - 登录/注册请求处理
 * - 头像上传预览
 */

/* ============================================
   全局变量
   ============================================ */

// 当前激活的Tab：'login' 或 'register'
let currentTab = 'login';


/* ============================================
   Tab切换功能
   作用：在登录和注册两个面板之间切换
   ============================================ */

/**
 * 切换登录/注册Tab
 * 
 * 为什么这个函数要放在这里？
 * - Tab切换是登录页面特有的功能
 * - 每个页面的Tab切换逻辑可能不同
 * - 保持页面逻辑的内聚性
 * 
 * @param {string} tab - 要切换到的目标Tab：'login' 或 'register'
 */
function switchTab(tab) {
  // 如果点击的是当前Tab，不做任何操作
  if (tab === currentTab) return;
  
  // 判断是向右切换（登录→注册）还是向左切换（注册→登录）
  const goingRight = tab === 'register';
  
  // 获取当前面板和目标面板的DOM元素
  const leaving = document.getElementById(currentTab === 'login' ? 'panelLogin' : 'panelReg');
  const arriving = document.getElementById(tab === 'login' ? 'panelLogin' : 'panelReg');
  
  // 获取Tab指示器（底部滑块）
  const indicator = document.getElementById('tabIndicator');

  // 添加隐藏动画类
  leaving.classList.add('hidden');
  // 根据方向设置隐藏动画方向
  leaving.classList.toggle('left', !goingRight);
  
  // 移除目标面板的隐藏状态
  arriving.classList.remove('hidden');

  // 根据切换方向更新UI
  if (goingRight) {
    // 切换到注册：指示器向右滑动
    indicator.classList.add('right');
    document.getElementById('tabLogin').classList.remove('active');
    document.getElementById('tabReg').classList.add('active');
    // 更新底部链接
    document.getElementById('footSwitch').innerHTML = '已有账号？<a href="#" onclick="switchTab(\'login\');return false;">立即登录</a>';
  } else {
    // 切换到登录：指示器向左滑动
    indicator.classList.remove('right');
    document.getElementById('tabReg').classList.remove('active');
    document.getElementById('tabLogin').classList.add('active');
    // 更新底部链接
    document.getElementById('footSwitch').innerHTML = '还没有账号？<a href="#" onclick="switchTab(\'register\');return false;">立即注册</a>';
  }

  // 更新当前Tab状态
  currentTab = tab;
  
  // 清除错误提示
  document.getElementById('loginError').classList.remove('show');
  document.getElementById('regError').classList.remove('show');
}


/* ============================================
   密码显示/隐藏切换功能
   ============================================ */

/**
 * 切换密码输入框的显示/隐藏状态
 * 
 * 为什么这个函数要放在这里？
 * - 密码切换是登录/注册页面共用的功能
 * - 需要操作DOM来改变input类型和图标
 * 
 * @param {string} inputId - 密码输入框的ID
 * @param {HTMLElement} btn - 点击的切换按钮元素
 */
function togglePwd(inputId, btn) {
  const input = document.getElementById(inputId);
  const isText = input.type === 'text';
  
  // 切换密码可见性
  input.type = isText ? 'password' : 'text';
  
  // 更新图标（眼睛的SVG）
  const svg = btn.querySelector('svg');
  if (isText) {
    // 显示密码时：显示眼睛图标（睁开）
    svg.innerHTML = '<path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>';
  } else {
    // 隐藏密码时：显示眼睛图标（闭合）
    svg.innerHTML = '<path d="M17.94 17.94A10.07 10.07 0 0112 20c-7 0-11-8-11-8a18.45 18.45 0 015.06-5.94M9.9 4.24A9.12 9.12 0 0112 4c7 0 11 8 11 8a18.5 18.5 0 01-2.16 3.19m-6.72-1.07A3 3 0 019.88 9.88M3 3l18 18"/>';
  }
}


/* ============================================
   头像上传预览功能
   ============================================ */

/**
 * 加载并预览用户选择的头像图片
 * 
 * 为什么这个函数要放在这里？
 * - 头像上传是注册页面特有的功能
 * - 需要FileReader API来读取图片
 * 
 * @param {HTMLInputElement} input - 文件输入框元素
 */
function loadAvatar(input) {
  const file = input.files[0];
  
  // 如果没有选择文件，直接返回
  if (!file) return;
  
  // 检查文件大小（限制5MB）
  if (file.size > 5 * 1024 * 1024) {
    showToast('图片大小不能超过 5MB', false);
    return;
  }
  
  // 使用FileReader读取图片文件
  const reader = new FileReader();
  reader.onload = e => {
    const img = document.getElementById('avatarImg');
    const placeholder = document.querySelector('.avatar-placeholder');
    
    // 显示图片，隐藏占位符
    img.src = e.target.result;
    img.style.display = 'block';
    placeholder.style.display = 'none';
  };
  
  // 读取为DataURL（base64编码）
  reader.readAsDataURL(file);
}


/* ============================================
   密码强度检测功能
   ============================================ */

/**
 * 检测密码强度并更新UI显示
 * 
 * 为什么这个函数要放在这里？
 * - 密码强度检测是注册页面特有的功能
 * - 根据密码复杂度显示不同的颜色和提示
 * 
 * @param {HTMLInputElement} input - 密码输入框元素
 */
function checkStrength(input) {
  const val = input.value;
  const bar = document.getElementById('strengthBar');
  const fill = document.getElementById('strengthFill');
  const label = document.getElementById('strengthLabel');

  // 如果输入为空，隐藏强度条
  if (!val) {
    bar.classList.remove('show');
    label.classList.remove('show');
    return;
  }

  // 显示强度条
  bar.classList.add('show');
  label.classList.add('show');

  // 计算密码强度得分
  let score = 0;
  if (val.length >= 8) score++;           // 长度至少8位
  if (/[A-Z]/.test(val)) score++;         // 包含大写字母
  if (/[0-9]/.test(val)) score++;         // 包含数字
  if (/[^A-Za-z0-9]/.test(val)) score++;  // 包含特殊字符

  // 根据得分更新UI
  const pcts = ['20%', '45%', '72%', '100%'];
  const colors = ['#FF3B30', '#FF9500', '#34C759', '#007AFF'];
  const labels = ['太弱，容易被猜到', '一般，建议加强', '不错，较为安全', '强，非常安全'];

  fill.style.width = pcts[score - 1] || '10%';
  fill.style.background = colors[score - 1] || '#FF3B30';
  label.textContent = labels[score - 1] || '密码太短';
  label.style.color = colors[score - 1] || '#FF3B30';
}


/* ============================================
   简介字符计数功能
   ============================================ */

/**
 * 更新个人简介的字符计数显示
 * 
 * @param {HTMLTextAreaElement} el - 简介文本域元素
 */
function updateCharCount(el) {
  const counter = document.getElementById('bioCount');
  counter.textContent = el.value.length + ' / 80';
}


/* ============================================
   登录功能
   ============================================ */

/**
 * 执行登录操作
 * 
 * ===========================================
 * 【老师讲解】完整的前端登录流程
 * ===========================================
 * 
 * HTML → JavaScript → fetch() → HTTP → Controller → Service → Mapper → MySQL
 *                                                              ↓
 * HTML ← JavaScript ← JSON ← Result<UserVO> ← Controller ← Service ← UserVO
 * 
 * ===========================================
 * 【老师讲解】为什么使用 fetch()？
 * ===========================================
 * fetch() 是现代浏览器提供的 HTTP 请求 API：
 * 1. Promise-based：支持异步操作，代码更清晰
 * 2. 原生支持：不需要引入 jQuery 等第三方库
 * 3. 功能强大：支持 POST、GET、PUT、DELETE 等方法
 * 4. 自动处理 JSON：可以使用 .json() 方法解析响应
 * 
 * ===========================================
 * 【老师讲解】请求参数说明
 * ===========================================
 * 1. method: 'POST' — 使用 POST 方法提交数据
 * 2. headers: { 'Content-Type': 'application/json' } — 告诉后端发送的是 JSON 格式
 * 3. body: JSON.stringify({ accountId, password }) — 将 JavaScript 对象转换为 JSON 字符串
 * 
 * ===========================================
 * 【老师讲解】响应处理流程
 * ===========================================
 * 1. response.json() — 将响应体解析为 JavaScript 对象
 * 2. 判断 result.code：
 *    - code === 200：登录成功，跳转到聊天页面
 *    - code !== 200：登录失败，显示错误信息
 * 3. result.data：包含用户信息（UserVO）
 * 4. result.message：包含提示信息
 * 
 * ===========================================
 * 【老师讲解】为什么要设置 Content-Type？
 * ===========================================
 * 如果不设置 Content-Type: application/json：
 * - 后端无法正确解析请求体
 * - @RequestBody 注解无法将 JSON 转换为 LoginDTO
 * - 报错：HttpMessageNotReadableException
 * 
 * ===========================================
 * 【老师讲解】错误处理
 * ===========================================
 * 1. 网络错误：catch 块捕获，显示"网络异常"
 * 2. 请求成功但业务失败：code !== 200，显示 result.message
 * 3. 请求成功且业务成功：code === 200，跳转到聊天页面
 * 
 * @returns {Promise<void>}
 */
async function doLogin() {
  // 获取表单数据
  const accountId = document.getElementById('loginId').value.trim();
  const password = document.getElementById('loginPwd').value;
  const errEl = document.getElementById('loginError');
  const btn = document.getElementById('btnLogin');

  // 清除之前的错误提示
  errEl.classList.remove('show');

  // 表单验证（前端验证，后端也会验证）
  if (!accountId) {
    errEl.textContent = '请填写账号';
    errEl.classList.add('show');
    return;
  }
  if (!password) {
    errEl.textContent = '请填写密码';
    errEl.classList.add('show');
    return;
  }
  if (accountId.length < 6) {
    errEl.textContent = '账号长度不能少于6位';
    errEl.classList.add('show');
    return;
  }
  if (password.length < 6) {
    errEl.textContent = '密码长度不能少于6位';
    errEl.classList.add('show');
    return;
  }

  // 显示加载状态
  btn.disabled = true;
  btn.classList.add('loading');
  btn.textContent = '';

  try {
    // 发送登录请求
    // fetch() 返回 Promise，await 等待请求完成
    const response = await fetch('/user/login', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({ accountId, password })
    });

    // 将响应体解析为 JavaScript 对象
    // response.json() 返回 Promise，await 等待解析完成
    const result = await response.json();

    // 判断登录是否成功
    if (result.code === 200) {
      // 登录成功
      // result.data 包含 LoginResultVO，结构为 { user: {...}, token: "xxx" }
      console.log('登录成功，用户信息：', result.data);
      
      // 显示成功提示
      showToast('登录成功，欢迎回来 👋');
      
      // ===========================================
      // 【老师讲解】为什么使用 sessionStorage？
      // ===========================================
      // localStorage：同源共享，多个浏览器窗口共享同一个存储
      // sessionStorage：每个浏览器窗口（标签页）独立存储
      // 
      // 使用 sessionStorage 的好处：
      // 1. 每个窗口可以登录不同账号
      // 2. 窗口关闭后数据自动清除（安全）
      // 3. 刷新页面数据仍然保留（方便用户体验）
      // 
      // 使用 localStorage 的问题：
      // 1. 多个窗口共享数据，登录第二个账号会覆盖第一个
      // 2. 用户关闭浏览器后数据仍然存在（不安全）
      // 
      // 保存 Token 到 sessionStorage（标签页隔离，刷新页面后仍然存在）
      // Token 格式：Bearer xxx
      sessionStorage.setItem('token', result.data.token);
      
      // 保存用户信息到 sessionStorage（标签页隔离）
      sessionStorage.setItem('user', JSON.stringify(result.data.user));
      
      // 跳转到聊天页面
      setTimeout(() => {
        window.location.href = '/index.html';
      }, 1000);
    } else {
      // 登录失败
      // result.message 包含错误信息（如"账号不存在"、"密码错误"）
      errEl.textContent = result.message || '登录失败，请重试';
      errEl.classList.add('show');
      
      // 添加错误动画效果
      document.getElementById('loginPwd').classList.add('error');
      setTimeout(() => {
        document.getElementById('loginPwd').classList.remove('error');
      }, 1500);
    }
  } catch (error) {
    // 网络错误或其他异常
    console.error('登录请求失败：', error);
    errEl.textContent = '网络异常，请稍后重试';
    errEl.classList.add('show');
  } finally {
    // 恢复按钮状态（无论成功还是失败都会执行）
    btn.disabled = false;
    btn.classList.remove('loading');
    btn.textContent = '登录';
  }
}


/* ============================================
   注册功能
   ============================================ */

/**
 * 执行注册操作
 * 
 * ===========================================
 * 【老师讲解】完整的前端注册流程
 * ===========================================
 * 
 * HTML → JavaScript → fetch() → HTTP → Controller → Service → Mapper → MySQL
 *                                                              ↓
 * HTML ← JavaScript ← JSON ← Result<UserVO> ← Controller ← Service ← UserVO
 * 
 * ===========================================
 * 【老师讲解】为什么使用 fetch()？
 * ===========================================
 * fetch() 是现代浏览器提供的 HTTP 请求 API：
 * 1. Promise-based：支持异步操作，代码更清晰
 * 2. 原生支持：不需要引入 jQuery 等第三方库
 * 3. 功能强大：支持 POST、GET、PUT、DELETE 等方法
 * 4. 自动处理 JSON：可以使用 .json() 方法解析响应
 * 
 * ===========================================
 * 【老师讲解】请求参数说明
 * ===========================================
 * 1. method: 'POST' — 使用 POST 方法提交数据
 * 2. headers: { 'Content-Type': 'application/json' } — 告诉后端发送的是 JSON 格式
 * 3. body: JSON.stringify({ accountId, password, confirmPassword, nickname, email, phone })
 *    — 将 JavaScript 对象转换为 JSON 字符串
 * 
 * ===========================================
 * 【老师讲解】响应处理流程
 * ===========================================
 * 1. response.json() — 将响应体解析为 JavaScript 对象
 * 2. 判断 result.code：
 *    - code === 200：注册成功，跳转到登录页面
 *    - code !== 200：注册失败，显示错误信息
 * 3. result.data：包含用户信息（UserVO）
 * 4. result.message：包含提示信息
 * 
 * ===========================================
 * 【老师讲解】为什么要设置 Content-Type？
 * ===========================================
 * 如果不设置 Content-Type: application/json：
 * - 后端无法正确解析请求体
 * - @RequestBody 注解无法将 JSON 转换为 RegisterDTO
 * - 报错：HttpMessageNotReadableException
 * 
 * ===========================================
 * 【老师讲解】错误处理
 * ===========================================
 * 1. 网络错误：catch 块捕获，显示"网络异常"
 * 2. 请求成功但业务失败：code !== 200，显示 result.message
 * 3. 请求成功且业务成功：code === 200，跳转到登录页面
 * 
 * @returns {Promise<void>}
 */
async function doRegister() {
  // 获取表单数据
  const nick = document.getElementById('regNick').value.trim();
  const accountId = document.getElementById('regId').value.trim();
  const password = document.getElementById('regPwd').value;
  const confirmPassword = document.getElementById('regPwdConfirm').value;
  const bio = document.getElementById('regBio').value.trim();
  const agree = document.getElementById('agreeCheck').checked;
  const errEl = document.getElementById('regError');
  const btn = document.getElementById('btnReg');

  // 清除之前的错误提示
  errEl.classList.remove('show');

  // 显示错误的辅助函数
  function showErr(msg) {
    errEl.textContent = msg;
    errEl.classList.add('show');
  }

  // 表单验证（前端验证，后端也会验证）
  if (!nick) { showErr('请输入昵称'); return; }
  if (!accountId) { showErr('请填写手机号或邮箱'); return; }
  if (password.length < 8) { showErr('密码至少需要 8 位'); return; }
  if (password !== confirmPassword) { showErr('两次输入的密码不一致'); return; }
  if (!agree) { showErr('请先同意用户协议与隐私政策'); return; }

  // 显示加载状态
  btn.disabled = true;
  btn.classList.add('loading');
  btn.textContent = '';

  try {
    // ===========================================
    // 【步骤1】如果用户选择了头像，先上传头像
    // ===========================================
    let avatarUrl = null;
    const avatarInput = document.getElementById('avatarInput');
    if (avatarInput && avatarInput.files && avatarInput.files[0]) {
      const file = avatarInput.files[0];
      
      // 创建 FormData 对象用于上传文件
      const formData = new FormData();
      formData.append('file', file);
      
      // 调用注册头像上传接口（不需要登录）
      const uploadResponse = await fetch('/user/avatar/upload/register', {
        method: 'POST',
        body: formData
      });
      
      const uploadResult = await uploadResponse.json();
      if (uploadResult.code === 200) {
        avatarUrl = uploadResult.data;
        console.log('头像上传成功，URL:', avatarUrl);
      } else {
        showErr('头像上传失败：' + (uploadResult.message || '未知错误'));
        btn.disabled = false;
        btn.classList.remove('loading');
        btn.textContent = '创建账号';
        return;
      }
    }

    // ===========================================
    // 【步骤2】发送注册请求（包含头像URL）
    // ===========================================
    const response = await fetch('/user/register', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({ 
        accountId, 
        password, 
        confirmPassword, 
        nickname: nick,
        bio: bio || undefined,
        avatar: avatarUrl || undefined
      })
    });

    // 将响应体解析为 JavaScript 对象
    const result = await response.json();

    // 判断注册是否成功
    if (result.code === 200) {
      // 注册成功
      console.log('注册成功，用户信息：', result.data);
      
      // 显示成功提示
      showToast('账号创建成功，欢迎加入 Echo！');
      
      // 1.5秒后跳转到登录页面让用户登录
      setTimeout(() => {
        switchTab('login');
      }, 1500);
    } else {
      // 注册失败
      showErr(result.message || '注册失败，请重试');
    }
  } catch (error) {
    // 网络错误或其他异常
    console.error('注册请求失败：', error);
    showErr('网络异常，请稍后重试');
  } finally {
    // 恢复按钮状态（无论成功还是失败都会执行）
    btn.disabled = false;
    btn.classList.remove('loading');
    btn.textContent = '创建账号';
  }
}


/* ============================================
   Toast 提示功能（覆盖common.js中的版本）
   作用：显示临时性操作反馈信息
   ============================================ */

/**
 * 显示Toast提示信息
 * 
 * 为什么这个函数要覆盖common.js中的版本？
 * - login.html的Toast样式与其他页面不同
 * - 需要支持带图标和不带图标两种模式
 * 
 * @param {string} msg - 要显示的消息文本
 * @param {boolean} isInfo - 是否显示成功图标（false显示信息图标）
 */
let toastTimer;
function showToast(msg, isInfo = true) {
  const toast = document.getElementById('toast');
  const msgEl = document.getElementById('toastMsg');
  const svg = toast.querySelector('svg');

  msgEl.textContent = msg;

  // 根据类型显示不同的图标
  if (isInfo) {
    // 成功图标（勾选）
    svg.innerHTML = '<polyline points="20 6 9 17 4 12"/>';
  } else {
    // 信息图标（感叹号）
    svg.innerHTML = '<circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/>';
  }

  // 显示Toast
  toast.classList.add('show');
  
  // 清除之前的定时器
  clearTimeout(toastTimer);
  
  // 2.6秒后自动隐藏
  toastTimer = setTimeout(() => toast.classList.remove('show'), 2600);
}


/* ============================================
   事件监听器
   ============================================ */

// 回车键登录功能
document.getElementById('loginPwd').addEventListener('keydown', e => {
  if (e.key === 'Enter') doLogin();
});
