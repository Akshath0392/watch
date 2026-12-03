import { useState, useEffect } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { configApi } from '../api/config';
import { teamApi } from '../api/team';
import type { WatchConfig, TeamMember } from '../types';

// ── Config sections ────────────────────────────────────────

type ArrayKey = 'githubRepos' | 'bitbucketRepos';
const ARRAY_KEYS: ArrayKey[] = ['githubRepos', 'bitbucketRepos'];

type Field = {
  key: keyof WatchConfig;
  label: string;
  placeholder?: string;
  secret?: boolean;
  multiline?: boolean;
  hint?: string;
};
type Section = { title: string; fields: Field[] };

const SECTIONS: Section[] = [
  {
    title: 'Jira',
    fields: [
      { key: 'jiraUrl',    label: 'Base URL',      placeholder: 'https://your-org.atlassian.net' },
      { key: 'jiraEmail',  label: 'Account Email', placeholder: 'you@company.com' },
      { key: 'jiraApiKey', label: 'API Key',        secret: true },
      {
        key: 'jiraJql', label: 'Base JQL',
        placeholder: 'project = ENG AND sprint in openSprints()',
        multiline: true,
        hint: 'Assignee is scoped automatically per member. Leave blank to default to open sprints.',
      },
    ],
  },
  {
    title: 'GitHub',
    fields: [
      { key: 'githubOrg',   label: 'Org / Owner' },
      { key: 'githubPat',   label: 'Personal Access Token', secret: true },
      { key: 'githubRepos', label: 'Repos', placeholder: 'repo1, repo2', hint: 'Comma-separated. Omit org prefix if same as above.' },
    ],
  },
  {
    title: 'Bitbucket',
    fields: [
      { key: 'bitbucketWorkspace',   label: 'Workspace' },
      { key: 'bitbucketAppPassword', label: 'App Password', secret: true },
      { key: 'bitbucketRepos',       label: 'Repos', placeholder: 'repo1, repo2', hint: 'Comma-separated repo slugs.' },
    ],
  },
  {
    title: 'Google Calendar',
    fields: [
      { key: 'googleClientId',     label: 'Client ID' },
      { key: 'googleClientSecret', label: 'Client Secret', secret: true },
      { key: 'googleRefreshToken', label: 'Refresh Token',  secret: true },
    ],
  },
  {
    title: 'Slack',
    fields: [
      { key: 'slackWebhookUrl', label: 'Incoming Webhook URL', secret: true },
      { key: 'digestChannel',   label: 'Channel', placeholder: '#engineering' },
    ],
  },
  {
    title: 'Anthropic',
    fields: [
      { key: 'anthropicApiKey', label: 'API Key', secret: true },
    ],
  },
];

function displayValue(form: Partial<WatchConfig>, key: keyof WatchConfig): string {
  const v = form[key];
  if (Array.isArray(v)) return v.join(', ');
  return (v as string | undefined) ?? '';
}

function parseValue(key: keyof WatchConfig, raw: string): string | string[] {
  if ((ARRAY_KEYS as string[]).includes(key)) {
    return raw.split(',').map(s => s.trim()).filter(Boolean);
  }
  return raw;
}

// ── Shared field row (integrations) ───────────────────────

function FieldRow({
  label, value, placeholder, secret, multiline, hint, onChange,
}: {
  label: string; value: string; placeholder?: string;
  secret?: boolean; multiline?: boolean; hint?: string;
  onChange: (v: string) => void;
}) {
  return (
    <div style={{ padding: '10px 20px', borderBottom: '1px solid var(--border2)' }}>
      <div style={{ display: 'flex', alignItems: multiline ? 'flex-start' : 'center', gap: 16 }}>
        <label style={{
          fontFamily: 'var(--mono)', fontSize: 10, letterSpacing: '0.07em',
          textTransform: 'uppercase', color: 'var(--muted)',
          width: 140, flexShrink: 0, paddingTop: multiline ? 7 : 0,
        }}>
          {label}
        </label>
        {multiline ? (
          <textarea
            value={value}
            placeholder={placeholder ?? ''}
            onChange={e => onChange(e.target.value)}
            rows={2}
            style={{ flex: 1, fontSize: 12, resize: 'vertical', fontFamily: 'var(--mono)', color: 'var(--text)' }}
          />
        ) : (
          <input
            type={secret ? 'password' : 'text'}
            value={value}
            placeholder={placeholder ?? ''}
            onChange={e => onChange(e.target.value)}
            style={{ flex: 1, fontSize: 12, color: 'var(--text)' }}
          />
        )}
      </div>
      {hint && (
        <div style={{ marginTop: 4, marginLeft: 156, fontSize: 11, color: 'var(--muted2)', lineHeight: 1.5 }}>
          {hint}
        </div>
      )}
    </div>
  );
}

