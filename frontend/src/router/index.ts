import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
  },
  {
    path: '/',
    component: () => import('../components/Layout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue'),
      },
      {
        path: 'training',
        name: 'Training',
        component: () => import('../views/Training.vue'),
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('../views/Profile.vue'),
      },
      {
        path: 'assist-config',
        name: 'AssistConfig',
        component: () => import('../views/AssistConfig.vue'),
      },
      {
        path: 'report',
        name: 'Report',
        component: () => import('../views/Report.vue'),
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const userId = localStorage.getItem('userId')

  if (!userId && to.path !== '/login') {
    return '/login'
  }

  if (userId && to.path === '/login') {
    return '/dashboard'
  }

  return true
})

export default router
