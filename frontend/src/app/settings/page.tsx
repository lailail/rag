"use client";

import React from "react";
import SystemInfoPage from "@/modules/settings/SystemInfoPage";

/**
 * 系统设置页面路由。
 * 当前阶段仅展示系统信息页，后续扩展接口配置、环境变量等内部工程辅助页。
 */
export default function SettingsPage() {
  return <SystemInfoPage />;
}
