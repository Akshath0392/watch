import { api } from './client';
import type { WatchConfig } from '../types';

export const configApi = {
  getConfig: () => api.get<WatchConfig>('/api/config'),
  saveConfig: (config: Partial<WatchConfig>) => api.put<WatchConfig>('/api/config', config),
};
