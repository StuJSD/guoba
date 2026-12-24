<template>
  <div class="gb-page">
    <!-- 顶部工具条 -->
    <div class="gb-topbar">
      <div class="gb-container gb-topbar__inner">
        <div class="gb-topbar__group">
          <span class="gb-topbar__item gb-topbar__region">中国大陆<i class="gb-caret" /></span>
          <span class="gb-topbar__divider" />
          <RouterLink :to="{ name: 'P-05' }" class="gb-topbar__item gb-topbar__login">你好，请登录</RouterLink>
          <RouterLink :to="{ name: 'P-05' }" class="gb-topbar__item gb-topbar__link">免费注册</RouterLink>
          <span class="gb-topbar__divider" />
          <span class="gb-topbar__item gb-topbar__link">网页无障碍</span>
          <span class="gb-topbar__divider" />
          <span class="gb-topbar__item gb-topbar__link">企业采购</span>
        </div>
        <div class="gb-topbar__group">
          <RouterLink
            v-for="link in topLinks"
            :key="link.label"
            :to="{ name: link.name }"
            class="gb-topbar__item gb-topbar__link"
          >
            {{ link.label }}<i v-if="link.caret" class="gb-caret" />
          </RouterLink>
        </div>
      </div>
    </div>

    <!-- 品牌与搜索区 -->
    <header class="gb-header">
      <div class="gb-container gb-header__inner">
        <RouterLink :to="{ name: 'P-01' }" class="gb-logo" aria-label="锅巴商城首页">
          <span class="gb-logo__cn">锅巴商城</span>
          <span class="gb-logo__en">GUOBA MALL</span>
        </RouterLink>

        <div class="gb-search">
          <form class="gb-search__form" role="search" @submit.prevent="onSearchSubmit">
            <button
              type="button"
              class="gb-search__scope"
              @click="switchScope"
            >
              {{ searchScope }}<i class="gb-caret" />
            </button>
            <input
              v-model="keyword"
              class="gb-search__input"
              type="search"
              :placeholder="searchPlaceholder"
              aria-label="搜索商品"
              autocomplete="off"
            />
            <button type="submit" class="gb-search__submit">搜索</button>
          </form>
          <button type="button" class="gb-search__camera" @click="onSameStyle">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
              <path d="M4 8h3l1.5-2h7L17 8h3v11H4V8Z" />
              <circle cx="12" cy="13" r="3.2" />
            </svg>
            搜同款
          </button>
          <div class="gb-search__hotwords">
            <button
              v-for="word in hotWords"
              :key="word"
              type="button"
              class="gb-search__hotword"
              @click="onHotWord(word)"
            >
              {{ word }}
            </button>
          </div>
        </div>

        <button type="button" class="gb-coupon-entry" @click="goLogin">
          <span class="gb-coupon-entry__copy">
            <span class="gb-coupon-entry__tag">新人专享</span>
            <strong>满20减5</strong>
            <small>领券中心 ›</small>
          </span>
          <span class="gb-coupon-entry__gift" aria-hidden="true">
            <span class="gb-coupon-entry__gift-top" />
            <span class="gb-coupon-entry__gift-coin">¥</span>
          </span>
        </button>
      </div>
    </header>

    <!-- 频道导航 -->
    <nav class="gb-channels" aria-label="频道导航">
      <div class="gb-container gb-channels__inner">
        <button
          v-for="channel in channels"
          :key="channel.label"
          type="button"
          class="gb-channel"
          @click="goChannel(channel)"
        >
          <span class="gb-channel__mark" :style="{ background: channel.color }" />
          <strong :class="{ 'gb-channel__emphasis': channel.emphasis }">{{ channel.label }}</strong>
        </button>
      </div>
    </nav>

    <!-- 主体三栏 -->
    <main class="gb-main">
      <div class="gb-container gb-main__grid">
        <!-- 左侧分类与人气榜 -->
        <aside class="gb-sidebar" aria-label="商品分类与热销榜">
          <div class="gb-sidebar__panel">
            <div class="gb-sidebar__head">
              <span class="gb-sidebar__coupon">惠</span>
              <span>新客首单立减<br /><em>零食尝鲜 9.9 元起</em></span>
            </div>
            <ul class="gb-sidebar__list">
              <li v-for="(cat, index) in sideCategories" :key="cat.label">
                <button type="button" class="gb-sidebar__item" @click="goCategory(cat.categoryId)">
                  <span class="gb-sidebar__icon">{{ index + 1 }}</span>
                  <span>{{ cat.label }}</span>
                  <i class="gb-caret gb-caret--right" />
                </button>
              </li>
            </ul>
          </div>

          <div class="gb-ranking">
            <div class="gb-ranking__head">
              <strong>锅巴人气榜</strong>
              <span>TOP 5</span>
            </div>
            <ol class="gb-ranking__list">
              <li v-for="(item, index) in rankingItems" :key="item.name">
                <button type="button" class="gb-ranking__item" @click="goCategory(item.categoryId)">
                  <span class="gb-ranking__no" :class="{ 'gb-ranking__no--top': index < 3 }">{{ index + 1 }}</span>
                  <span class="gb-ranking__name">{{ item.name }}</span>
                  <span class="gb-ranking__price">¥{{ item.price }}</span>
                </button>
              </li>
            </ol>
          </div>

          <button type="button" class="gb-sidebar__promo" @click="goLogin">
            <strong>领券再下单</strong>
            <span>全场满 39 元包邮</span>
            <em>去领券 ›</em>
          </button>
        </aside>

        <!-- 中间内容 -->
        <div class="gb-content">
          <!-- 主横幅 + 锅巴补贴 -->
          <section class="gb-hero" aria-label="活动推荐">
            <button type="button" class="gb-hero__banner" @click="goCategory('1001')">
              <span class="gb-hero__badge"><i class="gb-dot" />限时特惠</span>
              <span class="gb-hero__title">锅巴尝鲜<br />零食礼盒</span>
              <span class="gb-hero__sub">香脆锅巴 · 满减到手</span>
              <span class="gb-hero__box" aria-hidden="true">
                <span class="gb-hero__box-label">9.9元<br /><small>尝鲜礼盒</small></span>
                <span class="gb-hero__box-ribbon" />
              </span>
            </button>

            <div class="gb-subsidy">
              <div class="gb-subsidy__head">
                <strong>锅巴补贴</strong>
                <span class="gb-subsidy__sep">·</span>
                <span>买贵必赔</span>
                <span class="gb-subsidy__flag">补</span>
              </div>
              <div class="gb-subsidy__items">
                <button
                  v-for="item in subsidyItems"
                  :key="`${item.brand}-${item.price}`"
                  type="button"
                  class="gb-subsidy__item"
                  @click="goCategory('1001')"
                >
                  <span class="gb-subsidy__pic" :class="`gb-subsidy__pic--${item.theme}`" aria-hidden="true">
                    <span class="gb-subsidy__shape" />
                    <span class="gb-subsidy__brand">{{ item.brand }}</span>
                  </span>
                  <span class="gb-price-tag">¥{{ item.price }}</span>
                </button>
              </div>
            </div>
          </section>

          <!-- 四宫格特色频道 -->
          <section class="gb-features" aria-label="特色频道">
            <div
              v-for="feature in featureCards"
              :key="feature.title"
              class="gb-feature"
              role="button"
              tabindex="0"
              @click="goCategory(feature.categoryId)"
              @keydown.enter="goCategory(feature.categoryId)"
            >
              <div class="gb-feature__head">
                <span>{{ feature.title }}</span>
                <span v-if="feature.badge" class="gb-feature__badge">{{ feature.badge }}</span>
              </div>
              <div class="gb-feature__body">
                <span class="gb-feature__pic" :class="`gb-feature__pic--${feature.theme}`" aria-hidden="true">
                  <span class="gb-feature__figure" />
                  <span v-if="feature.caption" class="gb-feature__caption">{{ feature.caption }}</span>
                </span>
                <span class="gb-price-tag">{{ feature.price }}</span>
              </div>
            </div>
          </section>

          <!-- 快捷频道标签 -->
          <div class="gb-quicknav">
            <button
              v-for="tag in quickTags"
              :key="tag.label"
              type="button"
              class="gb-quicknav__item"
              :class="{ 'gb-quicknav__item--active': activeQuickTag === tag.label }"
              @click="activeQuickTag = tag.label"
            >
              <span class="gb-quicknav__mark" :style="{ background: tag.color }" />
              {{ tag.label }}
            </button>
            <button type="button" class="gb-quicknav__refresh" title="换一换" @click="rotateShowcase">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
                <path d="M20 11a8 8 0 1 0-2.3 5.7" />
                <path d="M20 5v6h-6" />
              </svg>
              换一换
            </button>
          </div>

          <!-- 猜你喜欢 -->
          <section class="gb-recommend" aria-labelledby="gb-recommend-title">
            <div class="gb-recommend__head">
              <h2 id="gb-recommend-title">猜你喜欢</h2>
              <span>锅巴好物 · 每日更新</span>
            </div>

            <div v-if="loading" class="gb-recommend__grid" aria-label="推荐商品加载中">
              <div v-for="n in 6" :key="n" class="gb-goods gb-goods--skeleton" aria-hidden="true">
                <div class="gb-goods__pic gb-goods__pic--skeleton" />
                <div class="gb-goods__line" />
                <div class="gb-goods__line gb-goods__line--short" />
              </div>
            </div>

            <template v-else>
              <div class="gb-recommend__grid">
                <button
                  v-for="card in orderedShowcase"
                  :key="card.title"
                  type="button"
                  class="gb-goods"
                  @click="goCategory(card.categoryId)"
                >
                  <span class="gb-goods__pic" :class="`gb-goods__pic--${card.theme}`">
                    <span v-if="card.corner" class="gb-goods__corner">{{ card.corner }}</span>
                    <span class="gb-goods__headline">{{ card.headline }}</span>
                    <span v-if="card.sub" class="gb-goods__sub">{{ card.sub }}</span>
                    <span class="gb-goods__art" aria-hidden="true" />
                  </span>
                  <span class="gb-goods__info">
                    <span class="gb-goods__title">{{ card.title }}</span>
                    <span class="gb-goods__price"><em>¥</em>{{ card.price }}<small>{{ card.sales }}</small></span>
                  </span>
                </button>
              </div>

              <div v-if="recommendItems.length" class="gb-recommend__grid gb-recommend__grid--more">
                <button
                  v-for="item in recommendItems"
                  :key="item.spuId"
                  type="button"
                  class="gb-goods gb-goods--plain"
                  @click="goProduct(item.spuId)"
                >
                  <span class="gb-goods__pic gb-goods__pic--plain">
                    <span class="gb-goods__placeholder">{{ item.title.slice(0, 2) }}</span>
                  </span>
                  <span class="gb-goods__info">
                    <span class="gb-goods__title">{{ item.title }}</span>
                    <span class="gb-goods__price"><em>¥</em>{{ item.displayPrice }}</span>
                  </span>
                </button>
              </div>
            </template>
          </section>
        </div>

        <!-- 右侧用户与服务面板 -->
        <aside class="gb-userpanel" aria-label="用户中心">
          <div class="gb-userpanel__card">
            <div class="gb-userpanel__profile">
              <span class="gb-userpanel__avatar" aria-hidden="true">锅</span>
              <div class="gb-userpanel__greeting">
                <span>欢迎光临 <small>锅巴商城</small></span>
                <strong>登录享更多精彩</strong>
                <p>同步购物车，享新人专享价</p>
              </div>
            </div>
            <button type="button" class="gb-userpanel__login" @click="goLogin">立即登录</button>
            <div class="gb-userpanel__shortcuts">
              <button
                v-for="shortcut in userShortcuts"
                :key="shortcut.label"
                type="button"
                @click="goUserShortcut(shortcut.name)"
              >
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" aria-hidden="true">
                  <path :d="shortcut.path" />
                </svg>
                <span>{{ shortcut.label }}</span>
              </button>
            </div>
            <div class="gb-userpanel__coin">
              <div class="gb-userpanel__coin-copy">
                <strong>锅巴积分抵钱用</strong>
                <span>100积分=1元</span>
                <button type="button" @click="goLogin">立即领取</button>
              </div>
              <span class="gb-userpanel__coin-icon" aria-hidden="true">¥</span>
            </div>
          </div>

          <div class="gb-notice">
            <div class="gb-notice__head">
              <strong>商城公告</strong>
              <span>更多 ›</span>
            </div>
            <ul class="gb-notice__list">
              <li v-for="notice in notices" :key="notice">
                <button type="button" @click="goLogin">{{ notice }}</button>
              </li>
            </ul>
          </div>

          <div class="gb-service">
            <div class="gb-service__head">服务保障</div>
            <div class="gb-service__list">
              <div v-for="item in serviceGuarantees" :key="item.title" class="gb-service__item">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" aria-hidden="true">
                  <path :d="item.path" />
                </svg>
                <span>
                  <strong>{{ item.title }}</strong>
                  <small>{{ item.desc }}</small>
                </span>
              </div>
            </div>
          </div>
        </aside>
      </div>
    </main>

    <!-- 右侧悬浮工具栏 -->
    <aside class="gb-dock" aria-label="快捷工具">
      <button
        v-for="dock in dockItems"
        :key="dock.label"
        type="button"
        class="gb-dock__item"
        @click="goDock(dock.name)"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
          <path :d="dock.path" />
        </svg>
        <span>{{ dock.label }}</span>
      </button>
    </aside>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchHome } from '@/api/product'
