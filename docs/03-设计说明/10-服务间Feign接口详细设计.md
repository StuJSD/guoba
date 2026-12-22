# guoba（锅巴）服务间 Feign 接口详细设计

| 文档类型 | 服务间 Feign 接口详细设计 |
| 负责角色 | 后端工程师 |

> 本章导读
>
> 服务拆开之后，彼此怎么调用也要写成契约。本文定义服务间同步调用的内部 Feign 契约，是 [系统架构设计](00-系统架构设计.md) §6.2 调用方向清单与 [系统架构设计](00-系统架构设计.md) §7.2 契约规范的落地清单。本文只固化契约形态、资源路径、DTO 与错误映射；价格计算、状态机、库存与券规则仍以领域规则为准。
>
> 前台 HTTP 接口以 [接口规范文档](03-接口规范与接口文档.md) 为唯一真相源，后台管理接口见 [后台管理接口详细设计](09-后台管理接口详细设计.md)，支付/退款回调见 [支付与退款回调接口详细设计](11-支付与退款回调接口详细设计.md)；本文仅定义服务内部 `/internal/**` 同步契约，不重复立标。
>
> 引用依据：[系统架构设计](00-系统架构设计.md) §6.1/§6.2/§7.2/§8.2/§8.5/§8.6；[接口规范文档](03-接口规范与接口文档.md) §2.1/§2.2/§2.5/§2.6/§3.1/§3.2/§5；[技术选型与ADR决策记录](01-技术选型与ADR决策记录.md) ADR-0008/ADR-0031/ADR-0032；[安全与权限设计](06-安全与权限设计.md) §4.3；[测试计划与测试报告](../05-质量记录/01-测试计划与测试报告.md) §6.3.2 TQ-M2-03；[接口自动化测试说明](../05-质量记录/02-接口自动化测试说明.md) §2～§4；[电商领域规则](../02-需求领域/02-电商领域规则.md) §2.2。

---

## 1. 定位与范围

内部 Feign 契约只定义服务间同步调用形态，不替代前台、后台与回调接口文档。

### 1.1 三类接口边界

| 类别 | 承载文档 | 暴露面 | 消费者 | 契约归属 |
| :--- | :--- | :--- | :--- | :--- |
| 前台 BFF 接口 | [`03-03`](03-接口规范与接口文档.md) | `/bff/v1/**`，经 Gateway → BFF 对外暴露 | 一期 Web H5 | BFF 页面 DTO 聚合裁剪 |
| 后台管理接口 | [`03-09`](09-后台管理接口详细设计.md) | `/api/admin/**`，Gateway 直连领域服务 | 后台运营 / 仓管 | 各领域模块详细设计 |
| 服务间 Feign 内部接口 | 本文（`03-10`） | `/internal/**`，仅服务内部调用，不经 Gateway 对外暴露 | BFF 与领域服务、领域服务之间 | 调用方 `client` 包声明契约，实现与 DTO 归被调方 |

三者共用 [`03-03` §2](03-接口规范与接口文档.md) 的统一返回、错误码、幂等键与 Header 约定；差异只在暴露面与 DTO 归属。

### 1.2 范围与分期

- 覆盖：一期 Web 链路所需的 BFF → product / search / cart / member / coupon / order / pay 与 order → product / member / coupon / ware / pay、pay → order / ware 的同步 Feign 调用，逐条见第 3 章。
- 登记但不纳入 Feign：search → product 的商品索引同步走 MQ 领域事件（[`03-00` §6.2](00-系统架构设计.md)），写入由 product 承担，本文仅在方向清单登记，不定义 Feign 契约。
- 不覆盖：`03-03` 前台路径与字段、`03-09` 后台路径、[`03-11`](11-支付与退款回调接口详细设计.md) 回调触发端点与测试签名密钥注入。
- 分期：一期仅 `seller_id=1`（`SELLER_SELF`），聚合可售库存由库存归属服务提供；平台管理员全量视图专用通道（`PlatformQueryService`）、第二店业务夹具、跨商户专用通道为二期（C2C）启用项，不进入本期契约（[`03-03` §3.3](03-接口规范与接口文档.md)）。支付为一期本地模拟，服务粒度以 L2 ADR 结论为准。

---

## 2. 通用约定

内部调用共用一套约定：路径前缀、Header 透传、错误映射与超时重试。

