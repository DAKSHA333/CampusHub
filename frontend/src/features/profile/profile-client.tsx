"use client";

import { useRouter } from "next/navigation";
import { forwardRef, useEffect, useMemo, useRef, useState } from "react";
import type React from "react";
import { getCurrentUser, updateCurrentUser } from "@/lib/api/profile";
import { useAuth } from "@/lib/auth/auth-context";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { ApiClientError } from "@/types/api";
import type { SessionUser, UpdateProfilePayload } from "@/types/auth";

type ProfileState = {
  loading: boolean;
  error: string | null;
  user: SessionUser | null;
};

type FieldErrors = Record<string, string>;

export function ProfileClient() {
  const auth = useAuth();
  const authRef = useRef(auth);
  const { replace } = useRouter();
  const requestId = useRef(0);
  const errorRef = useRef<HTMLParagraphElement>(null);
  const [reloadKey, setReloadKey] = useState(0);
  const [state, setState] = useState<ProfileState>({ loading: true, error: null, user: auth.session?.user ?? null });
  const [form, setForm] = useState(() => formFromUser(auth.session?.user ?? null));
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [formError, setFormError] = useState("");
  const [success, setSuccess] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const unchanged = useMemo(() => state.user ? isUnchanged(form, state.user) : true, [form, state.user]);

  useEffect(() => {
    authRef.current = auth;
  }, [auth]);

  useEffect(() => {
    const currentRequest = requestId.current + 1;
    requestId.current = currentRequest;
    const controller = new AbortController();
    setState((current) => ({ ...current, loading: true, error: null }));

    getCurrentUser(controller.signal)
      .then((user) => {
        if (requestId.current !== currentRequest) {
          return;
        }
        setState({ loading: false, error: null, user });
        setForm(formFromUser(user));
        authRef.current.updateCurrentUser(user);
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted || requestId.current !== currentRequest) {
          return;
        }
        if (error instanceof ApiClientError && error.status === 401) {
          authRef.current.clearSession();
          replace("/login?returnTo=%2Fprofile");
          return;
        }
        setState({ loading: false, error: messageFor(error), user: null });
      });

    return () => controller.abort();
  }, [reloadKey, replace]);

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!state.user || submitting || unchanged) {
      return;
    }

    const errors = validate(form);
    setFieldErrors(errors);
    setFormError("");
    setSuccess("");
    if (Object.keys(errors).length > 0) {
      return;
    }

    const currentRequest = requestId.current + 1;
    requestId.current = currentRequest;
    const controller = new AbortController();
    setSubmitting(true);
    try {
      const updated = await updateCurrentUser(form, controller.signal);
      if (requestId.current !== currentRequest) {
        return;
      }
      setState({ loading: false, error: null, user: updated });
      setForm(formFromUser(updated));
      authRef.current.updateCurrentUser(updated);
      setSuccess("Profile updated successfully");
    } catch (error) {
      if (error instanceof ApiClientError && error.status === 401) {
        authRef.current.clearSession();
        replace("/login?returnTo=%2Fprofile");
        return;
      }
      const parsed = parseFieldErrors(error);
      setFieldErrors(parsed.fields);
      setFormError(parsed.message);
      window.setTimeout(() => errorRef.current?.focus(), 0);
    } finally {
      setSubmitting(false);
    }
  }

  if (state.loading) {
    return <LoadingState label="Loading your profile" />;
  }

  if (state.error) {
    return (
      <section className="space-y-4">
        <ErrorState title="Could not load profile" description={state.error} />
        <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" onClick={() => setReloadKey((current) => current + 1)} type="button">
          Retry
        </button>
      </section>
    );
  }

  if (!state.user) {
    return <ErrorState title="No profile data" description="CampusHub could not find profile data for this session." />;
  }

  return (
    <div className="space-y-8">
      <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex flex-col gap-5 sm:flex-row sm:items-center">
          {state.user.profileImageUrl ? (
            // eslint-disable-next-line @next/next/no-img-element -- Backend exposes a plain URL and no image host policy is configured yet.
            <img alt="" className="size-20 rounded-full object-cover" src={state.user.profileImageUrl} />
          ) : (
            <div aria-hidden="true" className="grid size-20 place-items-center rounded-full bg-campushub-teal text-2xl font-semibold text-white">
              {initials(state.user.fullName)}
            </div>
          )}
          <div>
            <h1 className="text-3xl font-semibold text-slate-950">{state.user.fullName}</h1>
            <p className="mt-1 text-slate-600">{state.user.email}</p>
            <div className="mt-3 flex flex-wrap gap-2">
              <Badge>{state.user.role}</Badge>
              <Badge>{state.user.enabled ? "Active" : "Suspended"}</Badge>
              <Badge>{state.user.verified ? "Verified" : "Unverified"}</Badge>
            </div>
          </div>
        </div>
      </section>

      <div className="grid gap-6 lg:grid-cols-[1.1fr_0.9fr]">
        <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm" aria-labelledby="edit-profile-title">
          <h2 id="edit-profile-title" className="text-xl font-semibold text-slate-950">Editable profile</h2>
          <p className="mt-2 text-sm text-slate-600">Email, role, account status, and creation date are managed by CampusHub and cannot be edited here.</p>
          <form className="mt-6 space-y-4" onSubmit={submit} noValidate>
            <LiveMessage message={formError} ref={errorRef} tone="error" />
            <LiveMessage message={success} tone="success" />
            <ProfileField label="Full name" name="fullName" value={form.fullName ?? ""} error={fieldErrors.fullName} onChange={updateField} />
            <ProfileField label="Phone" name="phone" value={form.phone ?? ""} error={fieldErrors.phone} onChange={updateField} required={false} />
            <ProfileField label="Department" name="department" value={form.department ?? ""} error={fieldErrors.department} onChange={updateField} required={false} />
            <ProfileField label="Year" name="year" value={form.year ?? ""} error={fieldErrors.year} onChange={updateField} required={false} />
            <ProfileField label="Profile image URL" name="profileImageUrl" value={form.profileImageUrl ?? ""} error={fieldErrors.profileImageUrl} onChange={updateField} required={false} />
            <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-60 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" disabled={submitting || unchanged} type="submit">
              {submitting ? "Saving..." : unchanged ? "No changes to save" : "Save profile"}
            </button>
          </form>
        </section>

        <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm" aria-labelledby="account-info-title">
          <h2 id="account-info-title" className="text-xl font-semibold text-slate-950">Account information</h2>
          <dl className="mt-5 space-y-4 text-sm">
            <Info label="Email" value={state.user.email} />
            <Info label="Role" value={state.user.role} />
            <Info label="Account status" value={state.user.enabled ? "Active" : "Suspended"} />
            <Info label="Verification" value={state.user.verified ? "Verified" : "Unverified"} />
            <Info label="Public UUID" value={state.user.uuid} />
            <Info label="Created" value={formatDate(state.user.createdAt)} />
            <Info label="Updated" value={formatDate(state.user.updatedAt)} />
          </dl>
        </section>
      </div>
    </div>
  );

  function updateField(name: keyof UpdateProfilePayload, value: string) {
    setForm((current) => ({ ...current, [name]: value }));
    setSuccess("");
  }
}

