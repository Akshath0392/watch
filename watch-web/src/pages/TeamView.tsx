import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { teamApi } from '../api/team';
import { pulseApi } from '../api/pulse';
import type { PulseFlag, PulseSnapshot, TeamMember } from '../types';

interface Props { date: string }

const FLAG_LABEL: Record<PulseFlag, string> = {
  NO_COMMITS_WITH_OPEN_ISSUES: 'No commits',
  BLOCKED_ISSUE_STALE:         'Blocked issue',
  PR_OPEN_LONG:                'Stale PR',
};

function StatCell({ label, value, color }: { label: string; value: number; color?: string }) {
  return (
    <div style={{ textAlign: 'center' }}>
      <div style={{ fontSize: 20, fontWeight: 700, fontVariantNumeric: 'tabular-nums', color: color ?? 'var(--text)', letterSpacing: '-0.02em', lineHeight: 1 }}>
        {value}
      </div>
      <div style={{ fontFamily: 'var(--mono)', fontSize: 8, letterSpacing: '0.1em', textTransform: 'uppercase', color: 'var(--muted2)', marginTop: 3 }}>
        {label}
      </div>
    </div>
  );
}

function SnapshotRow({ snap, member }: { snap: PulseSnapshot; member?: TeamMember }) {
  const hasFlags = snap.flags.length > 0;
  return (
    <div style={{ padding: '12px 20px', borderBottom: '1px solid var(--border2)', display: 'flex', gap: 16, alignItems: 'flex-start' }}>
      <div style={{ width: 140, flexShrink: 0 }}>
        <div style={{ fontSize: 13, fontWeight: 600, color: hasFlags ? 'var(--amber)' : 'var(--text)', marginBottom: 5 }}>
          {member?.name ?? snap.memberId}
        </div>
        {snap.flags.map(f => (
          <div key={f} style={{
            display: 'inline-block',
            fontFamily: 'var(--mono)',
            fontSize: 8,
            letterSpacing: '0.08em',
            textTransform: 'uppercase',
            padding: '2px 5px',
            border: '1px solid var(--red)',
            color: 'var(--red)',
            borderRadius: 'var(--radius)',
            marginRight: 4,
            marginBottom: 3,
          }}>
            {FLAG_LABEL[f]}
          </div>
        ))}
      </div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 10, flex: 1 }}>
        <StatCell label="Open"     value={snap.openIssues} />
        <StatCell label="Active"   value={snap.inProgressIssues} color={snap.inProgressIssues > 0 ? 'var(--amber)' : undefined} />
        <StatCell label="Commits"  value={snap.commitsToday} color={snap.commitsToday > 0 ? 'var(--green)' : undefined} />
        <StatCell label="PRs"      value={snap.prsOpen} />
      </div>
    </div>
  );
}

export default function TeamView({ date }: Props) {
  const qc = useQueryClient();
  const { data: members } = useQuery({ queryKey: ['team'], queryFn: teamApi.getMembers });
  const { data: pulse, isLoading } = useQuery({ queryKey: ['pulse', date], queryFn: () => pulseApi.getPulse(date) });

  const refresh = useMutation({
    mutationFn: () => pulseApi.refresh(date),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['pulse', date] }),
  });

  const [addName, setAddName] = useState('');
  const addMember = useMutation({
    mutationFn: (name: string) => teamApi.addMember({ name }),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['team'] }); setAddName(''); },
  });
  const removeMember = useMutation({
    mutationFn: (id: string) => teamApi.deleteMember(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['team'] }),
  });

  const byId = Object.fromEntries((members ?? []).map(m => [m.id, m]));

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <div style={{ fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.12em', textTransform: 'uppercase', color: 'var(--muted)', marginBottom: 3 }}>
            Team Pulse
          </div>
          <div className="page-title">{date}</div>
        </div>
        <button className="btn" onClick={() => refresh.mutate()} disabled={refresh.isPending}>
          {refresh.isPending ? 'Refreshing…' : 'Refresh'}
        </button>
      </div>

      {/* Pulse snapshots */}
      <div className="section-row">
        <div className="slabel">Members</div>
        {isLoading && <div style={{ padding: '16px 20px', fontFamily: 'var(--mono)', fontSize: 10, color: 'var(--muted)' }}>Loading pulse…</div>}
        {pulse && pulse.snapshots.length === 0 && (
          <div style={{ padding: '16px 20px', fontFamily: 'var(--mono)', fontSize: 10, color: 'var(--muted2)', letterSpacing: '0.04em' }}>
            No data — click Refresh to fetch team stats
          </div>
        )}
        {pulse?.snapshots.map(s => (
          <SnapshotRow key={s.memberId} snap={s} member={byId[s.memberId]} />
        ))}
      </div>

      {/* Roster */}
      <div className="section-row">
        <div className="slabel">Roster</div>
        {(members ?? []).map(m => (
          <div key={m.id} style={{ display: 'flex', alignItems: 'center', padding: '8px 20px', borderBottom: '1px solid var(--border2)', gap: 10 }}>
            <div style={{ width: 3, height: 24, background: 'var(--border)', borderRadius: 1 }} />
            <span style={{ flex: 1, fontSize: 12, color: 'var(--text)', marginLeft: 10 }}>{m.name}</span>
            {m.jiraAccountId && <span style={{ fontFamily: 'var(--mono)', fontSize: 8, color: 'var(--green)', letterSpacing: '0.08em' }}>JIRA</span>}
            {m.githubUsername && <span style={{ fontFamily: 'var(--mono)', fontSize: 8, color: 'var(--muted)', letterSpacing: '0.08em' }}>GH</span>}
            {m.bitbucketUsername && <span style={{ fontFamily: 'var(--mono)', fontSize: 8, color: 'var(--muted)', letterSpacing: '0.08em' }}>BB</span>}
            <button onClick={() => removeMember.mutate(m.id)} style={{ background: 'none', border: 'none', color: 'var(--muted2)', fontSize: 14, cursor: 'pointer', padding: 0, lineHeight: 1 }}>×</button>
          </div>
        ))}
        <form onSubmit={e => { e.preventDefault(); if (addName.trim()) addMember.mutate(addName.trim()); }} style={{ display: 'flex', gap: 8, padding: '12px 20px' }}>
          <input value={addName} onChange={e => setAddName(e.target.value)} placeholder="Name" style={{ flex: 1 }} />
          <button type="submit" className="btn btn-primary" disabled={addMember.isPending}>Add</button>
        </form>
      </div>
    </div>
  );
}
