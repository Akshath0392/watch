import { api } from './client';
import type { CalendarEvent, Task, WorkDay } from '../types';

export const daysApi = {
  getDay: (date: string) => api.get<WorkDay>(`/api/days/${date}`),
  createTask: (date: string, task: Partial<Task>) =>
    api.post<Task>(`/api/days/${date}/tasks`, task),
  updateTask: (date: string, taskId: string, patch: Partial<Task>) =>
    api.put<Task>(`/api/days/${date}/tasks/${taskId}`, patch),
  deleteTask: (date: string, taskId: string) =>
    api.delete(`/api/days/${date}/tasks/${taskId}`),
  createEvent: (date: string, event: Partial<CalendarEvent>) =>
    api.post<CalendarEvent>(`/api/days/${date}/events`, event),
  deleteEvent: (date: string, eventId: string) =>
    api.delete(`/api/days/${date}/events/${eventId}`),
  syncCalendar: (date: string) =>
    api.post<WorkDay>(`/api/days/${date}/sync-calendar`, {}),
};
