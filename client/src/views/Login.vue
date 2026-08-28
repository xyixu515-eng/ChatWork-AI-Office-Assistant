<template>
  <div class="login-container">
    <!-- 装饰光晕（aurora blobs） -->
    <div class="aurora aurora-1"></div>
    <div class="aurora aurora-2"></div>
    <div class="aurora aurora-3"></div>

    <!-- 左侧品牌 Hero 区 -->
    <div class="brand-panel">
      <div class="brand-content">
        <div class="brand-logo">
          <span class="logo-badge">⚡</span>
          <span class="logo-text">ChatWork</span>
          <span class="logo-tag">beta</span>
        </div>

        <span class="eyebrow">AI × 企业办公协作</span>
        <h1 class="brand-title">
          一句话完成<br />
          <span class="gradient-text">待办、审批、知识问答</span>
        </h1>
        <p class="brand-desc">
          把重复的流程交给 Agent，团队把时间留给真正重要的事。
          ChatWork 内置 Function Calling 智能调度与 RAG 知识库检索，
          让 AI 成为团队里最靠谱的数字同事。
        </p>

        <!-- 3 个徽章 Feature -->
        <div class="badges">
          <span class="badge badge-1">
            <span class="badge-ico">🤖</span>
            Agent 智能调度
          </span>
          <span class="badge badge-2">
            <span class="badge-ico">💬</span>
            群聊 @AI 一键总结
          </span>
          <span class="badge badge-3">
            <span class="badge-ico">📚</span>
            RAG 企业知识库问答
          </span>
        </div>

        <!-- 底部信任数据条 -->
        <div class="trust-row">
          <div class="trust-item">
            <div class="trust-num">7<span class="trust-unit">类</span></div>
            <div class="trust-lbl">办公工具编排</div>
          </div>
          <div class="trust-divider"></div>
          <div class="trust-item">
            <div class="trust-num">60<span class="trust-unit">%</span></div>
            <div class="trust-lbl">Token 开销降低</div>
          </div>
          <div class="trust-divider"></div>
          <div class="trust-item">
            <div class="trust-num">90<span class="trust-unit">%</span></div>
            <div class="trust-lbl">RAG 回答准确率</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧表单面板（玻璃拟态卡片） -->
    <div class="form-panel">
      <div class="login-box">
        <div class="login-header">
          <div class="avatar-stack" aria-hidden="true">
            <div class="av a1">W</div>
            <div class="av a2">G</div>
            <div class="av a3">张</div>
            <div class="av a4">⚡</div>
          </div>
          <h2>欢迎回来 👋</h2>
          <p>登录 ChatWork，开始今天的高效协作</p>
        </div>

        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="rules"
          class="login-form"
          @keyup.enter="handleLogin"
        >
          <el-form-item prop="name">
            <el-input
              v-model="loginForm.name"
              placeholder="用户名（如 root）"
              size="large"
              prefix-icon="User"
              clearable
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="密码（默认 123456）"
              size="large"
              prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <div class="form-extra">
            <span class="demo-account muted">
              演示账号：<b>root</b> / <b>123456</b>
            </span>
          </div>

          <el-form-item>
            <el-button
              type="primary"
              size="large"
              class="login-button"
              :loading="loading"
              @click="handleLogin"
            >
              <span class="btn-inner">
                进入工作台
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                     stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <line x1="5" y1="12" x2="19" y2="12"/>
                  <polyline points="12 5 19 12 12 19"/>
                </svg>
              </span>
            </el-button>
          </el-form-item>
        </el-form>

        <div class="login-footer muted">
          <span>© 2026 ChatWork · 企业 AI 办公协作平台</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, FormInstance, FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const loginFormRef = ref<FormInstance>()
const loading = ref(false)

const loginForm = reactive({
  name: '',
  password: ''
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能小于6位', trigger: 'blur' }
  ]
}

