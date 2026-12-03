import { render, screen, act } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { vi, describe, it, expect, beforeEach } from 'vitest';
import App from '../App';

vi.mock('../pages/DayView',      () => ({ default: () => <div>DayView</div> }));
vi.mock('../pages/TeamView',     () => ({ default: () => <div>TeamView</div> }));
vi.mock('../pages/DigestView',   () => ({ default: () => <div>DigestView</div> }));
vi.mock('../pages/SettingsView', () => ({ default: () => <div>SettingsView</div> }));

function renderApp() {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={qc}>
      <App />
    </QueryClientProvider>
  );
}

describe('App hash routing', () => {
  beforeEach(() => {
    window.location.hash = '';
  });

  it('shows DayView when hash is empty', () => {
    renderApp();
    expect(screen.getByText('DayView')).toBeInTheDocument();
  });

  it('restores TeamView from #team hash on mount', () => {
    window.location.hash = '#team';
    renderApp();
    expect(screen.getByText('TeamView')).toBeInTheDocument();
  });

  it('restores SettingsView from #settings hash on mount', () => {
    window.location.hash = '#settings';
    renderApp();
    expect(screen.getByText('SettingsView')).toBeInTheDocument();
  });

  it('defaults to DayView on unknown hash', () => {
    window.location.hash = '#unknown';
    renderApp();
    expect(screen.getByText('DayView')).toBeInTheDocument();
  });

  it('updates hash and renders new page when nav is clicked', async () => {
    renderApp();
    await userEvent.click(screen.getByText('Team'));
    expect(window.location.hash).toBe('#team');
    expect(screen.getByText('TeamView')).toBeInTheDocument();
  });

  it('responds to hashchange event', () => {
    renderApp();
    act(() => {
      window.location.hash = '#digest';
      window.dispatchEvent(new HashChangeEvent('hashchange'));
    });
    expect(screen.getByText('DigestView')).toBeInTheDocument();
  });
});
