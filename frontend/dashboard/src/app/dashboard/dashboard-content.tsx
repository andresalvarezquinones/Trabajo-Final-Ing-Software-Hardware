"use client";

import { DashboardProvider } from "@/context/dashboard-context";
import { DashboardTabs } from "@/components/dashboard/DashboardTabs";

export function DashboardContent() {
  return (
    <DashboardProvider>
      <DashboardTabs />
    </DashboardProvider>
  );
}
