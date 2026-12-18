import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import api from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [systemHealth, setSystemHealth] = useState({ aiProvider: 'checking...', status: 'UNKNOWN' });
  const [loading, setLoading] = useState(true);

  const fetchHealth = useCallback(async () => {
    try {
      const { data } = await api.get('/health');
      setSystemHealth(data);
    } catch {
      setSystemHealth({ aiProvider: 'offline', status: 'DOWN' });
    }
  }, []);

  const refreshProfile = useCallback(async () => {
    const token = localStorage.getItem('pa_token');
    if (!token) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const { data } = await api.get('/auth/me');
      setUser(data);
    } catch {
      localStorage.removeItem('pa_token');
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchHealth();
    refreshProfile();
    const onUnauthorized = () => setUser(null);
    window.addEventListener('pa:unauthorized', onUnauthorized);
    return () => window.removeEventListener('pa:unauthorized', onUnauthorized);
  }, [fetchHealth, refreshProfile]);

  const login = async (email, password) => {
    const { data } = await api.post('/auth/login', { email, password });
    localStorage.setItem('pa_token', data.token);
    setUser(data.user);
    return data;
  };

  const register = async (name, email, password) => {
    const { data } = await api.post('/auth/register', { name, email, password });
    localStorage.setItem('pa_token', data.token);
    setUser(data.user);
    return data;
  };

  const logout = () => {
    localStorage.removeItem('pa_token');
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, setUser, systemHealth, loading, login, register, logout, refreshProfile }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
