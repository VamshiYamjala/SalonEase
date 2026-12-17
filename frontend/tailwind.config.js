/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        cream: '#FAF7F2',
        ivory: '#FFFDF9',
        sand: '#EFE8DC',
        charcoal: '#1F1D1B',
        espresso: '#3B342E',
        taupe: '#7A7067',
        roseAccent: '#B87A7A',
        roseDark: '#9A5F5F',
        goldAccent: '#C4A265',
        goldSoft: '#E9DCC3',
      },
      fontFamily: {
        serif: ['"Cormorant Garamond"', 'Georgia', 'serif'],
        sans: ['"Plus Jakarta Sans"', 'system-ui', 'sans-serif'],
      },
      boxShadow: {
        soft: '0 10px 30px -12px rgba(31, 29, 27, 0.08)',
      },
    },
  },
  plugins: [],
};
