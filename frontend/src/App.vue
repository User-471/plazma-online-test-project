<script setup lang="ts">
import { defineAsyncComponent, nextTick, onMounted, ref, useTemplateRef } from 'vue'
import Button from 'primevue/button'
import OrderSummary from './OrderSummary.vue'
import OrderItems from './OrderItems.vue'
import PayerDetails from './PayerDetails.vue'
import { fetchOrder, type Order, type OrderState } from './order'

const SketchLink = import.meta.env.DEV || import.meta.env.MODE === 'sketch'
  ? defineAsyncComponent(() => import('./SketchLink.vue'))
  : undefined

const state = ref<OrderState>({ status: 'loading' })
const scenario = ref<Order['processingStatus']>('matching')
const title = ref<HTMLElement>()
const items = useTemplateRef('items')
let lastRequest = 0

async function loadOrder(restoreFocus = false) {
  const request = ++lastRequest
  state.value = { status: 'loading' }
  const result = await fetchOrder(scenario.value)
  if (request !== lastRequest) return
  state.value = result
  if (state.value.status === 'loaded') {
    document.title = 'Заявка № ' + state.value.order.number + ' · Plazma'
  }
  if (restoreFocus) {
    await nextTick()
    title.value?.focus()
  }
}

onMounted(loadOrder)
</script>

<template>
  <header class="topbar">
    <div class="wrap bar">
      <div class="brand"><img src="/mark.svg" alt="" width="34" height="34" />Plazma</div>
      <span class="cabinet">Кабинет покупателя</span>
      <label class="demo">
        Демо
        <select v-model="scenario" aria-label="Демосценарий заявки" @change="loadOrder()">
          <option value="received">Получена</option>
          <option value="matching">Подбираем товары</option>
          <option value="ready">Готово</option>
        </select>
      </label>
      <SketchLink v-if="SketchLink" />
    </div>
  </header>

  <main class="wrap" :aria-busy="state.status === 'loading'">
    <div v-if="state.status === 'loading'" class="notice panel" role="status">
      <span class="spinner" aria-hidden="true"></span>
      Загружаем заявку…
    </div>
    <div v-else-if="state.status === 'error'" class="notice panel" role="alert">
      <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="#b53f38"
           stroke-width="1.7" stroke-linecap="round" aria-hidden="true">
        <circle cx="12" cy="12" r="9" /><path d="M12 7v6m0 4h.01" />
      </svg>
      <h1 ref="title" tabindex="-1">{{ state.title }}</h1>
      <p>{{ state.message }}</p>
      <Button type="button" class="retry" @click="loadOrder(true)">Повторить запрос</Button>
    </div>
    <template v-else>
      <div class="heading">
        <h1 ref="title" tabindex="-1">Заявка № {{ state.order.number }}</h1>
        <Button type="button" class="refresh" @click="loadOrder(true)">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
               stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M21 4v6h-6M3 20v-6h6M4 9a8.5 8.5 0 0 1 14-3l3 4M20 15a8.5 8.5 0 0 1-14 3l-3-4" />
          </svg>
          Обновить
        </Button>
      </div>
      <OrderSummary :order="state.order" @show-unmatched="items?.showUnmatched()" />
      <PayerDetails :payer="state.order.payer" />
      <OrderItems ref="items" :order="state.order" />
    </template>
  </main>
</template>
