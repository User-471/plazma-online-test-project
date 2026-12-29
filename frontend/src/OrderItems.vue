<script setup lang="ts">
import { computed, ref, useTemplateRef } from 'vue'
import { formatPrice, positionCount, type Order, type OrderItem } from './order'

const { order } = defineProps<{ order: Order }>()
type Filter = 'all' | OrderItem['status']
const filter = ref<Filter>('all')
const section = useTemplateRef('section')
const remaining = computed<{ id: 'unavailable' | 'pending'; label: string }>(() => order.processingStatus === 'ready'
  ? { id: 'unavailable', label: 'Без предложения' }
  : { id: 'pending', label: 'В подборе' })
const filters = computed(() => [
  { id: 'all', label: 'Все', count: order.totalCount },
  { id: 'matched', label: 'Подобраны', count: order.processedCount },
  { ...remaining.value, count: order.totalCount - order.processedCount },
] as const)
const visibleItems = computed(() => filter.value === 'all'
  ? order.items
  : order.items.filter(item => item.status === filter.value))

function showUnmatched() {
  filter.value = remaining.value.id
  section.value?.querySelector<HTMLButtonElement>(`[value="${filter.value}"]`)?.focus({ preventScroll: true })
  section.value?.scrollIntoView({ block: 'start' })
}

defineExpose({ showUnmatched })
</script>

<template>
  <section id="order-items" ref="section" class="items panel" aria-labelledby="items-title">
    <div class="items-header">
      <h2 id="items-title">Позиции заявки</h2>
      <div v-if="order.processingStatus !== 'received'" class="filters" role="group" aria-label="Фильтр по статусу подбора">
        <button v-for="option in filters" :key="option.id" type="button" :value="option.id"
                :aria-pressed="filter === option.id" aria-controls="positions"
                @click="filter = option.id">
          {{ option.label }} <span>{{ option.count }}</span>
        </button>
      </div>
    </div>

    <p class="result" role="status">В списке {{ visibleItems.length }} из {{ order.totalCount }} позиций</p>
    <table v-if="visibleItems.length" id="positions" aria-labelledby="items-title">
      <thead>
        <tr>
          <th scope="col">№</th>
          <th scope="col">Ваша заявка</th>
          <th scope="col">Предложение поставщика</th>
          <th scope="col" class="number">Кол-во</th>
          <th scope="col" class="number">Цена за ед.</th>
          <th scope="col" class="number">Сумма</th>
          <th scope="col">Отгрузка</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in visibleItems" :key="item.id" :class="{ waiting: item.status !== 'matched' && order.processingStatus !== 'received' }">
          <th scope="row"><span class="label" aria-hidden="true">Позиция № </span>{{ item.id }}</th>
          <td class="request">
            <span class="label" aria-hidden="true">Ваша заявка</span>
            {{ item.clientName }}
          </td>
          <td class="offer">
            <span class="label" aria-hidden="true">Предложение поставщика</span>
            <template v-if="item.status === 'matched'">
              <strong>{{ item.supplierName }}</strong>
              <small>Артикул {{ item.supplierSku }}</small>
            </template>
            <span v-else-if="order.processingStatus === 'received'">Ожидает подбора</span>
            <span v-else class="waiting-label">{{ remaining.label }}</span>
          </td>
          <td class="number quantity">
            <span class="label" aria-hidden="true">Кол-во</span>
            {{ item.quantity }}&nbsp;{{ item.unit }}
          </td>
          <template v-if="item.status === 'matched'">
            <td class="number price">
              <span class="label" aria-hidden="true">Цена за ед.</span>
              {{ formatPrice(item.unitPriceKopecks) }}
            </td>
            <td class="number subtotal">
              <span class="label" aria-hidden="true">Сумма</span>
              {{ formatPrice(item.lineTotalKopecks) }}
            </td>
            <td class="shipping">
              <span class="label" aria-hidden="true">Отгрузка</span>
              {{ item.shippingEta ?? 'Срок уточняется' }}
            </td>
          </template>
          <td v-else class="waiting-note" colspan="3">
            <template v-if="order.processingStatus === 'received'">Цена и срок появятся после подбора.</template>
            <template v-else-if="item.status === 'unavailable'">Поставщик не нашёл товар. В счёт не входит.</template>
            <template v-else>Уточняем цену и срок отгрузки. В счёт пока не входит.</template>
          </td>
        </tr>
      </tbody>
    </table>
    <p v-else id="positions" class="empty">В этой группе пока нет позиций.</p>

    <div v-if="order.totalKopecks !== null && filter !== remaining.id" class="invoice-total">
      <span>Итого за {{ positionCount(order.processedCount) }}</span>
      <strong>{{ formatPrice(order.totalKopecks) }}</strong>
    </div>
  </section>
</template>

