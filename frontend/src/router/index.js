import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

const ALL = ['ADMIN', 'THERAPIST', 'PATIENT']

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '概览', roles: ALL }
      },
      {
        path: 'patients',
        name: 'PatientList',
        component: () => import('@/views/PatientList.vue'),
        meta: { title: '患者管理', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'users',
        name: 'UserList',
        component: () => import('@/views/UserList.vue'),
        meta: { title: '用户管理', roles: ['ADMIN'] }
      },
      {
        path: 'scales',
        name: 'ScaleList',
        component: () => import('@/views/ScaleList.vue'),
        meta: { title: '量表管理', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'scales/edit/:id?',
        name: 'ScaleEdit',
        component: () => import('@/views/ScaleEdit.vue'),
        meta: { title: '量表编辑', roles: ['ADMIN'] }
      },
      {
        path: 'assessments',
        name: 'AssessmentList',
        component: () => import('@/views/AssessmentList.vue'),
        meta: { title: '评估记录', roles: ALL }
      },
      {
        path: 'assessments/form',
        name: 'AssessmentForm',
        component: () => import('@/views/AssessmentForm.vue'),
        meta: { title: '评估录入', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'templates',
        name: 'TemplateList',
        component: () => import('@/views/TemplateList.vue'),
        meta: { title: '计划模板', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'plans',
        name: 'PlanList',
        component: () => import('@/views/PlanList.vue'),
        meta: { title: '治疗计划', roles: ALL }
      },
      {
        path: 'plans/form',
        name: 'PlanForm',
        component: () => import('@/views/PlanForm.vue'),
        meta: { title: '创建计划', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'plans/:id',
        name: 'PlanDetail',
        component: () => import('@/views/PlanDetail.vue'),
        meta: { title: '计划详情', roles: ALL }
      },
      {
        path: 'actions',
        name: 'ActionList',
        component: () => import('@/views/ActionList.vue'),
        meta: { title: '动作库', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'equipment',
        name: 'EquipmentList',
        component: () => import('@/views/EquipmentList.vue'),
        meta: { title: '器械库', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'videos',
        name: 'VideoList',
        component: () => import('@/views/VideoList.vue'),
        meta: { title: '视频管理', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'checkins',
        name: 'CheckInList',
        component: () => import('@/views/CheckInList.vue'),
        meta: { title: '打卡记录', roles: ALL }
      },
      {
        path: 'pain-feedback',
        name: 'PainFeedback',
        component: () => import('@/views/PainFeedback.vue'),
        meta: { title: '疼痛反馈', roles: ALL }
      },
      {
        path: 'reassessments',
        name: 'ReassessmentList',
        component: () => import('@/views/ReassessmentList.vue'),
        meta: { title: '复评', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'adjustments',
        name: 'AdjustmentList',
        component: () => import('@/views/AdjustmentList.vue'),
        meta: { title: '计划调整', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'alerts',
        name: 'AlertList',
        component: () => import('@/views/AlertList.vue'),
        meta: { title: '预警', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'stats',
        name: 'Stats',
        component: () => import('@/views/Stats.vue'),
        meta: { title: '统计', roles: ['ADMIN', 'THERAPIST'] }
      },
      {
        path: 'consultation',
        name: 'Consultation',
        component: () => import('@/views/Consultation.vue'),
        meta: { title: '在线咨询', roles: ALL }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 角色路由守卫
router.beforeEach((to, from, next) => {
  const store = useUserStore()
  if (to.meta.public) {
    if (to.path === '/login' && store.isLoggedIn) {
      return next('/dashboard')
    }
    return next()
  }
  if (!store.isLoggedIn) {
    return next({ path: '/login', query: { redirect: to.fullPath } })
  }
  const roles = to.meta.roles
  if (roles && roles.length && !roles.includes(store.role)) {
    return next('/dashboard')
  }
  next()
})

export default router
