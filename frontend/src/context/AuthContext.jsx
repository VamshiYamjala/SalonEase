import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { configureAuthClient } from '../services/apiClient';
import { loginUser, logoutUser, refreshAccessToken } from '../services/authService';

const AuthContext = createContext(null);

let activeRefreshPromise = null;
let initialRefreshDone = false;

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [accessToken, setAccessToken] = useState(null);
  const [loading, setLoading] = useState(true);
  const tokenRef = useRef(null);

  const updateSession = useCallback((nextToken, nextUser) => {
    tokenRef.current = nextToken;
    setAccessToken(nextToken);
    setUser(nextUser);
  }, []);

  const refreshSession = useCallback(async () => {
    if (!activeRefreshPromise) {
      activeRefreshPromise = (async () => {
        try {
          const res = await refreshAccessToken();
          const payload = res?.data;
          if (payload?.accessToken && payload?.user) {
            updateSession(payload.accessToken, payload.user);
            return payload.accessToken;
          }
          updateSession(null, null);
          return null;
        } catch {
          updateSession(null, null);
          return null;
        } finally {
          activeRefreshPromise = null;
        }
      })();
    }
    return activeRefreshPromise;
  }, [updateSession]);

  useEffect(() => {
    configureAuthClient({
      getAccessToken: () => tokenRef.current,
      onRefreshToken: refreshSession,
    });
  }, [refreshSession]);

  useEffect(() => {
    let active = true;
    if (initialRefreshDone && activeRefreshPromise) {
      activeRefreshPromise.finally(() => {
        if (active) setLoading(false);
      });
    } else {
      initialRefreshDone = true;
      refreshSession().finally(() => {
        if (active) setLoading(false);
      });
    }
    return () => {
      active = false;
    };
  }, [refreshSession]);

  const login = useCallback(
    async (credentials) => {
      const res = await loginUser(credentials);
      const payload = res?.data;
      updateSession(payload.accessToken, payload.user);
      return payload.user;
    },
    [updateSession]
  );

  const logout = useCallback(async () => {
    try {
      await logoutUser();
    } finally {
      updateSession(null, null);
    }
  }, [updateSession]);

  const hasRole = useCallback(
    (role) => Boolean(user?.roles?.includes(role)),
    [user]
  );

  return (
    <AuthContext.Provider
      value={{
        user,
        accessToken,
        loading,
        isAuthenticated: Boolean(user && accessToken),
        hasRole,
        login,
        logout,
        refreshSession,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
