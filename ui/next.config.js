/** @type {import('next').NextConfig} */
const nextConfig = {
  reactStrictMode: true,
  swcMinify: true,
  async rewrites() {
    return [
      {
        source: '/api/upload',
        destination: 'http://127.0.0.1:8081/upload',
      },
      {
        source: '/api/download/:port',
        destination: 'http://127.0.0.1:8081/download/:port',
      },
    ];
  },
}

module.exports = nextConfig
