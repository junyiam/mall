# mall

电商后端系统，采用 **Spring Boot 3 + Dubbo 3 微服务 + DDD 分层**架构。当前已落地商品域（SPU/SKU、品牌、分类）、用户域、库存域、订单域（下单、取消、支付确认、查询与超时自动取消），以及后台管理员认证服务；包含公共基础库、用户服务、商品服务、库存服务、订单服务、管理端 BFF 与认证服务。

> **订单中心当前进度**：`mall-order-api` 契约（`OrderAPi` 与 DTO）和 `mall-order-provider` 的 DDD 分层实现（领域状态机、创建/取消/支付确认/查询/分页用例、库存/地址/商品 Dubbo 防腐客户端、订单操作流水、RocketMQ 超时取消消费者与定时补偿任务）已就绪并通过编译与单元测试，也已纳入 `docker-compose.app.yml`、`deploy.sh`、`healthcheck.sh` 与 Kubernetes 清单（端口 8087 / Dubbo 50055）。收货地址经 `AddressApiClient` 调用本次 `mall-user-api` 新增的 `UserApi.getUserAddress` 按 ID 精确查询，订单服务与用户服务需随本次变更一同构建部署。此外当前**尚缺 `OrderAPi` 的 Dubbo 门面实现与 BFF 编排**，业务 HTTP/Dubbo 入口待后续提交打通。

---

## 一、技术栈

### 1.1 基础框架

| 分类 | 技术 | 版本 | 说明 |
|---|---|---|---|
| 语言 | Java | 21（强制） | 低版本 JDK 无法通过编译 |
| 构建 | Maven Wrapper | 3.10.0 | 无需本机安装 Maven |
| 应用框架 | Spring Boot | 3.5.16 | 根 pom 统一继承 parent |
| RPC | Apache Dubbo | 3.3.7 | Triple 协议（`tri`），应用级注册 |
| 注册/配置中心 | Nacos Server | 2.4.3 | 同时承担注册中心、配置中心、元数据中心，开启认证 |
| 持久层 | MyBatis-Plus | 3.5.9 | 逻辑删除、乐观锁、审计字段自动填充 |
| 数据库 | MySQL | 8.0.36 | `caching_sha2_password` 认证，同实例承载 `mall_product`、`mall_user`、`mall_auth`、`mall_inventory` 等业务库 |
| 缓存 | Redis | 7.2 | Lettuce 客户端 + Spring Cache |
| 消息队列 | RocketMQ | 5.3.2（服务端）/ rocketmq-spring 2.3.3 | 商品事件发布/消费 |
| 搜索 | Elasticsearch + Kibana | 8.13.4 | 预留商品检索能力 |
| 对象映射 | MapStruct + Lombok | 1.6.2 / 1.18.x | 编译期生成转换器，lombok-mapstruct-binding 桥接 |
| 校验 | Jakarta Bean Validation | Boot 托管 | `@Valid` 请求校验 |
| 密码安全 | Spring Security Crypto | Boot 托管 | BCrypt（strength 12）密码哈希 |
| 认证令牌 | JJWT | 0.12.6 | HS256 JWT 签发与解析，权限点写入 claims |
| 可观测 | Actuator + Micrometer | Boot 托管 | health/metrics/prometheus 端点、链路追踪采样 |
| ID 生成 | 自研雪花算法 | — | 41 位时间戳 + 10 位 workerId + 12 位序列 |

### 1.2 运维与部署

| 分类 | 技术 | 说明 |
|---|---|---|
| 容器 | Docker（多阶段构建） | 构建层 Maven、运行层 `eclipse-temurin:21-jre`，非 root 运行 |
| 编排 | Docker Compose v2 | 中间件栈、应用栈、管理控制台三套独立编排 |
| 编排 | Kubernetes + Kustomize | base + dev/prod overlays，滚动更新、就绪/存活探针 |
| 服务治理控制台 | Dubbo Admin 0.6.0 | 动态查看 Dubbo 接口定义、提供者实例、路由规则 |
| MQ 控制台 | RocketMQ Dashboard | Topic/消费组监控 |

---

## 二、项目架构

### 2.1 模块划分

```
mall/                          聚合根 pom，统一依赖版本管理
├── mall-comm/                 公共基础库（无业务逻辑）
│   ├── api/                       ApiResponse 统一信封、ErrorCode 接口、
│   │                              CommonErrorCode、ErrorCategory 错误分类
│   ├── auth/                      AuthConstants：JWT claims、userType、HTTP Header、
│   │                              Dubbo attachment、MDC 键名等跨服务契约常量
│   ├── jwt/                       JwtTokenProvider（签发+验签）、JwtProperties
│   ├── autoconfigure/             JwtProperties、JwtAutoConfiguration（按条件装配 JWT bean）
│   ├── id/                        雪花 ID 生成器、workerId 解析与时钟回拨异常
│   └── exception/                 BizException（业务异常）、SystemException（系统异常）
├── mall-user/                 用户域父工程
│   ├── mall-user-api/         用户服务 Dubbo 契约与 DTO
│   └── mall-user-provider/    用户、权限、地址等服务实现
├── mall-product/              商品域父工程
│   ├── mall-product-api/      Dubbo 契约包：ProductApi 接口、请求/响应 DTO、
│   │                              ProductErrorCode，仅依赖 dubbo + lombok，可被消费方引用
│   └── mall-product-provider/ 商品服务实现（DDD 分层，可独立启动的 Spring Boot 应用）
├── mall-inventory/            库存域父工程
│   ├── mall-inventory-api/    InventoryApi 契约：初始化、锁定、释放、确认、快照与流水查询
│   └── mall-inventory-provider/ 库存服务实现（8086 / Dubbo 50054），库存与流水持久化
├── mall-order/                订单域父工程
│   ├── mall-order-api/        OrderAPi 契约、请求/响应 record DTO、OrderStatusEnum
│   └── mall-order-provider/   订单服务实现（8087 / Dubbo 50055，dev 关闭 QoS）：
│                              创建/取消/支付确认/查询/分页用例、超时取消消费者与定时补偿、
│                              库存/地址/商品客户端、订单操作流水
├── mall-bff/
│   └── mall-bff-admin/        管理端 BFF（端口 9801）：JWT/RBAC 鉴权、审计切面、
│                                  通过 Dubbo 调用商品、库存服务的 HTTP 聚合层
│       ├── security/              JwtAuthenticationFilter、AdminSecurityConfig、
│       │                          BffPermissionEvaluator、JwtUser、CurrentUserResolver
│       │                          （验签由 mall-comm 的 JwtTokenProvider 提供）
│       ├── audit/                 @AuditLog 注解与 AuditLogAspect 审计切面
│       ├── client/                ProductApiClient：Dubbo 消费与操作人 attachment 透传
│       └── controller/            管理端 HTTP 接口，@PreAuthorize 方法级权限控制
└── mall-auth/                认证服务（可独立启动的 Spring Boot 应用，端口 8084）：
                                   管理员登录、BCrypt 凭据校验、JWT 签发、登录失败锁定与登录审计
```

