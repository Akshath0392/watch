import { useState, useEffect } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { configApi } from '../api/config';
import type { WatchConfig } from '../types';

type ArrayKey = 'githubRepos' | 'bitbucketRepos';
const ARRAY_KEYS: ArrayKey[] = ['githubRepos', 'bitbucketRepos'];

type Field = { key: keyof WatchConfig; label: string; placeholder?: string; secret?: boolean; multiline?: boolean };
type Section = { title: string; fields: Field[] };

const SECTIONS: Section[] = [
  {
    title: 'Jira',
    fields: [
      { key: 'jiraUrl',     label: 'Base URL',      placeholder: 'https://your-org.atlassian.net' },
      { key: 'jiraEmail',   label: 'Account Email', placeholder: 'you@company.com' },
      { key: 'jiraApiKey',  label: 'API Key',       secret: true },
      { key: 'jiraJql', label: 'Base JQL', placeholder: 'project = ENG AND sprint in openSprints()', multiline: true },
    ],
  },
  {
    title: 'GitHub',
    fields: [
      { key: 'githubOrg',   label: 'Org / Owner' },
      { key: 'githubPat',   label: 'Personal Access Token', secret: true },
      { key: 'githubRepos', label: 'Repos',  placeholder: 'repo1, repo2' },
    ],
  },
  {
    title: 'Bitbucket',
    fields: [
      { key: 'bitbucketWorkspace',   label: 'Workspace' },
      { key: 'bitbucketAppPassword', label: 'App Password', secret: true },
      { key: 'bitbucketRepos',       label: 'Repos', placeholder: 'repo1, repo2' },
    ],
  },
  {
    title: 'Google Calendar',
    fields: [
      { key: 'googleClientId',     label: 'Client ID' },
      { key: 'googleClientSecret', label: 'Client Secret', secret: true },
      { key: 'googleRefreshToken', label: 'Refresh Token', secret: true },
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

export default function SettingsView() {
  const qc = useQueryClient();
  const { data } = useQuery({ queryKey: ['config'], queryFn: configApi.getConfig });
  const [form, setForm] = useState<Partial<WatchConfig>>({});
  const [saved, setSaved] = useState(false);

  useEffect(() => { if (data) setForm(data); }, [data]);

  const save = useMutation({
    mutationFn: () => configApi.saveConfig(form),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['config'] });
      setSaved(true);
      setTimeout(() => setSaved(false), 2000);
    },
  });

  const set = (key: keyof WatchConfig, raw: string) =>
    setForm(f => ({ ...f, [key]: parseValue(key, raw) }));

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <div style={{ fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.12em', textTransform: 'uppercase', color: 'var(--muted)', marginBottom: 3 }}>
            Configuration
          </div>
          <div className="page-title">Integrations</div>
        </div>
      </div>

      {SECTIONS.map(section => (
        <div key={section.title} className="section-row">
          <div className="slabel">{section.title}</div>
          {section.fields.map(f => (
            <div key={String(f.key)} style={{ display: 'flex', alignItems: 'center', padding: '8px 20px', borderBottom: '1px solid var(--border2)', gap: 16 }}>
              <label style={{
                fontFamily: 'var(--mono)',
                fontSize: 9,
                letterSpacing: '0.08em',
                textTransform: 'uppercase',
                color: 'var(--muted)',
                width: 120,
                flexShrink: 0,
              }}>
                {f.label}
              </label>
              {f.multiline ? (
                <textarea
                  value={displayValue(form, f.key)}
                  placeholder={f.placeholder ?? ''}
                  onChange={e => set(f.key, e.target.value)}
                  rows={2}
                  style={{ flex: 1, fontSize: 12, resize: 'vertical', fontFamily: 'var(--mono)' }}
                />
              ) : (
                <input
                  type={f.secret ? 'password' : 'text'}
                  value={displayValue(form, f.key)}
                  placeholder={f.placeholder ?? ''}
                  onChange={e => set(f.key, e.target.value)}
                  style={{ flex: 1, fontSize: 12 }}
                />
              )}
            </div>
          ))}
        </div>
      ))}

      <div style={{ display: 'flex', gap: 10, alignItems: 'center', marginTop: 20 }}>
        <button className="btn btn-primary" onClick={() => save.mutate()} disabled={save.isPending}>
          {save.isPending ? 'Saving…' : 'Save config'}
        </button>
        {saved && (
          <span style={{ fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.08em', textTransform: 'uppercase', color: 'var(--green)' }}>
            Saved
          </span>
        )}
        {save.error && (
          <span style={{ fontFamily: 'var(--mono)', fontSize: 9, color: 'var(--red)' }}>Error saving</span>
        )}
      </div>
    </div>
  );
}
