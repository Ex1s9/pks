import { useAuth } from '../entities/session'
import { LoginPage } from '../pages/login'
import { PasswordChangePage } from '../pages/password-change'
import { AppLayout } from '../widgets/app-layout'
import { navigate, useRoute } from '../shared/lib/navigation'
import { ErrorBoundary, Loading } from '../shared/ui'
import { routes } from './routes/routes'

export default function App() {
  const auth = useAuth()
  const location = useRoute()
  if (auth.loading) return <Loading />
  if (!auth.user) return <LoginPage />
  if (auth.user.passwordChangeRequired) return <PasswordChangePage />

  const navigation = routes.filter(route => !route.adminOnly || auth.isAdmin)
  const route = navigation.find(item => item.path === location.path)
  const Page = route?.component

  return (
    <AppLayout navigation={navigation} currentPath={location.path}>
      <ErrorBoundary key={location.path} onReset={() => navigate('/requests')}>
        {Page ? <Page /> : (
          <section className="empty-state">
            <h1>Страница недоступна</h1>
            <a href="#/requests">Перейти к заявкам</a>
          </section>
        )}
      </ErrorBoundary>
    </AppLayout>
  )
}
