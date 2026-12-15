<template>
  <div class="auth-page">
    <el-card class="auth-card" shadow="always">
      <div class="auth-head">
        <h2>注册</h2>
        <p class="text-muted">注册后自动登录；角色由平台分配（默认普通用户）</p>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="onSubmit">
        <el-form-item label="学号" prop="username">
          <el-input v-model="form.username" placeholder="如 20242122060" clearable />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="6-30 位" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" show-password placeholder="再输入一次密码" />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="仅管理员与活动负责人可见" />
        </el-form-item>
        <el-button class="submit" type="primary" :loading="loading" @click="onSubmit">注册并登录</el-button>
      </el-form>

      <div class="auth-foot">
        <span class="text-muted">已有账号？</span>
        <router-link to="/login">返回登录</router-link>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '../api/auth'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)
const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: ''
})

const rules = {
  username: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { min: 3, max: 20, message: '学号长度需在 3-20 个字符之间', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 30, message: '密码长度需在 6-30 个字符之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== form.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }]
}

async function onSubmit() {
  if (loading.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const studentNo = form.username.trim()
    const res = await register({
      username: studentNo,
      password: form.password,
      realName: form.realName.trim(),
      studentNo
    })
    userStore.setAuth(res.data)
    ElMessage.success('注册成功，已自动登录')
    router.replace('/')
  } catch (e) {
    ElMessage.error(e.message || '注册失败')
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
  padding: 20px 0;
}

.auth-card {
  width: 440px;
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
</style>
