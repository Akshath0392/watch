import React from 'react';

type Page = 'day' | 'team' | 'digest' | 'settings';

interface Props {
  current: Page;
  onChange: (page: Page) => void;
}

const links: { id: Page; label: string }[] = [
  { id: 'day', label: 'Day' },
  { id: 'team', label: 'Team Pulse' },
  { id: 'digest', label: 'EOD Digest' },
  { id: 'settings', label: 'Settings' },
];

export default function Nav({ current, onChange }: Props) {
  return (
    <nav style={{
      display: 'flex',
      alignItems: 'center',
      gap: 4,
      padding: '0 24px',
      height: 52,
      borderBottom: '1px solid var(--border)',
      background: 'var(--surface)',
      position: 'sticky',
      top: 0,
      zIndex: 10,
    }}>
      <span style={{ fontWeight: 700, fontSize: 15, color: 'var(--accent)', marginRight: 24 }}>
        Watch
      </span>
      {links.map(l => (
        <button
          key={l.id}
          onClick={() => onChange(l.id)}
          style={{
            background: 'none',
            border: 'none',
            padding: '6px 12px',
            borderRadius: 'var(--radius)',
            color: current === l.id ? 'var(--text)' : 'var(--text-muted)',
            fontWeight: current === l.id ? 600 : 400,
            fontSize: 13,
            background: current === l.id ? 'var(--accent-dim)' : 'transparent',
          }}
        >
          {l.label}
        </button>
      ))}
    </nav>
  );
}
