import { api } from './client';
import type { DayPulse } from '../types';

export const pulseApi = {
  getPulse: (date: string) => api.get<DayPulse>(`/api/pulse/${date}`),
  getRange: (from: string, to: string) =>
    api.get<DayPulse[]>(`/api/pulse?from=${from}&to=${to}`),
  refresh: (date: string) => api.post<DayPulse>(`/api/pulse/${date}/refresh`),
};
