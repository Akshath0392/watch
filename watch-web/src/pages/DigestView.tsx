import { useState, useEffect } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { digestsApi } from '../api/digests';

interface Props { date: string }

export default function DigestView({ date }: Props) {
  const qc = useQueryClient();
  const { data: digest, isLoading } = useQuery({
    queryKey: ['digest', date],
    queryFn: () => digestsApi.getDigest(date),
  });

  const [content, setContent] = useState('');
  useEffect(() => { setContent(digest?.draftContent ?? ''); }, [digest?.draftContent]);

  const draft = useMutation({
    mutationFn: () => digestsApi.createDraft(date),
    onSuccess: d => { qc.invalidateQueries({ queryKey: ['digest', date] }); setContent(d.draftContent ?? ''); },
  });
  const save = useMutation({
    mutationFn: () => digestsApi.updateDraft(date, content),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['digest', date] }),
  });
  const send = useMutation({
    mutationFn: () => digestsApi.approveAndSend(date),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['digest', date] }),
  });

  if (isLoading) return <div className="page muted" style={{ paddingTop: 40 }}>Loading…</div>;

  const isSent = digest?.status === 'SENT';

  return (
    <div className="page">
      <div className="page-head">
        <div>
          <div style={{ fontFamily: 'var(--mono)', fontSize: 9, letterSpacing: '0.12em', textTransform: 'uppercase', color: 'var(--muted)', marginBottom: 3 }}>
            EOD Digest
          </div>
          <div className="page-title">{date}</div>
        </div>
        {digest?.status && (
          <span style={{
            fontFamily: 'var(--mono)',
            fontSize: 9,
            letterSpacing: '0.08em',
            textTransform: 'uppercase',
            color: isSent ? 'var(--green)' : 'var(--amber)',
            border: `1px solid ${isSent ? 'var(--green)' : 'var(--amber)'}`,
            padding: '3px 7px',
            borderRadius: 'var(--radius)',
          }}>
            {digest.status}
          </span>
        )}
      </div>

      {!digest && (
        <div className="section-row">
          <div style={{ padding: '20px' }}>
            <p style={{ color: 'var(--muted)', fontSize: 12, marginBottom: 14, lineHeight: 1.6 }}>
              Generates a draft from today's tasks and team pulse, then lets you edit before sending to Slack.
            </p>
            <button className="btn btn-primary" onClick={() => draft.mutate()} disabled={draft.isPending}>
              {draft.isPending ? 'Generating…' : 'Generate Draft'}
            </button>
          </div>
        </div>
      )}

      {digest && (
        <div className="section-row">
          <div className="slabel">
            {isSent ? 'Sent content' : 'Draft — edit before sending'}
          </div>
          <div style={{ padding: '12px 20px' }}>
            <textarea
              value={content}
              onChange={e => setContent(e.target.value)}
              readOnly={isSent}
              rows={12}
              style={{
                width: '100%',
                resize: 'vertical',
                lineHeight: 1.65,
                fontSize: 12,
                background: isSent ? 'var(--surface)' : 'var(--surface2)',
                border: `1px solid ${isSent ? 'var(--border)' : 'var(--border)'}`,
                color: isSent ? 'var(--muted)' : 'var(--text)',
              }}
            />
          </div>

          {!isSent && (
            <div style={{ display: 'flex', gap: 8, padding: '0 20px 16px' }}>
              <button className="btn" onClick={() => draft.mutate()} disabled={draft.isPending}>Regenerate</button>
              <button className="btn" onClick={() => save.mutate()} disabled={save.isPending}>Save edits</button>
              <button
                className="btn btn-primary"
                onClick={() => { if (window.confirm('Post this digest to Slack?')) send.mutate(); }}
                disabled={send.isPending}
              >
                {send.isPending ? 'Sending…' : 'Approve + Send'}
              </button>
            </div>
          )}

          {isSent && digest.sentAt && (
            <div style={{ padding: '0 20px 16px', fontFamily: 'var(--mono)', fontSize: 9, color: 'var(--muted2)', letterSpacing: '0.06em' }}>
              Sent {new Date(digest.sentAt).toLocaleString()}
            </div>
          )}
        </div>
      )}

      {(draft.error || send.error) && (
        <div className="error-box" style={{ margin: '12px 0' }}>
          {String(draft.error ?? send.error)}
        </div>
      )}
    </div>
  );
}
