import React from 'react';
import { DeskLogo, IconCalendar, IconLayers, IconChart, IconLogout } from './Icons';

export function Navbar({ user, activeTab, onSelectTab, onLogout }) {
  const canManage = user.role === 'MANAGER' || user.role === 'ADMIN';
  const canAdmin = user.role === 'ADMIN';

  return (
    <header className="navbar">
      <div className="navbar-inner">
        <div className="brand-mark">
          <div className="brand-icon">
            <DeskLogo size={18} />
          </div>
          <div className="brand-text">
            <span className="brand-name">SeatSaver</span>
            <span className="brand-sub">Hybrid Office Manager</span>
          </div>
        </div>

        <nav className="nav-tabs" aria-label="Primary">
          <button
            id="nav-book-desk"
            type="button"
            className={`nav-tab ${activeTab === 'employee' ? 'active' : ''}`}
            onClick={() => onSelectTab('employee')}
          >
            <IconCalendar size={15} /> Book Desk
          </button>

          {canManage && (
            <button
              id="nav-manager"
              type="button"
              className={`nav-tab ${activeTab === 'manager' ? 'active' : ''}`}
              onClick={() => onSelectTab('manager')}
            >
              <IconLayers size={15} /> Floor Planner
            </button>
          )}

          {canAdmin && (
            <button
              id="nav-admin"
              type="button"
              className={`nav-tab ${activeTab === 'admin' ? 'active' : ''}`}
              onClick={() => onSelectTab('admin')}
            >
              <IconChart size={15} /> Money Saved Report
            </button>
          )}
        </nav>

        <div className="nav-right">
          <div className="user-chip">
            <div className="user-meta">
              <div className="user-name">{user.name}</div>
              <div className="user-role">{user.role} · {user.employeeCode}</div>
            </div>
          </div>
          <button id="btn-logout" type="button" className="btn btn-secondary btn-sm" onClick={onLogout}>
            <IconLogout size={14} /> Sign Out
          </button>
        </div>
      </div>
    </header>
  );
}
