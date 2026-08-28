<template>
  <el-container class="layout-container">
    <!-- 侧边栏 -->
    <el-aside :width="isCollapse ? '64px' : '200px'" class="layout-aside">
      <div class="logo">
        <span v-if="!isCollapse" class="logo-full">⚡ ChatWork</span>
        <span v-else class="logo-mini">CW</span>
      </div>

      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        router
        class="layout-menu"
      >
        <template v-for="route in menuRoutes" :key="route.path">
          <el-menu-item
            v-if="!route.meta?.hidden"
            :index="route.path"
          >
            <el-icon v-if="route.meta?.icon">
              <component :is="route.meta.icon" />
            </el-icon>
            <template #title>{{ route.meta?.title }}</template>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>

    <!-- 主体区域 -->
    <el-container class="layout-main">
      <!-- 头部 -->
      <el-header class="layout-header">
        <div class="header-left">
          <el-icon class="collapse-icon" @click="toggleCollapse">
            <Fold v-if="!isCollapse" />
            <Expand v-else />
          </el-icon>
        </div>

        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <div class="user-info">
              <el-avatar :size="32">{{ userStore.userInfo?.name?.[0] || 'U' }}</el-avatar>
              <span class="username">{{ userStore.userInfo?.name }}</span>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="password">修改密码</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 内容区域 -->
      <el-main class="layout-content">
        <router-view v-slot="{ Component }">
          <transition name="fade-transform" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>

    <!-- 修改密码对话框 -->
    <el-dialog
      v-model="passwordDialogVisible"
      title="修改密码"
      width="500px"
    >
      <el-form
        ref="passwordFormRef"
        :model="passwordForm"
        :rules="passwordRules"
        label-width="80px"
      >
        <el-form-item label="原密码" prop="oldPwd">
          <el-input
            v-model="passwordForm.oldPwd"
            type="password"
            show-password
          />
        </el-form-item>
        <el-form-item label="新密码" prop="newPwd">
          <el-input
            v-model="passwordForm.newPwd"
            type="password"
            show-password
          />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPwd">
          <el-input
            v-model="passwordForm.confirmPwd"
            type="password"
            show-password
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="passwordDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleChangePassword">确定</el-button>
      </template>
    </el-dialog>
  </el-container>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox, FormInstance, FormRules } from 'element-plus'
import {
  Fold,
  Expand,
  HomeFilled,
  List,
  Document,
  OfficeBuilding,
  User,
  ChatDotRound,
  Reading
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { changePassword } from '@/api/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const isCollapse = ref(false)
const passwordDialogVisible = ref(false)
const passwordFormRef = ref<FormInstance>()

const passwordForm = ref({
  oldPwd: '',
  newPwd: '',
  confirmPwd: ''
})

const passwordRules: FormRules = {
  oldPwd: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPwd: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能小于6位', trigger: 'blur' }
  ],
  confirmPwd: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== passwordForm.value.newPwd) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

// 当前激活的菜单
const activeMenu = computed(() => route.path)

// 菜单路由
const menuRoutes = computed(() => {
  const routes = router.getRoutes()
  return routes.find(r => r.path === '/')?.children || []
})

// 切换侧边栏折叠状态
const toggleCollapse = () => {
  isCollapse.value = !isCollapse.value
}

// 处理下拉菜单命令
const handleCommand = (command: string) => {
  switch (command) {
    case 'password':
      passwordDialogVisible.value = true
      break
    case 'logout':
      handleLogout()
      break
  }
}

// 修改密码
const handleChangePassword = async () => {
  if (!passwordFormRef.value) return

  await passwordFormRef.value.validate(async (valid) => {
    if (valid && userStore.userInfo?.id) {
      try {
        await changePassword({
          id: userStore.userInfo.id,
          oldPwd: passwordForm.value.oldPwd,
          newPwd: passwordForm.value.newPwd
        })
        ElMessage.success('密码修改成功，请重新登录')
        passwordDialogVisible.value = false
        handleLogout()
      } catch (error) {
        ElMessage.error('密码修改失败')
      }
    }
  })
}

