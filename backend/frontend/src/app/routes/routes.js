import { RequestsPage } from '../../pages/requests'
import { AnalyticsPage } from '../../pages/analytics'
import { ZonesPage } from '../../pages/zones'
import { UsersPage } from '../../pages/users'
import { AuditPage } from '../../pages/audit'

export const routes = [
  { path: '/requests', label: 'Заявки', component: RequestsPage },
  { path: '/analytics', label: 'Аналитика', component: AnalyticsPage },
  { path: '/zones', label: 'Зоны', component: ZonesPage },
  { path: '/users', label: 'Пользователи', component: UsersPage, adminOnly: true },
  { path: '/audit', label: 'Аудит', component: AuditPage, adminOnly: true },
]
