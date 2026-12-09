import { useState } from 'react';
import { Navigate } from 'react-router-dom';
import { useAppSelector } from '../store/hooks';
import { useMyBookingsQuery, type Booking } from '../api/bookings';

const STATUS_LABEL: Record<string, string> = {
  pending: 'Függőben',
  accepted: 'Elfogadva',
  declined: 'Elutasítva',
};

const STATUS_CLASS: Record<string, string> = {
  pending:  'status-pending',
  accepted: 'status-accepted',
  declined: 'status-declined',
};

function BookingCard({ booking }: { booking: Booking }) {
  const [open, setOpen] = useState(false);

  return (
    <div className="booking-card">
      <button className="booking-card-header" onClick={() => setOpen(o => !o)} type="button">
        <div className="booking-card-main">
          <span className="booking-table">{booking.tableName}</span>
          <span className="booking-datetime">
            {booking.date} · {booking.startTime}–{booking.endTime}
          </span>
        </div>
        <div className="booking-card-right">
          <span className={`booking-status ${STATUS_CLASS[booking.status]}`}>
            {STATUS_LABEL[booking.status] ?? booking.status}
          </span>
          <span className="booking-chevron">{open ? '∧' : '∨'}</span>
        </div>
      </button>

      {open && (
        <div className="booking-card-body">
          <div className="detail-rows">
            <div className="detail-row">
              <span className="detail-key">Foglaló neve</span>
              <span className="detail-val">{booking.name}</span>
            </div>
            <div className="detail-row">
              <span className="detail-key">Email</span>
              <span className="detail-val">{booking.email}</span>
            </div>
            <div className="detail-row">
              <span className="detail-key">Telefon</span>
              <span className="detail-val">{booking.phone}</span>
            </div>
            <div className="detail-row">
              <span className="detail-key">Résztvevők</span>
              <span className="detail-val">{booking.headcount} fő</span>
            </div>
            {booking.notes && (
              <div className="detail-row">
                <span className="detail-key">Megjegyzés</span>
                <span className="detail-val">{booking.notes}</span>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

export default function BookingsPage() {
  const { user, token } = useAppSelector(state => state.auth);

  if (!user) return <Navigate to="/login" replace />;

  const { data: bookings, isLoading, error } = useMyBookingsQuery(token ?? '');

  return (
    <div className="page-container">
      <h1 className="page-title">Foglalásaim</h1>
      <p className="page-subtitle">
        {bookings ? `${bookings.length} foglalás` : ''}
      </p>

      {isLoading && <p className="timeslot-loading">Betöltés...</p>}
      {error && <p className="timeslot-error">Hiba a foglalások betöltésekor.</p>}

      {bookings && bookings.length === 0 && (
        <div className="empty-state">
          <p className="empty-text">Még nincs egyetlen foglalásod sem.</p>
        </div>
      )}

      {bookings && bookings.length > 0 && (
        <div className="bookings-list">
          {bookings.map(b => <BookingCard key={b.id} booking={b} />)}
        </div>
      )}
    </div>
  );
}
