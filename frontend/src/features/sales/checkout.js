// A pending checkout is scoped to the signed-in user and survives a tab reload.
export function createCheckout({ storage, newKey, send }) {
  let inFlight = false;
  const storageKey = owner => `bay_pending_checkout_${owner}`;
  function pending(owner) {
    const raw = storage.getItem(storageKey(owner));
    if (!raw) return null;
    const attempt = JSON.parse(raw);
    if (!attempt.key || !attempt.payload || String(attempt.owner) !== String(owner)) {
      throw new Error('Не удалось прочитать незавершённую продажу. Проверьте историю продаж перед продолжением.');
    }
    return attempt;
  }
  return {
    pending,
    get busy() { return inFlight; },
    async submit(owner, payload) {
      if (inFlight) return null;
      if (owner == null) throw new Error('Для продажи нужно войти в систему.');
      const previous = pending(owner);
      if (!previous && payload?.items?.length > 100) throw new Error('В одном чеке допускается не более 100 позиций');
      const attempt = previous || { owner, key: newKey(), payload: JSON.parse(JSON.stringify(payload)) };
      // Persist before sending: an unavailable storage must prevent an unsafe request.
      storage.setItem(storageKey(owner), JSON.stringify(attempt));
      inFlight = true;
      try {
        const result = await send(attempt.payload, attempt.key);
        storage.removeItem(storageKey(owner));
        return result;
      } catch (error) {
        const conflictIsUncertain = ['SALE_IDEMPOTENCY_CONFLICT', 'DATA_INTEGRITY_ERROR'].includes(error.code);
        const definiteRejection = [400, 403, 404, 409, 422, 429].includes(error.status) && !conflictIsUncertain;
        // Once a response is lost, auth/rate-limit errors cannot disprove the original commit.
        if ((!previous && definiteRejection) || error.code === 'SALE_PRICE_CHANGED') {
          storage.removeItem(storageKey(owner));
        }
        throw error;
      } finally {
        inFlight = false;
      }
    }
  };
}
