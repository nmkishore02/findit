import { Link, NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useFlash } from "../context/FlashContext";
import Brand from "./Brand";

export default function Navbar() {
  const { user, loading, logout } = useAuth();
  const { showSuccess } = useFlash();
  const navigate = useNavigate();

  async function handleLogout() {
    // Go to the home page first. If we logged out while still on a protected
    // page (such as the dashboard), that page would redirect to /login.
    navigate("/");
    await logout();
    showSuccess("You have been logged out.");
  }

  return (
    <header className="navbar" data-testid="navbar">
      <Brand />

      <nav className="nav-links" aria-label="Main">
        <NavLink to="/" end>Home</NavLink>
        <Link to="/#browse">Browse items</Link>
        {user && <NavLink to="/dashboard" data-testid="nav-dashboard">Dashboard</NavLink>}
        <Link to="/#how-it-works">How it works</Link>
      </nav>

      <div className="navbar-auth">
        {!loading &&
          (user ? (
            <>
              <Link className="navbar-user" to="/dashboard" data-testid="nav-user">
                Hi, {user.name.split(" ")[0]}
              </Link>
              <button className="nav-button ghost" onClick={handleLogout} data-testid="nav-logout">
                Logout
              </button>
            </>
          ) : (
            <>
              <Link className="nav-button ghost" to="/login" data-testid="nav-login">
                Login
              </Link>
              <Link className="nav-button ghost" to="/register" data-testid="nav-register">
                Sign up
              </Link>
            </>
          ))}

        <Link className="nav-button report-nav-button" to="/report" data-testid="nav-report">
          Report an item <span>＋</span>
        </Link>
      </div>
    </header>
  );
}