<style scoped>
.items { margin-top: 20px; scroll-margin-top: 16px; }
.items-header, .invoice-total {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  padding: 22px var(--gap);
}
.items-header h2 { font-size: clamp(21px, 2vw, 24px); }
.filters { display: flex; flex-wrap: wrap; gap: 4px; }
.filters button {
  min-height: 44px;
  padding: 9px 14px;
  border: 1px solid transparent;
  background: transparent;
  border-radius: 11px;
  color: var(--muted);
  font-size: 14px;
  font-weight: 600;
}
.filters button:hover { background: #f5f4fc; }
.filters button[aria-pressed="true"] { background: #eeebff; border-color: #dbd3fa; color: #5034cb; }
.filters span { margin-left: 4px; font-size: 13px; font-variant-numeric: tabular-nums; }
.result, .label { position: absolute; width: 1px; height: 1px; clip-path: inset(50%); overflow: hidden; }

table { width: 100%; table-layout: fixed; border-collapse: collapse; font-size: 14px; }
th, td {
  border-top: 1px solid var(--border);
  padding: 20px 10px;
  vertical-align: top;
  text-align: left;
  overflow-wrap: anywhere;
}
th, .label, small { color: var(--muted); font-weight: 500; }
thead th { background: #f8f9fd; font-size: 13px; padding-block: 14px; }
th:first-child { width: 5%; text-align: center; padding-right: 0; }
th:nth-child(2) { width: 21%; }
th:nth-child(3) { width: 25%; }
th:nth-child(4) { width: 8%; }
th:nth-child(5) { width: 11%; }
th:nth-child(6) { width: 11%; }
th:last-child, td:last-child { padding-right: 24px; }
.number { text-align: right; white-space: nowrap; font-variant-numeric: tabular-nums; }
.request, .shipping { color: #474a64; }
strong { font-weight: 630; }
small { display: block; font-size: 13px; margin-top: 5px; }
.subtotal { font-weight: 650; }
.waiting { background: #fffbf2; }
.waiting-label {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 8px;
  color: #78470a;
  background: #fff0c9;
  font-size: 13px;
  font-weight: 650;
}
.waiting-note { color: #724914; }
.empty { padding: 24px var(--gap); color: var(--muted); }
.invoice-total { border-top: 1px solid var(--border); justify-content: flex-end; gap: 8px 20px; }
.invoice-total strong { font-size: 21px; letter-spacing: -.025em; white-space: nowrap; }

@media (max-width: 1099px) {
  table, tbody { display: block; }
  thead { position: absolute; width: 1px; height: 1px; clip-path: inset(50%); overflow: hidden; }
  thead th { padding: 0; white-space: normal; }
  tbody tr {
    display: grid;
    grid-template-columns: minmax(0, 1fr) minmax(0, 1.2fr) auto auto auto;
    gap: 16px;
    padding: 20px var(--gap);
    border-top: 1px solid var(--border);
  }
  th[scope="row"], td, td:last-child { width: auto; padding: 0; border: 0; }
  th[scope="row"] { grid-column: 1/-1; text-align: left; font-size: 13px; margin-bottom: -6px; }
  .label { display: block; position: static; clip-path: none; width: auto; height: auto; font-size: 13px; margin-bottom: 4px; }
  th .label, .shipping .label { display: inline; }
  .shipping .label { margin-right: 6px; }
  .shipping { grid-column: 2/-1; }
  .waiting-note { grid-column: 4/-1; }
}

@media (max-width: 899px) {
  tbody tr { grid-template-columns: repeat(6, minmax(0, 1fr)); }
  .request, .offer { grid-column: span 3; }
  .number { grid-column: span 2; }
  .quantity { text-align: left; }
  .shipping { grid-column: 1/-1; }
  .waiting-note { grid-column: span 4; }
}

@media (max-width: 639px) {
  .items {
    margin-top: 26px;
    background: transparent;
    border: 0;
    box-shadow: none;
  }
  .items-header { padding: 0 0 12px; }
  .filters { gap: 2px; width: 100%; justify-content: space-between; }
  .filters button { font-size: 13px; padding: 6px 8px; }
  .filters span { margin-left: 2px; }
  tbody { display: grid; gap: 12px; }
  tbody tr {
    padding: 16px;
    border: 1px solid var(--border);
    border-radius: 16px;
    gap: 14px 6px;
    background: white;
  }
  tbody .waiting { background: #fffbf2; border-color: #ecdbba; }
  .request, .offer { grid-column: 1/-1; font-size: 15px; }
  .shipping .label { display: block; }
  .invoice-total { padding: 15px 0 0; justify-content: space-between; }
}

@media (max-width: 379px) {
  .filters button { padding: 6px 5px; font-size: 12px; }
  .price, .quantity { grid-column: span 3; }
  .subtotal { grid-column: 1/-1; display: flex; justify-content: space-between; }
  .waiting-note { grid-column: 1/-1; }
}
</style>