依赖方向单向收敛：`bff-admin → product-api/inventory-api`，`product-provider → inventory-api`，`order-provider → inventory-api/product-api/user-api`，`comm` 被各模块共同依赖（`mall-auth` 同样只依赖 `comm`）；provider 不允许反向依赖 bff。商品服务通过 Dubbo 调用库存服务，订单服务通过 Dubbo 调用库存、商品与用户（地址）服务，均不直接访问对方数据库。

### 2.2 Provider 的 DDD 分层

包根：`com.juny.mall.product`

```
ProductProviderApplication          启动类（@EnableDubbo + @MapperScan）
├── application/                    应用层：编排用例，不写业务规则
│   ├── facade/                     Dubbo 入口，ProductApiFacade 实现 ProductApi
│   ├── service/                    四个用例服务：ProductCreate/Update/Delete/Query AppService
│   ├── command/                    入参命令对象（Create/Update/ListProductCommand）
│   ├── assembler/                  MapStruct：API Request → Command
│   ├── port/                       出站端口接口（品牌、分类、库存、事件发布）
│   └── event/                      应用事件
├── domain/                         领域层：纯 Java，不依赖任何框架
│   ├── model/aggregate/            聚合根（Product）
│   ├── model/valueobject/          值对象
│   ├── model/enums/                领域枚举（如商品状态机）
│   ├── repository/                 仓储接口（由基础设施层实现）
│   ├── event/                      领域事件
│   └── exception/                  领域异常
└── infrastructure/                 基础设施层：技术细节实现
    ├── persistence/                MyBatis-Plus：mapper / po / converter / 仓储实现
    ├── cache/                      Redis 缓存仓储实现
    ├── mq/                         RocketMQ 生产者与消息监听器
    ├── local/                      品牌/分类端口的本地适配实现
    ├── rpc/                        外部 RPC 适配（库存 Dubbo 客户端）
    ├── config/                     Jackson、MyBatis-Plus、ID 生成器等配置
    ├── id/                         雪花算法实现
    └── web/                        统一异常处理器（领域异常 → ApiResponse 信封）
```

分层依赖规则：`application → domain ← infrastructure`，领域层不感知 Spring/MyBatis；对象转换单向流动 **Request → Command → 领域对象/PO → 响应 VO**。

### 2.3 运行时调用链

```
管理端前端
   │ HTTP（Authorization: Bearer <JWT>）
   ▼
mall-bff-admin (9801)
   │ JwtAuthenticationFilter 验签 + userType=ADMIN 校验，
   │ @PreAuthorize 按 product:* 权限点做方法级鉴权
   │ Dubbo Triple（Nacos 服务发现，接口版本 1.0.0，attachment 透传操作人）
   ▼
ProductApiFacade ──► AppService（用例编排）
   │                    │
   │                    ├─► Product 聚合根（领域规则/状态机）
   │                    │
   │                    └─► 出站端口
   │                          ├─► MySQL（MyBatis-Plus 仓储）
   │                          ├─► Redis（缓存）
   │                          ├─► RocketMQ（商品事件）
   │                          └─► InventoryApi（SKU 初始库存初始化）
   ▼
统一响应信封 ApiResponse（code/message/data/traceId）
```

### 2.4 统一约定

- **响应信封**：所有对外接口返回 `ApiResponse<T>`，错误码由 `ErrorCode` 接口抽象，按 `ErrorCategory` 区分客户端/业务/系统三类。
- **异常处理**：业务代码只抛 `BizException` / `SystemException`，由 `ProductExceptionHandler`（商品服务）、`InventoryExceptionHandler`（库存服务）、`AuthExceptionHandler`（认证服务）统一捕获转换，Controller/Facade 不写 try/catch。
- **数据库约定**：`@TableLogic` 逻辑删除、`@Version` 乐观锁、审计字段（创建/更新人、时间）自动填充；商品库业务表以 `deploy/docker-compose/init-sql/05-product-schema.sql` 为准（`t_product`、`t_sku`、`t_category`、`t_brand`、`t_product_audit` 五张表）。用户库以 `01-user-schema.sql` 为准（消费者、管理员、角色、权限、登录日志等 11 张表），`02-user-data.sql` 提供超管与权限点种子数据。库存库使用 `07-inventory-schema.sql`，包含库存表 `t_inventory` 与流水表 `t_inventory_flow`；`available_stock`、`locked_stock`、`sold_stock` 分别记录可售、锁定和已售数量，`(sku_id, warehouse_id)` 唯一，`(order_id, inventory_id, operation_type)` 唯一约束保证同一订单库存操作不会重复落流水（早期 `09/10/11-inventory-*.sql` 增量脚本已合并进 `07`，不再单独执行）。订单库使用 `09-order-schema.sql`，包含 `t_order`、`t_order_item`、`t_order_flow` 三张表：`uk_user_idem(user_id,idempotency_key)` 保证下单幂等，`uk_user_order_no(user_id,order_no)` 保证订单号在用户维度唯一，`version` 为乐观锁版本，`pay_deadline` 与 `idx_pay_deadline(pay_deadline,status)` 支撑超时取消。
- **SKU 与初始库存**：创建商品时，请求中的 `stock` 作为默认仓（`warehouseId=0`）的初始可售库存，商品事务提交后由商品服务同步逐 SKU 调用库存服务初始化。商品编辑的 SKU 全量替换必须为已有 SKU 回传 `skuId`，服务保留其 ID、编码与库存关联；未传 `skuId` 的条目视为新增 SKU，使用请求中的 `stock` 初始化库存，已有商品的全量请求若未携带任何 `skuId` 会被拒绝，避免静默切断库存关联。单个初始化失败只记录错误日志，不回滚已提交的商品，当前也没有自动补偿任务，需人工对账处理。同一 SKU 和仓库重复初始化幂等返回，不覆盖已有库存。

