import { useEffect } from 'react'
import { useLocation } from 'react-router-dom'

/**
 * 路由切换时自动滚动到页面顶部
 * 放在 Router 内部，每次 location 变化时执行 window.scrollTo(0, 0)
 */
function ScrollToTop() {
  const { pathname } = useLocation()

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [pathname])

  return null
}

export default ScrollToTop
