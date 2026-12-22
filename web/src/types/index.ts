/** 传输层骨架 + P-01 首页 mock 展示类型（展示类型非后端契约）。 */

/** 统一响应结构（03-07 §6：code = 0 为成功）。 */
export interface ApiResult<T = unknown> {
  code: number
  message: string
  data: T
  traceId?: string
  timestamp?: string
}

/** query 值允许数组；序列化规则见 api/http/query.ts（默认 brackets）。 */
export type QueryValue = string | number | boolean | null | undefined | Array<string | number>

export interface PageQuery {
  pageNum?: number
  pageSize?: number
}

/** 03-07 §6 分页响应五字段。 */
export interface PageResult<T = unknown> {
  list: T[]
  total: number
  pageNum: number
  pageSize: number
  pages: number
}

/** P-01 分类入口展示节点：前端 mock 自洽结构，非 INF-04 定稿字段。
 * INF-04 只约定 categories 为"一级/二级分类树"，树节点字段待后端确认，
 * 联调时以 03-03 定稿为准。 */
export interface HomeCategoryNode {
  categoryId: string
  name: string
  children?: HomeCategoryNode[]
}

/** P-01 推荐商品卡片展示项：字段取自 INF-05 list[]（03-03 §4.2），
 * 仅用于本地 mock 渲染；INF-04 的 recommendSpuIds 元素类型尚未定稿。 */
export interface HomeRecommendItem {
  spuId: string
  title: string
  displayPrice: string
  imageUrl: string
}

/** P-04 游客购物车展示项：由 guestCart + 本地 mock 商品信息拼装，非后端契约。
 * subtotal / unitPrice 为十进制字符串展示值；真实金额由服务端重算（US-07）。 */
export interface GuestCartViewItem {
  skuId: string
  spuId: string
  title: string
  skuLabel: string
  imageUrl: string
  unitPrice: string
  subtotal: string
  qty: number
  available: number
  checked: boolean
  valid: boolean
}

/* ------------------------------------------------------------------ *
 * 交易线（P-05～P-09）本地 mock 展示类型 —— 非后端契约。
 * 字段语义参考 03-03 INF-11～15 与 02-02 §1.1 状态名称，仅用于联调前演示；
 * 真实金额、状态、券与会员等级一律以服务端返回为准，不宣称已联调后端。
 * ------------------------------------------------------------------ */

/** mock 订单状态枚举：取自 02-02 §1.1 八态中的演示子集。 */
export type MockOrderStatus =
  | 'PENDING_PAYMENT'
  | 'PAID'
  | 'WAIT_SHIP'
  | 'SHIPPED'
  | 'COMPLETED'
  | 'CANCELLED'

/** mock 收货地址（INF-11 仅返回 addressId，地址明细为 mock 展示）。 */
export interface MockAddressView {
  addressId: string
  receiver: string
  phone: string
  detail: string
  tag: string
}

/** mock 优惠券（字段兼容 INF-11 coupon，usable/reason 为本地展示扩展）。 */
export interface MockCouponView {
  couponId: string
  title: string
  discount: string
  threshold: string
  usable: boolean
  reason: string
}

/** mock 订单行展示项（由 INF-11 items + mock 图片拼装）。 */
export interface MockOrderItemView {
  skuId: string
  title: string
  qty: number
  unitPrice: string
  subtotal: string
  imageUrl: string
}

/** mock 订单卡片展示项（字段取自 INF-13/INF-14 定位示例，非定稿 list[] 契约）。 */
export interface MockOrderView {
  orderSn: string
  status: MockOrderStatus
  statusText: string
  payableAmount: string
  items: MockOrderItemView[]
  createdAt: string
}
