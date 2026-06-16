/**
 * Dashboard route — a React Server Component. Do **not** add `'use client'`.
 *
 * Delegates to the client-side {@link DashboardContent} which wraps the
 * dashboard with polling context and renders data-driven widgets.
 */

import { DashboardContent } from "./dashboard-content";

export default function DashboardPage() {
  return <DashboardContent />;
}
