import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import { api, imageSrc } from "../api/client";
import ConfirmDialog from "../components/ConfirmDialog";
import Loader from "../components/Loader";
import { categorySymbol, formatDate, statusLabel } from "../constants";
import { useAuth } from "../context/AuthContext";
import { useFlash } from "../context/FlashContext";

export default function ItemDetailPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const { showSuccess, showError } = useFlash();
  const navigate = useNavigate();
  const location = useLocation();

  const [item, setItem] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [confirmingDelete, setConfirmingDelete] = useState(false);
  const [busy, setBusy] = useState(false);

  // Reload when the id changes or when the user logs in / out
  // (the contact email is only returned to logged-in users).
  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError("");

    api
      .getItem(id)
      .then((data) => {
        if (!cancelled) setItem(data);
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
  }, [id, user?.id]);

  async function toggleStatus() {
    setBusy(true);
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
      setItem(updated);
      showSuccess(
        updated.status === "CLAIMED" ? "Marked as claimed." : "Report reopened."
      );
    } catch (err) {
      showError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function deleteItem() {
    setBusy(true);
    try {
      await api.deleteItem(item.id);
      showSuccess("Report deleted.");
      navigate("/dashboard");
    } catch (err) {
      showError(err.message);
      setBusy(false);
      setConfirmingDelete(false);
    }
  }

  if (loading) {
    return <Loader text="Loading report..." />;
  }

  if (error || !item) {
    return (
      <section className="page">
        <div className="message-state error-state" data-testid="detail-error">
          <span>⚠</span>
          <h3>Report not found</h3>
          <p>{error || "This report does not exist."}</p>
          <Link className="primary-button" to="/#browse">Browse all items</Link>
        </div>
      </section>
    );
  }

  const isLost = item.itemType === "LOST";
  const mailSubject = encodeURIComponent(`FindIt: ${item.title}`);

  return (
    <section className="page" data-testid="item-detail">
      <Link className="back-link" to="/#browse">← Back to all items</Link>

      <div className="detail-layout">
        <article className="detail-card">
          <div className="item-card-top">
            <span className={`type-badge ${isLost ? "lost" : "found"}`} data-testid="detail-type">
              {isLost ? "LOST ITEM" : "FOUND ITEM"}
            </span>
            <span
              className={`status-label ${item.status === "CLAIMED" ? "claimed" : ""}`}
              data-testid="detail-status"
            >
              <span className="status-dot" />
              {statusLabel(item.status)}
            </span>
          </div>

          <div className="detail-title-row">
            <div className="item-card-symbol">{categorySymbol(item.category)}</div>
            <div>
              <h1 className="detail-title" data-testid="detail-title">{item.title}</h1>
              <span className="item-id">Report #{String(item.id).padStart(3, "0")}</span>
            </div>
          </div>

          {item.imageUrl && (
            <img
              className="detail-photo"
              src={imageSrc(item.imageUrl)}
              alt={`Photo of ${item.title}`}
              data-testid="detail-photo"
            />
          )}

          <h2 className="detail-subheading">Description</h2>
          <p className="detail-description" data-testid="detail-description">{item.description}</p>

          <dl className="detail-grid">
            <div>
              <dt>Category</dt>
              <dd data-testid="detail-category">{item.category}</dd>
            </div>
            <div>
              <dt>{isLost ? "Last seen at" : "Found at"}</dt>
              <dd data-testid="detail-location">{item.location}</dd>
            </div>
            <div>
              <dt>{isLost ? "Date lost" : "Date found"}</dt>
              <dd data-testid="detail-date">{formatDate(item.dateOccurred) || "Not given"}</dd>
            </div>
            <div>
              <dt>Reported on</dt>
              <dd>{formatDate(item.createdAt) || "Unknown"}</dd>
            </div>
          </dl>
        </article>

        <aside className="detail-side">
          <div className="side-card">
            <div className="section-kicker">REPORTED BY</div>
            <p className="reporter-name" data-testid="detail-reporter">
              {item.reporterName || "Unknown reporter"}
            </p>

            {item.ownedByCurrentUser ? (
              <>
                <p className="side-note">This is your report. Only you can change it.</p>
                <div className="side-actions">
                  <Link
                    className="primary-button"
                    to={`/items/${item.id}/edit`}
                    data-testid="detail-edit"
                  >
                    Edit report
                  </Link>
                  <button
                    className="secondary-button"
                    onClick={toggleStatus}
                    disabled={busy}
                    data-testid="detail-toggle-status"
                  >
                    {item.status === "CLAIMED" ? "Reopen report" : "Mark as claimed"}
                  </button>
                  <button
                    className="danger-button"
                    onClick={() => setConfirmingDelete(true)}
                    disabled={busy}
                    data-testid="detail-delete"
                  >
                    Delete report
                  </button>
                </div>
              </>
            ) : user ? (
              item.contactEmail ? (
                <>
                  <p className="side-note">
                    {isLost
                      ? "Found this item? Let the owner know."
                      : "Is this yours? Contact the finder."}
                  </p>
                  <a
                    className="primary-button"
                    href={`mailto:${item.contactEmail}?subject=${mailSubject}`}
                    data-testid="detail-contact"
                  >
                    Email {item.reporterName?.split(" ")[0]}
                  </a>
                  <p className="contact-email" data-testid="detail-contact-email">{item.contactEmail}</p>
                </>
              ) : (
                <p className="side-note">No contact details are available for this report.</p>
              )
            ) : (
              <>
                <p className="side-note">Log in to see how to contact the reporter.</p>
                <Link
                  className="primary-button"
                  to="/login"
                  state={{ from: location.pathname }}
                  data-testid="detail-login"
                >
                  Log in to contact
                </Link>
              </>
            )}
          </div>
        </aside>
      </div>

      {confirmingDelete && (
        <ConfirmDialog
          title="Delete this report?"
          message={`"${item.title}" will be removed permanently. This cannot be undone.`}
          confirmLabel="Delete report"
          busy={busy}
          onConfirm={deleteItem}
          onCancel={() => setConfirmingDelete(false)}
        />
      )}
    </section>
  );
}
