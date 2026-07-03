<template>
  <div style="min-height:100vh; display:flex; align-items:center; justify-content:center; background:linear-gradient(135deg, #e4393c 0%, #c0392b 50%, #2c3e50 100%);">
    <div style="background:white; border-radius:12px; padding:40px; width:400px; box-shadow:0 10px 40px rgba(0,0,0,0.2);">
      <h2 style="text-align:center; font-size:26px; margin-bottom:8px;">欢迎登录</h2>
      <p style="text-align:center; color:#999; margin-bottom:32px;">电商平台 · 高并发分布式商城</p>
      <el-form :model="form" label-position="top">
        <el-form-item label="用户名"><el-input v-model="form.username" size="large" placeholder="请输入用户名" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="form.password" type="password" size="large" placeholder="请输入密码" show-password @keyup.enter="handleLogin" /></el-form-item>
        <el-button type="danger" size="large" style="width:100%; margin-top:8px;" @click="handleLogin" :loading="loading">登 录</el-button>
      </el-form>
      <p style="text-align:center; margin-top:20px; color:#999;">还没有账号？<router-link to="/register" style="color:#e4393c;">立即注册</router-link></p>
      <p style="text-align:center; margin-top:8px;"><el-button text size="small" @click="$router.push('/')">← 返回首页</el-button></p>
      <div style="margin-top:16px; padding:12px; background:#f5f7fa; border-radius:6px; font-size:12px; color:#999; text-align:center;">
        <p>测试账号: admin / 123456</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'

const router = useRouter()
const store = useUserStore()
const form = ref({ username: '', password: '' })
const loading = ref(false)

async function handleLogin() {
  if (!form.value.username || !form.value.password) { ElMessage.warning('请输入用户名和密码'); return }
  loading.value = true
  try {
    await store.login(form.value.username, form.value.password)
    ElMessage.success('登录成功!')
    router.push('/')
  } catch (e) {} finally { loading.value = false }
}
</script>
