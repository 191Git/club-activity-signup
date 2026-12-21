<template>
  <div class="auth-page">
    <el-card class="auth-card" shadow="always">
      <div class="auth-head">
        <h2>登录</h2>
        <p class="text-muted">社团活动报名平台 · 开发环境账号密码见 README</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="onSubmit">
        <el-form-item label="账号" prop="username">
          <el-input v-model="form.username" placeholder="例如 zhangsan" clearable autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="开发环境默认 Test@1234"
            autocomplete="current-password"
            @keyup.enter="onSubmit"
          />
        </el-form-item>
        <el-button class="submit" type="primary" :loading="loading" @click="onSubmit">登录</el-button>
      </el-form>

      <div class="auth-foot">
        <span class="text-muted">还没有账号？</span>
        <router-link to="/register">立即注册</router-link>
      </div>

      <div class="demo-accounts">
        <div class="demo-title">演示账号（仅开发环境）</div>
        <ul class="demo-list">
          <li><b>学生账号</b>：zhangsan / Test@1234（普通用户，仅浏览报名组队）</li>
          <li><b>社团管理员</b>：admin / Test@1234（创建活动、提交审批）</li>
          <li><b>学校审批员</b>：school / Test@1234（王教务，仅审批活动，通过/驳回）</li>
          <li><b>超级管理员</b>：superadmin / admin@123（李鹏，全部权限）</li>
        </ul>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login } from '../api/auth'
import { useUserStore } from '../stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function onSubmit() {
  if (loading.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const res = await login({ username: form.username.trim(), password: form.password })
    userStore.setAuth(res.data)
    ElMessage.success(`欢迎回来，${res.data.user.realName || res.data.user.username}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    router.replace(redirect)
  } catch (e) {
    ElMessage.error(e.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  min-height: calc(100vh - 130px);
  display: grid;
  place-items: center;
}

.auth-card {
  width: 400px;
  border-radius: 14px;
}

.auth-head {
  margin-bottom: 18px;
}

.auth-head h2 {
  margin: 0 0 6px;
  color: #10243a;
}

.submit {
  width: 100%;
  margin-top: 6px;
}

.auth-foot {
  margin-top: 16px;
  display: flex;
  justify-content: center;
  gap: 6px;
  font-size: 14px;
}

.demo-accounts {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed #e6ebf2;
  font-size: 12.5px;
  color: #55677c;
}

.demo-title {
  font-weight: 600;
  color: #10243a;
  margin-bottom: 6px;
}

.demo-list {
  margin: 0;
  padding-left: 18px;
  line-height: 1.85;
}

.demo-list b {
  color: #2f5878;
}
</style>
