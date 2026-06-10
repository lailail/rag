"use client";

import React from "react";
import { Card, Row, Col, Statistic, List, Tag, Button, Typography, Empty, Space } from "antd";
import {
  CheckCircleOutlined,
  UploadOutlined,
  WechatOutlined,
  BarChartOutlined,
  BugOutlined,
  MessageOutlined,
} from "@ant-design/icons";
import { useRouter } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { getSystemInfo } from "@/services/api/system";
import { useChatStore } from "@/stores/useChatStore";

const { Text } = Typography;

/**
 * 工作台首页。
 * 展示系统概览、最近问答和快捷入口。
 */
export default function DashboardHome() {
  const router = useRouter();
  const sessions = useChatStore((s) => s.sessions);

  // 获取系统状态
  const { data: systemInfo, isLoading } = useQuery({
    queryKey: ["systemInfo"],
    queryFn: getSystemInfo,
  });

  /** 快捷入口卡片列表 */
  const shortcuts = [
    {
      key: "upload",
      title: "上传文档",
      desc: "发起新的文档上传任务",
      icon: <UploadOutlined style={{ fontSize: 32, color: "#1677ff" }} />,
      onClick: () => router.push("/knowledge-base/upload"),
    },
    {
      key: "chat",
      title: "问答工作台",
      desc: "基于知识库进行多轮问答",
      icon: <WechatOutlined style={{ fontSize: 32, color: "#52c41a" }} />,
      onClick: () => router.push("/chat"),
    },
    {
      key: "evaluation",
      title: "评测中心",
      desc: "查看离线评测结果与对比",
      icon: <BarChartOutlined style={{ fontSize: 32, color: "#fa8c16" }} />,
      onClick: () => router.push("/evaluation"),
    },
    {
      key: "troubleshoot",
      title: "排障指引",
      desc: "通过 traceId 定位问题链路",
      icon: <BugOutlined style={{ fontSize: 32, color: "#eb2f96" }} />,
      onClick: () => router.push("/observability/troubleshoot"),
    },
  ];

  /** 最近会话列表 */
  const recentSessions = [...sessions]
    .sort((a, b) => b.createdAt - a.createdAt)
    .slice(0, 5);

  return (
    <div>
      {/* 快捷入口 */}
      <Row gutter={[16, 16]} style={{ marginBottom: 24 }}>
        {shortcuts.map((item) => (
          <Col span={6} key={item.key}>
            <Card hoverable onClick={item.onClick} style={{ textAlign: "center", cursor: "pointer" }}>
              <div style={{ marginBottom: 8 }}>{item.icon}</div>
              <Text strong>{item.title}</Text>
              <br />
              <Text type="secondary" style={{ fontSize: 12 }}>
                {item.desc}
              </Text>
            </Card>
          </Col>
        ))}
      </Row>

      <Row gutter={[16, 16]}>
        {/* 系统状态 */}
        <Col span={12}>
          <Card title="系统状态" loading={isLoading}>
            {systemInfo ? (
              <Row gutter={16}>
                <Col span={8}>
                  <Statistic
                    title="应用"
                    value={systemInfo.name ?? "RAG"}
                    prefix={<CheckCircleOutlined style={{ color: "#52c41a" }} />}
                  />
                </Col>
                <Col span={8}>
                  <Statistic title="Profile" value={systemInfo.profile ?? "-"} />
                </Col>
                <Col span={8}>
                  <Statistic title="版本" value={systemInfo.version ?? "-"} />
                </Col>
              </Row>
            ) : (
              <Text type="secondary">无法获取系统信息，请检查后端服务是否正常</Text>
            )}
          </Card>
        </Col>

        {/* 最近问答 */}
        <Col span={12}>
          <Card
            title="最近问答"
            extra={
              recentSessions.length > 0 && (
                <Button type="link" size="small" onClick={() => router.push("/chat")}>
                  查看全部
                </Button>
              )
            }
          >
            {recentSessions.length > 0 ? (
              <List
                size="small"
                dataSource={recentSessions}
                renderItem={(session) => (
                  <List.Item
                    style={{ cursor: "pointer" }}
                    onClick={() => {
                      useChatStore.getState().setCurrentSession(session.sessionId);
                      router.push("/chat");
                    }}
                  >
                    <List.Item.Meta
                      avatar={<MessageOutlined />}
                      title={session.title}
                      description={
                        <Space size="small">
                          <Tag>{session.tenantId}</Tag>
                          <Text type="secondary" style={{ fontSize: 12 }}>
                            {new Date(session.createdAt).toLocaleString("zh-CN")}
                          </Text>
                        </Space>
                      }
                    />
                  </List.Item>
                )}
              />
            ) : (
              <Empty
                description="暂无问答记录"
                image={Empty.PRESENTED_IMAGE_SIMPLE}
              >
                <Button type="primary" onClick={() => router.push("/chat")}>
                  开始问答
                </Button>
              </Empty>
            )}
          </Card>
        </Col>
      </Row>
    </div>
  );
}
