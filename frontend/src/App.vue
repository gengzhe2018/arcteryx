<script setup>
import { computed, onMounted, reactive, ref } from 'vue'

const apiBase = 'http://localhost:8080/api'
const activeView = ref('products')
const poolMenuOpen = ref(true)
const products = ref([])
const ips = ref([])
const purchases = ref([])
const accounts = ref([])
const productIdSearch = ref('')
const productNameSearch = ref('')
const purchaseNameSearch = ref('')
const purchaseStartDate = ref('')
const purchaseEndDate = ref('')
const ipSearch = ref('')
const accountSearch = ref('')
const showIpForm = ref(false)
const errorMessage = ref('')
const successMessage = ref('')
const importing = ref(false)
const buyingProductId = ref(null)
const ipFileInput = ref(null)
const accountFileInput = ref(null)

const ipForm = reactive({
  host: '',
  port: 1080,
  username: '',
  password: '',
  enabled: true
})

const pageTitle = computed(() => ({
  products: '商品列表',
  ips: 'IP 资源池',
  accounts: '账户资源池',
  purchases: '购买记录'
}[activeView.value]))

const pageDescription = computed(() => ({
  products: '查询商品信息并发起购买',
  ips: '查询、导入和管理 IP 资源',
  accounts: '查询和导入账户资源',
  purchases: '按购买时间和商品名称查询购买结果'
}[activeView.value]))

const filteredProducts = computed(() => products.value.filter(product => {
  const id = String(product.id ?? product.productId ?? '')
  const name = String(product.productName ?? product.name ?? '').toLowerCase()
  return id.includes(productIdSearch.value.trim()) &&
    name.includes(productNameSearch.value.trim().toLowerCase())
}))

const filteredPurchases = computed(() => purchases.value.filter(purchase => {
  const name = String(purchase.productName ?? purchase.product?.productName ?? '').toLowerCase()
  const purchaseDate = String(purchase.purchaseTime ?? purchase.purchasedAt ?? purchase.createdAt ?? '').slice(0, 10)
  return name.includes(purchaseNameSearch.value.trim().toLowerCase()) &&
    (!purchaseStartDate.value || purchaseDate >= purchaseStartDate.value) &&
    (!purchaseEndDate.value || purchaseDate <= purchaseEndDate.value)
}))

const filteredIps = computed(() => {
  const query = ipSearch.value.trim().toLowerCase()
  if (!query) return ips.value
  return ips.value.filter(ip =>
    [ip.host, ip.port, ip.username, ip.enabled ? '启用' : '停用']
      .some(value => String(value ?? '').toLowerCase().includes(query))
  )
})

const filteredAccounts = computed(() => {
  const query = accountSearch.value.trim().toLowerCase()
  if (!query) return accounts.value
  return accounts.value.filter(account =>
    [account.username, account.status]
      .some(value => String(value ?? '').toLowerCase().includes(query))
  )
})

function clearMessages() {
  errorMessage.value = ''
  successMessage.value = ''
}

async function requestJson(url, options) {
  const response = await fetch(url, options)
  if (!response.ok) {
    const detail = await response.text()
    throw new Error(detail || `请求失败（HTTP ${response.status}）`)
  }
  if (response.status === 204) return null
  return response.json()
}

async function loadIps() {
  ips.value = await requestJson(`${apiBase}/ips`)
}

async function loadProducts() {
  const result = await requestJson(`${apiBase}/product`)
  if (!Array.isArray(result)) {
    throw new Error('商品列表接口应返回数组。')
  }
  if (result.length && result.every(item =>
    item.productCode == null && item.price == null && item.stock == null &&
    item.description == null && item.imageUrl == null && item.image == null
  )) {
    throw new Error('当前 /api/product 返回的数据不是商品列表格式，请检查后端接口。')
  }
  products.value = result
}

async function loadPurchases() {
  purchases.value = await requestJson(`${apiBase}/purchases`)
}

async function loadData() {
  clearMessages()
  const loaders = [
    { label: 'IP 资源', load: loadIps },
    { label: '商品列表', load: loadProducts },
    { label: '购买记录', load: loadPurchases }
  ]
  const results = await Promise.allSettled(loaders.map(({ load }) => load()))
  const errors = results.flatMap((result, index) =>
    result.status === 'rejected'
      ? [`${loaders[index].label}加载失败：${result.reason.message}`]
      : []
  )
  if (errors.length) {
    errorMessage.value = errors.join('；')
  }
}

