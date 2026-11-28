import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ProtectedRoute, AdminRoute } from './components/ProtectedRoute';
import { Navbar } from './components/Navbar';
import { Sidebar } from './components/Sidebar';

// Pages
import { Login } from './pages/Login';
import { Register } from './pages/Register';
import { Dashboard } from './pages/Dashboard';
import { Wallet } from './pages/Wallet';
import { Transfer } from './pages/Transfer';
import { Deposit } from './pages/Deposit';
import { Withdraw } from './pages/Withdraw';
import { Transactions } from './pages/Transactions';
import { Ledger } from './pages/Ledger';
import { Notifications } from './pages/Notifications';
import { Profile } from './pages/Profile';
import { AdminDashboard } from './pages/AdminDashboard';

// Layout with Navbar and Sidebar for authenticated pages
const AuthenticatedLayout = ({ children }) => {
  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      <Navbar />
      <div className="app-container">
        <Sidebar />
        <main className="main-content">
          {children}
        </main>
      </div>
    </div>
  );
};

export const App = () => {
  return (
    <AuthProvider>
      <Router>
        <Routes>
          {/* Public Routes */}
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />

          {/* Root: always go to login first unless already authenticated */}
          <Route path="/" element={<Navigate to="/login" replace />} />

          {/* Protected Standard User Routes */}
          <Route element={<ProtectedRoute />}>

            <Route path="/dashboard" element={<AuthenticatedLayout><Dashboard /></AuthenticatedLayout>} />
            <Route path="/wallet" element={<AuthenticatedLayout><Wallet /></AuthenticatedLayout>} />
            <Route path="/transfer" element={<AuthenticatedLayout><Transfer /></AuthenticatedLayout>} />
            <Route path="/deposit" element={<AuthenticatedLayout><Deposit /></AuthenticatedLayout>} />
            <Route path="/withdraw" element={<AuthenticatedLayout><Withdraw /></AuthenticatedLayout>} />
            <Route path="/transactions" element={<AuthenticatedLayout><Transactions /></AuthenticatedLayout>} />
            <Route path="/ledger" element={<AuthenticatedLayout><Ledger /></AuthenticatedLayout>} />
            <Route path="/notifications" element={<AuthenticatedLayout><Notifications /></AuthenticatedLayout>} />
            <Route path="/profile" element={<AuthenticatedLayout><Profile /></AuthenticatedLayout>} />
          </Route>

          {/* Protected Admin Routes */}
          <Route element={<AdminRoute />}>
            <Route path="/admin" element={<AuthenticatedLayout><AdminDashboard /></AuthenticatedLayout>} />
          </Route>

          {/* Catch-all */}
          <Route path="*" element={<Navigate to="/login" replace />} />
        </Routes>
      </Router>
    </AuthProvider>
  );
};

export default App;
