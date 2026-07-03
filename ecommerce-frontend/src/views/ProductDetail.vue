<template>
  <div v-if="loading" style="text-align:center; padding:80px;"><el-icon class="is-loading" size="40"><Loading /></el-icon></div>
  <div v-else-if="!product" style="text-align:center; padding:80px; color:#999;">商品不存在</div>
  <div v-else style="background:white; border-radius:12px; padding:32px; display:flex; gap:40px; flex-wrap:wrap;">
    <div style="flex:0 0 360px; height:360px; border-radius:8px; display:flex; align-items:center; justify-content:center; font-size:120px; background:linear-gradient(135deg, #667eea, #764ba2); color:white;">🛍️</div>
    <div style="flex:1; min-width:300px;">
      <h1 style="font-size:28px; margin-bottom:12px;">{{ product.name }}</h1>
      <p style="color:#666; margin-bottom:20px;">{{ product.description }}</p>
      <div style="background:linear-gradient(135deg, #fff1f0, #fff7e6); padding:20px; border-radius:8px; margin-bottom:20px;">
        <span class="card-price" style="font-size:32px;"><span class="unit" style="font-size:18px;">¥</span>{{ product.price }}</span>
        <div style="margin-top:8px; color:#999; font-size:13px;">累计销量: {{ product.salesVolume || 0 }}+ | 库存: {{ product.stock || 0 }}件</div>
      </div>
      <div style="display:flex; gap:12px; flex-wrap:wrap;">
        <el-input-number v-model="quantity" :min="1" :max="product.stock || 99" size="large" />
        <el-button type="danger" size="large" @click="addCart" style="flex:1; min-width:160px;">🛒 加入购物车</el-button>
        <el-button type="success" size="large" @click="buyNow" style="flex:1; min-width:160px;">⚡ 立即购买</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const cartStore = useCartStore()
const userStore = useUserStore()
const product = ref(null)
const loading = ref(true)
const quantity = ref(1)

onMounted(async () => {
  try {
    product.value = await request.get('/product/' + route.params.id)
  } finally { loading.value = false }
})

async function addCart() {
  if (!userStore.isLoggedIn) { router.push('/login'); return }
  await cartStore.addToCart(product.value.id, product.value.name, product.value.price, quantity.value)
  ElMessage.success('已加入购物车!')
}

async function buyNow() {
  if (!userStore.isLoggedIn) { router.push('/login'); return }
  try {
    const order = await request.post('/order/create', {
      userId: userStore.user?.id,
      productId: product.value.id,
      productName: product.value.name,
      totalAmount: product.value.price * quantity.value,
      quantity: quantity.value
    })
    ElMessage.success('下单成功!')
    router.push('/pay/' + order.orderSn)
  } catch (e) {}
}
</script>