async function addIp() {
  clearMessages()
  try {
    await requestJson(`${apiBase}/ips`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(ipForm)
    })
    Object.assign(ipForm, { host: '', port: 1080, username: '', password: '', enabled: true })
    showIpForm.value = false
    await loadIps()
    successMessage.value = 'IP 已添加。'
  } catch (error) {
    errorMessage.value = `添加 IP 失败：${error.message}`
  }
}

async function removeIp(id) {
  clearMessages()
  try {
    await requestJson(`${apiBase}/ips/${id}`, { method: 'DELETE' })
    await loadIps()
    successMessage.value = 'IP 已删除。'
  } catch (error) {
    errorMessage.value = `删除 IP 失败：${error.message}`
  }
}

async function buyProduct(product) {
  const productId = product.id ?? product.productId
  if (!window.confirm(`确认购买「${product.productName ?? product.name}」吗？`)) return
  clearMessages()
  buyingProductId.value = productId
  try {
    const result = await requestJson(`${apiBase}/product/buy`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ productId, quantity: 1 })
    })
    const success = result?.success === true || ['SUCCESS', '成功'].includes(result?.status)
    if (success) {
      successMessage.value = `购买成功：${result?.message || result?.orderNo || '请求已完成'}`
    } else {
      errorMessage.value = `购买未成功：${result?.message || result?.status || '接口未返回成功状态'}`
    }
    try {
      await loadPurchases()
    } catch (error) {
      errorMessage.value = `购买已${success ? '完成' : '返回'}，但刷新购买记录失败：${error.message}`
    }
  } catch (error) {
    errorMessage.value = `购买请求失败：${error.message}`
  } finally {
    buyingProductId.value = null
  }
}

function parseCsv(text) {
  const rows = []
  let row = []
  let field = ''
  let quoted = false
  const input = text.replace(/^\uFEFF/, '')

  for (let index = 0; index < input.length; index += 1) {
    const char = input[index]
    if (char === '"') {
      if (quoted && input[index + 1] === '"') {
        field += '"'
        index += 1
      } else {
        quoted = !quoted
      }
    } else if (char === ',' && !quoted) {
      row.push(field.trim())
      field = ''
    } else if ((char === '\n' || char === '\r') && !quoted) {
      if (char === '\r' && input[index + 1] === '\n') index += 1
      row.push(field.trim())
      if (row.some(value => value !== '')) rows.push(row)
      row = []
      field = ''
    } else {
      field += char
    }
  }
  if (quoted) throw new Error('CSV 文件包含未闭合的引号。')
  row.push(field.trim())
  if (row.some(value => value !== '')) rows.push(row)
  return rows
}

function getCsvRecords(text, requiredHeaders) {
  const rows = parseCsv(text)
  if (rows.length < 2) throw new Error('CSV 文件需要包含表头和至少一条数据。')
  const headers = rows[0].map(header => header.toLowerCase())
  const missingHeaders = requiredHeaders.filter(header => !headers.includes(header))
  if (missingHeaders.length) {
    throw new Error(`CSV 缺少必需列：${missingHeaders.join(', ')}`)
  }
  return rows.slice(1).map((cells, rowIndex) => {
    const record = Object.fromEntries(headers.map((header, index) => [header, cells[index] ?? '']))
    return { record, line: rowIndex + 2 }
  })
}

async function importIps(event) {
  const [file] = event.target.files ?? []
  event.target.value = ''
  if (!file) return
  clearMessages()
  importing.value = true
  try {
    const records = getCsvRecords(await file.text(), ['host', 'port'])
    const validRecords = records.map(({ record, line }) => {
      const port = Number(record.port)
      if (!record.host || !Number.isInteger(port) || port < 1 || port > 65535) {
        throw new Error(`第 ${line} 行 IP 地址或端口无效。`)
      }
      return {
        host: record.host,
        port,
        username: record.username || '',
        password: record.password || '',
        enabled: !['false', '0', '停用'].includes((record.enabled || 'true').toLowerCase())
      }
    })

    let imported = 0
    const failures = []
    for (const ip of validRecords) {
      try {
        await requestJson(`${apiBase}/ips`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(ip)
        })
        imported += 1
      } catch (error) {
        failures.push(`${ip.host}:${ip.port}（${error.message}）`)
      }
    }
    await loadIps()
    if (failures.length) {
      errorMessage.value = `成功导入 ${imported} 条，${failures.length} 条失败：${failures.join('；')}`
    } else {
      successMessage.value = `成功导入 ${imported} 条 IP。`
    }
  } catch (error) {
    errorMessage.value = `导入 IP 失败：${error.message}`
  } finally {
    importing.value = false
  }
}

