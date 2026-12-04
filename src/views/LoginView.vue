<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { authApi } from '@/api'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const mode = ref<'login' | 'register'>('login')
const submitting = ref(false)

const form = reactive({
  username: 'admin',
  password: '123456',
  realName: '',
  phone: '',
  email: '',
  dept: ''
})

const demoAccounts = [
  { username: 'admin', password: '123456', label: '管理员', desc: '全部管理权限' },
  { username: 'user', password: '123456', label: '普通用户', desc: '下单 / 追踪 / 选车' },
  { username: 'courier01', password: '123456', label: '快递员', desc: '配送任务处理' }
]

function fill(account: { username: string; password: string }) {
  mode.value = 'login'
  form.username = account.username
  form.password = account.password
}

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  submitting.value = true
  try {
    if (mode.value === 'register') {
      if (!form.realName) {
        ElMessage.warning('请输入姓名')
        submitting.value = false
        return
      }
      await authApi.register({
        username: form.username,
        password: form.password,
        realName: form.realName,
        phone: form.phone,
        email: form.email,
        dept: form.dept
      })
      ElMessage.success('注册成功，请登录')
      mode.value = 'login'
      submitting.value = false
      return
    }

    const user = await auth.login(form.username, form.password)
    ElMessage.success(`欢迎回来，${user.realName || user.username}`)
    const redirect = (route.query.redirect as string) || '/dashboard'
    router.replace(redirect)
  } catch (e) {
    const msg = e instanceof Error ? e.message : '登录失败'
    ElMessage.error(msg)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-bg">
      <span class="orb orb-1" />
      <span class="orb orb-2" />
      <span class="orb orb-3" />
    </div>

    <section class="brand">
      <div class="brand-logo">银犁冷链智脑</div>
      <h1>智能物流管理平台</h1>
      <p class="subtitle">
        智能调度 · 全链路追踪 · 自主选车 · 异常预警 · 数据可视化
      </p>
      <ul class="features">
        <li><i>01</i> 基于规则引擎的智能车辆推荐，降低运输破损风险</li>
        <li><i>02</i> 订单全生命周期状态机，签收后不可回退</li>
        <li><i>03</i> 统一数据驾驶舱，指标全部来自同一数据库</li>
      </ul>
      <div class="badge-row">
        <span class="badge">Spring Boot 3</span>
        <span class="badge">MySQL 8.0</span>
        <span class="badge">JWT + RBAC</span>
      </div>
    </section>

    <section class="panel">
      <div class="panel-head">
        <div class="tabs">
          <button :class="{ active: mode === 'login' }" @click="mode = 'login'">登录</button>
          <button :class="{ active: mode === 'register' }" @click="mode = 'register'">注册</button>
        </div>
        <p class="hint">使用演示账号可直接体验三种角色</p>
      </div>

      <form class="form" @submit.prevent="submit">
        <label class="field">
          <span>账号</span>
          <input v-model="form.username" type="text" autocomplete="username" placeholder="请输入账号" />
        </label>

        <label class="field">
          <span>密码</span>
          <input v-model="form.password" type="password" autocomplete="current-password" placeholder="请输入密码" />
        </label>

        <template v-if="mode === 'register'">
          <label class="field">
            <span>姓名</span>
            <input v-model="form.realName" type="text" placeholder="请输入真实姓名" />
          </label>
          <label class="field">
            <span>手机号</span>
            <input v-model="form.phone" type="text" placeholder="选填" />
          </label>
          <label class="field">
            <span>部门 / 区域</span>
            <input v-model="form.dept" type="text" placeholder="选填" />
          </label>
        </template>

        <button class="submit" type="submit" :disabled="submitting">
          {{ submitting ? '处理中…' : mode === 'login' ? '登 录' : '注册账号' }}
        </button>
      </form>

      <div class="demo">
        <div class="demo-title">演示账号（密码均为 123456）</div>
        <button v-for="a in demoAccounts" :key="a.username" class="demo-item" @click="fill(a)">
          <span class="demo-role">{{ a.label }}</span>
          <span class="demo-name">{{ a.username }}</span>
          <span class="demo-desc">{{ a.desc }}</span>
        </button>
      </div>
    </section>
  </div>
</template>

<style scoped>
/*
 * 登录页布局说明：
 * - 固定为一屏高（100svh），超出时容器内部滚动，绝不裁切登录卡片；
 * - 全局 body 为 overflow:hidden（应用外壳依赖），因此滚动收在本容器内；
 * - 桌面高度 ≥900 保持舒适布局，768~899 与 ≤767 逐级压缩留白与间距。
 */
.login-page {
  position: relative;
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 48px;
  height: 100vh;
  height: 100svh;
  min-height: 560px;
  padding: clamp(16px, 4vh, 56px) clamp(32px, 6vw, 96px);
  align-items: center;
  align-items: safe center;
  background: radial-gradient(circle at 18% 22%, #0f3b46 0%, #07222a 45%, #04161c 100%);
  overflow-x: hidden;
  overflow-y: auto;
  color: #eaf6f8;
  scrollbar-width: thin;
}

/* 光球为纯装饰：独立裁剪层，避免绝对定位元素把页面滚动区域撑大 */
.login-bg {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}
.login-bg .orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(2px);
  opacity: 0.5;
}
.orb-1 {
  width: 420px;
  height: 420px;
  top: -110px;
  right: 12%;
  background: radial-gradient(circle, rgba(85, 165, 179, 0.55), transparent 68%);
}
.orb-2 {
  width: 320px;
  height: 320px;
  bottom: -80px;
  left: 8%;
  background: radial-gradient(circle, rgba(255, 154, 43, 0.35), transparent 70%);
}
.orb-3 {
  width: 240px;
  height: 240px;
  top: 40%;
  left: 46%;
  background: radial-gradient(circle, rgba(74, 140, 247, 0.3), transparent 72%);
}

.brand {
  position: relative;
  z-index: 1;
}
.brand-logo {
  display: inline-flex;
  padding: 8px 16px;
  border-radius: 999px;
  font-size: 14px;
  letter-spacing: 2px;
  color: #9fe0ea;
  background: rgba(85, 165, 179, 0.16);
  border: 1px solid rgba(85, 165, 179, 0.35);
}
.brand h1 {
  margin: 22px 0 12px;
  font-size: clamp(30px, 3.4vw, 44px);
  letter-spacing: 2px;
  font-weight: 700;
}
.subtitle {
  margin: 0 0 30px;
  color: #8fb4bd;
  font-size: 15px;
  letter-spacing: 1px;
}
.features {
  list-style: none;
  padding: 0;
  margin: 0 0 32px;
  display: grid;
  gap: 14px;
}
.features li {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  color: #b9d3d9;
}
.features i {
  font-style: normal;
  font-size: 12px;
  color: #ff9a2b;
  border: 1px solid rgba(255, 154, 43, 0.4);
  border-radius: 8px;
  padding: 3px 7px;
}
.badge-row {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.badge {
  font-size: 12px;
  padding: 6px 12px;
  border-radius: 8px;
  color: #9fe0ea;
  background: rgba(85, 165, 179, 0.12);
  border: 1px solid rgba(85, 165, 179, 0.25);
}

.panel {
  position: relative;
  z-index: 1;
  padding: 34px 32px;
  border-radius: 22px;
  background: rgba(9, 34, 42, 0.86);
  border: 1px solid rgba(85, 165, 179, 0.22);
  box-shadow: 0 28px 60px rgba(0, 0, 0, 0.42);
  backdrop-filter: blur(10px);
}
.panel-head {
  margin-bottom: 22px;
}
.tabs {
  display: inline-flex;
  padding: 4px;
  border-radius: 12px;
  background: rgba(85, 165, 179, 0.1);
}
.tabs button {
  border: none;
  background: transparent;
  color: #8fb4bd;
  padding: 8px 22px;
  border-radius: 9px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.tabs button.active {
  color: #062229;
  background: linear-gradient(135deg, #8fc8d0, #55a5b3);
  font-weight: 600;
}
.hint {
  margin: 12px 0 0;
  font-size: 12px;
  color: #6f97a1;
}

.form {
  display: grid;
  gap: 16px;
}
.field {
  display: grid;
  gap: 8px;
  font-size: 13px;
  color: #a8c6cd;
}
.field input {
  height: 44px;
  padding: 0 14px;
  border-radius: 11px;
  border: 1px solid rgba(85, 165, 179, 0.28);
  background: rgba(4, 22, 28, 0.7);
  color: #eaf6f8;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s ease;
}
.field input:focus {
  border-color: #55a5b3;
  box-shadow: 0 0 0 3px rgba(85, 165, 179, 0.16);
}
.submit {
  margin-top: 6px;
  height: 46px;
  border: none;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 4px;
  color: #fff;
  cursor: pointer;
  background: linear-gradient(135deg, #8fc8d0, #287f91);
  box-shadow: 0 14px 28px rgba(40, 127, 145, 0.32);
  transition: transform 0.15s ease, box-shadow 0.2s ease;
}
.submit:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 18px 32px rgba(40, 127, 145, 0.42);
}
.submit:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.demo {
  margin-top: 26px;
  padding-top: 20px;
  border-top: 1px dashed rgba(85, 165, 179, 0.22);
  display: grid;
  gap: 9px;
}
.demo-title {
  font-size: 12px;
  color: #6f97a1;
  margin-bottom: 2px;
}
.demo-item {
  display: grid;
  grid-template-columns: 74px 84px 1fr;
  align-items: center;
  gap: 8px;
  padding: 9px 12px;
  border-radius: 10px;
  border: 1px solid rgba(85, 165, 179, 0.18);
  background: rgba(85, 165, 179, 0.06);
  color: #b9d3d9;
  font-size: 12px;
  cursor: pointer;
  text-align: left;
  transition: all 0.18s ease;
}
.demo-item:hover {
  border-color: rgba(85, 165, 179, 0.42);
  background: rgba(85, 165, 179, 0.14);
}
.demo-role {
  color: #ffb020;
}
.demo-name {
  color: #9fe0ea;
  font-family: monospace;
}
.demo-desc {
  color: #6f97a1;
}

/* ---------- 高度 768~899：压缩留白与间距 ---------- */
@media (min-width: 1025px) and (max-height: 899px) {
  .brand h1 {
    margin: 14px 0 8px;
    font-size: clamp(26px, 2.6vw, 34px);
  }
  .subtitle {
    margin: 0 0 18px;
  }
  .features {
    gap: 9px;
    margin: 0 0 20px;
  }
  .features li {
    font-size: 13px;
  }
  .panel {
    padding: 24px 26px;
  }
  .panel-head {
    margin-bottom: 14px;
  }
  .hint {
    margin-top: 8px;
  }
  .form {
    gap: 12px;
  }
  .field input {
    height: 41px;
  }
  .submit {
    height: 43px;
  }
  .demo {
    margin-top: 16px;
    padding-top: 13px;
    gap: 7px;
  }
  .demo-item {
    padding: 7px 11px;
  }
}

/* ---------- 高度 ≤767：进一步压缩，确保密码框与登录按钮可见 ---------- */
@media (min-width: 1025px) and (max-height: 767px) {
  .brand h1 {
    margin: 10px 0 6px;
    font-size: 24px;
  }
  .subtitle {
    margin: 0 0 12px;
    font-size: 13px;
  }
  .features {
    gap: 7px;
    margin: 0 0 14px;
  }
  .features li {
    font-size: 12px;
  }
  .badge {
    padding: 4px 10px;
  }
  .panel {
    padding: 18px 20px;
    border-radius: 18px;
  }
  .panel-head {
    margin-bottom: 10px;
  }
  .hint {
    margin-top: 6px;
  }
  .form {
    gap: 10px;
  }
  .field input {
    height: 38px;
  }
  .submit {
    margin-top: 2px;
    height: 40px;
    letter-spacing: 3px;
  }
  .demo {
    margin-top: 12px;
    padding-top: 10px;
    gap: 5px;
  }
  .demo-item {
    padding: 6px 10px;
  }
}

/* ---------- 窄屏：上下布局，允许自然滚动 ---------- */
@media (max-width: 1024px) {
  .login-page {
    grid-template-columns: 1fr;
    gap: 26px;
    padding: 28px 22px 36px;
    align-items: start;
    align-items: safe start;
  }
  .brand h1 {
    font-size: 26px;
    margin: 14px 0 8px;
  }
  .subtitle {
    margin: 0 0 14px;
  }
  .features {
    display: none;
  }
  .badge-row {
    margin-bottom: 6px;
  }
  .panel {
    padding: 24px 22px;
  }
}
</style>
