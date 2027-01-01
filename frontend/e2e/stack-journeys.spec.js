import { test, expect } from '@playwright/test';
import {
  ADMIN, VIEWER, RESTORE_ID, login, assertRestorableFixture, setVisibility, signInUi,
} from './stack-helpers.js';

test('viewer signs in, pages through results and resets the page on search', async ({ page }) => {
  await signInUi(page, VIEWER);
  await expect(page.getByText('Page 1 of', { exact: false })).toBeVisible();
  await page.getByRole('button', { name: 'Next' }).click();
  await expect(page.getByText('Page 2 of', { exact: false })).toBeVisible();
  await page.getByLabel('Name prefix').fill('Alpha Notebook');
  await expect(page.getByRole('cell', { name: 'Alpha Notebook' })).toBeVisible();
  await expect(page.getByText('Page 1 of 1')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Hide' })).toHaveCount(0);
});

test('invalid credentials show an accessible error', async ({ page }) => {
  await signInUi(page, { username: 'viewer', password: 'wrong-password' });
  await expect(page.getByRole('alert')).toHaveText('Login failed');
  await expect(page.getByRole('button', { name: 'Sign in' })).toBeVisible();
});

test('admin hides a product in the UI and the fixture is restored', async ({ page, request }) => {
  const { accessToken } = await login(request, ADMIN);
  await assertRestorableFixture(request, accessToken);
  try {
    await signInUi(page, ADMIN);
    await page.getByLabel('Name prefix').fill('Alpha Notebook');
    const row = page.getByRole('row').filter({ hasText: 'Alpha Notebook' });
    await expect(row).toBeVisible();
    await row.getByRole('button', { name: 'Hide' }).click();
    await expect(page.getByText('No matching products.')).toBeVisible();
  } finally {
    const restored = await setVisibility(request, accessToken, RESTORE_ID, true);
    expect(restored.status()).toBe(204);
  }
  await assertRestorableFixture(request, accessToken);
});
