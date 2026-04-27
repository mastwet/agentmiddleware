import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../components/Login.vue')
  },
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue')
      },
      {
        path: 'datasource',
        name: 'DatasourceList',
        component: () => import('../views/datasource/DatasourceList.vue')
      },
      {
        path: 'datasource/add',
        name: 'DatasourceAdd',
        component: () => import('../views/datasource/DatasourceForm.vue')
      },
      {
        path: 'datasource/edit/:id',
        name: 'DatasourceEdit',
        component: () => import('../views/datasource/DatasourceForm.vue')
      },
      {
        path: 'endpoint',
        name: 'EndpointList',
        component: () => import('../views/endpoint/EndpointList.vue')
      },
      {
        path: 'endpoint/add',
        name: 'EndpointAdd',
        component: () => import('../views/endpoint/EndpointForm.vue')
      },
      {
        path: 'endpoint/edit/:id',
        name: 'EndpointEdit',
        component: () => import('../views/endpoint/EndpointForm.vue')
      },
      {
        path: 'data/view/:endpointId',
        name: 'DataView',
        component: () => import('../views/data/DataView.vue')
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// Navigation guard for authentication
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.meta.requiresAuth && !token) {
    next('/login')
  } else if (to.path === '/login' && token) {
    next('/')
  } else {
    next()
  }
})

export default router