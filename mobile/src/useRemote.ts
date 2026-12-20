import { DependencyList, useCallback, useEffect, useState } from "react";
import { friendlyError } from "./api";

type RemoteState<T> = {
  data: T | null;
  loading: boolean;
  error: string;
};

export function useRemote<T>(loader: (signal: AbortSignal) => Promise<T>, dependencies: DependencyList) {
  const [reloadKey, setReloadKey] = useState(0);
  const [state, setState] = useState<RemoteState<T>>({ data: null, loading: true, error: "" });

  useEffect(() => {
    const controller = new AbortController();
    setState((current) => ({ ...current, loading: true, error: "" }));
    loader(controller.signal)
      .then((data) => setState({ data, loading: false, error: "" }))
      .catch((reason) => {
        const error = friendlyError(reason);
        if (error) setState((current) => ({ ...current, loading: false, error }));
      });
    return () => controller.abort();
    // Loader is intentionally defined by the screen and keyed by explicit dependencies.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...dependencies, reloadKey]);

  const reload = useCallback(() => setReloadKey((value) => value + 1), []);
  return { ...state, reload };
}