import type { HomeCategoryNode, HomeRecommendItem } from '@/types'

/** P-01 首页：锅巴商城 PC 风格布局，保留 INF-04 首页接口调用与 P-02 / P-03 / P-05 路由跳转。
 * 分类与推荐数据仍走既有 mock，待 03-03 字段定稿后替换为真实出参。 */

type RouteName = 'P-02' | 'P-04' | 'P-05' | 'P-08' | 'P-09'

interface TopLink {
  label: string
  name: RouteName
  caret?: boolean
}

interface Channel {
  label: string
  color: string
  emphasis?: boolean
  categoryId?: string
}

interface SideCategory {
  label: string
  categoryId: string
}

interface SubsidyItem {
  brand: string
  price: string
  theme: string
}

interface FeatureCard {
  title: string
  badge?: string
  price: string
  caption?: string
  theme: string
  categoryId: string
}

interface QuickTag {
  label: string
  color: string
}

interface ShowcaseCard {
  title: string
  headline: string
  sub?: string
  corner?: string
  price: string
  sales: string
  theme: string
  categoryId: string
}

interface ShortcutItem {
  label: string
  name: RouteName
  path: string
}

const MOCK_CATEGORIES: HomeCategoryNode[] = [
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
      { categoryId: '100201', name: '瓜子' },
      { categoryId: '100202', name: '每日坚果' },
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
  {
    categoryId: '1004',
    name: '粮油调味',
    children: [
      { categoryId: '100401', name: '食用油' },
      { categoryId: '100402', name: '调味品' },
    ],
  },
]

