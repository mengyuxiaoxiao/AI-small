<template>
  <div>
    <div class="banner" style="background:linear-gradient(135deg, #cf1322, #ff4d4f); color:white; border-radius:12px; padding:40px; margin-bottom:24px; text-align:center;">
      <h1 style="font-size:32px;">⚡ 限时秒杀</h1>
      <p style="font-size:16px; opacity:0.9; margin-top:8px;">手慢无！超值好货限时抢购中</p>
    </div>
    <div style="display:grid; grid-template-columns:repeat(auto-fill, minmax(300px, 1fr)); gap:20px;">
      <div v-for="sk in products" :key="sk.id" style="background:white; border-radius:12px; overflow:hidden; box-shadow:0 2px 12px rgba(0,0,0,0.1); border:2px solid #ffccc7;">
        <div style="background:linear-gradient(135deg, #ff4d4f, #cf1322); color:white; padding:16px; text-align:center;">
          <div style="font-size:20px; font-weight:bold;">{{ sk.productName }}</div>
          <div style="font-size:36px; font-weight:bold; margin-top:8px;">¥{{ sk.seckillPrice }}</div>
          <div style="font-size:13px; opacity:0.8;">库存: {{ sk.stock }}件</div>
        </div>
        <div style="padding:20px;">
          <div style="margin-bottom:16px;">
            <el-progress :percentage="stockPercent(sk)" :stroke-width="12" :color="'#e4393c'" />
            <div style="display:flex; justify-content:space-between; margin-top:4px; font-size:12px; color:#999;">
              <span>已抢{{ stockPercent(sk) }}%</span><span>仅剩{{ sk.stock }}件</span>
            </div>
          </div>
          <el-button type="danger" size="large" style="width:100%;" @click="doSeckill(sk)" :loading="seckilling === sk.id">
            ⚡ 立即秒杀
          </el-button>
        </div>
      </div>
    </div>
    <div v-if="products.length === 0 && !loading" style="text-align:center; padding:60px; color:#999;">
      <div style="font-size:48px;">⏰</div><p>当前无进行中的秒杀活动</p>
    </div>
    <div v-if="loading" style="text-align:center; padding:60px;"><el-icon class="is-loading" size="40"><Loading /></el-icon></div>

    <!-- 秒杀结果 -->
    <el-dialog v-model="resultDialog" title="秒杀结果" width="400px" align-center>
      <div style="text-align:center;">
        <div v-if="result.success" style="font-size:60px; color:#67c23a;">✅</div>
        <div v-else style="font-size:60px; color:#e4393c;">❌</div>
        <p style="margin-top:16px; font-size:16px;">{{ result.msg }}</p>
        <p v-if="result.success" style="margin-top:8px; color:#999; font-size:13px;">订单正在处理中，请查看我的订单</p>
      </div>
      <template #footer>
        <el-button @click="resultDialog = false">关闭</el-button>
        <el-button v-if="result.success" type="primary" @click="$router.push('/orders'); resultDialog=false;">查看订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const products = ref([])
const loading = ref(true)
const seckilling = ref(null)
const resultDialog = ref(false)
const result = ref({ success: false, msg: '' })

onMounted(async () => {
  try { products.value = await request.get('/seckill/products') } catch (e) {} finally { loading.value = false }
})

function stockPercent(sk) { return Math.floor((1 - (sk.stock || 100) / 200) * 100) }

async function doSeckill(sk) {
  if (!userStore.isLoggedIn) { router.push('/login'); return }
  seckilling.value = sk.id
  try {
    const res = await request.post('/seckill/execute', null, { params: { seckillProductId: sk.id } })
    result.value = { success: true, msg: res || '秒杀请求已提交!' }
  } catch (e) {
    result.value = { success: false, msg: e.response?.data?.message || '秒杀失败，请重试' }
  } finally {
    seckilling.value = null
    resultDialog.value = true
  }
}
</script>
