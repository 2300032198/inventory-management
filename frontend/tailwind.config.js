/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        forest: {
          DEFAULT: '#123D2C',
          hover: '#0E3123',
          light: '#1B523C',
          muted: '#E6EFEA',
        },
        emerald: {
          DEFAULT: '#16A36A',
          hover: '#128858',
          soft: '#E7F6EF',
          border: '#B8E4D0',
        },
        charcoal: {
          DEFAULT: '#252A27',
          secondary: '#4E5752',
          muted: '#6B746F',
        },
        canvas: {
          DEFAULT: '#F6F8F6',
          surface: '#FFFFFF',
          border: '#E2E8E4',
          subtle: '#EDF2EE',
        },
        warn: {
          DEFAULT: '#F2C94C',
          soft: '#FEF8E6',
          text: '#7D5E08',
          border: '#F7DF93',
        },
        accentOrange: {
          DEFAULT: '#F2994A',
          soft: '#FEF2E7',
          text: '#8A4910',
          border: '#F8C99D',
        },
        danger: {
          DEFAULT: '#D94B4B',
          soft: '#FDECEC',
          text: '#8C2323',
          border: '#F2B8B8',
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'BlinkMacSystemFont', 'Segoe UI', 'sans-serif'],
      },
      boxShadow: {
        card: '0 1px 2px 0 rgba(18, 61, 44, 0.04), 0 1px 3px 0 rgba(37, 42, 39, 0.04)',
        elevated: '0 10px 24px -6px rgba(18, 61, 44, 0.12), 0 4px 8px -4px rgba(37, 42, 39, 0.06)',
      },
      borderRadius: {
        card: '12px',
      },
    },
  },
  plugins: [],
};