// ── Member modal (add & edit) ──────────────────────────────

type MemberDraft = {
  name: string; email: string; jiraAccountId: string;
  githubUsername: string; bitbucketUsername: string; slackId: string;
};

const MEMBER_FIELDS: { key: keyof MemberDraft; label: string; placeholder?: string; required?: boolean }[] = [
  { key: 'name',              label: 'Name',            placeholder: 'Jane Smith',          required: true },
  { key: 'email',             label: 'Email',           placeholder: 'jane@company.com' },
  { key: 'jiraAccountId',     label: 'Jira Account ID', placeholder: '5a1b2c3d4e5f…' },
  { key: 'githubUsername',    label: 'GitHub Username', placeholder: 'octocat' },
  { key: 'bitbucketUsername', label: 'Bitbucket User',  placeholder: 'atlassian-user' },
  { key: 'slackId',           label: 'Slack ID',        placeholder: 'U012AB3CD' },
];

function emptyDraft(): MemberDraft {
  return { name: '', email: '', jiraAccountId: '', githubUsername: '', bitbucketUsername: '', slackId: '' };
}

function draftFrom(m: TeamMember): MemberDraft {
  return {
    name:              m.name ?? '',
    email:             m.email ?? '',
    jiraAccountId:     m.jiraAccountId ?? '',
    githubUsername:    m.githubUsername ?? '',
    bitbucketUsername: m.bitbucketUsername ?? '',
    slackId:           m.slackId ?? '',
  };
}

function MemberModal({
  title, initial, saving, onClose, onSave, onRemove,
}: {
  title: string;
  initial: MemberDraft;
  saving: boolean;
  onClose: () => void;
  onSave: (d: MemberDraft) => void;
  onRemove?: () => void;
}) {
  const [draft, setDraft] = useState<MemberDraft>(initial);
  const set = (key: keyof MemberDraft, v: string) => setDraft(d => ({ ...d, [key]: v }));

  return (
    <div className="modal-overlay" onClick={onClose}>
      <form
        className="modal"
        onSubmit={e => { e.preventDefault(); if (draft.name.trim()) onSave(draft); }}
        onClick={e => e.stopPropagation()}
      >
        <div className="modal-head">
          <span className="modal-title">{title}</span>
          <button type="button" onClick={onClose} style={{ background: 'none', border: 'none', color: 'var(--muted)', fontSize: 20, cursor: 'pointer', lineHeight: 1, padding: 0 }}>×</button>
        </div>

        <div className="modal-body">
          {MEMBER_FIELDS.map(f => (
            <div key={f.key} style={{ display: 'flex', alignItems: 'center', padding: '8px 20px', borderBottom: '1px solid var(--border2)', gap: 16 }}>
              <label style={{ fontFamily: 'var(--mono)', fontSize: 10, letterSpacing: '0.07em', textTransform: 'uppercase', color: 'var(--muted)', width: 130, flexShrink: 0 }}>
                {f.label}{f.required && <span style={{ color: 'var(--red)' }}> *</span>}
              </label>
              <input
                value={draft[f.key]}
                placeholder={f.placeholder ?? ''}
                onChange={e => set(f.key, e.target.value)}
                autoFocus={f.key === 'name'}
                style={{ flex: 1, fontSize: 12, color: 'var(--text)' }}
              />
            </div>
          ))}
        </div>

        <div className="modal-foot" style={{ justifyContent: onRemove ? 'space-between' : 'flex-end' }}>
          {onRemove && (
            <button
              type="button" className="btn btn-danger"
              onClick={() => { if (window.confirm(`Remove ${draft.name || 'this member'}?`)) { onRemove(); onClose(); } }}
            >
              Remove
            </button>
          )}
          <div style={{ display: 'flex', gap: 8 }}>
            <button type="button" className="btn" onClick={onClose}>Cancel</button>
            <button type="submit" className="btn btn-primary" disabled={!draft.name.trim() || saving}>
              {saving ? 'Saving…' : 'Save'}
            </button>
          </div>
        </div>
      </form>
    </div>
  );
}

