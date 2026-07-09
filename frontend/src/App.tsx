import { Route, Routes } from "react-router-dom";
import AppLayout from "./ui/AppLayout";
import CompanyDetailPage from "./pages/CompanyDetailPage";
import KnowledgePage from "./pages/KnowledgePage";
import WorkspacesPage from "./pages/WorkspacesPage";
import UnderstandingPage from "./pages/UnderstandingPage";
import RunsPage from "./pages/RunsPage";
import RunResultsPage from "./pages/RunResultsPage";
import SavedProspectsPage from "./pages/SavedProspectsPage";

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<WorkspacesPage />} />
      <Route path="/w/:wsId" element={<AppLayout />}>
        <Route path="knowledge" element={<KnowledgePage />} />
        <Route path="understanding" element={<UnderstandingPage />} />
        <Route path="runs" element={<RunsPage />} />
        <Route path="runs/:runId" element={<RunResultsPage />} />
        <Route path="runs/:runId/companies/:index" element={<CompanyDetailPage />} />
        <Route path="saved-prospects" element={<SavedProspectsPage />} />
      </Route>
    </Routes>
  );
}
