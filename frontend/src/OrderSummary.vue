<script setup lang="ts">
import { computed, ref } from 'vue'
import { formatPrice, positionCount, type Order } from './order'

const { order } = defineProps<{ order: Order }>()
defineEmits<{ showUnmatched: [] }>()
const steps = [
  { id: 'received', label: 'Получена', title: 'Заявка получена' },
  { id: 'matching', label: 'Подбор товаров', title: 'Подбираем товары' },
  { id: 'ready', label: 'Предложение', title: 'Предложение готово' },
] as const
const current = computed(() => steps.findIndex(step => step.id === order.processingStatus))
const exceptions = computed(() => order.items.filter(item => item.status !== 'matched'))
const ready = computed(() => order.processingStatus === 'ready')
const downloading = ref(false)
const downloadFailed = ref(false)

async function downloadInvoice() {
  if (!order.invoice || downloading.value) return
  downloading.value = true
  downloadFailed.value = false
  try {
    const response = await fetch(order.invoice.url, { signal: AbortSignal.timeout(15000) })
    if (!response.ok || response.headers.get('Content-Type')?.split(';')[0] !== 'application/pdf') {
      throw new Error('Invoice unavailable')
    }
    const pdf = await response.blob()
    if (!pdf.size) throw new Error('Empty invoice')

    const link = document.createElement('a')
    link.href = URL.createObjectURL(pdf)
    link.download = order.invoice.filename
    link.click()
    setTimeout(() => URL.revokeObjectURL(link.href), 1000)
  } catch {
    downloadFailed.value = true
  } finally {
    downloading.value = false
  }
}
</script>

<template>
  <div class="summary panel">
    <section class="progress" aria-labelledby="progress-title">
      <ol aria-label="Этапы заявки">
        <li v-for="(step, i) in steps" :key="step.id" :class="{ done: i < current }"
            :aria-current="i === current ? 'step' : undefined">
          <span class="marker">
            <svg v-if="i < current" width="17" height="17" viewBox="0 0 24 24" fill="none"
                 stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"
                 aria-label="Завершено" role="img"><path d="m5 12 4 4L19 6" /></svg>
            <template v-else>{{ i + 1 }}</template>
          </span>
          {{ step.label }}
        </li>
      </ol>
      <h2 id="progress-title" aria-live="polite">{{ steps[current].title }}</h2>
      <p class="count">Подобрано {{ order.processedCount }} из {{ order.totalCount }} позиций</p>
      <p v-if="order.processingStatus === 'matching'">
        Уточняем цену и срок отгрузки{{ exceptions.length === 1 ? ' по последней позиции' : ' по оставшимся позициям' }}.
        Когда закончим, обновим предложение. От вас пока ничего не требуется.
      </p>
      <p v-else-if="order.processingStatus === 'received'">
        Проверим список и начнём искать предложения у поставщиков. От вас пока ничего не требуется.
      </p>
      <p v-else>Подбор завершён. Проверьте, подходят ли вам товары и сроки отгрузки.</p>
    </section>

    <section class="invoice" aria-labelledby="invoice-title">
      <template v-if="order.invoice && order.totalKopecks !== null">
        <div class="invoice-heading">
          <h2 id="invoice-title">Счёт № {{ order.invoice.number }}</h2>
          <span class="payment" :class="{ paid: order.paymentStatus === 'paid' }">
            {{ order.paymentStatus === 'paid' ? 'Оплачен' : 'Не оплачен' }}
          </span>
        </div>
        <div class="amount">{{ formatPrice(order.totalKopecks) }}</div>
        <div class="invoice-description">
          <p>За {{ positionCount(order.processedCount) }} с известной ценой.</p>
          <p v-if="!ready && exceptions.length">Когда появится цена на {{ exceptions.length === 1 ? 'последнюю позицию' : 'остальные товары' }}, сумма заявки может вырасти.</p>
        </div>
        <div class="invoice-download">
          <button type="button" class="download" :aria-disabled="downloading" @click="downloadInvoice">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                 stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M12 3v12m-5-5 5 5 5-5M4 16v4h16v-4" />
            </svg>
            {{ downloading ? 'Загружаем PDF…' : 'Скачать счёт · PDF' }}
          </button>
          <p v-if="downloadFailed" class="download-error" role="alert">
            Не удалось скачать счёт. Попробуйте ещё раз.
          </p>
        </div>
        <p v-if="order.invoice.isTraining" class="training">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
               stroke-width="1.8" stroke-linecap="round" aria-hidden="true">
            <circle cx="12" cy="12" r="9" /><path d="M12 11v5m0-9v.4" />
          </svg>
          {{ order.invoice.note }}
        </p>
      </template>
      <template v-else>
        <h2 id="invoice-title">Счёт ещё не выставлен</h2>
        <p>Сумма появится, когда поставщик предложит цены.</p>
      </template>
    </section>
  </div>

  <section v-if="order.processingStatus !== 'received' && exceptions.length" class="pending panel"
           aria-labelledby="pending-title">
    <div v-if="!ready" class="clock" aria-hidden="true">
      <svg width="23" height="23" viewBox="0 0 24 24" fill="none" stroke="currentColor"
           stroke-linecap="round" stroke-linejoin="round" stroke-width="1.8">
        <circle cx="12" cy="12" r="9" /><path d="M12 6v6l4 2" />
      </svg>
    </div>
    <div>
      <h2 id="pending-title">{{ ready ? 'Без предложения' : 'Ещё в подборе' }}</h2>
      <ul>
        <li v-for="item in exceptions" :key="item.id">
          <strong>{{ item.clientName }}</strong>
          <span>{{ item.quantity }}&nbsp;{{ item.unit }}</span>
        </li>
      </ul>
      <p v-if="ready">Поставщик не смог подобрать товар. В счёт он не вошёл.</p>
      <p v-else>{{ exceptions.length === 1 ? 'Эта позиция пока не входит' : 'Эти позиции пока не входят' }} в счёт.</p>
      <button class="show-pending" type="button" aria-controls="order-items" @click="$emit('showUnmatched')">
        Показать в списке
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor"
             stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="M12 4v16m-6-6 6 6 6-6" />
        </svg>
      </button>
    </div>
  </section>
</template>
