<template>
  <div>
    <h2 style="font-size:22px; margin-bottom:20px;">全部商品</h2>
    <!-- 搜索分类 -->
    <div style="background:white; padding:16px; border-radius:8px; margin-bottom:20px; display:flex; gap:12px; align-items:center; flex-wrap:wrap;">
      <el-input v-model="category" placeholder="输入分类筛选" style="width:200px;" clearable />
      <el-button type="primary" @click="fetchProducts" :icon="Search">搜索</el-button>
    </div>
    <div v-if="loading" style="text-align:center; padding:60px;"><el-icon class="is-loading" size="40"><Loading /></el-icon></div>
    <div v-else-if="products.length === 0" style="text-align:center; padding:60px; color:#999;">
      <div style="font-size:48px; margin-bottom:12px;">📦</div>
      <p>暂无商品</p>
    </div>
    <div v-else style="display:grid; grid-template-columns:repeat(auto-fill, minmax(240px, 1fr)); gap:20px;">
      <div v-for="p in products" :key="p.id" class="product-card" @click="$router.push('/product/' + p.id)">
        <div class="card-img" style="display:flex; align-items:center; justify-content:center; font-size:64px; background:linear-gradient(135deg, #43e97b, #38f9d7);">🎁</div>
        <div class="card-body">
          <div style="font-size:15px; font-weight:500; margin-bottom:8px;">{{ p.name }}</div>
          <div style="color:#666; font-size:13px; margin-bottom:8px; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden;">{{ p.description }}</div>
          <div style="display:flex; align-items:baseline; gap:8px; justify-content:space-between;">
            <span class="card-price"><span class="unit">¥</span>{{ p.price }}</span>
            <el-tag size="small">{{ p.category }}</el-tag>
          </div>
        </div>
      </div>
    </div>
    <div style="text-align:center; margin-top:24px;">
      <el-pagination background layout="prev, pager, next" :total="100" :page-size="20" @current-change="pageChange" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import request from '@/utils/request'

const products = ref([])
const loading = ref(true)
const category = ref('')

const fetchProducts = async (page = 1) => {
  loading.value = true
  try {
    if (category.value) {
      const data = await request.get('/product/list', { params: { category: category.value, page, size: 20 } })
      products.value = data || []
    } else {
      const data = await request.get('/product/hot', { params: { limit: 20 } })
      products.value = data || []
    }
  } finally { loading.value = false }
}

const pageChange = (p) => fetchProducts(p)
onMounted(() => fetchProducts())
</script>