### 2.5 认证与鉴权（JWT + RBAC）

跨服务的字符串契约统一收敛在 `mall-comm` 的 `AuthConstants`（JWT claim 键名、userType 取值、Header、Dubbo attachment、MDC 键名），auth 签发与 bff-admin 验签共用，禁止各处散落字面量。

**登录与签发（mall-auth，端口 8084）**

1. `POST /api/auth/admin/login` 校验账号状态、失败锁定策略与 BCrypt（strength 12）密码；
2. 聚合 RBAC 权限点（如 `product:CREATE`），由 `mall-comm` 的 `JwtTokenProvider` 签发 HS256 JWT，claims 含 `userId`、`userName`、`userType=ADMIN`、`permissions`，issuer 固定 `mall-auth`，默认有效期 120 分钟；
3. 签名密钥来自 `mall.auth.jwt-secret`，**bff-admin 必须配置完全相同的密钥与 issuer**，否则验签失败。

`JwtAutoConfiguration` 在存在 `mall.auth.jwt-secret` 时自动注册 `JwtTokenProvider`（同一实例同时提供签发与 `verify` 验签），auth 与 bff-admin 共用；不需要 JWT 的服务（如 product-provider）不配置密钥，不会创建该 bean。

**验签与授权（mall-bff-admin，端口 9801）**

- `AdminSecurityConfig`：无状态会话、关闭 CSRF/表单登录，仅 `/health`、`/actuator/health`、`/actuator/info` 免认证，其余请求一律 `authenticated()`；未认证返回 401、权限不足返回 403，响应体均为 `ApiResponse` 错误信封；
- `JwtAuthenticationFilter`：解析 `Authorization: Bearer <token>`，验签并强制 `userType=ADMIN`（CUSTOMER token 访问后台直接拒绝），通过后把权限点映射为 `GrantedAuthority` 写入 `SecurityContext`，操作人 ID 写入 MDC（键 `operatorId`）；
- `BffPermissionEvaluator`：支撑 SpEL `hasPermission('product', 'CREATE')`，拼接为 `product:CREATE` 后与 token 权限点集合匹配。**必须通过 `MethodSecurityExpressionHandler` 显式注册**，否则 `@EnableMethodSecurity` 默认使用 `DenyAllPermissionEvaluator`，所有 `hasPermission` 恒为 false；
- 控制器方法级权限：create/update/delete/detail/page 分别要求 `product:CREATE/UPDATE/DELETE/VIEW/VIEW`；类目懒加载 `GET /api/admin/category/list` 复用 `product:VIEW`，商品图片上传/预签名 `/api/admin/product/image/**` 要求 `product:UPDATE`；权限点种子见 `02-user-data.sql`；
- `@AuditLog` + `AuditLogAspect`：环绕切面记录模块、动作、操作人、成败、耗时与 traceId，当前落日志供采集，后续可替换为审计表/审计服务；
- `ProductApiClient` 发起 Dubbo 调用时经 attachment 透传 `operator.id`/`operator.name`，并读取 Provider 回传的 `error.code` 透传下游业务错误码。

### 2.6 订单中心（mall-order）

订单中心按 DDD 分层，包根 `com.juny.mall.order.provider`：`domain`（`Order` 聚合根、`OrderItem` 实体、`Money`/`OrderNo`/`ReceiverInfo` 值对象、状态机与领域异常，零框架依赖）、`application`（创建/取消/支付确认/查询用例、`OrderRepository` 与 `InventoryPort`/`ProductQueryPort`/`AddressPort`/`OrderEventPort`/`OrderNoPort` 端口、MapStruct 装配器）、`infrastructure`（MyBatis-Plus 仓储、Dubbo 客户端、RocketMQ 生产者与超时消费者、雪花/订单号/时钟/乐观锁配置）。

**订单状态机**：`PENDING_PAYMENT → PAID → FULFILLING → COMPLETED`，`PENDING_PAYMENT → CANCELLED`；支付后不可取消（走退款），已完成不可再支付，已取消重复取消幂等返回。

**创建链路（`OrderCreateAppService`）**：

1. 按 `userId + idempotencyKey` 做幂等检查，命中直接返回原订单（库上还有 `uk_user_idem` 唯一索引兜底并发）；
2. 经 `AddressPort` 端口校验收货地址——适配器 `AddressApiClient` 调 `UserApi.getUserAddress` 按 `customerId + addressId` 精确查询，地址不存在或不属于该用户时返回 null 并翻译为 `ADDRESS_INVALID`；再经 `ProductQueryPort` 逐 SKU 拉取价格/名称/图片/规格形成订单快照；
3. 预生成雪花 `orderId` 作为库存操作幂等键，**先同步锁定库存**（`InventoryPort.lockStock`，失败抛 `403001`，不产生脏订单）；
4. 本地 `@Transactional` 事务写入 `t_order` + `t_order_item`，订单号由 `OrderNoGenerator` 生成（14 位时间 + 2 位节点 + 6 位序列，共 22 位）；插入失败在 catch 中按同一 `orderId` 补偿释放已锁库存；
5. 事务提交后（`afterCommit`）发送 `order-created-topic` 事件，并向 `order-timeout-topic` 投递 **RocketMQ 定时消息**（默认 30 分钟，`mall.order.pay-timeout-minutes` 可调，使用 `syncSendDelayTimeMills`，而非把超时毫秒误传给 `syncSend` 的发送超时参数）。

