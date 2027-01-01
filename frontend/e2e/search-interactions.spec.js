import { test, expect } from '@playwright/test';

const result = (name, total = 1) => ({
  items: name ? [{ id: name, name, category: 'TOOLS', priceCents: 1000 }] : [],
  total,
  totalPages: Math.ceil(total / 20),
});

async function signIn(page) {
  await page.route('**/api/auth/login', route => route.fulfill({
    json: { accessToken: 'test-token', role: 'VIEWER' },
  }));
  await page.goto('/');
  await page.getByLabel('Password').fill('test-password');
  await page.getByRole('button', { name: 'Sign in' }).click();
}

test('debounces rapid typing and resets pagination on search', async ({ page }) => {
  const queries = [];
  await page.route('**/api/products/search?*', route => {
    const params = new URL(route.request().url()).searchParams;
    const q = params.get('q');
    queries.push({ q, page: params.get('page') });
    return route.fulfill({ json: q ? result('Alpha Drill') : result('Catalog item', 40) });
  });
  await signIn(page);
  await expect(page.getByText('40 matches')).toBeVisible();
  await page.getByRole('button', { name: 'Next' }).click();
  await expect(page.getByText('Page 2 of 2')).toBeVisible();
  await expect(page.getByText('40 matches')).toBeVisible();
  queries.length = 0;

  await page.getByLabel('Name prefix').pressSequentially('alpha', { delay: 25 });
  await expect(page.getByText('Alpha Drill')).toBeVisible();
  await expect(page.getByText('Page 1 of 1')).toBeVisible();
  expect(queries).toEqual([{ q: 'alpha', page: '0' }]);
});

test('changing category resets the page', async ({ page }) => {
  const requests = [];
  await page.route('**/api/products/search?*', route => {
    const params = new URL(route.request().url()).searchParams;
    requests.push({ category: params.get('category'), page: params.get('page') });
    return route.fulfill({ json: result('Catalog item', 40) });
  });
  await signIn(page);
  await expect(page.getByText('40 matches')).toBeVisible();
  await page.getByRole('button', { name: 'Next' }).click();
  await expect(page.getByText('Page 2 of 2')).toBeVisible();
  await expect(page.getByText('40 matches')).toBeVisible();
  await page.getByLabel('Category').selectOption('TOOLS');
  await expect.poll(() => requests.at(-1)).toEqual({ category: 'TOOLS', page: '0' });
  await expect(page.getByText('Page 1 of 2')).toBeVisible();
});

test('a delayed older search cannot replace the latest result', async ({ page }) => {
  let releaseOld;
  let oldStarted = false;
  let oldFinished = false;
  const gate = new Promise(resolve => { releaseOld = resolve; });
  await page.route('**/api/products/search?*', async route => {
    const q = new URL(route.request().url()).searchParams.get('q');
    if (q === 'old') {
      oldStarted = true;
      await gate;
      try { await route.fulfill({ json: result('Old result') }); }
      catch { /* The browser may already have aborted this request. */ }
      finally { oldFinished = true; }
    } else {
      await route.fulfill({ json: result(q === 'new' ? 'New result' : 'Initial result') });
    }
  });
  await signIn(page);
  await expect(page.getByText('Initial result')).toBeVisible();
  await page.getByLabel('Name prefix').fill('old');
  await expect.poll(() => oldStarted).toBe(true);
  await page.getByLabel('Name prefix').fill('new');
  await expect(page.getByText('New result')).toBeVisible();
  releaseOld();
  await expect.poll(() => oldFinished).toBe(true);
  await expect(page.getByText('New result')).toBeVisible();
  await expect(page.getByText('Old result')).toHaveCount(0);
});

test('expired sessions return to sign-in with feedback', async ({ page }) => {
  await page.route('**/api/products/search?*', route => {
    const q = new URL(route.request().url()).searchParams.get('q');
    return q === 'expired'
      ? route.fulfill({ status: 401, json: {} })
      : route.fulfill({ json: result('Initial result') });
  });
  await signIn(page);
  await expect(page.getByText('Initial result')).toBeVisible();
  await page.getByLabel('Name prefix').fill('expired');
  await expect(page.getByRole('alert')).toHaveText('Session expired. Please sign in again.');
  await expect(page.getByRole('button', { name: 'Sign in' })).toBeVisible();
});

test('search failures are visible and do not show an empty success state', async ({ page }) => {
  await page.route('**/api/products/search?*', route => route.fulfill({ status: 403, json: {} }));
  await signIn(page);
  await expect(page.getByRole('alert')).toHaveText('Search failed: 403');
  await expect(page.getByText('No matching products.')).toHaveCount(0);
});
