/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        primary: { DEFAULT: '#1A56A5', dark: '#0F3D7A', light: '#E8F0FA', xl: '#F4F7FC' },
        red: { DEFAULT: '#C41230', light: '#FFF0F0' },
        gold: { DEFAULT: '#D4A017', light: '#FFF8E8' },
        orange: '#E6781B',
        ok: '#3C9D4E',
        star: '#F5A623',
        text: { primary: '#222', secondary: '#555', light: '#999' },
        bg: '#F3F4F7',
        surface: '#FFFFFF',
        border: { DEFAULT: '#E2E5EA', light: '#EFF1F5' },
      },
      fontFamily: {
        sans: ['Microsoft YaHei', '微软雅黑', 'PingFang SC', 'sans-serif'],
      },
    },
  },
  plugins: [],
};
