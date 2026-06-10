"use client";

import React, { useState, useCallback, useRef } from "react";
import {
  Card,
  Form,
  Input,
  InputNumber,
  Button,
  Select,
  Steps,
  Result,
  Descriptions,
  Tag,
  Space,
  Alert,
  message,
} from "antd";
import {
  CloudUploadOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined,
  LoadingOutlined,
  FileOutlined,
  ReloadOutlined,
} from "@ant-design/icons";
import {
  initUploadSession,
  markPartCompleted,
  completeUpload,
  uploadPartToUrl,
} from "@/services/api/upload";
import type { InitUploadSessionResponse, CompleteUploadResponse } from "@/services/dto/upload";

/** 上传流程阶段 */
type UploadStage =
  | "idle"       // 待填写表单
  | "initializing" // 正在初始化上传会话
  | "uploading"  // 正在上传分片
  | "completing" // 正在完成会话
  | "done"       // 上传完成
  | "error";     // 出错

/** 单个分片的上传状态 */
interface PartState {
  partNumber: number;
  status: "waiting" | "uploading" | "done" | "error";
  etag?: string;
  errorMessage?: string;
}

/** 默认支持的 MIME 类型选项 */
const CONTENT_TYPE_OPTIONS = [
  { value: "application/pdf", label: "PDF (.pdf)" },
  { value: "image/png", label: "PNG (.png)" },
  { value: "image/jpeg", label: "JPEG (.jpg)" },
  { value: "application/vnd.openxmlformats-officedocument.wordprocessingml.document", label: "Word (.docx)" },
  { value: "text/plain", label: "文本 (.txt)" },
];

/**
 * 文档上传页组件。
 * 统一管理上传三步流程：初始化会话 → 分片上传 → 完成会话。
 */