// ── Members table ──────────────────────────────────────────

const TH: React.CSSProperties = {
  fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.1em',
  textTransform: 'uppercase', color: 'var(--muted)',
  padding: '8px 12px', textAlign: 'left', fontWeight: 500,
  borderBottom: '1px solid var(--border)', whiteSpace: 'nowrap',
};
const TD: React.CSSProperties = {
  padding: '10px 12px', fontSize: 12, color: 'var(--text)',
  borderBottom: '1px solid var(--border2)', verticalAlign: 'middle',
};
const MUTED_CELL: React.CSSProperties = { ...TD, color: 'var(--muted2)', fontFamily: 'var(--mono)', fontSize: 11 };

function MembersTable({
  members, onEdit,
}: {
  members: TeamMember[];
  onEdit: (m: TeamMember) => void;
}) {
  if (members.length === 0) {
    return (
      <div style={{ padding: '24px 0', color: 'var(--muted)', fontSize: 12 }}>
        No members yet. Add one to start tracking team pulse.
      </div>
    );
  }

  return (
    <div style={{ border: '1px solid var(--border)', borderRadius: 'var(--radius)', overflow: 'hidden' }}>
      <div style={{ overflowX: 'auto' }}>
        <table style={{ width: '100%', borderCollapse: 'collapse' }}>
          <thead>
            <tr style={{ background: 'var(--surface2)' }}>
              <th style={TH}>Name</th>
              <th style={TH}>Email</th>
              <th style={TH}>Jira Account ID</th>
              <th style={TH}>GitHub</th>
              <th style={TH}>Bitbucket</th>
              <th style={TH}>Slack ID</th>
              <th style={{ ...TH, width: 60 }}></th>
            </tr>
          </thead>
          <tbody>
            {members.map(m => (
              <tr key={m.id} style={{ background: 'var(--surface)' }}>
                <td style={{ ...TD, fontWeight: 600 }}>{m.name}</td>
                <td style={MUTED_CELL}>{m.email || <span style={{ color: 'var(--border)' }}>—</span>}</td>
                <td style={MUTED_CELL}>{m.jiraAccountId || <span style={{ color: 'var(--border)' }}>—</span>}</td>
                <td style={MUTED_CELL}>{m.githubUsername || <span style={{ color: 'var(--border)' }}>—</span>}</td>
                <td style={MUTED_CELL}>{m.bitbucketUsername || <span style={{ color: 'var(--border)' }}>—</span>}</td>
                <td style={MUTED_CELL}>{m.slackId || <span style={{ color: 'var(--border)' }}>—</span>}</td>
                <td style={{ ...TD, textAlign: 'right' }}>
                  <button className="btn" onClick={() => onEdit(m)} style={{ padding: '3px 10px', fontSize: 11 }}>
                    Edit
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

// ── Main view ──────────────────────────────────────────────

type MainTab = 'members' | 'integrations';

export default function SettingsView() {
  const qc = useQueryClient();

  const [mainTab, setMainTab] = useState<MainTab>('members');
  const [integrationTab, setIntegrationTab] = useState(SECTIONS[0].title);

  // Member modals
  const [showAdd, setShowAdd] = useState(false);
  const [editTarget, setEditTarget] = useState<TeamMember | null>(null);

  // Config
  const { data: configData } = useQuery({ queryKey: ['config'], queryFn: configApi.getConfig });
  const [form, setForm] = useState<Partial<WatchConfig>>({});
  const [configSaved, setConfigSaved] = useState(false);
  useEffect(() => { if (configData) setForm(configData); }, [configData]);

  const saveConfig = useMutation({
    mutationFn: () => configApi.saveConfig(form),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['config'] });
      setConfigSaved(true);
      setTimeout(() => setConfigSaved(false), 2000);
    },
  });

  const setField = (key: keyof WatchConfig, raw: string) =>
    setForm(f => ({ ...f, [key]: parseValue(key, raw) }));

  // Team
  const { data: members } = useQuery({ queryKey: ['team'], queryFn: teamApi.getMembers });

  const addMember = useMutation({
    mutationFn: (m: Partial<TeamMember>) => teamApi.addMember(m),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['team'] }); setShowAdd(false); },
  });

  const updateMember = useMutation({
    mutationFn: ({ id, patch }: { id: string; patch: Partial<TeamMember> }) =>
      teamApi.updateMember(id, patch),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['team'] }); setEditTarget(null); },
  });

  const removeMember = useMutation({
    mutationFn: (id: string) => teamApi.deleteMember(id),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['team'] }); setEditTarget(null); },
  });

  const activeSection = SECTIONS.find(s => s.title === integrationTab) ?? SECTIONS[0];

  return (
    <div className="page">
      {/* Header */}
      <div className="page-head">
        <div>
          <div style={{ fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.12em', textTransform: 'uppercase', color: 'var(--muted)', marginBottom: 3 }}>
            Configuration
          </div>
          <div className="page-title">Settings</div>
        </div>
      </div>

      {/* Main tabs */}
      <div className="tab-bar">
        {(['members', 'integrations'] as MainTab[]).map(t => (
          <button key={t} className={`tab${mainTab === t ? ' active' : ''}`} onClick={() => setMainTab(t)}>
            {t === 'members' ? 'Members' : 'Integrations'}
          </button>
        ))}
      </div>

      {/* ── Members tab ── */}
      {mainTab === 'members' && (
        <div>
          <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 14 }}>
            <button className="btn btn-primary" onClick={() => setShowAdd(true)}>
              + Add Member
            </button>
          </div>

          <MembersTable members={members ?? []} onEdit={setEditTarget} />
        </div>
      )}

      {/* ── Integrations tab ── */}
      {mainTab === 'integrations' && (
        <div>
          <div className="sub-tab-bar">
            {SECTIONS.map(s => (
              <button key={s.title} className={`sub-tab${integrationTab === s.title ? ' active' : ''}`} onClick={() => setIntegrationTab(s.title)}>
                {s.title}
              </button>
            ))}
          </div>

          <div style={{ border: '1px solid var(--border)', borderRadius: 'var(--radius)', overflow: 'hidden', marginBottom: 16 }}>
            {activeSection.fields.map(f => (
              <FieldRow
                key={String(f.key)}
                label={f.label}
                value={displayValue(form, f.key)}
                placeholder={f.placeholder}
                secret={f.secret}
                multiline={f.multiline}
                hint={f.hint}
                onChange={v => setField(f.key, v)}
              />
            ))}
          </div>

          <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
            <button className="btn btn-primary" onClick={() => saveConfig.mutate()} disabled={saveConfig.isPending}>
              {saveConfig.isPending ? 'Saving…' : 'Save'}
            </button>
            {configSaved && (
              <span style={{ fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.08em', textTransform: 'uppercase', color: 'var(--green)' }}>Saved</span>
            )}
            {saveConfig.error && (
              <span style={{ fontFamily: 'var(--mono)', fontSize: 9, color: 'var(--red)' }}>Error saving</span>
            )}
          </div>
        </div>
      )}

      {/* Add member modal */}
      {showAdd && (
        <MemberModal
          title="Add Team Member"
          initial={emptyDraft()}
          saving={addMember.isPending}
          onClose={() => setShowAdd(false)}
          onSave={d => addMember.mutate({
            name:              d.name.trim(),
            email:             d.email.trim()             || undefined,
            jiraAccountId:     d.jiraAccountId.trim()     || undefined,
            githubUsername:    d.githubUsername.trim()    || undefined,
            bitbucketUsername: d.bitbucketUsername.trim() || undefined,
            slackId:           d.slackId.trim()           || undefined,
          })}
        />
      )}

      {/* Edit member modal */}
      {editTarget && (
        <MemberModal
          title={`Edit — ${editTarget.name}`}
          initial={draftFrom(editTarget)}
          saving={updateMember.isPending}
          onClose={() => setEditTarget(null)}
          onSave={d => updateMember.mutate({ id: editTarget.id, patch: {
            name:              d.name.trim(),
            email:             d.email.trim()             || undefined,
            jiraAccountId:     d.jiraAccountId.trim()     || undefined,
            githubUsername:    d.githubUsername.trim()    || undefined,
            bitbucketUsername: d.bitbucketUsername.trim() || undefined,
            slackId:           d.slackId.trim()           || undefined,
          }})}
          onRemove={() => removeMember.mutate(editTarget.id)}
        />
      )}
    </div>
  );
}
