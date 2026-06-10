/**
 * 全局应用客户端状态（Zustand）。
 * 用于保存跨组件的轻量交互状态，不存储服务端数据。
 */

import { create } from "zustand";

/** 应用级别 Store 的状态结构 */
interface AppState {
  /** 侧边栏折叠状态 */
  sidebarCollapsed: boolean;
  /** 切换侧边栏折叠状态 */
  toggleSidebar: () => void;
}

/**
 * 全局应用 Store。
 * 管理侧边栏折叠等全局 UI 状态。
 */
export const useAppStore = create<AppState>((set) => ({
  sidebarCollapsed: false,
  toggleSidebar: () =>
    set((state) => ({ sidebarCollapsed: !state.sidebarCollapsed })),
}));
