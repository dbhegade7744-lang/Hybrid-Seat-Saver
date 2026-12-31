import React, { useCallback, useEffect, useState } from 'react';
import { api, clearSession, getStoredUser, getToken, saveSession } from './api';
import { AuthScreen } from './components/AuthScreen';
import { Navbar } from './components/Navbar';
import { ToastList } from './components/Toast';
import { EmployeeView } from './pages/EmployeeView';
import { ManagerView } from './pages/ManagerView';
import { AdminView } from './pages/AdminView';

function defaultTabForRole(role) {
  if (role === 'ADMIN') return 'admin';
  if (role === 'MANAGER') return 'manager';
  return 'employee';
}

export default function App() {
  const [user, setUser] = useState(() => (getToken() ? getStoredUser() : null));
  const [activeTab, setActiveTab] = useState(() =>
    user ? defaultTabForRole(user.role) : 'employee'
  );
  const [toasts, setToasts] = useState([]);

  const notify = useCallback((message, type = 'success') => {
    const id = Date.now() + Math.random();
    setToasts((prev) => [...prev, { id, message, type }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 4200);
  }, []);

  useEffect(() => {
    if (!getToken()) return;
    api.me()
      .then((u) => {
        setUser(u);
      })
      .catch(() => {
        clearSession();
        setUser(null);
      });
  }, []);

  function handleAuthSuccess(token, loggedInUser) {
    saveSession(token, loggedInUser);
    setUser(loggedInUser);
    setActiveTab(defaultTabForRole(loggedInUser.role));
    notify(`Welcome back, ${loggedInUser.name}!`, 'success');
  }

  function handleLogout() {
    clearSession();
    setUser(null);
    setActiveTab('employee');
  }

  if (!user) {
    return (
      <>
        <AuthScreen onAuthSuccess={handleAuthSuccess} />
        <ToastList toasts={toasts} />
      </>
    );
  }

  return (
    <div className="app-shell">
      <Navbar
        user={user}
        activeTab={activeTab}
        onSelectTab={setActiveTab}
        onLogout={handleLogout}
      />

      {activeTab === 'employee' && <EmployeeView user={user} notify={notify} />}
      {activeTab === 'manager' && <ManagerView notify={notify} />}
      {activeTab === 'admin' && <AdminView notify={notify} />}

      <ToastList toasts={toasts} />
    </div>
  );
}
