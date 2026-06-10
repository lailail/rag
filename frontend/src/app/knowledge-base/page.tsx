"use client";

import React from "react";
import { Card, Row, Col, Button, Result } from "antd";
import { UploadOutlined, FileSearchOutlined } from "@ant-design/icons";
import { useRouter } from "next/navigation";

/**
 * 知识库与文档首页。
 * 提供文档上传入口和文档列表占位。
 */
export default function KnowledgeBasePage() {
  const router = useRouter();

  return (
    <div>
      <Row gutter={[16, 16]}>
        {/* 文档上传入口 */}
        <Col span={8}>
          <Card
            hoverable
            onClick={() => router.push("/knowledge-base/upload")}
            style={{ textAlign: "center", cursor: "pointer" }}
          >
            <UploadOutlined style={{ fontSize: 48, color: "#1677ff", marginBottom: 16 }} />
            <Card.Meta
              title="上传文档"
              description="发起新的文档上传，支持分片续传"
            />
            <Button type="primary" style={{ marginTop: 16 }}>
              进入上传
            </Button>
          </Card>
        </Col>

        {/* 文档列表占位 */}
        <Col span={8}>
          <Card style={{ textAlign: "center" }}>
            <FileSearchOutlined style={{ fontSize: 48, color: "#999", marginBottom: 16 }} />
            <Card.Meta
              title="文档列表"
              description="查看知识库下的文档状态（即将上线）"
            />
          </Card>
        </Col>
      </Row>
    </div>
  );
}
