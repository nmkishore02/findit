import { useState } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useFlash } from "../context/FlashContext";

export default function LoginPage() {
  const { user, loading, login } = useAuth();
  const { showSuccess } = useFlash();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = location.state?.from || "/dashboard";

  const [form, setForm] = useState({ email: "", password: "" });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  // Someone who is already logged in does not need the login page.
  if (!loading && user && !submitting) {
    return <Navigate to={redirectTo} replace />;
  }

  function updateField(event) {
    const { name, value } = event.target;
    setForm((previous) => ({ ...previous, [name]: value }));
    setErrors((previous) => ({ ...previous, [name]: undefined }));
  }

  function validate() {
    const found = {};
    if (!form.email.trim()) found.email = "Email is required";
    else if (!/^\S+@\S+\.\S+$/.test(form.email.trim())) found.email = "Enter a valid email address";
    if (!form.password) found.password = "Password is required";
    return found;
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setFormError("");

    const found = validate();
    setErrors(found);
    if (Object.keys(found).length > 0) return;

    setSubmitting(true);
    try {
      const loggedIn = await login(form.email, form.password);
      showSuccess(`Welcome back, ${loggedIn.name.split(" ")[0]}!`);
      navigate(redirectTo, { replace: true });
    } catch (error) {
      setErrors(error.fieldErrors || {});
      setFormError(error.message || "Login failed.");
      setSubmitting(false);
    }
  }

  return (
    <section className="page page-narrow">
      <div className="auth-card auth-page-card">
        <div className="section-kicker">WELCOME TO YOUR COMMUNITY</div>
        <h1 className="auth-title">Welcome back.</h1>
        <p className="auth-description">
          Sign in to report items and see contact details.
        </p>

        {location.state?.from && (
          <p className="form-feedback form-feedback-info" data-testid="login-required">
            Please log in to continue.
          </p>
        )}

        <form className="auth-form" onSubmit={handleSubmit} noValidate data-testid="login-form">
          <div className="form-field">
            <label htmlFor="email">Email address</label>
            <input
              id="email"
              name="email"
              type="email"
              autoComplete="email"
              value={form.email}
              onChange={updateField}
              placeholder="you@example.com"
              maxLength={150}
              aria-invalid={Boolean(errors.email)}
              data-testid="login-email"
            />
            {errors.email && <p className="field-error" data-testid="error-email">{errors.email}</p>}
          </div>

          <div className="form-field">
            <label htmlFor="password">Password</label>
            <input
              id="password"
              name="password"
              type="password"
              autoComplete="current-password"
              value={form.password}
              onChange={updateField}
              placeholder="Enter your password"
              maxLength={72}
              aria-invalid={Boolean(errors.password)}
              data-testid="login-password"
            />
            {errors.password && <p className="field-error" data-testid="error-password">{errors.password}</p>}
          </div>

          {formError && (
            <p className="form-feedback form-feedback-error" role="alert" data-testid="login-error">
              {formError}
            </p>
          )}

          <button
            className="primary-button auth-submit"
            type="submit"
            disabled={submitting}
            data-testid="login-submit"
          >
            {submitting ? "Please wait..." : "Sign in →"}
          </button>
        </form>

        <div className="auth-switch">
          Don't have an account?{" "}
          <Link to="/register" state={location.state} data-testid="link-register">Sign up</Link>
        </div>
      </div>
    </section>
  );
}