**取消 / 支付确认**：取消（用户或超时）在状态机校验后更新订单并释放锁定库存（locked→available），支付确认做幂等判断后 `markPaid` 并确认库存（locked→sold）；库存三类操作均以 `orderId + skuId + operationType` 幂等。`Order` 持久化带 `@Version` 乐观锁，仓储 update 注入聚合携带的 version 并在影响行数为 0 时抛 `303001`，`OptimisticLockerInnerInterceptor` 由订单服务自己的 `MybatisPlusConfig` 注册。时间统一使用 `TimeConfig` 提供的 `Clock`（`Asia/Shanghai`）。

**超时消费者（`OrderTimeoutConsumer`）**：定时消息到期后复查订单，仍为 `PENDING_PAYMENT` 才调用取消用例（原因 `TIMEOUT`）；订单不存在、已支付/已取消等 `BizException` 业务冲突记录 WARN 后确认消息，避免无限重试进死信；库存服务不可用等系统异常则抛出交由 MQ 重试，由库存幂等键保证安全。

**错误码**：订单域 BB=03，定义在 `OrderErrorCode`（`103xxx` 参数、`203xxx` 业务状态、`303xxx` 系统/DB、`4030xx` 库存、`4031xx` 商品、`4032xx` 用户地址）。

> 订单服务已接入 Docker Compose / `deploy.sh` / `healthcheck.sh` 与 Kubernetes（`mall-order-provider`，8087/50055），但**尚未提供 `OrderAPi` 的 Dubbo 门面实现与 BFF 编排**；`mall-order-api` 契约与服务内用例、仓储、MQ 消费者可独立编译与单测，面向前端的端到端 HTTP/Dubbo 链路待后续提交打通。

### 2.7 商品中心（mall-product）

商品中心按 DDD 分层，包根 `com.juny.mall.product`：`domain`（`Product` 聚合根含 `mainImage`、`Sku` 实体含 `skuImage`、商品状态机 `DRAFT → ON_SHELF → OFF_SHELF → DELETED`、`ProductNo`/`Money`/`CategoryPath` 值对象，零框架依赖）、`application`（创建/编辑/上下架/分页查询、类目懒查询、图片上传用例与 `CategoryQueryPort`/`BrandPort` 等端口）、`infrastructure`（MyBatis-Plus 仓储、Caffeine 类目缓存、RustFS(S3 兼容) 图片存储、Dubbo 门面）。

**类目三级懒加载**：后台类目选择器通过 `GET /api/admin/category/list?parentId=` 按层拉取直接子类目，链路为 BFF `AdminCategoryController` → `CategoryApi`（mall-product-api Dubbo 契约）→ `CategoryApiFacade` → `CategoryQueryAppService` → `CategoryQueryPortImpl`。`parentId=0`（也是 BFF 缺省值）查询一级类目（种子数据中一级类目的 `parent_id=0`，**0 是合法根 ID，服务端只拒绝 null/负数**）；点击某类目再以其 `categoryId` 作为 `parentId` 查询下一级，结果按 `sort DESC, id ASC` 排序。类目是本地广播表 `t_category`，`CategoryQueryPortImpl` 用两个 Caffeine 缓存承载读多写少场景：子列表按 `parentId`、单条类目按 `categoryId`，容量均为 5000、写后 10 分钟过期；子列表缓存存全量数据（含禁用），C 端语义用 `includeDisabled=false` 在内存过滤 `status=1`，避免按状态缓存两份。

**商品图片（RustFS / S3 兼容对象存储）**：图片上传与商品保存解耦，由 `AdminProductImageController`（`/api/admin/product/image`，两个端点均要求 `product:UPDATE`）提供两种模式：

- `POST /upload`：`multipart/form-data` 后端中转，表单字段 `file`（≤5MB，仅 jpg/jpeg/png/webp）与可选 `productId`/`skuId`；product 侧 `ProductImageValidator` 依次校验扩展名白名单、精确 Content-Type 与文件魔数（JPEG `FF D8 FF`、PNG `89 50 4E 47`、WEBP `RIFF…WEBP`），再由 `ProductImageStorage`（AWS SDK v2，S3Client 开启 `forcePathStyle(true)`）写入 RustFS，返回公开访问 `imageUrl` 与对象键 `objectKey`。BFF 配置 `spring.servlet.multipart.max-file-size=5MB`、`max-request-size=10MB`，超限抛 `MaxUploadSizeExceededException` 并由全局异常处理转为 `100400`。
- `POST /presign`：申请有效期 15 分钟的预签名 PUT URL，前端直接把**原始图片字节** PUT 到 RustFS（`Content-Type` 必须与申请时一致），图片流量不经过应用服务器；`S3Presigner` 同样开启 path-style。预签名模式服务端看不到字节，只校验扩展名/Content-Type，强校验场景应使用中转上传。

上传返回的 `imageUrl` 在创建/编辑商品时填入顶层 `mainImage`（落 `t_product.main_image`）或 `skus[].skuImage`（落 `t_sku.sku_image`）；编辑商品时 `mainImage` 不传或为 `null` 表示保留原图，传空字符串 `""` 表示清空主图。对象键规范为 `products/{productId|temp}/{skuId|main}/{uuid}.{ext}`，商品未创建时的临时上传落在 `products/temp/` 前缀，商品保存后不迁移对象。连接配置前缀 `mall.storage.rustfs`（`endpoint`/`access-key`/`secret-key`/`bucket`/`public-domain`/`presign-minutes`/`max-image-bytes`），dev/prod 可用 `RUSTFS_ENDPOINT`、`RUSTFS_ACCESS_KEY`、`RUSTFS_SECRET_KEY`、`CDN_DOMAIN` 环境变量覆盖；端到端使用需提供可达的 RustFS 或任意 S3 兼容服务（本地开发机默认未启动该服务，宿主机 9000 端口需自行映射/部署）。

