import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../store/auth'
import MainLayout from '../components/MainLayout.vue'
import Login from '../views/Login.vue'
import Dashboard from '../views/Dashboard.vue'
import EmployeeList from '../views/employee/EmployeeList.vue'
import DepartmentList from '../views/department/DepartmentList.vue'
import AttendanceList from '../views/attendance/AttendanceList.vue'
import LeaveApproval from '../views/attendance/LeaveApproval.vue'
import PerformanceList from '../views/performance/PerformanceList.vue'
import TrainingList from '../views/training/TrainingList.vue'
import AlertList from '../views/alert/AlertList.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: Login },
    {
      path: '/',
      component: MainLayout,
      redirect: '/dashboard',
      children: [
        { path: 'dashboard', component: Dashboard, meta: { title: '实时事件总览' } },
        { path: 'employees', component: EmployeeList, meta: { title: '员工管理' } },
        { path: 'departments', component: DepartmentList, meta: { title: '部门管理' } },
        { path: 'attendance', component: AttendanceList, meta: { title: '考勤管理' } },
        { path: 'leave', component: LeaveApproval, meta: { title: '请假审批' } },
        { path: 'performance', component: PerformanceList, meta: { title: '绩效管理' } },
        { path: 'training', component: TrainingList, meta: { title: '培训管理' } },
        { path: 'alerts', component: AlertList, meta: { title: '预警中心' } }
      ]
    }
  ]
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.path !== '/login' && !auth.token) {
    return '/login'
  }
  if (to.path === '/login' && auth.token) {
    return '/dashboard'
  }
  return true
})

export default router
