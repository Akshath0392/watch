import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { vi, describe, it, expect } from 'vitest';
import Nav from '../components/Nav';

function renderNav(current = 'day' as const, onChange = vi.fn()) {
  return render(
    <Nav current={current} onChange={onChange} theme="light" onToggleTheme={vi.fn()} />
  );
}

describe('Nav', () => {
  it('renders all four nav links', () => {
    renderNav();
    expect(screen.getByText('Day')).toBeInTheDocument();
    expect(screen.getByText('Team')).toBeInTheDocument();
    expect(screen.getByText('Digest')).toBeInTheDocument();
    expect(screen.getByText('Config')).toBeInTheDocument();
  });

  it('calls onChange with correct page when link is clicked', async () => {
    const onChange = vi.fn();
    renderNav('day', onChange);

    await userEvent.click(screen.getByText('Team'));
    expect(onChange).toHaveBeenCalledWith('team');

    await userEvent.click(screen.getByText('Config'));
    expect(onChange).toHaveBeenCalledWith('settings');
  });

  it('shows theme toggle button', () => {
    renderNav();
    expect(screen.getByText('Dark mode')).toBeInTheDocument();
  });

  it('shows Light mode text in dark theme', () => {
    render(<Nav current="day" onChange={vi.fn()} theme="dark" onToggleTheme={vi.fn()} />);
    expect(screen.getByText('Light mode')).toBeInTheDocument();
  });

  it('calls onToggleTheme when theme button is clicked', async () => {
    const toggle = vi.fn();
    render(<Nav current="day" onChange={vi.fn()} theme="light" onToggleTheme={toggle} />);
    await userEvent.click(screen.getByText('Dark mode'));
    expect(toggle).toHaveBeenCalled();
  });
});
