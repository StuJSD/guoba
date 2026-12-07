| 项目 | 内容 |
| :--- | :--- |
| 文档编号 | 04-05-24 |
| 文档类型 | 技术选型与 ADR 决策记录（章节） |
| 负责角色 | 架构师 |
| 版本 | v1.5 |
| 日期 | 2026-12-05 |
| 状态 | 草稿 |

> 所属文档：04-技术选型与ADR决策记录；章节序号：5.24（第 5 节 · ADR-0024）

### ADR-0024 k3s 下镜像、Secrets 与回滚链路（L0）

**状态 / 日期**：已评审（总裁 D-05）；**部署触发机制已按 2026-12-06 总裁二次裁决调整为目标服务器本地编译后自动部署，Argo CD 拉取式 GitOps 仅备选** / 2026-12-05。**层级 / 阶段**：L0 / M0.5。

**背景与约束**：章程 7.4 的 SHA tag、Secrets 不入仓、保护分支原则继续有效；**现行口径（2026-12-06 总裁二次裁决）**：代码托管 GitHub 单一 monorepo（CNB/Gitee 未采纳），目标服务器视为云端编译环境——k3s-server-1（192.168.1.61）拉 GitHub 源码 → JDK 25 + Maven 编译 → kaniko 打镜像 → 推内网轻量 Docker Registry 2（`192.168.1.61:30500`，NodePort，数据挂 2T 盘 `/mnt/guoba-data/registry`）→ k3s 拉内网镜像起 Pod；GitHub Actions 退为备份/按需触发（`workflow_dispatch`），`ghcr.io` 仅作备份链路。历史口径「CI 用 Actions、镜像用 `ghcr.io`，因公网 Runner 无法连入内网而采用 Argo CD 拉取式 GitOps」**已被取代**，现 Argo CD 仅作备选方案。本 ADR **取代 ADR-0006 中纯 Compose 部署描述**。

| 维度 | 调研结论 |
| :--- | :--- |
| 优势 | 镜像不可变（commit SHA tag）让部署、审计与回滚指向同一提交；k3s 用 containerd 拉取，`imagePullSecrets` 引用 secret 名即可；平台 Secrets → K8s Secret 保持"仓库零明文"；回滚重新 apply 上一成功 SHA 与冒烟脚本一致，易自动化。 |
| 竞品 | ① 目标服务器本地编译后自动部署（现行主线）：无需公网入站，源码、编译、镜像与 k3s 同在内网，链路最短；代价是占用目标机 CPU/内存并依赖 2T 盘挂载；② Argo CD 拉取式 GitOps（**备选方案，非现行主线**）：无需公网入站，凭据只读可轮换；代价是集群内多跑 Argo CD（运维估算约 1.5GB 内存，已计入 `26` §2.2 资源账）并需维护 GitOps 清单更新提交（`14` §4.2）；③ CI 推送式：沿用 Actions 语义但需打通 VPN/公网入站端口 + 防火墙 + TLS，云端持写权限凭据，攻击面与安全评审成本显著上升（`14` §4.3）；④ Helm + 值文件：更强参数化，但学习成本更高；⑤ 直接 `docker compose` 到目标机：与 k3s 基线冲突，仅本地/回退。 |
| 是否开源 | GitHub Actions 为商业 SaaS；内网轻量 Docker Registry 2、kaniko 为开源组件；Kubernetes Secret、ServiceAccount、containerd 为开源（Apache-2.0 等，具体许可证未逐一核实）；**Argo CD 为 Apache-2.0（仅备选方案）**。 |
| 是否继续维护 | GitHub Actions 正常运营（额度以官网实时为准，已退为备份/按需触发）；内网 Registry 2 为本项目自建自维护；k3s 维护状态见 ADR-0021；Argo CD 与只读 Git 凭据方案仅作备选，不再是现行触发；现行"目标服务器本地编译 → 推内网 Registry → k3s 拉镜像起 Pod"链路仍须 V-14 验证。 |
| 社区资源 | GitHub Docs / Actions Marketplace / Docker Registry 2 与 kaniko 文档；k8s 官方 Secret/imagePullSecrets 与 rollout 文档；Argo CD 官方文档与中文 GitOps 实践资料（仅备选参考）；内网 Registry 2 拉取场景资料较少。 |

