/** Reads current state on each call; no DOM, storage or network dependencies. */
export function createCartModel(state) {
  const cents = value => Math.round((value + Number.EPSILON) * 100) / 100;
  function maxSaleDiscountPercent() {
    return Number(state.settings?.maxSaleDiscountPercent ?? 0);
  }

  function cartGrossTotal() {
    return cents(state.cart.reduce((sum, item) => sum + item.price * item.qty, 0));
  }

  function maxSaleDiscountAmount() {
    return cents(cartGrossTotal() * maxSaleDiscountPercent() / 100);
  }

  function cartDiscountAmount() {
    return cents(Math.min(Math.max(Number(state.cartDiscountAmount || 0), 0), maxSaleDiscountAmount()));
  }

  function cartDiscountPercent() {
    const gross = cartGrossTotal();
    return gross <= 0 ? 0 : cartDiscountAmount() * 100 / gross;
  }

  function cartFinalTotal() {
    return cents(Math.max(0, cartGrossTotal() - cartDiscountAmount()));
  }

  return { maxSaleDiscountPercent, cartGrossTotal, maxSaleDiscountAmount, cartDiscountAmount, cartDiscountPercent, cartFinalTotal };
}
