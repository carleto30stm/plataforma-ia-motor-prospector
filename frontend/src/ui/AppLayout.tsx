import { Outlet, useParams } from "react-router-dom";
import Sidebar from "./Sidebar";

export default function AppLayout() {
  const { wsId } = useParams<{ wsId: string }>();
  return (
    <div className="flex min-h-screen max-md:flex-col">
      <Sidebar wsId={wsId!} />
      <main className="min-w-0 flex-1 p-6">
        <Outlet />
      </main>
    </div>
  );
}
