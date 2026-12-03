import { useState, useMemo } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { teamApi } from '../api/team';
import { pulseApi } from '../api/pulse';
import { scopeApi } from '../api/scope';
import type { PulseFlag, PulseSnapshot, TeamMember, TicketProgress, TicketWatchState } from '../types';

interface Props { date: string }

function todayStr() {
  return new Date().toISOString().slice(0, 10);
}

function adjustDate(d: string, days: number): string {
  const dt = new Date(d + 'T00:00:00');
  dt.setDate(dt.getDate() + days);
  return dt.toISOString().slice(0, 10);
}

const STATE_STYLE: Record<TicketWatchState, { color: string; bg: string; border: string; label: string }> = {
  NOT_STARTED: { color: 'var(--muted2)',  bg: 'var(--surface2)',  border: 'var(--border)',  label: 'Not started' },
  IN_PROGRESS: { color: 'var(--blue)',    bg: 'var(--blue-bg)',   border: 'var(--blue)',    label: 'In progress'  },
  BLOCKED:     { color: 'var(--red)',     bg: 'var(--red-dim)',   border: 'var(--red)',     label: 'Blocked'      },
  DEV_DONE:    { color: 'var(--amber)',   bg: 'var(--amber-dim)', border: 'var(--amber)',   label: 'With QA'      },
  DONE:        { color: 'var(--green)',   bg: 'var(--green-dim)', border: 'var(--green)',   label: 'Done'         },
};

const FLAG_LABEL: Record<PulseFlag, string> = {
  NO_COMMITS_WITH_OPEN_ISSUES: 'No commits',
  BLOCKED_ISSUE_STALE:         'Blocked issue',
  PR_OPEN_LONG:                'Stale PR',
  SCOPE_NOT_SET:               'No scope',
  NO_PROGRESS_ON_SCOPE:        'No progress',
  SLIPPAGE:                    'Slippage',
  HIGH_WIP:                    'High WIP',
};

const FLAG_SEVERE = new Set<PulseFlag>(['BLOCKED_ISSUE_STALE', 'NO_PROGRESS_ON_SCOPE', 'SLIPPAGE']);

// ── Atoms ──────────────────────────────────────────────────────────────

function FlagChip({ flag }: { flag: PulseFlag }) {
  const severe = FLAG_SEVERE.has(flag);
  return (
    <span style={{
      fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.07em', textTransform: 'uppercase',
      padding: '2px 6px', borderRadius: 'var(--radius)', fontWeight: 600,
      border: `1px solid ${severe ? 'var(--red)' : 'var(--amber)'}`,
      color: severe ? 'var(--red)' : 'var(--amber)',
      background: severe ? 'var(--red-dim)' : 'var(--amber-dim)',
      marginRight: 4, marginBottom: 3, whiteSpace: 'nowrap',
    }}>
      {FLAG_LABEL[flag]}
    </span>
  );
}

function WatchChip({ state }: { state: TicketWatchState }) {
  const s = STATE_STYLE[state];
  return (
    <span style={{
      fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.07em', textTransform: 'uppercase',
      padding: '2px 7px', borderRadius: 3, fontWeight: 600, whiteSpace: 'nowrap', flexShrink: 0,
      border: `1px solid ${s.border}`, color: s.color, background: s.bg,
    }}>
      {s.label}
    </span>
  );
}

function StatPill({ label, value, color }: { label: string; value: number; color?: string }) {
  return (
    <div style={{ textAlign: 'center', minWidth: 32 }}>
      <div style={{ fontSize: 16, fontWeight: 700, fontVariantNumeric: 'tabular-nums', color: color ?? 'var(--text)', letterSpacing: '-0.02em', lineHeight: 1 }}>
        {value}
      </div>
      <div style={{ fontFamily: 'var(--mono)', fontSize: 8, letterSpacing: '0.08em', textTransform: 'uppercase', color: 'var(--muted2)', marginTop: 2 }}>
        {label}
      </div>
    </div>
  );
}

