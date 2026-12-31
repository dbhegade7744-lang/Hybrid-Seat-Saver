import React, { useEffect, useState } from 'react';
import { api, formatMoney } from '../api';
import { IconDownload } from '../components/Icons';

export function AdminView({ notify }) {
  const now = new Date();
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [report, setReport] = useState(null);
  const [config, setConfig] = useState(null);
  const [savingConfig, setSavingConfig] = useState(false);
  const [loading, setLoading] = useState(true);

  async function loadAll(y = year, m = month) {
    setLoading(true);
    try {
      const [rep, cfg] = await Promise.all([
        api.getMonthlyReport(y, m),
        api.getCostConfig(),
      ]);
      setReport(rep);
      setConfig(cfg);
    } catch (err) {
      notify(err.message, 'error');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadAll(year, month);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [year, month]);

  async function handleSaveConfig(e) {
    e.preventDefault();
    setSavingConfig(true);
    try {
      await api.updateCostConfig({
        currencySymbol: config.currencySymbol,
        monthlySeatLeaseCost: Number(config.monthlySeatLeaseCost),
        acCostPerFloorDay: Number(config.acCostPerFloorDay),
        lightCostPerFloorDay: Number(config.lightCostPerFloorDay),
        housekeepingCostPerFloorDay: Number(config.housekeepingCostPerFloorDay),
        noShowGraceMinutes: Number(config.noShowGraceMinutes),
        workingDaysPerMonth: Number(config.workingDaysPerMonth),
        co2KgPerFloorDaySaved: Number(config.co2KgPerFloorDaySaved),
      });
      notify('Cost rates updated & monthly report recalculated!', 'success');
      await loadAll(year, month);
    } catch (err) {
      notify(err.message, 'error');
    } finally {
      setSavingConfig(false);
    }
  }

  async function handleDownloadCsv() {
    try {
      await api.downloadMonthlyCsv(year, month);
      notify('Monthly money-saved CSV downloaded.', 'success');
    } catch (err) {
      notify(err.message, 'error');
    }
  }

  const maxDailySaving = Math.max(
    ...(report?.dailyTrend?.map((d) => d.totalSaved) || [1]),
    1
  );

  const sym = report?.currencySymbol || '₹';

  return (
    <main className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title">Monthly money-saved report</h1>
          <p className="page-subtitle">
            Executive breakdown of AC, lighting, housekeeping, and seat-lease savings across your hybrid office.
          </p>
        </div>
        <div className="header-controls">
          <select
            id="report-month"
            className="select"
            value={month}
            onChange={(e) => setMonth(Number(e.target.value))}
          >
            {Array.from({ length: 12 }, (_, i) => (
              <option key={i + 1} value={i + 1}>
                {new Date(2026, i, 1).toLocaleString('en-US', { month: 'long' })}
              </option>
            ))}
          </select>
          <select
            id="report-year"
            className="select"
            value={year}
            onChange={(e) => setYear(Number(e.target.value))}
          >
            {[2025, 2026, 2027].map((y) => (
              <option key={y} value={y}>{y}</option>
            ))}
          </select>
          <button
            id="btn-export-csv"
            type="button"
            className="btn btn-primary"
            onClick={handleDownloadCsv}
          >
            <IconDownload size={15} /> Export CSV
          </button>
        </div>
      </div>

      {loading || !report ? (
        <div className="panel" style={{ padding: 48, textAlign: 'center', color: 'var(--ink-muted)' }}>
          Calculating monthly savings...
        </div>
      ) : (
        <>
          <section className="kpi-strip">
            <div className="kpi-card">
              <div className="kpi-label">Grand Total Saved</div>
              <div className="kpi-value accent" id="grand-total-saved">
                {formatMoney(report.grandTotalMoneySaved, sym)}
              </div>
              <div className="kpi-foot">{report.monthLabel} ({report.totalWorkingDaysRecorded} working days)</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">AC &amp; Lights Saved</div>
              <div className="kpi-value accent">
                {formatMoney(report.totalUtilityMoneySaved, sym)}
              </div>
              <div className="kpi-foot">{report.totalFloorDaysClosed} floor-day(s) powered off</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">Avg Daily Attendance</div>
              <div className="kpi-value">{report.averageDailyAttendance.toFixed(1)}</div>
              <div className="kpi-foot">{report.utilizationPercent.toFixed(1)}% of {report.totalCapacitySeats} seats used</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">Seats Auto-Released</div>
              <div className="kpi-value amber">{report.seatsRecoveredByAutoCancel}</div>
              <div className="kpi-foot">Saved {report.co2KgSaved.toFixed(1)} kg CO₂ emissions</div>
            </div>
          </section>

          <div className="two-col-grid">
            {/* Savings Breakdown */}
            <section className="panel">
              <div className="panel-header">
                <div>
                  <h2 className="panel-title">Savings breakdown</h2>
                  <p className="panel-subtitle">Baseline utility spend: {formatMoney(report.totalBaselineUtilityCost, sym)}</p>
                </div>
              </div>
              <div className="panel-body">
                {[
                  { label: 'Air Conditioning (HVAC)', value: report.totalAcSaved, color: 'var(--brand)' },
                  { label: 'Lighting & Plug Loads', value: report.totalLightSaved, color: '#398374' },
                  { label: 'Housekeeping & Upkeep', value: report.totalHousekeepingSaved, color: '#6AA498' },
                  { label: `Lease Right-Sizing (rec. ${Math.round(report.recommendedSeatsRightSized)} seats)`, value: report.optimizedSeatLeaseSavings, color: 'var(--amber)' },
                ].map((item) => {
                  const pct = report.grandTotalMoneySaved > 0
                    ? Math.round((item.value / report.grandTotalMoneySaved) * 100)
                    : 0;
                  return (
                    <div key={item.label} className="breakdown-row">
                      <div className="breakdown-label-row">
                        <span style={{ fontWeight: 500 }}>{item.label}</span>
                        <span className="mono" style={{ fontWeight: 600 }}>
                          {formatMoney(item.value, sym)} ({pct}%)
                        </span>
                      </div>
                      <div className="meter-track">
                        <div className="meter-fill" style={{ width: `${pct}%`, background: item.color }} />
                      </div>
                    </div>
                  );
                })}

                <div style={{ marginTop: 20, paddingTop: 14, borderTop: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <span style={{ fontWeight: 600 }}>Actual utility bill (after floor closure)</span>
                  <span className="mono" style={{ fontWeight: 700, fontSize: 16 }}>
                    {formatMoney(report.actualUtilityCost, sym)}
                  </span>
                </div>
              </div>
            </section>

            {/* Editable Cost Rates */}
            <section className="panel">
              <div className="panel-header">
                <div>
                  <h2 className="panel-title">Cost &amp; policy rates</h2>
                  <p className="panel-subtitle">Adjust utility costs or no-show grace period</p>
                </div>
              </div>
              <div className="panel-body">
                {config && (
                  <form onSubmit={handleSaveConfig}>
                    <div className="form-grid" style={{ marginBottom: 14 }}>
                      <div className="field">
                        <label>AC Cost / Floor / Day ({sym})</label>
                        <input
                          type="number"
                          className="input mono"
                          value={config.acCostPerFloorDay}
                          onChange={(e) => setConfig({ ...config, acCostPerFloorDay: e.target.value })}
                        />
                      </div>
                      <div className="field">
                        <label>Lights Cost / Floor / Day ({sym})</label>
                        <input
                          type="number"
                          className="input mono"
                          value={config.lightCostPerFloorDay}
                          onChange={(e) => setConfig({ ...config, lightCostPerFloorDay: e.target.value })}
                        />
                      </div>
                      <div className="field">
                        <label>Housekeeping / Floor / Day ({sym})</label>
                        <input
                          type="number"
                          className="input mono"
                          value={config.housekeepingCostPerFloorDay}
                          onChange={(e) => setConfig({ ...config, housekeepingCostPerFloorDay: e.target.value })}
                        />
                      </div>
                      <div className="field">
                        <label>Seat Lease / Month ({sym})</label>
                        <input
                          type="number"
                          className="input mono"
                          value={config.monthlySeatLeaseCost}
                          onChange={(e) => setConfig({ ...config, monthlySeatLeaseCost: e.target.value })}
                        />
                      </div>
                      <div className="field">
                        <label>Auto-Cancel Grace (mins)</label>
                        <input
                          type="number"
                          min={5}
                          max={180}
                          className="input mono"
                          value={config.noShowGraceMinutes}
                          onChange={(e) => setConfig({ ...config, noShowGraceMinutes: e.target.value })}
                        />
                      </div>
                      <div className="field">
                        <label>CO₂ Saved / Closed Floor (kg)</label>
                        <input
                          type="number"
                          step="0.5"
                          className="input mono"
                          value={config.co2KgPerFloorDaySaved}
                          onChange={(e) => setConfig({ ...config, co2KgPerFloorDaySaved: e.target.value })}
                        />
                      </div>
                    </div>
                    <button id="btn-save-cost-config" type="submit" className="btn btn-primary btn-block" disabled={savingConfig}>
                      {savingConfig ? 'Recalculating...' : 'Save Rates & Recalculate'}
                    </button>
                  </form>
                )}
              </div>
            </section>
          </div>

          {/* Daily Trend Bars */}
          <section className="panel" style={{ marginBottom: 22 }}>
            <div className="panel-header">
              <div>
                <h2 className="panel-title">Daily utility savings trend</h2>
                <p className="panel-subtitle">Each bar shows total AC, lighting &amp; housekeeping money saved on that workday</p>
              </div>
            </div>
            <div className="panel-body" style={{ overflowX: 'auto' }}>
              <div style={{ display: 'flex', alignItems: 'flex-end', gap: 8, minHeight: 150, minWidth: Math.max(520, report.dailyTrend.length * 36) }}>
                {report.dailyTrend.map((d) => {
                  const h = d.totalSaved > 0 ? Math.max(12, Math.round((d.totalSaved / maxDailySaving) * 115)) : 4;
                  return (
                    <div key={d.date} style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 6 }}>
                      <span className="mono" style={{ fontSize: 10.5, color: 'var(--ink-muted)' }}>
                        {d.closedFloorsCount}F
                      </span>
                      <div
                        title={`${d.label}: ${d.attendanceCount} employees, ${d.closedFloorsCount} floor(s) off, saved ${formatMoney(d.totalSaved, sym)}`}
                        style={{
                          width: '100%',
                          maxWidth: 32,
                          height: h,
                          borderRadius: '5px 5px 2px 2px',
                          background: d.totalSaved > 0 ? 'var(--brand)' : 'var(--border)',
                        }}
                      />
                      <span style={{ fontSize: 10.5, color: 'var(--ink-muted)', whiteSpace: 'nowrap' }}>
                        {d.date.slice(8)}
                      </span>
                    </div>
                  );
                })}
              </div>
            </div>
          </section>

          {/* Department Attendance Table */}
          <section className="panel">
            <div className="panel-header">
              <div>
                <h2 className="panel-title">Department attendance &amp; no-shows</h2>
                <p className="panel-subtitle">Track which teams show up reliably vs. trigger 30-min auto-cancellations</p>
              </div>
            </div>
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Department</th>
                    <th>Bookings</th>
                    <th>Checked In</th>
                    <th>Auto-Cancelled</th>
                    <th>Show-Up Rate</th>
                  </tr>
                </thead>
                <tbody>
                  {report.departmentBreakdown.map((dept) => (
                    <tr key={dept.department}>
                      <td style={{ fontWeight: 600 }}>{dept.department}</td>
                      <td className="mono">{dept.bookingsCount}</td>
                      <td className="mono">{dept.checkedInCount}</td>
                      <td className="mono" style={{ color: dept.autoCancelledCount > 0 ? 'var(--danger)' : 'var(--ink-muted)' }}>
                        {dept.autoCancelledCount}
                      </td>
                      <td>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 10, maxWidth: 180 }}>
                          <div className="meter-track" style={{ flex: 1 }}>
                            <div className="meter-fill" style={{ width: `${dept.attendanceRate}%` }} />
                          </div>
                          <span className="mono" style={{ fontSize: 12.5, fontWeight: 600 }}>
                            {dept.attendanceRate.toFixed(0)}%
                          </span>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}
    </main>
  );
}
