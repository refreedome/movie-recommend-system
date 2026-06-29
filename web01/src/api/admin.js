import axios from 'axios';
import api from './index';

const adminApi = axios.create({
  baseURL: '/admin-api',
  timeout: 60000,
  headers: { 'Content-Type': 'application/json' }
});

// 响应拦截器
adminApi.interceptors.response.use(
  response => {
    const payload = response.data;
    if (payload && typeof payload === 'object') {
      // 兼容 {code, message, data} 和 {success, data, message} 两种格式
      if ('code' in payload && payload.code !== undefined) {
        if (payload.code !== 200) {
          throw new Error(payload.message || '操作失败');
        }
        return payload.data !== undefined ? payload.data : payload;
      }
      if ('success' in payload) {
        if (payload.success === false) {
          throw new Error(payload.message || '操作失败');
        }
        return payload.data !== undefined ? payload.data : payload;
      }
    }
    return payload;
  },
  error => {
    const msg = error.response?.data?.message || error.message || '请求失败';
    throw new Error(msg);
  }
);

// Dashboard
export const dashboardApi = {
  getStats: () => adminApi.get('/dashboard/stats'),
  getRecommendTrend: () => adminApi.get('/dashboard/recommend-trend'),
  getUserActivity: () => adminApi.get('/dashboard/user-activity'),
  getSystemLogs: () => adminApi.get('/dashboard/system-logs'),
};

// Algorithm
export const algorithmApi = {
  getConfig: () => adminApi.get('/algorithm/config'),
  getAllConfigs: () => adminApi.get('/algorithm/configs'),
  getConfigsByType: (type) => adminApi.get(`/algorithm/configs/type/${type}`),
  createConfig: (data) => adminApi.post('/algorithm/config', data),
  updateConfig: (id, data) => adminApi.put(`/algorithm/config/${id}`, data),
  deleteConfig: (id) => adminApi.delete(`/algorithm/config/${id}`),
  getAlpha: (userGroup) => adminApi.get('/algorithm/alpha', { params: { userGroup } }),
  evaluateAlgorithm: (type, timePeriod = 'all') => adminApi.post(`/algorithm/evaluate/${type}`, null, { params: { timePeriod } }),
  evaluateAll: (timePeriod = 'all') => adminApi.post('/algorithm/evaluate/all', null, { params: { timePeriod } }),
  getRecentEvaluations: (limit = 10) => adminApi.get('/algorithm/evaluation/recent', { params: { limit } }),
  getComparison: () => adminApi.get('/algorithm/evaluation/comparison'),
  getTrend: (startTime, endTime) => adminApi.get('/algorithm/evaluation/trend', { params: { startTime, endTime } }),
};

// Movie Management
export const movieManageApi = {
  getList: () => adminApi.get('/movie/list'),
  getDetail: (id) => adminApi.get(`/movie/${id}`),
  add: (data) => adminApi.post('/movie/add', data),
  update: (data) => adminApi.put('/movie/update', data),
  delete: (id) => adminApi.delete(`/movie/delete/${id}`),
  getGenreStats: () => adminApi.get('/movie/interest'),
  getGenreHeatmap: () => adminApi.get('/movie/genre-heatmap'),
};

// User Management
export const userManageApi = {
  getList: (keyword) => adminApi.get('/user/list', { params: { keyword } }),
  getDetail: (id) => adminApi.get(`/user/${id}`),
  add: (data) => adminApi.post('/user/add', data),
  update: (id, data) => adminApi.put(`/user/update/${id}`, data),
  delete: (id) => adminApi.delete(`/user/delete/${id}`),
};

// Comment Management
export const commentManageApi = {
  getStats: () => api.get('/api/comments/stats'),
  search: (keyword) => api.get('/api/comments/search', { params: { keyword } }),
  getByMovie: (movieId) => api.get(`/api/comments/movie/${movieId}`),
  getByUser: (userId) => api.get(`/api/comments/user/${userId}`),
  delete: (id) => api.delete(`/api/comments/delete/${id}`),
};

// Favorite Management
export const favoriteManageApi = {
  getByUser: (userId) => api.get(`/api/favorites/user/${userId}`),
  getCount: (userId) => api.get(`/api/favorites/count/${userId}`),
};

// Admin Auth
export const adminAuthApi = {
  login: (username, password) => adminApi.post('/login', { username, password }),
  getInfo: (username) => adminApi.get(`/info/${username}`),
  updateAvatar: (username, avatar) => adminApi.put('/avatar', { username, avatar }),
  updateUsername: (oldUsername, newUsername) => adminApi.put('/username', { oldUsername, newUsername }),
};

export default adminApi;
