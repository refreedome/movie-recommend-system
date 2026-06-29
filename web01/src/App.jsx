import { BrowserRouter as Router, Routes, Route } from 'react-router-dom'
import Layout from './components/Layout'
import AdminLayout from './components/AdminLayout'
import AdminGuard from './components/AdminGuard'
import ScrollToTop from './components/ScrollToTop'
import Home from './pages/Home'
import Login from './pages/Login'
import Register from './pages/Register'
import Profile from './pages/Profile'
import MovieDetail from './pages/MovieDetail'
import List from './pages/List'
import ListDetail from './pages/ListDetail'
import Explore from './pages/Explore'
import Square from './pages/Square'
import Forum from './pages/Forum'
import ForumPost from './pages/ForumPost'
import ForumDetail from './pages/ForumDetail'
import ListDiscover from './pages/ListDiscover'
import Dashboard from './pages/admin/Dashboard'
import AlgorithmEval from './pages/admin/AlgorithmEval'
import MovieManagement from './pages/admin/MovieManagement'
import UserManagement from './pages/admin/UserManagement'
import CommentManagement from './pages/admin/CommentManagement'
import { AuthProvider } from './context/AuthContext'

function App() {
  return (
    <AuthProvider>
      <Router>
        <ScrollToTop />
        <Routes>
          <Route path="/" element={<Layout />}>
            <Route index element={<Home />} />
            <Route path="login" element={<Login />} />
            <Route path="register" element={<Register />} />
            <Route path="profile" element={<Profile />} />
            <Route path="movie/:id" element={<MovieDetail />} />
            <Route path="lists" element={<List />} />
            <Route path="list/:id" element={<ListDetail />} />
            <Route path="explore" element={<Explore />} />
            <Route path="square" element={<Square />} />
            <Route path="share/:shareCode" element={<ListDetail />} />
            <Route path="forum" element={<Forum />} />
            <Route path="forum/new" element={<ForumPost />} />
            <Route path="lists/discover" element={<ListDiscover />} />
            <Route path="forum/:id" element={<ForumDetail />} />
          </Route>
          <Route path="/admin" element={<AdminGuard />}>
            <Route element={<AdminLayout />}>
              <Route index element={<Dashboard />} />
              <Route path="dashboard" element={<Dashboard />} />
              <Route path="algorithm" element={<AlgorithmEval />} />
              <Route path="movies" element={<MovieManagement />} />
              <Route path="users" element={<UserManagement />} />
              <Route path="comments" element={<CommentManagement />} />
            </Route>
          </Route>
        </Routes>
      </Router>
    </AuthProvider>
  )
}

export default App