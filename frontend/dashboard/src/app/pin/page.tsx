import Link from "next/link";
import ChangePinForm from "@/components/auth/ChangePinForm";

export default function PinPage() {
  return (
    <div className="flex flex-col min-h-screen">
      <header className="flex items-center border-b border-gray-200 px-6 py-3">
        <Link
          href="/dashboard"
          className="flex items-center gap-2 text-sm text-gray-500 hover:text-gray-900 transition-colors"
        >
          <img
            src="/logo-demanda-nintendo.png"
            alt="Demanda de Nintendo"
            className="h-8 w-auto cursor-pointer"
          />
          <span>← Dashboard</span>
        </Link>
      </header>
      <div className="flex justify-center items-center flex-1 p-6">
        <ChangePinForm />
      </div>
    </div>
  );
}
