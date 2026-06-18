import { BrowserRouter, Routes, Route, Navigate, Link } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import MovieList from './pages/MovieList';
import ShowtimeList from './pages/ShowtimeList';
import SeatSelection from './pages/SeatSelection';
import Login from './pages/Login';
import Register from './pages/Register';
import AdminDashboard from './pages/AdminDashboard';
import AdminRoute from './context/AdminRoute';
import { AuthProvider, useAuth } from './context/AuthContext';
import React from 'react';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      refetchOnWindowFocus: false,
      retry: false,
    },
  },
});

const ProtectedRoute = ({ children }: { children: React.ReactNode }) => {
  const { isAuthenticated, loading } = useAuth();
  
  if (loading) {
    return <div className="loading-container">Loading...</div>;
  }
  
  return isAuthenticated ? <>{children}</> : <Navigate to="/login" replace />;
};

const HeaderNav: React.FC = () => {
  const { isAuthenticated, user, logout } = useAuth();

  return (
    <header className="app-header">
      <div className="header-content">
        <Link to="/movies" className="logo">
          <span className="logo-accent">Cine</span>Wave
        </Link>
        <nav className="nav-menu" style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
          <Link to="/movies" className="nav-link">Movies</Link>
          
          {isAuthenticated && user && user.role === 'ROLE_ADMIN' && (
            <Link to="/admin" className="nav-link" style={{ borderColor: 'var(--primary)', color: 'var(--primary)' }}>Admin Panel</Link>
          )}
          
          {isAuthenticated && user ? (
            <div style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
              <span style={{ fontSize: '0.95rem', color: 'var(--text-secondary)' }}>
                Hello, <strong style={{ color: 'var(--primary)' }}>{user.username}</strong>
              </span>
              <button 
                onClick={logout} 
                className="nav-link" 
                style={{ 
                  background: 'none', 
                  border: 'none', 
                  cursor: 'pointer',
                  fontWeight: '600'
                }}
              >
                Logout
              </button>
            </div>
          ) : (
            <Link to="/login" className="nav-link" style={{ fontWeight: '700', color: 'var(--primary)' }}>Login</Link>
          )}
        </nav>
      </div>
    </header>
  );
};

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <div className="app-container">
            <HeaderNav />

            <main className="app-main">
              <Routes>
                <Route path="/" element={<Navigate to="/movies" replace />} />
                <Route path="/movies" element={<MovieList />} />
                <Route path="/showtimes/:movieId" element={<ShowtimeList />} />
                <Route path="/login" element={<Login />} />
                <Route path="/register" element={<Register />} />
                <Route 
                  path="/seats/:showtimeId" 
                  element={
                    <ProtectedRoute>
                      <SeatSelection />
                    </ProtectedRoute>
                  } 
                />
                <Route 
                  path="/admin" 
                  element={
                    <AdminRoute>
                      <AdminDashboard />
                    </AdminRoute>
                  } 
                />
              </Routes>
            </main>

            <footer className="app-footer">
              <p>&copy; 2026 CineWave. All rights reserved. Orchestrated with distributed locking and high concurrency support.</p>
            </footer>
          </div>
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}

export default App;
