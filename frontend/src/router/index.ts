import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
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
  ],
})

// 路由守卫
router.beforeEach((to, _from, next) => {
  const userId = localStorage.getItem('userId')
  if (!userId && to.path !== '/login') {
    next('/login')
  } else {
    next()
  }
})

export default router
