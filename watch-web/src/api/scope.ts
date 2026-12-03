import { api } from './client';
import type { DailyScope } from '../types';

export const scopeApi = {
  getScope: (date: string) =>
    api.get<DailyScope>(`/api/scope/${date}`),

  saveScope: (date: string, scope: DailyScope) =>
    api.put<DailyScope>(`/api/scope/${date}`, scope),

  updateMemberScope: (date: string, memberId: string, jiraKeys: string[]) =>
    api.put<DailyScope>(`/api/scope/${date}/members/${memberId}`, jiraKeys),

  uploadScope: (date: string, file: File) => {
    const form = new FormData();
    form.append('file', file);
    return api.postForm<DailyScope>(`/api/scope/${date}/upload`, form);
  },
};
