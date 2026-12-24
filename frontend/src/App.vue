<template>
  <router-view />
</template>

<script setup>
// 根组件：仅承载路由出口
</script>

<style>
:root {
  --rehab-bg: #f4f6f7;
  --rehab-ink: #202c2e;
  --rehab-muted: #56666a;
  --rehab-line: #dce3e5;
  --rehab-green: #176b56;
  --rehab-tint: #e8f4ee;
  --el-color-primary: #176b56;
  --el-color-primary-light-3: #588f80;
  --el-color-primary-light-5: #8ab3a7;
  --el-color-primary-light-7: #b9d5ca;
  --el-color-primary-light-8: #d1e5dc;
  --el-color-primary-light-9: #e8f4ee;
  --el-color-primary-dark-2: #115142;
  --el-text-color-primary: #182e2a;
  --el-text-color-regular: #3e5750;
  --el-border-radius-base: 5px;
}

html,
body,
#app {
  height: 100%;
  margin: 0;
  padding: 0;
  font-family: 'Instrument Sans', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei', sans-serif;
  color: var(--rehab-ink);
  background: var(--rehab-bg);
}

* {
  box-sizing: border-box;
}

button, input {
  font: inherit;
}

button:focus-visible, a:focus-visible {
  outline: 2px solid var(--rehab-green);
  outline-offset: 3px;
}

.page {
  padding: 16px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 14px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
