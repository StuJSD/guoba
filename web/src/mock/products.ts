import type {
  HomeCategoryNode,
  MockAddressView,
  MockCouponView,
  MockOrderItemView,
  MockOrderStatus,
  MockOrderView,
} from '@/types'
import type { ProductDetail, ProductItem, ProductSku } from '@/api/product'

/**
 * 本地 mock 数据源（03-04 §7 联调前占位）。
 * - 不调用任何真实接口，不宣称已与后端联调；字段语义按 03-03 定稿 INF-05 / INF-06 / INF-07 对齐。
 * - Long ID 一律用十进制字符串表示（03-03 §2.7）。
 * - 图片路径来自对象存储读链路（bucket guoba-images，03-02 §7.4），经 Nginx /img/ 同源反代读取；
 *   本地 dev 由 vite /img 代理提供。该路径不是接口返回字段。
 * - 金额计算与库存判定在真实链路由服务端负责；本文件中的金额函数仅供 mock 展示，不代表后端契约。
 */

/** SKU 展示扩展：规格名与图片为 mock 展示字段，不在 INF-06 契约内。 */
export interface MockSku extends ProductSku {
  label: string
  imageUrl: string
}

/** SPU 详情展示扩展：categoryId / imageUrl / description 为 mock 展示字段。 */
export interface MockProductDetail extends ProductDetail {
  categoryId: string
  imageUrl: string
  description: string
  skus: MockSku[]
}

/** 列表项展示扩展：categoryId 用于本地分类过滤，不在 INF-05 list[] 契约内。 */
export interface MockListItem extends ProductItem {
  categoryId: string
}

/** 分类树与首页 P-01 保持一致，供 P-02 的 CategoryNav 复用。 */
export const MOCK_CATEGORIES: HomeCategoryNode[] = [
  {
    categoryId: '1001',
    name: '零食',
    children: [
      { categoryId: '100101', name: '锅巴' },
      { categoryId: '100102', name: '薯片' },
      { categoryId: '100103', name: '辣条' },
    ],
  },
  {
    categoryId: '1002',
    name: '坚果炒货',
    children: [
      { categoryId: '100201', name: '每日坚果' },
      { categoryId: '100202', name: '瓜子' },
    ],
  },
  {
    categoryId: '1003',
    name: '饮料冲调',
    children: [
      { categoryId: '100301', name: '茶饮' },
      { categoryId: '100302', name: '咖啡' },
    ],
  },
]

/** 列表数据：字段对齐 INF-05 list[]（spuId/title/displayPrice/primarySkuId/imageUrl）。 */
export const MOCK_PRODUCTS: MockListItem[] = [
  {
    spuId: '2001',
    title: '锅巴原味 108g',
    displayPrice: '9.90',
    primarySkuId: '4001',
    imageUrl: '/img/1/sku/2001/main.jpg',
    categoryId: '100101',
  },
  {
    spuId: '2002',
    title: '锅巴麻辣味 108g',
    displayPrice: '12.90',
    primarySkuId: '4004',
    imageUrl: '/img/1/sku/2002/main.jpg',
    categoryId: '100101',
  },
  {
    spuId: '2003',
    title: '香脆薯片 100g',
    displayPrice: '8.90',
    primarySkuId: '4005',
    imageUrl: '/img/1/sku/2003/main.webp',
    categoryId: '100102',
  },
  {
    spuId: '2004',
    title: '每日坚果 30g×7',
    displayPrice: '39.90',
    primarySkuId: '4006',
    imageUrl: '/img/1/sku/2004/main.webp',
    categoryId: '100201',
  },
  {
    spuId: '2005',
    title: '麻辣花生 200g',
    displayPrice: '13.90',
    primarySkuId: '4007',
    imageUrl: '/img/1/sku/2001/main.jpg',
    categoryId: '100201',
  },
  {
    spuId: '2006',
    title: '葵花籽 500g',
    displayPrice: '16.90',
    primarySkuId: '4008',
    imageUrl: '/img/1/sku/2004/main.webp',
    categoryId: '100202',
  },
]

/**
 * 详情 + SKU 数据。
 * SPU 2001 对齐 US-03：原味 9.90/库存 5、麻辣 12.90/库存 7、藤椒 15.90/库存 0（售罄置灰）。
 * 其余 SPU 各一个 SKU，保证列表任意商品点进详情均可加购演示。
 */
