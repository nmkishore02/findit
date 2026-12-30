// Values shared by several screens. They match what the backend accepts.

export const CATEGORIES = [
  { name: "Electronics", icon: "💻", symbol: "⌘" },
  { name: "Accessories", icon: "👜", symbol: "◇" },
  { name: "Documents", icon: "📄", symbol: "▤" },
  { name: "Clothing", icon: "👕", symbol: "△" },
  { name: "Keys", icon: "🔑", symbol: "⚷" },
  { name: "Bags", icon: "🎒", symbol: "▢" },
  { name: "Other", icon: "📦", symbol: "✳" },
];

export const ITEM_TYPES = [
  { value: "LOST", label: "Lost" },
  { value: "FOUND", label: "Found" },
];

export const STATUSES = [
  { value: "AVAILABLE", label: "Open" },
  { value: "CLAIMED", label: "Claimed" },
];

// Photo rules - the same as the backend (ImageStorageService).
export const IMAGE_TYPES = ["image/jpeg", "image/png", "image/webp"];
export const IMAGE_MAX_BYTES = 2 * 1024 * 1024;

// How many reports the home page shows per page.
export const PAGE_SIZE = 9;

export function categorySymbol(category) {
  const match = CATEGORIES.find(
    (item) => item.name.toLowerCase() === String(category).toLowerCase()
  );
  return match ? match.symbol : "✳";
}

export function statusLabel(status) {
  return status === "CLAIMED" ? "Claimed" : "Open";
}

export function formatDate(value) {
  if (!value) return "";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleDateString("en-GB", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });
}

// Today's date as YYYY-MM-DD in the user's own time zone (for <input type="date" max=...>).
export function todayIso() {
  const now = new Date();
  const local = new Date(now.getTime() - now.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 10);
}
