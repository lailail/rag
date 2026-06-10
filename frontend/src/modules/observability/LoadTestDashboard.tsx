"use client";

import React from "react";
import { Card, Row, Col, Statistic, Table, Alert, Typography } from "antd";
import {
  CheckCircleOutlined,
  ClockCircleOutlined,
  ThunderboltOutlined,
  CloseCircleOutlined,
} from "@ant-design/icons";
import ReactEChartsCore from "echarts-for-react/lib/core";
import * as echarts from "echarts/core";
import { BarChart, LineChart } from "echarts/charts";
import { GridComponent, TooltipComponent, LegendComponent } from "echarts/components";
import { CanvasRenderer } from "echarts/renderers";

echarts.use([BarChart, LineChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer]);

const { Text } = Typography;

/** 模拟压测档位汇总数据 */
const MOCK_LEVELS = [
  { concurrency: 5, totalRequests: 50, successRate: 0.98, avgLatencyMs: 1200, p50Ms: 1100, p95Ms: 1800, p99Ms: 2200 },
  { concurrency: 20, totalRequests: 200, successRate: 0.94, avgLatencyMs: 1850, p50Ms: 1700, p95Ms: 3200, p99Ms: 4100 },
];

/** 延迟对比柱状图 */
const latencyBarOption = {
  tooltip: { trigger: "axis" as const },
  legend: { data: ["P50", "P95", "P99"] },
  grid: { left: "3%", right: "4%", bottom: "3%", containLabel: true },
  xAxis: { type: "category" as const, data: MOCK_LEVELS.map((l) => `并发 ${l.concurrency}`) },
  yAxis: { type: "value" as const, name: "延迟 (ms)" },
  series: [
    { name: "P50", type: "bar", data: MOCK_LEVELS.map((l) => l.p50Ms) },
    { name: "P95", type: "bar", data: MOCK_LEVELS.map((l) => l.p95Ms) },
    { name: "P99", type: "bar", data: MOCK_LEVELS.map((l) => l.p99Ms) },
  ],
};

/** 成功率折线图 */
const successLineOption = {
  tooltip: { trigger: "axis" as const },
  grid: { left: "3%", right: "4%", bottom: "3%", containLabel: true },
  xAxis: { type: "category" as const, data: MOCK_LEVELS.map((l) => `并发 ${l.concurrency}`) },
  yAxis: { type: "value" as const, min: 0, max: 1, name: "成功率" },
  series: [
    { name: "成功率", type: "line", data: MOCK_LEVELS.map((l) => l.successRate), smooth: true, areaStyle: {} },
  ],
};

/**
 * 压测总览页。
 * 展示各并发档位的成功率、延迟分布（P50/P95/P99）和对比图表。
 * 当前使用 mock 数据，待后端压测查询接口就绪后替换。
 */
export default function LoadTestDashboard() {
  return (
    <div>
      <Alert
        type="warning"
        message="压测数据为模拟占位数据。运行 pnpm run-load-test 后产物在 outputs/load-test/ 目录，等待后端提供查询接口。"
        showIcon
        style={{ marginBottom: 16 }}
      />

      {/* 档位卡片 */}
      <Row gutter={[16, 16]} style={{ marginBottom: 24 }}>
        {MOCK_LEVELS.map((level) => (
          <Col span={12} key={level.concurrency}>
            <Card title={<Text strong>并发 {level.concurrency}</Text>}>
              <Row gutter={16}>
                <Col span={6}>
                  <Statistic
                    title="成功率"
                    value={level.successRate * 100}
                    suffix="%"
                    precision={1}
                    valueStyle={{ color: level.successRate >= 0.95 ? "#3f8600" : "#cf1322" }}
                    prefix={level.successRate >= 0.95 ? <CheckCircleOutlined /> : <CloseCircleOutlined />}
                  />
                </Col>
                <Col span={6}>
                  <Statistic title="P50" value={level.p50Ms} suffix="ms" prefix={<ClockCircleOutlined />} />
                </Col>
                <Col span={6}>
                  <Statistic title="P95" value={level.p95Ms} suffix="ms" prefix={<ClockCircleOutlined />} />
                </Col>
                <Col span={6}>
                  <Statistic title="P99" value={level.p99Ms} suffix="ms" prefix={<ClockCircleOutlined />} />
                </Col>
              </Row>
            </Card>
          </Col>
        ))}
      </Row>

      {/* 图表 */}
      <Row gutter={16} style={{ marginBottom: 24 }}>
        <Col span={12}>
          <Card title="延迟分布对比">
            <ReactEChartsCore echarts={echarts} option={latencyBarOption} style={{ height: 300 }} />
          </Card>
        </Col>
        <Col span={12}>
          <Card title="成功率趋势">
            <ReactEChartsCore echarts={echarts} option={successLineOption} style={{ height: 300 }} />
          </Card>
        </Col>
      </Row>

      {/* 汇总表 */}
      <Card title="档位汇总">
        <Table
          dataSource={MOCK_LEVELS}
          rowKey="concurrency"
          size="small"
          pagination={false}
          columns={[
            { title: "并发数", dataIndex: "concurrency", key: "concurrency" },
            { title: "总请求数", dataIndex: "totalRequests", key: "totalRequests" },
            { title: "成功率", dataIndex: "successRate", key: "successRate", render: (v: number) => `${(v * 100).toFixed(1)}%` },
            { title: "平均延迟", dataIndex: "avgLatencyMs", key: "avgLatencyMs", render: (v: number) => `${v} ms` },
            { title: "P50", dataIndex: "p50Ms", key: "p50Ms", render: (v: number) => `${v} ms` },
            { title: "P95", dataIndex: "p95Ms", key: "p95Ms", render: (v: number) => `${v} ms` },
            { title: "P99", dataIndex: "p99Ms", key: "p99Ms", render: (v: number) => `${v} ms` },
          ]}
        />
      </Card>
    </div>
  );
}
