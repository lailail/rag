import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // 将 /api 请求代理转发到后端 Java 服务
  async rewrites() {
    return [
      {
        source: "/api/:path*",
        destination: "http://localhost:8088/api/:path*",
      },
    ];
  },
};

export default nextConfig;
