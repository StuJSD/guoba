# 首页种子图（P-01）

| 文件 | 用途 | 对应 SKU / 位置 | 来源 | 许可 |
| :--- | :--- | :--- | :--- | :--- |
| `2001-main.jpg` | 锅巴原味主图 | spuId 2001 | Hanwei Foods 商品页（hanweifoods.com） | 第三方站点，见下方说明 |
| `2002-main.jpg` | 锅巴麻辣味主图 | spuId 2002 | Chinax 商品页（chinax.com） | 同上 |
| `2003-main.webp` | 香脆薯片主图 | spuId 2003 | thymeofseason.com 文章配图 | 同上 |
| `2004-main.webp` | 每日坚果主图 | spuId 2004 | Calori（calori.com） | 同上 |
| `banner-snack.jpg` | 零食主题轮播图 | 首页 banner（若一期启用） | Vilgain 商品页（vilgain.co.uk） | 同上 |
| `banner-nuts.jpg` | 坚果主题轮播图 | 首页 banner（若一期启用） | PureHub Nutrition 商品页 | 同上 |

## 用途与替换说明

- 这些图片**仅作 guoba 学习项目的本地种子数据**，用于首页图片读链路联调（SeaweedFS + Nginx 反代），不构成商品真实性声明。
- 图片来自公开网页抓取，版权归原作者/站点所有。项目若对外公开演示或商用，须替换为自有授权图片，按上表逐张替换即可（文件名与路径保持不变，依据 `03-02` §7.4 的 `/1/sku/{skuId}/main` 规范）。
- 主图文件名沿用对象存储路径规范：SKU 主图对应 `/1/sku/{skuId}/main.<ext>`；banner 走 `/1/banner/<name>`（一期是否启用 banner 待经理裁决）。
- 生成方式：AI 图片生成工具本轮无权限，改从公开网页下载后按路径规范命名，未做像素级加工（本机无 PIL/ffmpeg/sharp）。

## 上传链路状态

- `services/` 当前无 ObjectStorage 实现，`03-03` INF-01～16 无图片上传接口；本目录图片需由运维手工上传至 SeaweedFS（bucket 名待定，建议 `guoba-images`），路径按 `03-02` §7.4 放置。
