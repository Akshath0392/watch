import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { daysApi } from '../api/days';
import type { Task, CalendarEvent, TaskPriority, TaskStatus } from '../types';

interface Props { date: string }

const STATUS_ORDER: TaskStatus[] = ['TODO', 'IN_PROGRESS', 'DONE', 'BLOCKED'];

function nextStatus(s: TaskStatus): TaskStatus {
  const i = STATUS_ORDER.indexOf(s);
  return STATUS_ORDER[(i + 1) % STATUS_ORDER.length];
}

function chipClass(s: TaskStatus) {
  return {
    TODO: 'chip-todo',
    IN_PROGRESS: 'chip-active',
    DONE: 'chip-done',
    BLOCKED: 'chip-blocked',
  }[s];
}

function chipLabel(s: TaskStatus) {
  return { TODO: 'Todo', IN_PROGRESS: 'Active', DONE: 'Done', BLOCKED: 'Blocked' }[s];
}

function priLabel(p: TaskPriority) {
  return p === 'HIGH' ? 'Hi' : p === 'LOW' ? 'Lo' : '';
}

function formatTime(iso: string) {
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false });
}

function eventDuration(ev: CalendarEvent): number {
  if (!ev.endsAt || !ev.startsAt) return 0;
  return Math.round((new Date(ev.endsAt).getTime() - new Date(ev.startsAt).getTime()) / 60000);
}

function formatDateHeader(dateStr: string) {
  const d = new Date(dateStr + 'T00:00:00');
  return {
    day: d.toLocaleDateString('en-US', { weekday: 'long' }),
    full: d.toLocaleDateString('en-US', { month: 'long', day: 'numeric', year: 'numeric' }),
  };
}

