import { useEffect } from 'react';
import { NavLink } from 'react-router-dom';
import type { ReactNode } from 'react';
import { useAppStore } from '../store/useAppStore';

const links = [
  ['/', 'Home'],
  ['/cart', 'Cart'],
  ['/checkout', 'Checkout'],
  ['/orders', 'Orders'],
] as const;

export function AppShell({ children }: { children: ReactNode }) {
  const { token, email, theme, setTheme } = useAppStore();

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
  }, [theme]);

  return (
    <div className="app-root">
      <header className="topbar">
        <div className="brand">
          <span className="brand-mark">EC</span>
          <div>
            <h1>Ecommerce</h1>
            <p>React storefront powered by local Java microservices</p>
          </div>
        </div>
        <div className="topbar-right">
          <button
            type="button"
            className="theme-toggle"
            onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}
            aria-label="Toggle dark mode"
            title={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
          >
            {theme === 'dark' ? 'Light' : 'Dark'}
          </button>
          <div className="session-pill">{token ? `Signed in: ${email}` : 'Guest mode'}</div>
          <NavLink to={token ? '/profile' : '/auth'} className="profile-icon-link" aria-label={token ? 'Open profile' : 'Open login'}>
            <span className="profile-icon-avatar">{token ? String(email || 'U').slice(0, 1).toUpperCase() : 'U'}</span>
            {token ? <span className="profile-online-dot" /> : null}
          </NavLink>
        </div>
      </header>

      <nav className="main-nav">
        {links.map(([to, label]) => (
          <NavLink key={to} to={to} end={to === '/'} className={({ isActive }) => (isActive ? 'active' : '')}>
            {label}
          </NavLink>
        ))}
      </nav>

      <main className="content">{children}</main>
    </div>
  );
}
