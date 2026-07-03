<template>
  <div>
    <h2 style="font-size:22px; margin-bottom:20px;">📄 订单详情</h2>
    <div v-if="loading" style="text-align:center; padding:60px;"><el-icon class="is-loading" size="40"><Loading /></el-icon></div>
    <div v-else-if="!order" style="text-align:center; padding:60px; color:#999;">订单不存在</div>
    <div v-else style="max-width:600px; margin:0 auto; background:white; border-radius:12px; padding:32px;">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="订单号">{{ order.orderSn }}</el-descriptions-item>
        <el-descriptions-item label="商品名称">{{ order.productName }}</el-descriptions-item>
        <el-descriptions-item label="金额"><span style="color:#e4393c; font-weight:bold;">¥{{ order.totalAmount }}</span></el-descriptions-item>
        <el-descriptions-item label="数量">{{ order.quantity }}</el-descriptions-item>
        <el-descriptions-item label="状态"><el-tag :type="statusType(order.status)">{{ statusText(order.status) }}</el-tag></el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ order.createTime || '-' }}</el-descriptions-item>
      </el-descriptions>
      <div style="text-align:center; margin-top:20px;">
        <el-button @click="$router.push('/orders')">返回订单列表</el-button>
        <el-button v-if="order.status === 0" type="danger" @click="$router.push('/pay/' + order.orderSn)">去支付</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import request from '@/utils/request'

const route = useRoute()
const order = ref(null)
const loading = ref(true)
const statusText = (s) => ['待支付','已支付','已发货','已完成','已取消'][s] || '未知'
const statusType = (s) => ['warning','success','primary','success','info'][s] || 'info'

onMounted(async () => {
  try { order.value = await request.get('/order/' + route.params.orderSn) } catch (e) {} finally { loading.value = false }
})
</script>
