"use client";

import React, { useState, useCallback, useMemo } from "react";
import {
  Layout,
  Button,
  Input,
  Tag,
  Collapse,
  Empty,
  Typography,
  Space,
  Spin,
  message,
} from "antd";
import {
  PlusOutlined,
  DeleteOutlined,
  RobotOutlined,
  UserOutlined,
} from "@ant-design/icons";
import { Bubble } from "@ant-design/x";
import type { BubbleListProps } from "@ant-design/x";
import Sender from "@ant-design/x/es/sender";
import Conversations from "@ant-design/x/es/conversations";
import { useChatStore, type ChatMessage } from "@/stores/useChatStore";
import { submitQuestion } from "@/services/api/query";
import type { AnswerQueryResponse } from "@/services/dto/query";

const { Text } = Typography;

/** 欢迎态建议问题 */
const SUGGESTED_QUESTIONS = [
  "请介绍一下系统的核心功能",
  "如何上传文档并进行检索？",
  "答案引用来自哪些文档？",
];

/** 问答工作台中建议问题的气泡项 */
const WELCOME_ITEMS: BubbleListProps["items"] = [
  {
    key: "welcome",
    role: "ai",
    content: "你好！我是 RAG 知识库助手。请提出你的问题，我将基于知识库中的文档为你提供答案。",
  },
];

/**
 * 问答工作台主组件。
 * 三栏布局：左栏会话列表、中栏消息流与输入区、右栏引用侧栏。
 */