export const MOCK_DETAILS: Record<string, MockProductDetail> = {
  '2001': {
    spuId: '2001',
    title: '锅巴 108g',
    displayPrice: '9.90',
    categoryId: '100101',
    imageUrl: '/img/1/sku/2001/main.jpg',
    description: '精选大米慢火烘烤，酥脆可口。三种口味可选，独立包装便于携带。',
    skus: [
      {
        skuId: '4001',
        specs: [{ key: '口味', value: '原味' }],
        price: '9.90',
        available: 5,
        onSale: true,
        label: '原味',
        imageUrl: '/img/1/sku/2001/main.jpg',
      },
      {
        skuId: '4002',
        specs: [{ key: '口味', value: '麻辣' }],
        price: '12.90',
        available: 7,
        onSale: true,
        label: '麻辣',
        imageUrl: '/img/1/sku/2002/main.jpg',
      },
      {
        skuId: '4003',
        specs: [{ key: '口味', value: '藤椒' }],
        price: '15.90',
        available: 0,
        onSale: true,
        label: '藤椒',
        imageUrl: '/img/1/sku/2001/main.jpg',
      },
    ],
  },
  '2002': {
    spuId: '2002',
    title: '锅巴麻辣味 108g',
    displayPrice: '12.90',
    categoryId: '100101',
    imageUrl: '/img/1/sku/2002/main.jpg',
    description: '香辣入味的锅巴，独立小包装，追剧办公都合适。',
    skus: [
      {
        skuId: '4004',
        specs: [{ key: '口味', value: '麻辣' }],
        price: '12.90',
        available: 7,
        onSale: true,
        label: '麻辣',
        imageUrl: '/img/1/sku/2002/main.jpg',
      },
    ],
  },
  '2003': {
    spuId: '2003',
    title: '香脆薯片 100g',
    displayPrice: '8.90',
    categoryId: '100102',
    imageUrl: '/img/1/sku/2003/main.webp',
    description: '薄切马铃薯片，口感香脆，原味经典。',
    skus: [
      {
        skuId: '4005',
        specs: [{ key: '口味', value: '原味' }],
        price: '8.90',
        available: 12,
        onSale: true,
        label: '原味',
        imageUrl: '/img/1/sku/2003/main.webp',
      },
    ],
  },
  '2004': {
    spuId: '2004',
    title: '每日坚果 30g×7',
    displayPrice: '39.90',
    categoryId: '100201',
    imageUrl: '/img/1/sku/2004/main.webp',
    description: '每日一袋，坚果与果干科学搭配，独立小袋锁鲜。',
    skus: [
      {
        skuId: '4006',
        specs: [{ key: '规格', value: '30g×7袋' }],
        price: '39.90',
        available: 8,
        onSale: true,
        label: '30g×7袋',
        imageUrl: '/img/1/sku/2004/main.webp',
      },
    ],
  },
  '2005': {
    spuId: '2005',
    title: '麻辣花生 200g',
    displayPrice: '13.90',
    categoryId: '100201',
    imageUrl: '/img/1/sku/2001/main.jpg',
    description: '香辣酥脆的花生米，下酒佐餐两相宜。',
    skus: [
      {
        skuId: '4007',
        specs: [{ key: '口味', value: '麻辣' }],
        price: '13.90',
        available: 6,
        onSale: true,
        label: '麻辣',
        imageUrl: '/img/1/sku/2001/main.jpg',
      },
    ],
  },
  '2006': {
    spuId: '2006',
    title: '葵花籽 500g',
    displayPrice: '16.90',
    categoryId: '100202',
    imageUrl: '/img/1/sku/2004/main.webp',
    description: '颗粒饱满的葵花籽，原味烘焙，居家常备。',
    skus: [
      {
        skuId: '4008',
        specs: [{ key: '规格', value: '500g' }],
        price: '16.90',
        available: 9,
        onSale: true,
        label: '500g',
        imageUrl: '/img/1/sku/2004/main.webp',
      },
    ],
  },
}

export function findMockDetail(spuId: string): MockProductDetail | undefined {
  return MOCK_DETAILS[spuId]
}

/** 按 skuId 反查 SKU 及其所属 SPU（供 P-04 游客购物车展示拼装）。 */
export function findMockSku(skuId: string): { sku: MockSku; detail: MockProductDetail } | undefined {
  for (const detail of Object.values(MOCK_DETAILS)) {
    const sku = detail.skus.find((candidate) => candidate.skuId === skuId)
    if (sku) return { sku, detail }
  }
  return undefined
}

/** 十进制字符串 → 分；仅 mock 展示用，真实金额由服务端重算（US-07）。 */
function toCents(value: string): number {
  const normalized = /^\d+(\.\d{1,2})?$/.test(value) ? value : '0.00'
  const [yuan, fen = ''] = normalized.split('.')
  return Number(yuan) * 100 + Number(fen.padEnd(2, '0'))
}

function fromCents(cents: number): string {
  return `${Math.floor(cents / 100)}.${String(cents % 100).padStart(2, '0')}`
}

/** mock 小计：unitPrice × qty，返回两位小数字符串。 */
export function formatSubtotal(unitPrice: string, qty: number): string {
  return fromCents(toCents(unitPrice) * Math.max(0, Math.floor(qty)))
}

/** mock 合计：对多条小计求和，返回两位小数字符串。 */
export function sumMoney(values: string[]): string {
  return fromCents(values.reduce((sum, value) => sum + toCents(value), 0))
}

/** mock 减法（大数减小数，下限 0）：券抵扣 / 应付计算用，仅展示用（02-02 §3.3）。 */
export function subtractMoney(minuend: string, subtrahend: string): string {
  return fromCents(Math.max(0, toCents(minuend) - toCents(subtrahend)))
}

