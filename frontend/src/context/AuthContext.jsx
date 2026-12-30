import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { api } from "../api/client";

// Keeps track of who is logged in and shares it with every component.
const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true); // true until the first session check finishes

  // Ask the backend "who am I?". A 401 simply means nobody is logged in.
  const refresh = useCallback(async () => {
    try {
      const current = await api.me();
      setUser(current);
      return current;
    } catch {
      setUser(null);
      return null;
    }
  }, []);

  useEffect(() => {
    refresh().finally(() => setLoading(false));
  }, [refresh]);

  const login = useCallback(async (email, password) => {
    const loggedIn = await api.login({ email: email.trim(), password });
    setUser({ id: loggedIn.id, name: loggedIn.name, email: loggedIn.email });
    refresh(); // also loads details such as createdAt
    return loggedIn;
  }, [refresh]);

  const register = useCallback(async (name, email, password) => {
    await api.register({ name: name.trim(), email: email.trim(), password });
    return login(email, password);
  }, [login]);

  const logout = useCallback(async () => {
    try {
      await api.logout();
    } finally {
      setUser(null);
    }
  }, []);

  const value = useMemo(
    () => ({ user, loading, login, register, logout, refresh }),
    [user, loading, login, register, logout, refresh]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used inside <AuthProvider>");
  }
  return context;
}
