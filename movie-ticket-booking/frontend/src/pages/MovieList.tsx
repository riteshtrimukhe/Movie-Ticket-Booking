import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import ReactPaginate from 'react-paginate';
import { useMovies } from '../hooks/useMovies';

export default function MovieList() {
  const [page, setPage] = useState(0);
  const [city, setCity] = useState<string | undefined>(undefined);
  const [loadingLocation, setLoadingLocation] = useState(false);
  const [locationError, setLocationError] = useState<string | null>(null);

  const { data, isLoading, isError, error } = useMovies(page, city);

  const requestLocation = () => {
    if (!navigator.geolocation) {
      setLocationError("Geolocation is not supported by your browser");
      return;
    }

    setLoadingLocation(true);
    setLocationError(null);
    navigator.geolocation.getCurrentPosition(
      (position) => {
        const { latitude, longitude } = position.coords;
        const cities = [
          { name: 'Mumbai', lat: 19.0760, lon: 72.8777 },
          { name: 'Delhi', lat: 28.6139, lon: 77.2090 },
          { name: 'Bangalore', lat: 12.9716, lon: 77.5946 },
        ];
        let closestCity = cities[0];
        let minDistance = Infinity;
        for (const c of cities) {
          const dist = Math.pow(c.lat - latitude, 2) + Math.pow(c.lon - longitude, 2);
          if (dist < minDistance) {
            minDistance = dist;
            closestCity = c;
          }
        }
        setCity(closestCity.name);
        setLoadingLocation(false);
      },
      (err) => {
        console.warn("Location permission denied/failed", err);
        setLocationError("Location permission denied. Showing all movies.");
        setLoadingLocation(false);
      }
    );
  };

  useEffect(() => {
    requestLocation();
  }, []);

  const handlePageChange = (selectedItem: { selected: number }) => {
    setPage(selectedItem.selected);
  };

  if (isLoading) {
    return (
      <div className="glass-card" style={{ textAlign: 'center', padding: '4rem' }}>
        <h2 className="page-title">Loading Movies...</h2>
        <p className="page-subtitle">Fetching the latest blockbusters for you.</p>
      </div>
    );
  }

  if (isError) {
    return (
      <div className="glass-card alert-error">
        <h3>Failed to load movies</h3>
        <p>{error instanceof Error ? error.message : 'An error occurred.'}</p>
      </div>
    );
  }

  const movies = data?.content || [];
  const totalPages = data?.totalPages || 0;

  return (
    <div>
      <h1 className="page-title">Now Showing</h1>
      <p className="page-subtitle">Choose a movie to book your tickets.</p>

      <div className="glass-card" style={{ marginBottom: '2rem', padding: '1rem 1.5rem', display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '1rem', flexWrap: 'wrap' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
          <span>📍</span>
          {loadingLocation ? (
            <span style={{ color: 'var(--text-secondary)' }}>Detecting your location...</span>
          ) : city ? (
            <span>Showing movies showing near <strong>{city}</strong> first.</span>
          ) : (
            <span style={{ color: 'var(--text-secondary)' }}>
              {locationError || "Allow location permission to prioritize movies near you."}
            </span>
          )}
        </div>
        {!loadingLocation && !city && (
          <button className="btn btn-secondary" style={{ padding: '0.35rem 0.75rem', fontSize: '0.85rem', margin: 0 }} onClick={requestLocation}>
            Detect Location
          </button>
        )}
      </div>

      {movies.length === 0 ? (
        <div className="glass-card" style={{ textAlign: 'center' }}>
          <h3>No movies available at the moment.</h3>
        </div>
      ) : (
        <>
          <div className="grid-3">
            {movies.map((movie) => (
              <div key={movie.id} className="glass-card movie-card">
                <div className="movie-info">
                  <h2 className="movie-title">{movie.title}</h2>
                  <div className="movie-meta">
                    <span>⏱️ {movie.durationMinutes} mins</span>
                    <span>📅 {movie.releaseDate}</span>
                  </div>
                  <p className="movie-desc">{movie.description}</p>
                </div>
                <Link to={`/showtimes/${movie.id}`} className="btn btn-primary" style={{ width: '100%' }}>
                  Book Tickets
                </Link>
              </div>
            ))}
          </div>

          {totalPages > 1 && (
            <ReactPaginate
              previousLabel="&laquo;"
              nextLabel="&raquo;"
              breakLabel="..."
              pageCount={totalPages}
              marginPagesDisplayed={2}
              pageRangeDisplayed={3}
              onPageChange={handlePageChange}
              containerClassName="pagination-container"
              activeClassName="selected"
              disabledClassName="disabled"
              forcePage={page}
            />
          )}
        </>
      )}
    </div>
  );
}
