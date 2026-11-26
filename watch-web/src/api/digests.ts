import { api } from './client';
import type { EodDigest } from '../types';

export const digestsApi = {
  getDigest: (date: string) => api.get<EodDigest>(`/api/digests/${date}`),
  createDraft: (date: string) => api.post<EodDigest>(`/api/digests/${date}/draft`),
  updateDraft: (date: string, content: string) =>
    api.put<EodDigest>(`/api/digests/${date}`, { draftContent: content }),
  approveAndSend: (date: string) => api.post<EodDigest>(`/api/digests/${date}/approve`),
};
