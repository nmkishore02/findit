import { useNavigate } from "react-router-dom";
import { api } from "../api/client";
import ItemForm from "../components/ItemForm";
import { useFlash } from "../context/FlashContext";

export default function ReportItemPage() {
  const navigate = useNavigate();
  const { showSuccess, showError } = useFlash();

  // Two steps: first save the report (JSON), then upload the photo (file).
  async function handleSubmit(data, { file }) {
    const saved = await api.createItem(data);

    if (file) {
      try {
        await api.uploadItemImage(saved.id, file);
      } catch (error) {
        showError(`Report saved, but the photo was not uploaded: ${error.message}`);
        navigate(`/items/${saved.id}`);
        return;
      }
    }

    showSuccess("Report submitted successfully!");
    navigate(`/items/${saved.id}`);
  }

  return (
    <section className="page">
      <div className="report-card">
        <div className="report-heading">
          <div>
            <div className="section-kicker">COMMUNITY REPORT</div>
            <h1 className="page-title">Report an <span>item.</span></h1>
            <p>Give a few details to help the right person find it.</p>
          </div>
        </div>

        <ItemForm
          mode="create"
          submitLabel="Submit report →"
          onSubmit={handleSubmit}
          onCancel={() => navigate(-1)}
        />
      </div>
    </section>
  );
}
