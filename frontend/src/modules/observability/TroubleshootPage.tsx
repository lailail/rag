"use client";

import React from "react";
import { Card, Input, Steps, Collapse, Typography, Space, Tag, Divider, Table } from "antd";
import {
  SearchOutlined,
  FileTextOutlined,
  BugOutlined,
  ApiOutlined,
  NodeIndexOutlined,
} from "@ant-design/icons";

const { Text, Paragraph, Title } = Typography;

/**
 * 观测排障页。
 * 提供 traceId/queryId/sessionId 查询入口和分步排障指引。
 * 纯前端静态内容，不依赖后端接口。
 */
export default function TroubleshootPage() {
  return (
    <div style={{ maxWidth: 900 }}>
      {/* 查询入口 */}
      <Card title="链路查询" style={{ marginBottom: 24 }}>
        <Space direction="vertical" style={{ width: "100%" }} size="middle">
          <Input.Search
            placeholder="输入 traceId（如 550e8400-e29b-41d4-a716-446655440000）"
            enterButton={<><SearchOutlined /> 查询 traceId</>}
            size="large"
            onSearch={(value) => {
              // 排障查询暂为占位，实际需后端提供链路查询接口
            }}
          />
          <Space>
            <Input.Search
              placeholder="输入 queryId"
              enterButton="查询 queryId"
              style={{ width: 280 }}
              onSearch={() => {}}
            />
            <Input.Search
              placeholder="输入 sessionId"
              enterButton="查询 sessionId"
              style={{ width: 280 }}
              onSearch={() => {}}
            />
          </Space>
          <Text type="secondary">
            当前为前端占位，输入 ID 后暂不会发起查询。需后端提供链路查询接口后方可实际查询。
          </Text>
        </Space>
      </Card>

      {/* 排障步骤 */}
      <Card title="分步排障指引" style={{ marginBottom: 24 }}>
        <Steps
          direction="vertical"
          current={-1}
          items={[
            {
              title: "第一步：获取 traceId",
              description: (
                <div>
                  <Paragraph>
                    每次问答请求的 HTTP 响应头或响应体中均包含 <Tag>traceId</Tag>。
                    前端问答工作台每条 AI 答案下方也展示了 traceId 前 8 位。
                  </Paragraph>
                  <Text type="secondary">
                    日志可通过 <code>grep traceId=xxx startup.out.log</code> 或日志平台检索。
                  </Text>
                </div>
              ),
              icon: <SearchOutlined />,
            },
            {
              title: "第二步：确认租户/知识库/会话上下文",
              description: (
                <div>
                  <Paragraph>
                    排障时先确认 <Tag>tenantId</Tag>、<Tag>kbId</Tag>、<Tag>sessionId</Tag> 是否正确，
                    避免因为错误的过滤条件或知识库配置导致检索召回为空。
                  </Paragraph>
                </div>
              ),
              icon: <FileTextOutlined />,
            },
            {
              title: "第三步：定位链路阶段",
              description: (
                <div>
                  <Paragraph>RAG 主链路为：</Paragraph>
                  <Space wrap>
                    <Tag color="blue">Session Load</Tag>→<Tag color="cyan">Query Rewrite</Tag>
                    →<Tag color="green">Recall（词法 + 向量 + RRF 融合）</Tag>
                    →<Tag color="orange">Rerank</Tag>→<Tag color="purple">Compression</Tag>
                    →<Tag color="red">Answer（DeepSeek）</Tag>
                  </Space>
                  <Paragraph style={{ marginTop: 12 }}>
                    日志中每个阶段都有独立的耗时记录（<code>rag_*_latency_ms</code>），
                    可以快速确定耗时瓶颈或失败阶段。
                  </Paragraph>
                </div>
              ),
              icon: <ApiOutlined />,
            },
            {
              title: "第四步：排查常见失败原因",
              description: (
                <Collapse
                  size="small"
                  items={[
                    {
                      key: "1",
                      label: "检索召回结果为空",
                      children:
                        "检查 Elasticsearch 索引是否存在、embedding 模型是否正常、数据是否已成功写入 ES。查看 index_task 表确认文档索引状态。",
                    },
                    {
                      key: "2",
                      label: "大模型返回空或异常",
                      children:
                        "检查 DeepSeek API Key 是否有效、模型配额是否充足、请求是否超时。查看 answer 阶段日志确认 provider 返回的原始错误。",
                    },
                    {
                      key: "3",
                      label: "全链路耗时过长",
                      children:
                        "逐段检查 rag_*_latency_ms 指标：recall > 2s 需检查 ES 集群负载、rerank 过慢需检查 rerank 提供方、answer > 10s 需检查模型方响应速度。",
                    },
                    {
                      key: "4",
                      label: "找不到 traceId",
                      children:
                        "确认请求是否经过了 TraceIdFilter（HTTP 请求头应包含 X-Trace-Id）。检查日志 pattern 中是否包含 %X{traceId:-}。",
                    },
                  ]}
                />
              ),
              icon: <BugOutlined />,
            },
          ]}
        />
      </Card>

      {/* 关键指标参考 */}
      <Card title="关键指标参考">
        <Table
          dataSource={[
            { metric: "rag_recall_latency_ms", desc: "混合召回耗时", healthy: "< 500ms", warn: "> 2s" },
            { metric: "rag_rerank_latency_ms", desc: "重排耗时", healthy: "< 200ms", warn: "> 1s" },
            { metric: "rag_answer_latency_ms", desc: "答案生成耗时", healthy: "< 5s", warn: "> 10s" },
            { metric: "rag_query_latency_ms", desc: "全链路总耗时", healthy: "< 3s", warn: "> 8s" },
            { metric: "rag_query_success_count", desc: "问答成功次数", healthy: "—", warn: "下降趋势" },
            { metric: "rag_query_fallback_count", desc: "回退次数", healthy: "0", warn: "持续增长" },
            { metric: "rag_no_answer_count", desc: "无答案次数", healthy: "—", warn: "占比 > 30%" },
          ]}
          rowKey="metric"
          size="small"
          pagination={false}
          columns={[
            { title: "指标名称", dataIndex: "metric", key: "metric", render: (v: string) => <code>{v}</code> },
            { title: "说明", dataIndex: "desc", key: "desc" },
            { title: "健康范围", dataIndex: "healthy", key: "healthy", render: (v: string) => <Text type="success">{v}</Text> },
            { title: "告警阈值", dataIndex: "warn", key: "warn", render: (v: string) => <Text type="danger">{v}</Text> },
          ]}
        />
      </Card>
    </div>
  );
}

