"use client";

import Link from "next/link";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import type React from "react";
import { EmptyState, ErrorState, LoadingState } from "@/components/ui/status";
import { DifficultySelect, EntryTypeSelect } from "@/features/placement/components";
import { createPlacementEntry, deletePlacementEntry, getPlacementEntry, listCompanies, updatePlacementEntry } from "@/lib/api/placement";
import { useAuth } from "@/lib/auth/auth-context";
import { ApiClientError } from "@/types/api";
import type { Company, PlacementEntry, PlacementEntryPayload, PlacementEntryType } from "@/types/placement";

type Mode = "create" | "edit";

type FormState = {
  companyId: string;
  entryType: string;
  role: string;
  graduationYear: string;
  difficulty: string;
  title: string;
  content: string;
};

type FieldErrors = Record<string, string>;

type EntryState = {
  loading: boolean;
  error: string | null;
  status?: number;
  data: PlacementEntry | null;
};

export function PlacementEntryFormClient({ mode, entryId }: { mode: Mode; entryId?: number }) {
  const auth = useAuth();
  const authRef = useRef(auth);
  const { replace } = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const [companies, setCompanies] = useState<Company[]>([]);
  const [companiesError, setCompaniesError] = useState("");
  const [entry, setEntry] = useState<EntryState>({ loading: mode === "edit", error: null, data: null });
  const [form, setForm] = useState<FormState>(() => emptyForm(searchParams.get("companyId") ?? ""));
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [message, setMessage] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [deleteMessage, setDeleteMessage] = useState("");
  const cancelDeleteRef = useRef<HTMLButtonElement>(null);
  const deleteTriggerRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    authRef.current = auth;
  }, [auth]);

  useEffect(() => {
    if (!auth.session) {
      replace(`/login?returnTo=${encodeURIComponent(pathname)}`);
    }
  }, [auth.session, pathname, replace]);

  useEffect(() => {
    const controller = new AbortController();
    listCompanies({ size: 100 }, controller.signal)
      .then((page) => setCompanies(page.content))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) setCompaniesError(messageFor(error));
      });
    return () => controller.abort();
  }, []);

  useEffect(() => {
    if (mode !== "edit" || !entryId) {
      return;
    }
    const controller = new AbortController();
    setEntry({ loading: true, error: null, data: null });
    getPlacementEntry(entryId, controller.signal)
      .then((data) => {
        setEntry({ loading: false, error: null, data });
        setForm(fromEntry(data));
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) setEntry({ loading: false, error: messageFor(error), status: statusFor(error), data: null });
      });
    return () => controller.abort();
  }, [entryId, mode]);

  useEffect(() => {
    if (!deleteOpen) {
      deleteTriggerRef.current?.focus();
      return;
    }
    cancelDeleteRef.current?.focus();
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        setDeleteOpen(false);
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [deleteOpen]);

  if (!auth.session) {
    return <LoadingState label="Checking authentication" />;
  }

  if (mode === "edit" && entry.loading) {
    return <LoadingState label="Loading placement entry" />;
  }

  if (mode === "edit" && (entry.error || !entry.data)) {
    const notFound = entry.status === 404 || !Number.isFinite(entryId);
    return (
      <section className="mx-auto max-w-2xl py-12">
        <ErrorState title={notFound ? "Placement entry not found" : "Could not load placement entry"} description={entry.error ?? "The requested placement entry could not be loaded."} />
        <Link className="mt-6 inline-flex rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href="/placement">Back to placement</Link>
      </section>
    );
  }

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting) return;
    const errors = validate(form, mode);
    setFieldErrors(errors);
    setMessage("");
    setSuccessMessage("");
    if (Object.keys(errors).length > 0) return;
    setSubmitting(true);
    try {
      const payload = toPayload(form);
      const result = mode === "create"
        ? await createPlacementEntry(Number(form.companyId), payload)
        : await updatePlacementEntry(Number(entryId), payload);
      setSuccessMessage(mode === "create" ? "Placement entry created successfully" : "Placement entry updated successfully");
      replace(`/placement/entries/${result.id}`);
    } catch (error) {
      if (error instanceof ApiClientError && error.status === 401) {
        authRef.current.clearSession();
        replace(`/login?returnTo=${encodeURIComponent(pathname)}`);
        return;
      }
      const parsed = parseFieldErrors(error);
      setFieldErrors(parsed.fields);
      setMessage(parsed.message);
    } finally {
      setSubmitting(false);
    }
  }

  async function confirmDelete() {
    if (!entryId || deleting) return;
    setDeleting(true);
    setDeleteMessage("");
    try {
      await deletePlacementEntry(entryId);
      replace(entry.data ? `/placement/companies/${entry.data.company.id}` : "/placement");
    } catch (error) {
      if (error instanceof ApiClientError && error.status === 401) {
        authRef.current.clearSession();
        replace(`/login?returnTo=${encodeURIComponent(pathname)}`);
        return;
      }
      setDeleteMessage(messageFor(error));
    } finally {
      setDeleting(false);
    }
  }

  return (
    <div className="space-y-6">
      <header>
        <Link className="text-sm font-semibold text-campushub-teal hover:underline" href={entry.data ? `/placement/entries/${entry.data.id}` : "/placement"}>Back</Link>
        <h1 className="mt-3 text-3xl font-semibold text-slate-950">{mode === "create" ? "Share placement entry" : "Edit placement entry"}</h1>
        <p className="mt-2 text-sm text-slate-600">Only backend-supported fields are editable. Company and contributor ownership are protected by the API.</p>
      </header>

      {companiesError ? <ErrorState title="Could not load company choices" description={companiesError} /> : null}
      {companies.length === 0 && !companiesError ? <EmptyState title="Loading company choices" description="Companies are loaded from the placement company directory." /> : null}

      <form aria-label="Placement entry form" className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm" onSubmit={submit} noValidate>
        {message ? <p className="mb-4 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700" role="alert">{message}</p> : null}
        {successMessage ? <p className="mb-4 rounded-md border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-700" role="status">{successMessage}</p> : null}
        <div className="grid gap-4">
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Company</span>
            <select className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm disabled:bg-slate-100" disabled={mode === "edit"} onChange={(event) => update("companyId", event.target.value)} value={form.companyId}>
              <option value="">Select company</option>
              {companies.map((company) => <option key={company.id} value={company.id}>{company.name}</option>)}
              {mode === "edit" && entry.data && !companies.some((company) => company.id === entry.data?.company.id) ? <option value={entry.data.company.id}>{entry.data.company.name}</option> : null}
            </select>
            <FieldError message={fieldErrors.companyId} />
          </label>
          <EntryTypeSelect onChange={(value) => update("entryType", value)} value={form.entryType} />
          <FieldError message={fieldErrors.entryType} />
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Role</span>
            <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" maxLength={150} onChange={(event) => update("role", event.target.value)} value={form.role} />
            <FieldError message={fieldErrors.role} />
          </label>
          <div className="grid gap-4 sm:grid-cols-2">
            <label className="block">
              <span className="text-sm font-medium text-slate-800">Graduation year</span>
              <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" max={2100} min={2000} onChange={(event) => update("graduationYear", event.target.value)} placeholder="2026" type="number" value={form.graduationYear} />
              <FieldError message={fieldErrors.graduationYear} />
            </label>
            <div>
              <DifficultySelect label="Difficulty (optional)" onChange={(value) => update("difficulty", value)} value={form.difficulty} />
              <FieldError message={fieldErrors.difficulty} />
            </div>
          </div>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Title</span>
            <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" maxLength={150} onChange={(event) => update("title", event.target.value)} value={form.title} />
            <FieldError message={fieldErrors.title} />
          </label>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Content</span>
            <textarea className="mt-2 min-h-40 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" onChange={(event) => update("content", event.target.value)} value={form.content} />
            <FieldError message={fieldErrors.content} />
          </label>
        </div>
        <div className="mt-5 flex flex-wrap gap-3">
          <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-60" disabled={submitting || companies.length === 0} type="submit">
            {submitting ? "Saving..." : mode === "create" ? "Create entry" : "Save changes"}
          </button>
          {mode === "edit" ? (
            <button className="rounded-md border border-red-300 bg-white px-4 py-2 text-sm font-semibold text-red-700" onClick={() => setDeleteOpen(true)} ref={deleteTriggerRef} type="button">
              Delete entry
            </button>
          ) : null}
        </div>
      </form>

      {deleteOpen ? (
        <div aria-labelledby="delete-dialog-title" aria-modal="true" className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4" role="dialog">
          <div className="w-full max-w-md rounded-lg bg-white p-6 shadow-xl">
            <h2 id="delete-dialog-title" className="text-lg font-semibold text-slate-950">Delete placement entry?</h2>
            <p className="mt-2 text-sm text-slate-600">This will delete “{entry.data?.title}” and return you to {entry.data?.company.name}. Helpful votes are removed by the backend cascade.</p>
            {deleteMessage ? <p className="mt-3 text-sm text-red-700" role="alert">{deleteMessage}</p> : null}
            <div className="mt-5 flex flex-wrap justify-end gap-3">
              <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" disabled={deleting} onClick={() => setDeleteOpen(false)} ref={cancelDeleteRef} type="button">Cancel</button>
              <button className="rounded-md bg-red-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-60" disabled={deleting} onClick={confirmDelete} type="button">{deleting ? "Deleting..." : "Delete"}</button>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );

  function update(name: keyof FormState, value: string) {
    setForm((current) => ({ ...current, [name]: value }));
    setMessage("");
    setSuccessMessage("");
  }
}

function FieldError({ message }: { message?: string }) {
  return message ? <span className="mt-1 block text-sm text-red-700">{message}</span> : null;
}

function emptyForm(companyId = ""): FormState {
  return { companyId, entryType: "", role: "", graduationYear: "", difficulty: "", title: "", content: "" };
}

function fromEntry(entry: PlacementEntry): FormState {
  return {
    companyId: String(entry.company.id),
    entryType: entry.entryType,
    role: entry.role,
    graduationYear: entry.graduationYear ? String(entry.graduationYear) : "",
    difficulty: entry.difficulty ? String(entry.difficulty) : "",
    title: entry.title,
    content: entry.content
  };
}

function validate(form: FormState, mode: Mode): FieldErrors {
  const errors: FieldErrors = {};
  if (mode === "create" && !form.companyId) errors.companyId = "Company is required";
  if (!isEntryType(form.entryType)) errors.entryType = "Entry type is required";
  if (!form.role.trim()) errors.role = "Role is required";
  if (form.role.trim().length > 150) errors.role = "Role must be at most 150 characters";
  if (form.graduationYear && !between(form.graduationYear, 2000, 2100)) errors.graduationYear = "Graduation year must be between 2000 and 2100";
  if (form.difficulty && !between(form.difficulty, 1, 5)) errors.difficulty = "Difficulty must be between 1 and 5";
  if (!form.title.trim()) errors.title = "Title is required";
  if (form.title.trim().length > 150) errors.title = "Title must be at most 150 characters";
  if (!form.content.trim()) errors.content = "Content is required";
  return errors;
}

function toPayload(form: FormState): PlacementEntryPayload {
  return {
    entryType: form.entryType as PlacementEntryType,
    role: form.role,
    graduationYear: form.graduationYear ? Number(form.graduationYear) : undefined,
    difficulty: form.difficulty ? Number(form.difficulty) : undefined,
    title: form.title,
    content: form.content
  };
}

function isEntryType(value: string): value is PlacementEntryType {
  return value === "OA" || value === "INTERVIEW" || value === "EXPERIENCE";
}

function between(value: string, min: number, max: number): boolean {
  const number = Number(value);
  return Number.isInteger(number) && number >= min && number <= max;
}

function parseFieldErrors(error: unknown): { message: string; fields: FieldErrors } {
  if (!(error instanceof ApiClientError)) return { message: "CampusHub is unavailable. Please try again.", fields: {} };
  const fields: FieldErrors = {};
  for (const detail of error.errors) {
    const [field, ...rest] = detail.split(": ");
    if (field && rest.length > 0) fields[field] = rest.join(": ");
  }
  return { message: error.message, fields };
}

function messageFor(error: unknown): string {
  if (error instanceof ApiClientError) return error.message;
  return error instanceof Error ? error.message : "Unable to load data";
}

function statusFor(error: unknown): number | undefined {
  return error instanceof ApiClientError ? error.status : undefined;
}
