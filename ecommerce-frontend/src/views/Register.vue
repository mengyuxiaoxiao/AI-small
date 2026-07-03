<template>
  <div style="min-height:100vh; display:flex; align-items:center; justify-content:center; background:linear-gradient(135deg, #e4393c, #c0392b, #2c3e50);">
    <div style="background:white; border-radius:12px; padding:40px; width:420px; box-shadow:0 10px 40px rgba(0,0,0,0.2);">
      <h2 style="text-align:center; font-size:26px; margin-bottom:8px;">用户注册</h2>
      <p style="text-align:center; color:#999; margin-bottom:32px;">加入电商平台，畅享购物体验</p>
      <el-form :model="form" label-position="top">
        <el-form-item label="用户名"><el-input v-model="form.username" size="large" placeholder="请输入用户名" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="form.password" type="password" size="large" placeholder="请输入密码" show-password /></el-form-item>
        <el-form-item label="昵称"><el-input v-model="form.nickname" size="large" placeholder="请输入昵称" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" size="large" placeholder="请输入手机号" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" size="large" placeholder="请输入邮箱" /></el-form-item>
        <el-button type="danger" size="large" style="width:100%; margin-top:8px;" @click="handleRegister" :loading="loading">注 册</el-button>
      </el-form>
      <p style="text-align:center; margin-top:20px; color:#999;">已有账号？<router-link to="/login" style="color:#e4393c;">立即登录</router-link></p>
      <p style="text-align:center; margin-top:8px;"><el-button text size="small" @click="$router.push('/')">← 返回首页</el-button></p>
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
const form = ref({ username: '', password: '', nickname: '', phone: '', email: '' })
const loading = ref(false)

async function handleRegister() {
  if (!form.value.username || !form.value.password) { ElMessage.warning('请填写必填项'); return }
  loading.value = true
  try {
    await store.register(form.value)
    ElMessage.success('注册成功，请登录!')
    router.push('/login')
  } catch (e) {} finally { loading.value = false }
}
</script>
