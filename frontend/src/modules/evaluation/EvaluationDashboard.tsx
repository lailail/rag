"use client";

import React from "react";
import { Card, Row, Col, Statistic, Descriptions, Tag, Alert, Table, Typography } from "antd";
import {
  CheckCircleOutlined,
  FallOutlined,
  ClockCircleOutlined,
  FileSearchOutlined,
  ExclamationCircleOutlined,
  RiseOutlined,
} from "@ant-design/icons";
import ReactEChartsCore from "echarts-for-react/lib/core";
import * as echarts from "echarts/core";
import { LineChart } from "echarts/charts";
import { GridComponent, TooltipComponent, LegendComponent } from "echarts/components";
import { CanvasRenderer } from "echarts/renderers";

// 按需注册 echarts 模块
echarts.use([LineChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer]);

const { Text } = Typography;

/**
 * 模拟多轮评测汇总数据。
 * 实际数据需后端提供评测结果查询接口后接入。
 */
const MOCK_SUMMARIES = [
  { runId: "run-003", datasetVersion: "phase6-baseline-v1", sampleCount: 50, recallHitRate: 0.84, citationHitRate: 0.78, answerPointHitRate: 0.72, noAnswerAccuracy: 0.90, fallbackRate: 0.06, averageTotalLatencyMs: 1840 },
  { runId: "run-002", datasetVersion: "phase6-baseline-v1", sampleCount: 50, recallHitRate: 0.80, citationHitRate: 0.74, answerPointHitRate: 0.68, noAnswerAccuracy: 0.88, fallbackRate: 0.08, averageTotalLatencyMs: 1950 },
  { runId: "run-001", datasetVersion: "phase6-baseline-v1", sampleCount: 50, recallHitRate: 0.76, citationHitRate: 0.70, answerPointHitRate: 0.65, noAnswerAccuracy: 0.85, fallbackRate: 0.10, averageTotalLatencyMs: 2100 },
];

const latest = MOCK_SUMMARIES[0];

/** 趋势图 echarts 配置 */
const trendOption = {
  tooltip: { trigger: "axis" as const },
  legend: { data: ["Recall 命中率", "引用命中率", "答案要点命中率", "回退率"] },
  grid: { left: "3%", right: "4%", bottom: "3%", containLabel: true },
  xAxis: { type: "category" as const, data: MOCK_SUMMARIES.map((s) => s.runId).reverse() },
  yAxis: { type: "value" as const, min: 0, max: 1 },
  series: [
    { name: "Recall 命中率", type: "line", data: MOCK_SUMMARIES.map((s) => s.recallHitRate).reverse(), smooth: true },
    { name: "引用命中率", type: "line", data: MOCK_SUMMARIES.map((s) => s.citationHitRate).reverse(), smooth: true },
    { name: "答案要点命中率", type: "line", data: MOCK_SUMMARIES.map((s) => s.answerPointHitRate).reverse(), smooth: true },
    { name: "回退率", type: "line", data: MOCK_SUMMARIES.map((s) => s.fallbackRate).reverse(), smooth: true },
  ],
};

/**
 * 评测总览页。
 * 展示评测数据集版本、关键指标卡片、变化趋势图和最近一次 summary。
 * 当前使用 mock 数据，后端接口就绪后替换数据源。
 */
export default function EvaluationDashboard() {
  return (
    <div>
      <Alert
        type="warning"
        message="评测数据为模拟占位数据，等待后端评测结果查询接口就绪后接入真实数据。"
        showIcon
        style={{ marginBottom: 16 }}
      />

      {/* 关键指标卡片 */}
      <Row gutter={[16, 16]} style={{ marginBottom: 24 }}>
        <Col span={6}>
          <Card>
            <Statistic
              title="Recall 文档命中率"
              value={latest.recallHitRate * 100}
              suffix="%"
              precision={1}
              valueStyle={{ color: "#3f8600" }}
              prefix={<CheckCircleOutlined />}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic
              title="引用文档命中率"
              value={latest.citationHitRate * 100}
              suffix="%"
              precision={1}
              valueStyle={{ color: "#3f8600" }}
              prefix={<FileSearchOutlined />}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic
              title="回退率"
              value={latest.fallbackRate * 100}
              suffix="%"
              precision={1}
              valueStyle={{ color: latest.fallbackRate > 0.1 ? "#cf1322" : "#3f8600" }}
              prefix={latest.fallbackRate > 0.1 ? <ExclamationCircleOutlined /> : <FallOutlined />}
            />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic
              title="平均全链路耗时"
              value={latest.averageTotalLatencyMs}
              suffix="ms"
              precision={0}
              prefix={<ClockCircleOutlined />}
            />
          </Card>
        </Col>
      </Row>

      {/* 趋势图 */}
      <Card title="指标变化趋势" style={{ marginBottom: 24 }}>
        <ReactEChartsCore echarts={echarts} option={trendOption} style={{ height: 360 }} />
      </Card>

      {/* Summary 详情 */}
      <Card title="最近一次运行详情">
        <Descriptions bordered column={2} size="small">
          <Descriptions.Item label="运行 ID">{latest.runId}</Descriptions.Item>
          <Descriptions.Item label="数据集版本">
            <Tag color="blue">{latest.datasetVersion}</Tag>
          </Descriptions.Item>
          <Descriptions.Item label="样本数">{latest.sampleCount}</Descriptions.Item>
          <Descriptions.Item label="Recall 命中率">{(latest.recallHitRate * 100).toFixed(1)}%</Descriptions.Item>
          <Descriptions.Item label="引用命中率">{(latest.citationHitRate * 100).toFixed(1)}%</Descriptions.Item>
          <Descriptions.Item label="答案要点命中率">{(latest.answerPointHitRate * 100).toFixed(1)}%</Descriptions.Item>
          <Descriptions.Item label="无答案准确率">{(latest.noAnswerAccuracy * 100).toFixed(1)}%</Descriptions.Item>
          <Descriptions.Item label="回退率">{(latest.fallbackRate * 100).toFixed(1)}%</Descriptions.Item>
          <Descriptions.Item label="平均全链路耗时">{latest.averageTotalLatencyMs.toFixed(0)} ms</Descriptions.Item>
        </Descriptions>
      </Card>

      {/* 历史运行记录 */}
      <Card title="历史运行记录" style={{ marginTop: 24 }}>
        <Table
          dataSource={MOCK_SUMMARIES}
          rowKey="runId"
          size="small"
          pagination={false}
          columns={[
            { title: "Run ID", dataIndex: "runId", key: "runId" },
            { title: "数据集版本", dataIndex: "datasetVersion", key: "datasetVersion" },
            { title: "样本数", dataIndex: "sampleCount", key: "sampleCount" },
            { title: "Recall 命中率", dataIndex: "recallHitRate", key: "recallHitRate", render: (v: number) => `${(v * 100).toFixed(1)}%` },
            { title: "引用命中率", dataIndex: "citationHitRate", key: "citationHitRate", render: (v: number) => `${(v * 100).toFixed(1)}%` },
            { title: "回退率", dataIndex: "fallbackRate", key: "fallbackRate", render: (v: number) => `${(v * 100).toFixed(1)}%` },
            { title: "平均耗时", dataIndex: "averageTotalLatencyMs", key: "averageTotalLatencyMs", render: (v: number) => `${v.toFixed(0)} ms` },
          ]}
        />
      </Card>
    </div>
  );
}