| 候选 | 优势 | 劣势 | 结论 |
| :--- | :--- | :--- | :--- |
| 目标服务器本地编译 + 内网 Registry 2 + SHA tag + `imagePullSecrets` + K8s Secret + 回滚演练 | 链路可追溯、内网拉取快、密钥不入库、回滚可执行 | 内网 Registry 2 连通性与目标机编译资源占用待验证 | **采用（2026-12-06 总裁二次裁决，本 ADR 固定语义）** |
| Argo CD 拉取式 GitOps | 无需入站、声明式同步、凭据只读可轮换 | 集群内多跑 Argo CD、需 GitOps 清单提交 | **备选方案，非现行主线（原联合结论已被 2026-12-06 裁决取代）** |
| CI 推送式 `kubectl apply` | 备份/按需触发语义与现有 Actions 一致 | 需 VPN/入站通道与安全评审，云端持写凭据 | 备选，仅在现行服务器本地链路与 Argo CD 备选均不可用或网络策略变化时启用，启用前须安全评审 |
| Helm 值文件 | 参数化强 | 学习成本高 | 否 |

**结论**：镜像统一为 **`192.168.1.61:30500/<owner>/<service>:sha-<短SHA>`**（内网轻量 Docker Registry 2，NodePort，数据挂 2T 盘 `/mnt/guoba-data/registry`），禁止 `latest` 作为部署 tag；镜像由 k3s-server-1（192.168.1.61）拉 GitHub 源码 → JDK 25 + Maven 编译 → kaniko 打镜像后推送，k3s 节点用 containerd 经 **`imagePullSecrets`** 拉取内网镜像，清单只引用 secret 名；运行期 DB 口令、Redis 密码、Nacos Token 等由目标服务器从平台 Secrets 生成/更新 **K8s Secret**（禁止写进 ConfigMap、镜像 `ENV` 或仓库）；部署清单集中在 `deploy/k3s/`，`IMAGE_TAG` 由短 SHA 注入；Deployment 配 readiness/liveness 指向 `/actuator/health`，部署后自动冒烟。**回滚 = 取上一成功 SHA 重新 apply 清单 + 跑同一套冒烟**（或 `kubectl rollout undo`；若启用 Argo CD 备选，则回写上一成功 SHA 至 `deploy/k3s/` 清单由 Argo CD 同步），记录 SHA / 时间 / 执行人。**现行部署触发为目标服务器本地编译后自动部署**：拉 GitHub 源码 → 编译 → kaniko 打镜像 → 推内网 Registry → k3s 拉内网镜像起 Pod；GitHub Actions 退为备份/按需触发（`workflow_dispatch`），原 push main 自动部署链路作废。**Argo CD 拉取式 GitOps 保留为备选方案，不再是现行触发机制**（原"运维 + 架构联合定稿采用 Argo CD"已被 2026-12-06 总裁二次裁决取代）。**CI 推送式亦仅作备选**，启用前须补 VPN/入站通道安全评审（详见 `14` §4）。本 ADR 取代 ADR-0006 中"纯 Compose 部署"的描述；Compose 仅保留本地开发/回退。

**代价**：内网 Registry 2（`192.168.1.61:30500`）连通性、2T 盘挂载与容量（V-13）尚未验证；目标服务器本地编译占用 CPU/内存，需按统一配额复核；Secret 与 `imagePullSecrets` 更新需脚本化；若启用 Argo CD 备选，其只读 Git 凭据轮换与约 1.5GB 内存占用需另计；备选 CI 推送路径的安全评审尚未开展，不应视为可用；回滚依赖"上一成功 SHA"记录可信。

**回退方案**：若内网 Registry 2 拉取失败，先排查 `192.168.1.61:30500` NodePort 与 `/mnt/guoba-data/registry` 挂载，再由运维评估修复/重建方式并新增 ADR；`ghcr.io` 仅可作为备份链路评估，**不得改回已弃用的旧托管口径或恢复为部署主线**；若 Secret 注入异常，立即停止部署并保留上一成功 SHA 的清单与 Secret 版本；回滚失败时用上一成功 SHA 重建 Deployment/ Secret 并重跑冒烟，仍失败则回退本地 Compose 仅作功能验证（不算 M0.5 通过）；若启用 Argo CD 备选且其自身不可用，按 `14` §4 备选路径评估，启用 CI 推送前必须完成 VPN/入站安全评审并新增 ADR。

**验证方式**：M0.5 目标服务器拉 GitHub 源码 → JDK 25 + Maven 编译 → kaniko 打镜像 → 推内网 Registry 2（`192.168.1.61:30500`）→ 3 节点 k3s 拉取内网 SHA 镜像起 Pod 成功 → 冒烟通过；GitHub Actions 按需触发仅作备份链路验证；`kubectl get secret` 只显示引用名、日志与仓库 gitleaks 扫描零明文；完成一次"上一成功 SHA 重新 apply + 冒烟"回滚演练；原 Argo CD 主线同步与回滚验证项（V-14）已改为备选方案验证，`14` §4 已按 2026-12-06 裁决落笔。

**关联文档**：`08`、`14`、`20`、`26`、`27`、`28`；ADR-0006、ADR-0021、V-13、V-14。

---

