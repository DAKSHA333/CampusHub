import type { Metadata } from "next";
import type React from "react";
import { AuthProvider } from "@/lib/auth/auth-context";
import { AppShell } from "@/components/navigation/app-shell";
import "./globals.css";

export const metadata: Metadata = {
  title: "CampusHub",
  description: "CampusHub student platform frontend"
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <body>
        <AuthProvider>
          <a className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-md focus:bg-white focus:px-4 focus:py-2 focus:text-sm focus:font-semibold focus:text-slate-950 focus:outline focus:outline-2 focus:outline-campushub-teal" href="#main-content">
            Skip to content
          </a>
          <AppShell>{children}</AppShell>
        </AuthProvider>
      </body>
    </html>
  );
}
