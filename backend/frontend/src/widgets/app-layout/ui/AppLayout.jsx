import './AppLayout.css'
import { useState } from 'react'
import { useAuth } from '../../../entities/session'
import { roleLabels } from '../../../entities/user'

export function AppLayout({ navigation, currentPath, children }) {
  const { user, logout } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)

  return (
    <div className="app">
      <header className="app-header">
        <button className="menu-button" aria-label="Меню" aria-expanded={menuOpen}
          onClick={() => setMenuOpen(!menuOpen)}>☰</button>
        <a className="logo" href="#/requests">КД <span>Контроль доступа</span></a>
        <div className="account">
          <span><b>{user.name}</b><small>{user.email}</small></span>
          <button onClick={logout}>Выйти</button>
        </div>
      </header>
      <div className="layout">
        <aside className={menuOpen ? 'open' : ''}>
          <nav className="main-nav" aria-label="Основное меню">
            {navigation.map(item => (
              <a key={item.path} href={`#${item.path}`} onClick={() => setMenuOpen(false)}
                className={currentPath === item.path ? 'active' : ''}
                aria-current={currentPath === item.path ? 'page' : undefined}>
                {item.label}
              </a>
            ))}
          </nav>
          <div className="role">{user.roles.map(role => roleLabels[role]).join(', ')}</div>
        </aside>
        <main className="content">{children}</main>
      </div>
    </div>
  )
}
