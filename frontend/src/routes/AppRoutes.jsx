import { Routes, Route, Link } from 'react-router-dom';
import MainLayout from '../components/layout/MainLayout';
import ProtectedRoute from '../components/auth/ProtectedRoute';
import HomePage from '../pages/public/HomePage';
import AboutPage from '../pages/public/AboutPage';
import ContactPage from '../pages/public/ContactPage';
import ReviewsPage from '../pages/public/ReviewsPage';
import ServicesPage from '../pages/public/ServicesPage';
import ServiceDetailsPage from '../pages/public/ServiceDetailsPage';
import StylistsPage from '../pages/public/StylistsPage';
import RegisterPage from '../pages/public/RegisterPage';
import VerifyEmailPage from '../pages/public/VerifyEmailPage';
import LoginPage from '../pages/public/LoginPage';
import AdminLoginPage from '../pages/public/AdminLoginPage';
import CustomerDashboardPage from '../pages/customer/CustomerDashboardPage';
import BookAppointmentPage from '../pages/customer/BookAppointmentPage';
import AdvancePaymentPage from '../pages/customer/AdvancePaymentPage';
import MyAppointmentsPage from '../pages/customer/MyAppointmentsPage';
import BookingDetailsPage from '../pages/customer/BookingDetailsPage';
import PaymentHistoryPage from '../pages/customer/PaymentHistoryPage';
import ProfilePage from '../pages/customer/ProfilePage';
import StaffDashboardPage from '../pages/staff/StaffDashboardPage';
import AdminDashboardPage from '../pages/admin/overview/AdminDashboardPage';
import AdminPaymentsPage from '../pages/admin/payments/AdminPaymentsPage';
import AdminBookingsPage from '../pages/admin/bookings/AdminBookingsPage';
import AdminCancellationsPage from '../pages/admin/bookings/AdminCancellationsPage';
import AdminServicesPage from '../pages/admin/services/AdminServicesPage';
import AdminStaffPage from '../pages/admin/staff/AdminStaffPage';
import AdminHomeServicePage from '../pages/admin/AdminHomeServicePage';
import AdminCustomersPage from '../pages/admin/AdminCustomersPage';
import AdminReportsPage from '../pages/admin/reports/AdminReportsPage';
import AdminNotificationsPage from '../pages/admin/AdminNotificationsPage';
import AdminSettingsPage from '../pages/admin/AdminSettingsPage';

export default function AppRoutes() {
  return (
    <MainLayout>
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/services" element={<ServicesPage />} />
        <Route path="/services/:id" element={<ServiceDetailsPage />} />
        <Route path="/stylists" element={<StylistsPage />} />
        <Route path="/reviews" element={<ReviewsPage />} />
        <Route path="/about" element={<AboutPage />} />
        <Route path="/contact" element={<ContactPage />} />

        <Route path="/register" element={<RegisterPage />} />
        <Route path="/verify-email" element={<VerifyEmailPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/admin/login" element={<AdminLoginPage />} />

        {/* Customer Routes */}
        <Route
          path="/dashboard"
          element={
            <ProtectedRoute allowedRoles={['CUSTOMER', 'ADMIN']}>
              <CustomerDashboardPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/book"
          element={
            <ProtectedRoute allowedRoles={['CUSTOMER', 'ADMIN']}>
              <BookAppointmentPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/bookings/:bookingId/pay"
          element={
            <ProtectedRoute allowedRoles={['CUSTOMER', 'ADMIN']}>
              <AdvancePaymentPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/appointments"
          element={
            <ProtectedRoute allowedRoles={['CUSTOMER', 'ADMIN']}>
              <MyAppointmentsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/bookings/:id"
          element={
            <ProtectedRoute allowedRoles={['CUSTOMER', 'ADMIN']}>
              <BookingDetailsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/payments"
          element={
            <ProtectedRoute allowedRoles={['CUSTOMER', 'ADMIN']}>
              <PaymentHistoryPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/profile"
          element={
            <ProtectedRoute allowedRoles={['CUSTOMER', 'ADMIN']}>
              <ProfilePage />
            </ProtectedRoute>
          }
        />

        {/* Staff Portal */}
        <Route
          path="/staff"
          element={
            <ProtectedRoute allowedRoles={['STAFF', 'ADMIN']} loginPath="/admin/login">
              <StaffDashboardPage />
            </ProtectedRoute>
          }
        />

        {/* Admin Portal */}
        <Route
          path="/admin"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']} loginPath="/admin/login">
              <AdminDashboardPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/payments"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']} loginPath="/admin/login">
              <AdminPaymentsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/bookings"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']} loginPath="/admin/login">
              <AdminBookingsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/cancellations"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']} loginPath="/admin/login">
              <AdminCancellationsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/services"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']} loginPath="/admin/login">
              <AdminServicesPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/staff"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']} loginPath="/admin/login">
              <AdminStaffPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/customers"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']} loginPath="/admin/login">
              <AdminCustomersPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/home-service"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']} loginPath="/admin/login">
              <AdminHomeServicePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/reports"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']} loginPath="/admin/login">
              <AdminReportsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/notifications"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']} loginPath="/admin/login">
              <AdminNotificationsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/settings"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']} loginPath="/admin/login">
              <AdminSettingsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="*"
          element={
            <div className="mx-auto max-w-xl px-4 py-20 text-center">
              <p className="text-xs font-semibold uppercase tracking-widest text-roseDark">404</p>
              <h1 className="mt-2 text-3xl font-semibold text-charcoal">Page Not Found</h1>
              <p className="mt-2 text-sm text-taupe">
                The page you requested does not exist or has moved.
              </p>
              <div className="mt-6 flex justify-center gap-3">
                <Link to="/" className="rounded-full bg-charcoal px-6 py-2.5 text-sm font-medium text-ivory">
                  Go Home
                </Link>
                <Link to="/services" className="rounded-full border border-sand px-6 py-2.5 text-sm font-medium text-charcoal">
                  Browse Services
                </Link>
              </div>
            </div>
          }
        />
      </Routes>
    </MainLayout>
  );
}
