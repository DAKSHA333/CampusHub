import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import type React from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { CourseDetailClient } from "@/features/academics/course-detail-client";
import { ProfessorDetailClient } from "@/features/academics/professor-detail-client";
import { AuthProvider } from "@/lib/auth/auth-context";
import { tokenAdapter } from "@/lib/auth/token-adapter";
import { getCourse, getProfessor, listCourseProfessors, listProfessorCourses } from "@/lib/api/academics";
import { createProfessorReview, getProfessorRatingSummary, listProfessorReviews } from "@/lib/api/reviews";
import { createReport } from "@/lib/api/reports";
import { ApiClientError } from "@/types/api";
import type { RatingSummary } from "@/types/academics";

const replace = vi.fn();
let currentPath = "/professors/1";
let currentSearch = "";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace }),
  usePathname: () => currentPath,
  useSearchParams: () => new URLSearchParams(currentSearch)
}));

vi.mock("@/lib/api/academics", () => ({
  getProfessor: vi.fn(),
  listProfessorCourses: vi.fn(),
  listCourseProfessors: vi.fn(),
  getCourse: vi.fn()
}));

vi.mock("@/lib/api/reviews", () => ({
  getProfessorRatingSummary: vi.fn(),
  listProfessorReviews: vi.fn(),
  createProfessorReview: vi.fn()
}));

vi.mock("@/lib/api/reports", () => ({
  createReport: vi.fn()
}));