const MOCK_RECOMMEND_PRODUCTS: HomeRecommendItem[] = [
  { spuId: '2001', title: '锅巴原味 108g', displayPrice: '9.90', imageUrl: '/img/1/sku/2001/main.jpg' },
  { spuId: '2002', title: '锅巴麻辣味 108g', displayPrice: '12.90', imageUrl: '/img/1/sku/2002/main.jpg' },
  { spuId: '2003', title: '香脆薯片 100g', displayPrice: '8.90', imageUrl: '/img/1/sku/2003/main.webp' },
  { spuId: '2004', title: '每日坚果 30g×7', displayPrice: '39.90', imageUrl: '/img/1/sku/2004/main.webp' },
]

const topLinks: TopLink[] = [
  { label: '已买到的商品', name: 'P-08' },
  { label: '我的锅巴', name: 'P-09', caret: true },
  { label: '购物车', name: 'P-04', caret: true },
  { label: '收藏夹', name: 'P-09', caret: true },
  { label: '免费开店', name: 'P-05', caret: true },
  { label: '商家中心', name: 'P-05', caret: true },
  { label: '帮助中心', name: 'P-05', caret: true },
]

const channels: Channel[] = [
  { label: '锅巴自营', color: '#e8552d', emphasis: true, categoryId: '1001' },
  { label: '锅巴直播', color: '#f5a524', emphasis: true, categoryId: '1002' },
  { label: '企业采购', color: '#e8552d', categoryId: '1003' },
  { label: '限时秒杀', color: '#d93026', emphasis: true, categoryId: '1004' },
  { label: '锅巴超市', color: '#e8552d', categoryId: '1001' },
  { label: '锅巴补贴', color: '#f5a524', emphasis: true, categoryId: '1002' },
  { label: '领券中心', color: '#e8552d', emphasis: true, categoryId: '1003' },
  { label: '零食狂欢季', color: '#d93026', emphasis: true, categoryId: '1004' },
  { label: '全部频道', color: '#b8bcc4', categoryId: '1001' },
]

const sideCategories: SideCategory[] = [
  { label: '锅巴 / 米饼 / 糯米酥', categoryId: '1001' },
  { label: '薯片 / 膨化 / 脆片', categoryId: '1001' },
  { label: '坚果 / 炒货 / 果干', categoryId: '1002' },
  { label: '辣条 / 豆干 / 卤味', categoryId: '1001' },
  { label: '饼干 / 糕点 / 面包', categoryId: '1002' },
  { label: '饮料 / 冲调 / 茶饮', categoryId: '1003' },
  { label: '方便速食 / 自热食品', categoryId: '1003' },
  { label: '粮油 / 调味 / 酱料', categoryId: '1004' },
  { label: '零食礼盒 / 伴手礼', categoryId: '1004' },
]

const rankingItems = [
  { name: '原味手工锅巴', price: '9.90', categoryId: '1001' },
  { name: '麻辣味锅巴', price: '12.90', categoryId: '1001' },
  { name: '每日坚果 7 日装', price: '39.90', categoryId: '1002' },
  { name: '香脆薯片桶装', price: '8.90', categoryId: '1001' },
  { name: '混合零食大礼包', price: '29.90', categoryId: '1004' },
]

const subsidyItems: SubsidyItem[] = [
  { brand: '锅巴礼盒', price: '39.90', theme: 'rice' },
  { brand: '每日坚果', price: '59.90', theme: 'nut' },
  { brand: '薯片组合', price: '29.90', theme: 'chip' },
]

const featureCards: FeatureCard[] = [
  {
    title: '领券中心',
    price: '¥20',
    caption: '精选好券',
    theme: 'coupon',
    categoryId: '1001',
  },
  {
    title: '锅巴直播',
    badge: '直播',
    price: '产地直发',
    caption: '工厂直供',
    theme: 'live',
    categoryId: '1002',
  },
  {
    title: '厂家直供',
    badge: '补贴',
    price: '¥39.9',
    caption: '买贵必赔',
    theme: 'subsidy',
    categoryId: '1003',
  },
  {
    title: '限时秒杀',
    badge: '秒杀',
    price: '¥9.9',
    caption: '整点开抢',
    theme: 'flash',
    categoryId: '1004',
  },
]

const quickTags: QuickTag[] = [
  { label: '锅巴米饼', color: '#e8552d' },
  { label: '香脆薯片', color: '#f5a524' },
  { label: '坚果炒货', color: '#e8552d' },
  { label: '辣条卤味', color: '#d93026' },
  { label: '饼干糕点', color: '#f5a524' },
  { label: '饮料冲调', color: '#e8552d' },
  { label: '粮油调味', color: '#f5a524' },
  { label: '零食礼盒', color: '#d93026' },
]