**错误码**：商品域 BB=02，定义在 `ProductErrorCode`（`102xxx` BFF 参数、`202xxx` 业务状态，含 `202015` 商品图片格式不合法、`202014` SKU 信息变更；`302xxx` 系统/DB，含 `302004` 商品图片上传失败；`4020xx` 下游库存/类目服务错误）。

---

## 三、本地构建与运行

### 3.1 环境要求

- JDK 21（`JAVA_HOME` 指向 21；本机默认 Java 17 会导致 surefire 报 `UnsupportedClassVersionError`）
- Docker + Docker Compose v2（用于中间件）
- 可选：IDE 安装 Lombok 插件

### 3.2 编译与测试

```bash
# 全量编译 + 测试（16 个 reactor 模块）
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./mvnw verify

# 只构建商品服务及其上游依赖
./mvnw -pl mall-product/mall-product-provider -am clean package

# 只构建库存服务及其上游依赖
./mvnw -pl mall-inventory/mall-inventory-provider -am clean package

# 只构建订单服务及其上游依赖
./mvnw -pl mall-order/mall-order-provider -am clean package

# 只构建认证服务及其上游依赖
./mvnw -pl mall-auth -am clean package
```

本地服务启动后，可使用 `qa/` 下的脚本测试 `mall-bff-admin` 接口（仅依赖 Python 3，无需安装 jq）：

```bash
# 完整生命周期：登录、分页、创建、SKU 查询/批量更新、商品更新、上下架、删除
./qa/run-admin-api-tests.sh

# 只读模式：登录、分页、商品详情、SKU 查询，不修改数据
./qa/run-admin-api-tests.sh --read-only

# 指定只读商品或使用已有 token
./qa/run-admin-api-tests.sh --read-only --product-id 1900000000000000001
ADMIN_TOKEN='<token>' ./qa/run-admin-api-tests.sh --read-only
```

默认连接 `http://localhost:9801` 与 `http://localhost:8084`，使用本地初始化管理员 `admin/admin123`；可通过 `BFF_BASE_URL`、`AUTH_BASE_URL`、`ADMIN_USERNAME`、`ADMIN_PASSWORD`、`ADMIN_TOKEN`、`QA_CATEGORY_ID` 覆盖。完整流程只操作脚本创建的 `QA-AUTO` 临时商品，结束时删除；`--keep` 可保留失败现场或测试数据，`--timeout` 可调整请求超时。任一接口或响应断言失败时脚本以非零状态退出。

### 3.3 Docker Compose 一键部署（中间件 + 全部应用）

```bash
cd deploy/docker-compose

# 默认部署 dev 环境（等价 ./deploy.sh -e dev）
./deploy.sh

# 部署 prod 环境，使用 .env.prod
./deploy.sh -e prod

# 同时启动可选的 Dubbo Admin
./deploy.sh --with-admin

# 全量健康检查：中间件 + product/user/inventory/order/auth/bff 六个应用
./healthcheck.sh -e dev
```

`deploy.sh` 已吸收原 `init.sh` 的职责：首次运行自动生成 `.env.<ENV>`、secrets、Nacos 建表脚本、RocketMQ broker 配置与 Docker 网络；已存在的 env 文件只补齐新增必填项，不覆盖原密码。中间件通过 Compose 收敛更新，应用按「模块源码 + 全部 POM + Dockerfile + 编排/env」的 SHA-256 增量部署：哈希未变化、镜像存在且容器运行中时跳过，否则重新构建并重建容器。部署状态保存在 `.deploy-state/`（已 gitignore）。

中间件清单：MySQL（同实例承载 `mall_product`、`mall_user`、`mall_auth`、`mall_inventory`、`mall_order` 五个业务库）、独立 MySQL（Nacos 库）、Redis、Nacos、RocketMQ NameServer/Broker/Dashboard、Elasticsearch、Kibana、Filebeat。容器间通过 `mall-net` 桥接网络通信，数据存于 Docker 命名卷。Filebeat 挂载 `/var/lib/docker/containers` 与 docker.sock，采集所有容器标准输出写入 Elasticsearch（索引 `filebeat-*`，按 `container.name` 区分服务），不暴露宿主端口。

> MySQL 数据卷初始化后，`init-sql/` 不会自动重跑。新增库表或字段需手动导入对应 SQL，不能依赖重新执行 `deploy.sh`：库存库执行 `07-inventory-schema.sql`（已包含 `(order_id,inventory_id,operation_type)`、`idempotency_key` 等唯一索引，早期 `09/10/11-inventory-*.sql` 增量脚本已合并进 `07` 并从目录移除）；订单库执行 `09-order-schema.sql`。手动导入后如遇 `mall_rw` 权限不足，还需执行 `00-init-databases.sql` 中对应的 `GRANT` 语句。若历史库存流水已存在重复订单操作，`uk_order_inventory_operation` 唯一索引创建会失败，需先人工核对重复数据。

### 3.4 本地 IDE / Maven 启动应用

不使用容器部署应用时，可在 IDE 中启动，或按以下命令运行。dev 为默认 profile，中间件地址默认 localhost，密码经环境变量注入。

用户中心（端口 8085）：

```bash
cd mall-user/mall-user-provider
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
MYSQL_PASSWORD=<.env.dev 中的 MYSQL_PASSWORD> \
NACOS_PASSWORD=<.env.dev 中的 NACOS_PASSWORD> \
../../../mvnw spring-boot:run
```

商品服务：

```bash
cd mall-product/mall-product-provider
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
MYSQL_PASSWORD=<.env.dev 中的 MYSQL_PASSWORD> \
REDIS_PASSWORD=<.env.dev 中的 REDIS_PASSWORD> \
../../mvnw spring-boot:run
```

启动成功标志：日志出现 `Started ProductProviderApplication`，`curl http://localhost:8082/actuator/health` 返回 `{"status":"UP"}`，服务自动注册到 Nacos。

