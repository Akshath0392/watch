import type { Theme } from '../App';

type Page = 'day' | 'team' | 'digest' | 'settings';

interface Props {
  current: Page;
  onChange: (page: Page) => void;
  theme: Theme;
  onToggleTheme: () => void;
}

const links: { id: Page; label: string; icon: string }[] = [
  { id: 'day',      label: 'Day',    icon: '◫' },
  { id: 'team',     label: 'Team',   icon: '◈' },
  { id: 'digest',   label: 'Digest', icon: '◉' },
  { id: 'settings', label: 'Config', icon: '⊙' },
];

export default function Nav({ current, onChange, theme, onToggleTheme }: Props) {
  return (
    <nav style={{
      width: 'var(--sidebar-w)',
      flexShrink: 0,
      background: 'var(--surface)',
      borderRight: '1px solid var(--border)',
      display: 'flex',
      flexDirection: 'column',
      height: '100vh',
      position: 'sticky',
      top: 0,
      zIndex: 10,
    }}>

      {/* Logo */}
      <div style={{
        padding: '22px 20px 18px',
        borderBottom: '1px solid var(--border2)',
      }}>
        <div style={{
          fontFamily: 'var(--mono)',
          fontSize: 12,
          fontWeight: 700,
          letterSpacing: '0.14em',
          textTransform: 'uppercase',
          color: 'var(--amber)',
          marginBottom: 3,
        }}>
          Watch
        </div>
        <div style={{ fontSize: 10, color: 'var(--muted2)', letterSpacing: '0.02em' }}>
          Manager Daily OS
        </div>
      </div>

      {/* Nav links */}
      <div style={{ padding: '10px 10px', flex: 1 }}>
        {links.map(l => {
          const isActive = current === l.id;
          return (
            <button
              key={l.id}
              onClick={() => onChange(l.id)}
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: 10,
                width: '100%',
                padding: '8px 10px',
                marginBottom: 2,
                borderRadius: 'var(--radius)',
                border: 'none',
                background: isActive ? 'var(--blue-bg)' : 'transparent',
                color: isActive ? 'var(--blue)' : 'var(--muted)',
                fontFamily: 'var(--sans)',
                fontSize: 13,
                fontWeight: isActive ? 600 : 400,
                cursor: 'pointer',
                textAlign: 'left',
                transition: 'all 0.1s',
              }}
            >
              <span style={{ fontSize: 14, width: 18, flexShrink: 0, textAlign: 'center' }}>
                {l.icon}
              </span>
              {l.label}
            </button>
          );
        })}
      </div>

      {/* Footer: theme toggle */}
      <div style={{
        padding: '14px 16px',
        borderTop: '1px solid var(--border2)',
      }}>
        <button
          onClick={onToggleTheme}
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 8,
            width: '100%',
            padding: '7px 10px',
            border: '1px solid var(--border)',
            borderRadius: 'var(--radius)',
            background: 'transparent',
            color: 'var(--muted)',
            fontFamily: 'var(--mono)',
            fontSize: 9,
            letterSpacing: '0.08em',
            textTransform: 'uppercase',
            cursor: 'pointer',
            transition: 'border-color 0.1s, color 0.1s',
          }}
          onMouseEnter={e => {
            (e.currentTarget as HTMLButtonElement).style.borderColor = 'var(--blue)';
            (e.currentTarget as HTMLButtonElement).style.color = 'var(--blue)';
          }}
          onMouseLeave={e => {
            (e.currentTarget as HTMLButtonElement).style.borderColor = 'var(--border)';
            (e.currentTarget as HTMLButtonElement).style.color = 'var(--muted)';
          }}
        >
          <span style={{ fontSize: 13 }}>{theme === 'light' ? '☽' : '☀'}</span>
          <span>{theme === 'light' ? 'Dark mode' : 'Light mode'}</span>
        </button>
      </div>
    </nav>
  );
}
