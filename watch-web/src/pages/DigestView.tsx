import React, { useState, useEffect } from 'react';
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
    onSuccess: (d) => { qc.invalidateQueries({ queryKey: ['digest', date] }); setContent(d.draftContent ?? ''); },
  });

  const save = useMutation({
    mutationFn: () => digestsApi.updateDraft(date, content),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['digest', date] }),
  });

  const send = useMutation({
    mutationFn: () => digestsApi.approveAndSend(date),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['digest', date] }),
  });

  if (isLoading) return <div style={{ padding: 32 }} className="muted">Loading…</div>;

  const isSent = digest?.status === 'SENT';

  return (
    <div style={{ padding: 24, maxWidth: 680, margin: '0 auto' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
        <h2 style={{ margin: 0, fontSize: 18, fontWeight: 700 }}>EOD Digest — {date}</h2>
        {digest?.status && (
          <span className={`badge ${isSent ? 'badge-done' : 'badge-inprog'}`}>{digest.status}</span>
        )}
      </div>

      {!digest && (
        <button className="btn btn-primary" onClick={() => draft.mutate()} disabled={draft.isPending}>
          {draft.isPending ? 'Generating…' : 'Generate draft'}
        </button>
      )}

      {digest && (
        <>
          <textarea
            value={content}
            onChange={e => setContent(e.target.value)}
            readOnly={isSent}
            rows={14}
            style={{ width: '100%', resize: 'vertical', marginBottom: 12, background: isSent ? '#161820' : undefined }}
          />
          {!isSent && (
            <div style={{ display: 'flex', gap: 8 }}>
              <button className="btn" onClick={() => draft.mutate()} disabled={draft.isPending}>Regenerate</button>
              <button className="btn" onClick={() => save.mutate()} disabled={save.isPending}>Save edits</button>
              <button
                className="btn btn-primary"
                onClick={() => { if (window.confirm('Post this digest to Slack?')) send.mutate(); }}
                disabled={send.isPending}
              >
                {send.isPending ? 'Sending…' : 'Approve & Send'}
              </button>
            </div>
          )}
          {isSent && (
            <div className="muted" style={{ fontSize: 13 }}>
              Sent {digest.sentAt ? new Date(digest.sentAt).toLocaleString() : ''}
            </div>
          )}
        </>
      )}

      {(draft.error || send.error) && (
        <div className="error-box" style={{ marginTop: 12 }}>
          {String(draft.error ?? send.error)}
        </div>
      )}
    </div>
  );
}
