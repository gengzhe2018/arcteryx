<script setup>
import { computed, onMounted, reactive, ref } from 'vue'

const apiBase = 'http://localhost:8080/api'
const ips = ref([])
const purchases = ref([])
const ipForm = reactive({
  host: '',
  port: 1080,
  username: '',
  password: '',
  enabled: true
})

const resultForm = reactive({
  productName: '',
  status: '成功',
  message: ''
})

const ipCount = computed(() => ips.value.length)
const enabledCount = computed(() => ips.value.filter(ip => ip.enabled).length)

async function loadData() {
  const [ipResponse, purchaseResponse] = await Promise.all([
    fetch(`${apiBase}/ips`),
    fetch(`${apiBase}/purchases`)
  ])
  ips.value = await ipResponse.json()
  purchases.value = await purchaseResponse.json()
}

async function addIp() {
  await fetch(`${apiBase}/ips`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(ipForm)
  })
  Object.assign(ipForm, { host: '', port: 1080, username: '', password: '', enabled: true })
  await loadData()
}

async function removeIp(id) {
  await fetch(`${apiBase}/ips/${id}`, { method: 'DELETE' })
  await loadData()
}

async function recordUse(id) {
  await fetch(`${apiBase}/ips/${id}/use`, { method: 'POST' })
  await loadData()
}

async function addPurchaseResult() {
  await fetch(`${apiBase}/purchases`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(resultForm)
  })
  Object.assign(resultForm, { productName: '', status: '成功', message: '' })
  await loadData()
}

onMounted(loadData)
</script>

<template>
  <main class="page">
    <header class="header">
      <div>
        <p class="eyebrow">ARCTERYX CONSOLE</p>
        <h1>商品监控与购买控制台</h1>
      </div>
      <span class="status-dot">系统就绪</span>
    </header>

    <section class="metrics">
      <article><strong>{{ ipCount }}</strong><span>IP 总数</span></article>
      <article><strong>{{ enabledCount }}</strong><span>启用中</span></article>
      <article><strong>{{ purchases.length }}</strong><span>购买记录</span></article>
    </section>

    <section class="grid">
      <article class="card">
        <h2>IP 资源池</h2>
        <form class="form" @submit.prevent="addIp">
          <input v-model="ipForm.host" required placeholder="IP 地址或域名" />
          <input v-model.number="ipForm.port" required type="number" placeholder="端口" />
          <input v-model="ipForm.username" placeholder="账号（可选）" />
          <input v-model="ipForm.password" type="password" placeholder="密码（可选）" />
          <button type="submit">录入 IP</button>
        </form>
        <div class="table-wrap">
          <table>
            <thead><tr><th>地址</th><th>端口</th><th>状态</th><th>使用次数</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="ip in ips" :key="ip.id">
                <td>{{ ip.host }}</td><td>{{ ip.port }}</td>
                <td><span :class="['badge', ip.enabled ? 'on' : 'off']">{{ ip.enabled ? '启用' : '停用' }}</span></td>
                <td>{{ ip.useCount }}</td>
                <td class="actions">
                  <button class="ghost" @click="recordUse(ip.id)">计数</button>
                  <button class="danger" @click="removeIp(ip.id)">删除</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </article>

      <article class="card">
        <h2>购买结果记录</h2>
        <form class="form" @submit.prevent="addPurchaseResult">
          <input v-model="resultForm.productName" required placeholder="商品名称或 SKU" />
          <select v-model="resultForm.status">
            <option>成功</option><option>失败</option><option>等待验证</option>
          </select>
          <input v-model="resultForm.message" placeholder="结果说明" />
          <button type="submit">新增记录</button>
        </form>
        <div class="result-list">
          <article v-for="item in purchases" :key="item.id" class="result">
            <div><strong>{{ item.productName }}</strong><small>{{ item.createdAt }}</small></div>
            <span :class="['badge', item.status === '成功' ? 'on' : 'off']">{{ item.status }}</span>
          </article>
        </div>
      </article>
    </section>
  </main>
</template>