async function importAccounts(event) {
  const [file] = event.target.files ?? []
  event.target.value = ''
  if (!file) return
  clearMessages()
  importing.value = true
  try {
    const records = getCsvRecords(await file.text(), ['username', 'password'])
      .map(({ record, line }) => {
        if (!record.username) throw new Error(`第 ${line} 行账号不能为空。`)
        return {
          id: `${Date.now()}-${line}-${Math.random()}`,
          username: record.username,
          password: record.password,
          status: record.status || '启用'
        }
      })
    accounts.value = [...accounts.value, ...records]
    successMessage.value = `成功导入 ${records.length} 条账户。账户数据仅保存在当前页面会话中。`
  } catch (error) {
    errorMessage.value = `导入账户失败：${error.message}`
  } finally {
    importing.value = false
  }
}

onMounted(loadData)
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <a class="brand" href="#" @click.prevent="activeView = 'products'">
        <span class="brand-mark">A</span>
        <span>
          <strong>ARCTERYX</strong>
          <small>管理控制台</small>
        </span>
      </a>

      <p class="nav-caption">工作台</p>
      <nav class="navigation" aria-label="主菜单">
        <button
          :class="['nav-item', { active: activeView === 'products' }]"
          @click="activeView = 'products'"
        >
          <span class="nav-icon">▦</span>
          <span>商品列表</span>
        </button>
        <button class="nav-item nav-parent" :aria-expanded="poolMenuOpen" @click="poolMenuOpen = !poolMenuOpen">
          <span class="nav-icon">▤</span>
          <span>资源池</span>
          <span class="nav-chevron">{{ poolMenuOpen ? '⌄' : '›' }}</span>
        </button>
        <div v-if="poolMenuOpen" class="sub-navigation">
          <button :class="['nav-subitem', { active: activeView === 'ips' }]" @click="activeView = 'ips'">
            <span class="sub-dot"></span>
            IP 资源池
          </button>
          <button :class="['nav-subitem', { active: activeView === 'accounts' }]" @click="activeView = 'accounts'">
            <span class="sub-dot"></span>
            账户资源池
          </button>
        </div>
        <button
          :class="['nav-item', { active: activeView === 'purchases' }]"
          @click="activeView = 'purchases'"
        >
          <span class="nav-icon">◷</span>
          <span>购买记录</span>
        </button>
      </nav>

      <div class="sidebar-footer">
        <span class="footer-status"></span>
        <span>控制台已就绪</span>
      </div>
    </aside>

    <main class="main-content">
      <header class="topbar">
        <div class="breadcrumb">控制台 <span>/</span> {{ pageTitle }}</div>
        <div class="user-chip"><span class="user-avatar">A</span> 管理员</div>
      </header>

      <section class="content">
        <div class="page-heading">
          <div>
            <p class="eyebrow">ARCTERYX CONSOLE</p>
            <h1>{{ pageTitle }}</h1>
            <p class="page-description">{{ pageDescription }}</p>
          </div>
          <span class="status-pill"><span></span>系统就绪</span>
        </div>

        <div v-if="errorMessage" class="notice error-notice" role="alert">{{ errorMessage }}</div>
        <div v-if="successMessage" class="notice success-notice" role="status">{{ successMessage }}</div>

        <section v-if="activeView === 'products'" class="panel">
          <div class="panel-heading">
            <div>
              <h2>商品信息</h2>
              <p>根据商品 ID 或名称筛选，并从列表发起购买</p>
            </div>
            <span class="count-label">{{ filteredProducts.length }} / {{ products.length }} 件</span>
          </div>
          <form class="filter-toolbar" @submit.prevent>
            <label class="filter-field">
              <span>商品 ID</span>
              <input v-model="productIdSearch" placeholder="输入商品 ID" />
            </label>
            <label class="filter-field">
              <span>商品名称</span>
              <input v-model="productNameSearch" placeholder="输入商品名称" />
            </label>
            <button class="button secondary-button" type="button" @click="productIdSearch = ''; productNameSearch = ''">重置</button>
          </form>
          <div class="table-wrap">
            <table>
              <thead>
                <tr><th>商品 ID</th><th>商品名称</th><th>价格</th><th>描述</th><th>图片</th><th>状态</th><th>操作</th></tr>
              </thead>
              <tbody>
                <tr v-for="product in filteredProducts" :key="product.id ?? product.productId">
                  <td>{{ product.id ?? product.productId ?? '—' }}</td>
                  <td class="primary-cell">{{ product.productName ?? product.name ?? '—' }}</td>
                  <td>{{ product.price == null ? '—' : `¥${Number(product.price).toFixed(2)}` }}</td>
                  <td class="description-cell" :title="product.description">{{ product.description || '—' }}</td>
                  <td>
                    <img
                      v-if="product.imageUrl || product.image"
                      class="product-thumbnail"
                      :src="product.imageUrl || product.image"
                      :alt="product.productName ?? product.name ?? '商品图片'"
                    />
                    <span v-else class="muted-cell">暂无图片</span>
                  </td>
                  <td>
                    <span :class="['badge', ['在售', '上架', 'ACTIVE', 'ON_SALE'].includes(product.status) ? 'on' : 'off']">
                      {{ product.status || '—' }}
                    </span>
                  </td>
                  <td>
                    <button class="button primary-button table-action" :disabled="buyingProductId === (product.id ?? product.productId)" @click="buyProduct(product)">
                      {{ buyingProductId === (product.id ?? product.productId) ? '购买中…' : '购买' }}
                    </button>
                  </td>
                </tr>
                <tr v-if="!filteredProducts.length">
                  <td colspan="7" class="empty-state">{{ products.length ? '没有符合条件的商品' : '暂无商品数据' }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section v-else-if="activeView === 'purchases'" class="panel">
          <div class="panel-heading">
            <div>
              <h2>购买记录</h2>
              <p>查询商品购买时间、资源使用情况和购买结果</p>
            </div>
            <span class="count-label">{{ filteredPurchases.length }} / {{ purchases.length }} 条</span>
          </div>
          <form class="filter-toolbar purchase-filters" @submit.prevent>
            <label class="filter-field">
              <span>开始日期</span>
              <input v-model="purchaseStartDate" type="date" />
            </label>
            <label class="filter-field">
              <span>结束日期</span>
              <input v-model="purchaseEndDate" type="date" />
            </label>
            <label class="filter-field product-name-filter">
              <span>商品名称</span>
              <input v-model="purchaseNameSearch" placeholder="输入商品名称" />
            </label>
            <button class="button secondary-button" type="button" @click="purchaseStartDate = ''; purchaseEndDate = ''; purchaseNameSearch = ''">重置</button>
          </form>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>商品 ID</th><th>商品名称</th><th>购买时间</th>
                  <th>收货地址</th><th>账户</th><th>购买 IP</th><th>失败次数</th><th>成功次数</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="purchase in filteredPurchases" :key="purchase.id">
                  <td>{{ purchase.productId ?? purchase.product?.id ?? '—' }}</td>
                  <td class="primary-cell">{{ purchase.productName ?? purchase.product?.productName ?? '—' }}</td>
                  <td>{{ purchase.purchaseTime ?? purchase.purchasedAt ?? purchase.createdAt ?? '—' }}</td>
                  <td class="description-cell" :title="purchase.address ?? purchase.userAddress ?? purchase.user?.address">
                    {{ purchase.address ?? purchase.userAddress ?? purchase.user?.address ?? '—' }}
                  </td>
                  <td>{{ purchase.account ?? purchase.username ?? purchase.user?.username ?? '—' }}</td>
                  <td>{{ purchase.purchaseIp ?? purchase.ip ?? purchase.ipHost ?? purchase.ipResource?.host ?? '—' }}</td>
                  <td>{{ purchase.failureCount ?? purchase.failedCount ?? purchase.failedAttempts ?? '—' }}</td>
                  <td>{{ purchase.successCount ?? purchase.successfulCount ?? '—' }}</td>
                </tr>
                <tr v-if="!filteredPurchases.length">
                  <td colspan="8" class="empty-state">{{ purchases.length ? '没有符合条件的购买记录' : '暂无购买记录' }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section v-else-if="activeView === 'ips'" class="panel">
          <div class="panel-heading">
            <div>
              <h2>IP 资源列表</h2>
              <p>支持按地址、端口、账号或状态查询</p>
            </div>
            <span class="count-label">{{ filteredIps.length }} / {{ ips.length }} 条</span>
          </div>

          <div class="toolbar">
            <label class="search-box">
              <span aria-hidden="true">⌕</span>
              <input v-model="ipSearch" placeholder="搜索 IP 地址、端口或状态" />
            </label>
            <div class="toolbar-actions">
              <button class="button secondary-button" :disabled="importing" @click="ipFileInput?.click()">
                {{ importing ? '正在导入…' : '导入 CSV' }}
              </button>
              <input ref="ipFileInput" class="visually-hidden" type="file" accept=".csv,text/csv" @change="importIps" />
              <button class="button primary-button" @click="showIpForm = !showIpForm">
                {{ showIpForm ? '取消' : '+ 添加 IP' }}
              </button>
            </div>
          </div>
          <p class="import-hint">CSV 表头：host, port, username, password, enabled（必填：host、port）</p>

          <form v-if="showIpForm" class="inline-form" @submit.prevent="addIp">
            <input v-model="ipForm.host" required placeholder="IP 地址或域名" />
            <input v-model.number="ipForm.port" required type="number" min="1" max="65535" placeholder="端口" />
            <input v-model="ipForm.username" placeholder="账号（可选）" />
            <input v-model="ipForm.password" type="password" placeholder="密码（可选）" />
            <button class="button primary-button" type="submit">保存 IP</button>
          </form>

          <div class="table-wrap">
            <table>
              <thead>
                <tr><th>IP 地址</th><th>端口</th><th>账号</th><th>状态</th><th>使用次数</th><th>操作</th></tr>
              </thead>
              <tbody>
                <tr v-for="ip in filteredIps" :key="ip.id">
                  <td class="primary-cell">{{ ip.host }}</td>
                  <td>{{ ip.port }}</td>
                  <td>{{ ip.username || '—' }}</td>
                  <td><span :class="['badge', ip.enabled ? 'on' : 'off']">{{ ip.enabled ? '启用' : '停用' }}</span></td>
                  <td>{{ ip.useCount ?? 0 }}</td>
                  <td><button class="text-button danger-text" @click="removeIp(ip.id)">删除</button></td>
                </tr>
                <tr v-if="!filteredIps.length">
                  <td colspan="6" class="empty-state">{{ ipSearch ? '没有符合条件的 IP' : '暂无 IP 资源，请导入或添加' }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section v-else class="panel">
          <div class="panel-heading">
            <div>
              <h2>账户资源列表</h2>
              <p>支持按账号或状态查询</p>
            </div>
            <span class="count-label">{{ filteredAccounts.length }} / {{ accounts.length }} 条</span>
          </div>

          <div class="toolbar">
            <label class="search-box">
              <span aria-hidden="true">⌕</span>
              <input v-model="accountSearch" placeholder="搜索账号或状态" />
            </label>
            <div class="toolbar-actions">
              <button class="button primary-button" :disabled="importing" @click="accountFileInput?.click()">
                {{ importing ? '正在导入…' : '导入 CSV' }}
              </button>
              <input ref="accountFileInput" class="visually-hidden" type="file" accept=".csv,text/csv" @change="importAccounts" />
            </div>
          </div>
          <p class="import-hint">CSV 表头：username, password, status（必填：username、password）。当前账户数据仅在页面会话中保留。</p>

          <div class="table-wrap">
            <table>
              <thead>
                <tr><th>账号</th><th>密码</th><th>状态</th></tr>
              </thead>
              <tbody>
                <tr v-for="account in filteredAccounts" :key="account.id">
                  <td class="primary-cell">{{ account.username }}</td>
                  <td class="masked-value">••••••••</td>
                  <td><span :class="['badge', account.status === '启用' ? 'on' : 'off']">{{ account.status }}</span></td>
                </tr>
                <tr v-if="!filteredAccounts.length">
                  <td colspan="3" class="empty-state">{{ accountSearch ? '没有符合条件的账户' : '暂无账户资源，请导入 CSV' }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </section>
    </main>
  </div>
</template>
