import { useEffect, useRef, useState } from "react";
import { imageSrc } from "../api/client";
import { CATEGORIES, IMAGE_MAX_BYTES, IMAGE_TYPES, STATUSES, todayIso } from "../constants";

const EMPTY_ITEM = {
  itemType: "LOST",
  title: "",
  description: "",
  category: "Electronics",
  location: "",
  dateOccurred: "",
  status: "AVAILABLE",
};

// The same rules the backend applies, checked first in the browser so the
// user gets instant feedback. The backend still validates everything again.
function validate(form) {
  const errors = {};
  const title = form.title.trim();
  const description = form.description.trim();
  const location = form.location.trim();

  if (!title) errors.title = "Title is required";
  else if (title.length < 3 || title.length > 100)
    errors.title = "Title must be between 3 and 100 characters";

  if (!description) errors.description = "Description is required";
  else if (description.length > 1000)
    errors.description = "Description cannot exceed 1000 characters";

  if (!location) errors.location = "Location is required";
  else if (location.length > 200)
    errors.location = "Location cannot exceed 200 characters";

  if (form.dateOccurred && form.dateOccurred > todayIso())
    errors.dateOccurred = "Date cannot be in the future";

  return errors;
}

// Used for both "Report an item" (create) and "Edit report" (update).
export default function ItemForm({
  initialItem,
  mode = "create",
  currentImageUrl = null,
  submitLabel,
  onSubmit,
  onCancel,
}) {
  const [form, setForm] = useState({ ...EMPTY_ITEM, ...initialItem });
  const [errors, setErrors] = useState({});

  // Photo: `file` is a newly chosen photo, `removeImage` means "delete the existing one".
  const [file, setFile] = useState(null);
  const [previewUrl, setPreviewUrl] = useState(null);
  const [removeImage, setRemoveImage] = useState(false);
  const fileInputRef = useRef(null);

  // Show a preview of the chosen photo, and free the memory when it changes.
  useEffect(() => {
    if (!file) {
      setPreviewUrl(null);
      return undefined;
    }
    const url = URL.createObjectURL(file);
    setPreviewUrl(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);

  function chooseFile(event) {
    const chosen = event.target.files?.[0] || null;
    let problem;

    if (chosen && !IMAGE_TYPES.includes(chosen.type)) {
      problem = "Only JPEG, PNG or WebP images are allowed";
    } else if (chosen && chosen.size > IMAGE_MAX_BYTES) {
      problem = "Image must be 2 MB or smaller";
    }

    if (problem) {
      event.target.value = "";
      setFile(null);
    } else {
      setFile(chosen);
      if (chosen) setRemoveImage(false);
    }
    setErrors((previous) => ({ ...previous, image: problem }));
  }

  function clearPhoto() {
    if (fileInputRef.current) fileInputRef.current.value = "";
    if (file) {
      setFile(null);
    } else {
      setRemoveImage(true);
    }
    setErrors((previous) => ({ ...previous, image: undefined }));
  }

  const existingPhoto = !removeImage && currentImageUrl ? imageSrc(currentImageUrl) : null;
  const shownPhoto = previewUrl || existingPhoto;
  const [formError, setFormError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  function updateField(event) {
    const { name, value } = event.target;
    setForm((previous) => ({ ...previous, [name]: value }));
    setErrors((previous) => ({ ...previous, [name]: undefined }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setFormError("");

    const validationErrors = validate(form);
    setErrors(validationErrors);
    if (Object.keys(validationErrors).length > 0) {
      setFormError("Please fix the highlighted fields.");
      return;
    }

    setSubmitting(true);
    try {
      await onSubmit(
        {
          itemType: form.itemType,
          title: form.title.trim(),
          description: form.description.trim(),
          category: form.category,
          location: form.location.trim(),
          dateOccurred: form.dateOccurred || null,
          status: form.status,
        },
        { file, removeImage: removeImage && !file }
      );
    } catch (error) {
      setErrors(error.fieldErrors || {});
      setFormError(error.message || "Unable to save the report.");
      setSubmitting(false);
    }
  }

  const isLost = form.itemType === "LOST";

  return (
    <form className="report-form" onSubmit={handleSubmit} noValidate data-testid="item-form">
      <div className="form-field">
        <span className="field-label">Report type</span>
        <div className="type-toggle" role="radiogroup" aria-label="Report type">
          <label className={`type-option lost ${isLost ? "selected" : ""}`}>
            <input
              type="radio"
              name="itemType"
              value="LOST"
              checked={isLost}
              onChange={updateField}
              data-testid="input-type-lost"
            />
            I lost an item
          </label>
          <label className={`type-option found ${!isLost ? "selected" : ""}`}>
            <input
              type="radio"
              name="itemType"
              value="FOUND"
              checked={!isLost}
              onChange={updateField}
              data-testid="input-type-found"
            />
            I found an item
          </label>
        </div>
      </div>

      <div className="form-field">
        <label htmlFor="title">Item name</label>
        <input
          id="title"
          name="title"
          value={form.title}
          onChange={updateField}
          placeholder="e.g. Black wallet"
          maxLength={100}
          aria-invalid={Boolean(errors.title)}
          data-testid="input-title"
        />
        {errors.title && <p className="field-error" data-testid="error-title">{errors.title}</p>}
      </div>

      <div className="form-field">
        <label htmlFor="description">Description</label>
        <textarea
          id="description"
          name="description"
          value={form.description}
          onChange={updateField}
          placeholder="Colour, brand, marks - anything that helps identify it"
          maxLength={1000}
          rows={4}
          aria-invalid={Boolean(errors.description)}
          data-testid="input-description"
        />
        <div className="field-row-between">
          {errors.description ? (
            <p className="field-error" data-testid="error-description">{errors.description}</p>
          ) : (
            <span />
          )}
          <span className="field-hint">{form.description.length}/1000</span>
        </div>
      </div>

      <div className="form-row">
        <div className="form-field">
          <label htmlFor="category">Category</label>
          <select
            id="category"
            name="category"
            value={form.category}
            onChange={updateField}
            data-testid="input-category"
          >
            {CATEGORIES.map((category) => (
              <option key={category.name} value={category.name}>
                {category.name}
              </option>
            ))}
          </select>
          {errors.category && <p className="field-error" data-testid="error-category">{errors.category}</p>}
        </div>

        <div className="form-field">
          <label htmlFor="location">{isLost ? "Where was it lost?" : "Where was it found?"}</label>
          <input
            id="location"
            name="location"
            value={form.location}
            onChange={updateField}
            placeholder="e.g. College library"
            maxLength={200}
            aria-invalid={Boolean(errors.location)}
            data-testid="input-location"
          />
          {errors.location && <p className="field-error" data-testid="error-location">{errors.location}</p>}
        </div>
      </div>

      <div className="form-row">
        <div className="form-field">
          <label htmlFor="dateOccurred">
            {isLost ? "Date lost" : "Date found"} <span className="optional">(optional)</span>
          </label>
          <input
            id="dateOccurred"
            name="dateOccurred"
            type="date"
            max={todayIso()}
            value={form.dateOccurred || ""}
            onChange={updateField}
            aria-invalid={Boolean(errors.dateOccurred)}
            data-testid="input-date"
          />
          {errors.dateOccurred && (
            <p className="field-error" data-testid="error-dateOccurred">{errors.dateOccurred}</p>
          )}
        </div>

        {mode === "edit" && (
          <div className="form-field">
            <label htmlFor="status">Status</label>
            <select
              id="status"
              name="status"
              value={form.status}
              onChange={updateField}
              data-testid="input-status"
            >
              {STATUSES.map((status) => (
                <option key={status.value} value={status.value}>
                  {status.label}
                </option>
              ))}
            </select>
            {errors.status && <p className="field-error">{errors.status}</p>}
          </div>
        )}
      </div>

      <div className="form-field">
        <label htmlFor="photo">
          Photo <span className="optional">(optional - JPEG, PNG or WebP, up to 2 MB)</span>
        </label>
        <div className="photo-picker">
          {shownPhoto && (
            <img
              className="photo-preview"
              src={shownPhoto}
              alt="Selected item"
              data-testid="photo-preview"
            />
          )}
          <div className="photo-picker-controls">
            <input
              id="photo"
              ref={fileInputRef}
              type="file"
              accept="image/jpeg,image/png,image/webp"
              onChange={chooseFile}
              aria-invalid={Boolean(errors.image)}
              data-testid="input-photo"
            />
            {shownPhoto && (
              <button
                type="button"
                className="row-button danger"
                onClick={clearPhoto}
                data-testid="photo-remove"
              >
                Remove photo
              </button>
            )}
          </div>
        </div>
        {errors.image && <p className="field-error" data-testid="error-image">{errors.image}</p>}
      </div>

      {formError && (
        <p className="form-feedback form-feedback-error" role="alert" data-testid="form-error">
          {formError}
        </p>
      )}

      <div className="form-actions">
        <button type="button" className="secondary-button" onClick={onCancel} data-testid="form-cancel">
          Cancel
        </button>
        <button type="submit" className="primary-button" disabled={submitting} data-testid="form-submit">
          {submitting ? "Saving..." : submitLabel}
        </button>
      </div>
    </form>
  );
}
