package com.watch.model;

/**
 * Watch-defined ticket states, independent of Jira status names.
 *
 * NOT_STARTED  — status category "new", assignee is a team member
 * IN_PROGRESS  — status category "indeterminate", assignee is a team member
 * BLOCKED      — status name contains "block" or "impediment"
 * DEV_DONE     — assignee email not in team (handed to QA / another role)
 * DONE         — status category "done"
 */
public enum TicketWatchState {
    NOT_STARTED,
    IN_PROGRESS,
    BLOCKED,
    DEV_DONE,
    DONE
}
