"use client";

import React, { useState } from "react";
import { Layout, Menu, theme } from "antd";
import {
  DashboardOutlined,
  FolderOpenOutlined,
  WechatOutlined,
  BarChartOutlined,
  LineChartOutlined,
  SettingOutlined,
} from "@ant-design/icons";
import { usePathname, useRouter } from "next/navigation";

const { Header, Sider, Content } = Layout;

/**
 * 一级导航菜单项定义。
 * key 对应路由路径，label 为中文菜单名。
 */
const NAV_ITEMS = [
  { key: "/dashboard", label: "工作台", icon: <DashboardOutlined /> },
  { key: "/knowledge-base", label: "知识库与文档", icon: <FolderOpenOutlined /> },
  { key: "/chat", label: "问答中心", icon: <WechatOutlined /> },
  { key: "/evaluation", label: "评测中心", icon: <BarChartOutlined /> },
  { key: "/observability", label: "压测与观测", icon: <LineChartOutlined /> },
  { key: "/settings", label: "系统设置", icon: <SettingOutlined /> },
];

/**
 * 主布局组件。
 * 提供侧边栏导航（Sider）、顶部标题栏（Header）和内容区（Content）。
 */
export default function MainLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const pathname = usePathname();
  const router = useRouter();
  const [collapsed, setCollapsed] = useState(false);

  const {
    token: { colorBgContainer, borderRadiusLG },
  } = theme.useToken();

  // 根据当前路径选中对应菜单项
  const selectedKey = NAV_ITEMS.find((item) =>
    pathname.startsWith(item.key)
  )?.key ?? "/dashboard";

  /**
   * 菜单点击跳转到对应路由。
   */
  const handleMenuClick = (info: { key: string }) => {
    router.push(info.key);
  };

  return (
    <Layout style={{ minHeight: "100vh" }}>
      {/* 侧边栏导航 */}
      <Sider
        collapsible
        collapsed={collapsed}
        onCollapse={setCollapsed}
        width={220}
        style={{ overflow: "auto" }}
      >
        {/* 系统标题 */}
        <div
          style={{
            height: 64,
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            color: "#fff",
            fontSize: collapsed ? 16 : 18,
            fontWeight: 600,
            whiteSpace: "nowrap",
            overflow: "hidden",
          }}
        >
          {collapsed ? "RAG" : "RAG 知识库平台"}
        </div>

        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[selectedKey]}
          items={NAV_ITEMS}
          onClick={handleMenuClick}
        />
      </Sider>

      <Layout>
        {/* 顶部标题栏 */}
        <Header
          style={{
            padding: "0 24px",
            background: colorBgContainer,
            fontSize: 16,
            fontWeight: 500,
            display: "flex",
            alignItems: "center",
            borderBottom: "1px solid #f0f0f0",
          }}
        >
          {NAV_ITEMS.find((item) => pathname.startsWith(item.key))?.label ??
            "工作台"}
        </Header>

        {/* 内容区 */}
        <Content
          style={{
            margin: 24,
            padding: 24,
            background: colorBgContainer,
            borderRadius: borderRadiusLG,
            minHeight: 280,
            overflow: "auto",
          }}
        >
          {children}
        </Content>
      </Layout>
    </Layout>
  );
}
