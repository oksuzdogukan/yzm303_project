import { BrowserRouter, Route, Routes } from 'react-router'
import Layout from './components/Layout'
import RequireAdmin from './components/RequireAdmin'
import RequireBuyer from './components/RequireBuyer'
import RequireLogin from './components/RequireLogin'
import HomePage from './pages/HomePage'
import AdminPage from './pages/admin/AdminPage'
import LoginPage from './pages/auth/LoginPage'
import RegisterPage from './pages/auth/RegisterPage'
import TeamPage from './pages/organization/TeamPage'
import CompanyProfilePage from './pages/organization/CompanyProfilePage'
import AssessmentDetailPage from './pages/assessments/AssessmentDetailPage'
import AssessmentListPage from './pages/assessments/AssessmentListPage'
import DocumentsPage from './pages/documents/DocumentsPage'
import ComparePage from './pages/search/ComparePage'
import SupplierSearchPage from './pages/search/SupplierSearchPage'
import CriteriaSetListPage from './pages/criteria/CriteriaSetListPage'
import CriteriaSetPage from './pages/criteria/CriteriaSetPage'
import NotificationsPage from './pages/notifications/NotificationsPage'

/** All pages and their URLs. Each module adds its own routes here (e.g. /login, /documents). */
export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<HomePage />} />
          <Route path="login" element={<LoginPage />} />
          <Route path="register" element={<RegisterPage />} />
          <Route path="team" element={<RequireLogin><TeamPage /></RequireLogin>} />
          <Route path="company" element={<RequireLogin><CompanyProfilePage /></RequireLogin>} />
          <Route path="assessments" element={<RequireLogin><AssessmentListPage /></RequireLogin>} />
          <Route path="assessments/:id" element={<RequireLogin><AssessmentDetailPage /></RequireLogin>} />
          <Route path="documents" element={<RequireLogin><DocumentsPage /></RequireLogin>} />
          <Route path="suppliers" element={<RequireLogin><SupplierSearchPage /></RequireLogin>} />
          <Route path="suppliers/compare" element={<RequireLogin><ComparePage /></RequireLogin>} />
          <Route path="criteria" element={<RequireBuyer><CriteriaSetListPage /></RequireBuyer>} />
          <Route path="criteria/:setId" element={<RequireBuyer><CriteriaSetPage /></RequireBuyer>} />
          <Route path="admin" element={<RequireAdmin><AdminPage /></RequireAdmin>} />
          <Route path="notifications" element={<RequireLogin><NotificationsPage /></RequireLogin>} />
          <Route path="*" element={<p>Page not found.</p>} />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