const showcaseCards: ShowcaseCard[] = [
  {
    title: '手工锅巴 原味麻辣双拼 108g×2 袋',
    headline: '手工锅巴\n香脆不腻',
    corner: '官方立减',
    price: '19.90',
    sales: '2万+人付款',
    theme: 'golden',
    categoryId: '1001',
  },
  {
    title: '每日坚果 30g×7 独立小包装',
    headline: '每日坚果\n7天新鲜装',
    sub: '低温烘焙 · 原味无添加',
    price: '39.90',
    sales: '1.5万+人付款',
    theme: 'nut',
    categoryId: '1002',
  },
  {
    title: '香脆薯片 大包装 100g×3 桶',
    headline: '香脆薯片\n3桶囤货装',
    sub: '番茄 / 原味 / 黄瓜',
    price: '24.90',
    sales: '3万+人付款',
    theme: 'chip',
    categoryId: '1001',
  },
  {
    title: '麻辣味锅巴 办公室解馋小零食',
    headline: '麻辣鲜香\n越嚼越香',
    sub: '独立小袋 · 方便携带',
    price: '16.80',
    sales: '8000+人付款',
    theme: 'chili',
    categoryId: '1001',
  },
  {
    title: '零食大礼包 20 包混合装',
    headline: '零食大礼包\n20包混装',
    sub: '送礼自享都合适',
    price: '59.90',
    sales: '5万+人付款',
    theme: 'gift',
    categoryId: '1004',
  },
  {
    title: '甄选坚果炒货礼盒 伴手礼',
    headline: '甄选坚果\n精美礼盒',
    corner: '官方正品',
    price: '49.90',
    sales: '10万+人付款',
    theme: 'cream',
    categoryId: '1002',
  },
]

const notices = [
  '新客首单立减 5 元，领券即享',
  '全场满 39 元包邮，48 小时内发货',
  '锅巴工厂直供，破损包赔',
]

const serviceGuarantees = [
  { title: '正品保障', desc: '源头直采', path: 'M12 2 4 5v6c0 5 3.4 9.3 8 11 4.6-1.7 8-6 8-11V5l-8-3ZM9 12l2 2 4-4' },
  { title: '极速发货', desc: '48h 内发出', path: 'M3 7h11v10H3V7ZM14 10h4l3 3v4h-7v-7ZM7 20h.01M18 20h.01' },
  { title: '无忧售后', desc: '7 天无理由', path: 'M20 11a8 8 0 1 0-2.3 5.7M20 5v6h-6' },
  { title: '专属客服', desc: '全天在线', path: 'M4 12a8 8 0 0 1 16 0v6a2 2 0 0 1-2 2h-2v-6h3M4 12v6a2 2 0 0 0 2 2h2v-6H5' },
]

const userShortcuts: ShortcutItem[] = [
  { label: '已买到的', name: 'P-08', path: 'M5 4h14v16H5zM8 8h8M8 12h8M8 16h5' },
  { label: '收藏夹', name: 'P-09', path: 'm12 3 2.8 5.7 6.2.9-4.5 4.4 1.1 6.2L12 17.3 6.4 20.2l1.1-6.2L3 9.6l6.2-.9L12 3Z' },
  { label: '买过的店', name: 'P-09', path: 'M4 8h16l-1.2 11H5.2L4 8ZM9 8V6a3 3 0 0 1 6 0v2' },
  { label: '足迹', name: 'P-09', path: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18ZM12 7v5l3 2' },
]

const dockItems: ShortcutItem[] = [
  { label: '消息', name: 'P-09', path: 'M4 5h16v11H9l-5 4V5Z' },
  { label: '购物车', name: 'P-04', path: 'M3 5h2l2.2 10h10.4L20 8H6M9 20h.01M17 20h.01' },
  { label: '收藏', name: 'P-09', path: 'm12 3 2.8 5.7 6.2.9-4.5 4.4 1.1 6.2L12 17.3 6.4 20.2l1.1-6.2L3 9.6l6.2-.9L12 3Z' },
  { label: '官方客服', name: 'P-05', path: 'M4 12a8 8 0 0 1 16 0v6a2 2 0 0 1-2 2h-2v-6h3M4 12v6a2 2 0 0 0 2 2h2v-6H5' },
  { label: '反馈', name: 'P-05', path: 'M4 4h16v12H9l-5 4V4ZM8 9h8M8 12h5' },
]

const scopes = ['商品', '店铺', '品牌'] as const
const hotWords = [
  '原味锅巴',
  '麻辣锅巴',
  '香脆薯片',
  '每日坚果',
  '坚果礼盒',
  '办公室零食',
  '零食狂欢季',
] as const

const router = useRouter()
const keyword = ref('')
const searchScope = ref<string>(scopes[0])
const activeQuickTag = ref(quickTags[0]?.label ?? '')
const showcaseOffset = ref(0)
const loading = ref(true)
const categories = ref<HomeCategoryNode[]>([])
const recommendItems = ref<HomeRecommendItem[]>([])

const searchPlaceholder = computed(() =>
  searchScope.value === '商品' ? '锅巴 麻辣味 零食大礼包' : `搜索${searchScope.value}`,
)
const orderedShowcase = computed(() => {
  const offset = showcaseOffset.value % showcaseCards.length
  return [...showcaseCards.slice(offset), ...showcaseCards.slice(0, offset)]
})

async function loadHome(): Promise<void> {
  loading.value = true
  try {
    await fetchHome()
  } catch {
    // 接口未就绪时降级为本地展示数据，不打断首页浏览。
  } finally {
    categories.value = MOCK_CATEGORIES
    recommendItems.value = MOCK_RECOMMEND_PRODUCTS
    loading.value = false
  }
}
onMounted(loadHome)

function switchScope(): void {
  const index = scopes.indexOf(searchScope.value as (typeof scopes)[number])
  searchScope.value = scopes[(index + 1) % scopes.length] ?? scopes[0]
}

function doSearch(value: string): void {
  const trimmed = value.trim()
  if (!trimmed) return
  router.push({ name: 'P-02', query: { keyword: trimmed } })
}

function onSearchSubmit(): void {
  doSearch(keyword.value)
}

function onHotWord(word: string): void {
  keyword.value = word
  doSearch(word)
}

function onSameStyle(): void {
  doSearch(keyword.value || '搜同款')
}

function goCategory(categoryId: string): void {
  router.push({ name: 'P-02', query: { categoryId } })
}

function goChannel(channel: Channel): void {
  goCategory(channel.categoryId ?? categories.value[0]?.categoryId ?? '1001')
}

function goProduct(spuId: string): void {
  router.push({ name: 'P-03', query: { spuId } })
}

function goLogin(): void {
  router.push({ name: 'P-05' })
}

function goUserShortcut(name: RouteName): void {
  router.push({ name })
}

function goDock(name: RouteName): void {
  router.push({ name })
}

function rotateShowcase(): void {
  showcaseOffset.value = (showcaseOffset.value + 1) % showcaseCards.length
}
</script>

<style scoped lang="scss">
/* 统一使用全站锅巴橙主色：#e8552d / 促销红 #d93026 / 暖金 #f5a524 */
.gb-page {
  min-height: 100vh;
  padding-bottom: 40px;
  background: #f7f8fa;
  color: #1f2329;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', 'Helvetica Neue', sans-serif;
  font-size: 12px;
}

.gb-container {
  width: 100%;
  max-width: 1360px;
  margin: 0 auto;
  padding: 0 16px;
}

.gb-caret {
  display: inline-block;
  width: 0;
  height: 0;
  margin-left: 4px;
  vertical-align: middle;
  border-top: 4px solid currentColor;
  border-right: 4px solid transparent;
  border-left: 4px solid transparent;
  opacity: 0.65;

  &--right {
    border-top: 3.5px solid transparent;
    border-bottom: 3.5px solid transparent;
    border-left: 4px solid currentColor;
    border-right: 0;
  }
}

/* 顶部灰条 */
.gb-topbar {
  height: 32px;
  background: #fff;
  border-bottom: 1px solid #e5e6eb;
  color: #6b7280;

  &__inner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    height: 32px;
    gap: 12px;
  }

  &__group {
    display: flex;
    align-items: center;
    gap: 12px;
    white-space: nowrap;
  }

  &__item {
    display: inline-flex;
    align-items: center;
    color: #6b7280;
    text-decoration: none;
    cursor: pointer;

    &:hover {
      color: #e8552d;
    }
  }

  &__login {
    color: #e8552d;
  }

  &__region {
    color: #1f2329;
  }

  &__divider {
    width: 1px;
    height: 12px;
    background: #e5e6eb;
  }
}