export default function ChatWorkbench() {
  const {
    sessions,
    currentSessionId,
    createSession,
    deleteSession,
    setCurrentSession,
    addMessage,
    getMessages,
  } = useChatStore();

  const [loading, setLoading] = useState(false);
  const [showFilters, setShowFilters] = useState(false);

  // 创建会话所需的基础参数
  const [tenantId, setTenantId] = useState("");
  const [kbId, setKbId] = useState("");
  // 过滤条件
  const [filterDocIds, setFilterDocIds] = useState("");
  const [filterFileNames, setFilterFileNames] = useState("");
  const [filterSectionPaths, setFilterSectionPaths] = useState("");

  const currentMessages = currentSessionId ? getMessages(currentSessionId) : [];
  const currentSession = sessions.find((s) => s.sessionId === currentSessionId);

  /**
   * 处理发送问题。
   */
  const handleSend = useCallback(
    async (text: string) => {
      if (!text.trim() || !currentSessionId || !currentSession) return;
      setLoading(true);

      const queryId = crypto.randomUUID?.() ?? `${Date.now()}`;
      const timestamp = Date.now();

      // 添加用户消息
      const userMsg: ChatMessage = {
        id: queryId,
        role: "user",
        content: text.trim(),
        timestamp,
      };
      addMessage(currentSessionId, userMsg);

      try {
        // 构造过滤条件
        const documentIds = filterDocIds
          ? filterDocIds.split(",").map((s) => s.trim()).filter(Boolean)
          : undefined;
        const fileNames = filterFileNames
          ? filterFileNames.split(",").map((s) => s.trim()).filter(Boolean)
          : undefined;
        const sectionPaths = filterSectionPaths
          ? filterSectionPaths.split(",").map((s) => s.trim()).filter(Boolean)
          : undefined;

        const response: AnswerQueryResponse = await submitQuestion({
          queryId,
          tenantId: currentSession.tenantId,
          kbId: currentSession.kbId,
          sessionId: currentSessionId,
          question: text.trim(),
          documentIds,
          fileNames,
          sectionPaths,
        });

        // 添加助手消息
        const assistantMsg: ChatMessage = {
          id: `${queryId}-answer`,
          role: "assistant",
          content: response.answerText,
          traceId: response.traceId,
          citations: response.citations,
          noAnswer: response.noAnswer,
          fallbackUsed: response.fallbackUsed,
          latencyMs: response.totalLatencyMs,
          timestamp: Date.now(),
        };
        addMessage(currentSessionId, assistantMsg);
      } catch (err) {
        // 接口异常时添加错误消息
        const errorMsg: ChatMessage = {
          id: `${queryId}-error`,
          role: "assistant",
          content: `请求失败：${err instanceof Error ? err.message : "未知错误"}`,
          fallbackUsed: true,
          timestamp: Date.now(),
        };
        addMessage(currentSessionId, errorMsg);
        message.error("问答请求失败，请检查后端服务是否正常");
      } finally {
        setLoading(false);
      }
    },
    [
      currentSessionId,
      currentSession,
      filterDocIds,
      filterFileNames,
      filterSectionPaths,
      addMessage,
    ]
  );

  /**
   * 新建会话。
   */
  const handleCreateSession = useCallback(() => {
    if (!tenantId.trim()) {
      message.warning("请先输入租户 ID");
      return;
    }
    if (!kbId.trim()) {
      message.warning("请先输入知识库 ID");
      return;
    }
    createSession(tenantId.trim(), kbId.trim());
  }, [tenantId, kbId, createSession]);

  /**
   * 构建消息气泡列表。
   * 使用 @ant-design/x Bubble.List 渲染。
   */
  const bubbleItems: BubbleListProps["items"] = useMemo(
    () =>
      currentMessages.map((msg) => ({
        key: msg.id,
        role: (msg.role === "user" ? "user" : "ai") as BubbleListProps["items"][number]["role"],
        content: msg.content,
        placement: (msg.role === "user" ? "end" : "start") as "end" | "start",
        avatar:
          msg.role === "user" ? (
            <UserOutlined style={{ fontSize: 18 }} />
          ) : (
            <RobotOutlined style={{ fontSize: 18 }} />
          ),
        footer:
          msg.role === "assistant" ? (
            <Space size="small" wrap style={{ fontSize: 12, color: "#999" }}>
              {msg.noAnswer && <Tag color="orange">资料不足</Tag>}
              {msg.fallbackUsed && <Tag color="red">回退</Tag>}
              {msg.traceId && <span>traceId: {msg.traceId.slice(0, 8)}…</span>}
              {msg.latencyMs != null && <span>{msg.latencyMs}ms</span>}
            </Space>
          ) : undefined,
        typing:
          msg.role === "assistant" && !msg.fallbackUsed
            ? { effect: "typing", step: 10, interval: 50 }
            : undefined,
      })),
    [currentMessages]
  );

  /**
   * 当前选中消息的引用（点击某条助手消息后展示）。
   */
  const [selectedCitations, setSelectedCitations] = useState<
    AnswerQueryResponse["citations"] | null
  >(null);

  // 取最新一条助手消息的引用作为当前引用展示
  const latestAssistantMsg = [...currentMessages]
    .reverse()
    .find((m) => m.role === "assistant");
  const displayCitations = selectedCitations ?? latestAssistantMsg?.citations ?? null;

  // ---------------------------------------------------------------------------

  return (
    <div style={{ display: "flex", height: "calc(100vh - 160px)", gap: 0 }}>
      {/* ======== 左栏：会话管理 ======== */}
      <div
        style={{
          width: 280,
          borderRight: "1px solid #f0f0f0",
          display: "flex",
          flexDirection: "column",
          padding: 16,
          gap: 12,
          overflow: "auto",
        }}
      >
        {/* 新建会话参数 */}
        <Input
          placeholder="租户 ID（如 tenant-a）"
          value={tenantId}
          onChange={(e) => setTenantId(e.target.value)}
          size="small"
        />
        <Input
          placeholder="知识库 ID（如 kb-policy）"
          value={kbId}
          onChange={(e) => setKbId(e.target.value)}
          size="small"
        />
        <Button
          type="primary"
          icon={<PlusOutlined />}
          onClick={handleCreateSession}
          block
        >
          新建会话
        </Button>

        {/* 会话列表 */}
        {sessions.length > 0 ? (
          <Conversations
            activeKey={currentSessionId ?? undefined}
            onActiveChange={(key) => {
              setCurrentSession(key as string);
              setSelectedCitations(null);
            }}
            items={sessions.map((s) => ({
              key: s.sessionId,
              label: (
                <div
                  style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                  }}
                >
                  <span
                    style={{
                      overflow: "hidden",
                      textOverflow: "ellipsis",
                      whiteSpace: "nowrap",
                      maxWidth: 180,
                    }}
                  >
                    {s.title}
                  </span>
                  <Button
                    type="text"
                    size="small"
                    danger
                    icon={<DeleteOutlined />}
                    onClick={(e) => {
                      e.stopPropagation();
                      deleteSession(s.sessionId);
                    }}
                  />
                </div>
              ),
            }))}
          />
        ) : (
          <Empty description="暂无会话" image={Empty.PRESENTED_IMAGE_SIMPLE} />
        )}
      </div>

      {/* ======== 中栏：消息流 + 输入区 ======== */}
      <div
        style={{
          flex: 1,
          display: "flex",
          flexDirection: "column",
          minWidth: 0,
        }}
      >
        {/* 消息区 */}
        <div style={{ flex: 1, overflow: "auto", padding: "16px 24px" }}>
          {!currentSessionId ? (
            <Empty
              description="请先创建或选择一个会话"
              style={{ marginTop: 120 }}
            />
          ) : currentMessages.length === 0 ? (
            <div style={{ maxWidth: 600, margin: "40px auto" }}>
              <Bubble.List
                items={WELCOME_ITEMS}
                role={{ ai: { placement: "start" } }}
              />
              <div style={{ marginTop: 16 }}>
                <Text type="secondary">你可以尝试以下问题：</Text>
                <div style={{ marginTop: 8, display: "flex", flexWrap: "wrap", gap: 8 }}>
                  {SUGGESTED_QUESTIONS.map((q) => (
                    <Tag
                      key={q}
                      color="blue"
                      style={{ cursor: "pointer", padding: "4px 12px" }}
                      onClick={() => handleSend(q)}
                    >
                      {q}
                    </Tag>
                  ))}
                </div>
              </div>
            </div>
          ) : (
            <div style={{ maxWidth: 720, margin: "0 auto" }}>
              <Bubble.List
                items={bubbleItems}
                role={{
                  user: { placement: "end", variant: "shadow" },
                  ai: { placement: "start", variant: "borderless" },
                }}
                autoScroll
              />
              {loading && (
                <div style={{ textAlign: "center", marginTop: 16 }}>
                  <Spin tip="正在检索和分析…" />
                </div>
              )}
            </div>
          )}
        </div>

        {/* 输入区 */}
        {currentSessionId && (
          <div style={{ borderTop: "1px solid #f0f0f0", padding: "12px 24px" }}>
            {/* 展开式过滤器 */}
            {showFilters && (
              <div
                style={{
                  marginBottom: 12,
                  padding: 12,
                  background: "#fafafa",
                  borderRadius: 8,
                  display: "flex",
                  gap: 8,
                }}
              >
                <Input
                  placeholder="限定文档 ID（逗号分隔）"
                  value={filterDocIds}
                  onChange={(e) => setFilterDocIds(e.target.value)}
                  size="small"
                  style={{ flex: 1 }}
                />
                <Input
                  placeholder="限定文件名（逗号分隔）"
                  value={filterFileNames}
                  onChange={(e) => setFilterFileNames(e.target.value)}
                  size="small"
                  style={{ flex: 1 }}
                />
                <Input
                  placeholder="限定章节路径（逗号分隔）"
                  value={filterSectionPaths}
                  onChange={(e) => setFilterSectionPaths(e.target.value)}
                  size="small"
                  style={{ flex: 1 }}
                />
              </div>
            )}

            <Sender
              loading={loading}
              placeholder="输入问题，按 Enter 发送…"
              onSubmit={handleSend}
              onCancel={() => setLoading(false)}
              footer={(_, { components: { SendButton } }) => (
                <div
                  style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    marginTop: 8,
                  }}
                >
                  <Button
                    type="link"
                    size="small"
                    onClick={() => setShowFilters(!showFilters)}
                  >
                    {showFilters ? "收起过滤条件" : "展开过滤条件"}
                  </Button>
                  <SendButton />
                </div>
              )}
            />
          </div>
        )}
      </div>

      {/* ======== 右栏：引用侧栏 ======== */}
      <div
        style={{
          width: 320,
          borderLeft: "1px solid #f0f0f0",
          overflow: "auto",
          padding: 16,
          background: "#fafafa",
        }}
      >
        <Text strong style={{ fontSize: 14, marginBottom: 12, display: "block" }}>
          引用来源
        </Text>

        {!currentSessionId ? (
          <Empty
            description="暂无会话"
            image={Empty.PRESENTED_IMAGE_SIMPLE}
          />
        ) : !displayCitations || displayCitations.length === 0 ? (
          <Empty
            description="提交问题后此处将展示引用来源"
            image={Empty.PRESENTED_IMAGE_SIMPLE}
          />
        ) : (
          <Collapse
            size="small"
            items={displayCitations.map((citation, index) => ({
              key: `${citation.documentId}-${index}`,
              label: (
                <span style={{ fontWeight: 500 }}>{citation.fileName}</span>
              ),
              children: (
                <div style={{ fontSize: 13 }}>
                  {/* 章节路径 */}
                  {citation.sectionPaths && citation.sectionPaths.length > 0 && (
                    <div style={{ marginBottom: 8 }}>
                      <Text type="secondary">章节路径：</Text>
                      <Tag>{citation.sectionPaths.join(" > ")}</Tag>
                    </div>
                  )}

                  {/* 文档 ID */}
                  <div style={{ marginBottom: 8 }}>
                    <Text type="secondary">文档 ID：</Text>
                    <Tag color="blue">{citation.documentId}</Tag>
                  </div>

                  {/* 切块 ID */}
                  {citation.chunkIds && citation.chunkIds.length > 0 && (
                    <div style={{ marginBottom: 8 }}>
                      <Text type="secondary">引用切块：</Text>
                      {citation.chunkIds.map((cid) => (
                        <Tag key={cid} color="green" style={{ marginBottom: 4 }}>
                          {cid}
                        </Tag>
                      ))}
                    </div>
                  )}

                  {/* 片段摘要 */}
                  <div>
                    <Text type="secondary">片段摘要：</Text>
                    <div
                      style={{
                        marginTop: 4,
                        padding: 8,
                        background: "#fff",
                        borderRadius: 4,
                        lineHeight: 1.6,
                      }}
                    >
                      {citation.snippet}
                    </div>
                  </div>
                </div>
              ),
            }))}
          />
        )}
      </div>
    </div>
  );
}
