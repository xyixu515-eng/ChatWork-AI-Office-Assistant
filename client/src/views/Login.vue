<template>
  <div class="login-container">
    <!-- 左侧品牌区 -->
    <div class="brand-panel">
      <div class="brand-content">
        <div class="brand-logo">⚡ ChatWork</div>
        <h1 class="brand-title">AI 驱动的智能办公助手</h1>
        <p class="brand-desc">
          用一句自然语言搞定待办、审批与知识查询，
          让 AI 成为你的数字同事。
        </p>
        <ul class="brand-features">
          <li>
            <span class="feature-dot">🤖</span>
            <div>
              <strong>Agent 智能调度</strong>
              <em>Function Calling 自动编排 7 类办公工具</em>
            </div>
          </li>
          <li>
            <span class="feature-dot">💬</span>
            <div>
              <strong>群聊智能总结</strong>
              <em>@AI 一键提炼群消息中的待办与审批事项</em>
            </div>
          </li>
          <li>
            <span class="feature-dot">📚</span>
            <div>
              <strong>企业知识库问答</strong>
              <em>RAG 检索增强，制度规章即问即答</em>
            </div>
          </li>
        </ul>
      </div>
    </div>

    <!-- 右侧表单区 -->
    <div class="form-panel">
      <div class="login-box">
        <div class="login-header">
          <h2>欢迎回来 👋</h2>
          <p>登录 ChatWork，开始高效协作</p>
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
              placeholder="用户名"
              size="large"
              prefix-icon="User"
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="密码"
              size="large"
              prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              size="large"
              class="login-button"
              :loading="loading"
              @click="handleLogin"
            >
              登 录
            </el-button>
          </el-form-item>
        </el-form>

        <div class="login-tips">
          <p>遇到问题请联系管理员获取账号</p>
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
  display: flex;
  width: 100%;
  height: 100vh;
}

/* 左侧品牌面板：品牌色渐变 */
.brand-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 1.2;
  background: linear-gradient(160deg, #0f766e 0%, #0d9488 45%, #14b8a6 100%);
  color: #ffffff;
}

.brand-content {
  max-width: 480px;
  padding: 48px;
}

.brand-logo {
  margin-bottom: 32px;
  font-size: 26px;
  font-weight: 700;
  letter-spacing: 1px;
}

.brand-title {
  margin-bottom: 16px;
  font-size: 34px;
  font-weight: 700;
  line-height: 1.3;
}

.brand-desc {
  margin-bottom: 40px;
  font-size: 15px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.85);
}

.brand-features {
  padding: 0;
  margin: 0;
  list-style: none;
}

.brand-features li {
  display: flex;
  gap: 14px;
  padding: 14px 18px;
  margin-bottom: 14px;
  background: rgba(255, 255, 255, 0.12);
  border-radius: 12px;
  backdrop-filter: blur(4px);
}

.feature-dot {
  font-size: 22px;
}

.brand-features strong {
  display: block;
  font-size: 15px;
}

.brand-features em {
  font-size: 13px;
  font-style: normal;
  color: rgba(255, 255, 255, 0.75);
}

/* 右侧表单面板 */
.form-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 1;
  background-color: #fafbfb;
}

.login-box {
  width: 380px;
  padding: 40px 36px;
  background: #ffffff;
  border: 1px solid #eef0f0;
  border-radius: 16px;
  box-shadow: 0 12px 40px rgba(15, 118, 110, 0.08);
}

.login-header {
  margin-bottom: 28px;
  text-align: center;
}

.login-header h2 {
  margin: 0 0 8px;
  font-size: 24px;
  font-weight: 600;
  color: #1f2937;
}

.login-header p {
  margin: 0;
  font-size: 14px;
  color: #909399;
}

.login-form {
  margin-top: 24px;
}

.login-button {
  width: 100%;
  font-weight: 600;
  letter-spacing: 4px;
}

.login-tips {
  margin-top: 16px;
  text-align: center;
}

.login-tips p {
  margin: 0;
  font-size: 12px;
  color: #909399;
}
</style>
