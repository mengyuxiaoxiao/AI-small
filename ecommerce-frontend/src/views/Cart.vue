<template>
  <div>
    <h2 style="font-size:22px; margin-bottom:20px;">🛒 我的购物车</h2>
    <div v-if="!userStore.isLoggedIn" style="text-align:center; padding:60px; background:white; border-radius:8px;">
      <div style="font-size:48px;">🛒</div>
      <p style="margin:16px 0; color:#999;">请先登录查看购物车</p>
      <el-button type="primary" @click="$router.push('/login')">去登录</el-button>
    </div>
    <div v-else-if="cart.items.length === 0" style="text-align:center; padding:60px; background:white; border-radius:8px;">
      <div style="font-size:48px;">🛒</div>
      <p style="margin:16px 0; color:#999;">购物车是空的，去逛逛吧</p>
      <el-button type="primary" @click="$router.push('/products')">去购物</el-button>
    </div>
    <div v-else style="background:white; border-radius:8px; overflow:hidden;">
      <el-table :data="cart.items" style="width:100%">
        <el-table-column label="商品" min-width="300">
          <template #default="{ row }">
            <div style="display:flex; align-items:center; gap:12px;">
              <div style="width:80px; height:80px; border-radius:6px; background:linear-gradient(135deg, #a8edea, #fed6e3); display:flex; align-items:center; justify-content:center; font-size:36px;">🎁</div>
              <div>
                <div style="font-weight:500;">{{ row.productName }}</div>
                <el-tag size="small" style="margin-top:4px;">ID: {{ row.productId }}</el-tag>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="单价" width="120">
          <template #default="{ row }"><span style="color:#e4393c; font-weight:500;">¥{{ row.price }}</span></template>
        </el-table-column>
        <el-table-column label="数量" width="180">
          <template #default="{ row }">
            <el-input-number v-model="row.quantity" :min="1" :max="99" size="small" @change="cart.updateQuantity(row.productId, row.quantity)" />
          </template>
        </el-table-column>
        <el-table-column label="小计" width="120">
          <template #default="{ row }"><span style="color:#e4393c; font-weight:500;">¥{{ (row.price * (row.quantity || 1)).toFixed(2) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }"><el-button type="danger" size="small" @click="cart.removeItem(row.productId)">删除</el-button></template>
        </el-table-column>
      </el-table>
      <div style="padding:20px; display:flex; justify-content:flex-end; align-items:center; gap:20px; border-top:1px solid #eee;">
        <span>共 <strong>{{ cart.totalCount }}</strong> 件商品</span>
        <span style="font-size:18px; color:#e4393c;">合计: <strong style="font-size:24px;">¥{{ cart.totalPrice }}</strong></span>
        <el-button type="danger" size="large" @click="checkout" style="padding:12px 32px;">去结算</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'
import request from '@/utils/request'

const cart = useCartStore()
const userStore = useUserStore()
const router = useRouter()

onMounted(() => { if (userStore.isLoggedIn) cart.fetchCart() })

async function checkout() {
  if (cart.items.length === 0) return
  // 为购物车每个商品创建订单
  for (const item of cart.items) {
    try {
      await request.post('/order/create', {
        userId: userStore.user?.id,
        productId: item.productId,
        productName: item.productName,
        totalAmount: item.price * (item.quantity || 1),
        quantity: item.quantity || 1
      })
    } catch (e) { ElMessage.error(item.productName + '下单失败'); return }
  }
  await cart.clearCart()
  ElMessage.success('下单成功!')
  router.push('/orders')
}
</script>