库存服务（端口 8086，Dubbo Triple 50054）：

```bash
cd mall-inventory/mall-inventory-provider
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
MYSQL_PASSWORD=<.env.dev 中的 MYSQL_PASSWORD> \
REDIS_PASSWORD=<.env.dev 中的 REDIS_PASSWORD> \
NACOS_PASSWORD=<.env.dev 中的 NACOS_PASSWORD> \
../../mvnw spring-boot:run
```

启动成功标志：日志出现 `Started InventoryProviderApplication`，`curl http://localhost:8086/actuator/health` 返回 `{"status":"UP"}`。库存服务的 Redis 地址和密码分别通过 `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD` 注入，健康检查包含 Redis 连通性，连接失败时健康接口返回 503。库存库需先导入 `deploy/docker-compose/init-sql/07-inventory-schema.sql`（流水唯一索引已内含）。已有 MySQL 数据卷不会自动重跑初始化脚本。

订单服务（端口 8087，Dubbo Triple 50055；dev 仅关闭 QoS，Dubbo 端口仍为 50055）：

```bash
cd mall-order/mall-order-provider
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
MYSQL_PASSWORD=<.env.dev 中的 MYSQL_PASSWORD> \
NACOS_PASSWORD=<.env.dev 中的 NACOS_PASSWORD> \
../../mvnw spring-boot:run
```

启动前需确保 `mall_order` 库已导入 `deploy/docker-compose/init-sql/09-order-schema.sql`，且库存、商品、用户服务（或其 Dubbo 注册）与 RocketMQ NameServer/Broker 在线；消费端 `check=false`，下游暂时离线不阻断启动，但下单/取消调用库存、商品、地址端口时会返回 `403xxx`/`4031xx`/`4032xx` 错误。当前版本暂无 Dubbo 门面与 HTTP 入口，启动主要用于联调 MQ 消费者与基础设施装配。

认证服务：

```bash
cd mall-auth
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
MYSQL_PASSWORD=<.env.dev 中的 MYSQL_PASSWORD> \
../../mvnw spring-boot:run
```

启动成功标志：日志出现 `Started MallAuthApplication`，`curl http://localhost:8084/actuator/health` 返回 `{"status":"UP"}`；管理员登录入口为 `POST /api/auth/admin/login`，dev profile 内置了 `MYSQL_PASSWORD` 与 `JWT_SECRET` 的本地默认值，可直接启动。

管理端 BFF：

```bash
cd mall-bff/mall-bff-admin
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
JWT_SECRET=<.env.dev 中的 JWT_SECRET，须与认证服务一致> \
../../mvnw spring-boot:run
```

启动成功标志：日志出现 `Started BffAdminApplication`，监听 9801 端口；`curl http://localhost:9801/health` 免认证可访问，业务接口无 token 时返回 401 错误信封。dev profile 内置 `JWT_SECRET` 默认值（与认证服务 dev 默认值相同），Nacos 凭据默认 `nacos/nacos`；BFF 启动依赖 Nacos 在线（注册中心兼配置中心，开启鉴权），商品 provider 不在线时 `consumer.check=false` 不阻断启动，调用时返回 503。

### 3.5 管理控制台

| 控制台 | 地址 | 默认账号 | 启动方式 |
|---|---|---|---|
| Nacos | http://localhost:8848/nacos | nacos / nacos | 随中间件栈启动 |
| RocketMQ Dashboard | http://localhost:9999 | 无需登录 | 随中间件栈启动 |
| Kibana | http://localhost:5601 | elastic / `ES_PASSWORD`（dev 默认 `changeme_es`） | 随中间件栈启动 |
| Dubbo Admin | http://localhost:38080 | root / root | 见下，按需启动 |

```bash
# Dubbo Admin：查看注册的 Dubbo 应用、接口方法签名、提供者实例与路由规则
cd deploy/docker-compose
./deploy.sh --with-admin

# 或仅启动控制台（不重新部署应用）
docker compose --env-file .env.dev -f docker-compose.middleware.yml \
  --profile admin up -d dubbo-admin
```

### 3.6 主要环境变量

环境变量由 `./deploy.sh -e dev|prod` 首次运行时自动生成到 `deploy/docker-compose/.env.<env>`（含随机密码，已被 `.gitignore` 忽略，不入库），后续可直接编辑该文件；主要变量如下：

| 变量 | 用途 | 默认值 |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | 容器内 Spring profile，由 env 文件驱动：`.env.dev` 为 dev（Swagger 开放、DEBUG/SQL 日志、全量采样），`.env.prod` 为 prod；compose 缺省回退 prod | dev（`.env.dev`）/ prod（`.env.prod`，未设置时回退 prod） |
| `MYSQL_HOST/PORT/DB/USER/PASSWORD` | 应用数据源（各业务库位于同一 MySQL 实例，账号 `mall_rw` 需具有对应库权限；`MYSQL_DB` 供支持该变量的服务覆盖库名） | localhost:3306；商品库 mall_product、库存库 mall_inventory；用户 mall_rw |
| `JWT_SECRET` | JWT HS256 签名密钥，至少 32 字节；认证服务签发与 bff-admin 验签必须使用同一值 | 两个服务的 dev profile 内置相同本地默认值，prod 必须经环境变量注入 |
| `REDIS_HOST/PORT/PASSWORD` | 缓存连接 | localhost:6379 |
| `NACOS_HOST/PORT/USERNAME/PASSWORD` | Dubbo 注册/配置中心及认证 | localhost:8848 / nacos / nacos |
| `ROCKETMQ_NAMESRV` | NameServer 地址 | localhost:9876 |
| `ES_URIS/USERNAME/PASSWORD` | Elasticsearch | localhost:9200 / elastic |
| `ES_PASSWORD` | Elasticsearch `elastic` 超管密码，即 Kibana 界面登录密码 | `changeme_es` |
| `KIBANA_SYSTEM_PASSWORD` | Kibana 容器内部连接 ES 的 `kibana_system` 服务账号密码，该账号禁止登录 Kibana 界面 | `changeme_kibana` |
| `WORKER_ID` | 雪花算法 worker 编号（0–1023） | 0 |
| `TRACING_SAMPLE` | 链路采样率 | dev=1.0，prod=0.1 |

