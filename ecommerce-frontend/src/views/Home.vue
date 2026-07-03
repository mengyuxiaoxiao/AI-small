<template>
  <div>
    <!-- 轮播Banner -->
    <div class="banner" style="background:linear-gradient(135deg, #e4393c, #ff6b6b); color:white; border-radius:12px; padding:60px 40px; margin-bottom:32px; text-align:center;">
      <h1 style="font-size:36px; margin-bottom:12px;">🔥 618年中大促 疯狂秒杀</h1>
      <p style="font-size:18px; opacity:0.9; margin-bottom:24px;">iPhone 16 Pro Max 直降4000元！AirPods Pro 3 低至999元！</p>
      <el-button size="large" style="background:white; color:#e4393c; border:none; font-weight:bold; padding:14px 40px; font-size:16px;" @click="$router.push('/seckill')">
        ⚡ 立即抢购
      </el-button>
    </div>

    <!-- 分类入口 -->
    <div style="display:flex; gap:16px; margin-bottom:32px; flex-wrap:wrap;">
      <div v-for="cat in categories" :key="cat" class="category-card" style="flex:1; min-width:140px; background:white; border-radius:8px; padding:20px; text-align:center; cursor:pointer; box-shadow:0 1px 4px rgba(0,0,0,0.08);" @click="$router.push('/products')">
        <div style="font-size:32px; margin-bottom:8px;">{{ cat.icon }}</div>
        <div style="font-size:15px; font-weight:500;">{{ cat.name }}</div>
      </div>
    </div>

    <!-- 热点商品 -->
    <div style="margin-bottom:32px;">
      <h2 style="font-size:22px; margin-bottom:16px;">🔥 热销爆品</h2>
      <div v-if="loading" style="text-align:center; padding:40px;"><el-icon class="is-loading" size="32"><Loading /></el-icon></div>
      <div v-else style="display:grid; grid-template-columns:repeat(auto-fill, minmax(240px, 1fr)); gap:20px;">
        <div v-for="p in products" :key="p.id" class="product-card" @click="$router.push('/product/' + p.id)">
          <div class="card-img" style="display:flex; align-items:center; justify-content:center; font-size:64px; background:linear-gradient(135deg, #667eea, #764ba2); color:white;">🛍️</div>
          <div class="card-body">
            <div style="font-size:15px; font-weight:500; margin-bottom:8px; overflow:hidden; text-overflow:ellipsis; white-space:nowrap;">{{ p.name }}</div>
            <div style="display:flex; align-items:baseline; gap:8px;">
              <span class="card-price"><span class="unit">¥</span>{{ p.price }}</span>
              <span style="color:#999; font-size:13px;">已售{{ p.salesVolume || 0 }}+</span>
            </div>
            <el-tag v-if="p.category" size="small" style="margin-top:8px;">{{ p.category }}</el-tag>
          </div>
        </div>
      </div>
    </div>

    <!-- 秒杀专区 -->
    <div style="background:white; border-radius:12px; padding:24px; margin-bottom:32px; border-left:4px solid #e4393c;">
      <div style="display:flex; align-items:center; justify-content:space-between; margin-bottom:16px;">
        <h2 style="font-size:22px;">⚡ 限时秒杀</h2>
        <el-button type="danger" @click="$router.push('/seckill')">查看全部</el-button>
      </div>
      <div v-if="seckillProducts.length === 0" style="text-align:center; padding:30px; color:#999;">暂无几秒杀商品</div>
      <div v-else style="display:grid; grid-template-columns:repeat(auto-fill, minmax(220px, 1fr)); gap:16px;">
        <div v-for="sk in seckillProducts" :key="sk.id" @click="$router.push('/seckill')" style="border:1px solid #ffccc7; border-radius:8px; padding:16px; cursor:pointer; transition:all 0.2s;">
          <div style="font-size:15px; font-weight:500; margin-bottom:8px;">{{ sk.productName }}</div>
          <div style="display:flex; align-items:baseline; gap:8px;">
            <span style="color:#e4393c; font-size:22px; font-weight:bold;">¥{{ sk.seckillPrice }}</span>
            <span style="color:#999; text-decoration:line-through; font-size:13px;">原价</span>
          </div>
          <div style="display:flex; justify-content:space-between; margin-top:12px;">
            <el-progress :percentage="Math.floor(Math.random() * 80 + 10)" :stroke-width="6" :color="'#e4393c'" style="flex:1; margin-right:12px;" />
            <span style="color:#e4393c; font-size:13px; white-space:nowrap;">仅剩{{ sk.stock }}件</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'

const products = ref([])
const seckillProducts = ref([])
const loading = ref(true)
const categories = [
  { name: '电子产品', icon: '📱' }, { name: '运动户外', icon: '👟' },
  { name: '家电', icon: '🏠' }, { name: '服饰', icon: '👗' },
  { name: '美妆', icon: '💄' }, { name: '食品', icon: '🍔' }
]

onMounted(async () => {
  try {
    const [hots, secs] = await Promise.all([
      request.get('/product/hot', { params: { limit: 8 } }),
      request.get('/seckill/products')
    ])
    products.value = hots || []
    seckillProducts.value = secs || []
  } catch (e) {
    console.error('请求失败:', e)
  } finally {
    loading.value = false
  }
})
</script>
