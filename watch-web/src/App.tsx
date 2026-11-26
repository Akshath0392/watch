import React, { useState } from 'react';
import Nav from './components/Nav';
import DayView from './pages/DayView';
import TeamView from './pages/TeamView';
import DigestView from './pages/DigestView';
import SettingsView from './pages/SettingsView';

type Page = 'day' | 'team' | 'digest' | 'settings';

function todayStr() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

export default function App() {
  const [page, setPage] = useState<Page>('day');
  const date = todayStr();

  return (
    <>
      <Nav current={page} onChange={setPage} />
      {page === 'day'      && <DayView date={date} />}
      {page === 'team'     && <TeamView date={date} />}
      {page === 'digest'   && <DigestView date={date} />}
      {page === 'settings' && <SettingsView />}
    </>
  );
}
