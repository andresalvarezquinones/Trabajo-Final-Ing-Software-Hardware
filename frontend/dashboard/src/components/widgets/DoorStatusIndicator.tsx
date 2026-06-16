"use client";

import { Lock, DoorOpen, DoorClosed, HelpCircle } from "lucide-react";
import { useAlarmSubscription } from "@/hooks/useAlarmSubscription";
import { PinStatusSubject } from "@/lib/observer";
import { cn } from "@/lib/utils";

export function DoorStatusIndicator() {
  const status = useAlarmSubscription(PinStatusSubject.getInstance());

  if (!status) return null;

  const { pinStatus, doorState, windowMode } = status;

  // Priority 1 — PIN blocked: security hazard, overrides any door state.
  if (pinStatus === "BLOCKED") {
    return (
      <div
        className={cn("flex items-center gap-3 rounded-lg border p-4", "border-red-200 bg-red-50")}
      >
        <div className="flex h-10 w-10 items-center justify-center rounded-full bg-red-100">
          <Lock className="h-5 w-5 text-red-600" />
        </div>
        <div>
          <p className="text-sm font-medium text-red-800">PIN bloqueado</p>
          <p className="text-xs text-red-600">El PIN de seguridad está bloqueado</p>
        </div>
      </div>
    );
  }

  // Priority 2 — Door open: normal operation indicator.
  if (doorState === "OPEN") {
    return (
      <div
        className={cn(
          "flex items-center gap-3 rounded-lg border p-4",
          "border-green-200 bg-green-50"
        )}
      >
        <div className="flex h-10 w-10 items-center justify-center rounded-full bg-green-100">
          <DoorOpen className="h-5 w-5 text-green-600" />
        </div>
        <div>
          <p className="text-sm font-medium text-green-800">Portón abierto</p>
          <p className="text-xs text-green-600">El portón está abierto</p>
        </div>
      </div>
    );
  }

  // Priority 3 — Door closed + PIN active: nominal / safe state.
  if (doorState === "CLOSED" && pinStatus === "ACTIVE") {
    return (
      <div
        className={cn(
          "flex items-center gap-3 rounded-lg border p-4",
          "border-gray-200 bg-gray-50"
        )}
      >
        <div className="flex h-10 w-10 items-center justify-center rounded-full bg-gray-100">
          <DoorClosed className="h-5 w-5 text-gray-600" />
        </div>
        <div>
          <p className="text-sm font-medium text-gray-800">Portón cerrado</p>
          <p className="text-xs text-gray-600">El portón está cerrado con PIN activo</p>
        </div>
      </div>
    );
  }

  // Priority 4 — PIN active but door / window data not available from backend.
  if (pinStatus === "ACTIVE" && doorState === null) {
    return (
      <div
        className={cn(
          "flex items-start gap-3 rounded-lg border p-4",
          "border-amber-200 bg-amber-50"
        )}
      >
        <div className="mt-0.5 flex h-8 w-8 items-center justify-center rounded-full bg-amber-100">
          <HelpCircle className="h-4 w-4 text-amber-600" />
        </div>
        <div className="space-y-1">
          <p className="text-sm font-medium text-amber-800">PIN activo</p>
          <p className="text-xs text-amber-600">
            Estado físico del portón:{" "}
            {doorState === null ? "no disponible" : doorState === "OPEN" ? "abierto" : "cerrado"}
          </p>
          <p className="text-xs text-amber-600">
            Ventana de acceso:{" "}
            {windowMode === null ? "no disponible" : windowMode === "OPEN" ? "abierta" : "cerrada"}
          </p>
        </div>
      </div>
    );
  }

  // No matching state: the data is in an unexpected combination.
  // Render nothing rather than showing misleading information.
  return null;
}
