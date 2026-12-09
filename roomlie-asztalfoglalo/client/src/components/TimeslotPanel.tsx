import { useState, type FormEvent } from 'react';
import { useTimeslotsQuery } from '../api/timeslots';
import { useCreateBookingMutation } from '../api/bookings';
import type { TableItem } from '../types/Table';
import { getTypeName } from '../utils/helpers';
import { useAppSelector } from '../store/hooks';

interface Props {
  table: TableItem;
}

function toDateString(date: Date): string {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

function formatDate(dateStr: string): string {
  const d = new Date(dateStr + 'T00:00:00');
  return d.toLocaleDateString('hu-HU', {
    year: 'numeric', month: 'long', day: 'numeric', weekday: 'short',
  });
}

export default function TimeslotPanel({ table }: Props) {
  const today = toDateString(new Date());
  const [date, setDate] = useState(today);
  const [selectedSlot, setSelectedSlot] = useState<{ startTime: string; endTime: string } | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const { token, user } = useAppSelector(state => state.auth);
  const isUser = user?.role === 'user';

  const { data: timeslots, isLoading, error } = useTimeslotsQuery(table.id, date);
  const createBooking = useCreateBookingMutation(token ?? '');

  const prevDay = () => {
    const d = new Date(date + 'T00:00:00');
    d.setDate(d.getDate() - 1);
    const prev = toDateString(d);
    if (prev >= today) { setDate(prev); setSelectedSlot(null); setSuccessMsg(null); setErrorMsg(null); }
  };

  const nextDay = () => {
    const d = new Date(date + 'T00:00:00');
    d.setDate(d.getDate() + 1);
    setDate(toDateString(d));
    setSelectedSlot(null);
    setSuccessMsg(null);
    setErrorMsg(null);
  };

  const handleSlotClick = (startTime: string, endTime: string, isAvailable: boolean) => {
    if (!isAvailable || !isUser) return;
    setSelectedSlot(prev => prev?.startTime === startTime ? null : { startTime, endTime });
    setSuccessMsg(null);
    setErrorMsg(null);
    createBooking.reset();
  };

  const handleBooking = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (!selectedSlot) return;

    const fd = new FormData(e.currentTarget);
    const name     = (fd.get('name')      as string ?? '').trim();
    const email    = (fd.get('email')     as string ?? '').trim();
    const phone    = (fd.get('phone')     as string ?? '').trim();
    const headcount = Math.max(1, Math.round(Number(fd.get('headcount'))));
    const notes    = (fd.get('notes')     as string ?? '').trim() || undefined;

    setErrorMsg(null);
    try {
      await createBooking.mutateAsync({
        tableId: table.id,
        date,
        startTime: selectedSlot.startTime,
        endTime: selectedSlot.endTime,
        name,
        email,
        phone,
        headcount,
        notes,
      });
      setSuccessMsg(`Sikeres foglalás: ${selectedSlot.startTime}–${selectedSlot.endTime}`);
      setSelectedSlot(null);
      e.currentTarget?.reset();
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'Foglalás sikertelen');
    }
  };

  return (
    <div className="timeslot-panel">
      <h3 className="timeslot-title">{table.name || getTypeName(table.type)}</h3>

      <div className="date-nav">
        <button type="button" className="date-nav-btn" onClick={prevDay} disabled={date === today} aria-label="Előző nap">‹</button>
        <span className="date-nav-label">{formatDate(date)}</span>
        <button type="button" className="date-nav-btn" onClick={nextDay} aria-label="Következő nap">›</button>
      </div>

      {isLoading && <p className="timeslot-loading">Időpontok betöltése...</p>}
      {error && <p className="timeslot-error">Hiba az időpontok betöltésekor.</p>}

      {successMsg && <div className="booking-success">{successMsg}</div>}

      {timeslots && (
        <div className="timeslot-grid">
          {timeslots.map(slot => {
            const isSelected = selectedSlot?.startTime === slot.startTime;
            const clickable = slot.isAvailable && isUser;
            return (
              <button
                key={slot.startTime}
                type="button"
                className={[
                  'timeslot-badge',
                  slot.isAvailable ? 'timeslot-free' : 'timeslot-taken',
                  isSelected ? 'timeslot-selected' : '',
                  clickable ? 'timeslot-clickable' : '',
                ].join(' ')}
                onClick={() => handleSlotClick(slot.startTime, slot.endTime, slot.isAvailable)}
                disabled={!clickable}
              >
                <span className="timeslot-time">{slot.startTime}–{slot.endTime}</span>
                <span className="timeslot-status">
                  {slot.isAvailable ? (isSelected ? '✓ Kiválasztva' : 'Szabad') : 'Foglalt'}
                </span>
              </button>
            );
          })}
        </div>
      )}

      {selectedSlot && isUser && (
        <form className="booking-form" onSubmit={e => void handleBooking(e)}>
          <p className="booking-form-header">
            Foglalás: <strong>{selectedSlot.startTime}–{selectedSlot.endTime}</strong>
          </p>

          <div className="field">
            <label className="field-label">Név</label>
            <input className="field-input" name="name" required autoComplete="name" />
          </div>
          <div className="field">
            <label className="field-label">Email</label>
            <input className="field-input" name="email" type="email" required autoComplete="email" />
          </div>
          <div className="field">
            <label className="field-label">Telefon</label>
            <input className="field-input" name="phone" required autoComplete="tel" />
          </div>
          <div className="field">
            <label className="field-label">Résztvevők száma</label>
            <input className="field-input" name="headcount" type="number" min={1} defaultValue={1} required />
          </div>
          <div className="field">
            <label className="field-label">
              Megjegyzés <span className="field-optional">(opcionális)</span>
            </label>
            <input className="field-input" name="notes" />
          </div>

          {errorMsg && <p className="auth-error">{errorMsg}</p>}

          <div className="btn-stack" style={{ marginTop: 12 }}>
            <button className="btn btn-primary" type="submit" disabled={createBooking.isPending}>
              {createBooking.isPending ? 'Foglalás...' : 'Foglalás megerősítése'}
            </button>
            <button className="btn btn-outline" type="button" onClick={() => { setSelectedSlot(null); setErrorMsg(null); }}>
              Mégse
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