### 3.7 在 Kibana 查看应用日志

Filebeat 以容器日志输入采集 Docker json-file 日志，经 `add_docker_metadata` 处理器补充 `container.name` 字段，写入 ES 的 `filebeat-*` 索引（ILM 管理，data stream 名 `filebeat-8.13.4`）。Java 多行堆栈由 Filebeat 按日志行首日期合并为单条文档。

首次使用在 Kibana（http://localhost:5601，elastic 账号）做一次性配置：

1. **Stack Management → Data Views → Create data view**：名称与索引模式均填 `filebeat-*`，时间字段选 `@timestamp`，保存；也可用 API 一步创建：

   ```bash
   curl -u "elastic:$ES_PASSWORD" -X POST "http://localhost:5601/api/data_views/data_view" \
     -H 'kbn-xsrf: true' -H 'Content-Type: application/json' \
     -d '{"data_view":{"title":"filebeat-*","name":"filebeat-* (容器日志)","timeFieldName":"@timestamp"}}'
   ```
2. 进入 **Analytics → Discover**，左上角选择 `filebeat-*` data view；
3. 用 KQL 按服务过滤：
   - 商品服务：`container.name: "mall-product-provider"`
   - 管理端 BFF：`container.name: "mall-bff-admin"`
   - 两个服务一起看：`container.name: ("mall-product-provider" or "mall-bff-admin")`
4. 关键字在 `message` 字段全文检索（如 `message: "audit"`、`message: "ERROR"`）；当前应用输出纯文本日志，尚无 `log.level` 字段，需要按级别结构化筛选可后续引入 ECS JSON encoder。

注意：Filebeat 只采集 **Docker 容器**的日志，IDE / `mvn spring-boot:run` 本地进程的日志不会出现在 Kibana；应用需按第四章容器化方式运行。

---

## 四、容器化部署

### 4.1 构建应用镜像

仓库根目录提供统一的多阶段 `Dockerfile`（构建上下文必须是仓库根目录），通过 `MODULE_PATH` 选择 reactor 模块，各应用共用：

```bash
# 商品服务
docker build --build-arg MODULE_PATH=mall-product/mall-product-provider \
  -t mall/mall-product-provider:1.0.0 .

# 用户中心
docker build --build-arg MODULE_PATH=mall-user/mall-user-provider \
  -t mall/mall-user-provider:1.0.0 .

# 库存服务
docker build --build-arg MODULE_PATH=mall-inventory/mall-inventory-provider \
  -t mall/mall-inventory-provider:1.0.0 .

# 订单服务
docker build --build-arg MODULE_PATH=mall-order/mall-order-provider \
  -t mall/mall-order-provider:1.0.0 .

# 认证服务
docker build --build-arg MODULE_PATH=mall-auth \
  -t mall/mall-auth:1.0.0 .

# 管理端 BFF
docker build --build-arg MODULE_PATH=mall-bff/mall-bff-admin \
  -t mall/mall-bff-admin:1.0.0 .
```

通常无需手工构建，`deploy.sh` 会按增量哈希自动执行。

- 构建层 `maven:3.9.9-eclipse-temurin-21` 内完成 reactor 构建，运行层 `eclipse-temurin:21-jre-jammy` 只含 jar；Maven 仓库使用 BuildKit cache mount 复用依赖
- 构建层通过 `docker/maven-settings.xml` 配置阿里云 Maven 公共代理，避免容器内直连 Maven Central 过慢；该文件只含镜像地址、无凭据
- 非 root 用户运行并创建可写家目录，内置 `HEALTHCHECK` 探测 `/actuator/health`
- 端口：product-provider 8082/50052，user-provider 8085/50053/22225，inventory-provider 8086/50054/22227，order-provider 8087/50055/22228（dev 仅关闭 QoS，Dubbo 端口保持 50055），auth 8084，bff-admin 9801/22224

### 4.2 Docker Compose 部署应用

```bash
cd deploy/docker-compose

# 中间件 + 六个应用（含 mall-order-provider）一起部署（推荐）
./deploy.sh -e dev
./healthcheck.sh -e dev
```

`docker-compose.app.yml` 复用外部网络 `mall-net`，通过容器名访问中间件（如 `mall-mysql-db`、`mall-nacos`），镜像标签由 `APP_VERSION` 控制。容器的 Spring profile 由 env 文件中的 `SPRING_PROFILES_ACTIVE` 决定：`.env.dev` 起的是 dev 容器（Swagger 免认证、DEBUG/SQL 日志、全量采样），生产环境改用 `.env.prod`（prod profile，Swagger 需认证、INFO 日志）。dev profile 的中间件地址使用 `${ENV:localhost}` 形式占位符，IDE 运行无环境变量时回退 localhost，容器内由 compose 注入服务名，一套配置两种场景通用。

宿主端口可用 `PRODUCT_HTTP_PORT`、`USER_HTTP_PORT`、`INVENTORY_HTTP_PORT`、`ORDER_HTTP_PORT`/`ORDER_DUBBO_PORT`、`AUTH_HTTP_PORT`、`BFF_HTTP_PORT` 等变量覆盖，默认值见 compose 文件。库存服务的 `WORKER_ID` 默认使用 `605`（`INVENTORY_WORKER_ID` 可覆盖），订单服务默认 `205`（`ORDER_WORKER_ID` 可覆盖，落在订单域 200~299 段），避免与商品等服务的发号器配置混用。

两套编排职责分离：

| 文件 | 内容 | 生命周期 |
|---|---|---|
| `docker-compose.middleware.yml` | 中间件、Filebeat、2 个一次性初始化任务；Dubbo Admin 位于 `admin` profile | 长期运行 |
| `docker-compose.app.yml` | product-provider、user-provider、inventory-provider、order-provider、auth、bff-admin 六个应用 | 由 `deploy.sh` 按增量哈希重建 |