> 本章复述 [`03-00` §7.2](00-系统架构设计.md) 与 [`03-03` §2.6](03-接口规范与接口文档.md) 已立之标，用于本文契约落地，不新增标准。

| 项 | 约定 | 依据 |
| :--- | :--- | :--- |
| `client` 包归属 | Feign 接口与 fallback 放调用方服务的 `client` 包，只声明契约；实现与 DTO 归被调方。调用方 Maven 依赖被调方 `*-api` artifact（只含 DTO / 枚举 / 校验分组，不含实现）；被调方 `*-service` 实现同一路径的 Controller 与领域逻辑。依赖方向单向：调用方 → 被调方，被调方不得反向依赖调用方 | [`03-00` §7.2](00-系统架构设计.md)、[`03-01` ADR-0008](01-技术选型与ADR决策记录.md) |
| 命名与前缀 | `@FeignClient(name = "guoba-<service>", path = "/internal", fallback = <Service>ClientFallback.class)`；接口命名 `<Service>Client`，fallback 命名 `<Service>ClientFallback`，均归调用方 `client` 包。内部资源路径统一 `/internal/**`，逐条见第 4 章 | [`03-00` §7.2](00-系统架构设计.md) |
| 请求 / 响应 DTO | DTO 类定义在被调方 `*-api`，调用方引用而不复制；响应统一使用 [`03-03` §2.1](03-接口规范与接口文档.md) 五字段结构，Feign 解码后只向调用方暴露 `data`，空 `data` 以 `{}` 处理。金额一律 DECIMAL 字符串、时间 `yyyy/MM/dd HH:mm:ss`（北京时间，UTC+8） | [`03-00` §7.2](00-系统架构设计.md)、[`03-03` §2.7](03-接口规范与接口文档.md) |
| Header 透传 | `RequestInterceptor` 显式注入五项：`X-Trace-Id`、`Authorization`、`X-Client-Type`、`X-Idempotency-Key`、`X-Seller-Id`。[`03-01` ADR-0008](01-技术选型与ADR决策记录.md) 已记录「默认仅透传部分请求头」的代价，禁止依赖 Feign 默认行为；被调方过滤器写入上下文，`X-Seller-Id` 为空即 fail-fast | [`03-00` §7.2](00-系统架构设计.md)、[`03-03` §2.6/§3.1](03-接口规范与接口文档.md) |
| 错误映射 | 解码器把下游 `{code,message,data,traceId,timestamp}` 映射为统一业务异常；`40301` 原样透传（不改写为 `40101` / `40401`）；`50001` 保留下游 `traceId` 向上透传。业务异常（`code != 0`）不走 fallback | [`03-00` §7.2](00-系统架构设计.md)、[`03-03` §2.2](03-接口规范与接口文档.md) |
| 超时 / 重试 | 连接与读取超时在根配置统一声明；仅对只读 GET 允许有限重试；写操作重试必须复用同一 `X-Idempotency-Key`，并由被调方按领域幂等键去重。fallback 仅用于连接失败 / 超时 / 熔断降级，不吞掉业务异常 | [`03-00` §7.2](00-系统架构设计.md)、[`03-00` §8.5](00-系统架构设计.md) |
| 契约测试 | 与 [`03-03` §5](03-接口规范与接口文档.md) 共用 Header / 错误码断言；client 接口与 DTO 同 PR 修改，契约变更纳入 PR 逐行 review；测试侧可按 client bean 注入 mock（第 6 章） | [`03-00` §7.2](00-系统架构设计.md)、[`05-01` TQ-M2-03](../05-质量记录/01-测试计划与测试报告.md) |

---

## 3. 调用方向清单

谁调谁、传递什么契约意图，按调用方到被调方逐条列出，方向保持单向。

> 依据 [`03-00` §6.2](00-系统架构设计.md)，逐条标明是否一期；内部资源路径与 DTO 由第 4 章补齐。

