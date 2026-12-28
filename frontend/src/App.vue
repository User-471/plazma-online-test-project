<script setup lang="ts">
import { onMounted, ref } from 'vue'
import Button from 'primevue/button'

type Check = {
  status: 'pending' | 'online' | 'offline'
  code?: number
  duration?: number
  time?: string
}

const check = ref<Check>({ status: 'pending' })
const titles = {
  pending: 'Проверяем связь',
  online: 'Сервер доступен',
  offline: 'Ошибка соединения',
}
const clock = new Intl.DateTimeFormat('ru-RU', { timeStyle: 'medium' })

async function checkConnection() {
  check.value = { status: 'pending' }
  const start = performance.now()
  let response: Response | undefined
  let healthy = false
  try {
    response = await fetch('/api/health', {
      cache: 'no-store',
      signal: AbortSignal.timeout(8000),
    })
    healthy = response.ok && (await response.json())?.status === 'ok'
  } catch {
    // Сеть, таймаут и некорректный JSON требуют повторной проверки.
  }
  check.value = {
    status: healthy ? 'online' : 'offline',
    code: response?.status,
    duration: Math.round(performance.now() - start),
    time: clock.format(new Date()),
  }
}

onMounted(checkConnection)
</script>

<template>
  <main :class="check.status">
    <header>
      <img src="/mark.svg" alt="" width="36" height="36" />
      Plazma
    </header>
    <section aria-label="Проверка соединения">
      <div class="summary">
        <div class="message">
          <div class="label"><span></span>Статус API</div>
          <h1 role="status">{{ titles[check.status] }}</h1>
          <Button type="button" :disabled="check.status === 'pending'" @click="checkConnection">
            <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                 stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M21 4v6h-6M3 20v-6h6M4 9a8.5 8.5 0 0 1 14-3l3 4M20 15a8.5 8.5 0 0 1-14 3l-3-4" />
            </svg>
            Проверить ещё раз
          </Button>
        </div>
        <div class="diagram" aria-hidden="true">
          <div class="layer base"></div>
          <div class="layer middle"></div>
          <div class="layer top"><img src="/mark.svg" alt="" /></div>
        </div>
      </div>
      <dl>
        <div><dt>Запрос</dt><dd>GET /api/health</dd></div>
        <div><dt>Ответ сервера</dt><dd>{{ check.code ? 'HTTP ' + check.code : '—' }}</dd></div>
        <div><dt>Время запроса</dt><dd>{{ check.duration != null ? check.duration + ' мс' : '—' }}</dd></div>
        <div><dt>Последняя проверка</dt><dd>{{ check.time ?? '—' }}</dd></div>
      </dl>
    </section>
  </main>
</template>