/* ------------------------------------------------------------------ *
 * 交易线 mock 数据（P-05～P-09，非后端契约，不宣称已联调后端）。
 * 字段语义参考 03-03 INF-11～15 / 02-02 §1.1；金额按十进制字符串（03-03 §2.7）。
 * 真实金额/状态/券/会员等级由服务端承载，本文件仅供联调前本地演示。
 * ------------------------------------------------------------------ */

/** 状态 → 文案映射（02-02 §1.1 八态名称的演示子集）。 */
export const MOCK_STATUS_TEXT: Record<MockOrderStatus, string> = {
  PENDING_PAYMENT: '待付款',
  PAID: '已付款',
  WAIT_SHIP: '待发货',
  SHIPPED: '已发货',
  COMPLETED: '已完成',
  CANCELLED: '已取消',
}

/** mock 收货地址（INF-11 只返回 addressId，明细为 mock 展示扩展）。 */
export const MOCK_ADDRESS: MockAddressView = {
  addressId: '8801',
  receiver: '锅巴用户',
  phone: '138****0001',
  detail: '广东省深圳市南山区科技园 1 栋 101 室',
  tag: '默认',
}

/** mock 优惠券（满减，字段对齐 INF-11 coupon：couponId/discount/threshold）。 */
export const MOCK_COUPONS: MockCouponView[] = [
  { couponId: '9001', title: '满 20 减 5', discount: '5.00', threshold: '20.00', usable: true, reason: '' },
  { couponId: '9002', title: '满 30 减 8', discount: '8.00', threshold: '30.00', usable: true, reason: '' },
]

/** 券门槛判定：商品小计（十进制字符串）≥ 门槛才可用（02-02 §3.2）。 */
export function couponUsable(coupon: MockCouponView, goodsAmount: string): boolean {
  return coupon.usable && toCents(goodsAmount) >= toCents(coupon.threshold)
}

/** 券抵扣额：可用且达门槛取 discount，否则 0（02-02 §3.3）。 */
export function couponDiscount(coupon: MockCouponView | null, goodsAmount: string): string {
  if (!coupon || !couponUsable(coupon, goodsAmount)) return '0.00'
  return coupon.discount
}

/** 应付 = max(0, 商品小计 − 券抵扣 + 运费(0))（02-02 §3.3，运费一期固定 0）。 */
export function calcPayable(goodsAmount: string, discountAmount: string, freight = '0.00'): string {
  return fromCents(Math.max(0, toCents(goodsAmount) - toCents(discountAmount) + toCents(freight)))
}

/** 由一组 mock SKU 组装订单行（供种子订单展示，图片来自 mock 商品）。 */
function buildMockOrderItems(specs: Array<{ skuId: string; qty: number; unitPrice: string }>): MockOrderItemView[] {
  return specs.map(({ skuId, qty, unitPrice }) => {
    const found = findMockSku(skuId)
    return {
      skuId,
      title: found ? `${found.detail.title}` : '商品',
      qty,
      unitPrice,
      subtotal: formatSubtotal(unitPrice, qty),
      imageUrl: found?.sku.imageUrl ?? '',
    }
  })
}

/** 种子订单 2~3 条：待付款 / 已付款 / 已完成（US-12 状态流转演示）。 */
export function createSeedOrders(): MockOrderView[] {
  const pendingItems = buildMockOrderItems([
    { skuId: '4001', qty: 2, unitPrice: '9.90' },
  ])
  const paidItems = buildMockOrderItems([
    { skuId: '4004', qty: 1, unitPrice: '12.90' },
    { skuId: '4005', qty: 1, unitPrice: '8.90' },
  ])
  const doneItems = buildMockOrderItems([
    { skuId: '4006', qty: 1, unitPrice: '39.90' },
  ])
  return [
    {
      orderSn: 'GB20261220001',
      status: 'PENDING_PAYMENT',
      statusText: MOCK_STATUS_TEXT.PENDING_PAYMENT,
      payableAmount: sumMoney(pendingItems.map((i) => i.subtotal)),
      items: pendingItems,
      createdAt: '2026-12-20 10:12',
    },
    {
      orderSn: 'GB20261219002',
      status: 'PAID',
      statusText: MOCK_STATUS_TEXT.PAID,
      payableAmount: sumMoney(paidItems.map((i) => i.subtotal)),
      items: paidItems,
      createdAt: '2026-12-19 16:40',
    },
    {
      orderSn: 'GB20261218003',
      status: 'COMPLETED',
      statusText: MOCK_STATUS_TEXT.COMPLETED,
      payableAmount: sumMoney(doneItems.map((i) => i.subtotal)),
      items: doneItems,
      createdAt: '2026-12-18 09:05',
    },
  ]
}

/** mock 会员信息（INF-15 字段：memberId/level/levelName），非真实等级体系。 */
export const MOCK_PROFILE = {
  memberId: '1',
  level: 'V1',
  levelName: '普通会员',
  couponCount: 2,
}

/** 本地演示登录注入的 mock token（非真实认证，BFF 503 不调真实接口）。 */
export const MOCK_DEMO_TOKEN = 'mock-token-local-demo'
