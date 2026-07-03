import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import request from '@/utils/request'

export const useCartStore = defineStore('cart', () => {
  const items = ref([])
  const loading = ref(false)

  const totalCount = computed(() => items.value.reduce((sum, i) => sum + (i.quantity || 1), 0))
  const totalPrice = computed(() => items.value.reduce((sum, i) => sum + (i.price || 0) * (i.quantity || 1), 0).toFixed(2))

  async function fetchCart() {
    loading.value = true
    try {
      const data = await request.get('/cart/list')
      items.value = Array.isArray(data) ? data : []
    } finally {
      loading.value = false
    }
  }

  async function addToCart(productId, productName, price, quantity = 1) {
    const params = new URLSearchParams()
    params.append('productId', productId)
    params.append('productName', productName)
    params.append('price', price)
    params.append('quantity', quantity)
    await request.post('/cart/add', params)
    await fetchCart()
  }

  async function updateQuantity(productId, quantity) {
    await request.put('/cart/update', null, { params: { productId, quantity } })
    await fetchCart()
  }

  async function removeItem(productId) {
    await request.delete('/cart/remove', { params: { productId } })
    await fetchCart()
  }

  async function clearCart() {
    await request.delete('/cart/clear')
    items.value = []
  }

  return { items, loading, totalCount, totalPrice, fetchCart, addToCart, updateQuantity, removeItem, clearCart }
})
