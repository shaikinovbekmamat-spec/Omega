import type { NextConfig } from 'next';
const config: NextConfig = {
  async rewrites() {
    // Vercel Services routes /api to the backend in the root vercel.json.
    if (process.env.VERCEL === '1') return [];
    return [{ source: '/api/:path*', destination: `${process.env.BACKEND_URL || 'http://127.0.0.1:8081'}/api/:path*` }];
  },
};
export default config;