### 4.3 初始化机制（首次启动自动完成）

- `rocketmq-init`：以 root 修复 RocketMQ 命名卷属主为 UID 3000（镜像内运行用户），NameServer/Broker 等待其成功退出后启动
- `elasticsearch-setup`：ES 健康后重置内置 `kibana_system` 用户密码，Kibana 等待其成功退出后启动
- MySQL（容器名 `mall-mysql-db`，宿主端口 3306）仅在数据卷为空的首次启动时，按文件名顺序自动执行 `init-sql/` 下脚本：`00-init-databases.sql` 统一创建 `mall_user`/`mall_auth`/`mall_product`/`mall_inventory`/`mall_order` 五个库并向应用账号 `mall_rw` 授权，随后各编号脚本完成建表与种子数据灌入；建表语句均使用 `CREATE ... IF NOT EXISTS`、种子数据使用 `INSERT IGNORE`，可重复执行。`nacos-init-sql/` 负责初始化 Nacos 配置库。**已有数据卷不会重跑初始化脚本**，脚本变更后需手动补录，或删除 `mall_mysql-data` 卷后重建容器

### 4.4 Kubernetes 部署

清单位于 `deploy/kubernetes/`，采用 Kustomize 管理环境差异：

```
base/                       无环境倾向的公共清单
├── deployment.yaml         商品服务：2 副本滚动更新（maxSurge=1/maxUnavailable=0），
│                           liveness/readiness 探针，preStop 优雅停机
├── service.yaml            商品 Service，ClusterIP 暴露 8082/50052
├── configmap.yaml          商品非敏感配置（mall-product-config）
├── order-deployment.yaml   订单服务：2 副本，8087/50055，探针与优雅停机同商品
├── order-service.yaml      订单 Service（mall-order-provider）
├── order-configmap.yaml    订单非敏感配置（mall-order-config）
└── kustomization.yaml
overlays/
├── dev/                    开发环境补丁
└── prod/                   生产环境补丁（patch-env.yaml 覆盖商品变量、副本数）
```

> 基础清单目前覆盖商品与订单两个工作负载（其余服务可按相同结构补齐）；`kustomization.yaml` 不再使用全局 `commonLabels`，避免同名 `app.kubernetes.io/name` 标签把订单选择器覆盖成商品服务。

```bash
# 渲染清单检查
kubectl kustomize deploy/kubernetes/overlays/prod

# 部署
kubectl apply -k deploy/kubernetes/overlays/prod
```

敏感信息通过 `Secret` 注入（模板见 `secrets.example.yaml`，含 `mall-product-secret` 与 `mall-order-secret`，占位值 `changeme`，正式值禁止入库）；`WORKER_ID` 由 Pod 注解 `mall.io/worker-id` 下发（订单域使用 200~299 段），保证多副本雪花 ID 不冲突。

---

## 五、端口清单

| 端口 | 服务 | 备注 |
|---|---|---|
| 8082 | mall-product-provider HTTP / actuator | Dubbo 服务提供方 |
| 8085 | mall-user-provider HTTP / actuator | 用户、权限、地址等 Dubbo 服务 |
| 8086 | mall-inventory-provider HTTP / actuator | 库存初始化、锁定、释放、确认与查询 |
| 8087 | mall-order-provider HTTP / actuator | 订单服务（当前无业务 HTTP 入口，仅 actuator） |
| 8084 | mall-auth HTTP / actuator | 认证服务，管理员登录入口 `/api/auth/admin/login` |
| 9801 | mall-bff-admin HTTP / actuator | 管理端 BFF，Dubbo 消费方，JWT/RBAC 鉴权入口 |
| 50052 / 50053 / 50054 / 50055 | Dubbo Triple | 分别对应 product / user / inventory / order-provider，各 profile 端口保持一致 |
| 22224 / 22225 / 22227 / 22228 | Dubbo QoS | 分别对应 bff-admin / user / inventory / order-provider；inventory、order 的 dev profile 关闭 QoS |
| 3306 | MySQL `mall-mysql-db`（`mall_user` / `mall_auth` / `mall_product` / `mall_inventory` / `mall_order`） | 五库共用同一实例，应用账号 `mall_rw` |
| 6379 | Redis | |
| 8848 / 9848 / 9849 | Nacos HTTP / gRPC 主 / gRPC 备 | |
| 9876 | RocketMQ NameServer | |
| 10909 / 10911 / 10912 | RocketMQ Broker | VIP / 主 / HA |
| 9999 | RocketMQ Dashboard | 容器内 8080 映射 |
| 9200 | Elasticsearch | |
| 5601 | Kibana | |
| 38080 | Dubbo Admin | 容器内应用端口同为 38080 |

---

## 六、补充说明

- **Profile 差异**：两个 profile 的中间件地址都走环境变量占位符（默认 localhost），区别在运行特性——`dev` 全量采样、SQL/DEBUG 日志、Dubbo 自动注册、Swagger 免认证，IDE 与本地 Docker 部署（`.env.dev`）共用；`prod` 采样率 0.1、INFO 日志、Swagger 需认证、优雅上下线，由 `.env.prod` 激活。
- **Nacos 认证**：中间件 Nacos 默认开启鉴权，Dubbo 客户端与 Dubbo Admin 均需配置 `NACOS_USERNAME/PASSWORD`，否则注册与配置拉取返回 403。
- **Dubbo Admin 局限**：0.6.0 的订阅者查询接口未携带 Nacos token，鉴权开启时该视图 403（仅影响消费者连接信息，服务列表与接口定义不受影响）。
- **RocketMQ brokerIP**：Compose 内部的 dev/prod 均使用 `brokerIP1=mall-rocketmq-broker`，保证 Dashboard 与容器化应用能连接 Broker；宿主机 IDE 调试时将 `.env.dev` 的 `ROCKETMQ_BROKER_CONF` 改为 `./rocketmq/ide/broker.conf`（`brokerIP1=localhost`）。
