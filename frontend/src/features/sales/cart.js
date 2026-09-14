/** Reads current state on each call; no DOM, storage or network dependencies. */
export function createCartModel(state) {
  function maxSaleDiscountPercent() {
    return Number(state.settings?.maxSaleDiscountPercent ?? 0);
  }

  function cartGrossTotal() {
    return state.cart.reduce((sum, item) => sum + item.price * item.qty, 0);
  }

  function maxSaleDiscountAmount() {
    return cartGrossTotal() * maxSaleDiscountPercent() / 100;
  }

  function cartDiscountAmount() {
    return Math.min(Math.max(Number(state.cartDiscountAmount || 0), 0), maxSaleDiscountAmount());
  }

  function cartDiscountPercent() {
    const gross = cartGrossTotal();
    return gross <= 0 ? 0 : cartDiscountAmount() * 100 / gross;
  }

  function cartFinalTotal() {
    return Math.max(0, cartGrossTotal() - cartDiscountAmount());
  }

  return { maxSaleDiscountPercent, cartGrossTotal, maxSaleDiscountAmount, cartDiscountAmount, cartDiscountPercent, cartFinalTotal };
}
