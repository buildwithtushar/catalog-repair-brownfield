import { test } from '@playwright/test';

export const VIEWER = { username: 'viewer', password: 'ViewerDemo123!' };
export const ADMIN = { username: 'admin', password: 'AdminDemo123!' };
export const RESTORE_ID = 'FIX-007';

function assertLocalStack() {
  const baseURL = test.info().project.use.baseURL;
  const host = new URL(baseURL).hostname;
  if (!['localhost', '127.0.0.1', '[::1]'].includes(host)) {
    throw new Error('Stack regression tests may only run against loopback URLs');
  }
}

export async function login(request, credentials) {
  assertLocalStack();
  const response = await request.post('/api/auth/login', { data: credentials });
  if (!response.ok()) throw new Error('Local login failed: ' + response.status());
  return response.json();
}

export function bearer(token) {
  return { Authorization: 'Bearer ' + token };
}

export async function assertRestorableFixture(request, token) {
  const response = await request.get('/api/products/search', {
    headers: bearer(token), params: { q: 'Alpha Notebook', size: 100 },
  });
  if (!response.ok()) throw new Error('Fixture search failed: ' + response.status());
  const data = await response.json();
  if (!data.items.some(item => item.id === RESTORE_ID)) {
    throw new Error('FIX-007 must be active before this local visibility test');
  }
}

export async function setVisibility(request, token, id, active) {
  return request.patch('/api/products/' + encodeURIComponent(id) + '/visibility', {
    headers: bearer(token), data: { active },
  });
}

export async function signInUi(page, credentials) {
  assertLocalStack();
  await page.goto('/');
  await page.getByLabel('Username').fill(credentials.username);
  await page.getByLabel('Password').fill(credentials.password);
  await page.getByRole('button', { name: 'Sign in' }).click();
}
