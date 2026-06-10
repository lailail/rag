"use client";

import React from "react";
import { useQuery } from "@tanstack/react-query";
import { Descriptions, Spin, Result, Button, Card, Tag } from "antd";
import { ReloadOutlined } from "@ant-design/icons";
import { getSystemInfo } from "@/services/api/system";

/**
 * 系统信息页组件。
 * 对接后端 GET /api/v1/system/info，展示系统基本信息。
 * 覆盖加载态、错误态和成功态。
 */
export default function SystemInfoPage() {
  const {
    data,
    isLoading,
    isError,
    error,
    refetch,
  } = useQuery({
    queryKey: ["systemInfo"],
    queryFn: getSystemInfo,
  });

  // 加载态
  if (isLoading) {
    return (
      <div
        style={{
          display: "flex",
          justifyContent: "center",
          alignItems: "center",
          minHeight: 200,
        }}
      >
        <Spin size="large" tip="正在获取系统信息…" />
      </div>
    );
  }

  // 错误态
  if (isError) {
    return (
      <Result
        status="error"
        title="获取系统信息失败"
        subTitle={
          error instanceof Error ? error.message : "未知错误，请稍后重试"
        }
        extra={
          <Button
            type="primary"
            icon={<ReloadOutlined />}
            onClick={() => refetch()}
          >
            重新获取
          </Button>
        }
      />
    );
  }

  // 成功态
  return (
    <div>
      <Card title="系统信息" style={{ maxWidth: 720 }}>
        <Descriptions column={1} bordered>
          <Descriptions.Item label="应用名称">
            {data?.name ?? "-"}
          </Descriptions.Item>
          <Descriptions.Item label="当前 Profile">
            {data?.profile ? (
              <Tag color="blue">{data.profile}</Tag>
            ) : (
              "-"
            )}
          </Descriptions.Item>
          <Descriptions.Item label="版本号">
            {data?.version ?? "-"}
          </Descriptions.Item>
          <Descriptions.Item label="构建时间">
            {data?.buildTime ?? "-"}
          </Descriptions.Item>
        </Descriptions>
      </Card>
    </div>
  );
}
