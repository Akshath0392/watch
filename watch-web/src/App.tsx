import { useState, useEffect, useLayoutEffect } from 'react';
import Nav from './components/Nav';
import DayView from './pages/DayView';
import TeamView from './pages/TeamView';
import DigestView from './pages/DigestView';
import SettingsView from './pages/SettingsView';

type Page = 'day' | 'team' | 'digest' | 'settings';
export type Theme = 'light' | 'dark';

const VALID_PAGES: Page[] = ['day', 'team', 'digest', 'settings'];

function hashToPage(hash: string): Page {
  const p = hash.replace(/^#/, '') as Page;
  return VALID_PAGES.includes(p) ? p : 'day';
}

function todayStr() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

function getInitialTheme(): Theme {
  const saved = localStorage.getItem('watch-theme');
  if (saved === 'light' || saved === 'dark') return saved;
  return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
}

export default function App() {
  const [page, setPage] = useState<Page>(() => hashToPage(window.location.hash));
  const [theme, setTheme] = useState<Theme>(getInitialTheme);
  const date = todayStr();

  // Sync page → hash
  const navigate = (p: Page) => {
    window.location.hash = p;
    setPage(p);
  };

  // Sync hash → page (back/forward buttons)
  useEffect(() => {
    const handler = () => setPage(hashToPage(window.location.hash));
    window.addEventListener('hashchange', handler);
    return () => window.removeEventListener('hashchange', handler);
  }, []);

  useLayoutEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('watch-theme', theme);
  }, [theme]);

  const toggleTheme = () => setTheme(t => t === 'light' ? 'dark' : 'light');

  return (
    <div className="app-layout">
      <Nav current={page} onChange={navigate} theme={theme} onToggleTheme={toggleTheme} />
      <div className="app-content">
        {page === 'day'      && <DayView date={date} />}
        {page === 'team'     && <TeamView date={date} />}
        {page === 'digest'   && <DigestView date={date} />}
        {page === 'settings' && <SettingsView />}
      </div>
    </div>
  );
}
