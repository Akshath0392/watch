import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { teamApi } from '../api/team';
import { pulseApi } from '../api/pulse';
import type { PulseFlag, PulseSnapshot, TeamMember } from '../types';

interface Props { date: string }

const flagLabel: Record<PulseFlag, string> = {
  NO_COMMITS_WITH_OPEN_ISSUES: 'No commits',
  BLOCKED_ISSUE_STALE: 'Blocked',
  PR_OPEN_LONG: 'PR stale',
};

function SnapshotRow({ snapshot, member }: { snapshot: PulseSnapshot; member?: TeamMember }) {
  return (
    <div className="card" style={{ display: 'grid', gridTemplateColumns: '160px 1fr', gap: 16, alignItems: 'start' }}>
      <div>
        <div style={{ fontWeight: 600 }}>{member?.name ?? snapshot.memberId}</div>
        {snapshot.flags.map(f => (
          <span key={f} className="badge badge-blocked" style={{ marginRight: 4, marginTop: 4 }}>{flagLabel[f]}</span>
        ))}
      </div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 8 }}>
        {[
          { label: 'Open', value: snapshot.openIssues },
          { label: 'In progress', value: snapshot.inProgressIssues },
          { label: 'Commits', value: snapshot.commitsToday },
          { label: 'PRs open', value: snapshot.prsOpen },
        ].map(m => (
          <div key={m.label} style={{ textAlign: 'center' }}>
            <div style={{ fontSize: 20, fontWeight: 700, fontVariantNumeric: 'tabular-nums' }}>{m.value}</div>
            <div className="muted" style={{ fontSize: 11 }}>{m.label}</div>
          </div>
        ))}
        {snapshot.blockers.length > 0 && (
          <div style={{ gridColumn: '1/-1', marginTop: 4 }}>
            <div className="muted" style={{ fontSize: 11, marginBottom: 4 }}>Blockers</div>
            {snapshot.blockers.map((b, i) => <div key={i} style={{ fontSize: 12, color: 'var(--danger)' }}>• {b}</div>)}
          </div>
        )}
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
  const deleteMember = useMutation({
    mutationFn: (id: string) => teamApi.deleteMember(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['team'] }),
  });

  const memberById = Object.fromEntries((members ?? []).map(m => [m.id, m]));

  return (
    <div style={{ padding: 24, maxWidth: 800, margin: '0 auto' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
        <h2 style={{ margin: 0, fontSize: 18, fontWeight: 700 }}>Team Pulse — {date}</h2>
        <button className="btn" onClick={() => refresh.mutate()} disabled={refresh.isPending}>
          {refresh.isPending ? 'Refreshing…' : 'Refresh'}
        </button>
      </div>

      {isLoading && <div className="muted">Loading pulse…</div>}
      {pulse && pulse.snapshots.length === 0 && <div className="muted">No data yet. Click Refresh to fetch.</div>}
      {pulse && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10, marginBottom: 32 }}>
          {pulse.snapshots.map(s => (
            <SnapshotRow key={s.memberId} snapshot={s} member={memberById[s.memberId]} />
          ))}
        </div>
      )}

      <div style={{ borderTop: '1px solid var(--border)', paddingTop: 24 }}>
        <div style={{ fontSize: 11, fontWeight: 600, letterSpacing: '0.08em', textTransform: 'uppercase', color: 'var(--text-muted)', marginBottom: 12 }}>
          Members
        </div>
        <form onSubmit={e => { e.preventDefault(); if (addName.trim()) addMember.mutate(addName.trim()); }} style={{ display: 'flex', gap: 8, marginBottom: 12 }}>
          <input value={addName} onChange={e => setAddName(e.target.value)} placeholder="Name" style={{ flex: 1 }} />
          <button type="submit" className="btn btn-primary" disabled={addMember.isPending}>Add</button>
        </form>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
          {(members ?? []).map(m => (
            <div key={m.id} className="card" style={{ display: 'flex', alignItems: 'center', padding: '8px 14px' }}>
              <span style={{ flex: 1, fontWeight: 500 }}>{m.name}</span>
              {m.jiraAccountId && <span className="muted" style={{ fontSize: 12, marginRight: 12 }}>Jira ✓</span>}
              {(m.githubUsername || m.bitbucketUsername) && <span className="muted" style={{ fontSize: 12, marginRight: 12 }}>Git ✓</span>}
              <button onClick={() => deleteMember.mutate(m.id)} style={{ background: 'none', border: 'none', color: 'var(--text-muted)', fontSize: 16, cursor: 'pointer' }}>×</button>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
