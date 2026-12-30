import { useEffect } from "react";
import { useLocation } from "react-router-dom";

// When the user moves to another page, start at the top of it
// (unless the link points to a section such as /#browse).
export default function ScrollToTop() {
  const { pathname, hash } = useLocation();

  useEffect(() => {
    if (!hash) window.scrollTo({ top: 0 });
  }, [pathname, hash]);

  return null;
}