export default function DayView({ date }: Props) {
  const qc = useQueryClient();
  const { data, isLoading, error } = useQuery({
    queryKey: ['day', date],
    queryFn: () => daysApi.getDay(date),
  });

  const [addTitle, setAddTitle] = useState('');
  const [addPriority, setAddPriority] = useState<TaskPriority>('NORMAL');
  const [showAdd, setShowAdd] = useState(false);

  const syncCal = useMutation({
    mutationFn: () => daysApi.syncCalendar(date),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['day', date] }),
  });

  const addTask = useMutation({
    mutationFn: (t: Partial<Task>) => daysApi.createTask(date, t),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['day', date] }); setAddTitle(''); setShowAdd(false); },
  });

  const cycleTask = useMutation({
    mutationFn: ({ id, status }: { id: string; status: TaskStatus }) =>
      daysApi.updateTask(date, id, { status }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['day', date] }),
  });

  const deleteTask = useMutation({
    mutationFn: (id: string) => daysApi.deleteTask(date, id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['day', date] }),
  });

  if (isLoading) return (
    <>
      <div className="page-header">
        <div className="page-eyebrow">&nbsp;</div>
        <div className="page-title-row">
          <div className="page-title" style={{ color: 'var(--muted2)' }}>Loading…</div>
        </div>
        <div className="stat-tabs">
          {['Todo', 'Active', 'Blocked', 'Done'].map(l => (
            <div key={l} className="stat-tab">
              <div className="stat-num" style={{ color: 'var(--muted2)' }}>–</div>
              <div className="stat-label">{l}</div>
            </div>
          ))}
        </div>
      </div>
      <div className="content" />
    </>
  );

  if (error) return (
    <>
      <div className="page-header">
        <div className="page-title-row"><div className="page-title">Error</div></div>
        <div className="stat-tabs" />
      </div>
      <div className="content">
        <div style={{ padding: '20px 28px' }}><div className="error-box">Failed to load day data</div></div>
      </div>
    </>
  );

  const tasks = data?.tasks ?? [];
  const events = data?.calendarEvents ?? [];
  const { day, full } = formatDateHeader(date);

  const todo    = tasks.filter(t => t.status === 'TODO');
  const active  = tasks.filter(t => t.status === 'IN_PROGRESS');
  const blocked = tasks.filter(t => t.status === 'BLOCKED');
  const done    = tasks.filter(t => t.status === 'DONE');

  return (
    <>
      {/* ── Page header ── */}
      <div className="page-header">
        <div className="page-eyebrow">{day}</div>
        <div className="page-title-row">
          <div className="page-title">{full}</div>
          <div className="header-actions">
            <button
              className="btn"
              onClick={() => syncCal.mutate()}
              disabled={syncCal.isPending}
            >
              {syncCal.isPending ? 'Syncing…' : 'Sync Cal'}
            </button>
            <button className="btn btn-primary" onClick={() => setShowAdd(s => !s)}>
              + Add task
            </button>
          </div>
        </div>
        <div className="stat-tabs">
          <div className="stat-tab todo">
            <div className="stat-num">{todo.length}</div>
            <div className="stat-label">Todo</div>
          </div>
          <div className="stat-tab active">
            <div className="stat-num">{active.length}</div>
            <div className="stat-label">Active</div>
          </div>
          <div className="stat-tab blocked">
            <div className="stat-num">{blocked.length}</div>
            <div className="stat-label">Blocked</div>
          </div>
          <div className="stat-tab done">
            <div className="stat-num">{done.length}</div>
            <div className="stat-label">Done</div>
          </div>
        </div>
      </div>

      {/* ── Scrollable content ── */}
      <div className="content">

        {/* Calendar section */}
        {events.length > 0 && (
          <div className="section">
            <div className="section-head">
              <div className="section-title">Calendar</div>
              <div
                className="section-action"
                onClick={() => syncCal.mutate()}
              >
                Sync Google Calendar →
              </div>
            </div>
            {events.map(ev => {
              const dur = eventDuration(ev);
              const chips: string[] = [];
              if (dur > 0) chips.push(`${dur} min`);
              if (ev.attendeeCount) chips.push(`${ev.attendeeCount} ppl`);
              return (
                <div key={ev.id} className="event-row">
                  <div className="event-time">{formatTime(ev.startsAt)}</div>
                  <div className="event-bar" />
                  <div className="event-info">
                    <div className="event-name">{ev.title}</div>
                    {ev.attendeeCount && (
                      <div className="event-meta">{ev.attendeeCount} attendees</div>
                    )}
                  </div>
                  {chips.length > 0 && (
                    <div className="event-chips">
                      {chips.map(c => <div key={c} className="event-chip">{c}</div>)}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        )}

        {/* Tasks section */}
        <div className="section">
          <div className="section-head">
            <div className="section-title">
              Tasks{tasks.length > 0 ? ` — ${tasks.length} total` : ''}
            </div>
          </div>

          {/* Blocked banners */}
          {blocked.map(task => (
            <div key={task.id} className="task-blocked-banner">
              <div className="blocked-icon">⛔</div>
              <div style={{ flex: 1 }}>
                <div className="blocked-label">Blocked</div>
                <div className="blocked-title">
                  {task.title}
                  {task.jiraKey && <span className="blocked-key"> · {task.jiraKey}</span>}
                </div>
                <div className="blocked-meta">Click status chip to unblock</div>
              </div>
            </div>
          ))}

          {/* All tasks */}
          {tasks.length === 0 && !showAdd && (
            <div style={{ padding: '20px 28px', color: 'var(--muted2)', fontFamily: 'var(--mono)', fontSize: 10, letterSpacing: '0.06em' }}>
              No tasks yet — click "+ Add task" to get started
            </div>
          )}

          {tasks.map(task => (
            <div key={task.id} className={`task-row${task.status === 'DONE' ? ' is-done' : ''}`}>
              <button
                className={`status-chip ${chipClass(task.status)}`}
                onClick={e => {
                  e.stopPropagation();
                  cycleTask.mutate({ id: task.id, status: nextStatus(task.status) });
                }}
                title="Cycle status"
              >
                {chipLabel(task.status)}
              </button>
              <span className="task-title">{task.title}</span>
              {task.jiraKey && <span className="task-key">{task.jiraKey}</span>}
              <span className="task-pri">{priLabel(task.priority)}</span>
              <button
                onClick={e => { e.stopPropagation(); deleteTask.mutate(task.id); }}
                style={{ background: 'none', border: 'none', color: 'var(--muted2)', fontSize: 16, padding: 0, lineHeight: 1, cursor: 'pointer', flexShrink: 0 }}
                title="Delete task"
              >
                ×
              </button>
            </div>
          ))}

          {/* Add task form */}
          {showAdd && (
            <form
              onSubmit={e => {
                e.preventDefault();
                if (addTitle.trim()) addTask.mutate({ title: addTitle.trim(), priority: addPriority, status: 'TODO' });
              }}
              className="add-row"
            >
              <input
                className="add-input"
                value={addTitle}
                onChange={e => setAddTitle(e.target.value)}
                placeholder="New task… (Enter to add)"
                autoFocus
              />
              <select
                value={addPriority}
                onChange={e => setAddPriority(e.target.value as TaskPriority)}
                style={{ width: 90 }}
              >
                <option value="HIGH">High</option>
                <option value="NORMAL">Normal</option>
                <option value="LOW">Low</option>
              </select>
              <button type="submit" className="btn btn-primary" disabled={addTask.isPending}>Add</button>
              <button type="button" className="btn" onClick={() => setShowAdd(false)}>Cancel</button>
            </form>
          )}
        </div>

      </div>
    </>
  );
}
