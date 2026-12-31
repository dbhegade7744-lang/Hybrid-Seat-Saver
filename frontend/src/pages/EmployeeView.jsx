import React, { useEffect, useMemo, useState } from 'react';
import { api, todayISO } from '../api';
import { IconCheck, IconClock } from '../components/Icons';

function formatCountdown(deadlineIso, nowMs) {
  if (!deadlineIso) return '--:--';
  const diff = new Date(deadlineIso).getTime() - nowMs;
  if (diff <= 0) return '00:00 (Expired)';
  const totalSec = Math.floor(diff / 1000);
  const mins = Math.floor(totalSec / 60);
  const secs = totalSec % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

export function EmployeeView({ user, notify }) {
  const [date, setDate] = useState(todayISO());
  const [floors, setFloors] = useState([]);
  const [selectedFloorId, setSelectedFloorId] = useState(null);
  const [desks, setDesks] = useState([]);
  const [pickedDesk, setPickedDesk] = useState(null);
  const [myBookings, setMyBookings] = useState([]);
  const [startTime, setStartTime] = useState('09:30');
  const [endTime, setEndTime] = useState('18:30');
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [nowMs, setNowMs] = useState(Date.now());

  useEffect(() => {
    const id = setInterval(() => setNowMs(Date.now()), 1000);
    return () => clearInterval(id);
  }, []);

  async function loadData(targetDate = date, floorOverride = selectedFloorId) {
    setLoading(true);
    try {
      const [fl, bookings] = await Promise.all([
        api.getFloors(targetDate),
        api.getMyBookings(),
      ]);
      setFloors(fl);
      setMyBookings(bookings);
      const fid = floorOverride && fl.some((f) => f.id === floorOverride)
        ? floorOverride
        : fl[0]?.id;
      setSelectedFloorId(fid || null);
      if (fid) {
        const dk = await api.getDesks(targetDate, fid);
        setDesks(dk);
      }
    } catch (err) {
      notify(err.message, 'error');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadData(date, selectedFloorId);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [date]);

  async function handleSelectFloor(floorId) {
    setSelectedFloorId(floorId);
    setPickedDesk(null);
    try {
      const dk = await api.getDesks(date, floorId);
      setDesks(dk);
    } catch (err) {
      notify(err.message, 'error');
    }
  }

  const activeBookingForDate = useMemo(() => {
    return myBookings.find(
      (b) => b.bookingDate === date && (b.status === 'BOOKED' || b.status === 'CHECKED_IN')
    );
  }, [myBookings, date]);

  const currentFloor = floors.find((f) => f.id === selectedFloorId);

  const totalOpenSeats = floors.filter((f) => f.isOpen).reduce((s, f) => s + f.totalSeats, 0);
  const totalAvailable = floors.reduce((s, f) => s + f.availableCount, 0);
  const totalOccupied = floors.reduce((s, f) => s + f.bookedCount + f.checkedInCount, 0);
  const closedFloors = floors.filter((f) => !f.isOpen).length;

  async function handleBookDesk() {
    if (!pickedDesk) return;
    setBusy(true);
    try {
      const booking = await api.createBooking({
        deskId: pickedDesk.id,
        bookingDate: date,
        startTime,
        endTime,
      });
      notify(`Seat confirmed! Your desk number is ${booking.deskNumber}. Check in within 30 mins.`, 'success');
      setPickedDesk(null);
      await loadData(date, selectedFloorId);
    } catch (err) {
      notify(err.message, 'error');
    } finally {
      setBusy(false);
    }
  }

  async function handleCheckIn(bookingId) {
    setBusy(true);
    try {
      const b = await api.checkIn(bookingId);
      notify(`Checked in to ${b.deskNumber}. Enjoy your day at the office!`, 'success');
      await loadData(date, selectedFloorId);
    } catch (err) {
      notify(err.message, 'error');
      await loadData(date, selectedFloorId);
    } finally {
      setBusy(false);
    }
  }

  async function handleCancel(bookingId) {
    setBusy(true);
    try {
      const b = await api.cancelBooking(bookingId);
      notify(`Released seat ${b.deskNumber} back to the pool.`, 'success');
      await loadData(date, selectedFloorId);
    } catch (err) {
      notify(err.message, 'error');
    } finally {
      setBusy(false);
    }
  }

  async function handleSimulateOverdueAndSweep(bookingId) {
    setBusy(true);
    try {
      await api.simulateOverdue(bookingId);
      const result = await api.triggerAutoCancel();
      if (result.cancelledCount > 0) {
        notify(`30-min rule triggered! Auto-cancelled: ${result.releasedDesks.join(', ')}. Seat is now free for others.`, 'success');
      } else {
        notify('Auto-cancel sweep ran. No expired bookings found.', 'success');
      }
      await loadData(date, selectedFloorId);
    } catch (err) {
      notify(err.message, 'error');
    } finally {
      setBusy(false);
    }
  }

  function deskClassName(d) {
    if (pickedDesk?.id === d.id) return 'desk-tile desk-picked';
    if (d.status === 'YOUR_BOOKING') return 'desk-tile desk-your-booking';
    if (d.status === 'AVAILABLE') return 'desk-tile desk-available';
    if (d.status === 'CHECKED_IN') return 'desk-tile desk-checked-in';
    if (d.status === 'FLOOR_CLOSED') return 'desk-tile desk-closed';
    return 'desk-tile desk-booked';
  }

  return (
    <main className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title">Book your desk</h1>
          <p className="page-subtitle">
            Reserve a seat in advance on an active floor. Unconfirmed seats auto-cancel after 30 minutes.
          </p>
        </div>
        <div className="header-controls">
          <div className="field" style={{ minWidth: 170 }}>
            <label htmlFor="booking-date">Office Date</label>
            <input
              id="booking-date"
              type="date"
              className="input"
              min={todayISO()}
              value={date}
              onChange={(e) => {
                setDate(e.target.value);
                setPickedDesk(null);
              }}
            />
          </div>
        </div>
      </div>

      <section className="kpi-strip">
        <div className="kpi-card">
          <div className="kpi-label">Available Seats</div>
          <div className="kpi-value accent">{totalAvailable}</div>
          <div className="kpi-foot">Ready to book on open floors</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Booked / Coming</div>
          <div className="kpi-value">{totalOccupied}</div>
          <div className="kpi-foot">Out of {totalOpenSeats} active seats</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Floors Powered Off</div>
          <div className="kpi-value">{closedFloors} / {floors.length || 4}</div>
          <div className="kpi-foot">AC &amp; lights saved today</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Your Desk Number</div>
          <div className="kpi-value accent">{activeBookingForDate ? activeBookingForDate.deskNumber : '—'}</div>
          <div className="kpi-foot">
            {activeBookingForDate ? activeBookingForDate.status.replace('_', ' ') : `No booking for ${date}`}
          </div>
        </div>
      </section>

      <div className="booking-grid">
        {/* LEFT: Interactive Floor Map */}
        <section className="panel">
          <div className="panel-header">
            <div>
              <h2 className="panel-title">Interactive floor map</h2>
              <p className="panel-subtitle">
                {currentFloor
                  ? currentFloor.isOpen
                    ? `${currentFloor.name} · ${currentFloor.availableCount} free of ${currentFloor.totalSeats} seats`
                    : `${currentFloor.name} is CLOSED (AC & lights OFF to save cost)`
                  : 'Select a floor to browse desks'}
              </p>
            </div>
            {currentFloor && (
              <span className={`status-badge ${currentFloor.isOpen ? 'status-open' : 'status-closed'}`}>
                {currentFloor.isOpen ? 'AC & Lights ON' : 'Floor Closed'}
              </span>
            )}
          </div>

          <div className="panel-body">
            <div className="floor-selector">
              {floors.map((f) => (
                <button
                  key={f.id}
                  id={`floor-tab-${f.zoneCode}`}
                  type="button"
                  className={`floor-tab ${f.id === selectedFloorId ? 'selected' : ''} ${!f.isOpen ? 'closed' : ''}`}
                  onClick={() => handleSelectFloor(f.id)}
                >
                  <div className="floor-tab-top">
                    <span className="floor-tab-code">{f.zoneCode}</span>
                    <span className={`status-badge ${f.isOpen ? 'status-open' : 'status-closed'}`} style={{ padding: '1px 6px', fontSize: 10 }}>
                      {f.isOpen ? 'Open' : 'Off'}
                    </span>
                  </div>
                  <div className="floor-tab-name">{f.name.replace(/^Floor \d+ · /, '')}</div>
                  <div className="floor-tab-meta">
                    {f.isOpen ? `${f.availableCount}/${f.totalSeats} free` : 'Power saved'}
                  </div>
                </button>
              ))}
            </div>

            <div className="floor-plan-wrap">
              <div className="floor-orientation">
                <span>Window Side · Natural Light</span>
                <span>Entry / Elevators →</span>
              </div>

              {loading ? (
                <div style={{ padding: 40, textAlign: 'center', color: 'var(--ink-muted)' }}>
                  Loading floor seats...
                </div>
              ) : (
                <div className="desk-matrix">
                  {desks.map((d) => {
                    const selectable = d.status === 'AVAILABLE';
                    return (
                      <button
                        key={d.id}
                        id={`desk-${d.deskNumber}`}
                        type="button"
                        className={deskClassName(d)}
                        disabled={!selectable}
                        title={
                          d.status === 'AVAILABLE'
                            ? `${d.deskNumber} — ${d.amenities}`
                            : d.status === 'FLOOR_CLOSED'
                              ? 'Floor closed to save AC & lights'
                              : `${d.deskNumber} — ${d.status.replace('_', ' ')}${d.bookedByName ? ` (${d.bookedByName})` : ''}`
                        }
                        onClick={() => selectable && setPickedDesk(d)}
                      >
                        <span className="desk-code">{d.deskNumber}</span>
                        <span className="desk-zone">
                          {d.status === 'YOUR_BOOKING'
                            ? 'Your Seat'
                            : d.status === 'FLOOR_CLOSED'
                              ? 'Power Off'
                              : d.status === 'CHECKED_IN'
                                ? 'In Office'
                                : d.status === 'BOOKED'
                                  ? 'Reserved'
                                  : d.zoneLabel.split(' ')[0]}
                        </span>
                      </button>
                    );
                  })}
                </div>
              )}

              <div className="legend-row">
                <span className="legend-item">
                  <span className="legend-swatch" style={{ background: 'var(--brand-soft)', borderColor: 'var(--brand-border)' }} /> Available
                </span>
                <span className="legend-item">
                  <span className="legend-swatch" style={{ background: 'var(--brand)', borderColor: 'var(--brand)' }} /> Selected
                </span>
                <span className="legend-item">
                  <span className="legend-swatch" style={{ background: 'var(--amber-soft)', borderColor: 'var(--amber)' }} /> Your Booking
                </span>
                <span className="legend-item">
                  <span className="legend-swatch" style={{ background: '#ECEEF2', borderColor: '#C7CDD6' }} /> Checked In
                </span>
                <span className="legend-item">
                  <span className="legend-swatch" style={{ background: 'var(--surface-muted)' }} /> Reserved
                </span>
              </div>
            </div>
          </div>
        </section>

        {/* RIGHT: Active Desk Pass / Booking Confirmation */}
        <aside className="panel">
          <div className="panel-header">
            <div>
              <h2 className="panel-title">Your desk pass</h2>
              <p className="panel-subtitle">Booking details &amp; 30-min check-in</p>
            </div>
          </div>

          <div className="panel-body">
            {activeBookingForDate ? (
              <>
                <div className="desk-pass">
                  <div className="desk-pass-eyebrow">Assigned Desk Number</div>
                  <div className="desk-pass-number" id="assigned-desk-number">
                    {activeBookingForDate.deskNumber}
                  </div>
                  <div className="desk-pass-meta">
                    {activeBookingForDate.floorName} · {activeBookingForDate.zoneLabel}
                  </div>
                  <div className="desk-pass-meta" style={{ fontSize: 12.5, opacity: 0.85 }}>
                    {activeBookingForDate.bookingDate} · {activeBookingForDate.startTime} – {activeBookingForDate.endTime}
                  </div>

                  {activeBookingForDate.status === 'BOOKED' ? (
                    <div className="countdown-box">
                      <span className="countdown-label">
                        <IconClock size={14} /> Check-in window left
                      </span>
                      <span className="countdown-timer">
                        {formatCountdown(activeBookingForDate.checkInDeadline, nowMs)}
                      </span>
                    </div>
                  ) : (
                    <div className="countdown-box">
                      <span className="countdown-label">Status</span>
                      <span className="countdown-timer" style={{ fontSize: 15 }}>
                        <IconCheck size={15} /> Checked In
                      </span>
                    </div>
                  )}
                </div>

                <div className="action-stack">
                  {activeBookingForDate.status === 'BOOKED' && (
                    <button
                      id="btn-checkin"
                      type="button"
                      className="btn btn-primary btn-block"
                      disabled={busy}
                      onClick={() => handleCheckIn(activeBookingForDate.id)}
                    >
                      <IconCheck size={16} /> Check In Now
                    </button>
                  )}
                  <button
                    id="btn-cancel-booking"
                    type="button"
                    className="btn btn-danger-ghost btn-block"
                    disabled={busy}
                    onClick={() => handleCancel(activeBookingForDate.id)}
                  >
                    Release Seat Early
                  </button>
                </div>

                {activeBookingForDate.status === 'BOOKED' && (
                  <div className="demo-box">
                    <div className="demo-box-title">Demo: 30-Min Auto-Cancel Rule</div>
                    <p>
                      Instead of waiting 30 minutes, simulate a missed check-in and run the Spring Boot scheduler sweep now.
                    </p>
                    <button
                      id="btn-demo-autocancel"
                      type="button"
                      className="btn btn-amber btn-sm btn-block"
                      disabled={busy}
                      onClick={() => handleSimulateOverdueAndSweep(activeBookingForDate.id)}
                    >
                      Simulate No-Show &amp; Auto-Cancel
                    </button>
                  </div>
                )}
              </>
            ) : pickedDesk ? (
              <>
                <div style={{ padding: 18, background: 'var(--brand-soft)', border: '1px solid var(--brand-border)', borderRadius: 'var(--radius-md)', marginBottom: 16 }}>
                  <div style={{ fontSize: 11.5, fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.06em', color: 'var(--brand)' }}>
                    Selected Desk
                  </div>
                  <div className="mono" style={{ fontSize: 30, fontWeight: 600, color: 'var(--brand)', marginTop: 2 }}>
                    {pickedDesk.deskNumber}
                  </div>
                  <div style={{ fontSize: 13.5, color: 'var(--ink)', marginTop: 4 }}>{pickedDesk.floorName}</div>
                  <div style={{ fontSize: 12.5, color: 'var(--ink-secondary)', marginTop: 4 }}>{pickedDesk.amenities}</div>
                </div>

                <div className="form-grid" style={{ marginBottom: 16 }}>
                  <div className="field">
                    <label htmlFor="start-time">Start Time</label>
                    <input
                      id="start-time"
                      type="time"
                      className="input"
                      value={startTime}
                      onChange={(e) => setStartTime(e.target.value)}
                    />
                  </div>
                  <div className="field">
                    <label htmlFor="end-time">End Time</label>
                    <input
                      id="end-time"
                      type="time"
                      className="input"
                      value={endTime}
                      onChange={(e) => setEndTime(e.target.value)}
                    />
                  </div>
                </div>

                <p style={{ fontSize: 12.5, color: 'var(--ink-muted)', marginBottom: 14 }}>
                  Rule: Please check in within <strong>30 minutes</strong> of arrival time or your desk automatically releases for colleagues.
                </p>

                <button
                  id="btn-confirm-booking"
                  type="button"
                  className="btn btn-primary btn-block"
                  disabled={busy}
                  onClick={handleBookDesk}
                >
                  {busy ? 'Booking...' : `Confirm Desk ${pickedDesk.deskNumber}`}
                </button>
              </>
            ) : (
              <div style={{ textAlign: 'center', padding: '28px 10px', color: 'var(--ink-muted)' }}>
                <p style={{ fontWeight: 600, color: 'var(--ink-secondary)', marginBottom: 6 }}>No desk selected yet</p>
                <p style={{ fontSize: 13.5 }}>
                  Click any green available seat on the floor map to reserve your Desk Number for <strong>{date}</strong>.
                </p>
              </div>
            )}
          </div>
        </aside>
      </div>

      {/* Booking History Table */}
      <section className="panel" style={{ marginTop: 22 }}>
        <div className="panel-header">
          <div>
            <h2 className="panel-title">My recent bookings</h2>
            <p className="panel-subtitle">Includes active passes, check-ins, and auto-cancelled seats</p>
          </div>
        </div>
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Desk</th>
                <th>Floor</th>
                <th>Date</th>
                <th>Shift</th>
                <th>Status</th>
                <th>Note</th>
              </tr>
            </thead>
            <tbody>
              {myBookings.slice(0, 8).length === 0 ? (
                <tr>
                  <td colSpan={6} style={{ textAlign: 'center', color: 'var(--ink-muted)', padding: 28 }}>
                    You haven&apos;t booked any desks yet.
                  </td>
                </tr>
              ) : (
                myBookings.slice(0, 8).map((b) => (
                  <tr key={b.id}>
                    <td className="mono" style={{ fontWeight: 600 }}>{b.deskNumber}</td>
                    <td>{b.floorName}</td>
                    <td className="mono">{b.bookingDate}</td>
                    <td className="mono">{b.startTime}–{b.endTime}</td>
                    <td>
                      <span className={`status-badge status-${b.status.toLowerCase().replace('_', '-')}`}>
                        {b.status.replace('_', ' ')}
                      </span>
                    </td>
                    <td style={{ color: 'var(--ink-muted)', fontSize: 12.5 }}>
                      {b.cancellationReason || (b.checkInTime ? `Checked in ${b.checkInTime.slice(11, 16)}` : 'Pending check-in')}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>
    </main>
  );
}
