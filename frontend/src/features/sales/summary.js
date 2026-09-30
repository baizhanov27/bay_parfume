export function ownSales(sales, userId) {
  return userId == null ? [] : sales.filter(sale => String(sale.traderId) === String(userId));
}
export function shiftRevenue(sales, shiftId) {
  return shiftId == null ? 0 : sales.filter(sale => String(sale.shiftId) === String(shiftId)).reduce((sum, sale) => sum + Number(sale.totalAmount || 0), 0);
}
