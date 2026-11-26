import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { daysApi } from '../api/days';
import type { Task, TaskPriority, TaskStatus } from '../types';

interface Props { date: string }

const statusBadge = (s: TaskStatus) => {
  const map: Record<TaskStatus, string> = {
    TODO: 'badge-todo', IN_PROGRESS: 'badge-inprog', DONE: 'badge-done', BLOCKED: 'badge-blocked',
  };
  const labels: Record<TaskStatus, string> = {
    TODO: 'Todo', IN_PROGRESS: 'In progress', DONE: 'Done', BLOCKED: 'Blocked',
  };
  return <span className={`badge ${map[s]}`}>{labels[s]}</span>;
};

export default function DayView({ date }: Props) {
  const qc = useQueryClient();
  const { data, isLoading, error } = useQuery({ queryKey: ['day', date], queryFn: () => daysApi.getDay(date) });
  const [title, setTitle] = useState('');
  const [priority, setPriority] = useState<TaskPriority>('NORMAL');

  const addTask = useMutation({
    mutationFn: (t: Partial<Task>) => daysApi.createTask(date, t),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['day', date] }); setTitle(''); },
  });

  const updateTask = useMutation({
    mutationFn: ({ id, patch }: { id: string; patch: Partial<Task> }) =>
      daysApi.updateTask(date, id, patch),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['day', date] }),
  });

  const deleteTask = useMutation({
    mutationFn: (id: string) => daysApi.deleteTask(date, id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['day', date] }),
  });

  const submitTask = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    addTask.mutate({ title: title.trim(), priority, status: 'TODO' });
  };

  const cycleStatus = (task: Task) => {
    const next: Record<TaskStatus, TaskStatus> = {
      TODO: 'IN_PROGRESS', IN_PROGRESS: 'DONE', DONE: 'TODO', BLOCKED: 'TODO',
    };
    updateTask.mutate({ id: task.id, patch: { status: next[task.status] } });
  };

  if (isLoading) return <div style={{ padding: 32 }} className="muted">Loading…</div>;
  if (error) return <div style={{ padding: 32 }} className="error-box">Failed to load day</div>;

  const tasks = data?.tasks ?? [];
  const events = data?.calendarEvents ?? [];
  const done = tasks.filter(t => t.status === 'DONE').length;

  return (
    <div style={{ padding: 24, maxWidth: 720, margin: '0 auto' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', marginBottom: 20 }}>
        <h2 style={{ margin: 0, fontSize: 18, fontWeight: 700 }}>{date}</h2>
        <span className="muted" style={{ fontSize: 13 }}>{done}/{tasks.length} tasks done</span>
      </div>

      {events.length > 0 && (
        <div style={{ marginBottom: 24 }}>
          <div style={{ fontSize: 11, fontWeight: 600, letterSpacing: '0.08em', textTransform: 'uppercase', color: 'var(--text-muted)', marginBottom: 8 }}>
            Calendar
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
            {events.map(ev => (
              <div key={ev.id} className="card" style={{ padding: '10px 14px', display: 'flex', justifyContent: 'space-between' }}>
                <span>{ev.title}</span>
                <span className="muted" style={{ fontSize: 12 }}>
                  {new Date(ev.startsAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                </span>
              </div>
            ))}
          </div>
        </div>
      )}

      <div style={{ marginBottom: 12, fontSize: 11, fontWeight: 600, letterSpacing: '0.08em', textTransform: 'uppercase', color: 'var(--text-muted)' }}>
        Tasks
      </div>
      <form onSubmit={submitTask} style={{ display: 'flex', gap: 8, marginBottom: 16 }}>
        <input
          value={title}
          onChange={e => setTitle(e.target.value)}
          placeholder="Add task…"
          style={{ flex: 1 }}
        />
        <select value={priority} onChange={e => setPriority(e.target.value as TaskPriority)} style={{ width: 100 }}>
          <option value="HIGH">High</option>
          <option value="NORMAL">Normal</option>
          <option value="LOW">Low</option>
        </select>
        <button type="submit" className="btn btn-primary" disabled={addTask.isPending}>Add</button>
      </form>

      <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
        {tasks.length === 0 && <div className="muted" style={{ padding: '20px 0' }}>No tasks yet</div>}
        {tasks.map(task => (
          <div key={task.id} className="card" style={{ display: 'flex', alignItems: 'center', gap: 12, padding: '10px 14px' }}>
            <button
              onClick={() => cycleStatus(task)}
              style={{ background: 'none', border: 'none', padding: 0, cursor: 'pointer' }}
              title="Cycle status"
            >
              {statusBadge(task.status)}
            </button>
            <span style={{ flex: 1, textDecoration: task.status === 'DONE' ? 'line-through' : 'none', color: task.status === 'DONE' ? 'var(--text-muted)' : 'var(--text)' }}>
              {task.title}
            </span>
            {task.jiraKey && <span className="muted" style={{ fontSize: 12, fontFamily: 'var(--mono)' }}>{task.jiraKey}</span>}
            <span className="muted" style={{ fontSize: 11, minWidth: 36, textAlign: 'right', textTransform: 'capitalize' }}>{task.priority.toLowerCase()}</span>
            <button
              onClick={() => deleteTask.mutate(task.id)}
              style={{ background: 'none', border: 'none', color: 'var(--text-muted)', fontSize: 16, padding: 0, lineHeight: 1 }}
              title="Delete"
            >×</button>
          </div>
        ))}
      </div>
    </div>
  );
}