export default function DocumentUploadPage() {
  const [form] = Form.useForm();

  /** 当前上传阶段 */
  const [stage, setStage] = useState<UploadStage>("idle");
  /** 初始化返回的会话信息 */
  const [sessionInfo, setSessionInfo] = useState<InitUploadSessionResponse | null>(null);
  /** 各分片状态列表 */
  const [parts, setParts] = useState<PartState[]>([]);
  /** 完成上传后的结果 */
  const [result, setResult] = useState<CompleteUploadResponse | null>(null);
  /** 错误信息 */
  const [errorMessage, setErrorMessage] = useState<string>("");
  /** 选中的文件 */
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  /** 上传是否已被取消 */
  const cancelledRef = useRef(false);

  /**
   * 处理文件选择。
   * 仅读取文件元信息（名称、大小、类型），不触发自动上传。
   */
  const handleFileSelect = useCallback(
    (file: File) => {
      setSelectedFile(file);
      form.setFieldsValue({
        fileName: file.name,
        fileSize: file.size,
        contentType: file.type || "application/pdf",
      });
      return false; // 阻止 Ant Design Upload 自动上传
    },
    [form]
  );

  /**
   * 步骤一：初始化上传会话。
   */
  const handleInit = useCallback(async () => {
    try {
      const values = await form.validateFields();
      setStage("initializing");
      setErrorMessage("");
      cancelledRef.current = false;

      const response = await initUploadSession({
        tenantId: values.tenantId,
        kbId: values.kbId,
        fileName: values.fileName,
        contentType: values.contentType,
        fileSize: values.fileSize,
        requestedPartSize: values.requestedPartSize,
      });

      setSessionInfo(response);

      // 初始化所有分片为"等待中"
      const partStates: PartState[] = response.parts.map((p) => ({
        partNumber: p.partNumber,
        status: "waiting",
      }));
      setParts(partStates);

      // 进入上传阶段，自动开始上传
      setStage("uploading");
      uploadAllParts(response, partStates, values.fileSize);
    } catch (err) {
      setStage("error");
      setErrorMessage(err instanceof Error ? err.message : "初始化上传会话失败");
    }
  }, [form]);

  /**
   * 逐片上传所有分片。
   * 每片独立 PUT 到 MinIO，完成后调后端接口确认。
   */
  const uploadAllParts = useCallback(
    async (session: InitUploadSessionResponse, partStates: PartState[], fileSize: number) => {
      if (!selectedFile) {
        setStage("error");
        setErrorMessage("未选择文件");
        return;
      }

      for (const partInfo of session.parts) {
        if (cancelledRef.current) return;

        // 标记当前分片为"上传中"
        updatePartStatus(partInfo.partNumber, "uploading");

        try {
          // 从文件中切出当前分片的字节范围
          const start = (partInfo.partNumber - 1) * session.partSize;
          const end = Math.min(start + session.partSize, fileSize);
          const chunk = selectedFile.slice(start, end);

          // 直接 PUT 到 MinIO 预签名 URL
          const etag = await uploadPartToUrl(partInfo.uploadUrl, chunk);

          // 通知后端此分片已完成
          await markPartCompleted(
            session.uploadSessionId,
            partInfo.partNumber,
            etag
          );

          // 标记为"已完成"
          updatePartStatus(partInfo.partNumber, "done", etag);
        } catch (err) {
          updatePartStatus(
            partInfo.partNumber,
            "error",
            undefined,
            err instanceof Error ? err.message : "分片上传失败"
          );
        }
      }
    },
    [selectedFile]
  );

  /**
   * 更新指定分片的状态。
   */
  const updatePartStatus = useCallback(
    (partNumber: number, status: PartState["status"], etag?: string, errorMessage?: string) => {
      setParts((prev) =>
        prev.map((p) =>
          p.partNumber === partNumber ? { ...p, status, etag, errorMessage } : p
        )
      );
    },
    []
  );

  /**
   * 步骤二/三：所有分片上传完成后，调完成接口。
   */
  const handleComplete = useCallback(async () => {
    if (!sessionInfo) return;
    setStage("completing");
    setErrorMessage("");

    try {
      const response = await completeUpload(sessionInfo.uploadSessionId);
      setResult(response);
      setStage("done");
    } catch (err) {
      setStage("error");
      setErrorMessage(err instanceof Error ? err.message : "完成上传失败");
    }
  }, [sessionInfo]);

  /**
   * 重试失败的单个分片。
   */
  const retryPart = useCallback(
    async (partNumber: number) => {
      if (!sessionInfo || !selectedFile) return;

      const partInfo = sessionInfo.parts.find((p) => p.partNumber === partNumber);
      if (!partInfo) return;

      updatePartStatus(partNumber, "uploading");

      try {
        const start = (partNumber - 1) * sessionInfo.partSize;
        const end = Math.min(start + sessionInfo.partSize, selectedFile.size);
        const chunk = selectedFile.slice(start, end);

        const etag = await uploadPartToUrl(partInfo.uploadUrl, chunk);
        await markPartCompleted(sessionInfo.uploadSessionId, partNumber, etag);
        updatePartStatus(partNumber, "done", etag);
      } catch (err) {
        updatePartStatus(
          partNumber,
          "error",
          undefined,
          err instanceof Error ? err.message : "重试失败"
        );
      }
    },
    [sessionInfo, selectedFile, updatePartStatus]
  );

  /**
   * 重置所有状态，回到初始表单。
   */
  const handleReset = useCallback(() => {
    setStage("idle");
    setSessionInfo(null);
    setParts([]);
    setResult(null);
    setErrorMessage("");
    setSelectedFile(null);
    cancelledRef.current = true;
    form.resetFields();
  }, [form]);

  /** 是否有分片全部完成 */
  const allPartsDone = parts.length > 0 && parts.every((p) => p.status === "done");
  /** 是否有分片失败 */
  const hasFailedParts = parts.some((p) => p.status === "error");
  /** 当前进度（已完成分片数 / 总分片数） */
  const doneCount = parts.filter((p) => p.status === "done").length;

  // ---------- 渲染 ----------

  return (
    <div style={{ maxWidth: 800, margin: "0 auto" }}>
      <Card title="文档上传">
        {/* ---- 阶段指示器 ---- */}
        <Steps
          current={
            stage === "idle" || stage === "initializing"
              ? 0
              : stage === "uploading" || stage === "completing"
                ? 1
                : 2
          }
          status={
            stage === "error" ? "error" : stage === "done" ? "finish" : "process"
          }
          style={{ marginBottom: 32 }}
          items={[
            { title: "初始化会话", icon: stage === "initializing" ? <LoadingOutlined /> : undefined },
            { title: "上传分片", icon: stage === "uploading" ? <LoadingOutlined /> : undefined },
            { title: "完成上传", icon: stage === "completing" ? <LoadingOutlined /> : undefined },
          ]}
        />

        {/* ---- 错误提示 ---- */}
        {errorMessage && (
          <Alert
            type="error"
            message="上传出错"
            description={errorMessage}
            showIcon
            closable
            style={{ marginBottom: 16 }}
            onClose={() => setErrorMessage("")}
          />
        )}

        {/* ---- 阶段一：表单 ---- */}
        {(stage === "idle" || stage === "initializing") && (
          <Form
            form={form}
            layout="vertical"
            initialValues={{
              contentType: "application/pdf",
            }}
          >
            <Form.Item label="租户 ID" name="tenantId" rules={[{ required: true, message: "请输入租户 ID" }]}>
              <Input placeholder="例如: tenant-a" />
            </Form.Item>

            <Form.Item label="知识库 ID" name="kbId" rules={[{ required: true, message: "请输入知识库 ID" }]}>
              <Input placeholder="例如: kb-policy" />
            </Form.Item>

            <Form.Item label="选择文件" required>
              <Space direction="vertical" style={{ width: "100%" }}>
                <input
                  type="file"
                  onChange={(e) => {
                    const file = e.target.files?.[0];
                    if (file) handleFileSelect(file);
                  }}
                  style={{ display: "block" }}
                />
                {selectedFile && (
                  <Tag icon={<FileOutlined />} color="blue">
                    {selectedFile.name}（{(selectedFile.size / 1024 / 1024).toFixed(2)} MB）
                  </Tag>
                )}
              </Space>
            </Form.Item>

            <Form.Item label="文件名" name="fileName" rules={[{ required: true, message: "请输入文件名" }]}>
              <Input placeholder="上传后存储的文件名" />
            </Form.Item>

            <Form.Item label="内容类型" name="contentType" rules={[{ required: true }]}>
              <Select options={CONTENT_TYPE_OPTIONS} />
            </Form.Item>

            <Form.Item label="文件大小（字节）" name="fileSize" rules={[{ required: true, message: "请选择文件" }]}>
              <InputNumber style={{ width: "100%" }} disabled placeholder="选择文件后自动填入" />
            </Form.Item>

            <Form.Item label="分片大小（字节）" name="requestedPartSize" help="留空使用默认值 5MB">
              <InputNumber style={{ width: "100%" }} min={1} placeholder="默认 5242880（5MB）" />
            </Form.Item>

            <Button
              type="primary"
              icon={<CloudUploadOutlined />}
              loading={stage === "initializing"}
              onClick={handleInit}
              disabled={!selectedFile}
              block
              size="large"
            >
              初始化上传
            </Button>
          </Form>
        )}

        {/* ---- 阶段二：分片进度 ---- */}
        {stage === "uploading" && (
          <div>
            <Descriptions bordered size="small" column={2} style={{ marginBottom: 16 }}>
              <Descriptions.Item label="会话 ID">{sessionInfo?.uploadSessionId}</Descriptions.Item>
              <Descriptions.Item label="分片大小">
                {sessionInfo ? `${(sessionInfo.partSize / 1024).toFixed(0)} KB` : "-"}
              </Descriptions.Item>
              <Descriptions.Item label="总分片数">{sessionInfo?.partCount}</Descriptions.Item>
              <Descriptions.Item label="进度">{doneCount} / {parts.length}</Descriptions.Item>
            </Descriptions>

            <Steps
              direction="vertical"
              size="small"
              style={{ marginBottom: 16 }}
              items={parts.map((p) => {
                let icon: React.ReactNode = undefined;
                let status: "wait" | "process" | "finish" | "error" = "wait";
                let description = "";
                let title = `分片 ${p.partNumber}`;

                if (p.status === "uploading") {
                  icon = <LoadingOutlined />;
                }
                if (p.status === "done") {
                  status = "finish";
                  icon = <CheckCircleOutlined style={{ color: "#52c41a" }} />;
                }
                if (p.status === "error") {
                  status = "error";
                  icon = <CloseCircleOutlined style={{ color: "#ff4d4f" }} />;
                  description = p.errorMessage ?? "上传失败";
                  title += "（失败）";
                }

                return {
                  title,
                  description: p.status === "error" ? (
                    <Space>
                      <span style={{ color: "#ff4d4f" }}>{description}</span>
                      <Button size="small" type="link" onClick={() => retryPart(p.partNumber)}>
                        重试
                      </Button>
                    </Space>
                  ) : undefined,
                  status,
                  icon,
                };
              })}
            />

            <Space>
              {allPartsDone && (
                <Button type="primary" onClick={handleComplete}>
                  完成上传
                </Button>
              )}
              <Button danger onClick={handleReset}>
                取消 / 重置
              </Button>
            </Space>
          </div>
        )}

        {/* ---- 阶段三：完成 ---- */}
        {(stage === "done" || stage === "completing") && result && (
          <Result
            status="success"
            title="文档上传完成"
            subTitle={`文档已进入解析和索引队列，可通过 documentId 或 indexTaskId 追踪进度。`}
            extra={
              <>
                <Descriptions bordered column={1} style={{ marginBottom: 16, textAlign: "left" }}>
                  <Descriptions.Item label="会话 ID">{result.uploadSessionId}</Descriptions.Item>
                  <Descriptions.Item label="文档 ID">
                    <Tag color="blue">{result.documentId}</Tag>
                  </Descriptions.Item>
                  <Descriptions.Item label="索引任务 ID">
                    <Tag color="green">{result.indexTaskId}</Tag>
                  </Descriptions.Item>
                  <Descriptions.Item label="存储路径">{result.finalObjectKey}</Descriptions.Item>
                </Descriptions>
                <Button icon={<ReloadOutlined />} onClick={handleReset}>
                  上传新文档
                </Button>
              </>
            }
          />
        )}

        {/* ---- 仅错误态（init 失败）无结果的复位 ---- */}
        {stage === "error" && !sessionInfo && (
          <Result
            status="error"
            title="上传失败"
            subTitle={errorMessage}
            extra={
              <Button icon={<ReloadOutlined />} onClick={handleReset}>
                重新开始
              </Button>
            }
          />
        )}
      </Card>
    </div>
  );
}
