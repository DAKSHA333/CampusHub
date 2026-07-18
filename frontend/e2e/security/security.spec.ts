import { expect, test } from "@playwright/test";

const apiBaseURL = process.env.E2E_API_BASE_URL ?? "http://localhost:8080";

test.describe("CampusHub security smoke", () => {
  test("security headers and CSP are present on public API responses", async ({ request }) => {
    const response = await request.get(`${apiBaseURL}/api/v1/features`);

    expect(response.ok()).toBeTruthy();
    expect(response.headers()["x-frame-options"]).toBe("DENY");
    expect(response.headers()["x-content-type-options"]).toBe("nosniff");
    expect(response.headers()["referrer-policy"]).toBe("no-referrer");
    expect(response.headers()["content-security-policy"]).toContain("frame-ancestors 'none'");
  });

  test("admin routes require authentication in the frontend", async ({ page }) => {
    await page.goto("/admin");

    await expect(page.getByRole("heading", { name: "Sign in to continue" })).toBeVisible();
  });

  test("marketplace create route requires authentication in the frontend", async ({ page }) => {
    await page.goto("/marketplace/new");

    await expect(page.getByRole("heading", { name: "Sign in to continue" })).toBeVisible();
  });

  test("API rejects unauthenticated write operations", async ({ request }) => {
    const review = await request.post(`${apiBaseURL}/api/v1/professors/1/reviews`, { data: {} });
    const placement = await request.post(`${apiBaseURL}/api/v1/placement/companies/1/entries`, { data: {} });
    const marketplace = await request.post(`${apiBaseURL}/api/v1/marketplace/listings`, { data: {} });

    expect(review.status()).toBe(401);
    expect(placement.status()).toBe(401);
    expect(marketplace.status()).toBe(401);
  });

  test("logout without a refresh cookie does not create an authenticated browser session", async ({ page, request }) => {
    const logout = await request.post(`${apiBaseURL}/auth/logout`, { data: {} });

    expect(logout.status()).toBe(401);
    await page.goto("/profile");
    await expect(page.getByRole("heading", { name: "Sign in to continue" })).toBeVisible();
  });

  test("refresh without a refresh cookie is rejected", async ({ request }) => {
    const response = await request.post(`${apiBaseURL}/auth/refresh`, { data: {} });

    expect(response.status()).toBe(401);
  });

  test("community session, post, poll, comment, and revoke flow works without JWT auth", async ({ request }) => {
    const sessionResponse = await request.post(`${apiBaseURL}/api/v1/community/sessions`);
    expect(sessionResponse.status()).toBe(201);
    const sessionPayload = await sessionResponse.json();
    const token = sessionPayload.data.sessionToken as string;
    expect(token).toBeTruthy();

    const discussion = await request.post(`${apiBaseURL}/api/v1/community/posts`, {
      headers: { "X-Community-Session": token },
      data: {
        type: "DISCUSSION",
        title: "Playwright community smoke",
        body: "This verifies the pseudonymous Community write path."
      }
    });
    expect(discussion.status()).toBe(201);
    const discussionPayload = await discussion.json();
    const postId = discussionPayload.data.publicId as string;

    const comment = await request.post(`${apiBaseURL}/api/v1/community/posts/${postId}/comments`, {
      headers: { "X-Community-Session": token },
      data: { body: "Smoke-test comment." }
    });
    expect(comment.status()).toBe(201);

    const poll = await request.post(`${apiBaseURL}/api/v1/community/posts`, {
      headers: { "X-Community-Session": token },
      data: {
        type: "POLL",
        title: "Community smoke poll",
        body: "Choose one.",
        pollOptions: ["Java", "Python"]
      }
    });
    expect(poll.status()).toBe(201);
    const pollPayload = await poll.json();
    const pollId = pollPayload.data.publicId as string;
    const optionId = pollPayload.data.pollOptions[0].publicId as string;

    const vote = await request.post(`${apiBaseURL}/api/v1/community/posts/${pollId}/votes`, {
      headers: { "X-Community-Session": token },
      data: { optionPublicId: optionId }
    });
    expect(vote.status()).toBe(200);

    const revoke = await request.delete(`${apiBaseURL}/api/v1/community/sessions/current`, {
      headers: { "X-Community-Session": token }
    });
    expect(revoke.status()).toBe(200);
  });
});
