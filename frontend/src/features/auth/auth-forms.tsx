"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { forwardRef, useEffect, useRef, useState } from "react";
import type React from "react";
import { useAuth } from "@/lib/auth/auth-context";
import { safeReturnTo } from "@/lib/auth/return-to";
import { ApiClientError } from "@/types/api";

type FieldErrors = Record<string, string>;

export function LoginForm() {
  const auth = useAuth();
  const router = useRouter();
  const searchParams = useSearchParams();
  const returnTo = safeReturnTo(searchParams.get("returnTo"), "/profile");
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState("");
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const errorRef = useRef<HTMLParagraphElement>(null);

  useEffect(() => {
    if (auth.status === "authenticated") {
      router.replace(returnTo);
    }
  }, [auth.status, returnTo, router]);

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting) {
      return;
    }
    const form = new FormData(event.currentTarget);
    const payload = {
      email: String(form.get("email") ?? ""),
      password: String(form.get("password") ?? "")
    };
    const errors = validateLogin(payload);
    setFieldErrors(errors);
    setFormError("");
    if (Object.keys(errors).length > 0) {
      return;
    }

    setSubmitting(true);
    try {
      await auth.login(payload);
      router.replace(returnTo);
    } catch (error) {
      setFormError(messageFor(error, "Invalid email or password"));
      window.setTimeout(() => errorRef.current?.focus(), 0);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthCard title="Welcome back" description="Sign in with your CampusHub email and password.">
      <form className="space-y-4" onSubmit={submit} noValidate>
        <FormError message={formError} ref={errorRef} />
        <TextField label="Email" name="email" type="email" autoComplete="email" error={fieldErrors.email} />
        <PasswordField
          label="Password"
          name="password"
          autoComplete="current-password"
          error={fieldErrors.password}
          show={showPassword}
          onToggle={() => setShowPassword((value) => !value)}
        />
        <button className="w-full rounded-md bg-slate-950 px-4 py-3 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-60 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" disabled={submitting} type="submit">
          {submitting ? "Signing in..." : "Sign in"}
        </button>
        <p className="text-center text-sm text-slate-600">
          New to CampusHub?{" "}
          <Link className="font-semibold text-campushub-teal hover:underline focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={`/register?returnTo=${encodeURIComponent(returnTo)}`}>
            Create an account
          </Link>
        </p>
      </form>
    </AuthCard>
  );
}

export function RegisterForm() {
  const auth = useAuth();
  const router = useRouter();
  const searchParams = useSearchParams();
  const returnTo = safeReturnTo(searchParams.get("returnTo"), "/profile");
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState("");
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const errorRef = useRef<HTMLParagraphElement>(null);

  useEffect(() => {
    if (auth.status === "authenticated") {
      router.replace(returnTo);
    }
  }, [auth.status, returnTo, router]);

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting) {
      return;
    }
    const form = new FormData(event.currentTarget);
    const payload = {
      fullName: String(form.get("fullName") ?? ""),
      email: String(form.get("email") ?? ""),
      password: String(form.get("password") ?? ""),
      confirmPassword: String(form.get("confirmPassword") ?? ""),
      phone: String(form.get("phone") ?? ""),
      department: String(form.get("department") ?? ""),
      year: String(form.get("year") ?? "")
    };
    const errors = validateRegister(payload);
    setFieldErrors(errors);
    setFormError("");
    if (Object.keys(errors).length > 0) {
      return;
    }

    setSubmitting(true);
    try {
      await auth.register(payload);
      router.replace(returnTo);
    } catch (error) {
      const parsed = parseFieldErrors(error);
      setFieldErrors(parsed.fields);
      setFormError(parsed.message);
      window.setTimeout(() => errorRef.current?.focus(), 0);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AuthCard title="Create your account" description="Register with the same fields supported by the CampusHub backend.">
      <form className="space-y-4" onSubmit={submit} noValidate>
        <FormError message={formError} ref={errorRef} />
        <TextField label="Full name" name="fullName" autoComplete="name" error={fieldErrors.fullName} />
        <TextField label="Email" name="email" type="email" autoComplete="email" error={fieldErrors.email} />
        <PasswordField
          label="Password"
          name="password"
          autoComplete="new-password"
          error={fieldErrors.password}
          show={showPassword}
          onToggle={() => setShowPassword((value) => !value)}
        />
        <TextField label="Confirm password" name="confirmPassword" type={showPassword ? "text" : "password"} autoComplete="new-password" error={fieldErrors.confirmPassword} />
        <TextField label="Phone" name="phone" autoComplete="tel" error={fieldErrors.phone} required={false} />
        <TextField label="Department" name="department" error={fieldErrors.department} required={false} />
        <TextField label="Year" name="year" error={fieldErrors.year} required={false} />
        <button className="w-full rounded-md bg-slate-950 px-4 py-3 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-60 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" disabled={submitting} type="submit">
          {submitting ? "Creating account..." : "Create account"}
        </button>
        <p className="text-center text-sm text-slate-600">
          Already registered?{" "}
          <Link className="font-semibold text-campushub-teal hover:underline focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={`/login?returnTo=${encodeURIComponent(returnTo)}`}>
            Sign in
          </Link>
        </p>
      </form>
    </AuthCard>
  );
}

