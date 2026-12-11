import { useCallback, useEffect, useRef, useState } from 'react';

export function useApiResource(loader, dependencies = []) {
  const loaderRef = useRef(loader);
  loaderRef.current = loader;
  const [attempt, setAttempt] = useState(0);
  const [state, setState] = useState({ status: 'loading', data: null, error: null });

  useEffect(() => {
    const controller = new AbortController();
    setState({ status: 'loading', data: null, error: null });

    Promise.resolve()
      .then(() => loaderRef.current({ signal: controller.signal }))
      .then(data => {
        if (!controller.signal.aborted) {
          setState({
            status: Array.isArray(data) && data.length === 0 ? 'empty' : 'success',
            data,
            error: null
          });
        }
      })
      .catch(error => {
        if (!controller.signal.aborted) setState({ status: 'error', data: null, error });
      });

    return () => controller.abort();
  }, [attempt, ...dependencies]);

  const retry = useCallback(() => setAttempt(value => value + 1), []);
  return { ...state, retry };
}
