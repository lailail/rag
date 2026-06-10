"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";

/**
 * 根路由页面。
 * 自动重定向到工作台首页。
 */
export default function HomePage() {
  const router = useRouter();

  useEffect(() => {
    router.replace("/dashboard");
  }, [router]);

  return null;
}
