import React, { createContext, useContext, useState, useEffect } from 'react';
import { userApi } from '../api';
import { adminAuthApi } from '../api/admin';

const AuthContext = createContext();

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [isAdmin, setIsAdmin] = useState(false);
  const [adminInfo, setAdminInfo] = useState(null);

  useEffect(() => {
    const checkAuth = async () => {
      const token = localStorage.getItem('token');
      const adminFlag = localStorage.getItem('isAdmin');

      if (adminFlag === 'true') {
        const savedAdmin = localStorage.getItem('adminInfo');
        if (savedAdmin) {
          try {
            const parsed = JSON.parse(savedAdmin);
            // 尝试验证管理员身份是否仍然有效
            const info = await adminAuthApi.getInfo(parsed.username);
            setAdminInfo(info);
            setIsAdmin(true);
            setIsAuthenticated(true);
            setUser({ username: parsed.username, role: 'admin' });
          } catch {
            localStorage.removeItem('isAdmin');
            localStorage.removeItem('adminInfo');
            setIsAdmin(false);
            setAdminInfo(null);
          }
        }
      } else if (token) {
        try {
          const userInfo = await userApi.getInfo();
          setUser(userInfo);
          setIsAuthenticated(true);
          setIsAdmin(false);
        } catch (error) {
          localStorage.removeItem('token');
          setUser(null);
          setIsAuthenticated(false);
        }
      } else {
        setUser(null);
        setIsAuthenticated(false);
        setIsAdmin(false);
      }
      setIsLoading(false);
    };

    checkAuth();
  }, []);

  // 用户登录
  const login = async (username, password) => {
    const response = await userApi.login(username, password);
    localStorage.setItem('token', response.token);
    localStorage.removeItem('isAdmin');
    localStorage.removeItem('adminInfo');
    setUser(response.user);
    setIsAuthenticated(true);
    setIsAdmin(false);
    setAdminInfo(null);
    return response;
  };

  // 管理员登录
  const adminLogin = async (username, password) => {
    const admin = await adminAuthApi.login(username, password);
    localStorage.setItem('isAdmin', 'true');
    localStorage.setItem('adminInfo', JSON.stringify({ username, avatar: admin.avatar }));
    localStorage.removeItem('token');
    setAdminInfo(admin);
    setIsAdmin(true);
    setIsAuthenticated(true);
    setUser({ username, role: 'admin' });
    return admin;
  };

  const register = async (username, password, email, phone) => {
    const response = await userApi.register(username, password, email, phone);
    return response;
  };

  const logout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('isAdmin');
    localStorage.removeItem('adminInfo');
    setUser(null);
    setIsAuthenticated(false);
    setIsAdmin(false);
    setAdminInfo(null);
  };

  const value = {
    user,
    isLoading,
    isAuthenticated,
    isAdmin,
    adminInfo,
    login,
    adminLogin,
    register,
    logout
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};