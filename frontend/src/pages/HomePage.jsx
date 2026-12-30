import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { api } from "../api/client";
import ItemCard from "../components/ItemCard";
import { CATEGORIES, PAGE_SIZE } from "../constants";
import { useAuth } from "../context/AuthContext";
import { useDebounce } from "../hooks/useDebounce";

const NO_FILTERS = { keyword: "", itemType: "", category: "", status: "" };

export default function HomePage() {
  const { user } = useAuth();
  const location = useLocation();

  const [filters, setFilters] = useState(NO_FILTERS);
  const debouncedKeyword = useDebounce(filters.keyword);

  const [items, setItems] = useState([]);
  const [page, setPage] = useState(0); // 0-based page number
  const [pageInfo, setPageInfo] = useState({ totalItems: 0, totalPages: 0 });
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);

  const hasFilters = Boolean(
    filters.keyword.trim() || filters.itemType || filters.category || filters.status
  );

  // Load items from the API every time the search text or a filter changes.
  // The search and all filters are done by the backend in one database query.
  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError("");

    api
      .getItems({
        keyword: debouncedKeyword,
        itemType: filters.itemType,
        category: filters.category,
        status: filters.status,
        page,
        size: PAGE_SIZE,
      })
      .then((data) => {
        if (cancelled) return;
        // If the last item of a page was deleted, step back to the last page that exists.
        if (data.items.length === 0 && data.totalPages > 0 && page >= data.totalPages) {
          setPage(data.totalPages - 1);
          return;
        }
        setItems(data.items);
        setPageInfo({ totalItems: data.totalItems, totalPages: data.totalPages });
      })
      .catch((err) => {
        if (!cancelled) setError(err.message);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    // If a newer request starts, ignore the answer of this older one.
    return () => {
      cancelled = true;
    };
  }, [debouncedKeyword, filters.itemType, filters.category, filters.status, page, user?.id, reloadKey]);

  // A new search or filter always starts again from the first page.
  useEffect(() => {
    setPage(0);
  }, [debouncedKeyword, filters.itemType, filters.category, filters.status]);

  function goToPage(newPage) {
    setPage(newPage);
    document.getElementById("browse")?.scrollIntoView({ behavior: "smooth" });
  }

  useEffect(() => {
    api.getStats().then(setStats).catch(() => setStats(null));
  }, [reloadKey]);

  // Support links such as /#browse from the navbar.
  useEffect(() => {
    if (!location.hash) return;
    const target = document.getElementById(location.hash.slice(1));
    if (target) target.scrollIntoView({ behavior: "smooth" });
  }, [location.hash, location.key]);

  function setFilter(name, value) {
    setFilters((previous) => ({ ...previous, [name]: value }));
  }

  function resetFilters() {
    setFilters(NO_FILTERS);
  }

  return (
    <>
      <section className="hero" id="home">
        <div className="hero-content">
          <div className="eyebrow">
            <span className="live-dot" />
            YOUR COMMUNITY, CONNECTED
          </div>

          <h1>
            Lost something?
            <br />
            <span>Let's bring it home.</span>
          </h1>

          <p className="hero-description">
            A missing item shouldn't mean a lost connection. Discover reported
            items and help belongings find their way back.
          </p>

          <div className="hero-actions">
            <Link className="primary-button" to="/#browse">
              Explore items <span>→</span>
            </Link>
            <Link className="secondary-button" to="/report" data-testid="hero-report">
              Report an item
            </Link>
          </div>

          <div className="hero-note">
            <span className="note-icon">✳</span>
            Every item has a story. Help complete it.
          </div>
        </div>

        <div className="hero-visual" aria-hidden="true">
          <div className="visual-glow" />
          <div className="visual-orbit orbit-one" />
          <div className="visual-orbit orbit-two" />

          <div className="visual-card main-card">
            <div className="visual-card-top">
              <span className="visual-label">COMMUNITY FIND</span>
              <span className="visual-spark">✳</span>
            </div>
            <div className="visual-object">⌕</div>
            <div className="visual-card-bottom">
              <span>One small act.</span>
              <span className="visual-arrow">↗</span>
            </div>
          </div>

          <div className="floating-card floating-card-one">
            <span className="floating-icon">✓</span>
            <div>
              <strong>Found something?</strong>
              <small>Make someone's day.</small>
            </div>
          </div>

          <div className="floating-card floating-card-two">
            <span className="floating-icon purple">⌕</span>
            <div>
              <strong>Looking for an item?</strong>
              <small>Your search starts here.</small>
            </div>
          </div>

          <div className="visual-caption">GOOD THINGS FIND THEIR WAY BACK.</div>
        </div>
      </section>

      {stats && (
        <section className="stats-strip" aria-label="Community statistics" data-testid="stats-strip">
          <div className="stat-tile">
            <strong data-testid="stat-total">{stats.total}</strong>
            <span>Total reports</span>
          </div>
          <div className="stat-tile">
            <strong data-testid="stat-lost">{stats.lost}</strong>
            <span>Lost items</span>
          </div>
          <div className="stat-tile">
            <strong data-testid="stat-found">{stats.found}</strong>
            <span>Found items</span>
          </div>
          <div className="stat-tile">
            <strong data-testid="stat-claimed">{stats.claimed}</strong>
            <span>Claimed / returned</span>
          </div>
        </section>
      )}

      <section className="browse-section" id="browse">
        <div className="section-heading">
          <div>
            <div className="section-kicker">THE COMMUNITY BOARD</div>
            <h2>Find what you're <span>looking for.</span></h2>
            <p>Browse reported belongings or narrow down your search.</p>
          </div>

          <div className="item-count" data-testid="result-count">
            <span className="count-dot" />
            {loading
              ? "Searching..."
              : `${pageInfo.totalItems} ${pageInfo.totalItems === 1 ? "item" : "items"} ${hasFilters ? "found" : "reported"}`}
          </div>
        </div>

        <div className="search-panel">
          <div className="search-input-wrap">
            <span className="search-icon">⌕</span>
            <input
              type="search"
              placeholder="Search by item name, details or location..."
              aria-label="Search items"
              value={filters.keyword}
              onChange={(event) => setFilter("keyword", event.target.value)}
              data-testid="search-input"
            />

            {filters.keyword && (
              <button
                className="clear-search"
                onClick={() => setFilter("keyword", "")}
                aria-label="Clear search"
              >
                ×
              </button>
            )}
          </div>

          <select
            aria-label="Filter by item type"
            value={filters.itemType}
            onChange={(event) => setFilter("itemType", event.target.value)}
            data-testid="filter-type"
          >
            <option value="">All reports</option>
            <option value="LOST">Lost items</option>
            <option value="FOUND">Found items</option>
          </select>

          <select
            aria-label="Filter by status"
            value={filters.status}
            onChange={(event) => setFilter("status", event.target.value)}
            data-testid="filter-status"
          >
            <option value="">Any status</option>
            <option value="AVAILABLE">Open</option>
            <option value="CLAIMED">Claimed</option>
          </select>

          <button className="reset-button" onClick={resetFilters} data-testid="filter-reset">
            Reset
          </button>
        </div>

        <div className="category-row" data-testid="filter-category">
          <button
            className={`category-chip ${filters.category === "" ? "active" : ""}`}
            onClick={() => setFilter("category", "")}
            aria-pressed={filters.category === ""}
          >
            <span>✳</span> All categories
          </button>

          {CATEGORIES.map((category) => (
            <button
              key={category.name}
              className={`category-chip ${filters.category === category.name ? "active" : ""}`}
              aria-pressed={filters.category === category.name}
              data-testid={`category-${category.name}`}
              onClick={() =>
                setFilter("category", filters.category === category.name ? "" : category.name)
              }
            >
              <span>{category.icon}</span> {category.name}
            </button>
          ))}
        </div>

        {loading ? (
          <div className="message-state">
            <div className="loader" />
            <p>Finding reported items...</p>
          </div>
        ) : error ? (
          <div className="message-state error-state" data-testid="items-error">
            <span>⚠</span>
            <h3>Connection interrupted</h3>
            <p>{error}</p>
            <button className="primary-button" onClick={() => setReloadKey((key) => key + 1)}>
              Try again →
            </button>
          </div>
        ) : items.length === 0 ? (
          <div className="message-state empty-state" data-testid="items-empty">
            <span className="empty-icon">⌕</span>
            <h3>{hasFilters ? "No matching items" : "No reports yet"}</h3>
            <p>
              {hasFilters
                ? "Try a different search or remove some filters."
                : "Be the first to report a lost or found item."}
            </p>
            {hasFilters ? (
              <button className="secondary-button" onClick={resetFilters}>
                Clear filters
              </button>
            ) : (
              <Link className="primary-button" to="/report">
                Report an item
              </Link>
            )}
          </div>
        ) : (
          <>
            <div className="item-grid" data-testid="item-grid">
              {items.map((item) => (
                <ItemCard key={item.id} item={item} />
              ))}
            </div>

            {pageInfo.totalPages > 1 && (
              <nav className="pagination" aria-label="Pages" data-testid="pagination">
                <button
                  className="row-button"
                  onClick={() => goToPage(page - 1)}
                  disabled={page === 0}
                  data-testid="page-prev"
                >
                  ← Previous
                </button>
                <span className="pagination-info" data-testid="page-info">
                  Page {page + 1} of {pageInfo.totalPages}
                </span>
                <button
                  className="row-button"
                  onClick={() => goToPage(page + 1)}
                  disabled={page + 1 >= pageInfo.totalPages}
                  data-testid="page-next"
                >
                  Next →
                </button>
              </nav>
            )}
          </>
        )}
      </section>

      <section className="how-section" id="how-it-works">
        <div className="section-kicker">SIMPLE BY DESIGN</div>
        <h2>Three steps. <span>One good outcome.</span></h2>

        <div className="steps-grid">
          <article className="step-card">
            <span className="step-number">01</span>
            <div className="step-icon">⌕</div>
            <h3>Search</h3>
            <p>Browse community reports to find an item that matches yours.</p>
          </article>

          <article className="step-card">
            <span className="step-number">02</span>
            <div className="step-icon">✳</div>
            <h3>Identify</h3>
            <p>Check the description, category and location carefully.</p>
          </article>

          <article className="step-card">
            <span className="step-number">03</span>
            <div className="step-icon">↗</div>
            <h3>Reconnect</h3>
            <p>Log in to see the reporter's contact details and get in touch.</p>
          </article>
        </div>
      </section>
    </>
  );
}
