import axios from 'axios';

// 创建axios实例
const api = axios.create({
  baseURL: 'http://localhost:8081',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  }
});

// 请求拦截器
api.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  error => {
    return Promise.reject(error);
  }
);

// 响应拦截器
api.interceptors.response.use(
  response => {
    const payload = response.data;
    // 兼容后端统一返回：{ code, message, data }
    if (payload && typeof payload === 'object' && 'code' in payload && 'data' in payload) {
      if (payload.code !== 200) {
        const err = new Error(payload.message || '操作失败');
        err.payload = payload;
        throw err;
      }
      return payload.data;
    }
    return payload;
  },
  error => {
    // 提取错误信息
    let errorMessage = '操作失败，请稍后重试';
    if (error.response) {
      // 服务器返回错误
      if (error.response.data) {
        if (typeof error.response.data === 'string') {
          errorMessage = error.response.data;
        } else if (error.response.data.message) {
          errorMessage = error.response.data.message;
        } else if (error.response.data.error) {
          errorMessage = error.response.data.error;
        }
      } else if (error.response.status === 401) {
        errorMessage = '未授权，请重新登录';
      } else if (error.response.status === 403) {
        errorMessage = '权限不足，无法访问';
      } else if (error.response.status === 404) {
        errorMessage = '请求的资源不存在';
      } else if (error.response.status === 500) {
        errorMessage = '服务器内部错误';
      }
    } else if (error.request) {
      // 请求已发送但没有收到响应
      errorMessage = '网络连接失败，请检查网络设置';
    }
    // 创建新的错误对象，包含提取的错误信息
    const newError = new Error(errorMessage);
    newError.response = error.response;
    newError.request = error.request;
    return Promise.reject(newError);
  }
);

// 用户相关API
export const userApi = {
  // 注册
  register: (username, password, email, phone) => {
    return api.post('/api/user/register', { username, password, email, phone });
  },
  // 登录
  login: (username, password) => {
    return api.post('/api/user/login', { username, password });
  },
  // 获取用户信息
  getInfo: () => {
    return api.get('/api/user/info');
  },
  // 更新用户信息
  updateInfo: (email, phone, avatar, nickname, bio) => {
    const data = {};
    if (email !== undefined) data.email = email;
    if (phone !== undefined) data.phone = phone;
    if (avatar !== undefined) data.avatar = avatar;
    if (nickname !== undefined) data.nickname = nickname;
    if (bio !== undefined) data.bio = bio;
    return api.put('/api/user/info', data);
  },
  // 获取用户兴趣标签
  getTags: () => {
    return api.get('/api/user/tags');
  },
  // 覆盖式更新用户兴趣标签（后端接收数组）
  updateTags: (tags) => {
    return api.put('/api/user/tags', tags);
  },
  // 获取推荐偏好权重
  getPreference: () => {
    return api.get('/api/user/preference');
  },
  // 更新推荐偏好权重
  updatePreference: (cfWeight, contentWeight) => {
    return api.put('/api/user/preference', { cfWeight, contentWeight });
  },
  // 获取用户统计数据
  getStats: () => {
    return api.get('/api/user/stats');
  },
  // 删除账号
  deleteAccount: () => {
    return api.delete('/api/user/delete');
  }
};

// 电影相关API
export const movieApi = {
  // 获取电影列表（分页）
  getMovies: (keyword, genre, year, page, size, tag, sortBy, sortDirection) => {
    return api.get('/api/movies', { params: { keyword, genre, year, page, size, tag, sortBy, sortDirection } });
  },
  // 搜索建议（自动补全）
  suggestMovies: (keyword, size = 8) => {
    return api.get('/api/movies/suggest', { params: { keyword, size } });
  },
  // 获取最新电影
  getFeaturedMovies: (size = 6) => api.get('/api/movies/featured', { params: { size } }),
  getLatestMovies: (size = 8) => {
    return api.get('/api/movies/latest', { params: { size } });
  },
  // 获取电影详情
  getMovieById: (id) => {
    return api.get(`/api/movies/${id}`);
  },
  getComments: (movieId) => {
    return api.get(`/api/movies/${movieId}/comments`);
  },
  addComment: (movieId, content) => {
    return api.post(`/api/movies/${movieId}/comments`, { content });
  },
  likeComment: (commentId) => {
    return api.post(`/api/movies/comments/${commentId}/like`);
  },
  // 评分
  rateMovie: (movieId, rating) => {
    return api.post(`/api/movies/${movieId}/rate`, { rating });
  },
  // 获取当前用户对某电影的评分
  getMyRating: (movieId) => {
    return api.get(`/api/movies/${movieId}/my-rating`);
  }
};

// 推荐相关API
export const recommendationApi = {
  // 获取个性化推荐列表
  getPersonalRecommendations: (topN, seed = 0) => {
    return api.get('/api/recommendations/personal', { params: { topN, seed } });
  },
  // 获取热门推荐列表
  getHotRecommendations: (topN) => {
    return api.get('/api/recommendations/hot', { params: { topN } });
  },
  // 获取带推荐理由的个性化推荐
  getPersonalWithReason: (topN, seed = 0) => {
    return api.get('/api/recommendations/personal-with-reason', { params: { topN, seed } });
  }
};

// 反馈相关API
export const feedbackApi = {
  // 提交用户反馈
  submitFeedback: (movieId, behaviorType) => {
    return api.post('/api/feedback', { movieId, behaviorType });
  }
};