// 退出登录
const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    userStore.logout()
    router.push('/login')
    ElMessage.success('已退出登录')
  })
}
</script>

<style scoped>
.layout-container {
  width: 100%;
  height: 100vh;
  background: var(--cw-bg);
}

/* ============================================================
   Sidebar — 深 teal 品牌色，对比度高，一眼能记住
   ============================================================ */
.layout-aside {
  position: relative;
  background: linear-gradient(180deg, #0b3b37 0%, #0f5851 50%, #0f766e 100%);
  border-right: none;
  transition: width 0.28s cubic-bezier(0.4, 0, 0.2, 1);
  overflow: hidden;
  box-shadow: 4px 0 24px -14px rgba(15, 118, 110, 0.35);
}
.layout-aside::before {
  /* 顶栏 60px 高 Logo 区的渐变衔接 */
  content: "";
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 60px;
  background: linear-gradient(180deg, rgba(0,0,0,0.18), transparent);
  pointer-events: none;
}

.logo {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 60px;
  font-size: 18px;
  font-weight: 700;
  color: #ffffff;
  letter-spacing: 0.8px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}
.logo-mini {
  display: inline-flex; align-items: center; justify-content: center;
  width: 36px; height: 36px; border-radius: 12px;
  background: rgba(255, 255, 255, 0.15);
  color: #fff; font-weight: 800;
  border: 1px solid rgba(255,255,255,0.25);
}

/* 菜单：深色上的半透明玻璃质感 */
.layout-menu {
  border-right: none;
  background: transparent;
  padding: 14px 10px;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: rgba(255, 255, 255, 0.78);
  --el-menu-hover-bg-color: rgba(255, 255, 255, 0.1);
  --el-menu-hover-text-color: #ffffff;
  --el-menu-active-color: #ffffff;
}

.layout-menu :deep(.el-menu-item) {
  height: 48px !important;
  line-height: 48px !important;
  margin: 2px 0;
  padding-left: 18px !important;
  padding-right: 18px !important;
  border-radius: 10px !important;
  color: rgba(255, 255, 255, 0.8);
  transition: background-color .15s ease, color .15s ease, transform .1s ease;
}
.layout-menu :deep(.el-menu-item:hover) {
  color: #ffffff;
}
.layout-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08) !important;
}
/* 选中态：浅 teal 圆角底 + 左侧品牌色小条 */
.layout-menu :deep(.el-menu-item.is-active) {
  background: rgba(20, 184, 166, 0.22) !important;
  color: #ffffff !important;
  font-weight: 600;
  box-shadow: inset 3px 0 0 #14b8a6;
}

/* ============================================================
   Main panel
   ============================================================ */
.layout-main {
  background: var(--cw-bg);
}

.layout-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 64px !important;
  padding: 0 26px;
  background: #ffffff;
  border-bottom: 1px solid var(--cw-border-soft);
}
.collapse-icon {
  font-size: 20px;
  cursor: pointer;
  color: var(--cw-text-2);
  transition: color .15s ease, transform .15s ease;
  padding: 8px;
  border-radius: 8px;
}
.collapse-icon:hover {
  color: var(--cw-primary);
  background: var(--cw-primary-50);
}
.user-info {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
  padding: 4px 6px 4px 4px;
  border-radius: 9999px;
  transition: background-color .15s ease;
}
.user-info:hover { background: var(--cw-bg); }
.username {
  font-size: 14px;
  color: var(--cw-text-2);
  font-weight: 500;
}

.layout-content {
  padding: var(--cw-gutter);
  overflow-y: auto;
}

/* ============================================================
   路由过渡动画（平滑淡入）
   ============================================================ */
.fade-transform-leave-active,
.fade-transform-enter-active {
  transition: all 0.18s cubic-bezier(0.4, 0, 0.2, 1);
}
.fade-transform-enter-from {
  opacity: 0;
  transform: translateY(6px);
}
.fade-transform-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}
</style>

