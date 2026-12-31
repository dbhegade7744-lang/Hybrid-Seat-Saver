import React, { useEffect, useState } from 'react';
import { api, formatMoney, todayISO } from '../api';
import { IconPower } from '../components/Icons';

export function ManagerView({ notify }) {
  const [date, setDate] = useState(todayISO());
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [togglingId, setTogglingId] = useState(null);
  const [sweeping, setSweeping] = useState(false);

  async function loadSummary(targetDate = date) {
    setLoading(true);
    try {
      const data = await api.getManagerSummary(targetDate);
      setSummary(data);
    } catch (err) {
      notify(err.message, 'error');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadSummary(date);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [date]);

  async function toggleFloor(floor) {
    const nextOpen = !floor.isOpen;
    setTogglingId(floor.id);
    try {
      await api.updateFloorPlan({
        floorId: floor.id,
        planDate: date,
        isOpen: nextOpen,
        notes: nextOpen
          ? 'Opened by manager for demand'
          : 'AC & lights switched OFF to save daily cost',
      });
      notify(
        nextOpen
          ? `${floor.name} opened — AC & lighting active.`
          : `${floor.name} closed — saving ${formatMoney(floor.totalDailyCost, summary.currencySymbol)} today!`,
        'success'
      );
      await loadSummary(date);
    } catch (err) {
      notify(err.message, 'error');
    } finally {
      setTogglingId(null);
    }
  }

  async function runSweep() {
    setSweeping(true);
    try {
      const res = await api.triggerAutoCancel();
      notify(
        res.cancelledCount > 0
          ? `Released ${res.cancelledCount} overdue seat(s): ${res.releasedDesks.join(', ')}`
          : 'Checked all bookings — zero overdue no-shows right now.',
        'success'
      );
      await loadSummary(date);
    } catch (err) {
      notify(err.message, 'error');
    } finally {
      setSweeping(false);
    }
  }

  const maxForecast = Math.max(
    ...(summary?.forecast?.map((d) => d.expectedCount) || [1]),
    60
  );

  return (
    <main className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title">Daily attendance &amp; floor planner</h1>
          <p className="page-subtitle">
            Monitor how many employees are coming today and power off unneeded floors to save AC &amp; lighting.
          </p>
        </div>
        <div className="header-controls">
          <div className="field" style={{ minWidth: 165 }}>
            <label htmlFor="manager-date">Plan Date</label>
            <input
              id="manager-date"
              type="date"
              className="input"
              value={date}
              onChange={(e) => setDate(e.target.value)}
            />
          </div>
          <button
            id="btn-manager-sweep"
            type="button"
            className="btn btn-amber"
            style={{ alignSelf: 'flex-end' }}
            disabled={sweeping}
            onClick={runSweep}
          >
            {sweeping ? 'Checking...' : 'Run 30-Min Auto-Cancel'}
          </button>
        </div>
      </div>

      {loading || !summary ? (
        <div className="panel" style={{ padding: 48, textAlign: 'center', color: 'var(--ink-muted)' }}>
          Loading daily occupancy plan...
        </div>
      ) : (
        <>
          <section className="kpi-strip">
            <div className="kpi-card">
              <div className="kpi-label">Employees Coming</div>
              <div className="kpi-value">{summary.comingCount}</div>
              <div className="kpi-foot">{summary.checkedInCount} checked in · {summary.bookedPendingCheckIn} pending</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">Floors Active</div>
              <div className="kpi-value">{summary.openFloorsCount} / {summary.floors.length}</div>
              <div className="kpi-foot">Recommended: {summary.recommendedOpenFloors} floor(s)</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">Today&apos;s AC &amp; Light Saving</div>
              <div className="kpi-value accent">
                {formatMoney(summary.projectedDailySavings, summary.currencySymbol)}
              </div>
              <div className="kpi-foot">{summary.closedFloorsCount} floor(s) powered off</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">Auto-Cancelled Seats</div>
              <div className="kpi-value danger">{summary.autoCancelledCount}</div>
              <div className="kpi-foot">Missed {summary.graceMinutes}-min check-in</div>
            </div>
          </section>

          <div className="callout-bar">
            <span><strong>Floor Planning Insight:</strong> {summary.recommendationText}</span>
            <span className="status-badge status-open">Target: {summary.recommendedOpenFloors} open floor(s)</span>
          </div>

          <section className="floor-control-grid">
            {summary.floors.map((f) => {
              const used = f.bookedCount + f.checkedInCount;
              const pct = Math.min(100, Math.round((used / Math.max(1, f.totalSeats)) * 100));
              return (
                <article key={f.id} className={`floor-card ${!f.isOpen ? 'is-off' : ''}`}>
                  <div className="floor-card-head">
                    <div>
                      <div className="floor-card-title">{f.name}</div>
                      <div className="floor-card-desc">{f.description}</div>
                    </div>
                    <button
                      id={`toggle-floor-${f.zoneCode}`}
                      type="button"
                      className="switch"
                      style={{ background: 'none', border: 'none', padding: 0 }}
                      disabled={togglingId === f.id}
                      onClick={() => toggleFloor(f)}
                    >
                      <span style={{ color: f.isOpen ? 'var(--brand)' : 'var(--ink-muted)' }}>
                        <IconPower size={13} /> {f.isOpen ? 'ON' : 'OFF'}
                      </span>
                      <span className={`switch-track ${f.isOpen ? 'on' : ''}`}>
                        <span className="switch-thumb" />
                      </span>
                    </button>
                  </div>

                  <div>
                    <div className="floor-metrics-row" style={{ marginBottom: 6 }}>
                      <span>Occupancy: <strong className="mono">{used} / {f.totalSeats}</strong> ({pct}%)</span>
                      <span className="mono">{f.checkedInCount} checked in</span>
                    </div>
                    <div className="meter-track">
                      <div className="meter-fill" style={{ width: `${pct}%`, background: f.isOpen ? 'var(--brand)' : '#A4A097' }} />
                    </div>
                  </div>

                  <div className="floor-metrics-row" style={{ fontSize: 12.5, paddingTop: 6, borderTop: '1px solid var(--border)' }}>
                    <span>
                      Daily utility: <strong className="mono">{formatMoney(f.totalDailyCost, summary.currencySymbol)}</strong>
                      <span style={{ color: 'var(--ink-muted)' }}> (AC {formatMoney(f.acCostPerDay, summary.currencySymbol)} · Lights {formatMoney(f.lightCostPerDay, summary.currencySymbol)})</span>
                    </span>
                    <span className={`status-badge ${f.isOpen ? 'status-open' : 'status-closed'}`}>
                      {f.isOpen ? 'Running' : 'Saving Cost'}
                    </span>
                  </div>
                </article>
              );
            })}
          </section>

          <section className="panel" style={{ marginBottom: 22 }}>
            <div className="panel-header">
              <div>
                <h2 className="panel-title">7-day coming count forecast</h2>
                <p className="panel-subtitle">Click any weekday to adjust floor openings ahead of busy or lean days</p>
              </div>
            </div>
            <div className="panel-body">
              <div className="forecast-bars">
                {summary.forecast.map((d) => {
                  const heightPct = Math.max(4, Math.round((d.expectedCount / maxForecast) * 100));
                  const isLean = d.expectedCount <= 50;
                  return (
                    <button
                      key={d.date}
                      type="button"
                      className="forecast-col"
                      style={{ background: 'none', border: 'none', cursor: 'pointer', padding: 0 }}
                      onClick={() => setDate(d.date)}
                    >
                      <span className="forecast-count">{d.expectedCount}</span>
                      <div className="forecast-bar-area" style={{ borderColor: d.date === date ? 'var(--brand)' : undefined }}>
                        <div className={`forecast-bar ${isLean ? 'lean' : ''}`} style={{ height: `${heightPct}%` }} />
                      </div>
                      <span className="forecast-day" style={{ color: d.date === date ? 'var(--brand)' : undefined, fontWeight: d.date === date ? 700 : 500 }}>
                        {d.dayLabel}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          </section>

          <section className="panel">
            <div className="panel-header">
              <div>
                <h2 className="panel-title">Attendance roster · {summary.date}</h2>
                <p className="panel-subtitle">{summary.bookings.length} total booking record(s) for this date</p>
              </div>
            </div>
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Desk</th>
                    <th>Employee</th>
                    <th>Department</th>
                    <th>Floor</th>
                    <th>Time</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {summary.bookings.slice(0, 20).map((b) => (
                    <tr key={b.id}>
                      <td className="mono" style={{ fontWeight: 600 }}>{b.deskNumber}</td>
                      <td>
                        <div style={{ fontWeight: 600 }}>{b.userName}</div>
                        <div style={{ fontSize: 12, color: 'var(--ink-muted)' }}>{b.employeeCode}</div>
                      </td>
                      <td>{b.userDepartment}</td>
                      <td>{b.floorName.replace(/^Floor (\d+) · /, 'F$1 ')}</td>
                      <td className="mono">{b.startTime}–{b.endTime}</td>
                      <td>
                        <span className={`status-badge status-${b.status.toLowerCase().replace('_', '-')}`}>
                          {b.status.replace('_', ' ')}
                        </span>
                      </td>
                    </tr>
                  ))}
                  {summary.bookings.length === 0 && (
                    <tr>
                      <td colSpan={6} style={{ textAlign: 'center', color: 'var(--ink-muted)', padding: 28 }}>
                        No bookings recorded for this date yet.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}
    </main>
  );
}
