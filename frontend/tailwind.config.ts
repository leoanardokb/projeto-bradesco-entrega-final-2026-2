import type { Config } from "tailwindcss";

const config: Config = {
  content: ["./src/**/*.{js,ts,jsx,tsx,mdx}"],
  theme: {
    extend: {
      colors: {
        paper: "rgb(var(--color-paper) / <alpha-value>)",
        "paper-soft": "rgb(var(--color-paper-soft) / <alpha-value>)",
        surface: "rgb(var(--color-surface) / <alpha-value>)",
        ink: "rgb(var(--color-ink) / <alpha-value>)",
        "ink-muted": "rgb(var(--color-ink-muted) / <alpha-value>)",
        hairline: "rgb(var(--color-hairline) / <alpha-value>)",
        brand: {
          DEFAULT: "#CC092F",
          dark: "#A5091B",
          soft: "rgb(var(--color-brand-soft) / <alpha-value>)",
        },
        accent: {
          DEFAULT: "rgb(var(--color-accent) / <alpha-value>)",
          soft: "rgb(var(--color-brand-soft) / <alpha-value>)",
        },
        success: {
          DEFAULT: "rgb(var(--color-success) / <alpha-value>)",
          soft: "rgb(var(--color-success-soft) / <alpha-value>)",
        },
        amber: {
          DEFAULT: "rgb(var(--color-amber) / <alpha-value>)",
          soft: "rgb(var(--color-amber-soft) / <alpha-value>)",
        },
        maroon: {
          DEFAULT: "rgb(var(--color-brick) / <alpha-value>)",
          soft: "rgb(var(--color-brick-soft) / <alpha-value>)",
        },
        brick: {
          DEFAULT: "rgb(var(--color-brick) / <alpha-value>)",
          soft: "rgb(var(--color-brick-soft) / <alpha-value>)",
        },
        bradesco: {
          red: '#CC092F',
          darkRed: '#900F15',
          gray: '#EDEDED',
          darkGray: '#BCBEC0'
        }
      },
      fontFamily: {
        display: ["Bradesco Sans", "Arial", "sans-serif"],
        sans: ["Bradesco Sans", "Arial", "sans-serif"],
        mono: ["ui-monospace", "monospace"],
      },
      maxWidth: {
        content: "76rem",
      },
    },
  },
  plugins: [],
};

export default config;
