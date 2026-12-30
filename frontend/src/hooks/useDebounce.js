import { useEffect, useState } from "react";

// Returns the value only after the user has stopped changing it for `delay` ms.
// Used so the search box does not call the API on every single keystroke.
export function useDebounce(value, delay = 350) {
  const [debounced, setDebounced] = useState(value);

  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), delay);
    return () => clearTimeout(timer);
  }, [value, delay]);

  return debounced;
}
