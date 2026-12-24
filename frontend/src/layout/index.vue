<template>
  <el-container class="layout" :class="{ collapsed, 'mobile-open': mobileOpen }">
    <button v-if="mobileOpen" type="button" class="scrim" aria-label="关闭导航" @click="mobileOpen = false" />
    <el-aside id="workspace-nav" class="aside">
      <router-link to="/dashboard" class="logo" aria-label="康复管理平台首页" @click="mobileOpen = false">
        <span class="logo-mark"><el-icon :size="22"><FirstAidKit /></el-icon></span>
        <span class="logo-text">康复管理平台</span>
      </router-link>
      <el-scrollbar class="nav-scroll">
        <el-menu
          :default-active="activeMenu"
          :default-openeds="openMenus"
          :collapse="collapsed && !isMobile"
          :collapse-transition="false"
          router
          class="menu"
          @select="mobileOpen = false"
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

    <el-container class="workspace">
      <el-header class="header">
        <div class="header-left">
          <button
            type="button"
            class="nav-toggle"
            aria-controls="workspace-nav"
            :aria-expanded="isMobile ? mobileOpen : !collapsed"
            :aria-label="(isMobile ? mobileOpen : !collapsed) ? '收起导航' : '展开导航'"
            @click="toggleNav"
          >
            <el-icon :size="20"><Expand v-if="isMobile || collapsed" /><Fold v-else /></el-icon>
          </button>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/dashboard' }">工作台</el-breadcrumb-item>
            <el-breadcrumb-item v-if="$route.meta.title && $route.path !== '/dashboard'">
              {{ $route.meta.title }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-dropdown trigger="click" @command="onCommand">
            <button type="button" class="user-chip" :aria-label="`${store.realName} ${roleLabel}账户菜单`">
              <span class="user-avatar" aria-hidden="true">{{ store.realName?.slice(0, 1) || '用' }}</span>
              <span class="user-details">
                <span class="user-name">{{ store.realName }}</span>
                <span class="user-role">{{ roleLabel }}</span>
              </span>
              <el-icon :size="12"><ArrowDown /></el-icon>
            </button>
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
        <div class="workspace-content"><router-view /></div>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ROLE_LABELS } from '@/utils/constants'

const store = useUserStore()
const router = useRouter()
const route = useRoute()
const collapsed = ref(false)
const mobileOpen = ref(false)
const mobileQuery = window.matchMedia('(max-width: 760px)')
const isMobile = ref(mobileQuery.matches)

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
  { path: '/stats', title: '统计', icon: 'DataAnalysis', roles: ['ADMIN', 'THERAPIST'] },
  { path: '/consultation', title: '在线咨询', icon: 'ChatDotRound', roles: ALL }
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
const activeMenu = computed(() => {
  if (route.name === 'PlanDetail' || route.name === 'PlanForm') return '/plans'
  if (route.name === 'ScaleEdit') return '/scales'
  return route.path
})
const openMenus = computed(() => menus.value
  .filter((item) => item.children?.some((child) => child.path === activeMenu.value))
  .map((item) => item.title))

function toggleNav() {
  if (isMobile.value) mobileOpen.value = !mobileOpen.value
  else collapsed.value = !collapsed.value
}

function onResize(event) {
  isMobile.value = event.matches
  mobileOpen.value = false
}

onMounted(() => mobileQuery.addEventListener('change', onResize))
onBeforeUnmount(() => mobileQuery.removeEventListener('change', onResize))

function onCommand(cmd) {
  if (cmd === 'logout') {
    store.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.layout {
  height: 100dvh;
}
.aside {
  --el-aside-width: 208px;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-right: 1px solid var(--rehab-line);
  transition: width 180ms ease;
}
.collapsed .aside {
  --el-aside-width: 70px;
}
.logo {
  min-height: 62px;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 0 16px;
  color: var(--rehab-ink);
  text-decoration: none;
  white-space: nowrap;
}
.logo-mark {
  display: grid;
  flex: 0 0 36px;
  height: 36px;
  place-items: center;
  border-radius: 6px;
  background: var(--rehab-tint);
  color: var(--rehab-green);
}
.logo-text {
  font-size: 16px;
  font-weight: 700;
}
.collapsed .logo-text {
  display: none;
}
.nav-scroll {
  flex: 1;
  min-height: 0;
}
.menu {
  --el-menu-item-height: 40px;
  --el-menu-sub-item-height: 39px;
  --el-menu-base-level-padding: 13px;
  --el-menu-level-padding: 28px;
  --el-menu-text-color: #425c55;
  --el-menu-active-color: var(--rehab-green);
  --el-menu-hover-bg-color: #f1f7f4;
  width: auto;
  margin: 10px 10px 22px;
  border: 0;
}
.menu :deep(.el-menu-item),
.menu :deep(.el-sub-menu__title) {
  border-radius: 4px;
  margin-bottom: 3px;
}
.menu :deep(.el-menu-item.is-active) {
  background: var(--rehab-tint);
  font-weight: 700;
}
.workspace {
  min-width: 0;
}
.header {
  --el-header-height: 56px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--rehab-line);
  padding: 0 26px;
  gap: 12px;
}
.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}
.nav-toggle, .user-chip {
  border: 0;
  background: transparent;
  color: var(--rehab-muted);
  cursor: pointer;
  border-radius: 9px;
}
.nav-toggle {
  display: grid;
  width: 36px;
  height: 36px;
  flex: 0 0 36px;
  place-items: center;
}
.nav-toggle:hover, .user-chip:hover {
  background: var(--rehab-tint);
}
.user-chip {
  display: flex;
  align-items: center;
  text-align: left;
  padding: 5px 8px;
  gap: 9px;
}
.user-avatar {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: var(--rehab-tint);
  color: var(--rehab-green);
  font-size: 14px;
  font-weight: 700;
}
.user-details {
  display: grid;
  gap: 2px;
  max-width: 140px;
}
.user-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  font-weight: 700;
  color: var(--rehab-ink);
}
.user-role {
  font-size: 11px;
}
.main {
  padding: 20px 24px;
  background: var(--rehab-bg);
  overflow: auto;
}
.workspace-content {
  max-width: 1540px;
  margin: auto;
}
.scrim {
  display: none;
}
@media (max-width: 760px) {
  .layout .aside {
    --el-aside-width: 226px;
    position: fixed;
    inset: 0 auto 0 0;
    z-index: 20;
    visibility: hidden;
    transform: translateX(-100%);
    transition: transform 180ms ease, visibility 180ms;
  }
  .layout .logo-text {
    display: inline;
  }
  .mobile-open .aside {
    visibility: visible;
    transform: translateX(0);
  }
  .scrim {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 19;
    border: 0;
    background: rgb(17 39 34 / 42%);
  }
  .header, .main {
    padding-inline: 16px;
  }
  .main {
    padding-block: 20px;
  }
}
@media (max-width: 400px) {
  .user-details { display: none; }
}
@media (prefers-reduced-motion: reduce) {
  .layout .aside { transition: none; }
}
</style>
