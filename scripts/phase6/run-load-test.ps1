$ErrorActionPreference = "Stop"

# 运行 Phase 6 压测入口，默认读取统一问答接口并输出压测汇总结果。
mvn spring-boot:run `
  -Dspring-boot.run.profiles=local `
  -Dspring-boot.run.arguments="--rag.eval.enabled=false --rag.load-test.enabled=true"
