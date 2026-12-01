<template>
  <el-container class="layout">
    <el-aside :width="collapsed ? '64px' : '220px'" class="aside">
      <div class="logo">
        <el-icon :size="22" color="#409eff"><FirstAidKit /></el-icon>
        <span v-show="!collapsed" class="logo-text">康复治疗系统</span>
      </div>
      <el-scrollbar>
        <el-menu
          :default-active="$route.path"
          :collapse="collapsed"
          :collapse-transition="false"
          router
          background-color="#001529"
          text-color="rgba(255,255,255,0.72)"
          active-text-color="#ffffff"
          class="menu"
        >
          <template v-for="item in menus" :key="item.path || item.title">
            <el-sub-menu v-if="item.children" :index="item.title">
              <template #title>
                <el-icon><component :is="item.icon" /></el-icon>
                <span>{{ item.title }}</span>
              </template>
              <el-menu-item
                v-for="child in item.children"
                :key="child.path"
                :index="child.path"
              >
                <el-icon><component :is="child.icon || 'Menu'" /></el-icon>
                <span>{{ child.title }}</span>
              </el-menu-item>
            </el-sub-menu>
            <el-menu-item v-else :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon>
              <template #title>{{ item.title }}</template>
            </el-menu-item>
          </template>
        </el-menu>
      </el-scrollbar>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-icon
            class="collapse-btn"
            :size="20"
            @click="collapsed = !collapsed"
          >
            <Expand v-if="collapsed" />
            <Fold v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="$route.meta.title && $route.path !== '/dashboard'">
              {{ $route.meta.title }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-dropdown @command="onCommand">
            <span class="user-chip">
              <el-avatar :size="30" :icon="UserFilled" />
              <span class="user-name">{{ store.realName }}</span>
              <el-tag size="small" type="info">{{ roleLabel }}</el-tag>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { UserFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { ROLE_LABELS } from '@/utils/constants'

const store = useUserStore()
const router = useRouter()
const collapsed = ref(false)

const roleLabel = computed(() => ROLE_LABELS[store.role] || store.role)

// 菜单树（含角色过滤配置）
const ALL = ['ADMIN', 'THERAPIST', 'PATIENT']
const menuTree = [
  { path: '/dashboard', title: '概览', icon: 'Odometer', roles: ALL },
  {
    title: '基础数据',
    icon: 'Collection',
    roles: ['ADMIN', 'THERAPIST'],
    children: [
      { path: '/patients', title: '患者管理', roles: ['ADMIN', 'THERAPIST'] },
      { path: '/users', title: '用户管理', roles: ['ADMIN'] },
      { path: '/scales', title: '量表管理', roles: ['ADMIN', 'THERAPIST'] },
      { path: '/actions', title: '动作库', roles: ['ADMIN', 'THERAPIST'] },
      { path: '/equipment', title: '器械库', roles: ['ADMIN', 'THERAPIST'] },
      { path: '/videos', title: '视频管理', roles: ['ADMIN', 'THERAPIST'] }
    ]
  },
  {
    title: '评估',
    icon: 'EditPen',
    roles: ['ADMIN', 'THERAPIST'],
    children: [
      { path: '/assessments/form', title: '评估录入', roles: ['ADMIN', 'THERAPIST'] },
      { path: '/assessments', title: '评估记录', roles: ['ADMIN', 'THERAPIST'] }
    ]
  },
  {
    title: '计划',
    icon: 'Calendar',
    roles: ALL,
    children: [
      { path: '/templates', title: '计划模板', roles: ['ADMIN', 'THERAPIST'] },
      { path: '/plans', title: '治疗计划', roles: ALL }
    ]
  },
  {
    title: '训练',
    icon: 'Bell',
    roles: ALL,
    children: [
      { path: '/checkins', title: '打卡记录', roles: ALL },
      { path: '/pain-feedback', title: '疼痛反馈', roles: ALL }
    ]
  },
  {
    title: '康复管理',
    icon: 'FirstAidKit',
    roles: ['ADMIN', 'THERAPIST'],
    children: [
      { path: '/reassessments', title: '复评', roles: ['ADMIN', 'THERAPIST'] },
      { path: '/adjustments', title: '计划调整', roles: ['ADMIN', 'THERAPIST'] },
      { path: '/alerts', title: '预警', roles: ['ADMIN', 'THERAPIST'] }
    ]
  },
  { path: '/stats', title: '统计', icon: 'DataAnalysis', roles: ['ADMIN', 'THERAPIST'] }
]

function filterByRole(nodes, role) {
  return nodes
    .map((node) => {
      if (!node.roles || !node.roles.includes(role)) return null
      const clone = { ...node }
      if (node.children) {
        clone.children = filterByRole(node.children, role)
        if (!clone.children.length) return null
      }
      return clone
    })
    .filter(Boolean)
}

const menus = computed(() => filterByRole(menuTree, store.role))

function onCommand(cmd) {
  if (cmd === 'logout') {
    store.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.layout {
  height: 100vh;
}
.aside {
  background: #001529;
  transition: width 0.2s;
  overflow: hidden;
}
.logo {
  height: 56px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 16px;
  color: #fff;
  font-weight: 600;
  white-space: nowrap;
}
.logo-text {
  font-size: 15px;
}
.menu {
  border-right: none;
}
.header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  padding: 0 16px;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}
.collapse-btn {
  cursor: pointer;
  color: #555;
}
.header-right {
  display: flex;
  align-items: center;
}
.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}
.user-name {
  font-size: 14px;
  color: #333;
}
.main {
  padding: 16px;
  background: #f0f2f5;
  overflow: auto;
}
</style>