| # | 调用方 → 被调方 | 业务用途 | 是否一期 | 备注 |
| :--- | :--- | :--- | :---: | :--- |
| 1 | BFF → product | SPU 详情、SKU 价格 / 上架态 | 是 | 请求只含商品标识，价格由 product 决定 |
| 2 | BFF → product | 批量 SKU 快照（购物车 / 确认页聚合用） | 是 | 含标题、规格、价格、上架态 |
| 3 | BFF → search | 关键词 / 分类检索分页 | 是 | ES `seller_id` 过滤由 search 内部保证 |
| 4 | BFF → cart | 列表、加购、改量、勾选、删除 | 是 | — |
| 5 | BFF → member | 凭证校验、注册、会员信息、地址列表 | 是 | 端差异只在 BFF 转换 |
| 6 | BFF → coupon | 可用券列表 | 是 | 一期仅平台券 |
| 7 | BFF → order | 订单确认、提交、列表、详情、取消 | 是 | 提交必须带幂等键 |
| 8 | BFF → ware | 可售库存批量查询（购物车聚合用） | 是 | 库访问由归属服务承担，available 由 ware 计算 |
| 9 | BFF → pay | 模拟支付 / 退款发起 | 是 | 一期本地模拟回调归一后投递见 03-11 |
| 10 | order → product | SKU 快照 / 上架态 | 是 | 下单重取价格，不采信前端传价 |
| 11 | order → member | 地址详情 / 会员等级 | 是 | 地址归属与等级由 member 校验 |
| 12 | order → coupon | 券校验 / 占用 / 返还 | 是 | 券规则由 coupon 承载 |
| 13 | order → ware | 锁库 / 解锁 / 扣减 / 回补 | 是 | 全部写操作带领域幂等键与商户上下文 |
| 14 | order → pay | 支付单状态同步 | 是 | 状态机由 order 管理 |
| 15 | pay → order | 支付 / 退款回调归一后状态推进 | 是 | 以支付 / 退款流水号领域幂等 |
| 16 | pay → ware | 支付真实扣减 / 退款回补 | 是 | 由 pay 在回调归一后发起 |
| 17 | order → cart | 提交时读取 / 清理勾选行 | 是 | 以 `orderSn` 为领域幂等键 |
| 18 | search → product | 商品索引同步 | 是（登记项） | 走 MQ 领域事件，非 Feign，不纳入本文契约 |
| — | 平台管理员全量视图 | `PlatformQueryService` 独立只读通道 | 否（二期 C2C） | 独立接口 / 授权 / 限量 / 审计，不走本文 Feign 链 |

纪律：依赖方向单向，服务只写自己归属的表，跨服务读一律走 Feign / MQ；`seller_id` 由框架插件注入，一期只验收框架层自动过滤（[`03-00` §6.2](00-系统架构设计.md)、[`03-06` §4.3](06-安全与权限设计.md)）。

---

## 4. 契约明细（按被调服务分组）

按被调服务分组展开每个 Feign 接口的路径、入参与返回，契约只声明、实现归被调方。

> 表中 `FeignClient` 名为调用方 `client` 包内的接口名，注解取 `name = "guoba-<service>"`、`path = "/internal"`、`fallback = <Service>ClientFallback.class`；请求 / 响应 DTO 均归被调方 `*-api`。分期未标注者均为一期。

### 4.1 guoba-product（商品）

