import { lazy, Suspense } from 'react';
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { AuthProvider } from '@/hooks/useAuth';
import { ToastProvider } from '@/hooks/useToast';
import Layout from '@/components/layout/Layout';

// Lazy pages
const HomePage = lazy(() => import('@/pages/HomePage'));
const ResourceList = lazy(() => import('@/pages/ResourceList'));
const ResourceDetail = lazy(() => import('@/pages/ResourceDetail'));
const WorksGallery = lazy(() => import('@/pages/WorksGallery'));
const WorkDetail = lazy(() => import('@/pages/WorkDetail'));
const WorkSubmit = lazy(() => import('@/pages/WorkSubmit'));
const UploadPage = lazy(() => import('@/pages/UploadPage'));
const SearchPage = lazy(() => import('@/pages/SearchPage'));
const ProfilePage = lazy(() => import('@/pages/ProfilePage'));
const PptDesigner = lazy(() => import('@/pages/PptDesigner'));
const CompetitionList = lazy(() => import('@/pages/CompetitionList'));
const CompetitionDetail = lazy(() => import('@/pages/CompetitionDetail'));
const CompetitionResults = lazy(() => import('@/pages/competition/CompetitionResults'));

// Admin
const AdminDashboard = lazy(() => import('@/pages/admin/Dashboard'));
const ReviewQueue = lazy(() => import('@/pages/admin/ReviewQueue'));
const AuditLogPage = lazy(() => import('@/pages/admin/AuditLog'));
const CompetitionManage = lazy(() => import('@/pages/admin/CompetitionManage'));

function Loading() {
  return <div className="wrap py-10"><div className="loading" /></div>;
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <ToastProvider>
          <Suspense fallback={<Loading />}>
            <Routes>
              {/* Main layout */}
              <Route element={<Layout />}>
                <Route path="/" element={<HomePage />} />
                <Route path="/resources" element={<ResourceList />} />
                <Route path="/resources/:id" element={<ResourceDetail />} />
                <Route path="/works" element={<WorksGallery />} />
                <Route path="/works/:id" element={<WorkDetail />} />
                <Route path="/upload" element={<UploadPage />} />
                <Route path="/upload/work" element={<WorkSubmit />} />
                <Route path="/search" element={<SearchPage />} />
                <Route path="/profile" element={<ProfilePage />} />
                <Route path="/ppt-designer" element={<PptDesigner />} />
                <Route path="/competition" element={<CompetitionList />} />
                <Route path="/competition/:id" element={<CompetitionDetail />} />
                <Route path="/competition/:id/results" element={<CompetitionResults />} />

                {/* Admin */}
                <Route path="/admin/dashboard" element={<AdminDashboard />} />
                <Route path="/admin/review" element={<ReviewQueue />} />
                <Route path="/admin/audit" element={<AuditLogPage />} />
                <Route path="/admin/competition" element={<CompetitionManage />} />
              </Route>
            </Routes>
          </Suspense>
        </ToastProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}
