import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";

// A "flash message" is the success / error banner shown at the top of the
// page after an action, for example "Report submitted successfully".
const FlashContext = createContext(null);

export function FlashProvider({ children }) {
  const [flash, setFlash] = useState(null); // { type: "success" | "error", text }

  const showFlash = useCallback((type, text) => {
    setFlash({ type, text, id: Date.now() });
  }, []);

  const clearFlash = useCallback(() => setFlash(null), []);

  // Hide the message automatically after 6 seconds.
  useEffect(() => {
    if (!flash) return undefined;
    const timer = setTimeout(() => setFlash(null), 6000);
    return () => clearTimeout(timer);
  }, [flash]);

  const value = useMemo(
    () => ({
      showSuccess: (text) => showFlash("success", text),
      showError: (text) => showFlash("error", text),
      clearFlash,
    }),
    [showFlash, clearFlash]
  );

  return (
    <FlashContext.Provider value={value}>
      {children}
      {flash && (
        <div
          className={`flash flash-${flash.type}`}
          role={flash.type === "error" ? "alert" : "status"}
          data-testid={`flash-${flash.type}`}
        >
          <span className="flash-icon">{flash.type === "error" ? "⚠" : "✓"}</span>
          <span className="flash-text">{flash.text}</span>
          <button onClick={clearFlash} aria-label="Dismiss message">×</button>
        </div>
      )}
    </FlashContext.Provider>
  );
}

export function useFlash() {
  const context = useContext(FlashContext);
  if (!context) {
    throw new Error("useFlash must be used inside <FlashProvider>");
  }
  return context;
}
