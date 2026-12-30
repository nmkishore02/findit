import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { api } from "../api/client";
import ItemForm from "../components/ItemForm";
import Loader from "../components/Loader";
import { useFlash } from "../context/FlashContext";

export default function EditItemPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { showSuccess, showError } = useFlash();

  const [item, setItem] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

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
  }, [id]);

  async function handleSubmit(data, { file, removeImage }) {
    await api.updateItem(id, data);

    try {
      if (file) {
        await api.uploadItemImage(id, file);
      } else if (removeImage) {
        await api.deleteItemImage(id);
      }
    } catch (error) {
      showError(`Report updated, but the photo was not changed: ${error.message}`);
      navigate(`/items/${id}`);
      return;
    }

    showSuccess("Report updated successfully.");
    navigate(`/items/${id}`);
  }

  if (loading) {
    return <Loader text="Loading report..." />;
  }

  if (error || !item) {
    return (
      <section className="page">
        <div className="message-state error-state" data-testid="edit-error">
          <span>⚠</span>
          <h3>Report unavailable</h3>
          <p>{error || "This report could not be loaded."}</p>
          <Link className="primary-button" to="/">Back to home</Link>
        </div>
      </section>
    );
  }

  // The backend also blocks this (HTTP 403); this just avoids showing a form that cannot be saved.
  if (!item.ownedByCurrentUser) {
    return (
      <section className="page">
        <div className="message-state error-state" data-testid="edit-forbidden">
          <span>⚠</span>
          <h3>Not your report</h3>
          <p>You can only edit items that you reported.</p>
          <Link className="primary-button" to={`/items/${id}`}>View the report</Link>
        </div>
      </section>
    );
  }

  return (
    <section className="page">
      <div className="report-card">
        <div className="report-heading">
          <div>
            <div className="section-kicker">EDIT REPORT #{String(item.id).padStart(3, "0")}</div>
            <h1 className="page-title">Update your <span>report.</span></h1>
            <p>Correct the details or mark the item as claimed.</p>
          </div>
        </div>

        <ItemForm
          mode="edit"
          currentImageUrl={item.imageUrl}
          initialItem={{
            itemType: item.itemType,
            title: item.title,
            description: item.description,
            category: item.category,
            location: item.location,
            dateOccurred: item.dateOccurred || "",
            status: item.status,
          }}
          submitLabel="Save changes →"
          onSubmit={handleSubmit}
          onCancel={() => navigate(-1)}
        />
      </div>
    </section>
  );
}
