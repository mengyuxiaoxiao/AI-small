<template>
  <div class="main-layout">
    <header class="main-header">
      <div class="logo" @click="$router.push('/')">
        <el-icon size="28"><ShoppingCartFull /></el-icon>
        <span>电商平台</span>
      </div>
      <div class="nav-links">
        <router-link to="/">首页</router-link>
        <router-link to="/seckill">⚡ 秒杀</router-link>
        <router-link to="/products">商品</router-link>
        <router-link to="/cart">购物车 {{ cartCount > 0 ? '(' + cartCount + ')' : '' }}</router-link>
        <router-link to="/orders">我的订单</router-link>
      </div>
      <div class="user-info">
        <template v-if="store.isLoggedIn">
          <span>👤 {{ store.username }}</span>
          <el-button size="small" @click="handleLogout">退出</el-button>
        </template>
        <template v-else>
          <el-button size="small" type="primary" @click="$router.push('/login')">登录</el-button>
          <el-button size="small" @click="$router.push('/register')">注册</el-button>
        </template>
      </div>
    </header>
    <main class="main-content">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useCartStore } from '@/stores/cart'
import { ElMessage } from 'element-plus'

const router = useRouter()
const store = useUserStore()
const cartStore = useCartStore()
const cartCount = computed(() => cartStore.totalCount)

function handleLogout() {
  store.logout()
  ElMessage.success('已退出登录')
  router.push('/')
}
</script>
