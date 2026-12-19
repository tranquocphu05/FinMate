import { motion } from 'framer-motion'
import { ShieldCheck, TrendingUp, Wallet } from 'lucide-react'

const ZaloIcon = () => (
  <svg viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg" className="w-6 h-6">
    <rect width="48" height="48" rx="10" fill="#0068FF" />
    <path
      d="M24 10C16.268 10 10 16.268 10 24C10 27.526 11.304 30.746 13.46 33.206L11.5 38.5L17.1 36.68C19.376 37.978 22.1 38.75 24 38.75C31.732 38.75 38 32.482 38 24.75C38 17.018 31.732 10 24 10Z"
      fill="white"
    />
    <path
      d="M32.5 27.5C32.5 27.5 31.3 26.9 30.5 26.5C29.7 26.1 29.3 26.5 29 26.9C28.7 27.3 28 28.1 27.7 28.4C27.4 28.7 27.1 28.7 26.6 28.5C26.1 28.3 24.5 27.7 23.1 26.5C22 25.5 21.2 24.3 21 23.9C20.8 23.5 21 23.3 21.2 23.1C21.4 22.9 21.6 22.6 21.8 22.4C22 22.2 22.1 22 22.2 21.7C22.3 21.4 22.1 21.1 22 20.9C21.9 20.7 21.2 18.9 20.9 18.3C20.6 17.7 20.3 17.8 20.1 17.8C19.9 17.8 19.6 17.8 19.3 17.8C19 17.8 18.6 17.9 18.3 18.3C18 18.7 17 19.7 17 21.5C17 23.3 18.3 25.1 18.5 25.4C18.7 25.7 21.2 29.5 24.9 31.1C28.6 32.7 28.6 32.1 29.3 32C30 31.9 31.6 31 31.9 30.1C32.2 29.2 32.2 28.4 32.1 28.3C32 28.1 32.5 27.5 32.5 27.5Z"
      fill="#0068FF"
    />
  </svg>
)

const features = [
  { icon: <Wallet className="w-5 h-5" />, text: 'Quản lý thu chi thông minh' },
  { icon: <TrendingUp className="w-5 h-5" />, text: 'Phân tích tài chính cá nhân' },
  { icon: <ShieldCheck className="w-5 h-5" />, text: 'Bảo mật dữ liệu tuyệt đối' },
]

