/**
 * common.js - Echo Chat 公共JavaScript函数文件
 * 
 * 为什么存在？
 * 1. 多个页面都需要使用相同的功能，避免代码重复
 * 2. 统一管理全局工具函数
 * 
 * 属于哪一层？
 * - 表现层（View层）的公共脚本
 * 
 * 什么时候用？
 * - 所有HTML页面都会引用这个文件
 * 
 * 以后负责什么？
 * - Toast提示功能（公共）
 * - 其他可复用的工具函数
 */

/* ============================================
   Toast 提示功能
   作用：显示临时性操作反馈信息
   使用场景：操作成功、失败、警告等提示
   ============================================ */

/**
 * 显示Toast提示信息
 * 
 * 为什么这个函数要放在common.js中？
 * - login.html和index.html都需要使用Toast功能
 * - 将公共逻辑抽取出来，避免代码重复
 * - 方便以后统一修改和维护
 * 
 * @param {string} msg - 要显示的消息文本
 * @param {boolean} showIcon - 是否显示图标（默认false）
 */
function showToast(msg, showIcon = false) {
  const toast = document.getElementById('toast');
  const toastMsg = document.getElementById('toastMsg');
  
  if (!toast || !toastMsg) {
    console.warn('Toast元素未找到');
    return;
  }
  
  toastMsg.textContent = msg;
  toast.classList.add('show');
  
  // 清除之前的定时器，避免动画混乱
  if (window.toastTimer) {
    clearTimeout(window.toastTimer);
  }
  
  // 2.4秒后自动隐藏
  window.toastTimer = setTimeout(() => {
    toast.classList.remove('show');
  }, 2400);
}