function TicketRow({ ticket }: { ticket: TicketProgress }) {
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 10, padding: '5px 0', borderBottom: '1px solid var(--border2)' }}>
      <span style={{ fontFamily: 'var(--mono)', fontSize: 10, color: 'var(--muted2)', flexShrink: 0, minWidth: 68 }}>
        {ticket.jiraKey}
      </span>
      <span style={{ flex: 1, fontSize: 12, color: 'var(--text)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
        {ticket.summary || ticket.jiraKey}
      </span>
      <WatchChip state={ticket.watchState} />
    </div>
  );
}

// ── Scope modal ─────────────────────────────────────────────────────────

interface ScopeModalTarget { memberId: string; name: string; currentKeys: string[] }

function ScopeModal({ target, date, onClose, onSaved }: {
  target: ScopeModalTarget; date: string; onClose: () => void; onSaved: () => void;
}) {
  const [keys, setKeys] = useState(target.currentKeys.join('\n'));
  const [file, setFile] = useState<File | null>(null);
  const [saving, setSaving] = useState(false);
  const [err, setErr] = useState('');

  async function handleSave() {
    setSaving(true);
    setErr('');
    try {
      if (file) {
        await scopeApi.uploadScope(date, file);
      } else {
        const parsed = keys.split(/[\n,]+/).map(k => k.trim()).filter(Boolean);
        await scopeApi.updateMemberScope(date, target.memberId, parsed);
      }
      onSaved();
      onClose();
    } catch (e: unknown) {
      setErr(e instanceof Error ? e.message : 'Save failed');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="modal-overlay" onClick={e => e.target === e.currentTarget && onClose()}>
      <div className="modal">
        <div className="modal-head">
          <span className="modal-title">Set scope · {target.name}</span>
          <button onClick={onClose} style={{ background: 'none', border: 'none', color: 'var(--muted2)', fontSize: 18, cursor: 'pointer', lineHeight: 1, padding: 0 }}>×</button>
        </div>
        <div className="modal-body">
          <div style={{ padding: '12px 20px', borderBottom: '1px solid var(--border2)' }}>
            <div style={{ fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.08em', textTransform: 'uppercase', color: 'var(--muted)', marginBottom: 6 }}>
              Jira keys — one per line or comma-separated
            </div>
            <textarea
              value={keys}
              onChange={e => setKeys(e.target.value)}
              rows={5}
              style={{ width: '100%', resize: 'vertical', fontFamily: 'var(--mono)', fontSize: 11, letterSpacing: '0.03em' }}
              placeholder={'ENG-10\nENG-11, ENG-12'}
              autoFocus
            />
          </div>
          <div style={{ padding: '12px 20px' }}>
            <div style={{ fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.08em', textTransform: 'uppercase', color: 'var(--muted)', marginBottom: 6 }}>
              Or upload CSV / JSON for entire team
            </div>
            <input type="file" accept=".csv,.json" onChange={e => setFile(e.target.files?.[0] ?? null)} style={{ fontSize: 12 }} />
            {file && (
              <div style={{ fontFamily: 'var(--mono)', fontSize: 10, color: 'var(--blue)', marginTop: 4 }}>
                {file.name} — will replace scope for all team members
              </div>
            )}
          </div>
          {err && <div className="error-box" style={{ margin: '0 20px 12px' }}>{err}</div>}
        </div>
        <div className="modal-foot">
          <button className="btn" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" onClick={handleSave} disabled={saving}>
            {saving ? 'Saving…' : 'Save scope'}
          </button>
        </div>
      </div>
    </div>
  );
}

// ── Member card ─────────────────────────────────────────────────────────

function MemberCard({ snap, member, onAddTickets }: {
  snap: PulseSnapshot; member?: TeamMember; onAddTickets: () => void;
}) {
  const name = member?.name ?? snap.memberId;
  const hasFlags = snap.flags.length > 0;
  const scopeSet = !snap.flags.includes('SCOPE_NOT_SET');
  const tickets = snap.scopeTickets ?? [];
  const { scopePlanned, scopeCompleted, scopeDevDone, scopeSlipped } = snap;

  return (
    <div style={{ background: 'var(--surface)', border: '1px solid var(--border)', borderRadius: 'var(--radius)', marginBottom: 12, overflow: 'hidden' }}>
      {/* Header: name + flags + stats */}
      <div style={{ padding: '12px 16px', borderBottom: '1px solid var(--border2)', display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: 16 }}>
        <div style={{ flex: 1, minWidth: 0 }}>
          <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--text)', marginBottom: hasFlags ? 5 : 0 }}>
            {name}
          </div>
          {hasFlags && (
            <div style={{ display: 'flex', flexWrap: 'wrap' }}>
              {snap.flags.map(f => <FlagChip key={f} flag={f} />)}
            </div>
          )}
        </div>
        <div style={{ display: 'flex', gap: 20, flexShrink: 0 }}>
          <StatPill label="Open"    value={snap.openIssues} />
          <StatPill label="Active"  value={snap.inProgressIssues} color={snap.inProgressIssues > 3 ? 'var(--red)' : snap.inProgressIssues > 0 ? 'var(--blue)' : undefined} />
          <StatPill label="Commits" value={snap.commitsToday} color={snap.commitsToday > 0 ? 'var(--green)' : undefined} />
          <StatPill label="PRs"     value={snap.prsOpen} />
        </div>
      </div>

      {/* Scope section */}
      <div style={{ padding: '10px 16px' }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 6 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <span style={{ fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.1em', textTransform: 'uppercase', color: 'var(--muted)' }}>
              Scope
            </span>
            {scopeSet && scopePlanned > 0 && (
              <span style={{ fontFamily: 'var(--mono)', fontSize: 9, color: 'var(--muted2)', letterSpacing: '0.03em' }}>
                {scopeCompleted + scopeDevDone}/{scopePlanned} done
                {scopeDevDone > 0 ? ` · ${scopeDevDone} with QA` : ''}
              </span>
            )}
          </div>
          <button
            onClick={onAddTickets}
            style={{ background: 'none', border: 'none', color: 'var(--blue)', fontFamily: 'var(--mono)', fontSize: 10, letterSpacing: '0.03em', cursor: 'pointer', padding: 0 }}
          >
            {scopeSet && scopePlanned > 0 ? 'Edit' : '+ Add tickets'}
          </button>
        </div>

        {!scopeSet && (
          <div style={{ fontFamily: 'var(--mono)', fontSize: 10, color: 'var(--muted2)', letterSpacing: '0.03em', padding: '2px 0 4px' }}>
            No scope set for today
          </div>
        )}

        {tickets.map(t => <TicketRow key={t.jiraKey} ticket={t} />)}

        {scopeSlipped > 0 && (
          <div style={{ marginTop: 7, display: 'flex', alignItems: 'center', gap: 5, fontFamily: 'var(--mono)', fontSize: 10, color: 'var(--amber)', letterSpacing: '0.03em' }}>
            ⚠ {scopeSlipped} ticket{scopeSlipped > 1 ? 's' : ''} slipped from yesterday
          </div>
        )}
      </div>
    </div>
  );
}

// ── Main view ───────────────────────────────────────────────────────────

export default function TeamView({ date: initialDate }: Props) {
  const qc = useQueryClient();
  const [viewDate, setViewDate] = useState(initialDate);
  const [scopeModal, setScopeModal] = useState<ScopeModalTarget | null>(null);

  const { data: members } = useQuery({ queryKey: ['team'], queryFn: teamApi.getMembers });
  const { data: pulse, isLoading } = useQuery({
    queryKey: ['pulse', viewDate],
    queryFn: () => pulseApi.getPulse(viewDate),
  });

  const refresh = useMutation({
    mutationFn: () => pulseApi.refresh(viewDate),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['pulse', viewDate] }),
  });

  const byId = Object.fromEntries((members ?? []).map(m => [m.id, m]));

  const signals = useMemo<[PulseFlag, number][]>(() => {
    const counts: Partial<Record<PulseFlag, number>> = {};
    for (const s of pulse?.snapshots ?? []) {
      for (const f of s.flags) counts[f] = (counts[f] ?? 0) + 1;
    }
    return (Object.entries(counts) as [PulseFlag, number][]).filter(([, n]) => n > 0);
  }, [pulse]);

  function openScopeModal(snap: PulseSnapshot) {
    setScopeModal({
      memberId: snap.memberId,
      name: byId[snap.memberId]?.name ?? snap.memberId,
      currentKeys: (snap.scopeTickets ?? []).map(t => t.jiraKey),
    });
  }

  function handleScopesSaved() {
    refresh.mutate();
  }

  const isToday = viewDate === todayStr();

  return (
    <div className="page">
      {/* Header */}
      <div className="page-head">
        <div>
          <div style={{ fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.12em', textTransform: 'uppercase', color: 'var(--muted)', marginBottom: 5 }}>
            Team Pulse
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
            <button onClick={() => setViewDate(d => adjustDate(d, -1))} className="btn" style={{ padding: '3px 9px', fontSize: 13 }}>◀</button>
            <span className="page-title" style={{ fontVariantNumeric: 'tabular-nums' }}>{viewDate}</span>
            <button onClick={() => setViewDate(d => adjustDate(d, +1))} className="btn" style={{ padding: '3px 9px', fontSize: 13 }}>▶</button>
            {!isToday && (
              <button onClick={() => setViewDate(todayStr())} className="btn" style={{ fontSize: 10, padding: '4px 9px' }}>Today</button>
            )}
          </div>
        </div>
        <button className="btn" onClick={() => refresh.mutate()} disabled={refresh.isPending}>
          {refresh.isPending ? 'Refreshing…' : 'Refresh'}
        </button>
      </div>

      {/* Signals panel */}
      {signals.length > 0 && (
        <div style={{
          background: 'var(--amber-dim)', border: '1px solid var(--amber)', borderRadius: 'var(--radius)',
          padding: '9px 14px', marginBottom: 16, display: 'flex', flexWrap: 'wrap', gap: 12, alignItems: 'center',
        }}>
          <span style={{ fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.1em', textTransform: 'uppercase', color: 'var(--amber)', fontWeight: 700 }}>
            Signals
          </span>
          {signals.map(([flag, count]) => (
            <span key={flag} style={{ fontSize: 11, color: 'var(--muted)', display: 'flex', alignItems: 'center', gap: 4 }}>
              <span style={{ fontWeight: 700, fontVariantNumeric: 'tabular-nums', color: FLAG_SEVERE.has(flag) ? 'var(--red)' : 'var(--amber)' }}>
                {count}×
              </span>
              {FLAG_LABEL[flag]}
            </span>
          ))}
        </div>
      )}

      {/* Loading / empty */}
      {isLoading && (
        <div style={{ fontFamily: 'var(--mono)', fontSize: 10, color: 'var(--muted)', letterSpacing: '0.06em', padding: '20px 0' }}>
          Loading pulse…
        </div>
      )}
      {!isLoading && (pulse?.snapshots ?? []).length === 0 && (
        <div style={{ fontFamily: 'var(--mono)', fontSize: 10, color: 'var(--muted2)', letterSpacing: '0.04em', padding: '20px 0' }}>
          No data — click Refresh to fetch team stats
        </div>
      )}

      {/* Member cards */}
      {pulse?.snapshots.map(s => (
        <MemberCard
          key={s.memberId}
          snap={s}
          member={byId[s.memberId]}
          onAddTickets={() => openScopeModal(s)}
        />
      ))}

      {/* Scope modal */}
      {scopeModal && (
        <ScopeModal
          target={scopeModal}
          date={viewDate}
          onClose={() => setScopeModal(null)}
          onSaved={handleScopesSaved}
        />
      )}
    </div>
  );
}
