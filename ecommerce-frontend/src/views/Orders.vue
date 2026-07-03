<template>
  <div>
    <h2 style="font-size:22px; margin-bottom:20px;">📋 我的订单</h2>
    <div v-if="!userStore.isLoggedIn" style="text-align:center; padding:60px; background:white; border-radius:8px;">
      <div style="font-size:48px;">📋</div>
      <p style="margin:16px 0; color:#999;">请先登录查看订单</p>
      <el-button type="primary" @click="$router.push('/login')">去登录</el-button>
    </div>
    <div v-else-if="orders.length === 0 && !loading" style="text-align:center; padding:60px; background:white; border-radius:8px;">
      <div style="font-size:48px;">📋</div>
      <p style="margin:16px 0; color:#999;">暂无订单</p>
      <el-button type="primary" @click="$router.push('/')">去购物</el-button>
    </div>
    <div v-else style="background:white; border-radius:8px; overflow:hidden;">
      <el-table :data="orders" style="width:100%" :loading="loading">
        <el-table-column prop="orderSn" label="订单号" width="200" />
        <el-table-column prop="productName" label="商品" min-width="200" />
        <el-table-column label="金额" width="120">
          <template #default="{ row }"><span style="color:#e4393c;">¥{{ row.totalAmount }}</span></template>
        </el-table-column>
        <el-table-column prop="quantity" label="数量" width="80" />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="180">
          <template #default="{ row }">{{ row.createTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" type="primary" size="small" @click="$router.push('/pay/' + row.orderSn)">去支付</el-button>
            <el-button v-if="row.status === 0" type="danger" size="small" @click="cancelOrder(row.orderSn)">取消</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import request from '@/utils/request'

const userStore = useUserStore()
const orders = ref([])
const loading = ref(true)

const statusText = (s) => ['待支付','已支付','已发货','已完成','已取消'][s] || '未知'
const statusType = (s) => ['warning','success','primary','success','info'][s] || 'info'

onMounted(async () => {
  if (!userStore.isLoggedIn) { loading.value = false; return }
  try {
    orders.value = await request.get('/order/user/' + userStore.user?.id, { params: { page: 1, size: 50 } })
  } catch (e) {} finally { loading.value = false }
})

async function cancelOrder(orderSn) {
  try {
    await request.post('/order/cancel/' + orderSn)
    ElMessage.success('订单已取消')
    orders.value = orders.value.map(o => o.orderSn === orderSn ? { ...o, status: 4 } : o)
  } catch (e) {}
}
</script>
