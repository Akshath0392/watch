import { api } from './client';
import type { TeamMember } from '../types';

export const teamApi = {
  getMembers: () => api.get<TeamMember[]>('/api/team/members'),
  addMember: (member: Partial<TeamMember>) =>
    api.post<TeamMember>('/api/team/members', member),
  updateMember: (id: string, patch: Partial<TeamMember>) =>
    api.put<TeamMember>(`/api/team/members/${id}`, patch),
  deleteMember: (id: string) => api.delete(`/api/team/members/${id}`),
};
