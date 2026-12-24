<template>
  <main class="login-page">
    <section class="login-content" aria-labelledby="form-title">
      <header class="login-brand">
        <span class="brand-icon"><el-icon :size="21"><FirstAidKit /></el-icon></span>
        <div>
          <h1>康复管理平台</h1>
          <p>治疗计划与居家训练</p>
        </div>
      </header>
      <div class="login-card">
        <h2 id="form-title">{{ registering ? '注册患者账号' : '账号登录' }}</h2>
        <p v-if="registering" class="form-description">注册后，请联系治疗师建档并分配训练计划。</p>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          size="large"
          @submit.prevent="onSubmit"
        >
          <el-form-item label="用户名" prop="username">
            <el-input ref="usernameRef" v-model.trim="form.username" placeholder="请输入用户名"
              :prefix-icon="User" autocomplete="username" :maxlength="registering ? 50 : undefined" />
          </el-form-item>
          <el-form-item v-if="registering" label="姓名" prop="realName">
            <el-input v-model.trim="form.realName" placeholder="请输入姓名"
              :prefix-icon="Postcard" autocomplete="name" maxlength="50" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              ref="passwordRef"
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码"
              :prefix-icon="Lock"
              :autocomplete="registering ? 'new-password' : 'current-password'"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" native-type="submit" class="login-btn" :loading="loading">
              {{ registering ? '创建账号' : '登录' }}
            </el-button>
          </el-form-item>
        </el-form>

        <p class="mode-switch">
          {{ registering ? '已有账号？' : '还没有患者账号？' }}
          <button type="button" :disabled="loading" @click="setMode(!registering)">
            {{ registering ? '返回登录' : '注册患者账号' }}
          </button>
        </p>

        <details v-if="!registering" class="demo-accounts">
          <summary>查看答辩演示账号</summary>
          <dl>
            <div><dt>管理员</dt><dd>admin</dd></div>
            <div><dt>治疗师</dt><dd>therapist01</dd></div>
            <div><dt>患者</dt><dd>patient01</dd></div>
          </dl>
          <p>演示密码均为 <code>123456</code></p>
        </details>
      </div>
    </section>
  </main>
</template>

<script setup>
import { nextTick, reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Postcard } from '@element-plus/icons-vue'
import { register } from '@/api'
import { useUserStore } from '@/store/user'

const router = useRouter()
const route = useRoute()
const store = useUserStore()

const formRef = ref(null)
const usernameRef = ref(null)
const passwordRef = ref(null)
const registering = ref(false)
const loading = ref(false)
const form = reactive({ username: '', password: '', realName: '' })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  password: [{ required: true, whitespace: true, message: '请输入密码', trigger: 'blur' }]
}

async function setMode(next, focusPassword = false) {
  registering.value = next
  form.password = ''
  form.realName = ''
  await nextTick()
  formRef.value?.clearValidate()
  if (focusPassword) passwordRef.value?.focus()
  else usernameRef.value?.focus()
}

async function onSubmit() {
  if (loading.value) return
  loading.value = true
  try {
    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) return
    const { username, password, realName } = form
    if (registering.value) {
      await register({ username, password, realName })
      ElMessage.success('注册成功，请登录')
      await setMode(false, true)
      return
    }
    await store.login({ username, password })
    ElMessage.success('登录成功')
    await router.push(route.query.redirect || '/dashboard')
  } catch {
    // 请求错误由拦截器提示。
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  display: grid;
  min-height: 100dvh;
  place-items: center;
  padding: 30px 16px;
  background: #f2f5f5;
}
.login-content {
  width: min(100%, 420px);
  border: 1px solid var(--rehab-line);
  border-radius: 7px;
  background: #fff;
}
.login-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 25px;
  background: #f9fbfa;
  border-bottom: 1px solid var(--rehab-line);
  border-radius: 7px 7px 0 0;
}
.brand-icon {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border: 1px solid #d8e6df;
  border-radius: 5px;
  background: var(--rehab-tint);
  color: var(--rehab-green);
}
.login-brand h1 { margin: 0; font-size: 17px; font-weight: 700; }
.login-brand p { margin: 3px 0 0; color: var(--rehab-muted); font-size: 12px; }
.login-card { padding: 21px 25px 24px; }
.login-card h2 { margin: 0 0 18px; font-size: 20px; font-weight: 650; }
.form-description { margin: -8px 0 18px; color: var(--rehab-muted); font-size: 13px; line-height: 1.55; }
.login-card :deep(.el-form-item__label) { font-weight: 600; }
.login-btn { width: 100%; font-weight: 650; }
.mode-switch, .demo-accounts { color: var(--rehab-muted); font-size: 13px; }
.mode-switch { margin: 0; }
.mode-switch button {
  border: 0;
  padding: 4px;
  border-radius: 4px;
  background: transparent;
  color: var(--rehab-green);
  font-size: 13px;
  cursor: pointer;
}
.mode-switch button:hover { background: var(--rehab-tint); }
.demo-accounts { margin-top: 15px; border-top: 1px solid var(--rehab-line); padding-top: 12px; }
.demo-accounts summary { width: fit-content; cursor: pointer; color: var(--rehab-green); }
.demo-accounts dl { display: grid; gap: 7px; margin: 10px 0 6px; }
.demo-accounts dl div { display: flex; gap: 12px; }
.demo-accounts dt { min-width: 42px; }
.demo-accounts dd { margin: 0; color: var(--rehab-ink); }
.demo-accounts p { margin: 0; }
</style>