function AuthCard({ title, description, children }: { title: string; description: string; children: React.ReactNode }) {
  return (
    <section className="mx-auto max-w-xl rounded-lg border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
      <h1 className="text-2xl font-semibold text-slate-950">{title}</h1>
      <p className="mt-2 text-sm leading-6 text-slate-600">{description}</p>
      <div className="mt-6">{children}</div>
    </section>
  );
}

function TextField({ label, name, error, type = "text", autoComplete, required = true }: {
  label: string;
  name: string;
  error?: string;
  type?: string;
  autoComplete?: string;
  required?: boolean;
}) {
  const errorId = `${name}-error`;
  return (
    <label className="block">
      <span className="text-sm font-medium text-slate-800">{label}{required ? "" : " (optional)"}</span>
      <input
        aria-describedby={error ? errorId : undefined}
        aria-invalid={Boolean(error)}
        autoComplete={autoComplete}
        className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20"
        name={name}
        type={type}
      />
      {error ? <span className="mt-1 block text-sm text-red-700" id={errorId}>{error}</span> : null}
    </label>
  );
}

function PasswordField({ label, name, error, show, onToggle, autoComplete }: {
  label: string;
  name: string;
  error?: string;
  show: boolean;
  onToggle: () => void;
  autoComplete?: string;
}) {
  const errorId = `${name}-error`;
  return (
    <label className="block">
      <span className="text-sm font-medium text-slate-800">{label}</span>
      <span className="mt-2 flex rounded-md border border-slate-300 bg-white focus-within:border-campushub-teal focus-within:ring-2 focus-within:ring-campushub-teal/20">
        <input
          aria-describedby={error ? errorId : undefined}
          aria-invalid={Boolean(error)}
          autoComplete={autoComplete}
          className="min-w-0 flex-1 rounded-l-md border-0 px-3 py-2 text-sm outline-none"
          name={name}
          type={show ? "text" : "password"}
        />
        <button className="border-l border-slate-300 px-3 text-sm font-semibold text-slate-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" onClick={onToggle} type="button">
          {show ? "Hide" : "Show"}
        </button>
      </span>
      {error ? <span className="mt-1 block text-sm text-red-700" id={errorId}>{error}</span> : null}
    </label>
  );
}

const FormError = forwardRef<HTMLParagraphElement, { message: string }>(function FormError({ message }, ref) {
  if (!message) {
    return null;
  }
  return (
    <p className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700" ref={ref} role="alert" tabIndex={-1}>
      {message}
    </p>
  );
});

const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const phonePattern = /^[+0-9\-()\s]*$/;

function validateLogin(payload: { email: string; password: string }): FieldErrors {
  const errors: FieldErrors = {};
  if (!payload.email.trim()) errors.email = "Email is required";
  else if (!emailPattern.test(payload.email.trim())) errors.email = "Email must be valid";
  if (!payload.password) errors.password = "Password is required";
  else if (payload.password.length < 8 || payload.password.length > 72) errors.password = "Password must be between 8 and 72 characters";
  return errors;
}

function validateRegister(payload: { fullName: string; email: string; password: string; confirmPassword: string; phone: string; department: string; year: string }): FieldErrors {
  const errors = validateLogin(payload);
  const fullName = payload.fullName.trim();
  if (!fullName) errors.fullName = "Full name is required";
  else if (fullName.length < 2 || fullName.length > 150) errors.fullName = "Full name must be between 2 and 150 characters";
  if (payload.password !== payload.confirmPassword) errors.confirmPassword = "Passwords must match";
  if (payload.phone.trim().length > 20) errors.phone = "Phone must be at most 20 characters";
  else if (!phonePattern.test(payload.phone.trim())) errors.phone = "Phone must contain only valid characters";
  if (payload.department.trim().length > 100) errors.department = "Department must be at most 100 characters";
  if (payload.year.trim().length > 50) errors.year = "Year must be at most 50 characters";
  return errors;
}

function parseFieldErrors(error: unknown): { message: string; fields: FieldErrors } {
  if (!(error instanceof ApiClientError)) {
    return { message: "CampusHub is unavailable. Please try again.", fields: {} };
  }
  const fields: FieldErrors = {};
  for (const detail of error.errors) {
    const [field, ...rest] = detail.split(": ");
    if (field && rest.length > 0) {
      fields[field] = rest.join(": ");
    }
  }
  return { message: error.message, fields };
}

function messageFor(error: unknown, fallback: string): string {
  if (error instanceof ApiClientError) {
    return error.message;
  }
  return fallback;
}

export const __authFormTestUtils = {
  validateLogin,
  validateRegister,
  safeReturnTo
};
