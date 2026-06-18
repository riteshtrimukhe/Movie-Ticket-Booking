import React from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from './AuthContext';

interface AdminRouteProps {
  children: React.ReactNode;
}

export const AdminRoute: React.FC<AdminRouteProps> = ({ children }) => {
  const { isAuthenticated, user, loading } = useAuth();

  if (loading) {
    return <div className="loading-container">Loading...</div>;
  }

  // Check if authenticated and role is ROLE_ADMIN
  const isAdmin = isAuthenticated && user && user.role === 'ROLE_ADMIN';

  return isAdmin ? <>{children}</> : <Navigate to="/movies" replace />;
};

export default AdminRoute;
