import { createHmac } from 'node:crypto';
import { test, expect } from '@playwright/test';
import { ADMIN, VIEWER, RESTORE_ID, login, bearer, assertRestorableFixture, setVisibility } from './stack-helpers.js';

// Matches the local-only Compose default. Override when Compose uses JWT_SECRET.
function expiredToken() {
  const key = process.env.JWT_SECRET || 'local-training-only-not-a-prod-secret-1234567890';
  const encode = value => Buffer.from(JSON.stringify(value)).toString('base64url');
  const now = Math.floor(Date.now() / 1000);
  const payload = encode({
    iss: 'codewalnut-catalog', sub: 'viewer', roles: ['VIEWER'],
    iat: now - 7200, exp: now - 3600,
  });
  const unsigned = encode({ alg: 'HS256' }) + '.' + payload;
  return unsigned + '.' + createHmac('sha256', key).update(unsigned).digest('base64url');
}

test('real login rejects invalid credentials and derives the role server-side', async ({ request }) => {
  const valid = await login(request, { ...VIEWER, role: 'ADMIN' });
  expect(valid.role).toBe('VIEWER');
  expect(valid.accessToken).toBeTruthy();
  for (const data of [
    { username: VIEWER.username, password: 'wrong-password' },
    { username: 'unknown-test-user', password: 'wrong-password' },
  ]) {
    const response = await request.post('/api/auth/login', { data });
    expect(response.status()).toBe(401);
    expect(await response.text()).not.toContain('accessToken');
  }
  const blank = await request.post('/api/auth/login', { data: { username: '', password: '' } });
  expect(blank.status()).toBe(400);
});

test('real security filter rejects missing, tampered and expired tokens', async ({ request }) => {
  const { accessToken } = await login(request, VIEWER);
  const parts = accessToken.split('.');
  parts[2] = (parts[2][0] === 'A' ? 'B' : 'A') + parts[2].slice(1);
  for (const token of [null, 'invalid-token', parts.join('.'), expiredToken()]) {
    const response = await request.get('/api/products/search', {
      headers: token ? bearer(token) : {},
      params: { q: 'Alpha' },
    });
    expect(response.status()).toBe(401);
  }
});

test('viewer cannot hide; admin can hide and restore the local fixture', async ({ request }) => {
  const viewer = await login(request, VIEWER);
  const admin = await login(request, ADMIN);
  await assertRestorableFixture(request, admin.accessToken);
  const denied = await setVisibility(request, viewer.accessToken, RESTORE_ID, false);
  expect(denied.status()).toBe(403);
  const unknown = await setVisibility(request, admin.accessToken, 'CW10-UNKNOWN-TEST-ID', false);
  expect(unknown.status()).toBe(404);
  try {
    const hidden = await setVisibility(request, admin.accessToken, RESTORE_ID, false);
    expect(hidden.status()).toBe(204);
    for (const token of [viewer.accessToken, admin.accessToken]) {
      const search = await request.get('/api/products/search', {
        headers: bearer(token), params: { q: 'Alpha Notebook' },
      });
      expect(search.ok()).toBeTruthy();
      expect((await search.json()).items.some(item => item.id === RESTORE_ID)).toBeFalsy();
    }
  } finally {
    const restored = await setVisibility(request, admin.accessToken, RESTORE_ID, true);
    expect(restored.status()).toBe(204);
  }
  await assertRestorableFixture(request, viewer.accessToken);
});

test('real search applies literal filters and pagination', async ({ request }) => {
  const { accessToken } = await login(request, VIEWER);
  const search = async params => {
    const response = await request.get('/api/products/search', { headers: bearer(accessToken), params });
    expect(response.ok()).toBeTruthy();
    return response.json();
  };
  expect((await search({ q: 'A+B' })).items.map(item => item.id)).toEqual(['FIX-005']);
  expect((await search({ q: '.*' })).total).toBe(0);
  const first = await search({ q: ' ALPHA ', category: 'TOOLS', page: 0, size: 1 });
  const second = await search({ q: ' ALPHA ', category: 'TOOLS', page: 1, size: 1 });
  expect(first.total).toBe(second.total);
  expect(first.items).toHaveLength(1);
  expect(second.items).toHaveLength(1);
  expect(first.items[0].id).not.toBe(second.items[0].id);
  const invalid = await request.get('/api/products/search', {
    headers: bearer(accessToken), params: { category: 'TOOL' },
  });
  expect(invalid.status()).toBe(400);
});
