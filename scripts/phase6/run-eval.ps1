$ErrorActionPreference = "Stop"

# 运行 Phase 6 离线评测入口，并将评测产物写入 outputs/eval 目录。
mvn spring-boot:run `
  -Dspring-boot.run.profiles=local `
  -Dspring-boot.run.arguments="--rag.eval.enabled=true --rag.load-test.enabled=false"