export default function Login() {
  const handleZaloLogin = () => {
    window.location.href = '/oauth2/authorization/zalo'
  }

  return (
    <div className="min-h-screen flex" style={{ backgroundColor: '#050315' }}>
      {/* Left Panel */}
      <motion.div
        initial={{ opacity: 0, x: -40 }}
        animate={{ opacity: 1, x: 0 }}
        transition={{ duration: 0.7, ease: 'easeOut' }}
        className="hidden lg:flex flex-col justify-between w-1/2 p-12"
        style={{
          background: 'linear-gradient(135deg, #2f27ce 0%, #433bff 50%, #050315 100%)',
        }}
      >
        {/* Logo */}
        <div className="flex items-center gap-3">
          <div
            className="w-10 h-10 rounded-xl flex items-center justify-center font-bold text-lg"
            style={{ backgroundColor: 'rgba(255,255,255,0.15)', color: '#fbfbfe' }}
          >
            F
          </div>
          <span className="text-xl font-semibold" style={{ color: '#fbfbfe' }}>
            FinMate
          </span>
        </div>

        {/* Center content */}
        <div className="space-y-8">
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.3, duration: 0.6 }}
          >
            <h1 className="text-4xl font-bold leading-tight mb-4" style={{ color: '#fbfbfe' }}>
              Quản lý tài chính
              <br />
              <span style={{ color: '#dedcff' }}>thông minh hơn</span>
            </h1>
            <p className="text-lg" style={{ color: 'rgba(222,220,255,0.8)' }}>
              Theo dõi, phân tích và tối ưu hóa tài chính cá nhân của bạn một cách dễ dàng.
            </p>
          </motion.div>

          <div className="space-y-4">
            {features.map((f, i) => (
              <motion.div
                key={i}
                initial={{ opacity: 0, x: -20 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ delay: 0.5 + i * 0.15, duration: 0.5 }}
                className="flex items-center gap-3"
              >
                <div
                  className="w-9 h-9 rounded-lg flex items-center justify-center flex-shrink-0"
                  style={{ backgroundColor: 'rgba(255,255,255,0.15)', color: '#dedcff' }}
                >
                  {f.icon}
                </div>
                <span style={{ color: 'rgba(222,220,255,0.9)' }}>{f.text}</span>
              </motion.div>
            ))}
          </div>
        </div>

        {/* Footer */}
        <p className="text-sm" style={{ color: 'rgba(222,220,255,0.5)' }}>
          © 2026 FinMate. All rights reserved.
        </p>
      </motion.div>

      {/* Right Panel */}
      <div className="flex-1 flex items-center justify-center p-6">
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.6, ease: 'easeOut' }}
          className="w-full max-w-md"
        >
          {/* Mobile logo */}
          <div className="lg:hidden flex items-center justify-center gap-2 mb-10">
            <div
              className="w-9 h-9 rounded-xl flex items-center justify-center font-bold"
              style={{ backgroundColor: '#433bff', color: '#fbfbfe' }}
            >
              F
            </div>
            <span className="text-xl font-semibold" style={{ color: '#fbfbfe' }}>
              FinMate
            </span>
          </div>

          {/* Card */}
          <div
            className="rounded-2xl p-8 shadow-2xl"
            style={{
              backgroundColor: 'rgba(251,251,254,0.05)',
              border: '1px solid rgba(251,251,254,0.1)',
              backdropFilter: 'blur(20px)',
            }}
          >
            <div className="text-center mb-8">
              <h2 className="text-2xl font-bold mb-2" style={{ color: '#fbfbfe' }}>
                Chào mừng trở lại 👋
              </h2>
              <p className="text-sm" style={{ color: 'rgba(251,251,254,0.5)' }}>
                Đăng nhập để tiếp tục quản lý tài chính
              </p>
            </div>

            {/* Divider */}
            <div className="flex items-center gap-4 mb-6">
              <div className="flex-1 h-px" style={{ backgroundColor: 'rgba(251,251,254,0.1)' }} />
              <span className="text-xs" style={{ color: 'rgba(251,251,254,0.4)' }}>
                Đăng nhập với
              </span>
              <div className="flex-1 h-px" style={{ backgroundColor: 'rgba(251,251,254,0.1)' }} />
            </div>

            {/* Zalo Login Button */}
            <motion.button
              whileHover={{ scale: 1.02 }}
              whileTap={{ scale: 0.98 }}
              onClick={handleZaloLogin}
              className="w-full flex items-center justify-center gap-3 py-3.5 px-6 rounded-xl font-semibold text-white transition-all duration-200 cursor-pointer"
              style={{
                background: 'linear-gradient(135deg, #0068FF, #0052CC)',
                boxShadow: '0 4px 20px rgba(0, 104, 255, 0.4)',
              }}
            >
              <ZaloIcon />
              <span>Đăng nhập bằng Zalo</span>
            </motion.button>

            {/* Info */}
            <div
              className="mt-6 p-4 rounded-xl flex items-start gap-3"
              style={{ backgroundColor: 'rgba(67,59,255,0.1)', border: '1px solid rgba(67,59,255,0.2)' }}
            >
              <ShieldCheck className="w-4 h-4 mt-0.5 flex-shrink-0" style={{ color: '#433bff' }} />
              <p className="text-xs leading-relaxed" style={{ color: 'rgba(251,251,254,0.6)' }}>
                Thông tin của bạn được bảo mật tuyệt đối. FinMate không lưu trữ mật khẩu Zalo của bạn.
              </p>
            </div>
          </div>

          <p className="text-center text-xs mt-6" style={{ color: 'rgba(251,251,254,0.3)' }}>
            Bằng cách đăng nhập, bạn đồng ý với{' '}
            <a href="#" className="underline hover:opacity-80" style={{ color: 'rgba(251,251,254,0.5)' }}>
              Điều khoản sử dụng
            </a>{' '}
            của FinMate
          </p>
        </motion.div>
      </div>
    </div>
  )
}
