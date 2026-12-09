import { createBrowserRouter, createRoutesFromElements, Route } from 'react-router-dom';
import RootLayout from './layout/RootLayout';
import RoomPage from './pages/RoomPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import BookingsPage from './pages/BookingsPage';
import AdminBookingsPage from './pages/AdminBookingsPage';
import AddTablePage from './pages/AddTablePage';

const NotFound = (
  <div className="page-container">
    <h1 className="page-title">404</h1>
    <p className="empty-text">Az oldal nem található.</p>
  </div>
);

export const router = createBrowserRouter(
  createRoutesFromElements(
    <Route element={<RootLayout />}>
      <Route path="/" element={<RoomPage />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/bookings" element={<BookingsPage />} />
      <Route path="/admin/add-table" element={<AddTablePage />} />
      <Route path="/admin/bookings" element={<AdminBookingsPage />} />
      <Route path="*" element={NotFound} />
    </Route>
  )
);
