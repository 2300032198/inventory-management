import { test, expect } from '@playwright/test';

const ADMIN_EMAIL = process.env.INITIAL_ADMIN_EMAIL || '';
const ADMIN_PASSWORD = process.env.INITIAL_ADMIN_PASSWORD || '';

test.describe('StockFlow M1 Authentication E2E', () => {
  test('unauthenticated visitor is redirected to login', async ({ page }) => {
    await page.goto('/dashboard');
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByRole('heading', { name: /sign in to stockflow/i })).toBeVisible();
  });

  test('initialized admin can log in and view dashboard', async ({ page }) => {
    test.skip(!ADMIN_EMAIL || !ADMIN_PASSWORD, 'Set INITIAL_ADMIN_EMAIL and INITIAL_ADMIN_PASSWORD to run live E2E login.');

    await page.goto('/login');
    await page.getByLabel(/email address/i).fill(ADMIN_EMAIL);
    await page.getByLabel(/password/i).fill(ADMIN_PASSWORD);
    await page.getByRole('button', { name: /sign in/i }).click();

    await expect(page).toHaveURL(/\/dashboard$/);
    await expect(page.getByText(/welcome back/i)).toBeVisible();
    await expect(page.getByText(ADMIN_EMAIL)).toBeVisible();
  });
});
