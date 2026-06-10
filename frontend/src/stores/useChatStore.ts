/**
 * 问答工作台客户端状态 Store（Zustand）。
 * 管理会话列表、当前会话和消息历史。
 */

import { create } from "zustand";
import type { AnswerCitation } from "@/services/dto/query";

/** 单条消息 */
export interface ChatMessage {
  /** 消息唯一标识 */
  id: string;
  /** 角色：用户或助手 */
  role: "user" | "assistant";
  /** 消息正文 */
  content: string;
  /** 链路追踪标识（仅助手消息） */
  traceId?: string;
  /** 引用列表（仅助手消息） */
  citations?: AnswerCitation[];
  /** 是否无答案（仅助手消息） */
  noAnswer?: boolean;
  /** 是否发生回退（仅助手消息） */
  fallbackUsed?: boolean;
  /** 全链路耗时 ms（仅助手消息） */
  latencyMs?: number;
  /** 消息时间戳 */
  timestamp: number;
}

/** 会话 */
export interface ChatSession {
  /** 会话标识 */
  sessionId: string;
  /** 知识库标识 */
  kbId: string;
  /** 租户标识 */
  tenantId: string;
  /** 会话标题（首条问题摘要） */
  title: string;
  /** 创建时间戳 */
  createdAt: number;
}

/** Chat Store 状态与方法 */
interface ChatState {
  /** 所有会话列表 */
  sessions: ChatSession[];
  /** 当前选中会话 ID */
  currentSessionId: string | null;
  /** 所有消息（按会话 ID 分组） */
  messagesBySession: Record<string, ChatMessage[]>;

  /** 新建会话 */
  createSession: (tenantId: string, kbId: string) => string;
  /** 删除会话 */
  deleteSession: (sessionId: string) => void;
  /** 切换当前会话 */
  setCurrentSession: (sessionId: string) => void;
  /** 添加消息到当前会话，如为首条消息则自动更新标题 */
  addMessage: (sessionId: string, message: ChatMessage) => void;
  /** 获取指定会话的消息列表 */
  getMessages: (sessionId: string) => ChatMessage[];
}

/**
 * 生成简易 UUID。
 */
function generateId(): string {
  if (typeof crypto !== "undefined" && crypto.randomUUID) {
    return crypto.randomUUID();
  }
  return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}

/**
 * 问答工作台状态 Store。
 */
export const useChatStore = create<ChatState>((set, get) => ({
  sessions: [],
  currentSessionId: null,
  messagesBySession: {},

  createSession: (tenantId: string, kbId: string) => {
    const sessionId = `session-${generateId()}`;
    const newSession: ChatSession = {
      sessionId,
      tenantId,
      kbId,
      title: "新建会话",
      createdAt: Date.now(),
    };
    set((state) => ({
      sessions: [...state.sessions, newSession],
      currentSessionId: sessionId,
    }));
    return sessionId;
  },

  deleteSession: (sessionId: string) => {
    set((state) => {
      const sessions = state.sessions.filter((s) => s.sessionId !== sessionId);
      const { [sessionId]: _, ...messagesBySession } = state.messagesBySession;
      return {
        sessions,
        messagesBySession,
        currentSessionId:
          state.currentSessionId === sessionId
            ? sessions[0]?.sessionId ?? null
            : state.currentSessionId,
      };
    });
  },

  setCurrentSession: (sessionId: string) => {
    set({ currentSessionId: sessionId });
  },

  addMessage: (sessionId: string, message: ChatMessage) => {
    set((state) => {
      const prevMessages = state.messagesBySession[sessionId] ?? [];
      const isFirstMessage = prevMessages.length === 0;

      // 首条用户消息作为会话标题
      const sessions = isFirstMessage
        ? state.sessions.map((s) =>
            s.sessionId === sessionId && message.role === "user"
              ? { ...s, title: message.content.slice(0, 30) }
              : s
          )
        : state.sessions;

      return {
        sessions,
        messagesBySession: {
          ...state.messagesBySession,
          [sessionId]: [...prevMessages, message],
        },
      };
    });
  },

  getMessages: (sessionId: string) => {
    return get().messagesBySession[sessionId] ?? [];
  },
}));