/* 头部品牌与搜索 */
.gb-header {
  background: #fff;

  &__inner {
    display: flex;
    align-items: center;
    gap: 28px;
    padding-top: 18px;
    padding-bottom: 12px;
  }
}

.gb-logo {
  display: flex;
  flex: 0 0 auto;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 150px;
  text-decoration: none;

  &__cn {
    color: #e8552d;
    font-size: 28px;
    font-weight: 800;
    line-height: 1.15;
    letter-spacing: 1px;
  }

  &__en {
    margin-top: 2px;
    color: #e8552d;
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 1.5px;
  }
}

.gb-search {
  position: relative;
  flex: 1 1 auto;
  min-width: 0;
  max-width: 720px;

  &__form {
    display: flex;
    align-items: center;
    width: calc(100% - 96px);
    height: 38px;
    border: 2px solid #e8552d;
    border-radius: 20px;
    background: #fff;
    overflow: hidden;
  }

  &__scope {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: center;
    height: 100%;
    padding: 0 14px;
    border: 0;
    background: #fff;
    color: #1f2329;
    font-size: 12px;
    cursor: pointer;
  }

  &__input {
    flex: 1 1 auto;
    min-width: 0;
    height: 100%;
    padding: 0 6px;
    border: 0;
    outline: none;
    color: #1f2329;
    font-size: 13px;

    &::placeholder {
      color: #b8bcc4;
    }
  }

  &__submit {
    flex: 0 0 auto;
    width: 74px;
    height: 100%;
    border: 0;
    border-radius: 0 18px 18px 0;
    background: #e8552d;
    color: #fff;
    font-size: 15px;
    font-weight: 700;
    letter-spacing: 2px;
    cursor: pointer;

    &:hover {
      background: #c8431f;
    }
  }

  &__camera {
    position: absolute;
    top: 0;
    right: 0;
    display: inline-flex;
    align-items: center;
    gap: 4px;
    height: 38px;
    padding: 0 12px;
    border: 1px solid #f5c9b8;
    border-radius: 20px;
    background: #fff5f1;
    color: #e8552d;
    font-size: 12px;
    cursor: pointer;

    svg {
      width: 16px;
      height: 16px;
    }
  }

  &__hotwords {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 12px;
    margin-top: 6px;
    padding-left: 10px;
  }

  &__hotword {
    padding: 0;
    border: 0;
    background: transparent;
    color: #6b7280;
    font-size: 12px;
    cursor: pointer;

    &:first-child,
    &:hover {
      color: #e8552d;
    }
  }
}

