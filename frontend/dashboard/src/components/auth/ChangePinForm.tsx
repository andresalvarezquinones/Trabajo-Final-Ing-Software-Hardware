"use client";

import { useState } from "react";
import Link from "next/link";
import { Button, buttonVariants } from "@/components/ui/button";
import { changePin } from "@/services/auth.service";

export default function ChangePinForm() {
  const [oldPin, setOldPin] = useState("");
  const [newPin, setNewPin] = useState("");
  const [confirmPin, setConfirmPin] = useState("");

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  function validate(): string | null {
    if (!oldPin || !newPin || !confirmPin) {
      return "Todos los campos son obligatorios";
    }
    if (!/^\d{4}$/.test(oldPin) || !/^\d{4}$/.test(newPin)) {
      return "El PIN debe ser numérico y tener 4 dígitos";
    }
    if (newPin !== confirmPin) {
      return "Los PINs nuevos no coinciden";
    }
    return null;
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError("");
    setSuccess("");

    const errorMsg = validate();
    if (errorMsg) {
      setError(errorMsg);
      return;
    }

    setLoading(true);

    try {
      const res = await changePin({
        oldPin: Number(oldPin),
        newPin: Number(newPin),
        confirmPin: Number(confirmPin),
      });
      setSuccess(`PIN cambiado exitosamente — ${new Date(res.updatedAt).toLocaleString()}`);
      setOldPin("");
      setNewPin("");
      setConfirmPin("");
    } catch (err) {
      const message = err instanceof Error ? err.message : "Error al cambiar el PIN";
      setError(message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="flex flex-col gap-4 max-w-sm">
      <form onSubmit={handleSubmit} className="flex flex-col gap-4">
        <input
          type="password"
          inputMode="numeric"
          maxLength={4}
          placeholder="PIN actual"
          value={oldPin}
          onChange={(e) => setOldPin(e.target.value)}
        />
        <input
          type="password"
          inputMode="numeric"
          maxLength={4}
          placeholder="PIN nuevo"
          value={newPin}
          onChange={(e) => setNewPin(e.target.value)}
        />
        <input
          type="password"
          inputMode="numeric"
          maxLength={4}
          placeholder="Confirmar PIN nuevo"
          value={confirmPin}
          onChange={(e) => setConfirmPin(e.target.value)}
        />

        <Button type="submit" disabled={loading}>
          {loading ? "Cambiando..." : "Cambiar PIN"}
        </Button>

        {error && <p className="text-red-500 text-sm">{error}</p>}
        {success && <p className="text-green-500 text-sm">{success}</p>}
      </form>

      <Link
        href="/dashboard"
        className={buttonVariants({ variant: "outline", className: "w-full" })}
      >
        Volver al dashboard
      </Link>
    </div>
  );
}