describe("detail clients", () => {
  beforeEach(() => {
    replace.mockClear();
    currentPath = "/professors/1";
    currentSearch = "";
    tokenAdapter.clearSession();
    vi.mocked(getProfessor).mockResolvedValue(professor());
    vi.mocked(listProfessorCourses).mockResolvedValue(page([course()]));
    vi.mocked(listCourseProfessors).mockResolvedValue(page([professor()]));
    vi.mocked(getCourse).mockResolvedValue(course());
    vi.mocked(getProfessorRatingSummary).mockResolvedValue(summary());
    vi.mocked(listProfessorReviews).mockResolvedValue(page([review()]));
    vi.mocked(createProfessorReview).mockResolvedValue(review({ id: 99, title: "New review" }));
    vi.mocked(createReport).mockResolvedValue(reportResponse());
  });

  afterEach(() => {
    vi.clearAllMocks();
    tokenAdapter.clearSession();
  });

  it("renders professor details and associated courses without requiring authentication", async () => {
    renderPublic(<ProfessorDetailClient professorId={1} />);

    expect(await screen.findByRole("heading", { name: "Ada Lovelace" })).toBeInTheDocument();
    expect(screen.getByText("Professor - Computer Engineering")).toBeInTheDocument();
    expect(screen.getByText("Data Structures")).toBeInTheDocument();
    expect(screen.getByText("Great lectures")).toBeInTheDocument();
    expect(screen.getByText("Anonymous review")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Report review 10" })).toBeInTheDocument();
    expect(screen.queryByText(/student@example.com/i)).not.toBeInTheDocument();
    expect(listProfessorCourses).toHaveBeenCalledWith(1, { page: 0, size: 20 }, expect.any(AbortSignal));
    expect(listProfessorReviews).toHaveBeenCalledWith(1, expect.objectContaining({ page: 0, size: 20, sort: "newest" }), expect.any(AbortSignal));
    expect(tokenAdapter.getSession()).toBeNull();
  });

  it("renders rating summary and empty summary from backend values", async () => {
    vi.mocked(getProfessorRatingSummary).mockResolvedValueOnce(summary({
      totalReviewCount: 0,
      ratingsAvailable: false,
      averageOverallRating: null,
      averageDifficulty: null
    }));
    renderPublic(<ProfessorDetailClient professorId={1} />);

    expect(await screen.findByText("No approved reviews yet.")).toBeInTheDocument();
    expect(screen.getAllByText("Not enough data yet")).toHaveLength(2);
    expect(screen.getAllByText("Not tracked by current schema")).toHaveLength(2);
  });

  it("supports review filters, URL state, and pagination", async () => {
    currentSearch = "courseId=2&semester=Fall%202026&reviewPage=1";
    vi.mocked(listProfessorReviews)
      .mockResolvedValueOnce(page([review()], { page: 1, first: false, last: false, totalPages: 3 }))
      .mockResolvedValueOnce(page([review()], { page: 0, first: true, last: false, totalPages: 2 }));
    renderPublic(<ProfessorDetailClient professorId={1} />);

    expect(await screen.findByText("Great lectures")).toBeInTheDocument();
    expect(listProfessorReviews).toHaveBeenCalledWith(1, expect.objectContaining({ courseId: 2, semester: "Fall 2026", page: 1 }), expect.any(AbortSignal));

    fireEvent.change(screen.getByLabelText("Semester"), { target: { value: "Spring 2026" } });
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/professors/1?courseId=2&semester=Spring+2026", { scroll: false }));

    fireEvent.click(within(screen.getByRole("navigation", { name: "Review pagination" })).getByRole("button", { name: "Go to page 2" }));
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/professors/1?courseId=2&semester=Spring+2026&reviewPage=1", { scroll: false }));
  });

  it("shows distinct empty and no-match review states plus retry", async () => {
    vi.mocked(listProfessorReviews)
      .mockResolvedValueOnce(page([]))
      .mockResolvedValueOnce(page([]))
      .mockRejectedValueOnce(new Error("Reviews failed"))
      .mockResolvedValueOnce(page([review({ title: "Recovered review" })]));
    renderPublic(<ProfessorDetailClient professorId={1} />);

    expect(await screen.findByText("No reviews have been posted for this professor yet.")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Semester"), { target: { value: "Fall 2026" } });
    expect(await screen.findByText("No reviews match these filters.")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Semester"), { target: { value: "Spring 2026" } });
    expect(await screen.findByText("Could not load reviews")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Retry reviews" }));
    expect(await screen.findByText("Recovered review")).toBeInTheDocument();
  });

  it("redirects unauthenticated users safely when writing a review", async () => {
    currentSearch = "courseId=2";
    renderPublic(<ProfessorDetailClient professorId={1} />);

    await screen.findByText("Great lectures");
    fireEvent.click(screen.getByRole("button", { name: "Write a review" }));

    expect(replace).toHaveBeenCalledWith("/login?returnTo=%2Fprofessors%2F1%3FcourseId%3D2");
  });

  it("reports a professor review with validation, duplicate handling, and visible content preserved", async () => {
    tokenAdapter.setSession(session());
    vi.mocked(createReport)
      .mockRejectedValueOnce(new ApiClientError("You have already reported this content", 409))
      .mockResolvedValueOnce(reportResponse());
    renderPublic(<ProfessorDetailClient professorId={1} />);

    await screen.findByText("Great lectures");
    fireEvent.click(screen.getByRole("button", { name: "Report review 10" }));
    expect(await screen.findByRole("dialog", { name: "Report content" })).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Submit report" }));
    expect(await screen.findByText("Reason is required")).toBeInTheDocument();

    const form = screen.getByRole("form", { name: "Report content form" });
    fireEvent.change(within(form).getAllByRole("textbox")[0], { target: { value: "Harassment" } });
    fireEvent.change(within(form).getAllByRole("textbox")[1], { target: { value: "Personal attack in review." } });
    fireEvent.click(screen.getByRole("button", { name: "Submit report" }));
    expect(await screen.findByText("You have already reported this content.")).toBeInTheDocument();
    expect(createReport).toHaveBeenCalledWith(expect.objectContaining({ targetType: "REVIEW", targetId: 10, reason: "Harassment" }));

    fireEvent.click(screen.getByRole("button", { name: "Submit report" }));
    expect(await screen.findByText("Report submitted. The content remains visible while moderators review it.")).toBeInTheDocument();
    expect(screen.getByText("Great lectures")).toBeInTheDocument();
    expect(screen.queryByText(/reportId/i)).not.toBeInTheDocument();
  });

  it("redirects anonymous review reports to login with the current path", async () => {
    currentSearch = "semester=Fall%202026";
    renderPublic(<ProfessorDetailClient professorId={1} />);

    await screen.findByText("Great lectures");
    fireEvent.click(screen.getByRole("button", { name: "Report review 10" }));

    expect(replace).toHaveBeenCalledWith("/login?returnTo=%2Fprofessors%2F1%3Fsemester%3DFall%2B2026");
    expect(createReport).not.toHaveBeenCalled();
  });

  it("creates a review, refreshes rating summary and review list, and preserves no sensitive data", async () => {
    tokenAdapter.setSession(session());
    renderPublic(<ProfessorDetailClient professorId={1} />);

    await screen.findByText("Great lectures");
    fireEvent.click(screen.getByRole("button", { name: "Write a review" }));
    await screen.findByRole("heading", { name: "Write a review" });
    const form = reviewForm();
    fireEvent.change(reviewFormCourse(form), { target: { value: "2" } });
    fireEvent.change(reviewFormSemester(form), { target: { value: "Fall 2026" } });
    fireEvent.change(reviewFormRating(form), { target: { value: "5" } });
    fireEvent.change(reviewFormDifficulty(form), { target: { value: "3" } });
    fireEvent.change(reviewFormTitle(form), { target: { value: "Helpful" } });
    fireEvent.change(reviewFormContent(form), { target: { value: "Clear and structured lectures." } });
    fireEvent.click(screen.getByRole("button", { name: "Submit review" }));

    await waitFor(() => expect(createProfessorReview).toHaveBeenCalledWith(1, expect.objectContaining({
      courseId: 2,
      semester: "Fall 2026",
      rating: 5,
      difficulty: 3,
      title: "Helpful",
      content: "Clear and structured lectures.",
      anonymous: true
    })));
    expect(await screen.findByText("Review submitted successfully")).toBeInTheDocument();
    await waitFor(() => expect(getProfessorRatingSummary).toHaveBeenCalledTimes(2));
    await waitFor(() => expect(listProfessorReviews).toHaveBeenCalledTimes(2));
    expect(screen.queryByRole("button", { name: /Edit/i })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Delete/i })).not.toBeInTheDocument();
    expect(document.body).not.toHaveTextContent("access-token");
  });

  it("shows client validation, backend validation, and duplicate-review conflicts", async () => {
    tokenAdapter.setSession(session());
    vi.mocked(createProfessorReview)
      .mockRejectedValueOnce(new ApiClientError("Validation failed", 400, ["content: Content is required"]))
      .mockRejectedValueOnce(new ApiClientError("You have already reviewed this professor and course for the semester", 409, ["Duplicate"]));
    renderPublic(<ProfessorDetailClient professorId={1} />);

    await screen.findByText("Great lectures");
    fireEvent.click(screen.getByRole("button", { name: "Write a review" }));
    await screen.findByRole("heading", { name: "Write a review" });
    fireEvent.click(screen.getByRole("button", { name: "Submit review" }));
    expect(await screen.findByText("Course is required")).toBeInTheDocument();
    expect(createProfessorReview).not.toHaveBeenCalled();

    fillValidReviewForm();
    fireEvent.click(screen.getByRole("button", { name: "Submit review" }));
    expect(await screen.findByText("Validation failed")).toBeInTheDocument();
    expect(screen.getByText("Content is required")).toBeInTheDocument();
    expect(reviewFormContent()).toHaveValue("Clear and structured lectures.");

    fireEvent.click(screen.getByRole("button", { name: "Submit review" }));
    expect(await screen.findByText("You have already reviewed this professor and course for the semester")).toBeInTheDocument();
  });

  it("clears expired sessions when review creation receives 401", async () => {
    tokenAdapter.setSession(session());
    vi.mocked(createProfessorReview).mockRejectedValueOnce(new ApiClientError("Authentication is required", 401, ["Authentication is required"]));
    renderPublic(<ProfessorDetailClient professorId={1} />);

    await screen.findByText("Great lectures");
    fireEvent.click(screen.getByRole("button", { name: "Write a review" }));
    await screen.findByRole("heading", { name: "Write a review" });
    fillValidReviewForm();
    fireEvent.click(screen.getByRole("button", { name: "Submit review" }));

    await waitFor(() => expect(createProfessorReview).toHaveBeenCalled());
    await waitFor(() => expect(tokenAdapter.getSession()).toBeNull());
    expect(replace).toHaveBeenCalledWith("/login?returnTo=%2Fprofessors%2F1");
  });

  it("protects against stale review responses", async () => {
    const first = deferred<ReturnType<typeof pageShape<ReturnType<typeof review>>>>();
    const second = deferred<ReturnType<typeof pageShape<ReturnType<typeof review>>>>();
    vi.mocked(listProfessorReviews)
      .mockReturnValueOnce(first.promise)
      .mockReturnValueOnce(second.promise);
    renderPublic(<ProfessorDetailClient professorId={1} />);

    fireEvent.change(await screen.findByLabelText("Semester"), { target: { value: "Fall 2026" } });
    await waitFor(() => expect(listProfessorReviews).toHaveBeenCalledTimes(2));
    second.resolve(pageShape([review({ title: "Newest result" })]));
    expect(await screen.findByText("Newest result")).toBeInTheDocument();
    first.resolve(pageShape([review({ title: "Stale result" })]));
    await waitFor(() => expect(screen.queryByText("Stale result")).not.toBeInTheDocument());
  });

  it("shows not-found for missing professor", async () => {
    vi.mocked(getProfessor).mockRejectedValueOnce(new ApiClientError("Professor not found", 404));

    renderPublic(<ProfessorDetailClient professorId={404} />);

    expect(await screen.findByRole("heading", { name: "Professor not found" })).toBeInTheDocument();
    expect(screen.getByText("Back to professors")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Retry" })).not.toBeInTheDocument();
  });

  it("allows retry for recoverable professor-detail failures", async () => {
    vi.mocked(getProfessor)
      .mockRejectedValueOnce(new Error("Backend down"))
      .mockResolvedValueOnce(professor({ fullName: "Grace Hopper" }));

    renderPublic(<ProfessorDetailClient professorId={1} />);

    expect(await screen.findByRole("heading", { name: "Could not load professor" })).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Retry" }));
    expect(await screen.findByRole("heading", { name: "Grace Hopper" })).toBeInTheDocument();
  });

  it("keeps professor details visible when associated-course loading fails and retries courses", async () => {
    vi.mocked(listProfessorCourses)
      .mockRejectedValueOnce(new Error("Courses failed"))
      .mockResolvedValueOnce(page([course({ title: "Algorithms" })]));

    renderPublic(<ProfessorDetailClient professorId={1} />);

    expect(await screen.findByRole("heading", { name: "Ada Lovelace" })).toBeInTheDocument();
    expect(await screen.findByText("Could not load courses")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Retry courses" }));
    expect(await screen.findByText("Algorithms")).toBeInTheDocument();
  });

  it("paginates associated professor courses with backend parameters", async () => {
    vi.mocked(listProfessorCourses).mockResolvedValueOnce(page([course()], { first: false, last: false, totalPages: 3 }));
    renderPublic(<ProfessorDetailClient professorId={1} />);

    await screen.findByText("Data Structures");
    fireEvent.click(within(screen.getByRole("navigation", { name: "Associated course pagination" })).getByRole("button", { name: "Go to page 2" }));

    await waitFor(() => expect(listProfessorCourses).toHaveBeenLastCalledWith(1, { page: 1, size: 20 }, expect.any(AbortSignal)));
  });

  it("renders course details and associated professors from the backend", async () => {
    renderPublic(<CourseDetailClient courseId={2} />);

    expect(await screen.findByRole("heading", { name: "Data Structures" })).toBeInTheDocument();
    expect(screen.getByText("CS101")).toBeInTheDocument();
    expect(screen.getByText("Associated professors")).toBeInTheDocument();
    expect(screen.getByText("Ada Lovelace")).toBeInTheDocument();
    expect(screen.queryByText(/does not expose a course-to-professors endpoint/i)).not.toBeInTheDocument();
    expect(listCourseProfessors).toHaveBeenCalledWith(2, { page: 0, size: 20 }, expect.any(AbortSignal));
    expect(tokenAdapter.getSession()).toBeNull();
  });

  it("keeps course details visible when associated-professor loading fails and retries professors", async () => {
    vi.mocked(listCourseProfessors)
      .mockRejectedValueOnce(new Error("Professors failed"))
      .mockResolvedValueOnce(page([professor({ fullName: "Grace Hopper" })]));

    renderPublic(<CourseDetailClient courseId={2} />);

    expect(await screen.findByRole("heading", { name: "Data Structures" })).toBeInTheDocument();
    expect(await screen.findByText("Could not load professors")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Retry professors" }));
    expect(await screen.findByText("Grace Hopper")).toBeInTheDocument();
  });

  it("paginates associated course professors with backend parameters", async () => {
    vi.mocked(listCourseProfessors).mockResolvedValueOnce(page([professor()], { first: false, last: false, totalPages: 3 }));
    renderPublic(<CourseDetailClient courseId={2} />);

    await screen.findByText("Ada Lovelace");
    fireEvent.click(within(screen.getByRole("navigation", { name: "Associated professor pagination" })).getByRole("button", { name: "Next" }));

    await waitFor(() => expect(listCourseProfessors).toHaveBeenLastCalledWith(2, { page: 1, size: 20 }, expect.any(AbortSignal)));
  });

  it("shows not-found for missing course", async () => {
    vi.mocked(getCourse).mockRejectedValueOnce(new ApiClientError("Course not found", 404));

    renderPublic(<CourseDetailClient courseId={404} />);

    expect(await screen.findByRole("heading", { name: "Course not found" })).toBeInTheDocument();
    expect(screen.getByText("Back to courses")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Retry" })).not.toBeInTheDocument();
  });

  it("allows retry for recoverable course-detail failures", async () => {
    vi.mocked(getCourse)
      .mockRejectedValueOnce(new Error("Backend down"))
      .mockResolvedValueOnce(course({ title: "Operating Systems" }));

    renderPublic(<CourseDetailClient courseId={2} />);

    expect(await screen.findByRole("heading", { name: "Could not load course" })).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Retry" }));
    expect(await screen.findByRole("heading", { name: "Operating Systems" })).toBeInTheDocument();
  });
});

function renderPublic(ui: React.ReactElement) {
  return render(<AuthProvider>{ui}</AuthProvider>);
}

function fillValidReviewForm() {
  const form = reviewForm();
  fireEvent.change(reviewFormCourse(form), { target: { value: "2" } });
  fireEvent.change(reviewFormSemester(form), { target: { value: "Fall 2026" } });
  fireEvent.change(reviewFormRating(form), { target: { value: "5" } });
  fireEvent.change(reviewFormContent(form), { target: { value: "Clear and structured lectures." } });
}

function reviewForm() {
  return screen.getByRole("form", { name: "Review form" });
}

function reviewFormCourse(form = reviewForm()) {
  return within(form).getAllByRole("combobox")[0];
}

function reviewFormRating(form = reviewForm()) {
  return within(form).getAllByRole("combobox")[1];
}

function reviewFormDifficulty(form = reviewForm()) {
  return within(form).getAllByRole("combobox")[2];
}

function reviewFormSemester(form = reviewForm()) {
  return within(form).getAllByRole("textbox")[0];
}

function reviewFormTitle(form = reviewForm()) {
  return within(form).getAllByRole("textbox")[1];
}

function reviewFormContent(form = reviewForm()) {
  return within(form).getAllByRole("textbox")[2];
}

function page<T>(content: T[], overrides: Partial<ReturnType<typeof pageShape<T>>> = {}) {
  return {
    ...pageShape(content),
    ...overrides
  };
}

function pageShape<T>(content: T[]) {
  return {
    content,
    page: 0,
    size: 20,
    totalElements: content.length,
    totalPages: content.length ? 1 : 0,
    first: true,
    last: true
  };
}

function professor(overrides: Partial<ReturnType<typeof professorShape>> = {}) {
  return {
    ...professorShape(),
    ...overrides
  };
}

function professorShape() {
  return {
    id: 1,
    fullName: "Ada Lovelace",
    department: "Computer Engineering",
    designation: "Professor",
    email: "ada@example.com",
    bio: "Algorithms",
    averageRating: "4.50",
    reviewCount: 2,
    active: true,
    createdAt: "2026-07-12T00:00:00Z",
    updatedAt: "2026-07-12T00:00:00Z"
  };
}

function course(overrides: Partial<ReturnType<typeof courseShape>> = {}) {
  return {
    ...courseShape(),
    ...overrides
  };
}

function courseShape() {
  return {
    id: 2,
    code: "CS101",
    title: "Data Structures",
    department: "Computer Engineering",
    credits: 4,
    active: true,
    createdAt: "2026-07-12T00:00:00Z",
    updatedAt: "2026-07-12T00:00:00Z"
  };
}

function summary(overrides: Partial<RatingSummary> = {}) {
  return {
    ...summaryShape(),
    ...overrides
  };
}

function summaryShape() {
  return {
    professorId: 1,
    totalReviewCount: 2,
    ratingsAvailable: true,
    averageOverallRating: "4.50",
    averageDifficulty: "3.25",
    averageTeachingQuality: null,
    averageAttendanceStrictness: null
  };
}

function review(overrides: Partial<ReturnType<typeof reviewShape>> = {}) {
  return {
    ...reviewShape(),
    ...overrides
  };
}

function reviewShape() {
  return {
    id: 10,
    professorId: 1,
    courseId: 2,
    semester: "Fall 2026",
    rating: 5,
    difficulty: 3,
    title: "Great lectures",
    content: "Clear explanations and fair exams.",
    anonymous: true,
    status: "APPROVED" as const,
    createdAt: "2026-07-12T00:00:00Z",
    updatedAt: "2026-07-12T00:00:00Z"
  };
}

function session() {
  return {
    accessToken: "access-token",
    refreshToken: "refresh-token",
    tokenType: "Bearer" as const,
    expiresInSeconds: 900,
    user: {
      uuid: "11111111-1111-1111-1111-111111111111",
      fullName: "Test Student",
      email: "student@example.com",
      role: "STUDENT" as const,
      verified: false,
      enabled: true
    }
  };
}

function reportResponse() {
  return {
    reportId: 1,
    targetType: "REVIEW" as const,
    targetId: 10,
    reason: "Harassment",
    details: null,
    status: "OPEN" as const,
    createdAt: "2026-07-12T00:00:00Z"
  };
}

function deferred<T>() {
  let resolve!: (value: T) => void;
  const promise = new Promise<T>((res) => {
    resolve = res;
  });
  return { promise, resolve };
}