.gb-coupon-entry {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 10px;
  padding: 6px 10px;
  border: 0;
  border-radius: 10px;
  background: linear-gradient(120deg, #fff5f1, #ffeadf);
  text-align: left;
  cursor: pointer;

  &__copy {
    display: flex;
    flex-direction: column;
    gap: 1px;
  }

  &__tag {
    align-self: flex-start;
    padding: 1px 5px;
    border-radius: 3px;
    background: #e8552d;
    color: #fff;
    font-size: 10px;
  }

  strong {
    color: #c8431f;
    font-size: 15px;
    line-height: 1.25;
  }

  small {
    color: #a65a3c;
    font-size: 11px;
  }

  &__gift {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 46px;
    height: 46px;
    border-radius: 12px;
    background: linear-gradient(180deg, #f5824a, #d93026);
    box-shadow: 0 4px 10px rgba(217, 48, 38, 0.22);
  }

  &__gift-top {
    position: absolute;
    top: 10px;
    width: 28px;
    height: 9px;
    border-radius: 4px;
    background: #ffd77a;
  }

  &__gift-coin {
    margin-top: 8px;
    color: #fff3c4;
    font-size: 20px;
    font-weight: 800;
  }
}

/* 频道导航 */
.gb-channels {
  background: #fff;

  &__inner {
    display: flex;
    align-items: center;
    gap: 28px;
    height: 40px;
    overflow-x: auto;
    scrollbar-width: none;

    &::-webkit-scrollbar {
      display: none;
    }
  }
}

.gb-channel {
  display: inline-flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 6px;
  padding: 0;
  border: 0;
  background: transparent;
  color: #1f2329;
  font-size: 13px;
  cursor: pointer;

  &:hover strong {
    color: #e8552d;
  }

  &__mark {
    width: 8px;
    height: 8px;
    border-radius: 50%;
  }

  &__emphasis {
    color: #e8552d;
    font-weight: 700;
  }
}

/* 主体三栏 */
.gb-main {
  margin-top: 10px;

  &__grid {
    display: grid;
    grid-template-columns: 210px minmax(0, 1fr) 244px;
    gap: 10px;
    align-items: stretch;
  }
}

/* 左侧分类与榜单 */
.gb-sidebar {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;

  &__panel {
    padding: 10px 0;
    border-radius: 12px;
    background: #fff;
  }

  &__head {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 6px 12px 12px;
    color: #e8552d;
    font-size: 12px;
    line-height: 1.45;
    font-weight: 600;

    em {
      font-style: normal;
      font-weight: 400;
    }
  }

  &__coupon {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: center;
    width: 22px;
    height: 22px;
    border-radius: 6px;
    background: #e8552d;
    color: #fff;
    font-size: 12px;
    font-weight: 700;
  }

  &__list {
    margin: 0;
    padding: 0;
    list-style: none;
  }

  &__item {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
    height: 34px;
    padding: 0 12px;
    border: 0;
    background: transparent;
    color: #1f2329;
    font-size: 11px;
    text-align: left;
    white-space: nowrap;
    cursor: pointer;

    &:hover {
      background: #fff5f1;
      color: #e8552d;
    }
  }

  &__icon {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: center;
    width: 15px;
    height: 15px;
    border-radius: 4px;
    background: #e8552d;
    color: #fff;
    font-size: 9px;
    font-weight: 700;
  }

  &__promo {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 2px;
    padding: 12px;
    border: 0;
    border-radius: 12px;
    background: linear-gradient(125deg, #e8552d, #f5824a);
    color: #fff;
    text-align: left;
    cursor: pointer;

    strong {
      font-size: 14px;
      font-weight: 800;
    }

    span {
      font-size: 11px;
      opacity: 0.92;
    }

    em {
      margin-top: 4px;
      padding: 2px 8px;
      border-radius: 10px;
      background: rgba(255, 255, 255, 0.22);
      font-size: 10px;
      font-style: normal;
    }
  }

  .gb-caret--right {
    display: none;
  }
}

.gb-ranking {
  display: flex;
  flex: 1 1 auto;
  flex-direction: column;
  padding: 12px;
  border-radius: 12px;
  background: #fff;

  &__head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    padding-bottom: 8px;
    border-bottom: 1px solid #f0f1f3;

    strong {
      color: #1f2329;
      font-size: 13px;
      font-weight: 700;
    }

    span {
      color: #e8552d;
      font-size: 10px;
      font-weight: 700;
    }
  }

  &__list {
    display: flex;
    flex: 1 1 auto;
    flex-direction: column;
    justify-content: space-around;
    margin: 0;
    padding: 4px 0 0;
    list-style: none;
  }

  &__item {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
    padding: 6px 0;
    border: 0;
    background: transparent;
    text-align: left;
    cursor: pointer;

    &:hover .gb-ranking__name {
      color: #e8552d;
    }
  }

  &__no {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: center;
    width: 18px;
    height: 18px;
    border-radius: 5px;
    background: #f0f1f3;
    color: #6b7280;
    font-size: 10px;
    font-weight: 700;

    &--top {
      background: #fff5f1;
      color: #e8552d;
    }
  }

  &__name {
    min-width: 0;
    overflow: hidden;
    color: #1f2329;
    font-size: 11px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__price {
    margin-left: auto;
    color: #d93026;
    font-size: 11px;
    font-weight: 700;
    white-space: nowrap;
  }
}

.gb-content {
  min-width: 0;
}

/* 主横幅 + 锅巴补贴 */
.gb-hero {
  display: grid;
  grid-template-columns: minmax(0, 0.95fr) minmax(0, 1.45fr);
  gap: 10px;
  min-height: 194px;
}

.gb-hero__banner {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  padding: 16px 18px;
  border: 0;
  border-radius: 12px;
  background: linear-gradient(125deg, #fff3e0 0%, #ffd9a8 55%, #f7b56c 100%);
  overflow: hidden;
  text-align: left;
  cursor: pointer;

  &:hover .gb-hero__box {
    transform: translateY(-3px) rotate(-4deg);
  }
}

.gb-hero__badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 8px;
  border-radius: 10px;
  background: #e8552d;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
}

.gb-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #ffd77a;
}

.gb-hero__title {
  margin-top: 10px;
  color: #a83816;
  font-size: 26px;
  font-weight: 800;
  line-height: 1.2;
  letter-spacing: 1px;
}

.gb-hero__sub {
  margin-top: 8px;
  color: #9c5a2e;
  font-size: 11px;
}

.gb-hero__box {
  position: absolute;
  right: 14px;
  bottom: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 94px;
  height: 94px;
  border-radius: 18px;
  background: linear-gradient(145deg, #f5824a, #d93026);
  box-shadow: 0 10px 20px rgba(217, 48, 38, 0.25);
  transform: rotate(-4deg);
  transition: transform 0.2s ease;
}

.gb-hero__box-label {
  color: #fff5d6;
  font-size: 20px;
  font-weight: 800;
  line-height: 1.1;
  text-align: center;

  small {
    font-size: 10px;
    font-weight: 500;
  }
}

.gb-hero__box-ribbon {
  position: absolute;
  top: 0;
  left: 50%;
  width: 24px;
  height: 100%;
  background: rgba(255, 224, 130, 0.3);
  transform: translateX(-50%);
}

.gb-subsidy {
  padding: 12px 14px;
  border-radius: 12px;
  background: #fff;

  &__head {
    display: flex;
    align-items: center;
    gap: 5px;
    color: #1f2329;
    font-size: 14px;

    strong {
      color: #e8552d;
      font-size: 15px;
    }
  }

  &__sep {
    color: #c9cdd4;
  }

  &__flag {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 15px;
    height: 15px;
    border-radius: 3px;
    background: #e8552d;
    color: #fff;
    font-size: 10px;
    font-weight: 700;
  }

  &__items {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
    margin-top: 10px;
  }

  &__item {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
    padding: 0;
    border: 0;
    background: transparent;
    cursor: pointer;
  }

  &__pic {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 100%;
    height: 112px;
    border-radius: 8px;
    overflow: hidden;

    &--rice {
      background: linear-gradient(150deg, #fff6e8, #f7dfb8);
    }

    &--nut {
      background: linear-gradient(150deg, #fff1e4, #f5d2ad);
    }

    &--chip {
      background: linear-gradient(150deg, #ffede0, #f2c79c);
    }
  }

  &__shape {
    position: absolute;
    width: 72%;
    height: 48%;
    border-radius: 14px;
    background: rgba(255, 255, 255, 0.78);
    box-shadow: 0 8px 14px rgba(168, 92, 42, 0.12);

    .gb-subsidy__pic--nut & {
      height: 36%;
      border-radius: 30px 14px 20px 14px;
      transform: rotate(-10deg);
      background: linear-gradient(120deg, #e8552d, #f5a524);
    }

    .gb-subsidy__pic--chip & {
      width: 56%;
      height: 62%;
      border-radius: 18px 18px 8px 8px;
      background: linear-gradient(180deg, #fffaf3, #efd1ab);
    }
  }

  &__brand {
    position: relative;
    z-index: 1;
    color: #9c5a2e;
    font-size: 15px;
    font-weight: 800;
    letter-spacing: 1px;

    .gb-subsidy__pic--nut & {
      color: #fff;
    }
  }
}

.gb-price-tag {
  align-self: center;
  display: inline-block;
  padding: 1px 7px;
  border-radius: 4px;
  background: #e8552d;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  line-height: 1.5;
  white-space: nowrap;
}

/* 四宫格特色频道 */
.gb-features {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  margin-top: 10px;
}

.gb-feature {
  padding: 10px 12px;
  border-radius: 12px;
  background: #fff;
  cursor: pointer;
  transition: box-shadow 0.2s ease, transform 0.2s ease;

  &:hover {
    box-shadow: 0 6px 18px rgba(0, 0, 0, 0.06);
    transform: translateY(-2px);
  }

  &__head {
    display: flex;
    align-items: center;
    gap: 5px;
    color: #1f2329;
    font-size: 13px;
    font-weight: 700;
  }

  &__badge {
    padding: 0 4px;
    border-radius: 3px;
    background: #e8552d;
    color: #fff;
    font-size: 9px;
    font-weight: 500;
    line-height: 15px;
  }

  &__body {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 6px;
    margin-top: 8px;
  }

  &__pic {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 100%;
    height: 82px;
    border-radius: 8px;
    overflow: hidden;

    &--coupon {
      background: linear-gradient(140deg, #f8f9fb, #e9ecf1);
    }

    &--live {
      background: linear-gradient(140deg, #fff1e2, #f5d2ad);
    }

    &--subsidy {
      background: linear-gradient(140deg, #fbead9, #ecc197);
    }

    &--flash {
      background: linear-gradient(140deg, #fff5f1, #fbdccd);
    }
  }

  &__figure {
    position: absolute;
    width: 54%;
    height: 56%;
    border-radius: 10px;
    background: rgba(255, 255, 255, 0.85);
    box-shadow: 0 5px 12px rgba(168, 92, 42, 0.12);

    .gb-feature__pic--subsidy & {
      height: 72%;
      border-radius: 6px 6px 10px 10px;
      background: linear-gradient(180deg, #fffaf3, #e8bc8f);
    }

    .gb-feature__pic--live & {
      border-radius: 50% 50% 40% 40%;
      background: linear-gradient(145deg, #fff7e8, #e2ab75);
    }

    .gb-feature__pic--flash & {
      width: 64%;
      height: 30%;
      border-radius: 16px;
    }
  }

  &__caption {
    position: relative;
    z-index: 1;
    color: #9c5a2e;
    font-size: 11px;
    font-weight: 600;
  }
}

/* 快捷频道标签 */
.gb-quicknav {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-top: 14px;
  padding: 0 14px;
  height: 42px;
  border-radius: 12px;
  background: #fff;
  overflow-x: auto;
  scrollbar-width: none;

  &::-webkit-scrollbar {
    display: none;
  }

  &__item {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    gap: 6px;
    padding: 5px 2px;
    border: 0;
    border-bottom: 2px solid transparent;
    background: transparent;
    color: #6b7280;
    font-size: 13px;
    cursor: pointer;

    &:hover,
    &--active {
      color: #e8552d;
      font-weight: 600;
    }

    &--active {
      border-bottom-color: #e8552d;
    }
  }

  &__mark {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    opacity: 0.85;
  }

  &__refresh {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    gap: 3px;
    margin-left: auto;
    padding: 0;
    border: 0;
    background: transparent;
    color: #6b7280;
    font-size: 12px;
    cursor: pointer;

    svg {
      width: 14px;
      height: 14px;
    }

    &:hover {
      color: #e8552d;
    }
  }
}

/* 猜你喜欢 */
.gb-recommend {
  margin-top: 10px;

  &__head {
    display: flex;
    align-items: baseline;
    gap: 10px;
    padding: 0 4px 8px;

    h2 {
      margin: 0;
      color: #e8552d;
      font-size: 16px;
      font-weight: 800;
    }

    span {
      color: #6b7280;
      font-size: 11px;
    }
  }

  &__grid {
    display: grid;
    grid-template-columns: repeat(6, minmax(0, 1fr));
    gap: 10px;

    &--more {
      margin-top: 10px;
    }
  }
}

.gb-goods {
  display: flex;
  flex-direction: column;
  padding: 0;
  border: 0;
  border-radius: 10px;
  background: #fff;
  overflow: hidden;
  text-align: left;
  cursor: pointer;
  transition: box-shadow 0.2s ease, transform 0.2s ease;

  &:hover {
    box-shadow: 0 8px 20px rgba(0, 0, 0, 0.08);
    transform: translateY(-2px);
  }

  &__pic {
    position: relative;
    display: flex;
    flex-direction: column;
    justify-content: center;
    align-items: flex-start;
    width: 100%;
    height: 158px;
    padding: 10px 8px 28px;
    overflow: hidden;

    &--golden {
      background: linear-gradient(145deg, #f5a524, #e07b1c 65%, #f9d59e);
    }

    &--nut {
      background: linear-gradient(145deg, #fff1d6, #f2c88b);
    }

    &--chip {
      background: linear-gradient(145deg, #f5824a, #e8552d);
    }

    &--chili {
      background: linear-gradient(145deg, #e8552d, #c0391d);
    }

    &--gift {
      background: linear-gradient(145deg, #fbe6c7, #eab37a);
    }

    &--cream {
      background: linear-gradient(145deg, #fff6e8, #eacda5);
    }

    &--plain {
      align-items: center;
      background: linear-gradient(145deg, #fdf8f2, #f5e9da);
    }

    &--skeleton {
      background: linear-gradient(90deg, #f0f1f3, #e6e8ec, #f0f1f3);
      background-size: 200% 100%;
      animation: gb-shimmer 1.2s ease-in-out infinite;
    }
  }

  &__corner {
    position: absolute;
    top: 6px;
    right: 6px;
    padding: 1px 5px;
    border-radius: 3px;
    background: rgba(0, 0, 0, 0.35);
    color: #fff;
    font-size: 9px;
  }

  &__headline {
    position: relative;
    z-index: 1;
    color: #fff;
    font-size: 13px;
    font-weight: 800;
    line-height: 1.3;
    white-space: pre-line;
    text-shadow: 0 2px 6px rgba(0, 0, 0, 0.12);

    .gb-goods__pic--nut &,
    .gb-goods__pic--gift &,
    .gb-goods__pic--cream & {
      color: #9c4b1c;
      text-shadow: none;
    }
  }

  &__sub {
    position: relative;
    z-index: 1;
    margin-top: 4px;
    color: rgba(255, 255, 255, 0.92);
    font-size: 10px;
    white-space: pre-line;

    .gb-goods__pic--nut &,
    .gb-goods__pic--gift &,
    .gb-goods__pic--cream & {
      color: #b56a34;
    }
  }

  &__art {
    position: absolute;
    right: -14px;
    bottom: -16px;
    width: 68px;
    height: 68px;
    border-radius: 18px;
    background: rgba(255, 255, 255, 0.32);
    transform: rotate(18deg);

    .gb-goods__pic--chili & {
      width: 84px;
      height: 84px;
      border-radius: 50%;
      background: radial-gradient(circle, rgba(255, 196, 102, 0.6), rgba(232, 85, 45, 0.1));
    }
  }

  &__placeholder {
    color: #b88258;
    font-size: 18px;
    font-weight: 700;
  }

  &__info {
    display: flex;
    flex-direction: column;
    gap: 4px;
    padding: 7px 8px 8px;
  }

  &__title {
    display: -webkit-box;
    overflow: hidden;
    color: #1f2329;
    font-size: 11px;
    line-height: 1.4;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  &__price {
    display: flex;
    align-items: baseline;
    gap: 2px;
    color: #d93026;
    font-size: 14px;
    font-weight: 800;

    em {
      font-size: 10px;
      font-style: normal;
    }

    small {
      display: none;
      margin-left: auto;
      color: #6b7280;
      font-size: 10px;
      font-weight: 400;
    }
  }

  &__line {
    height: 12px;
    margin: 10px 10px 0;
    border-radius: 4px;
    background: #eef0f3;

    &--short {
      width: 60%;
      margin-bottom: 10px;
    }
  }

  &--skeleton {
    cursor: default;

    &:hover {
      box-shadow: none;
      transform: none;
    }
  }
}

/* 右侧用户与服务面板 */
.gb-userpanel {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;

  &__card {
    padding: 14px;
    border-radius: 12px;
    background: #fff;
  }

  &__profile {
    display: flex;
    align-items: flex-start;
    gap: 10px;
  }

  &__avatar {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    border-radius: 50%;
    background: linear-gradient(145deg, #f5a524, #e8552d);
    color: #fff;
    font-size: 20px;
    font-weight: 800;
  }

  &__greeting {
    display: flex;
    flex-direction: column;
    gap: 3px;

    span {
      color: #1f2329;
      font-size: 12px;
      font-weight: 600;

      small {
        margin-left: 4px;
        color: #6b7280;
        font-size: 11px;
        font-weight: 400;
      }
    }

    strong {
      color: #1f2329;
      font-size: 13px;
    }

    p {
      margin: 0;
      color: #6b7280;
      font-size: 11px;
      line-height: 1.4;
    }
  }

  &__login {
    width: 100%;
    height: 34px;
    margin-top: 12px;
    border: 0;
    border-radius: 17px;
    background: #e8552d;
    color: #fff;
    font-size: 14px;
    font-weight: 700;
    cursor: pointer;

    &:hover {
      background: #c8431f;
    }
  }

  &__shortcuts {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 4px;
    margin-top: 14px;

    button {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 4px;
      padding: 4px 0;
      border: 0;
      background: transparent;
      color: #6b7280;
      font-size: 11px;
      cursor: pointer;

      &:hover {
        color: #e8552d;
      }

      svg {
        width: 20px;
        height: 20px;
      }
    }
  }

  &__coin {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: 14px;
    padding: 12px 10px;
    border-radius: 10px;
    background: linear-gradient(120deg, #fff6ea, #ffead0);
  }

  &__coin-copy {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 3px;

    strong {
      color: #9c5a2e;
      font-size: 12px;
    }

    span {
      color: #b88258;
      font-size: 11px;
    }

    button {
      margin-top: 4px;
      padding: 2px 10px;
      border: 0;
      border-radius: 10px;
      background: #e8552d;
      color: #fff;
      font-size: 10px;
      cursor: pointer;
    }
  }

  &__coin-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 40px;
    height: 40px;
    border: 3px solid #ffd77a;
    border-radius: 50%;
    background: linear-gradient(145deg, #f5a524, #e8552d);
    color: #fff8e1;
    font-size: 20px;
    font-weight: 800;
  }
}

.gb-notice {
  padding: 12px 14px;
  border-radius: 12px;
  background: #fff;

  &__head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    padding-bottom: 8px;
    border-bottom: 1px solid #f0f1f3;

    strong {
      color: #1f2329;
      font-size: 13px;
      font-weight: 700;
    }

    span {
      color: #6b7280;
      font-size: 11px;
    }
  }

  &__list {
    margin: 0;
    padding: 6px 0 0;
    list-style: none;

    li + li {
      margin-top: 6px;
    }

    button {
      display: block;
      width: 100%;
      padding: 0;
      border: 0;
      background: transparent;
      color: #6b7280;
      font-size: 11px;
      line-height: 1.5;
      text-align: left;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
      cursor: pointer;

      &:hover {
        color: #e8552d;
      }
    }
  }
}

.gb-service {
  display: flex;
  flex: 1 1 auto;
  flex-direction: column;
  padding: 12px 14px;
  border-radius: 12px;
  background: #fff;

  &__head {
    padding-bottom: 8px;
    border-bottom: 1px solid #f0f1f3;
    color: #1f2329;
    font-size: 13px;
    font-weight: 700;
  }

  &__list {
    display: flex;
    flex: 1 1 auto;
    flex-direction: column;
    justify-content: space-around;
    padding-top: 6px;
  }

  &__item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 6px 0;
    color: #e8552d;

    svg {
      flex: 0 0 auto;
      width: 22px;
      height: 22px;
      padding: 4px;
      border-radius: 7px;
      background: #fff5f1;
    }

    span {
      display: flex;
      flex-direction: column;
      gap: 1px;
    }

    strong {
      color: #1f2329;
      font-size: 12px;
      font-weight: 600;
    }

    small {
      color: #6b7280;
      font-size: 10px;
    }
  }
}

/* 右侧悬浮工具栏 */
.gb-dock {
  position: fixed;
  top: 150px;
  right: 0;
  z-index: 40;
  display: flex;
  flex-direction: column;
  width: 46px;
  padding: 6px 0;
  border-radius: 10px 0 0 10px;
  background: #fff;
  box-shadow: -2px 4px 16px rgba(0, 0, 0, 0.08);

  &__item {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 3px;
    height: 56px;
    padding: 0;
    border: 0;
    background: transparent;
    color: #6b7280;
    font-size: 10px;
    cursor: pointer;

    svg {
      width: 19px;
      height: 19px;
    }

    &:hover {
      color: #e8552d;
      background: #fff5f1;
    }
  }
}

@keyframes gb-shimmer {
  0% {
    background-position: 200% 0;
  }
  100% {
    background-position: -200% 0;
  }
}

@media (max-width: 1200px) {
  .gb-main__grid {
    grid-template-columns: 190px minmax(0, 1fr) 226px;
  }
}

@media (max-width: 1024px) {
  .gb-main__grid {
    grid-template-columns: 180px minmax(0, 1fr);
  }

  .gb-userpanel,
  .gb-coupon-entry {
    display: none;
  }

  .gb-recommend__grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .gb-main__grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .gb-sidebar {
    display: none;
  }

  .gb-hero {
    grid-template-columns: minmax(0, 1fr);
  }

  .gb-features {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .gb-recommend__grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .gb-topbar__group:last-child {
    display: none;
  }

  .gb-dock {
    display: none;
  }
}

@media (prefers-reduced-motion: reduce) {
  .gb-goods__pic--skeleton {
    animation: none;
  }
}
</style>
