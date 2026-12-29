export type OrderItem = {
  id: number
  clientName: string
  quantity: number
  unit: string
} & (
  | {
      status: 'matched'
      supplierName: string
      supplierSku: string
      unitPriceKopecks: number
      lineTotalKopecks: number
      shippingEta: string | null
    }
  | {
      status: 'pending' | 'unavailable'
      supplierName: null
      supplierSku: null
      unitPriceKopecks: null
      lineTotalKopecks: null
      shippingEta: null
    }
)

export type Order = {
  number: string
  processingStatus: 'received' | 'matching' | 'ready'
  paymentStatus: 'unpaid' | 'paid' | null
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
  invoice: null | {
    number: string
    filename: string
    url: string
    isTraining: boolean
    note: string
  }
  items: OrderItem[]
}

export type OrderState =
  | { status: 'loading' }
  | { status: 'error'; title: string; message: string }
  | { status: 'loaded'; order: Order }

const trainingOrderNumber = '853933'

export async function fetchOrder(scenario: Order['processingStatus']): Promise<OrderState> {
  try {
    const query = scenario === 'matching' ? '' : '?demo=' + scenario
    const response = await fetch('/api/orders/' + trainingOrderNumber + query, {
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
    if (!isValidOrder(order) || order.processingStatus !== scenario) throw new Error('Invalid order response')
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
    && order.currency === 'RUB'
    && typeof order.payer?.name === 'string'
    && Array.isArray(order.items)
    && order.items.every(item => isValidItem(item, order.processingStatus))
    && order.totalCount === order.items.length
    && Number.isInteger(order.processedCount)
    && order.processedCount === order.items.filter(item => item.status === 'matched').length
    && isValidInvoice(order)
}

function isValidInvoice(order: Order) {
  if (order.processingStatus === 'received') {
    return order.invoice === null && order.paymentStatus === null
      && order.totalKopecks === null && order.processedCount === 0
  }
  return typeof order.invoice?.number === 'string'
    && typeof order.invoice.filename === 'string'
    && order.invoice.url === '/materials/' + order.invoice.filename
    && (order.paymentStatus === 'unpaid' || order.paymentStatus === 'paid')
    && Number.isSafeInteger(order.totalKopecks)
}

function isValidItem(item: OrderItem, stage: Order['processingStatus']) {
  if (!Number.isInteger(item?.id) || typeof item.clientName !== 'string'
      || !Number.isInteger(item.quantity) || item.quantity <= 0 || typeof item.unit !== 'string') {
    return false
  }
  if (item.status === (stage === 'ready' ? 'unavailable' : 'pending')) {
    return item.supplierName === null && item.supplierSku === null && item.unitPriceKopecks === null
      && item.lineTotalKopecks === null && item.shippingEta === null
  }
  return item.status === 'matched'
    && typeof item.supplierName === 'string' && typeof item.supplierSku === 'string'
    && Number.isSafeInteger(item.unitPriceKopecks) && Number.isSafeInteger(item.lineTotalKopecks)
    && (item.shippingEta === null || typeof item.shippingEta === 'string')
}

const rubles = new Intl.NumberFormat('ru-RU', {
  style: 'currency',
  currency: 'RUB',
  minimumFractionDigits: 0,
})

const withKopecks = new Intl.NumberFormat('ru-RU', { style: 'currency', currency: 'RUB' })

export function formatPrice(kopecks: number) {
  return (kopecks % 100 ? withKopecks : rubles).format(kopecks / 100)
}

const forms = new Intl.PluralRules('ru')
export function positionCount(count: number) {
  const form = forms.select(count)
  const word = form === 'one' ? 'позицию' : form === 'few' ? 'позиции' : 'позиций'
  return count + ' ' + word
}
