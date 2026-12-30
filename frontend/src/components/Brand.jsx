import { Link } from "react-router-dom";

export default function Brand({ className = "brand" }) {
  return (
    <Link className={className} to="/" data-testid="brand-link">
      <span className="brand-icon">F</span>
      Find<span>It</span><span className="brand-dot">.</span>
    </Link>
  );
}
