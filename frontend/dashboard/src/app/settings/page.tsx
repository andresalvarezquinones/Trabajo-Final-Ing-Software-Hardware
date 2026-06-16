import Link from "next/link";
import { NotificationStrategyForm } from "@/components/settings/NotificationStrategyForm";

export default function SettingsPage() {
  return (
    <div className="flex min-h-screen flex-col">
      <header className="flex items-center border-b border-gray-200 px-6 py-3">
        <Link
          href="/dashboard"
          className="flex items-center gap-2 text-sm text-gray-500 transition-colors hover:text-gray-900"
        >
          <img
            src="/logo-demanda-nintendo.png"
            alt="Demanda de Nintendo"
            className="h-8 w-auto cursor-pointer"
          />
          <span>← Dashboard</span>
        </Link>
      </header>
      <div className="mx-auto flex w-full max-w-lg flex-col gap-6 p-6">
        <div>
          <h1 className="text-xl font-semibold text-gray-900">Configuración</h1>
          <p className="mt-1 text-sm text-gray-500">
            Administrá las opciones del sistema de notificaciones
          </p>
        </div>
        <NotificationStrategyForm />
      </div>
    </div>
  );
}
