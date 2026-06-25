/**
 * 教学资源平台 - 认证工具库
 * 登录/注册/密码找回
 */

// ===== 检查登录状态并更新 UI =====
function initAuth() {
  const user = Api.getUser();
  const loginBtns = document.querySelector('#loginBtns');
  const userDropdown = document.querySelector('#userDropdown');
  const userName = document.querySelector('#userName');

  if (user && loginBtns && userDropdown) {
    loginBtns.style.display = 'none';
    userDropdown.style.display = 'block';
    if (userName) userName.textContent = user.nickname || user.username;
  } else if (!user && loginBtns && userDropdown) {
    loginBtns.style.display = 'flex';
    userDropdown.style.display = 'none';
  }

  // 更新顶部信息栏
  const topUserInfo = document.querySelector('#topUserInfo');
  if (topUserInfo) {
    if (user) {
      topUserInfo.innerHTML = `<span>👤 ${user.nickname || user.username} (${user.role === 'ADMIN' ? '管理员' : user.role === 'TEACHER' ? '教师' : '学生'})</span><button class="logout-btn" onclick="doLogout()">退出登录</button>`;
    }
  }
}

// ===== 登录 =====
async function doLogin(e) {
  e.preventDefault();
  const form = e.target;
  const btn = form.querySelector('button[type="submit"]');
  const username = form.querySelector('[name="username"]') || form.querySelector('#loginUsername');
  const password = form.querySelector('[name="password"]') || form.querySelector('#loginPassword');

  btn.textContent = '登录中...';
  btn.disabled = true;

  try {
    const res = await Api.post('/auth/login', {
      username: username.value.trim(),
      password: password.value
    });

    if (res.code === 200 && res.data) {
      Api.setToken(res.data.token);
      Api.setUser(res.data);
      closeMod('loginMod');
      toast('ok', '登录成功，欢迎回来！');
      setTimeout(() => { initAuth(); location.reload(); }, 300);
    }
  } catch (err) {
    toast('err', err.message || '登录失败');
  } finally {
    btn.textContent = '登 录';
    btn.disabled = false;
  }
}

// ===== 注册 =====
async function doReg(e) {
  e.preventDefault();
  const form = e.target;
  const btn = form.querySelector('button[type="submit"]');
  const username = form.querySelector('#regUsername');
  const password = form.querySelector('#regPassword');
  const nickname = form.querySelector('#regNickname');
  const email = form.querySelector('#regEmail');
  const confirmPw = form.querySelector('#regConfirmPw');

  if (password.value !== confirmPw.value) {
    toast('err', '两次密码不一致');
    return;
  }

  const role = form.querySelector('[name="role"]');
  const roleVal = role ? role.value : 'STUDENT';

  btn.textContent = '注册中...';
  btn.disabled = true;

  try {
    const res = await Api.post('/auth/register', {
      username: username.value.trim(),
      password: password.value,
      nickname: nickname.value.trim(),
      email: email.value.trim(),
      role: roleVal
    });

    if (res.code === 200 && res.data) {
      Api.setToken(res.data.token);
      Api.setUser(res.data);
      closeMod('regMod');
      toast('ok', '注册成功！欢迎加入！');
      setTimeout(() => { initAuth(); location.reload(); }, 300);
    }
  } catch (err) {
    toast('err', err.message || '注册失败');
  } finally {
    btn.textContent = '注 册';
    btn.disabled = false;
  }
}

// ===== 忘记密码 =====
async function doForgotPw(e) {
  e.preventDefault();
  const form = e.target;
  const btn = form.querySelector('button[type="submit"]');
  const email = form.querySelector('#forgotEmail');

  btn.textContent = '发送中...';
  btn.disabled = true;

  try {
    const res = await Api.post('/auth/forgot-password', { email: email.value.trim() });
    if (res.code === 200) {
      toast('ok', res.message || '重置邮件已发送，请查收');
      closeMod('forgotMod');
    }
  } catch (err) {
    toast('err', err.message || '发送失败');
  } finally {
    btn.textContent = '发送重置邮件';
    btn.disabled = false;
  }
}

// ===== 退出登录 =====
function doLogout() {
  Api.logout();
  toast('ok', '已退出登录');
  setTimeout(() => location.reload(), 300);
}

// ===== 密码强度检查 =====
function checkPwStrength(inputId) {
  const pw = document.getElementById(inputId).value;
  const sg = document.querySelectorAll('#pwStrength div');
  let s = 0;
  if (pw.length >= 6) s++;
  if (pw.length >= 8) s++;
  if (/[A-Z]/.test(pw) && /[a-z]/.test(pw)) s++;
  if (/\d/.test(pw)) s++;
  const cs = ['#C41230', '#E6781B', '#D4A017', '#3C9D4E'];
  sg.forEach((g, i) => g.style.background = i < s ? cs[s-1] : 'var(--border)');
}

// ===== 密码显隐切换 =====
function togglePw(inputId, btn) {
  const el = document.getElementById(inputId);
  el.type = el.type === 'password' ? 'text' : 'password';
  btn.textContent = el.type === 'password' ? '👁' : '🙈';
}

// ===== 页面加载时初始化认证状态 =====
document.addEventListener('DOMContentLoaded', initAuth);