const handleLogin = async () => {
  if (!loginFormRef.value) return

  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const success = await userStore.login(loginForm)
        if (success) {
          ElMessage.success('登录成功')
          router.push('/dashboard')
        } else {
          ElMessage.error('用户名或密码错误')
        }
      } catch (error) {
        ElMessage.error('登录失败，请稍后重试')
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
.login-container {
  position: relative;
  display: flex;
  width: 100%;
  height: 100vh;
  overflow: hidden;
  background: #f5f7f9;
}

/* ===== Aurora 背景光晕（模糊渐变球） ===== */
.aurora {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  opacity: 0.55;
  pointer-events: none;
  z-index: 0;
  animation: float 18s ease-in-out infinite alternate;
}
.aurora-1 { width: 520px; height: 520px; left: -80px; top: -120px;
            background: radial-gradient(circle, #99f6e4 0%, #0d9488 70%, transparent 100%); }
.aurora-2 { width: 480px; height: 480px; right: -60px; bottom: -140px;
            background: radial-gradient(circle, #a5f3fc 0%, #06b6d4 65%, transparent 100%); animation-delay: -6s; }
.aurora-3 { width: 360px; height: 360px; left: 38%; top: 55%;
            background: radial-gradient(circle, #ddd6fe 0%, #8b5cf6 60%, transparent 100%); animation-delay: -12s; }
@keyframes float {
  0%   { transform: translate(0,0)    scale(1); }
  100% { transform: translate(30px,-30px) scale(1.08); }
}

/* ===== 左侧 Hero 面板 ===== */
.brand-panel {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  flex: 1.1;
  padding-right: 60px;
  color: #0f172a;
}
.brand-content {
  width: 100%;
  max-width: 520px;
  padding: 48px 0 48px 48px;
}
/* 品牌 Logo 块 */
.brand-logo {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 40px;
  padding: 6px 8px 6px 6px;
  background: #ffffff;
  border-radius: 9999px;
  box-shadow: 0 6px 20px -8px rgba(15, 23, 42, 0.12);
}
.logo-badge {
  display: inline-flex; align-items: center; justify-content: center;
  width: 32px; height: 32px; border-radius: 9999px;
  background: linear-gradient(135deg, #14b8a6 0%, #0f766e 100%);
  color: #fff; font-size: 18px;
}
.logo-text { font-size: 16px; font-weight: 700; color: #0f172a; letter-spacing: 0.5px; }
.logo-tag  {
  margin-left: 4px; padding: 1px 8px; font-size: 11px; font-weight: 600;
  color: #0d9488; background: #ccfbf1; border-radius: 9999px;
}

/* Eyebrow + 标题 */
.eyebrow {
  display: inline-block;
  margin-bottom: 16px;
  padding: 4px 14px;
  font-size: 12.5px;
  font-weight: 600;
  letter-spacing: 0.4px;
  color: #0f766e;
  background: #ccfbf1;
  border-radius: 9999px;
}
.brand-title {
  margin: 0 0 20px;
  font-size: 56px;
  font-weight: 800;
  line-height: 1.05;
  letter-spacing: -0.5px;
  color: #0f172a;
}
.gradient-text {
  background: linear-gradient(135deg, #0d9488 0%, #2563eb 55%, #8b5cf6 100%);
  -webkit-background-clip: text;
          background-clip: text;
  color: transparent;
}
.brand-desc {
  max-width: 480px;
  margin: 0 0 32px;
  font-size: 16px;
  line-height: 1.8;
  color: #475569;
}

/* 3 个胶囊徽章 */
.badges {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 48px;
}
.badge {
  display: inline-flex; align-items: center; gap: 8px;
  padding: 8px 14px;
  font-size: 13.5px; font-weight: 500;
  border-radius: 9999px;
  border: 1px solid rgba(15, 23, 42, 0.06);
  background: #ffffff;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
  color: #1f2937;
}
.badge-ico { font-size: 16px; }
.badge-1 { box-shadow: 0 6px 18px -8px rgba(13,148,136,.35); }
.badge-2 { box-shadow: 0 6px 18px -8px rgba(6,182,212,.35); }
.badge-3 { box-shadow: 0 6px 18px -8px rgba(139,92,246,.35); }

/* 信任数据条 */
.trust-row {
  display: flex;
  align-items: center;
  gap: 28px;
  padding: 22px 28px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  border-radius: 18px;
  box-shadow: 0 10px 30px -18px rgba(15, 23, 42, 0.2);
}
.trust-item { flex: 1; min-width: 0; }
.trust-num {
  font-size: 30px; font-weight: 800;
  color: #0f172a; line-height: 1;
}
.trust-unit { font-size: 14px; font-weight: 600; color: #0d9488; margin-left: 2px; }
.trust-lbl  { font-size: 13px; color: #64748b; margin-top: 6px; }
.trust-divider { width: 1px; align-self: stretch; background: #e2e8f0; }

/* ===== 右侧登录表单面板 ===== */
.form-panel {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: flex-start;
  flex: 0.9;
  padding-left: 40px;
}
.login-box {
  width: 420px;
  padding: 42px 40px;
  background: rgba(255, 255, 255, 0.85);
  border: 1px solid rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border-radius: 24px;
  box-shadow: 0 30px 60px -28px rgba(15, 23, 42, 0.28),
              0 2px 8px rgba(15, 23, 42, 0.04);
}

/* 头部头像堆叠 */
.login-header {
  margin-bottom: 28px;
  text-align: center;
}
.avatar-stack {
  display: flex; justify-content: center; margin-bottom: 18px;
  height: 40px;
}
.avatar-stack .av {
  display: inline-flex; align-items: center; justify-content: center;
  width: 40px; height: 40px; border-radius: 9999px;
  color: #fff; font-weight: 600; font-size: 14px;
  border: 2px solid #fff;
  box-shadow: 0 4px 10px rgba(15, 23, 42, 0.1);
  margin-left: -12px;
}
.avatar-stack .av:first-child { margin-left: 0; }
.av.a1 { background: linear-gradient(135deg, #f59e0b, #ef4444); }
.av.a2 { background: linear-gradient(135deg, #10b981, #0d9488); }
.av.a3 { background: linear-gradient(135deg, #3b82f6, #6366f1); }
.av.a4 { background: linear-gradient(135deg, #0d9488, #8b5cf6); }

.login-header h2 {
  margin: 0 0 6px;
  font-size: 26px;
  font-weight: 700;
  color: #0f172a;
}
.login-header p {
  margin: 0;
  font-size: 14px;
  color: #64748b;
}

.login-form {
  margin-top: 20px;
}
.form-extra {
  margin: -4px 0 6px;
  text-align: right;
}
.demo-account { font-size: 12.5px; }
.demo-account b { color: #0f172a; font-weight: 600; }

.login-button {
  width: 100%;
  font-weight: 700;
  letter-spacing: 1px;
}
.btn-inner {
  display: inline-flex; align-items: center; gap: 8px;
}

.login-footer {
  margin-top: 28px;
  text-align: center;
  font-size: 12.5px;
}

/* ===== 响应式 ===== */
@media (max-width: 1080px) {
  .brand-panel { display: none; }
  .form-panel  { flex: 1; justify-content: center; padding-left: 0; }
}
</style>
