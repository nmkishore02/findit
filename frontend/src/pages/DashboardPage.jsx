import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api/client";
import ConfirmDialog from "../components/ConfirmDialog";
import Loader from "../components/Loader";
import { formatDate, statusLabel } from "../constants";
import { useAuth } from "../context/AuthContext";
import { useFlash } from "../context/FlashContext";

export default function DashboardPage() {
  const { user } = useAuth();
  const { showSuccess, showError } = useFlash();

  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [itemToDelete, setItemToDelete] = useState(null);
  const [busyId, setBusyId] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError("");

    api
      .getMyItems()
      .then((data) => {
        if (!cancelled) setItems(data);
      })
      .catch((err) => {
        if (!cancelled) setError(err.message);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [reloadKey]);

  const counts = {
    total: items.length,
    lost: items.filter((item) => item.itemType === "LOST").length,
    found: items.filter((item) => item.itemType === "FOUND").length,
    open: items.filter((item) => item.status !== "CLAIMED").length,
    claimed: items.filter((item) => item.status === "CLAIMED").length,
  };

  async function toggleStatus(item) {
    setBusyId(item.id);
    try {
      const updated = await api.updateItem(item.id, {
        itemType: item.itemType,
        title: item.title,
        description: item.description,
        category: item.category,
        location: item.location,
        dateOccurred: item.dateOccurred,
        status: item.status === "CLAIMED" ? "AVAILABLE" : "CLAIMED",
      });
      setItems((previous) => previous.map((entry) => (entry.id === updated.id ? updated : entry)));
      showSuccess(updated.status === "CLAIMED" ? "Marked as claimed." : "Report reopened.");
    } catch (err) {
      showError(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function confirmDelete() {
    const item = itemToDelete;
    setBusyId(item.id);
    try {
      await api.deleteItem(item.id);
      setItems((previous) => previous.filter((entry) => entry.id !== item.id));
      showSuccess("Report deleted.");
    } catch (err) {
      showError(err.message);
    } finally {
      setBusyId(null);
      setItemToDelete(null);
    }
  }

  return (
    <section className="page" data-testid="dashboard">
      <div className="dashboard-header">
        <div>
          <div className="section-kicker">YOUR DASHBOARD</div>
          <h1 className="page-title">
            Hello, <span data-testid="dashboard-name">{user.name.split(" ")[0]}.</span>
          </h1>
          <p className="page-subtitle">Manage the items you have reported.</p>
        </div>
        <Link className="primary-button" to="/report" data-testid="dashboard-report">
          Report an item <span>＋</span>
        </Link>
      </div>

      <div className="dashboard-top">
        <div className="side-card profile-card" data-testid="profile-card">
          <div className="avatar" aria-hidden="true">{user.name.charAt(0).toUpperCase()}</div>
          <div>
            <p className="reporter-name" data-testid="profile-name">{user.name}</p>
            <p className="contact-email" data-testid="profile-email">{user.email}</p>
            {user.createdAt && (
              <p className="side-note">Member since {formatDate(user.createdAt)}</p>
            )}
          </div>
        </div>

        <div className="stats-strip dashboard-stats">
          <div className="stat-tile">
            <strong data-testid="my-total">{counts.total}</strong>
            <span>My reports</span>
          </div>
          <div className="stat-tile">
            <strong data-testid="my-lost">{counts.lost}</strong>
            <span>Lost</span>
          </div>
          <div className="stat-tile">
            <strong data-testid="my-found">{counts.found}</strong>
            <span>Found</span>
          </div>
          <div className="stat-tile">
            <strong data-testid="my-open">{counts.open}</strong>
            <span>Open</span>
          </div>
          <div className="stat-tile">
            <strong data-testid="my-claimed">{counts.claimed}</strong>
            <span>Claimed</span>
          </div>
        </div>
      </div>

      <h2 className="dashboard-subheading">My reports</h2>

      {loading ? (
        <Loader text="Loading your reports..." />
      ) : error ? (
        <div className="message-state error-state" data-testid="dashboard-error">
          <span>⚠</span>
          <h3>Couldn't load your reports</h3>
          <p>{error}</p>
          <button className="primary-button" onClick={() => setReloadKey((key) => key + 1)}>
            Try again →
          </button>
        </div>
      ) : items.length === 0 ? (
        <div className="message-state empty-state" data-testid="dashboard-empty">
          <span className="empty-icon">⌕</span>
          <h3>No reports yet</h3>
          <p>Lost or found something? Create your first report.</p>
          <Link className="primary-button" to="/report">Report an item</Link>
        </div>
      ) : (
        <ul className="report-list" data-testid="my-reports">
          {items.map((item) => (
            <li className="report-row" key={item.id} data-testid="my-report" data-item-id={item.id}>
              <div className="report-row-main">
                <div className="report-row-badges">
                  <span className={`type-badge ${item.itemType === "LOST" ? "lost" : "found"}`}>
                    {item.itemType}
                  </span>
                  <span className={`status-label ${item.status === "CLAIMED" ? "claimed" : ""}`}>
                    <span className="status-dot" />
                    {statusLabel(item.status)}
                  </span>
                </div>
                <Link className="report-row-title" to={`/items/${item.id}`} data-testid="my-report-title">
                  {item.title}
                </Link>
                <p className="report-row-meta">
                  {item.category} · {item.location}
                  {item.createdAt ? ` · reported ${formatDate(item.createdAt)}` : ""}
                </p>
              </div>

              <div className="report-row-actions">
                <Link className="row-button" to={`/items/${item.id}/edit`} data-testid="my-report-edit">
                  Edit
                </Link>
                <button
                  className="row-button"
                  onClick={() => toggleStatus(item)}
                  disabled={busyId === item.id}
                  data-testid="my-report-toggle"
                >
                  {item.status === "CLAIMED" ? "Reopen" : "Mark claimed"}
                </button>
                <button
                  className="row-button danger"
                  onClick={() => setItemToDelete(item)}
                  disabled={busyId === item.id}
                  data-testid="my-report-delete"
                >
                  Delete
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}

      {itemToDelete && (
        <ConfirmDialog
          title="Delete this report?"
          message={`"${itemToDelete.title}" will be removed permanently. This cannot be undone.`}
          confirmLabel="Delete report"
          busy={busyId === itemToDelete.id}
          onConfirm={confirmDelete}
          onCancel={() => setItemToDelete(null)}
        />
      )}
    </section>
  );
}