| FeignClient | 路径 | 方法 | 请求 DTO | 响应 DTO | 用途 | 调用方 | 幂等 / 重试要求 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ProductClient` | `/internal/product/spus/{spuId}` | GET | `SpuDetailQueryDTO` | `SpuDetailDTO` | 商品详情聚合（INF-06） | BFF | 只读.GET，允许有限重试 |
| `ProductClient` | `/internal/product/skus/{skuId}/price` | GET | `SkuPriceQueryDTO` | `SkuPriceDTO` | SKU 价格 / 上架态，购物车与确认页定价 | BFF、order | 只读 GET，有限重试；价格仅采信响应值 |
| `ProductClient` | `/internal/product/skus/snapshot-batch` | POST | `SkuSnapshotBatchDTO` | `List<SkuSnapshotDTO>` | 批量 SKU 标题 / 规格 / 价格 / 上架快照 | BFF、order | 只读语义 POST，可按 `skuIds` 幂等重试 |
| `ProductClient` | `/internal/product/categories` | GET | 无 | `List<CategoryDTO>` | 首页一级 / 二级分类树（INF-04） | BFF | 只读 GET，有限重试 |

### 4.2 guoba-search（搜索）

| FeignClient | 路径 | 方法 | 请求 DTO | 响应 DTO | 用途 | 调用方 | 幂等 / 重试要求 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `SearchClient` | `/internal/search/products` | GET | `ProductSearchQueryDTO` | `ProductSearchPageDTO` | 关键词 / 分类检索分页（INF-05） | BFF | 只读 GET，有限重试；`seller_id` term 过滤由 search 内部保证 |

### 4.3 guoba-cart（购物车）

| FeignClient | 路径 | 方法 | 请求 DTO | 响应 DTO | 用途 | 调用方 | 幂等 / 重试要求 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `CartClient` | `/internal/cart/items` | GET | `CartListQueryDTO` | `CartItemsDTO` | 购物车列表聚合（INF-07） | BFF | 只读 GET，有限重试 |
| `CartClient` | `/internal/cart/items` | POST | `CartItemAddDTO` | `CartItemDTO` | 加购（INF-08） | BFF | 写，`X-Idempotency-Key` 必带；禁止无键重试，重复由唯一约束兜底 |
| `CartClient` | `/internal/cart/items/{skuId}` | PATCH | `CartItemUpdateDTO` | `CartItemDTO` | 改量 / 勾选（INF-09） | BFF | 写，幂等键必带；同键同参返回原结果 |
| `CartClient` | `/internal/cart/items/{skuId}` | DELETE | `CartItemDeleteDTO` | `EmptyDTO` | 删除（INF-10） | BFF | 写，幂等键必带；重复删除按成功处理 |
| `CartClient` | `/internal/cart/items/checked` | GET | `CartCheckedQueryDTO` | `CheckedCartItemsDTO` | 提交订单读取勾选行 | order | 只读 GET，有限重试 |
| `CartClient` | `/internal/cart/items/consume` | POST | `CartConsumeDTO` | `CartConsumeResultDTO` | 提交成功后清理已消费勾选行 | order | 写，以 `orderSn` 为领域幂等键；同键重试不重复清理 |

### 4.4 guoba-member（会员）

| FeignClient | 路径 | 方法 | 请求 DTO | 响应 DTO | 用途 | 调用方 | 幂等 / 重试要求 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `MemberClient` | `/internal/member/credentials/verify` | POST | `MemberCredentialVerifyDTO` | `MemberCredentialDTO` | 端凭证校验（INF-02） | BFF | 只读语义，幂等键必带（仅记录）；结果保持不缓存 |
| `MemberClient` | `/internal/member/register` | POST | `MemberRegisterDTO` | `MemberRegisterResultDTO` | 注册（INF-01） | BFF | 写，幂等键必带；手机号唯一约束重复返回 `40903` |
| `MemberClient` | `/internal/member/info` | GET | `MemberInfoQueryDTO` | `MemberInfoDTO` | 会员信息（INF-15）、订单等级取用 | BFF、order | 只读 GET，有限重试 |
| `MemberClient` | `/internal/member/addresses` | GET | `AddressListQueryDTO` | `List<MemberAddressDTO>` | 地址列表（订单确认） | BFF、order | 只读 GET，有限重试 |
| `MemberClient` | `/internal/member/addresses/{addressId}` | GET | `AddressQueryDTO` | `MemberAddressDTO` | 地址详情与归属校验 | order | 只读 GET，有限重试；非本人 `40301`、缺失 `40401` |

### 4.5 guoba-coupon（优惠券）

| FeignClient | 路径 | 方法 | 请求 DTO | 响应 DTO | 用途 | 调用方 | 幂等 / 重试要求 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `CouponClient` | `/internal/coupon/available` | GET | `CouponAvailableQueryDTO` | `List<CouponAvailableDTO>` | 可用券列表（INF-11） | BFF、order | 只读 GET，有限重试；一期仅平台券 |
| `CouponClient` | `/internal/coupon/validate` | POST | `CouponValidateDTO` | `CouponValidateResultDTO` | 券归属与门槛校验 | order | 只读语义 POST，可按全参数幂等重试 |
| `CouponClient` | `/internal/coupon/occupy` | POST | `CouponOccupyDTO` | `CouponOccupyResultDTO` | 提交订单占用券 | order | 写，以 `orderSn` 为领域幂等键；同键重试返回原占用 |
| `CouponClient` | `/internal/coupon/release` | POST | `CouponReleaseDTO` | `EmptyDTO` | 取消 / 超时返还券 | order | 写，以 `orderSn` 为领域幂等键；重复返还按成功处理 |

### 4.6 guoba-ware（库存）

| FeignClient | 路径 | 方法 | 请求 DTO | 响应 DTO | 用途 | 调用方 | 幂等 / 重试要求 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `WareClient` | `/internal/ware/stocks/lock` | POST | `StockLockDTO` | `StockLockResultDTO` | 提交订单锁库 | order | 写，`X-Idempotency-Key` 必带；领域幂等 `orderSn + skuId + lineNo`；同键同参返原结果，禁止盲目重试 |
| `WareClient` | `/internal/ware/stocks/unlock` | POST | `StockUnlockDTO` | `EmptyDTO` | 取消 / 超时释放锁 | order | 写，领域幂等 `orderSn + skuId + lineNo`；重复解锁按成功处理 |
| `WareClient` | `/internal/ware/stocks/deduct` | POST | `StockDeductDTO` | `StockDeductResultDTO` | 支付成功真实扣减 | pay | 写，领域幂等 `支付流水号`；同流水重放只扣减一次 |
| `WareClient` | `/internal/ware/stocks/refund` | POST | `StockRefundDTO` | `StockRefundResultDTO` | 退款回补库存 | pay | 写，领域幂等 `退款单号`；同单重放只回补一次 |
| `WareClient` | `/internal/ware/stocks/available-batch` | GET | `SkuAvailableQueryDTO` | `List<SkuAvailableDTO>` | 可售库存批量查询（购物车聚合 / 商品详情） | BFF、order | 只读 GET，有限重试；`available = total − locked` 由 ware 计算 |

### 4.7 guoba-order（订单）

| FeignClient | 路径 | 方法 | 请求 DTO | 响应 DTO | 用途 | 调用方 | 幂等 / 重试要求 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `OrderClient` | `/internal/order/confirm` | GET | `OrderConfirmQueryDTO` | `OrderConfirmResultDTO` | 订单确认重算，只重算不落库（INF-11） | BFF | 只读 GET，有限重试；价格由 order 重算 |
| `OrderClient` | `/internal/order/submit` | POST | `OrderSubmitDTO` | `OrderSubmitResultDTO` | 提交订单（INF-12） | BFF | 写，`X-Idempotency-Key` 业务去重必带；同键同参返原单、同键异参 `40902`；唯一键 `uk_seller_request_id` 兜底 |
| `OrderClient` | `/internal/orders` | GET | `OrderListQueryDTO` | `OrderListPageDTO` | 订单列表（INF-13） | BFF | 只读 GET，有限重试；只返回本人数据 |
| `OrderClient` | `/internal/orders/{orderSn}` | GET | `OrderDetailQueryDTO` | `OrderDetailDTO` | 订单详情（INF-14） | BFF | 只读 GET，有限重试；他人订单 `40301`、缺失 `40401` |
| `OrderClient` | `/internal/orders/status/advance` | POST | `OrderStatusAdvanceDTO` | `OrderStatusAdvanceResultDTO` | 支付 / 退款回调归一后状态推进 | pay | 写，以支付 / 退款流水号领域幂等；非法流转 `40901` |
| `OrderClient` | `/internal/orders/cancel` | POST | `OrderCancelDTO` | `OrderCancelResultDTO` | 订单取消（US-10） | BFF | 写，领域幂等 `orderSn`；非法状态流转 `40901` |

### 4.8 guoba-pay（支付模拟）

| FeignClient | 路径 | 方法 | 请求 DTO | 响应 DTO | 用途 | 调用方 | 幂等 / 重试要求 |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `PayClient` | `/internal/pay/payments` | POST | `PayCreateDTO` | `PayCreateResultDTO` | 模拟支付发起 | BFF | 写，以 `orderSn` 领域幂等；重复发起返回原支付流水 |
| `PayClient` | `/internal/pay/refunds` | POST | `RefundCreateDTO` | `RefundCreateResultDTO` | 模拟退款发起 | BFF | 写，以 `refundSn` 领域幂等；重复发起返回原退款流水 |

> 支付 / 退款回调入口、测试触发端点与签名密钥注入不在此表，归 [`03-11`](11-支付与退款回调接口详细设计.md)；回调归一后 pay → order / ware 的推进见 4.6、4.7。

### 4.9 分期边界

| 能力 | 分期 | 说明 |
| :--- | :--- | :--- |
| 平台管理员全量视图 `PlatformQueryService` | 二期（C2C） | 独立接口 / 独立授权 / 只读优先 / 结果限量 / 写审计日志，不走本文 Feign 链 |
| 第二店 `seller_id=2` 业务夹具、跨商户专用通道 | 二期（C2C） | 一期仅框架层按 `seller_id` 自动过滤，不构造第二店业务数据 |
| 券明细独立查询、支付 / 退款回调端点 | P1/ 随派单 | 一期复用确认 / 提交接口的 `couponId` 字段；回调见 `03-11` |

---

## 5. DTO 与错误映射

DTO 归属与下游错误码到本服务异常的映射在此统一，保持跨服务语义一致。

### 5.1 关键 DTO 字段

| DTO | 关键字段 | 类型 / 约束 |
| :--- | :--- | :--- |
| `StockLockDTO` | `orderSn`、`items[{skuId, lineNo, qty}]` | `qty ≥ 1`；`lineNo` 取购物车行号，与订单行一一对应 |
| `StockLockResultDTO` | `orderSn`、`lockedItems[{skuId, lineNo, lockedQty}]`、`lockStatus` | 锁定时间由 ware 服务端给出，`yyyy/MM/dd HH:mm:ss`（北京时间，UTC+8） |
| `StockUnlockDTO` | `orderSn`、`items[{skuId, lineNo}]` | `items` 为空表示整单解锁 |
| `StockDeductDTO` / `StockRefundDTO` | `paySn` / `refundSn`、`orderSn`、`items[{skuId, qty}]` | 流水号必带，为扣减 / 回补的领域幂等键 |
| `SkuAvailableQueryDTO` / `SkuAvailableDTO` | `skuIds[]` / `{skuId, total, locked, available}` | `available = total − locked`，由 ware 计算，调用方不自行推算 |
| `SkuPriceDTO` | `skuId`、`price`、`onSale`、`status` | `price` 为 DECIMAL 字符串，仅由 product 计算 |
| `OrderConfirmQueryDTO` | `memberId`、`cartItemIds[]`、`addressId?`、`couponId?` | 只重算不落库；`priceSnapshotId` 由响应返回作一次性确认令牌 |
| `OrderSubmitDTO` | `memberId`、`addressId`、`cartItemIds[]`、`couponId?`、`priceSnapshotId?`、`clientType` | `memberId` 必须与 `Authorization` JWT 主体一致，不一致返回 `40301`；前端传价字段一律忽略 |
| `OrderSubmitResultDTO` | `orderSn`、`status`、`payableAmount`、`items[{skuId, qty, lockedQty}]` | `status = PENDING_PAYMENT`；金额 DECIMAL 字符串 |
| `OrderDetailDTO` | `orderSn`、`status`、`statusText`、`amount`、`items[]`、`statusLogs[]` | 状态取 [`03-03` §2.7](03-接口规范与接口文档.md) 的 8 态，文案由状态名映射 |
| `MemberInfoDTO` | `memberId`、`level`、`levelName` | `member_id` 全局唯一、跨店通用，仅作会员标识 |
| `CouponValidateDTO` / `CouponOccupyDTO` | `couponId`、`memberId`、`goodsAmount`、`orderSn` | 归属与门槛校验由 coupon 承担；占用以 `orderSn` 幂等 |
| `EmptyDTO` | 无业务字段 | 空响应统一 `{}`，不返回 `null` |

> 全量字段与分组校验按 [`03-03` §2.4](03-接口规范与接口文档.md) 执行：分组标记接口在 `guoba-common`，业务注解随 DTO 留被调方；JSR303 只校验格式与必填，业务校验由被调方 Service 承担。

### 5.2 内部错误码映射规则

| 下游 `code` | 语义 | Feign 侧处理 | 依据 |
| :--- | :--- | :--- | :--- |
| `0` | 成功 | 取 `data`；`data` 为空按 `{}` 处理 | [`03-03` §2.1](03-接口规范与接口文档.md) |
| `40001` / `40002` | 参数 / 格式校验 | 映射为参数校验异常，保留 `fieldErrors`；不重试 | [`03-03` §2.2](03-接口规范与接口文档.md) |
| `40101` | 认证失效 | 原样透传，不自动重试、不在内部刷新 Token | [`03-03` §2.2](03-接口规范与接口文档.md) |
| `40301` | 越权 / 跨店 | 原样透传，禁止改写为 `40101` / `40401`；记可疑访问日志 | [`03-00` §7.2](00-系统架构设计.md) |
| `40401` | 资源不存在 | 映射为资源缺失异常，空列表不误报 | [`03-03` §2.2](03-接口规范与接口文档.md) |
| `40901` | 库存不足 / 非法状态流转 / 券不可用 | 映射为业务冲突，BFF 不重试；价格漂移提示刷新确认页 | [`03-03` §2.2](03-接口规范与接口文档.md) |
| `40902` | 幂等键重复且参数不一致 | 提交订单专用；同键同参由 order 返回原单，Feign 不改写 | [`03-03` §2.5](03-接口规范与接口文档.md) |
| `40903` | 重复注册 | 原样透传 | [`03-03` §2.2](03-接口规范与接口文档.md) |
| `42901` | 限流 | 不自动重试（避免放大），按 `429` 对外 | [`03-03` §2.2](03-接口规范与接口文档.md) |
| `50001` | 系统错误 | 保留下游 `traceId` 向上透传，记录被调服务名与路径；堆栈隐藏 | [`03-00` §7.2/§8.2](00-系统架构设计.md) |

规则：

1. 解码器统一按五字段结构解析；字段缺失按 `50001` 处理并保留原始报文（脱敏后写日志）。
2. 业务结果只按 `code` 判定，HTTP 状态与业务码分离；transport 层失败（连接失败 / 超时 / 熔断）才触发 fallback。
3. 本文不新增码段，所有内部错误码取用 [`03-03` §2.2](03-接口规范与接口文档.md) 已定义值。

### 5.3 商户上下文强制携带

1. 来源唯一：`X-Seller-Id` 由 Gateway 从 JWT 解析并覆盖客户端同名 Header 注入，BFF 与领域服务只读透传（[`03-03` §3.1](03-接口规范与接口文档.md)）。
2. Feign 传递：`RequestInterceptor` 在每次内部调用注入 `X-Seller-Id`（与其余四项 Header 一同注入）；被调方过滤器写入 `SellerContextHolder`，为空即 fail-fast 拒绝，不返回越权数据（[`03-00` §7.2](00-系统架构设计.md)）。
3. 框架落点：`SellerLineHandler`（示意）从 `SellerContextHolder` 取值，MyBatis-Plus 商户过滤 `InnerInterceptor` 在 `PaginationInnerInterceptor` 之前注册，统一改写 SQL；业务代码不得手写 `seller_id`，DTO 中即便出现 `sellerId` 也不作为授权依据，一律以 `SellerContextHolder` 为准（[`03-01` ADR-0032](01-技术选型与ADR决策记录.md)、[`03-06` §4.3](06-安全与权限设计.md)）。
4. 范围：一期固定 `seller_id=1`，只验收框架层自动过滤；异步 / MQ / 定时任务按 [`03-06` §4.3](06-安全与权限设计.md) 显式快照传递或重置上下文，本文只约束 Feign 同步链路。
5. 越权语义：跨店访问返回 `40301`；平台管理员全量视图为二期独立通道，不走本文接口。

---

## 6. 与测试衔接

内部契约的测试断言与接口自动化用例对应关系在此说明。

> 对应 [`05-01` §6.3.2 TQ-M2-03](../05-质量记录/01-测试计划与测试报告.md)「内部资源路径 / DTO 由详细设计补齐、mock 注入方式」的闭环：第 4 章已补齐 `/internal/**` 路径与 DTO，本章给出注入方式。

### 6.1 mock 注入方式

| 方式 | 做法 | 适用场景 | 依据 |
| :--- | :--- | :--- | :--- |
| client bean 注入 mock（主） | 调用方 Spring Boot 测试中以 `@MockBean ProductClient` / `@MockBean WareClient` 等替换 `client` 包内的 Feign bean，按第 4 章契约返回构造的响应 DTO；对请求参数与幂等键、商户上下文做断言 | BFF 聚合、order 编排的单元与轻集成测试 | [`03-00` §7.2](00-系统架构设计.md)、[`05-01` TQ-M2-03](../05-质量记录/01-测试计划与测试报告.md) |
| test profile + WireMock | `application-test.yml` 关闭真实服务发现、把被调方指向本地 stub；`@ActiveProfiles("test")` 下用 WireMock 按第 4 章路径注册桩，验证 Header 透传、DTO 编解码与错误映射 | 需要真实走 Feign 拦截器 / 解码器链路的集成测试 | [`05-02` §3.3](../05-质量记录/02-接口自动化测试说明.md)、[`05-01` TQ-M2-03](../05-质量记录/01-测试计划与测试报告.md) |
| 契约一致性校验 | client 接口与 DTO 同 PR 修改，逐行核对路径、方法、DTO 字段与错误码断言；与 [`03-03` §5](03-接口规范与接口文档.md) 共用 Header / 错误码断言 | 防止双端契约漂移 | [`03-00` §7.2](00-系统架构设计.md) |

### 6.2 测试要点

1. 每个写接口以同一 `X-Idempotency-Key` / 领域幂等键调用两次，断言锁库、占用、扣减、回补只生效一次（[`02-02` §2.2](../02-需求领域/02-电商领域规则.md)）。
2. `40301` 断言原样透传不被改写；`50001` 断言响应 `traceId` 与请求头一致（[`03-03` §2.6](03-接口规范与接口文档.md)）。
3. `X-Seller-Id` 缺失时断言被调方 fail-fast；一期只断言框架层按 `seller_id=1` 自动过滤，第二店对照夹具为二期（C2C）启用项。
4. 用例编号沿用 [`05-02` §2](../05-质量记录/02-接口自动化测试说明.md) 的 `TC-<模块>-<三位序号>` 规则，内部契约用例归入对应模块编号族；执行顺序仍为编译 → 单测 → 接口冒烟 → 镜像构建，冒烟失败阻断合并。
5. 支付 / 退款模拟回调的可注入触发端点与测试签名密钥来源不属本文，归 [`03-11`](11-支付与退款回调接口详细设计.md) 与 [`05-01` TQ-M2-03](../05-质量记录/01-测试计划与测试报告.md)。

---

## 7. 验收项

逐条勾选验收，覆盖方向、Header 透传、错误映射与测试衔接。

- [ ] 元信息仅 2 项（文档类型 / 负责角色：后端工程师），单文档制，不拆子目录。
- [ ] 与 [`03-03`](03-接口规范与接口文档.md)（`/bff/v1/`）、[`03-09`](09-后台管理接口详细设计.md)（`/api/admin/`）、[`03-11`](11-支付与退款回调接口详细设计.md)（回调）边界清晰；一期 / 二期分期标注齐全。
- [ ] 第 3 章调用方向覆盖 [`03-00` §6.2](00-系统架构设计.md) 全部条目，逐条标明是否一期；search → product 明确标注为 MQ 非 Feign。
- [ ] 通用约定与 [`03-00` §7.2](00-系统架构设计.md)、[`03-03` §2.6](03-接口规范与接口文档.md) 一致：`client` 包声明、DTO 归被调方、`@FeignClient(name=..., path=/internal, fallback=...)`、五项 Header 透传、错误映射、契约测试，未新增标准。
- [ ] 8 组共 33 个内部接口均给出 FeignClient 名、路径、方法、请求 / 响应 DTO、用途、调用方、幂等 / 重试要求。
- [ ] 重点契约齐全：库存锁 / 解锁 / 扣减 / 回补、订单提交与状态查询、商品价格与可售库存、会员信息、优惠券。
- [ ] 关键 DTO 字段、内部错误码映射规则、商户上下文强制携带与 fail-fast 已写明。
- [ ] [`05-01` TQ-M2-03](../05-质量记录/01-测试计划与测试报告.md) 的 client bean mock 与 test profile 注入方式已衔接。
- [ ] 文中引用均为路径式编号 + 相对路径超链接；无迭代号、日期与状态留痕。
- [ ] 后端工程师自检完成，交架构师评审后作为实现契约基线。

---

## 本章小结

- 内部 Feign 契约只定义 `/internal/**` 同步调用形态，不替代前台、后台与回调接口文档。
- 调用方向保持单向，请求头由 RequestInterceptor 统一透传，商户上下文为空即 fail-fast。
- 契约按被调服务分组，接口只声明、实现与 DTO 归被调方，业务规则由被调方承载。
- 下游错误码映射为统一业务异常，重试只对幂等 GET 开放，写操作重试须携带同一幂等键。
- 契约变更纳入逐行评审，测试断言与接口自动化用例对齐。
