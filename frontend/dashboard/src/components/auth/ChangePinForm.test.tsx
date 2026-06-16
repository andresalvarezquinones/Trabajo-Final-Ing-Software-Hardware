import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import ChangePinForm from "./ChangePinForm";

// ── Mock the auth service ──────────────────────────────────────

const mockChangePin = vi.fn();

vi.mock("@/services/auth.service", () => ({
  changePin: (...args: unknown[]) => mockChangePin(...args),
}));

beforeEach(() => {
  mockChangePin.mockReset();
});

// ── Navigation link ────────────────────────────────────────────

describe("ChangePinForm — navigation", () => {
  it("muestra el link 'Volver al dashboard'", () => {
    render(<ChangePinForm />);

    expect(screen.getByText("Volver al dashboard")).toBeInTheDocument();
  });

  it("el link 'Volver al dashboard' apunta a /dashboard", () => {
    render(<ChangePinForm />);

    const link = screen.getByText("Volver al dashboard");
    expect(link).toHaveAttribute("href", "/dashboard");
  });

  it("el link permanece visible despues de submit exitoso", async () => {
    const user = userEvent.setup();
    mockChangePin.mockResolvedValueOnce({
      updatedAt: "2026-06-16T12:00:00.000Z",
    });

    render(<ChangePinForm />);

    await user.type(screen.getByPlaceholderText("PIN actual"), "1234");
    await user.type(screen.getByPlaceholderText("PIN nuevo"), "5678");
    await user.type(screen.getByPlaceholderText("Confirmar PIN nuevo"), "5678");
    await user.click(screen.getByRole("button", { name: "Cambiar PIN" }));

    expect(await screen.findByText("Volver al dashboard")).toBeInTheDocument();
    expect(screen.getByText("Volver al dashboard")).toHaveAttribute("href", "/dashboard");
  });
});

// ── Form structure ─────────────────────────────────────────────

describe("ChangePinForm — estructura", () => {
  it("renderiza los tres campos de PIN", () => {
    render(<ChangePinForm />);

    expect(screen.getByPlaceholderText("PIN actual")).toBeInTheDocument();
    expect(screen.getByPlaceholderText("PIN nuevo")).toBeInTheDocument();
    expect(screen.getByPlaceholderText("Confirmar PIN nuevo")).toBeInTheDocument();
  });

  it("renderiza el boton de submit", () => {
    render(<ChangePinForm />);

    expect(screen.getByRole("button", { name: "Cambiar PIN" })).toBeInTheDocument();
  });
});

// ── Validation ─────────────────────────────────────────────────

describe("ChangePinForm — validacion", () => {
  it("muestra error cuando los campos estan vacios", async () => {
    const user = userEvent.setup();
    render(<ChangePinForm />);

    await user.click(screen.getByRole("button", { name: "Cambiar PIN" }));

    expect(screen.getByText("Todos los campos son obligatorios")).toBeInTheDocument();
  });

  it("muestra error cuando el PIN no es numerico", async () => {
    const user = userEvent.setup();
    render(<ChangePinForm />);

    await user.type(screen.getByPlaceholderText("PIN actual"), "abcd");
    await user.type(screen.getByPlaceholderText("PIN nuevo"), "1234");
    await user.type(screen.getByPlaceholderText("Confirmar PIN nuevo"), "1234");
    await user.click(screen.getByRole("button", { name: "Cambiar PIN" }));

    expect(screen.getByText("El PIN debe ser numérico y tener 4 dígitos")).toBeInTheDocument();
  });

  it("muestra error cuando los PINs nuevos no coinciden", async () => {
    const user = userEvent.setup();
    render(<ChangePinForm />);

    await user.type(screen.getByPlaceholderText("PIN actual"), "1234");
    await user.type(screen.getByPlaceholderText("PIN nuevo"), "5678");
    await user.type(screen.getByPlaceholderText("Confirmar PIN nuevo"), "9999");
    await user.click(screen.getByRole("button", { name: "Cambiar PIN" }));

    expect(screen.getByText("Los PINs nuevos no coinciden")).toBeInTheDocument();
  });
});

// ── Success flow ───────────────────────────────────────────────

describe("ChangePinForm — exito", () => {
  it("muestra mensaje de exito tras cambio exitoso", async () => {
    const user = userEvent.setup();
    mockChangePin.mockResolvedValueOnce({
      updatedAt: "2026-06-16T12:00:00.000Z",
    });

    render(<ChangePinForm />);

    await user.type(screen.getByPlaceholderText("PIN actual"), "1234");
    await user.type(screen.getByPlaceholderText("PIN nuevo"), "5678");
    await user.type(screen.getByPlaceholderText("Confirmar PIN nuevo"), "5678");
    await user.click(screen.getByRole("button", { name: "Cambiar PIN" }));

    expect(await screen.findByText(/PIN cambiado exitosamente/)).toBeInTheDocument();
  });

  it("limpia los campos tras cambio exitoso", async () => {
    const user = userEvent.setup();
    mockChangePin.mockResolvedValueOnce({
      updatedAt: "2026-06-16T12:00:00.000Z",
    });

    render(<ChangePinForm />);

    const oldPinInput = screen.getByPlaceholderText("PIN actual");
    const newPinInput = screen.getByPlaceholderText("PIN nuevo");
    const confirmPinInput = screen.getByPlaceholderText("Confirmar PIN nuevo");

    await user.type(oldPinInput, "1234");
    await user.type(newPinInput, "5678");
    await user.type(confirmPinInput, "5678");
    await user.click(screen.getByRole("button", { name: "Cambiar PIN" }));

    expect(await screen.findByText(/PIN cambiado exitosamente/)).toBeInTheDocument();
    expect(oldPinInput).toHaveValue("");
    expect(newPinInput).toHaveValue("");
    expect(confirmPinInput).toHaveValue("");
  });
});
