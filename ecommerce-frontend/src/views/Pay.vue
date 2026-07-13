<template>
  <div>
    <h2 style="font-size:22px; margin-bottom:20px;">💳 订单支付</h2>
    <div v-if="loading" style="text-align:center; padding:60px;"><el-icon class="is-loading" size="40"><Loading /></el-icon></div>
    <div v-else-if="!order" style="text-align:center; padding:60px; color:#999;">订单不存在</div>
    <div v-else style="max-width:600px; margin:0 auto; background:white; border-radius:12px; padding:32px; box-shadow:0 2px 12px rgba(0,0,0,0.08);">
      <div style="text-align:center; margin-bottom:24px;">
        <div style="font-size:48px; margin-bottom:8px;">💳</div>
        <h3>支付订单</h3>
        <p style="color:#999;">订单号: {{ order.orderSn }}</p>
      </div>
      <div style="background:#f5f7fa; border-radius:8px; padding:20px; margin-bottom:24px;">
        <div style="display:flex; justify-content:space-between; margin-bottom:12px;"><span>商品:</span><span>{{ order.productName }}</span></div>
        <div style="display:flex; justify-content:space-between; margin-bottom:12px;"><span>数量:</span><span>{{ order.quantity }}</span></div>
        <div style="display:flex; justify-content:space-between; margin-bottom:12px;"><span>状态:</span><el-tag size="small" :type="order.status === 0 ? 'warning' : 'success'">{{ order.status === 0 ? '待支付' : '已支付' }}</el-tag></div>
        <el-divider />
        <div style="display:flex; justify-content:space-between; align-items:baseline;">
          <span style="font-size:18px;">应付金额:</span>
          <span style="font-size:32px; color:#e4393c; font-weight:bold;">¥{{ order.totalAmount }}</span>
        </div>
      </div>
      <!-- 支付方式选择 -->
      <div style="margin-bottom:20px;">
        <el-radio-group v-model="payChannel" size="large">
          <el-radio-button value="ALIPAY">支付宝</el-radio-button>
          <el-radio-button value="WECHAT">微信支付</el-radio-button>
          <el-radio-button value="UNIONPAY">银联</el-radio-button>
        </el-radio-group>
      </div>
      <el-button v-if="order.status === 0" type="danger" size="large" style="width:100%; padding:14px;" @click="doPay" :loading="paying">
        💰 确认支付 ¥{{ order.totalAmount }}
      </el-button>
      <el-alert v-else title="该订单已支付" type="success" :closable="false" show-icon />

      <!-- 支付结果 -->
      <el-dialog v-model="payResult.show" title="支付结果" width="360px" align-center>
        <div style="text-align:center;">
          <div style="font-size:60px;">{{ payResult.success ? '✅' : '❌' }}</div>
          <p style="margin-top:12px; font-size:16px;">{{ payResult.msg }}</p>
        </div>
        <template #footer>
          <el-button @click="payResult.show = false">关闭</el-button>
          <el-button v-if="payResult.success" type="primary" @click="$router.push('/orders'); payResult.show = false;">查看订单</el-button>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const order = ref(null)
const loading = ref(true)
const paying = ref(false)
const payChannel = ref('ALIPAY')
const payResult = ref({ show: false, success: false, msg: '' })

onMounted(async () => {
  try { order.value = await request.get('/order/' + route.params.orderSn) } catch (e) {} finally { loading.value = false }
})

async function doPay() {
  paying.value = true
  try {
    if (payChannel.value === 'ALIPAY') {
      // 真实支付宝支付：调用后端生成支付页面
      const formHtml = await request.post('/pay/page-pay', null, {
        params: {
          orderSn: order.value.orderSn,
          userId: userStore.user?.id,
          amount: order.value.totalAmount
        }
      })
      // 在新窗口中打开支付页面
      const payWindow = window.open('', '_blank')
      payWindow.document.write(formHtml)
      payWindow.document.close()
      ElMessage.success('支付页面已打开，请在支付宝页面完成支付')

      // 轮询支付结果
      let attempts = 0
      const pollInterval = setInterval(async () => {
        attempts++
        try {
          const status = await request.get('/pay/status/' + order.value.orderSn)
          if (status.payRecord && status.payRecord.status === 1) {
            clearInterval(pollInterval)
            payResult.value = { show: true, success: true, msg: '支付成功!' }
            order.value.status = 1
            ElMessage.success('支付成功!')
          } else if (attempts > 60) {
            clearInterval(pollInterval)
            payResult.value = { show: true, success: false, msg: '支付超时，请查询订单状态' }
          }
        } catch (e) { /* 继续轮询 */ }
      }, 2000)
      return
    }
    // 微信/银联：模拟支付
    const payRecord = await request.post('/pay/create', null, {
      params: { orderSn: order.value.orderSn, userId: userStore.user?.id, amount: order.value.totalAmount }
    })
    await request.post('/pay/callback/test', {
      paySn: payRecord.paySn,
      orderSn: order.value.orderSn,
      userId: userStore.user?.id,
      amount: order.value.totalAmount,
      payChannel: payChannel.value,
      transactionId: 'TXN' + Date.now(),
      status: 1
    })
    payResult.value = { show: true, success: true, msg: '支付成功!' }
    order.value.status = 1
    ElMessage.success('支付成功!')
  } catch (e) {
    payResult.value = { show: true, success: false, msg: e.response?.data?.message || '支付失败，请重试' }
  } finally { paying.value = false }
}
</script>
