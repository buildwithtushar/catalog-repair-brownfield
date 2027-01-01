import { useCallback, useEffect, useState } from 'react';

const EMPTY_RESULT = { items: [], total: 0, totalPages: 0 };
const PAGE_SIZE = 20;
const DEBOUNCE_MS = 300;

export function useProductSearch(token, onUnauthorized) {
  const [query, setQuery] = useState('');
  const [debouncedQuery, setDebouncedQuery] = useState('');
  const [category, setCategory] = useState('');
  const [page, setPage] = useState(0);
  const [result, setResult] = useState(EMPTY_RESULT);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [revision, setRevision] = useState(0);

  useEffect(() => {
    const timer = setTimeout(() => setDebouncedQuery(query), DEBOUNCE_MS);
    return () => clearTimeout(timer);
  }, [query]);

  useEffect(() => {
    if (!token) {
      setResult(EMPTY_RESULT);
      setError('');
      setBusy(false);
      setQuery('');
      setDebouncedQuery('');
      setCategory('');
      setPage(0);
      return;
    }

    // Cancel the previous request immediately when the input changes.
    let current = true;
    const controller = new AbortController();
    setBusy(true);
    setError('');
    if (query !== debouncedQuery) {
      return () => {
        current = false;
        controller.abort();
      };
    }

    const params = new URLSearchParams({
      q: debouncedQuery, category, page: String(page), size: String(PAGE_SIZE),
    });
    async function search() {
      try {
        const response = await fetch('/api/products/search?' + params, {
          headers: { Authorization: 'Bearer ' + token },
          signal: controller.signal,
        });
        if (!current) return;
        if (response.status === 401) {
          onUnauthorized();
          return;
        }
        if (!response.ok) throw new Error('Search failed: ' + response.status);
        const data = await response.json();
        if (current) setResult(data);
      } catch (failure) {
        if (current && failure.name !== 'AbortError') setError(failure.message || 'Search failed');
      } finally {
        if (current) setBusy(false);
      }
    }
    search();
    return () => {
      current = false;
      controller.abort();
    };
  }, [token, query, debouncedQuery, category, page, revision, onUnauthorized]);

  function changeQuery(value) {
    setQuery(value);
    setPage(0);
  }

  function changeCategory(value) {
    setCategory(value);
    setPage(0);
  }

  const refresh = useCallback(() => setRevision(value => value + 1), []);
  return {
    query, category, page, result, error, busy, changeQuery, changeCategory,
    previousPage: () => setPage(value => Math.max(0, value - 1)),
    nextPage: () => setPage(value => Math.min(1000, value + 1)),
    refresh,
  };
}
