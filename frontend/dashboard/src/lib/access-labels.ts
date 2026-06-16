/**
 * Centralized mapper for backend codes to human-readable Spanish labels.
 *
 * Covers access event causes and alarm causes used across the dashboard.
 * When a code is not recognized, the raw value is returned as a fallback.
 *
 * @see AccessEventDTO.cause
 * @see AlarmEvent.cause
 */

const CAUSE_LABELS: Record<string, string> = {
  // Access event causes
  INVALID_PIN: "PIN inválido",
  BLOCKED: "Sistema bloqueado",
  SYSTEM_ERROR: "Error del sistema",
  TIMEOUT: "Tiempo expirado",

  // RFID causes
  INVALID_CARD: "Tarjeta inválida",
  MANUAL_LOCK: "Bloqueo manual",
  AUTO_LOCK: "Bloqueo automático",

  // Alarm causes
  BRUTE_FORCE: "Fuerza bruta",
  DOOR_FORCED: "Apertura forzada",
  IR_INTRUSION: "Intrusión detectada",
};

/**
 * Maps a backend cause code to a human-readable Spanish label.
 *
 * - `null` / `undefined` / `empty` → `"—"`
 * - Known code → Spanish label
 * - `DOOR_FORCED` with `method` → "Portón forzado" (PIN) or "Puerta forzada" (RFID)
 * - Unknown code → raw value (safe fallback)
 *
 * @param cause  Backend cause code (e.g. "DOOR_FORCED", "INVALID_PIN")
 * @param method Optional access method (PIN, RFID) — used to differentiate forced-door labels
 */
export function causeLabel(cause: string | null | undefined, method?: string | null): string {
  if (!cause) return "—";

  // DOOR_FORCED: differentiate by method
  if (cause === "DOOR_FORCED") {
    if (method === "PIN") return "Portón forzado";
    if (method === "RFID") return "Puerta forzada";
  }

  return CAUSE_LABELS[cause] ?? cause;
}

/**
 * Maps a backend access method code to a human-readable label.
 *
 * Currently returns the same value for PIN and RFID since those are
 * standard acronyms, but provides a single place to change this
 * across the entire dashboard if needed.
 */
export function methodLabel(method: string): string {
  const labels: Record<string, string> = {
    PIN: "PIN",
    RFID: "RFID",
  };
  return labels[method] ?? method;
}
