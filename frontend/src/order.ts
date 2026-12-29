export type Order = {
  number: string
  processingStatus: 'received' | 'matching' | 'ready'
  paymentStatus: 'unpaid' | 'paid'
  processedCount: number
  totalCount: number
  totalKopecks: number | null
  currency: 'RUB'
  payer: {
    name: string
    inn: string
    kpp: string
    address: string
    email: string
    note: string
  }
  invoice: {
    number: string
    isTraining: boolean
    note: string
  }
  items: {
    id: number
    clientName: string
    quantity: number
    unit: string
    status: 'pending' | 'matched'
  }[]
}

export type OrderState =
  | { status: 'loading' }
  | { status: 'error'; title: string; message: string }
  | { status: 'loaded'; order: Order }

const trainingOrderNumber = '853933'

export async function fetchOrder(): Promise<OrderState> {
  try {
    const response = await fetch('/api/orders/' + trainingOrderNumber, {
      signal: AbortSignal.timeout(10000),
      cache: 'no-store',
      headers: { Accept: 'application/json' },
    })
    if (response.status === 404) {
      return {
        status: 'error',
        title: 'Заявка не найдена',
        message: 'Проверьте номер заявки или повторите запрос позже.',
      }
    }
    if (!response.ok) throw new Error('Order request failed')

    const order: Order = await response.json()
    if (!isValidOrder(order)) throw new Error('Invalid order response')
    return { status: 'loaded', order }
  } catch {
    return {
      status: 'error',
      title: 'Не удалось загрузить заявку',
      message: 'Проверьте соединение и попробуйте ещё раз. Если ошибка повторится, вернитесь к заявке позже.',
    }
  }
}

function isValidOrder(order: Order) {
  return order?.number === trainingOrderNumber
    && ['received', 'matching', 'ready'].includes(order.processingStatus)
    && ['unpaid', 'paid'].includes(order.paymentStatus)
    && order.currency === 'RUB'
    && typeof order.payer?.name === 'string'
    && typeof order.invoice?.number === 'string'
    && Array.isArray(order.items)
    && order.items.every(item => item?.status === 'matched' || item?.status === 'pending')
    && order.totalCount === order.items.length
    && Number.isInteger(order.processedCount)
    && order.processedCount >= 0 && order.processedCount <= order.totalCount
    && (order.totalKopecks === null || Number.isSafeInteger(order.totalKopecks))
}

const rubles = new Intl.NumberFormat('ru-RU', {
  style: 'currency',
  currency: 'RUB',
  minimumFractionDigits: 0,
})

export function formatPrice(kopecks: number) {
  return rubles.format(kopecks / 100)
}

const forms = new Intl.PluralRules('ru')
export function positionCount(count: number) {
  const form = forms.select(count)
  const word = form === 'one' ? 'позицию' : form === 'few' ? 'позиции' : 'позиций'
  return count + ' ' + word
}
