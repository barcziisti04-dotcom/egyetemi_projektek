import { useState } from 'react';
import { Navigate } from 'react-router-dom';
import { useAppSelector } from '../store/hooks';
import { useAllBookingsQuery, useUpdateBookingStatusMutation, type Booking } from '../api/bookings';

const STATUS_LABEL: Record<string, string> = {
  pending:  'Függőben',
  accepted: 'Elfogadva',
  declined: 'Elutasítva',
};

const STATUS_CLASS: Record<string, string> = {
  pending:  'status-pending',
  accepted: 'status-accepted',
  declined: 'status-declined',
};

function AdminBookingCard({ booking, token }: { booking: Booking; token: string }) {
  const [open, setOpen] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; msg: string } | null>(null);
  const updateStatus = useUpdateBookingStatusMutation(token);

  const handleStatus = async (status: 'accepted' | 'declined') => {
    try {
      await updateStatus.mutateAsync({ id: booking.id, status });
      setFeedback({ type: 'ok', msg: status === 'accepted' ? 'Foglalás elfogadva.' : 'Foglalás elutasítva.' });
    } catch (err) {
      setFeedback({ type: 'err', msg: err instanceof Error ? err.message : 'Hiba történt' });
    }
  };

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

          {feedback && (
            <p className={feedback.type === 'ok' ? 'admin-feedback-ok' : 'auth-error'}
               style={{ marginTop: 10 }}>
              {feedback.msg}
            </p>
          )}

          {booking.status === 'pending' && (
            <div className="btn-stack" style={{ marginTop: 12 }}>
              <button
                className="btn btn-primary"
                onClick={() => void handleStatus('accepted')}
                disabled={updateStatus.isPending}
              >
                {updateStatus.isPending ? '...' : 'Elfogadás'}
              </button>
              <button
                className="btn btn-danger"
                onClick={() => void handleStatus('declined')}
                disabled={updateStatus.isPending}
              >
                {updateStatus.isPending ? '...' : 'Elutasítás'}
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
}

export default function AdminBookingsPage() {
  const { user, token } = useAppSelector(state => state.auth);

  if (!user || user.role !== 'admin') return <Navigate to="/" replace />;

  const { data: bookings, isLoading, error } = useAllBookingsQuery(token ?? '');

  const pending   = bookings?.filter(b => b.status === 'pending')  ?? [];
  const processed = bookings?.filter(b => b.status !== 'pending')  ?? [];

  return (
    <div className="page-container">
      <h1 className="page-title">Beérkezett foglalások</h1>

      {isLoading && <p className="timeslot-loading">Betöltés...</p>}
      {error && <p className="timeslot-error">Hiba a foglalások betöltésekor.</p>}

      {bookings && bookings.length === 0 && (
        <div className="empty-state">
          <p className="empty-text">Nincs egyetlen beérkezett foglalás sem.</p>
        </div>
      )}

      {pending.length > 0 && (
        <section className="bookings-section">
          <h2 className="bookings-section-title">Függőben ({pending.length})</h2>
          <div className="bookings-list">
            {pending.map(b => (
              <AdminBookingCard key={b.id} booking={b} token={token ?? ''} />
            ))}
          </div>
        </section>
      )}

      {processed.length > 0 && (
        <section className="bookings-section">
          <h2 className="bookings-section-title">Lezárt foglalások ({processed.length})</h2>
          <div className="bookings-list">
            {processed.map(b => (
              <AdminBookingCard key={b.id} booking={b} token={token ?? ''} />
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