export const listApi = {
  getMyLists: () => api.get('/api/lists'),
  getFeaturedLists: (size = 4) => api.get('/api/lists/featured', { params: { size } }),
  deleteList: (listId) => api.delete(`/api/lists/${listId}`),
  createList: (payload) => api.post('/api/lists', payload),
  getListDetail: (listId) => api.get(`/api/lists/${listId}`),
  addListItem: (listId, movieId) => api.post(`/api/lists/${listId}/items`, { movieId }),
  removeListItem: (listId, itemId) => api.delete(`/api/lists/${listId}/items/${itemId}`),
  addListComment: (listId, content) => api.post(`/api/lists/${listId}/comments`, { content }),
  // 影单成员管理
  addMember: (listId, username) => api.post(`/api/lists/${listId}/members`, { username }),
  removeMember: (listId, memberUserId) => api.delete(`/api/lists/${listId}/members/${memberUserId}`),
  // 群体推荐
  getGroupRecommendations: (listId, topN) => api.get(`/api/lists/${listId}/group-recommendations`, { params: { topN } })
};

export const statsApi = {
  ratingDistribution: () => api.get('/api/stats/rating-distribution'),
  tagRadar: () => api.get('/api/stats/tag-radar'),
  viewingTrend: () => api.get('/api/stats/viewing-trend')
};

export const squareApi = {
  overview: () => api.get('/api/square/overview'),
  like: (movieId) => api.post(`/api/square/like/${movieId}`),
  bookmark: (movieId) => api.post(`/api/square/bookmark/${movieId}`),
  recentComments: () => api.get('/api/square/recent-comments'),
  stats: () => api.get('/api/square/stats'),
  topics: () => api.get('/api/square/topics'),
  // 新增投票/PK
  pkCandidates: () => api.get('/api/square/pk-candidates'),
  vote: (winnerId, loserId) => api.post('/api/square/vote', { winnerId, loserId }),
  voteStats: () => api.get('/api/square/vote-stats')
};

// 通知相关API
export const notificationApi = {
  getNotifications: () => api.get('/api/notifications'),
  getUnreadCount: () => api.get('/api/notifications/unread-count'),
  markAsRead: (id) => api.put(`/api/notifications/${id}/read`),
  markAllAsRead: () => api.put('/api/notifications/read-all')
};

// 用户搜索API
export const userSearchApi = {
  search: (keyword) => api.get('/api/users/search', { params: { keyword } })
};

// 电影相似推荐API
export const similarMovieApi = {
  getSimilar: (movieId, topN = 8) => api.get(`/api/movies/${movieId}/similar`, { params: { topN } })
};

// AI助手 API
export const aiApi = {
  chat: (message) => api.post('/api/ai/chat', { message })
};

// 关注系统 API
export const followApi = {
  follow: (userId) => api.post(`/api/follow/${userId}`),
  unfollow: (userId) => api.delete(`/api/follow/${userId}`),
  check: (userId) => api.get(`/api/follow/check/${userId}`),
  getFollowers: (userId) => api.get(`/api/follow/${userId}/followers`),
  getFollowing: (userId) => api.get(`/api/follow/${userId}/following`),
  getCounts: (userId) => api.get(`/api/follow/counts/${userId}`),
};

// 想看/Watchlist API
export const watchlistApi = {
  add: (movieId) => api.post(`/api/watchlist/${movieId}`),
  remove: (movieId) => api.delete(`/api/watchlist/${movieId}`),
  check: (movieId) => api.get(`/api/watchlist/check/${movieId}`),
  list: () => api.get('/api/watchlist'),
  count: () => api.get('/api/watchlist/count'),
};

// 成就系统 API
export const achievementApi = {
  getUserAchievements: () => api.get('/api/achievements'),
  getAllAchievements: () => api.get('/api/achievements/all'),
};

// 活动时间线 API
export const activityApi = {
  getTimeline: (page = 0, size = 20) => api.get('/api/activity/timeline', { params: { page, size } }),
};

// 电影对比 API
export const compareApi = {
  compare: (ids) => api.get('/api/compare', { params: { ids: ids.join(',') } }),
};

// 好友 API
export const friendApi = {
  sendRequest: (userId) => api.post(`/api/friends/request/${userId}`),
  accept: (requestId) => api.put(`/api/friends/request/${requestId}/accept`),
  reject: (requestId) => api.put(`/api/friends/request/${requestId}/reject`),
  remove: (userId) => api.delete(`/api/friends/${userId}`),
  list: () => api.get('/api/friends'),
  pendingRequests: () => api.get('/api/friends/requests/pending'),
  check: (userId) => api.get(`/api/friends/check/${userId}`),
  pendingCount: () => api.get('/api/friends/requests/count'),
};

// 广场帖子 API
export const squarePostApi = {
  create: (data) => api.post('/api/square/posts', data),
  list: (page, size, postType) => api.get('/api/square/posts', { params: { page, size, postType } }),
  detail: (postId) => api.get(`/api/square/posts/${postId}`),
  like: (postId) => api.post(`/api/square/posts/${postId}/like`),
  comment: (postId, data) => api.post(`/api/square/posts/${postId}/comments`, data),
  getUserPosts: (userId) => api.get(`/api/square/user-posts/${userId}`),
  ranking: (period = 'all') => api.get('/api/square/ranking', { params: { period } }),
};

// 私信 API
export const messageApi = {
  send: (data) => api.post('/api/messages', data),
  getConversation: (userId) => api.get(`/api/messages/conversation/${userId}`),
  getConversations: () => api.get('/api/messages/conversations'),
  getUnreadCount: () => api.get('/api/messages/unread'),
};

// 影单分享 API
export const shareApi = {
  getByShareCode: (code) => api.get(`/api/lists/share/${code}`),
  joinByShareCode: (code) => api.post(`/api/lists/share/${code}/join`),
};

export default api;
