import React, { useState } from 'react';
import { api } from '../api';
import { DeskLogo } from './Icons';

export function AuthScreen({ onAuthSuccess }) {
  const [mode, setMode] = useState('login');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [department, setDepartment] = useState('Engineering');
  const [role, setRole] = useState('EMPLOYEE');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const data =
        mode === 'login'
          ? await api.login(email, password)
          : await api.register({ name, email, password, department, role });
      onAuthSuccess(data.token, data.user);
    } catch (err) {
      setError(err.message || 'Authentication failed');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="auth-page">
      <section className="auth-showcase">
        <div className="brand-mark" style={{ color: '#FFFFFF' }}>
          <div className="brand-icon" style={{ background: 'rgba(255,255,255,0.16)' }}>
            <DeskLogo size={20} />
          </div>
          <div className="brand-text">
            <span className="brand-name" style={{ fontSize: 18 }}>SeatSaver</span>
            <span className="brand-sub" style={{ color: 'rgba(255,255,255,0.72)' }}>Hybrid Office Operations</span>
          </div>
        </div>

        <div style={{ marginTop: 48, marginBottom: 'auto' }}>
          <h1 className="auth-headline">Stop paying to cool and light empty office floors.</h1>
          <p className="auth-lead">
            SeatSaver lets employees book their desk number in advance, gives managers daily attendance forecasts to close lean floors, and auto-cancels unconfirmed seats after 30 minutes.
          </p>

          <div className="auth-stats">
            <div>
              <div className="auth-stat-val">100</div>
              <div className="auth-stat-lbl">Managed desks across 4 floors</div>
            </div>
            <div>
              <div className="auth-stat-val">30m</div>
              <div className="auth-stat-lbl">Auto-cancel no-show grace window</div>
            </div>
          </div>
        </div>
      </section>

      <section className="auth-panel">
        <div className="auth-card">
          <h2>{mode === 'login' ? 'Sign in to SeatSaver' : 'Create an account'}</h2>
          <p className="auth-card-sub">
            {mode === 'login'
              ? 'Access your desk pass, floor planner, or monthly savings report.'
              : 'Register as an employee, manager, or facility admin.'}
          </p>

          {error && <div className="error-inline" style={{ marginBottom: 14 }}>{error}</div>}

          <form className="auth-form" onSubmit={handleSubmit}>
            {mode === 'register' && (
              <div className="field">
                <label htmlFor="auth-name">Full Name</label>
                <input
                  id="auth-name"
                  className="input"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g., Kavya Mehta"
                  required
                />
              </div>
            )}

            <div className="field">
              <label htmlFor="auth-email">Work Email</label>
              <input
                id="auth-email"
                type="email"
                className="input"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@seatsaver.in"
                required
              />
            </div>

            <div className="field">
              <label htmlFor="auth-password">Password</label>
              <input
                id="auth-password"
                type="password"
                className="input"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter password"
                required
                minLength={6}
              />
            </div>

            {mode === 'register' && (
              <div className="form-grid">
                <div className="field">
                  <label htmlFor="auth-dept">Department</label>
                  <select id="auth-dept" className="select" value={department} onChange={(e) => setDepartment(e.target.value)}>
                    <option>Engineering</option>
                    <option>Product</option>
                    <option>Design</option>
                    <option>Data Science</option>
                    <option>Marketing</option>
                    <option>Sales</option>
                    <option>Operations</option>
                    <option>HR</option>
                    <option>Finance &amp; Admin</option>
                  </select>
                </div>
                <div className="field">
                  <label htmlFor="auth-role">Role</label>
                  <select id="auth-role" className="select" value={role} onChange={(e) => setRole(e.target.value)}>
                    <option value="EMPLOYEE">Employee</option>
                    <option value="MANAGER">Manager</option>
                    <option value="ADMIN">Admin</option>
                  </select>
                </div>
              </div>
            )}

            <button id="auth-submit-btn" type="submit" className="btn btn-primary btn-block" disabled={loading}>
              {loading ? 'Please wait...' : mode === 'login' ? 'Sign In' : 'Create Account'}
            </button>
          </form>

          <div style={{ textAlign: 'center', marginTop: 14, fontSize: 13.5, color: 'var(--ink-secondary)' }}>
            {mode === 'login' ? (
              <>
                New to SeatSaver?{' '}
                <button
                  type="button"
                  style={{ background: 'none', border: 'none', color: 'var(--brand)', fontWeight: 600, cursor: 'pointer' }}
                  onClick={() => { setMode('register'); setError(''); }}
                >
                  Create account
                </button>
              </>
            ) : (
              <>
                Already registered?{' '}
                <button
                  type="button"
                  style={{ background: 'none', border: 'none', color: 'var(--brand)', fontWeight: 600, cursor: 'pointer' }}
                  onClick={() => { setMode('login'); setError(''); }}
                >
                  Sign in
                </button>
              </>
            )}
          </div>
        </div>
      </section>
    </div>
  );
}