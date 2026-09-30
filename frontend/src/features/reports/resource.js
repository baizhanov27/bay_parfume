export function createReportResource({ get, sessionKey, changed = () => {} }) {
  let sequence = 0;
  const state = { data: null, loading: false, error: '', range: null };
  return { state,
    reset() { sequence++; Object.assign(state, { data: null, loading: false, error: '', range: null }); },
    async load(range, path) {
      const request = ++sequence, session = sessionKey();
      Object.assign(state, { data: null, loading: true, error: '', range: { ...range } }); changed();
      try {
        const data = await get(path);
        if (request === sequence && session === sessionKey()) state.data = data;
      } catch (error) {
        if (request === sequence && session === sessionKey()) state.error = error.message || 'Не удалось загрузить отчёт';
      } finally {
        if (request === sequence && session === sessionKey()) { state.loading = false; changed(); }
      }
    }
  };
}

export function reportForRange(resource, range) {
  return resource.state.range?.from === range.from && resource.state.range?.to === range.to ? resource.state.data : null;
}
