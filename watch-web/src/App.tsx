import { useState, useLayoutEffect } from 'react';
import Nav from './components/Nav';
import DayView from './pages/DayView';
import TeamView from './pages/TeamView';
import DigestView from './pages/DigestView';
import SettingsView from './pages/SettingsView';

type Page = 'day' | 'team' | 'digest' | 'settings';
export type Theme = 'light' | 'dark';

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
  const [page, setPage] = useState<Page>('day');
  const [theme, setTheme] = useState<Theme>(getInitialTheme);
  const date = todayStr();

  useLayoutEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('watch-theme', theme);
  }, [theme]);

  const toggleTheme = () => setTheme(t => t === 'light' ? 'dark' : 'light');

  return (
    <div className="app-layout">
      <Nav current={page} onChange={setPage} theme={theme} onToggleTheme={toggleTheme} />
      <div className="app-content">
        {page === 'day'      && <DayView date={date} />}
        {page === 'team'     && <TeamView date={date} />}
        {page === 'digest'   && <DigestView date={date} />}
        {page === 'settings' && <SettingsView />}
      </div>
    </div>
  );
}
