import { Link } from "react-router-dom";

export default function NotFoundPage() {
  return (
    <section className="page">
      <div className="message-state" data-testid="not-found">
        <span className="empty-icon">⌕</span>
        <h3>Page not found</h3>
        <p>We looked everywhere, but this page doesn't exist.</p>
        <Link className="primary-button" to="/">Back to home</Link>
      </div>
    </section>
  );
}