function ProfileField({ label, name, value, error, onChange, required = true }: {
  label: string;
  name: keyof UpdateProfilePayload;
  value: string;
  error?: string;
  onChange: (name: keyof UpdateProfilePayload, value: string) => void;
  required?: boolean;
}) {
  const errorId = `${name}-error`;
  return (
    <label className="block">
      <span className="text-sm font-medium text-slate-800">{label}{required ? "" : " (optional)"}</span>
      <input
        aria-describedby={error ? errorId : undefined}
        aria-invalid={Boolean(error)}
        className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20"
        name={name}
        onChange={(event) => onChange(name, event.target.value)}
        value={value}
      />
      {error ? <span className="mt-1 block text-sm text-red-700" id={errorId}>{error}</span> : null}
    </label>
  );
}

const LiveMessage = forwardRef<HTMLParagraphElement, { message: string; tone: "error" | "success" }>(function LiveMessage({ message, tone }, ref) {
  if (!message) return null;
  const className = tone === "error"
    ? "rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700"
    : "rounded-md border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-700";
  return <p className={className} ref={ref} role={tone === "error" ? "alert" : "status"} tabIndex={tone === "error" ? -1 : undefined}>{message}</p>;
});

function Info({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="font-medium text-slate-950">{label}</dt>
      <dd className="mt-1 break-words text-slate-600">{value || "Not available"}</dd>
    </div>
  );
}

function Badge({ children }: { children: React.ReactNode }) {
  return <span className="rounded-full border border-slate-200 px-3 py-1 text-xs font-medium text-slate-600">{children}</span>;
}

function formFromUser(user: SessionUser | null): UpdateProfilePayload {
  return {
    fullName: user?.fullName ?? "",
    phone: user?.phone ?? "",
    department: user?.department ?? "",
    year: user?.year ?? "",
    profileImageUrl: user?.profileImageUrl ?? ""
  };
}

function isUnchanged(form: UpdateProfilePayload, user: SessionUser): boolean {
  return normalize(form.fullName) === normalize(user.fullName)
    && normalize(form.phone) === normalize(user.phone)
    && normalize(form.department) === normalize(user.department)
    && normalize(form.year) === normalize(user.year)
    && normalize(form.profileImageUrl) === normalize(user.profileImageUrl);
}

function validate(form: UpdateProfilePayload): FieldErrors {
  const errors: FieldErrors = {};
  const fullName = normalize(form.fullName);
  if (fullName && (fullName.length < 2 || fullName.length > 150)) errors.fullName = "Full name must be between 2 and 150 characters";
  if (normalize(form.phone).length > 20) errors.phone = "Phone must be at most 20 characters";
  if (normalize(form.department).length > 100) errors.department = "Department must be at most 100 characters";
  if (normalize(form.year).length > 50) errors.year = "Year must be at most 50 characters";
  if (normalize(form.profileImageUrl).length > 500) errors.profileImageUrl = "Profile image URL must be at most 500 characters";
  return errors;
}

function normalize(value: string | null | undefined): string {
  return (value ?? "").trim();
}

function parseFieldErrors(error: unknown): { message: string; fields: FieldErrors } {
  if (!(error instanceof ApiClientError)) {
    return { message: "CampusHub is unavailable. Please try again.", fields: {} };
  }
  const fields: FieldErrors = {};
  for (const detail of error.errors) {
    const [field, ...rest] = detail.split(": ");
    if (field && rest.length > 0) fields[field] = rest.join(": ");
  }
  return { message: error.message, fields };
}

function messageFor(error: unknown): string {
  if (error instanceof ApiClientError) return error.message;
  return error instanceof Error ? error.message : "Unable to load profile";
}

function initials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  return (parts[0]?.[0] ?? "U") + (parts[1]?.[0] ?? "");
}

function formatDate(value?: string): string {
  if (!value) return "Not available";
  return new Intl.DateTimeFormat(undefined, { dateStyle: "medium" }).format(new Date(value));
}

export const __profileTestUtils = {
  validate,
  initials,
  isUnchanged
};
