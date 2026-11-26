import { api } from './client';
import type { DayPulse } from '../types';

export const pulseApi = {
  getPulse: (date: string) => api.get<DayPulse>(`/api/pulse/${date}`),
  refresh: (date: string) => api.post<DayPulse>(`/api/pulse/${date}/refresh`),
};
