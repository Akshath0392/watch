import React, { useState, useEffect } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { configApi } from '../api/config';
import type { WatchConfig } from '../types';

type Section = {
  title: string;
  fields: { key: keyof WatchConfig; label: string; placeholder?: string; type?: string }[];
};

const sections: Section[] = [
  {
    title: 'Jira',
    fields: [
      { key: 'jiraBaseUrl', label: 'Base URL', placeholder: 'https://your-org.atlassian.net' },
      { key: 'jiraEmail', label: 'Email' },
      { key: 'jiraApiKey', label: 'API Key', type: 'password' },
    ],
  },
  {
    title: 'GitHub',
    fields: [
      { key: 'githubOrg', label: 'Org / Owner' },
      { key: 'githubPat', label: 'Personal Access Token', type: 'password' },
    ],
  },
  {
    title: 'Bitbucket',
    fields: [
      { key: 'bitbucketWorkspace', label: 'Workspace' },
      { key: 'bitbucketUsername', label: 'Username' },
      { key: 'bitbucketAppPassword', label: 'App Password', type: 'password' },
    ],
  },
  {
    title: 'Slack',
    fields: [
      { key: 'slackWebhookUrl', label: 'Incoming Webhook URL', type: 'password' },
      { key: 'slackDefaultChannel', label: 'Default Channel', placeholder: '#engineering' },
    ],
  },
  {
    title: 'Anthropic',
    fields: [
      { key: 'anthropicApiKey', label: 'API Key', type: 'password' },
    ],
  },
];

export default function SettingsView() {
  const qc = useQueryClient();
  const { data } = useQuery({ queryKey: ['config'], queryFn: configApi.getConfig });
  const [form, setForm] = useState<Partial<WatchConfig>>({});
  const [saved, setSaved] = useState(false);

  useEffect(() => { if (data) setForm(data); }, [data]);

  const save = useMutation({
    mutationFn: () => configApi.saveConfig(form),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['config'] }); setSaved(true); setTimeout(() => setSaved(false), 2000); },
  });

  const set = (key: keyof WatchConfig, value: string) => setForm(f => ({ ...f, [key]: value }));

  return (
    <div style={{ padding: 24, maxWidth: 580, margin: '0 auto' }}>
      <h2 style={{ margin: '0 0 24px', fontSize: 18, fontWeight: 700 }}>Settings</h2>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
        {sections.map(s => (
          <div key={s.title} className="card">
            <div style={{ fontWeight: 600, marginBottom: 12, fontSize: 13 }}>{s.title}</div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {s.fields.map(f => (
                <div key={f.key}>
                  <label style={{ display: 'block', fontSize: 12, color: 'var(--text-muted)', marginBottom: 4 }}>{f.label}</label>
                  <input
                    type={f.type ?? 'text'}
                    value={(form[f.key] as string) ?? ''}
                    placeholder={f.placeholder}
                    onChange={e => set(f.key, e.target.value)}
                    style={{ width: '100%' }}
                  />
                </div>
              ))}
            </div>
          </div>
        ))}
      </div>
      <div style={{ marginTop: 20, display: 'flex', gap: 10, alignItems: 'center' }}>
        <button className="btn btn-primary" onClick={() => save.mutate()} disabled={save.isPending}>
          {save.isPending ? 'Saving…' : 'Save'}
        </button>
        {saved && <span style={{ color: 'var(--success)', fontSize: 13 }}>Saved</span>}
        {save.error && <span style={{ color: 'var(--danger)', fontSize: 13 }}>Error saving</span>}
      </div>
    </div>
  );
}
