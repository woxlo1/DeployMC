import { describe, expect, it } from 'vitest';
import { MAX_PRESENCE_REPORTS, parsePresenceReport, summarizePresence } from './presence';

describe('editor presence boundary', () => {
  it('accepts the closed payload shape and discards display names', () => {
    expect(
      parsePresenceReport({ path: 'plugins/example.yml', state: 'editing', displayName: 'Alice' }),
    ).toEqual({ path: 'plugins/example.yml', state: 'editing' });
    expect(parsePresenceReport({ path: 'plugins/example.yml', state: 'viewing' })).toEqual({
      path: 'plugins/example.yml',
      state: 'viewing',
    });
  });

  it('rejects unsafe paths, unknown states, and extra fields', () => {
    expect(parsePresenceReport({ path: '../secret', state: 'editing' })).toBeNull();
    expect(parsePresenceReport({ path: 'a.yml', state: 'typing' })).toBeNull();
    expect(
      parsePresenceReport({ path: 'a.yml', state: 'idle', displayName: 'A\u0000B' }),
    ).toBeNull();
    expect(parsePresenceReport({ path: 'a.yml', state: 'idle', extra: 1 })).toBeNull();
    expect(parsePresenceReport('not an object')).toBeNull();
  });

  it('summarizes only closed states and stops at the bounded count', () => {
    const reports = Array.from({ length: MAX_PRESENCE_REPORTS + 10 }, (_, index) => ({
      path: 'plugins/example.yml',
      state: index % 2 === 0 ? ('editing' as const) : ('viewing' as const),
    }));
    expect(summarizePresence(reports)).toEqual({
      viewing: MAX_PRESENCE_REPORTS / 2,
      editing: MAX_PRESENCE_REPORTS / 2,
      idle: 0,
      total: MAX_PRESENCE_REPORTS,
    });
  });
});
