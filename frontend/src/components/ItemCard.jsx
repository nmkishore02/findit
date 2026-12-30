import { Link } from "react-router-dom";
import { imageSrc } from "../api/client";
import { categorySymbol, formatDate, statusLabel } from "../constants";

export default function ItemCard({ item }) {
  const isLost = item.itemType === "LOST";

  return (
    <Link
      className="item-card"
      to={`/items/${item.id}`}
      data-testid="item-card"
      data-item-id={item.id}
    >
      <div className="item-card-top">
        <span className={`type-badge ${isLost ? "lost" : "found"}`} data-testid="item-type">
          {isLost ? "LOST ITEM" : "FOUND ITEM"}
        </span>
        <span className="item-id">#{String(item.id).padStart(3, "0")}</span>
      </div>

      {item.imageUrl ? (
        <img
          className="item-card-photo"
          src={imageSrc(item.imageUrl)}
          alt={`Photo of ${item.title}`}
          loading="lazy"
          data-testid="item-photo"
        />
      ) : (
        <div className="item-card-symbol">{categorySymbol(item.category)}</div>
      )}

      <h3 data-testid="item-title">{item.title}</h3>
      <p className="item-description">{item.description}</p>

      <div className="item-meta">
        <span>⌖</span>
        <span data-testid="item-location">{item.location}</span>
      </div>

      <div className="item-card-footer">
        <span className="category-label" data-testid="item-category">
          {item.category}
          {item.createdAt ? ` · ${formatDate(item.createdAt)}` : ""}
        </span>
        <span
          className={`status-label ${item.status === "CLAIMED" ? "claimed" : ""}`}
          data-testid="item-status"
        >
          <span className="status-dot" />
          {statusLabel(item.status)}
        </span>
      </div>

      {item.ownedByCurrentUser && <span className="mine-tag">Your report</span>}
    </Link>
  );
}
