import { useState } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useFlash } from "../context/FlashContext";

export default function RegisterPage() {
  const { user, loading, register } = useAuth();
  const { showSuccess } = useFlash();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = location.state?.from || "/dashboard";

  const [form, setForm] = useState({ name: "", email: "", password: "", confirmPassword: "" });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState("");
  const [submitting, setSubmitting] = useState(false);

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
    if (!form.name.trim()) found.name = "Name is required";
    if (!form.email.trim()) found.email = "Email is required";
    else if (!/^\S+@\S+\.\S+$/.test(form.email.trim())) found.email = "Enter a valid email address";
    if (!form.password) found.password = "Password is required";
    else if (form.password.length < 8 || form.password.length > 72)
      found.password = "Password must be 8 to 72 characters";
    if (!form.confirmPassword) found.confirmPassword = "Please confirm your password";
    else if (form.password !== form.confirmPassword)
      found.confirmPassword = "Passwords do not match";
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
      const loggedIn = await register(form.name, form.email, form.password);
      showSuccess(`Account created. Welcome, ${loggedIn.name.split(" ")[0]}!`);
      navigate(redirectTo, { replace: true });
    } catch (error) {
      setErrors(error.fieldErrors || {});
      setFormError(error.message || "Registration failed.");
      setSubmitting(false);
    }
  }

  return (
    <section className="page page-narrow">
      <div className="auth-card auth-page-card">
        <div className="section-kicker">JOIN YOUR COMMUNITY</div>
        <h1 className="auth-title">Join FindIt.</h1>
        <p className="auth-description">
          Create your account and help belongings find their way home.
        </p>

        <form className="auth-form" onSubmit={handleSubmit} noValidate data-testid="register-form">
          <div className="form-field">
            <label htmlFor="name">Full name</label>
            <input
              id="name"
              name="name"
              autoComplete="name"
              value={form.name}
              onChange={updateField}
              placeholder="Enter your name"
              maxLength={100}
              aria-invalid={Boolean(errors.name)}
              data-testid="register-name"
            />
            {errors.name && <p className="field-error" data-testid="error-name">{errors.name}</p>}
          </div>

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
              data-testid="register-email"
            />
            {errors.email && <p className="field-error" data-testid="error-email">{errors.email}</p>}
          </div>

          <div className="form-field">
            <label htmlFor="password">Password</label>
            <input
              id="password"
              name="password"
              type="password"
              autoComplete="new-password"
              value={form.password}
              onChange={updateField}
              placeholder="At least 8 characters"
              maxLength={72}
              aria-invalid={Boolean(errors.password)}
              data-testid="register-password"
            />
            {errors.password && <p className="field-error" data-testid="error-password">{errors.password}</p>}
          </div>

          <div className="form-field">
            <label htmlFor="confirmPassword">Confirm password</label>
            <input
              id="confirmPassword"
              name="confirmPassword"
              type="password"
              autoComplete="new-password"
              value={form.confirmPassword}
              onChange={updateField}
              placeholder="Type the password again"
              maxLength={72}
              aria-invalid={Boolean(errors.confirmPassword)}
              data-testid="register-confirm-password"
            />
            {errors.confirmPassword && (
              <p className="field-error" data-testid="error-confirmPassword">{errors.confirmPassword}</p>
            )}
          </div>

          {formError && (
            <p className="form-feedback form-feedback-error" role="alert" data-testid="register-error">
              {formError}
            </p>
          )}

          <button
            className="primary-button auth-submit"
            type="submit"
            disabled={submitting}
            data-testid="register-submit"
          >
            {submitting ? "Please wait..." : "Create account →"}
          </button>
        </form>

        <div className="auth-switch">
          Already have an account?{" "}
          <Link to="/login" state={location.state} data-testid="link-login">Sign in</Link>
        </div>
      </div>
    </section>
  );
}
